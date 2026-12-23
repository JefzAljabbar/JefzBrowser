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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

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
fun Modifier.topGlass(dark: Boolean, nav: Float = 0f, bottom: () -> Float): Modifier = frost(dark, false, nav, bottom)

/** TabBar & address bar yang lewat di bawah status bar diberi kaca yang sama dengan halaman. */
fun Modifier.statusGlass(dark: Boolean, status: Float): Modifier = frost(dark, true, 0f) { status }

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

        val tone = (if (dark) Color.Black else Color.White).copy(alpha = 0.35f)
        if (b > 0f) glassZone(sharp, topBlur, Rect(0f, 0f, size.width, b), tone, atop)
        if (nav > 0f) glassZone(sharp, navBlur, Rect(0f, low, size.width, size.height), tone, atop)
    }
}

/** Titik sampel blur untuk Android < 12 (dp): tengah + dua lingkaran. */
private val SOFT: List<Offset> = listOf(Offset.Zero) + listOf(3.5f, 7f).flatMap { r ->
    (0 until 8).map { i ->
        val a = i * 0.785398f + r
        Offset(cos(a) * r, sin(a) * r)
    }
}

/** Gambar ulang [sharp] dalam keadaan buram di kotak [zone]. [atop]: warna kaca hanya menempel pada isi. */
private fun DrawScope.glassZone(sharp: GraphicsLayer, blur: GraphicsLayer, zone: Rect, tone: Color, atop: Boolean) {
    val mode = if (atop) BlendMode.SrcAtop else BlendMode.SrcOver
    clipRect(zone.left, zone.top, zone.right, zone.bottom) {
        if (Build.VERSION.SDK_INT >= 31) {
            val radius = 14.dp.toPx()
            blur.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blur.record {
                drawLayer(sharp)
                drawRect(tone, blendMode = mode)
            }
            drawLayer(blur)
        } else {
            // Android < 12 tidak punya blur bawaan: isi digambar berkali-kali sedikit bergeser lalu dirata-rata
            val canvas = drawContext.canvas
            val copy = Paint().apply {
                alpha = 1f / SOFT.size
                blendMode = BlendMode.Plus
            }
            canvas.saveLayer(zone, Paint())
            SOFT.forEach { o ->
                canvas.saveLayer(zone, copy)
                translate(o.x.dp.toPx(), o.y.dp.toPx()) { drawLayer(sharp) }
                canvas.restore()
            }
            drawRect(tone, zone.topLeft, zone.size, blendMode = mode)
            canvas.restore()
        }
    }
}
