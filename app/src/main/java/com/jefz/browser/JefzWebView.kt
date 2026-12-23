package com.jefz.browser

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.webkit.WebView
import kotlin.math.abs

/** WebView dengan tarik-untuk-refresh dan deteksi arah scroll. */
class JefzWebView(context: Context) : WebView(context) {
    var onPull: (Float) -> Unit = {}
    var onRefresh: () -> Unit = {}
    var onBars: (Boolean) -> Unit = {}

    /** Dilaporkan halaman: apakah semua kotak scroll di bawah jari sudah mentok atas. */
    @Volatile
    var domCanPull: Boolean? = null

    private val dp = context.resources.displayMetrics.density
    private var startX = 0f
    private var startY = 0f
    private var atTop = false
    private var overTop = false
    private var pull = 0f
    private var lastY = 0f
    private var acc = 0f
    private var lastToggle = 0L

    // Arah diambil dari gerak JARI, bukan posisi scroll, jadi perubahan ukuran WebView
    // tidak bisa memicu show/hide balik (sumber getar).
    private fun trackBars(y: Float) {
        val d = lastY - y
        lastY = y
        acc = if ((d > 0) == (acc > 0)) acc + d else d
        val now = android.os.SystemClock.uptimeMillis()
        if (abs(acc) < 32 * dp || now - lastToggle < 300) return
        onBars(acc > 0)
        acc = 0f
        lastToggle = now
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.rawX
                startY = event.rawY
                lastY = event.rawY
                acc = 0f
                atTop = scrollY == 0
                overTop = false
                domCanPull = null
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                atTop = false
                setPull(0f)
            }
            MotionEvent.ACTION_MOVE -> {
              if (event.pointerCount == 1 && abs(event.rawY - startY) > abs(event.rawX - startX)) trackBars(event.rawY)
              if (atTop && (domCanPull ?: overTop)) {
                val dy = event.rawY - startY
                val dx = abs(event.rawX - startX)
                setPull(if (dy > dx) (dy / (140 * dp)).coerceAtMost(1.2f) else 0f)
              }
            }
            MotionEvent.ACTION_UP -> {
                if (pull >= 1f) onRefresh()
                setPull(0f)
            }
            MotionEvent.ACTION_CANCEL -> setPull(0f)
        }
        return super.onTouchEvent(event)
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
