package com.jefz.browser

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.CRC32
import java.util.zip.ZipFile

enum class DlState { QUEUED, RUNNING, PAUSED, DONE, FAILED, CANCELED }

class DownloadItem(
    val id: Long,
    val url: String,
    fileName: String,
    val mime: String,
    val referer: String,
    val ua: String
) {
    var fileName by mutableStateOf(fileName)
    var state by mutableStateOf(DlState.QUEUED)
    var total by mutableLongStateOf(-1L)
    var done by mutableLongStateOf(0L)
    var speed by mutableLongStateOf(0L)
    var error by mutableStateOf("")
    var savedUri by mutableStateOf("")
    var rangeOk: Boolean? = null
    var segSize: Long = 0L
    var segs: LongArray = LongArray(0)
    var createdAt: Long = System.currentTimeMillis()

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("url", url).put("name", fileName).put("mime", mime)
        .put("ref", referer).put("ua", ua).put("state", state.name)
        .put("total", total).put("done", done)
        .put("range", when (rangeOk) { true -> 1; false -> 0; null -> -1 })
        .put("segSize", segSize)
        .put("segs", JSONArray().also { a -> segs.forEach { a.put(it) } })
        .put("saved", savedUri).put("created", createdAt).put("error", error)
}

class RangeUnsupported : IOException("Server tidak mendukung range")

object DownloadCenter {
    lateinit var app: Context
    val items = mutableStateListOf<DownloadItem>()

    @Volatile
    var connections: Int = 8

