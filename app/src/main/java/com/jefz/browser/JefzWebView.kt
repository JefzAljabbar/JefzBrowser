package com.jefz.browser

import android.annotation.SuppressLint
import android.content.Context
import android.animation.ValueAnimator
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import com.jefz.browser.ui.Liquid
import android.webkit.WebView
import kotlin.math.abs

/** WebView dengan tarik-untuk-refresh dan deteksi arah scroll. */
class JefzWebView(context: Context) : WebView(context) {
    var onPull: (Float) -> Unit = {}
    var onRefresh: () -> Unit = {}
    /** Address bar: geseran sekarang (0 = tampil penuh), tinggi maksimum, dan penyimpannya. */
    var headerMax = 48f * context.resources.displayMetrics.density
    var getHeader: () -> Float = { 0f }
    var setHeader: (Float, Boolean) -> Unit = { _, _ -> }

    /** Dilaporkan halaman: apakah semua kotak scroll di bawah jari sudah mentok atas. */
    @Volatile
    var domCanPull: Boolean? = null

    private val dp = context.resources.displayMetrics.density
    private var startX = 0f
    private var startY = 0f
    private var viewTop = 0f
    private var atTop = false
    private var overTop = false
    private var pull = 0f
    private var lastY = 0f
    private var consumed = 0f
    private var drag = false
    private var snap: ValueAnimator? = null
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    // ---- card halaman search (koordinat CSS dokumen: x, y, lebar, tinggi)
    private var cardRects: List<FloatArray> = emptyList()
    /** Batas bawah status bar: kaca card web tidak boleh menimpa kaca status bar. */
    var statusBottom = 0f
    private var cssWidth = 0f
    private val cardKeys = ArrayList<Any>()
    private val at = IntArray(2)
    private val syncCards = ViewTreeObserver.OnPreDrawListener { placeCards(); true }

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
                val t = maxOf(top, at[1].toFloat(), statusBottom)
                val b = minOf(top + card[3] * k, (at[1] + height).toFloat())
                if (b - t < 8f) continue
                if (n == cardKeys.size) cardKeys.add(Any())
                Liquid.boxes[cardKeys[n++]] = floatArrayOf(left, t, card[2] * k, b - t, -28f * k)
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
        val y = event.rawY
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                snap?.cancel()
                startX = event.rawX
                startY = y
                viewTop = y - event.y
                consumed = 0f
                drag = false
                atTop = scrollY == 0
                overTop = false
                domCanPull = null
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                atTop = false
                drag = false
                setPull(0f)
            }
            MotionEvent.ACTION_MOVE -> if (event.pointerCount == 1) {
                val dy = y - startY
                val dx = abs(event.rawX - startX)
                // mulai menggeser setelah halaman sendiri sudah menganggapnya scroll (bukan tap)
                if (!drag && abs(dy) > slop * 2 && abs(dy) > dx) {
                    drag = true
                    lastY = y
                }
                if (drag) {
                    val old = getHeader()
                    val new = (old + lastY - y).coerceIn(0f, headerMax)
                    lastY = y
                    if (new != old) {
                        consumed += new - old
                        setHeader(new, true)
                    }
                }
                val pullY = dy + consumed
                if (atTop && (domCanPull ?: overTop)) setPull(if (pullY > dx) (pullY / (140 * dp)).coerceAtMost(1.2f) else 0f)
            }
            MotionEvent.ACTION_UP -> {
                if (pull >= 1f) onRefresh()
                setPull(0f)
                settle()
            }
            MotionEvent.ACTION_CANCEL -> {
                setPull(0f)
                settle()
            }
        }
        // Koordinat dihitung dari layar, dikurangi jarak yang dipakai address bar:
        // halaman tidak ikut loncat walau WebView-nya sedang bergeser.
        val ev = MotionEvent.obtain(event)
        ev.offsetLocation(0f, y - viewTop + consumed - event.y)
        val handled = super.onTouchEvent(ev)
        ev.recycle()
        return handled
    }

    /** Jari diangkat di tengah jalan: rapikan halus ke tampil atau sembunyi. */
    private fun settle() {
        val from = getHeader()
        val to = if (from < headerMax / 2) 0f else headerMax
        snap = ValueAnimator.ofFloat(from, to).apply {
            duration = 160
            addUpdateListener {
                val v = it.animatedValue as Float
                setHeader(v, v != to)
            }
            start()
        }
        if (from == to) setHeader(to, false)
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
