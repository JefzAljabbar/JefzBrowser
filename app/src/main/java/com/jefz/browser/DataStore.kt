package com.jefz.browser

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class BookmarkItem(val url: String, val title: String, val time: Long)
data class HistoryEntry(val url: String, val title: String, val time: Long)
data class Credential(val host: String, val user: String, val pass: String, val time: Long)
data class SavedTab(val url: String, val title: String, val pinned: Boolean, val desktop: Boolean)

object Vault {
    private const val ALIAS = "jefz_vault_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return kg.generateKey()
    }

    fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val iv = c.iv
        val ct = c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + ct, Base64.NO_WRAP)
    }

    fun decrypt(s: String): String {
        val raw = Base64.decode(s, Base64.NO_WRAP)
        val iv = raw.copyOfRange(0, 12)
        val ct = raw.copyOfRange(12, raw.size)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(c.doFinal(ct), Charsets.UTF_8)
    }
}

class DataStore(private val ctx: Context) {
    val bookmarks = mutableStateListOf<BookmarkItem>()
    val history = mutableStateListOf<HistoryEntry>()
    val credentials = mutableStateListOf<Credential>()
    private val io = Executors.newSingleThreadExecutor()

    private fun file(n: String) = File(ctx.filesDir, n)

    private fun readArr(n: String): JSONArray = try {
        JSONArray(file(n).readText())
    } catch (e: Exception) {
        JSONArray()
    }

    private fun writeAsync(n: String, text: String) {
        io.execute {
            try {
                file(n).writeText(text)
            } catch (_: Exception) {
            }
        }
    }

    init {
        try {
            val b = readArr("bookmarks.json")
            for (i in 0 until b.length()) {
                val o = b.getJSONObject(i)
                bookmarks.add(BookmarkItem(o.getString("u"), o.optString("t"), o.optLong("ts")))
            }
            val h = readArr("history.json")
            for (i in 0 until h.length()) {
                val o = h.getJSONObject(i)
                history.add(HistoryEntry(o.getString("u"), o.optString("t"), o.optLong("ts")))
            }
        } catch (_: Exception) {
        }
        try {
            val f = file("vault.dat")
            if (f.exists()) {
                val a = JSONArray(Vault.decrypt(f.readText()))
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    credentials.add(Credential(o.getString("h"), o.optString("u"), o.getString("p"), o.optLong("ts")))
                }
            }
        } catch (_: Exception) {
        }
    }

    // ---------- Bookmarks ----------
    fun isBookmarked(url: String) = bookmarks.any { it.url == url }

    fun toggleBookmark(url: String, title: String) {
        val i = bookmarks.indexOfFirst { it.url == url }
        if (i >= 0) bookmarks.removeAt(i) else bookmarks.add(0, BookmarkItem(url, title.ifBlank { url }, System.currentTimeMillis()))
        persistBookmarks()
    }

    fun removeBookmark(b: BookmarkItem) {
        bookmarks.remove(b)
        persistBookmarks()
    }

    private fun persistBookmarks() {
        val a = JSONArray()
        bookmarks.forEach { a.put(JSONObject().put("u", it.url).put("t", it.title).put("ts", it.time)) }
        writeAsync("bookmarks.json", a.toString())
    }

    // ---------- History ----------
    fun addHistory(url: String, title: String) {
        val now = System.currentTimeMillis()
        if (history.firstOrNull()?.url == url) {
            history[0] = history[0].copy(title = title.ifBlank { url }, time = now)
        } else {
            history.add(0, HistoryEntry(url, title.ifBlank { url }, now))
            while (history.size > 3000) history.removeAt(history.lastIndex)
        }
        persistHistory()
    }

    fun removeHistory(h: HistoryEntry) {
        history.remove(h)
        persistHistory()
    }

    fun clearHistory() {
        history.clear()
        persistHistory()
    }

    private fun persistHistory() {
        val a = JSONArray()
        history.forEach { a.put(JSONObject().put("u", it.url).put("t", it.title).put("ts", it.time)) }
        writeAsync("history.json", a.toString())
    }

    // ---------- Passwords ----------
    fun findCredential(host: String): Credential? = credentials.firstOrNull { it.host == host }

    fun saveCredential(host: String, user: String, pass: String) {
        credentials.removeAll { it.host == host && it.user == user }
        credentials.add(0, Credential(host, user, pass, System.currentTimeMillis()))
        persistCredentials()
    }

    fun removeCredential(c: Credential) {
        credentials.remove(c)
        persistCredentials()
    }

    private fun persistCredentials() {
        try {
            val a = JSONArray()
            credentials.forEach { a.put(JSONObject().put("h", it.host).put("u", it.user).put("p", it.pass).put("ts", it.time)) }
            writeAsync("vault.dat", Vault.encrypt(a.toString()))
        } catch (_: Exception) {
        }
    }

    // ---------- Session ----------
    fun saveSession(tabs: List<SavedTab>, active: Int) {
        try {
            val a = JSONArray()
            tabs.forEach { a.put(JSONObject().put("u", it.url).put("t", it.title).put("p", it.pinned).put("d", it.desktop)) }
            file("session.json").writeText(JSONObject().put("a", active).put("tabs", a).toString())
        } catch (_: Exception) {
        }
    }

    fun loadSession(): Pair<List<SavedTab>, Int> = try {
        val o = JSONObject(file("session.json").readText())
        val a = o.getJSONArray("tabs")
        val list = ArrayList<SavedTab>()
        for (i in 0 until a.length()) {
            val t = a.getJSONObject(i)
            list.add(SavedTab(t.optString("u"), t.optString("t"), t.optBoolean("p"), t.optBoolean("d")))
        }
        Pair(list, o.optInt("a", 0))
    } catch (e: Exception) {
        Pair(emptyList(), 0)
    }
}