    private const val CH_PROGRESS = "dl_progress"
    private const val CH_DONE = "dl_done"
    const val EXTRA_OPEN = "open_download"
    private const val APK_MIME = "application/vnd.android.package-archive"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<Long, Job>()
    private val calls = ConcurrentHashMap<Long, MutableSet<Call>>()
    private val sem = Semaphore(3)
    private val idGen = AtomicLong(System.currentTimeMillis())

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun init(ctx: Context) {
        app = ctx.applicationContext
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = app.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH_PROGRESS, "Unduhan berjalan", NotificationManager.IMPORTANCE_LOW))
            nm.createNotificationChannel(NotificationChannel(CH_DONE, "Unduhan selesai", NotificationManager.IMPORTANCE_DEFAULT))
        }
        load()
    }

    fun channelProgress() = CH_PROGRESS

    // ---------------- persistence ----------------
    private fun load() {
        try {
            val f = File(app.filesDir, "downloads.json")
            if (!f.exists()) return
            val a = JSONArray(f.readText())
            val resume = ArrayList<DownloadItem>()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val it = DownloadItem(o.getLong("id"), o.getString("url"), o.optString("name"), o.optString("mime"), o.optString("ref"), o.optString("ua"))
                it.total = o.optLong("total", -1)
                it.rangeOk = when (o.optInt("range", -1)) { 1 -> true; 0 -> false; else -> null }
                it.segSize = o.optLong("segSize")
                val sa = o.optJSONArray("segs")
                if (sa != null) it.segs = LongArray(sa.length()) { k -> sa.getLong(k) }
                it.savedUri = o.optString("saved")
                it.createdAt = o.optLong("created")
                it.error = o.optString("error")
                it.done = if (it.segs.isNotEmpty()) it.segs.sum() else o.optLong("done")
                val st = DlState.valueOf(o.optString("state", "FAILED"))
                it.state = st
                items.add(it)
                if (st == DlState.RUNNING || st == DlState.QUEUED) resume.add(it)
            }
            resume.forEach { start(it) }
            if (resume.isNotEmpty()) startService()
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun persist() {
        try {
            val arr = JSONArray()
            items.toList().forEach { arr.put(it.toJson()) }
            File(app.filesDir, "downloads.json").writeText(arr.toString())
        } catch (_: Exception) {
        }
    }

    // ---------------- public API ----------------
    fun enqueue(url: String, ua: String, contentDisposition: String?, mime: String?, length: Long, referer: String): Boolean {
        if (url.startsWith("data:")) {
            saveDataUrl(url, null)
            return true
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) return false
        val name = sanitize(fileNameFor(url, contentDisposition, mime))
        val item = DownloadItem(idGen.incrementAndGet(), url, name, mime.orEmpty(), referer, ua)
        item.total = if (length > 0) length else -1L
        items.add(0, item)
        persist()
        start(item)
        startService()
        return true
    }

    fun saveDataUrl(dataUrl: String, name: String?) {
        try {
            val head = dataUrl.substringBefore(',')
            val body = dataUrl.substringAfter(',')
            val mime = head.removePrefix("data:").substringBefore(';').ifBlank { "application/octet-stream" }
            val bytes = if (head.contains(";base64")) Base64.decode(body, Base64.DEFAULT) else Uri.decode(body).toByteArray()
            saveBytes(name ?: defaultName(mime), mime, bytes)
        } catch (_: Exception) {
        }
    }

    fun defaultName(mime: String): String {
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
        return "download-${System.currentTimeMillis()}.$ext"
    }

    fun saveBytes(name: String, mime: String, bytes: ByteArray) {
        scope.launch {
            val tmp = File(app.cacheDir, "bytes-${System.nanoTime()}.part")
            tmp.writeBytes(bytes)
            saveFile(name, mime, tmp)
        }
    }

    fun saveFile(name: String, mime: String, tmp: File) {
        scope.launch {
            val item = DownloadItem(idGen.incrementAndGet(), "local:$name", sanitize(name), mime, "", "")
            item.total = tmp.length()
            item.done = tmp.length()
            try {
                verify(item, tmp)
                item.savedUri = publish(item, tmp)
                item.state = DlState.DONE
            } catch (e: Exception) {
                item.state = DlState.FAILED
                item.error = e.message ?: "Gagal menyimpan"
            }
            tmp.delete()
            kotlinx.coroutines.withContext(Dispatchers.Main) { items.add(0, item) }
            persist()
            notifyDone(item, item.state == DlState.DONE)
        }
    }

    fun pause(item: DownloadItem) {
        if (item.state != DlState.RUNNING && item.state != DlState.QUEUED) return
        item.state = DlState.PAUSED
        item.speed = 0
        jobs[item.id]?.cancel()
        cancelCalls(item.id)
        persist()
    }

    fun resume(item: DownloadItem) {
        if (item.state == DlState.PAUSED || item.state == DlState.FAILED || item.state == DlState.CANCELED) {
            item.error = ""
            start(item)
            startService()
        }
    }

    fun cancel(item: DownloadItem) {
        item.state = DlState.CANCELED
        item.speed = 0
        jobs[item.id]?.cancel()
        cancelCalls(item.id)
        File(File(app.filesDir, "dl"), "${item.id}.part").delete()
        item.segs = LongArray(0)
        item.done = 0
        persist()
    }

    fun remove(item: DownloadItem) {
        if (item.state == DlState.RUNNING || item.state == DlState.QUEUED) cancel(item)
        File(File(app.filesDir, "dl"), "${item.id}.part").delete()
        items.remove(item)
        persist()
    }

    fun clearFinished() {
        items.removeAll { it.state == DlState.DONE || it.state == DlState.CANCELED || it.state == DlState.FAILED }
        persist()
    }

    fun open(ctx: Context, item: DownloadItem) {
        fun say(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        if (item.state != DlState.DONE) {
            say(if (item.state == DlState.FAILED) "Unduhan gagal: ${item.error}" else "Unduhan belum selesai")
            return
        }
        try {
            val uri = Uri.parse(item.savedUri)
            val size = runCatching {
                if (uri.scheme == "file") File(uri.path!!).takeIf { it.exists() }?.length()
                else ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize }
            }.getOrNull()
            if (size == null) {
                say("File sudah tidak ada (terhapus atau dipindah). Unduh ulang.")
                return
            }
            if (item.total > 0 && size >= 0 && size != item.total) {
                say("File tidak utuh. Unduh ulang.")
                return
            }
            val ext = item.fileName.substringAfterLast('.', "").lowercase()
            if (ext in setOf("apks", "xapk", "apkm")) {
                say("Ini paket split APK (.$ext), perlu aplikasi pemasang khusus seperti SAI")
                return
            }
            val mime = mimeFor(item)
            if (mime == APK_MIME) {
                if (!ctx.packageManager.canRequestPackageInstalls()) {
                    say("Aktifkan \"Izinkan dari sumber ini\", lalu buka lagi file-nya")
                    ctx.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    return
                }
                ApkInstaller.install(ctx.applicationContext, uri)
                return
            }
            val shared = if (uri.scheme == "file") {
                FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(uri.path!!))
            } else uri
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(shared, mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            say("Tidak bisa membuka file: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun hasActive() = items.any { it.state == DlState.RUNNING || it.state == DlState.QUEUED }

    fun startService() {
        try {
            ContextCompat.startForegroundService(app, Intent(app, DownloadService::class.java))
        } catch (_: Exception) {
        }
    }

    // ---------------- engine ----------------
    private fun start(item: DownloadItem) {
        val old = jobs[item.id]
        old?.cancel()
        item.state = DlState.QUEUED
        jobs[item.id] = scope.launch {
            old?.join() // tunggu proses lama berhenti menulis, supaya file tidak rusak
            sem.withPermit { run(item) }
        }
    }

    private fun cancelCalls(id: Long) {
        calls[id]?.forEach { runCatching { it.cancel() } }
        calls.remove(id)
    }

    private fun baseRequest(item: DownloadItem, cookie: String?): Request.Builder {
        val b = Request.Builder().url(item.url)
            .header("User-Agent", item.ua.ifBlank { "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0.0.0 Mobile Safari/537.36" })
            .header("Accept", "*/*")
            .header("Accept-Encoding", "identity")
        if (item.referer.isNotBlank()) b.header("Referer", item.referer)
        if (!cookie.isNullOrBlank()) b.header("Cookie", cookie)
        return b
    }

    private fun newCall(item: DownloadItem, req: Request): Call {
        val c = client.newCall(req)
        calls.getOrPut(item.id) { ConcurrentHashMap.newKeySet() }.add(c)
        return c
    }

    private fun release(item: DownloadItem, c: Call) {
        calls[item.id]?.remove(c)
    }

    private suspend fun run(item: DownloadItem) {
        item.state = DlState.RUNNING
        item.error = ""
        val dir = File(app.filesDir, "dl").apply { mkdirs() }
        val part = File(dir, "${item.id}.part")
        try {
            coroutineScope {
                val ticker = launch {
                    var last = item.done
                    while (true) {
                        delay(1000)
                        val d = item.done
                        item.speed = (d - last).coerceAtLeast(0)
                        last = d
                        persist()
                    }
                }
                try {
                    val cookie = CookieManager.getInstance().getCookie(item.url)
                    probe(item, cookie)
                    if (item.rangeOk == true && item.total >= 1_000_000L) {
                        try {
                            segmented(item, part, cookie)
                        } catch (e: RangeUnsupported) {
                            item.rangeOk = false
                            item.segs = LongArray(0)
                            item.done = 0
                            part.delete()
                            single(item, part, cookie)
                        }
                    } else {
                        single(item, part, cookie)
                    }
                } finally {
                    ticker.cancel()
                }
            }
            if (item.total > 0 && part.length() != item.total) throw IOException("File tidak lengkap")
            if (item.segs.isNotEmpty() && item.segs.sum() != item.total) throw IOException("File tidak lengkap")
            try {
                verify(item, part)
            } catch (e: IOException) {
                // file rusak: ulangi dari nol saat tombol coba lagi ditekan
                part.delete()
                item.segs = LongArray(0)
                item.done = 0
                throw e
            }
            item.savedUri = publish(item, part)
            item.done = if (item.total > 0) item.total else part.length()
            part.delete()
            item.speed = 0
            item.state = DlState.DONE
            persist()
            notifyDone(item, true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!currentCoroutineContext().isActive) throw CancellationException()
            item.speed = 0
            item.state = DlState.FAILED
            item.error = e.message ?: e.javaClass.simpleName
            persist()
            notifyDone(item, false)
        }
    }

    private suspend fun probe(item: DownloadItem, cookie: String?) {
        if (item.rangeOk != null && (item.total > 0 || item.rangeOk == false)) return
        var attempt = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val call = newCall(item, baseRequest(item, cookie).header("Range", "bytes=0-0").build())
            try {
                call.execute().use { r ->
                    when {
                        r.code == 206 -> {
                            val t = r.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                            if (t != null && t > 0) {
                                item.total = t
                                item.rangeOk = true
                            } else {
                                item.rangeOk = false
                                item.total = -1
                            }
                        }
                        r.isSuccessful -> {
                            item.rangeOk = false
                            item.total = r.header("Content-Length")?.toLongOrNull() ?: -1
                        }
                        else -> throw IOException("HTTP ${r.code}")
                    }
                }
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (!currentCoroutineContext().isActive) throw CancellationException()
                if (++attempt >= 8) throw e
                delay(minOf(1000L shl minOf(attempt, 4), 15000L))
            } finally {
                release(item, call)
            }
        }
    }

    private suspend fun segmented(item: DownloadItem, part: File, cookie: String?) = coroutineScope {
        val total = item.total
        val n = connections.coerceIn(1, 16)
        // kalau file sementara hilang / ukurannya beda, progres lama tidak boleh dipakai
        if (!part.exists() || part.length() != total) item.segs = LongArray(0)
        if (item.segs.isEmpty()) {
            item.segSize = maxOf(1L shl 20, total / (n * 4L))
            val count = ((total + item.segSize - 1) / item.segSize).toInt()
            item.segs = LongArray(count)
        }
        RandomAccessFile(part, "rw").use { if (it.length() != total) it.setLength(total) }
        val count = item.segs.size
        val next = AtomicInteger(0)
        val doneTotal = AtomicLong(item.segs.sum())
        item.done = doneTotal.get()
        val workers = (1..minOf(n, count)).map {
            launch(Dispatchers.IO) {
                while (isActive) {
                    val idx = next.getAndIncrement()
                    if (idx >= count) break
                    downloadSegment(item, part, cookie, idx, doneTotal)
                }
            }
        }
        workers.joinAll()
    }

    private suspend fun downloadSegment(item: DownloadItem, part: File, cookie: String?, idx: Int, doneTotal: AtomicLong) {
        val start = idx.toLong() * item.segSize
        val end = minOf(item.total - 1, start + item.segSize - 1)
        val segLen = end - start + 1
        var fails = 0
        while (item.segs[idx] < segLen) {
            currentCoroutineContext().ensureActive()
            val from = start + item.segs[idx]
            val call = newCall(item, baseRequest(item, cookie).header("Range", "bytes=$from-$end").build())
            try {
                call.execute().use { r ->
                    if (r.code != 206) {
                        if (r.code == 200) throw RangeUnsupported()
                        throw IOException("HTTP ${r.code}")
                    }
                    val t = r.header("Content-Range")?.substringAfterLast('/')?.toLongOrNull()
                    if (t != null && t != item.total) throw IOException("File di server berubah")
                    val body = r.body ?: throw IOException("Respon kosong")
                    RandomAccessFile(part, "rw").use { raf ->
                        raf.seek(from)
                        val buf = ByteArray(64 * 1024)
                        val input = body.byteStream()
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            val remaining = segLen - item.segs[idx]
                            val w = minOf(n.toLong(), remaining).toInt()
                            raf.write(buf, 0, w)
                            item.segs[idx] = item.segs[idx] + w
                            item.done = doneTotal.addAndGet(w.toLong())
                            fails = 0
                            if (item.segs[idx] >= segLen) break
                            if (!currentCoroutineContext().isActive) throw CancellationException()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: RangeUnsupported) {
                throw e
            } catch (e: IOException) {
                if (!currentCoroutineContext().isActive) throw CancellationException()
                if (++fails > 15) throw e
                delay(minOf(1000L shl minOf(fails, 4), 15000L))
            } finally {
                release(item, call)
            }
        }
    }

    private suspend fun single(item: DownloadItem, part: File, cookie: String?) {
        var done = if (item.rangeOk == true && part.exists()) part.length() else 0L
        if (done == 0L && part.exists()) part.delete()
        var fails = 0
        while (true) {
            currentCoroutineContext().ensureActive()
            val rb = baseRequest(item, cookie)
            if (done > 0) rb.header("Range", "bytes=$done-")
            val call = newCall(item, rb.build())
            try {
                call.execute().use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    val type = r.header("Content-Type").orEmpty()
                    val wantsHtml = item.mime.contains("html") || item.fileName.substringAfterLast('.').lowercase().contains("htm")
                    if (type.startsWith("text/html") && !wantsHtml) throw IOException("Server mengirim halaman web, bukan file. Unduh ulang dari situsnya")
                    var append = done > 0
                    if (done > 0 && r.code != 206) {
                        done = 0
                        append = false
                    }
                    if (item.total <= 0) {
                        val cl = r.header("Content-Length")?.toLongOrNull()
                        if (cl != null) item.total = cl + (if (r.code == 206) done else 0L)
                    }
                    val body = r.body ?: throw IOException("Respon kosong")
                    FileOutputStream(part, append).use { out ->
                        val buf = ByteArray(64 * 1024)
                        val input = body.byteStream()
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            done += n
                            item.done = done
                            fails = 0
                            if (!currentCoroutineContext().isActive) throw CancellationException()
                        }
                    }
                }
                if (item.total > 0 && done < item.total) throw IOException("Koneksi terputus")
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (!currentCoroutineContext().isActive) throw CancellationException()
                if (++fails > 15) throw e
                if (item.rangeOk != true) {
                    done = 0
                    item.done = 0
                }
                delay(minOf(1000L shl minOf(fails, 4), 15000L))
            } finally {
                release(item, call)
            }
        }
    }

    // ---------------- output ----------------
    private fun sanitize(n: String): String = n.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "download.bin" }

    private fun guessMime(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    private fun mimeFor(item: DownloadItem): String = when {
        item.fileName.endsWith(".apk", true) -> APK_MIME
        item.mime.isBlank() || item.mime == "application/octet-stream" -> guessMime(item.fileName)
        else -> item.mime
    }

    private fun fileNameFor(url: String, cd: String?, mime: String?): String {
        val header = cd.orEmpty()
        val utf = Regex("filename\\*\\s*=\\s*[\\w-]+''([^;]+)", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)?.let { Uri.decode(it) }
        val plain = Regex("filename\\s*=\\s*\"?([^\";]+)", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)
        val last = Uri.parse(url).lastPathSegment?.takeIf { it.contains('.') && !it.endsWith(".php", true) }
        val apk = mime == APK_MIME
        var name = (utf ?: plain)?.trim()
            ?: last?.takeIf { apk || it.endsWith(".apk", true) }
            ?: URLUtil.guessFileName(url, cd, mime)
        if (apk && !name.endsWith(".apk", true)) name = name.removeSuffix(".bin") + ".apk"
        return name
    }

    /** APK diperiksa isi per isi (CRC) sebelum dinyatakan selesai. */
    private fun verify(item: DownloadItem, file: File) {
        val ext = item.fileName.substringAfterLast('.', "").lowercase()
        if (ext !in setOf("apk", "apks", "xapk", "apkm")) return
        try {
            ZipFile(file).use { zip ->
                val buf = ByteArray(64 * 1024)
                for (e in zip.entries()) {
                    val crc = CRC32()
                    zip.getInputStream(e).use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            crc.update(buf, 0, n)
                        }
                    }
                    if (e.crc >= 0 && crc.value != e.crc) throw IOException("CRC")
                }
            }
        } catch (e: Exception) {
            throw IOException("File APK rusak, coba unduh ulang")
        }
    }

    private fun publish(item: DownloadItem, file: File): String {
        val mime = mimeFor(item)
        if (Build.VERSION.SDK_INT >= 29) {
            val cv = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, item.fileName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/JefzBrowser")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = app.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: throw IOException("Gagal membuat file di Downloads")
            try {
                val copied = resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out, 256 * 1024) } }
                if (copied != file.length()) throw IOException("Gagal menyalin file (memori penuh?)")
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            cv.clear()
            cv.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, cv, null, null)
            return uri.toString()
        }
        val publicOk = ContextCompat.checkSelfPermission(app, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val base = if (publicOk) Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        else app.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: app.filesDir
        val dir = File(base, "JefzBrowser").apply { mkdirs() }
        var target = File(dir, item.fileName)
        var k = 1
        while (target.exists()) {
            val stem = item.fileName.substringBeforeLast('.', item.fileName)
            val ext = item.fileName.substringAfterLast('.', "")
            target = File(dir, if (ext.isEmpty()) "$stem ($k)" else "$stem ($k).$ext")
            k++
        }
        file.copyTo(target, overwrite = false)
        return Uri.fromFile(target).toString()
    }

    private fun notifyDone(item: DownloadItem, ok: Boolean) {
        try {
            val pi = PendingIntent.getActivity(
                app, item.id.toInt(),
                Intent(app, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(EXTRA_OPEN, item.id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(app, CH_DONE)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(if (ok) "Unduhan selesai" else "Unduhan gagal")
                .setContentText(item.fileName)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(app).notify(100000 + (item.id % 100000).toInt(), n)
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }
}
