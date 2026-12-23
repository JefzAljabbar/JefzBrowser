package com.jefz.browser

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/** Pasang APK lewat PackageInstaller supaya hasil/alasan gagalnya selalu terlihat. */
object ApkInstaller {
    private val busy = AtomicBoolean(false)

    fun install(ctx: Context, uri: Uri) {
        if (!busy.compareAndSet(false, true)) {
            toast(ctx, "Sedang menyiapkan pemasangan…")
            return
        }
        toast(ctx, "Menyiapkan pemasangan… file besar butuh beberapa detik")
        CoroutineScope(Dispatchers.IO).launch {
            val installer = ctx.packageManager.packageInstaller
            var id = -1
            try {
                id = installer.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
                installer.openSession(id).use { session ->
                    ctx.contentResolver.openInputStream(uri)!!.use { input ->
                        session.openWrite("base.apk", 0, -1).use { out ->
                            input.copyTo(out, 256 * 1024)
                            session.fsync(out)
                        }
                    }
                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                    val pi = PendingIntent.getBroadcast(ctx, id, Intent(ctx, InstallReceiver::class.java), flags)
                    session.commit(pi.intentSender)
                }
            } catch (e: Exception) {
                if (id >= 0) runCatching { installer.abandonSession(id) }
                withContext(Dispatchers.Main) { toast(ctx, "Gagal memasang: ${e.message ?: e.javaClass.simpleName}") }
            } finally {
                busy.set(false)
            }
        }
    }

    fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
}

class InstallReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val msg = when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                return
            }
            PackageInstaller.STATUS_SUCCESS -> "Aplikasi berhasil dipasang"
            PackageInstaller.STATUS_FAILURE_ABORTED -> "Pemasangan dibatalkan"
            PackageInstaller.STATUS_FAILURE_CONFLICT -> "Bentrok dengan versi yang sudah terpasang (tanda tangan beda). Hapus yang lama dulu"
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK tidak cocok dengan HP ini (arsitektur/versi Android)"
            PackageInstaller.STATUS_FAILURE_STORAGE -> "Memori HP tidak cukup"
            PackageInstaller.STATUS_FAILURE_INVALID -> "APK tidak valid atau hanya potongan split APK"
            PackageInstaller.STATUS_FAILURE_BLOCKED -> "Diblokir sistem / Play Protect"
            else -> "Gagal memasang"
        }
        ApkInstaller.toast(context, if (msg.startsWith("Aplikasi") || detail.isBlank()) msg else "$msg\n$detail")
    }
}
