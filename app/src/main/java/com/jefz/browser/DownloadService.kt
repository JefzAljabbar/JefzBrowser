package com.jefz.browser

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DownloadService : Service() {
    private var job: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    private fun build(text: String, progress: Int): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = NotificationCompat.Builder(this, DownloadCenter.channelProgress())
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Jefz Browser")
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (progress in 0..100) b.setProgress(100, progress, false) else b.setProgress(0, 0, true)
        return b.build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val first = build("Menyiapkan unduhan…", -1)
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, first)
        }
        if (job == null) {
            job = scope.launch {
                while (true) {
                    val active = DownloadCenter.items.filter { it.state == DlState.RUNNING || it.state == DlState.QUEUED }
                    if (active.isEmpty()) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    }
                    val total = active.sumOf { maxOf(it.total, 0L) }
                    val done = active.sumOf { it.done }
                    val speed = active.sumOf { it.speed }
                    val pct = if (total > 0) ((done * 100) / total).toInt() else -1
                    val text = "${active.size} unduhan • ${formatSize(speed)}/s"
                    try {
                        NotificationManagerCompat.from(this@DownloadService).notify(1, build(text, pct))
                    } catch (_: SecurityException) {
                    }
                    delay(1000)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }
}
