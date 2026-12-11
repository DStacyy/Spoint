package com.belajar.spoint.tracking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.belajar.spoint.MainActivity
import com.belajar.spoint.R
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.WorkoutState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class WorkoutForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Spoint::WorkoutWakeLock")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTrackingService()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val notification = buildNotification("Memulai sesi olahraga...", "")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                if (wakeLock?.isHeld == false) {
                    wakeLock?.acquire(6 * 60 * 60 * 1000L)
                }
                observeSnapshot()
            }
        }
        return START_STICKY
    }

    private fun observeSnapshot() {
        collectorJob?.cancel()
        val engine = WorkoutTrackerEngine.getInstance(applicationContext)
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        collectorJob = serviceScope.launch {
            engine.snapshot.collectLatest { snap ->
                if (snap.state == WorkoutState.IDLE) {
                    stopTrackingService()
                    return@collectLatest
                }
                val statusLabel = when (snap.state) {
                    WorkoutState.RUNNING -> if (snap.lockModeEnabled) "Aktif • Terkunci" else "Aktif"
                    WorkoutState.PAUSED_AUTO -> "Auto-Pause (Diam)"
                    WorkoutState.PAUSED_MANUAL -> "Dijeda"
                    WorkoutState.IDLE -> "Selesai"
                }
                val title = "Spoint • ${snap.sportType.label} ($statusLabel)"
                val text = "${Formatters.formatDistanceKm(snap.distanceMeters)} km  •  ${Formatters.formatDuration(snap.movingSeconds)}"
                manager.notify(NOTIFICATION_ID, buildNotification(title, text))
            }
        }
    }

    private fun stopTrackingService() {
        collectorJob?.cancel()
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (wakeLock?.isHeld == true) {
            runCatching { wakeLock?.release() }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(title: String, content: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pelacakan Olahraga Spoint",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan progres olahraga saat layar terkunci"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "spoint_workout_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.belajar.spoint.ACTION_START"
        const val ACTION_STOP = "com.belajar.spoint.ACTION_STOP"

        fun start(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
