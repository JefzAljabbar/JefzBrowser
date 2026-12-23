package com.jefz.browser

import android.graphics.Bitmap

/** Box blur software (jalan di Android 8+). Kanal dihitung premultiplied supaya tepi transparan tidak menghitam. */
class Blur {
    private var a = IntArray(0)
    private var b = IntArray(0)

    fun run(bmp: Bitmap, r: Int, passes: Int = 3) {
        val w = bmp.width
        val h = bmp.height
        if (a.size < w * h) { a = IntArray(w * h); b = IntArray(w * h) }
        bmp.getPixels(a, 0, w, 0, 0, w, h)
        for (i in 0 until w * h) a[i] = pre(a[i])
        repeat(passes) {
            for (y in 0 until h) line(a, b, y * w, 1, w, r)
            for (x in 0 until w) line(b, a, x, w, h, r)
        }
        for (i in 0 until w * h) a[i] = unpre(a[i])
        bmp.setPixels(a, 0, w, 0, 0, w, h)
    }

    private fun pre(c: Int): Int {
        val al = c ushr 24
        return (al shl 24) or (((c shr 16 and 255) * al / 255) shl 16) or (((c shr 8 and 255) * al / 255) shl 8) or ((c and 255) * al / 255)
    }

    private fun unpre(c: Int): Int {
        val al = c ushr 24
        if (al == 0) return 0
        fun u(v: Int) = minOf(255, v * 255 / al)
        return (al shl 24) or (u(c shr 16 and 255) shl 16) or (u(c shr 8 and 255) shl 8) or u(c and 255)
    }

    private fun line(src: IntArray, dst: IntArray, start: Int, step: Int, n: Int, r: Int) {
        var s0 = 0; var s1 = 0; var s2 = 0; var s3 = 0
        val d = 2 * r + 1
        for (i in -r..r) {
            val c = src[start + i.coerceIn(0, n - 1) * step]
            s0 += c ushr 24; s1 += c shr 16 and 255; s2 += c shr 8 and 255; s3 += c and 255
        }
        for (i in 0 until n) {
            dst[start + i * step] = (s0 / d shl 24) or (s1 / d shl 16) or (s2 / d shl 8) or (s3 / d)
            val p = src[start + minOf(i + r + 1, n - 1) * step]
            val m = src[start + maxOf(i - r, 0) * step]
            s0 += (p ushr 24) - (m ushr 24); s1 += (p shr 16 and 255) - (m shr 16 and 255)
            s2 += (p shr 8 and 255) - (m shr 8 and 255); s3 += (p and 255) - (m and 255)
        }
    }
}
