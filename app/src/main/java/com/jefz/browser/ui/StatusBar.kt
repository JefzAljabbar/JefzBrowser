package com.jefz.browser.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

@Composable
fun statusTopPx(): Int = WindowInsets.statusBars.union(WindowInsets.displayCutout).getTop(LocalDensity.current)

/** Header halaman non-web bergerak sejauh isi halaman benar-benar bergeser. */
fun followScroll(max: Float, get: () -> Float, set: (Float) -> Unit) = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        set((get() - consumed.y - available.y.coerceAtLeast(0f)).coerceIn(0f, max))
        return Offset.Zero
    }
}

/**
 * Kaca gelap di bagian atas: isi yang lewat diburamkan dan dibiaskan, tepi bawahnya memudar.
 * [bottom] = batas bawah header yang sedang terlihat (px).
 */
fun Modifier.topGlass(dark: Boolean, nav: Float = 0f, bottom: () -> Float): Modifier =
    if (Build.VERSION.SDK_INT >= 33) glass(dark, false, nav, bottom) else shade(dark, false, nav, bottom)

/** TabBar & address bar yang lewat di bawah status bar diberi kaca yang sama dengan halaman. */
fun Modifier.statusGlass(dark: Boolean, status: Float): Modifier =
    if (Build.VERSION.SDK_INT >= 33) glass(dark, true, 0f) { status } else shade(dark, true, 0f) { status }

/** Android < 13: tanpa shader, cukup gradasi gelap. */
private fun Modifier.shade(dark: Boolean, atop: Boolean, nav: Float, bottom: () -> Float): Modifier = graphicsLayer {
    // lapisan terpisah supaya SrcAtop hanya mewarnai isi header, bukan halaman di belakangnya
    if (atop) compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val b = bottom()
    if (!atop) Liquid.topBar = b
    if (nav > 0f) {
        val low = if (dark) Color.Black else Color.White
        val start = size.height - nav - 10.dp.toPx()
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, low.copy(alpha = 0.6f)), startY = start, endY = size.height),
            topLeft = Offset(0f, start), size = Size(size.width, size.height - start)
        )
    }
    if (b <= 0f) return@drawWithContent
    val end = if (atop) b else b + 18.dp.toPx()
    val tone = if (dark) Color.Black else Color.White
    drawRect(
        Brush.verticalGradient(
            0f to tone.copy(alpha = 0.75f), ((b - 8.dp.toPx()) / end).coerceIn(0f, 1f) to tone.copy(alpha = 0.62f),
            1f to Color.Transparent, endY = end
        ),
        size = Size(size.width, end),
        blendMode = if (atop) BlendMode.SrcAtop else BlendMode.SrcOver
    )
}

@RequiresApi(33)
private fun Modifier.glass(dark: Boolean, atop: Boolean, nav: Float, bottom: () -> Float): Modifier = composed {
    // kalau shader ditolak perangkat, pakai gradasi biasa (tidak crash)
    val shader = remember { runCatching { RuntimeShader(GLASS) }.getOrNull() }
    if (shader == null) Modifier.shade(dark, atop, nav, bottom) else Modifier.graphicsLayer {
        val b = bottom()
        if (!atop) Liquid.topBar = b
        shader.setFloatUniform("bar", b)
        shader.setFloatUniform("tail", if (atop) 0f else 18f)
        shader.setFloatUniform("atop", if (atop) 1f else 0f)
        shader.setFloatUniform("width", size.width)
        shader.setFloatUniform("height", size.height)
        shader.setFloatUniform("nav", nav)
        shader.setFloatUniform("dp", density)
        shader.setFloatUniform("tone", if (dark) 0f else 1f)
        renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

private const val GLASS = """
uniform shader content;
uniform float bar;
uniform float width;
uniform float height;
uniform float nav;
uniform float dp;
uniform float tone;
uniform float tail;
uniform float atop;

half4 at(float2 p) {
  return content.eval(float2(clamp(p.x, 0.5, width - 0.5), clamp(p.y, 0.5, height - 0.5)));
}

half4 soft(float2 p) {
  half4 sum = at(p) * 0.12;
  for (int i = 0; i < 8; i++) {
    float a = float(i) * 0.785398;
    float2 o = float2(cos(a), sin(a)) * dp;
    float2 m = float2(cos(a + 0.392699), sin(a + 0.392699)) * dp;
    sum += at(p + o * 3.0) * 0.050 + at(p + m * 6.0) * 0.038 + at(p + o * 9.5) * 0.022;
  }
  return sum;
}

half4 main(float2 p) {
  float full = bar - 8.0 * dp;
  float end = bar + tail * dp;
  float top = (bar > 0.0 && p.y < end) ? 1.0 - smoothstep(full, end, p.y) : 0.0;
  float low = nav > 0.0 ? smoothstep(height - nav - 10.0 * dp, height - nav + 6.0 * dp, p.y) : 0.0;
  float k = max(top, low);
  if (k <= 0.0) return content.eval(p);

  float e = top > 0.0 ? 1.0 - clamp(abs(p.y - full) / (34.0 * dp), 0.0, 1.0) : 0.0;
  float2 off = float2((0.5 - p.x / width) * 20.0, -11.0) * e * e * dp;

  half4 red = soft(p + off * 1.2);
  half4 green = soft(p + off);
  half4 blue = soft(p + off * 0.8);
  half4 col = half4(red.r, green.g, blue.b, max(green.a, max(red.a, blue.a)));

  half t = half(tone);
  // atop: warna kaca hanya menempel pada isi, bagian kosong tetap tembus
  half4 veil = half4(t, t, t, 1.0) * 0.42 * mix(half(1.0), col.a, half(atop));
  col = veil + col * (1.0 - veil.a);

  return mix(content.eval(p), col, half(k));
}
"""
