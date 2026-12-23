package com.jefz.browser.ui

import android.os.Build
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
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
 * Kaca di bagian atas (dan navigation bar): isi yang lewat di bawahnya diburamkan.
 * [bottom] = batas bawah header yang sedang terlihat (px).
 * Hanya untuk isi Compose; halaman web diburamkan dari dalam halaman (lihat insetJs).
 */
fun Modifier.topGlass(dark: Boolean, nav: Float = 0f, bottom: () -> Float): Modifier =
    if (Build.VERSION.SDK_INT >= 31) frost(dark, false, nav, bottom) else shade(dark, false, nav, bottom)

/** TabBar & address bar yang lewat di bawah status bar diberi kaca yang sama dengan halaman. */
fun Modifier.statusGlass(dark: Boolean, status: Float): Modifier =
    if (Build.VERSION.SDK_INT >= 31) frost(dark, true, 0f) { status } else shade(dark, true, 0f) { status }

private fun Modifier.frost(dark: Boolean, atop: Boolean, nav: Float, bottom: () -> Float): Modifier = composed {
    val sharp = rememberGraphicsLayer()
    val topBlur = rememberGraphicsLayer()
    val navBlur = rememberGraphicsLayer()
    drawWithContent {
        val b = bottom().coerceIn(0f, size.height)
        if (!atop) Liquid.topBar = b
        val low = size.height - nav
        sharp.record { this@drawWithContent.drawContent() }
        clipRect(top = b, bottom = low) { drawLayer(sharp) }

        val radius = 14.dp.toPx()
        // warna kaca; SrcAtop: bagian kosong tetap tembus
        val tone = (if (dark) Color.Black else Color.White).copy(alpha = 0.35f)
        if (b > 0f) {
            topBlur.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            topBlur.record {
                drawLayer(sharp)
                drawRect(tone, blendMode = BlendMode.SrcAtop)
            }
            clipRect(bottom = b) { drawLayer(topBlur) }
        }
        if (nav > 0f) {
            navBlur.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            navBlur.record {
                drawLayer(sharp)
                drawRect(tone, blendMode = BlendMode.SrcAtop)
            }
            clipRect(top = low) { drawLayer(navBlur) }
        }
    }
}

/** Android < 12: tidak ada blur bawaan, cukup gradasi gelap. */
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
