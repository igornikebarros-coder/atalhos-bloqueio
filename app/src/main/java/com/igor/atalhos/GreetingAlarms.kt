package com.igor.atalhos

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/** Agenda atualizações inexatas da saudação às 05:00, 12:00 e 18:00 (sem alarme exato). */
object GreetingAlarms {
    const val ACTION = "com.igor.atalhos.GREETING_TICK"
    private const val REQ = 42
    private const val WINDOW_MS = 10 * 60 * 1000L

    fun schedule(ctx: Context, now: LocalDateTime = When.now()) {
        val app = ctx.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            app, REQ,
            Intent(app, GreetingReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.setWindow(AlarmManager.RTC, nextBoundaryMillis(now), WINDOW_MS, pi)
    }

    /** Próximo horário estritamente depois de [now]: 05:00, 12:00 ou 18:00. */
    fun nextBoundaryMillis(now: LocalDateTime = When.now()): Long {
        val today = now.toLocalDate()
        val next = listOf(5, 12, 18).map { today.atTime(it, 0) }.firstOrNull { it.isAfter(now) }
            ?: today.plusDays(1).atTime(5, 0)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}

class GreetingReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val pr = goAsync()
        scope.launch {
            try {
                Widgets.updateAll(app)
                GreetingAlarms.schedule(app)
            } finally {
                pr?.finish()
            }
        }
    }
}

class AtalhosApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        Auth.listen(this)
        GreetingAlarms.schedule(this)
        YearAlarms.schedule(this)
        HealthSyncScheduler.schedulePeriodic(this)
    }
}

/** Agenda a atualização diária do "Progresso do ano" logo depois da meia-noite (inexata, sem alarme exato). */
object YearAlarms {
    const val ACTION = "com.igor.atalhos.YEAR_TICK"
    private const val REQ = 43
    private const val WINDOW_MS = 10 * 60 * 1000L

    fun schedule(ctx: Context, now: LocalDateTime = When.now()) {
        val app = ctx.applicationContext
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            app, REQ,
            Intent(app, YearReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.setWindow(AlarmManager.RTC, nextMidnightMillis(now), WINDOW_MS, pi)
    }

    /** Próxima meia-noite (00:00:30 do dia seguinte), no fuso atual. */
    fun nextMidnightMillis(now: LocalDateTime = When.now()): Long =
        now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

class YearReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val pr = goAsync()
        scope.launch {
            try {
                Widgets.updateAll(app)
                YearAlarms.schedule(app)
            } finally {
                pr?.finish()
            }
        }
    }
}
