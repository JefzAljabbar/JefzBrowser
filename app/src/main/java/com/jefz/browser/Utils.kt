package com.jefz.browser

import android.net.Uri
import java.util.Locale

fun hostOf(url: String): String = try {
    Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.")
} catch (e: Exception) {
    ""
}

fun registrable(host: String): String {
    val h = host.lowercase()
    val p = h.split('.')
    if (p.size <= 2) return h
    val sld = setOf("co", "com", "net", "org", "gov", "ac", "or", "go", "web", "sch", "edu", "mil")
    return if (p.last().length == 2 && p[p.size - 2] in sld) {
        p.takeLast(3).joinToString(".")
    } else {
        p.takeLast(2).joinToString(".")
    }
}

fun displayUrl(url: String): String =
    url.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

fun formatSize(b: Long): String {
    if (b < 0) return "?"
    val units = arrayOf("B", "KB", "MB", "GB")
    var v = b.toDouble()
    var i = 0
    while (v >= 1024 && i < 3) {
        v /= 1024
        i++
    }
    return if (i == 0) "$b B" else String.format(Locale.US, "%.1f %s", v, units[i])
}
