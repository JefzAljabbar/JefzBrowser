package com.jefz.browser

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.webkit.WebView
import kotlin.math.abs

/** WebView dengan tarik-untuk-refresh dan deteksi arah scroll. */
class JefzWebView(context: Context) : WebView(context) {
    /** Mode yang sedang dilaporkan ke web (true = dark). */
    var webDark = true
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
