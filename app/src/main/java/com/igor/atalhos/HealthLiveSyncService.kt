package com.igor.atalhos

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class HealthLiveSyncService : Service(), SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null
    private var sensorManager: SensorManager? = null
    private var lastStepSyncMs = 0L
    private var screenReceiverRegistered = false
    private var lastNotifSummary = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            triggerSyncNow()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running.set(true)
        ensureChannel()
        if (!promoteForeground(HealthPrefs.loadSnapshot(this))) {
            stopSelf()
            return
        }
        registerScreenEvents()
        registerStepSensor()
        startPolling()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!HealthPrefs.liveSyncEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        triggerSyncNow()
        return START_STICKY
    }

    override fun onDestroy() {
        running.set(false)
        pollJob?.cancel()
        try {
            if (screenReceiverRegistered) {
                unregisterReceiver(screenReceiver)
                screenReceiverRegistered = false
            }
        } catch (_: Throwable) {}
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {}
        scope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Saúde ao vivo",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Mantém os widgets do Samsung Health atualizados em tempo real."
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(s: HealthSnapshot): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            9001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = if (s.hasAnyPermission) {
            val bpm = s.heartRateBpm?.let { " · $it bpm" } ?: ""
            "${HealthWidgetRenderer.formatInt(s.steps)} passos$bpm"
        } else {
            "Aguardando conexão com o Health Connect"
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_health_heart)
            .setContentTitle("Atalhos · Saúde ao vivo")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openIntent)
            .build()
    }

    private fun promoteForeground(s: HealthSnapshot): Boolean = try {
        val notif = buildNotification(s)
        if (Build.VERSION.SDK_INT >= 34) {
            ServiceCompat.startForeground(this, NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(NOTIF_ID, notif)
        }
        true
    } catch (_: Throwable) {
        // No Android 14–16 pode ser bloqueado se sem permissão/em segundo plano; cai no WorkManager.
        false
    }

    private fun registerScreenEvents() {
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenReceiverRegistered = true
        } catch (_: Throwable) {}
    }

    private fun registerStepSensor() {
        try {
            if (Build.VERSION.SDK_INT >= 29 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
            ) return
            val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
            val stepSensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
            sm.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
            sensorManager = sm
        } catch (_: Throwable) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val now = System.currentTimeMillis()
        if (now - lastStepSyncMs >= 3000L) {
            lastStepSyncMs = now
            triggerSyncNow()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                performSync()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun triggerSyncNow() {
        scope.launch { performSync() }
    }

    private suspend fun performSync() {
        if (!HealthPrefs.liveSyncEnabled(this)) {
            stopSelf()
            return
        }
        try {
            val snap = HealthRepository.syncNow(this)
            Widgets.updateAllHealth(this)
            val key = "${snap.steps}|${snap.heartRateBpm}|${snap.hasAnyPermission}"
            if (key != lastNotifSummary) {
                lastNotifSummary = key
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIF_ID, buildNotification(snap))
            }
            if (!snap.hasAnyPermission) {
                stopSelf()
            }
        } catch (_: Throwable) {}
    }

    companion object {
        private const val CHANNEL_ID = "atalhos_health_live"
        private const val NOTIF_ID = 4102
        private const val POLL_INTERVAL_MS = 30_000L
        private val running = AtomicBoolean(false)

        fun isRunning(): Boolean = running.get()

        fun startIfEnabled(ctx: Context) {
            val app = ctx.applicationContext
            if (!HealthPrefs.liveSyncEnabled(app)) return
            val snap = HealthPrefs.loadSnapshot(app)
            if (!snap.hasAnyPermission) return
            try {
                ContextCompat.startForegroundService(app, Intent(app, HealthLiveSyncService::class.java))
            } catch (_: Throwable) {
                // Fallback silencioso para WorkManager + USER_PRESENT.
            }
        }

        fun stop(ctx: Context) {
            try {
                ctx.applicationContext.stopService(Intent(ctx.applicationContext, HealthLiveSyncService::class.java))
            } catch (_: Throwable) {}
        }
    }
}
