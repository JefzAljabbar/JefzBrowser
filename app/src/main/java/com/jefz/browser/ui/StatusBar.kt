package com.jefz.browser.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun statusTopPx(): Int = WindowInsets.statusBars.union(WindowInsets.displayCutout).getTop(LocalDensity.current)

/** Header halaman non-web sembunyi/tampil mengikuti scroll. */
fun hideOnScroll(max: Float, get: () -> Float, set: (Float) -> Unit) = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val old = get()
        val new = (old - available.y).coerceIn(0f, max)
        set(new)
        return Offset(0f, old - new)
    }
}

/** Status bar berbentuk card Jefz (background di belakangnya dibiaskan LiquidView). */
@Composable
fun StatusCard(topPx: Int) {
    if (topPx <= 0) return
    val c = LocalJefz.current
    val h = with(LocalDensity.current) { topPx.toDp() }
    // Android < 13 tidak punya shader lensa: beri lapisan gelap supaya icon tetap terbaca
    val shade = if (c.bg.alpha == 0f && Build.VERSION.SDK_INT < 33) Modifier.background(c.surface) else Modifier
    Box(
        Modifier.fillMaxWidth().height(h).padding(horizontal = 6.dp, vertical = 2.dp)
            .jefzCard((h - 4.dp) / 2, solid = c.bg.copy(alpha = 0.6f))
            .then(shade)
    )
}

/** Isi halaman yang lewat di bawah status bar dibiaskan seperti lewat kaca (Android 13+). */
fun Modifier.statusLens(topPx: Int, dark: Boolean): Modifier =
    if (Build.VERSION.SDK_INT >= 33 && topPx > 0) lens(topPx, dark) else this

@RequiresApi(33)
private fun Modifier.lens(topPx: Int, dark: Boolean): Modifier = composed {
    // kalau shader ditolak perangkat, halaman tampil biasa (tidak crash)
    val shader = remember { runCatching { RuntimeShader(LENS) }.getOrNull() } ?: return@composed Modifier
    graphicsLayer {
        val mx = 6.dp.toPx()
        val my = 2.dp.toPx()
        shader.setFloatUniform("lens", mx, my, size.width - 2 * mx, topPx - 2 * my)
        shader.setFloatUniform("dp", density)
        shader.setFloatUniform("shade", if (dark) 0f else 1f)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

// rumus sama dengan kaca tebal di LiquidGlass.kt, disesuaikan untuk kartu tipis
private const val LENS = """
uniform shader content;
uniform float4 lens;
uniform float dp;
uniform float shade;

half4 soft(float2 p) {
  p.y = max(p.y, 0.5);
  float r = 1.6 * dp;
  return content.eval(p) * 0.4
    + (content.eval(p + float2(r, 0.0)) + content.eval(p - float2(r, 0.0))
    + content.eval(p + float2(0.0, r)) + content.eval(float2(p.x, max(p.y - r, 0.5)))) * 0.15;
}

half4 main(float2 p) {
  float2 h = lens.zw * 0.5;
  float2 d = p - lens.xy - h;
  float r = min(h.x, h.y);
  float2 c = abs(d) - h + r;
  float s = length(max(c, 0.0)) + min(max(c.x, c.y), 0.0) - r;
  if (s > 0.0) return content.eval(p);

  float w = 1.0 - clamp(-s / (r * 0.85), 0.0, 1.0);
  float2 q = d / h;
  float2 m = q * q * q * q * q;
  m /= max(length(m), 0.001);
  float2 off = m * w * w * 18.0 * dp - d * float2(0.02, 0.16);

  half4 red = soft(p + off * 1.12);
  half4 green = soft(p + off);
  half4 blue = soft(p + off * 0.88);
  half4 col = half4(red.r, green.g, blue.b, max(green.a, max(red.a, blue.a)));

  // diredupkan supaya jam dan icon status tetap jelas
  half tone = half(shade);
  half4 veil = half4(tone, tone, tone, 1.0) * 0.45;
  col = veil + col * (1.0 - veil.a);

  float edge = 1.0 - clamp(-s / (10.0 * dp), 0.0, 1.0);
  float light = pow(edge, 5.0) * 0.22;
  return min(col + half4(light), half4(1.0));
}
"""
