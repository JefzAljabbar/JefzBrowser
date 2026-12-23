package com.jefz.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.ViewTreeObserver
import com.jefz.browser.ui.Liquid
import android.webkit.WebView
import kotlin.math.abs

/** WebView dengan tarik-untuk-refresh dan deteksi arah scroll. */
class JefzWebView(context: Context) : WebView(context) {
    var onPull: (Float) -> Unit = {}
    var onRefresh: () -> Unit = {}
    /** Header (status + TabBar + address bar): tinggi maksimum dan geserannya (0 = tampil penuh). */
    var headerMax = 48f * context.resources.displayMetrics.density
    var getHeader: () -> Float = { 0f }
    var setHeader: (Float) -> Unit = {}

    /** Dilaporkan halaman: apakah semua kotak scroll di bawah jari sudah mentok atas. */
    @Volatile
    var domCanPull: Boolean? = null

    private val dp = context.resources.displayMetrics.density
    private var startX = 0f
    private var startY = 0f
    private var atTop = false
    private var overTop = false
    private var pull = 0f

    // ---- halaman tembus (Liquid): isi tidak digambar di belakang header & navigation bar
    var clipHeader = false
    var clipStatus = 0
    var clipNav = 0

    private fun clipZones() {
        clipBounds = if (!clipHeader) null else {
            val top = maxOf(headerMax - getHeader(), clipStatus.toFloat()).toInt()
            Rect(0, top, width, height - clipNav)
        }
    }

    // ---- card halaman search (koordinat CSS dokumen: x, y, lebar, tinggi)
    private var cardRects: List<FloatArray> = emptyList()
    private var cssWidth = 0f
    private val cardKeys = ArrayList<Any>()
    private val at = IntArray(2)
    private val syncCards = ViewTreeObserver.OnPreDrawListener { clipZones(); placeCards(); true }

    fun setCards(data: String) {
        cssWidth = data.substringBefore('|').toFloatOrNull() ?: 0f
        cardRects = data.substringAfter('|', "").split(';').take(60).mapNotNull { s ->
            s.split(',').mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 4 }?.toFloatArray()
        }
        invalidate()
    }

    /** Dipanggil tiap frame: kaca ikut scroll dan ikut geseran address bar. */
    private fun placeCards() {
        var n = 0
        if (cssWidth > 0f && isShown) {
            getLocationInWindow(at)
            val k = width / cssWidth
            for (card in cardRects) {
                val left = at[0] + card[0] * k - scrollX
                val top = at[1] + card[1] * k - scrollY
                val t = maxOf(top, at[1].toFloat())
                val b = minOf(top + card[3] * k, (at[1] + height).toFloat())
                if (b - t < 8f) continue
                if (n == cardKeys.size) cardKeys.add(Any())
                Liquid.boxes[cardKeys[n++]] = floatArrayOf(left, t, card[2] * k, b - t, -28f * k, 1f)
            }
        }
        for (i in n until cardKeys.size) Liquid.boxes.remove(cardKeys[i])
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(syncCards)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(syncCards)
        cardKeys.forEach { Liquid.boxes.remove(it) }
        super.onDetachedFromWindow()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                atTop = scrollY == 0
                overTop = false
                domCanPull = null
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                atTop = false
                setPull(0f)
            }
            MotionEvent.ACTION_MOVE -> if (event.pointerCount == 1 && atTop && (domCanPull ?: overTop)) {
                val dy = event.rawY - startY
                val dx = abs(event.rawX - startX)
                setPull(if (dy > dx) (dy / (140 * dp)).coerceAtMost(1.2f) else 0f)
            }
            MotionEvent.ACTION_UP -> {
                if (pull >= 1f) onRefresh()
                setPull(0f)
            }
            MotionEvent.ACTION_CANCEL -> setPull(0f)
        }
        return super.onTouchEvent(event)
    }

    /** Header bergerak persis sejauh halaman bergeser, termasuk saat meluncur. */
    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        setHeader((getHeader() + (t - oldt)).coerceIn(0f, minOf(headerMax, maxOf(t, 0).toFloat())))
    }

    private fun setPull(v: Float) {
        if (v == pull) return
        pull = v
        onPull(v)
    }

    // hanya terpanggil kalau halaman utama benar-benar mentok, bukan kotak scroll di dalam halaman
    override fun onOverScrolled(scrollX: Int, scrollY: Int, clampedX: Boolean, clampedY: Boolean) {
        super.onOverScrolled(scrollX, scrollY, clampedX, clampedY)
        if (clampedY && scrollY <= 0) overTop = true
    }
}
