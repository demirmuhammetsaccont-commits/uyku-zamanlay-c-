package com.example.uykuzamanlayici

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast

class TimerService : Service() {

    companion object {
        const val ACTION_START = "com.example.uykuzamanlayici.START"
        const val ACTION_CANCEL = "com.example.uykuzamanlayici.CANCEL"
        const val EXTRA_MINUTES = "minutes"
        private const val CHANNEL_ID = "timer"
        private const val NOTIF_ID = 1

        /** SystemClock.elapsedRealtime() cinsinden bitiş zamanı; 0 = zamanlayıcı kapalı. */
        @Volatile
        var endTimeMillis: Long = 0L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastShownMinute = -1L
    private var warned = false

    private val tick = object : Runnable {
        override fun run() {
            val remaining = endTimeMillis - SystemClock.elapsedRealtime()
            if (remaining <= 0) {
                fire()
                return
            }
            val minute = (remaining + 59_999) / 60_000
            if (minute != lastShownMinute) {
                lastShownMinute = minute
                getSystemService(NotificationManager::class.java)
                    .notify(NOTIF_ID, buildNotification(remaining))
            }
            if (!warned && remaining <= 60_000) {
                warned = true
                Toast.makeText(applicationContext, "1 dakika sonra kapanacak", Toast.LENGTH_LONG).show()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL_ID, "Zamanlayıcı", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 60).coerceIn(1, 600)
                endTimeMillis = SystemClock.elapsedRealtime() + minutes * 60_000L
                lastShownMinute = -1L
                warned = false
                startForeground(NOTIF_ID, buildNotification(minutes * 60_000L))
                handler.removeCallbacks(tick)
                handler.post(tick)
            }
            else -> cancelTimer()
        }
        return START_NOT_STICKY
    }

    private fun cancelTimer() {
        handler.removeCallbacks(tick)
        endTimeMillis = 0L
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fire() {
        endTimeMillis = 0L
        val mode = getSharedPreferences("uyku", MODE_PRIVATE)
            .getInt("mode", SleepAccessibilityService.MODE_POWER_OFF)
        SleepAccessibilityService.instance?.shutdown(mode)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun buildNotification(remainingMs: Long): Notification {
        val min = (remainingMs + 59_999) / 60_000
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val cancel = PendingIntent.getService(
            this, 1,
            Intent(this, TimerService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Uyku zamanlayıcı")
            .setContentText("$min dk sonra kapanacak")
            .setContentIntent(open)
            .addAction(0, "İptal", cancel)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
