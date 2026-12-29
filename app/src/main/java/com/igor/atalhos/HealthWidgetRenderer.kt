package com.igor.atalhos

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class HealthWidgetType {
    SUMMARY_2X1,
    STEPS_1X1,
    STEPS_2X1,
    HEART_1X1,
    SLEEP_2X1,
    CALORIES_2X1,
    HYDRATION_2X1,
    VITALS_2X1,
}

object HealthWidgetRenderer {

    const val EXTRA_OPEN_HEALTH = "com.igor.atalhos.OPEN_HEALTH"
    private val PT_BR = Locale("pt", "BR")
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    fun formatInt(v: Long): String = NumberFormat.getIntegerInstance(PT_BR).format(v)

    fun formatCompactSteps(steps: Long): String = when {
        steps >= 10000L -> String.format(PT_BR, "%.0fk", steps / 1000.0)
        steps >= 1000L -> String.format(PT_BR, "%.1fk", steps / 1000.0)
        else -> steps.toString()
    }

    fun formatDuration(totalMin: Int): String {
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "${h}h ${m.toString().padStart(2, '0')}m" else "${m}m"
    }

    fun formatShortDuration(totalMin: Int): String {
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            h > 0 && m > 0 -> "${h}h${m.toString().padStart(2, '0')}"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun render(ctx: Context, widgetId: Int, type: HealthWidgetType, s: HealthSnapshot): RemoteViews {
        val rv = when (type) {
            HealthWidgetType.SUMMARY_2X1 -> renderSummary(ctx, s)
            HealthWidgetType.STEPS_1X1 -> renderSteps1x1(ctx, s)
            HealthWidgetType.STEPS_2X1 -> renderSteps2x1(ctx, s)
            HealthWidgetType.HEART_1X1 -> renderHeart1x1(ctx, s)
            HealthWidgetType.SLEEP_2X1 -> renderSleep2x1(ctx, s)
            HealthWidgetType.CALORIES_2X1 -> renderCalories2x1(ctx, s)
            HealthWidgetType.HYDRATION_2X1 -> renderHydration2x1(ctx, s)
            HealthWidgetType.VITALS_2X1 -> renderVitals2x1(ctx, s)
        }
        rv.setOnClickPendingIntent(R.id.root, tapPendingIntent(ctx, widgetId, s.hasAnyPermission))
        return rv
    }

    private fun tapPendingIntent(ctx: Context, widgetId: Int, connected: Boolean): PendingIntent {
        val reqCode = 70000 + widgetId
        return if (!connected) {
            val intent = Intent(ctx, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_HEALTH, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            PendingIntent.getActivity(ctx, reqCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        } else {
            val intent = Intent(ctx, HealthSyncReceiver::class.java).apply {
                action = HealthSyncScheduler.ACTION_HEALTH_REFRESH
            }
            PendingIntent.getBroadcast(ctx, reqCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }

    private fun renderSummary(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_summary)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)
        rv.setTextViewText(R.id.val_steps, formatInt(s.steps))
        rv.setTextViewText(R.id.val_bpm, s.heartRateBpm?.toString() ?: "—")
        rv.setTextViewText(R.id.val_kcal, if (s.displayCaloriesKcal > 0) formatInt(s.displayCaloriesKcal.toLong()) else "0")
        return rv
    }

    private fun renderSteps1x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_steps_1x1)
        if (!s.hasAnyPermission) {
            rv.setImageViewBitmap(R.id.steps_ring, drawProgressRing(0f))
            rv.setTextViewText(R.id.val_steps, "—")
            rv.setTextViewText(R.id.lbl_sub, "Saúde")
            return rv
        }
        val pct = (s.stepProgress * 100f).roundToInt()
        rv.setImageViewBitmap(R.id.steps_ring, drawProgressRing(s.stepProgress))
        rv.setTextViewText(R.id.val_steps, formatCompactSteps(s.steps))
        rv.setTextViewText(R.id.lbl_sub, "$pct%")
        return rv
    }

    private fun renderSteps2x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_steps_2x1)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)
        val pct = (s.stepProgress * 100f).roundToInt()
        rv.setTextViewText(R.id.val_steps, "${formatInt(s.steps)} passos")
        rv.setTextViewText(R.id.val_pct, "$pct%")
        rv.setImageViewBitmap(R.id.progress_bar, drawProgressBar(s.stepProgress))
        rv.setTextViewText(R.id.lbl_goal, "Meta ${formatInt(s.stepGoal.toLong())}")
        return rv
    }

    private fun renderHeart1x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_heart)
        if (!s.hasAnyPermission) {
            rv.setTextViewText(R.id.val_bpm, "—")
            rv.setTextViewText(R.id.lbl_time, "Saúde")
            return rv
        }
        val bpmText = s.heartRateBpm?.toString() ?: "—"
        val sub = s.heartRateTimeMs?.let { ms ->
            val hhmm = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(TIME_FMT)
            "bpm · $hhmm"
        } ?: "bpm"
        rv.setTextViewText(R.id.val_bpm, bpmText)
        rv.setTextViewText(R.id.lbl_time, sub)
        return rv
    }

    private fun renderSleep2x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_sleep)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)
        val total = s.sleepTotalMinutes
        if (total == null || total <= 0) {
            rv.setTextViewText(R.id.val_sleep, "—")
            rv.setTextViewText(R.id.lbl_stages, "Sem registro de sono")
            return rv
        }
        rv.setTextViewText(R.id.val_sleep, formatDuration(total))
        val parts = mutableListOf<String>()
        if (s.sleepLightMinutes > 0) parts += "L ${formatShortDuration(s.sleepLightMinutes)}"
        if (s.sleepDeepMinutes > 0) parts += "P ${formatShortDuration(s.sleepDeepMinutes)}"
        if (s.sleepRemMinutes > 0) parts += "R ${formatShortDuration(s.sleepRemMinutes)}"
        rv.setTextViewText(R.id.lbl_stages, if (parts.isNotEmpty()) parts.joinToString(" · ") else "Última noite")
        return rv
    }

    private fun renderCalories2x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_calories)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)
        rv.setTextViewText(R.id.val_kcal, "${formatInt(s.displayCaloriesKcal.toLong())} kcal")
        rv.setTextViewText(R.id.val_dist, String.format(PT_BR, "%.1f km", s.distanceKm))
        return rv
    }

    private fun renderHydration2x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_hydration)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)
        rv.setTextViewText(R.id.val_water, "${formatInt(s.hydrationMl.toLong())} ml")
        rv.setImageViewBitmap(R.id.water_bar, drawProgressBar(s.hydrationProgress, widthPx = 220, heightPx = 14))
        rv.setTextViewText(R.id.lbl_water_goal, "Meta ${formatInt(s.hydrationGoalMl.toLong())} ml")
        rv.setTextViewText(R.id.val_spo2, s.spo2Percent?.let { "$it%" } ?: "—")
        return rv
    }

    private fun renderVitals2x1(ctx: Context, s: HealthSnapshot): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_health_vitals)
        if (!s.hasAnyPermission) {
            rv.setViewVisibility(R.id.content, View.GONE)
            rv.setViewVisibility(R.id.connect_prompt, View.VISIBLE)
            return rv
        }
        rv.setViewVisibility(R.id.content, View.VISIBLE)
        rv.setViewVisibility(R.id.connect_prompt, View.GONE)

        val v1 = "BPM ${s.heartRateBpm?.toString() ?: "—"}"
        val v2 = "SpO₂ ${s.spo2Percent?.let { "$it%" } ?: "—"}"

        val hasResp = s.respiratoryRate != null
        val hasBp = s.bpSystolic != null && s.bpDiastolic != null
        val hasTemp = s.bodyTempC != null

        val v3: String
        val v4: String
        if (hasResp) {
            v3 = "Resp ${s.respiratoryRate} rpm"
            v4 = when {
                hasBp -> "PA ${s.bpSystolic}/${s.bpDiastolic}"
                hasTemp -> String.format(PT_BR, "Temp %.1f°C", s.bodyTempC)
                else -> "PA —"
            }
        } else if (hasTemp && !hasBp) {
            v3 = String.format(PT_BR, "Temp %.1f°C", s.bodyTempC)
            v4 = "PA —"
        } else if (hasTemp && hasBp) {
            v3 = String.format(PT_BR, "Temp %.1f°C", s.bodyTempC)
            v4 = "PA ${s.bpSystolic}/${s.bpDiastolic}"
        } else {
            v3 = "Resp —"
            v4 = if (hasBp) "PA ${s.bpSystolic}/${s.bpDiastolic}" else "PA —"
        }

        rv.setTextViewText(R.id.vital_1, v1)
        rv.setTextViewText(R.id.vital_2, v2)
        rv.setTextViewText(R.id.vital_3, v3)
        rv.setTextViewText(R.id.vital_4, v4)
        return rv
    }

    /** Anel de progresso minimalista branco para widget 1x1 de Passos. */
    fun drawProgressRing(progress: Float, sizePx: Int = 144): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = sizePx * 0.085f
        val inset = stroke / 2f + 4f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.argb(64, 255, 255, 255)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = Color.WHITE
        }
        canvas.drawOval(rect, trackPaint)
        val sweep = (progress.coerceIn(0f, 1f) * 360f)
        if (sweep > 0.5f) {
            canvas.drawArc(rect, -90f, sweep, false, fillPaint)
        }
        return bmp
    }

    /** Barra de progresso pílula branca minimalista para widgets 2x1. */
    fun drawProgressBar(progress: Float, widthPx: Int = 320, heightPx: Int = 16): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val r = heightPx / 2f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(64, 255, 255, 255)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), r, r, trackPaint)
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.005f) {
            val fillW = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            canvas.drawRoundRect(RectF(0f, 0f, fillW, heightPx.toFloat()), r, r, fillPaint)
        }
        return bmp
    }

    fun summaryLineFor(type: HealthWidgetType, s: HealthSnapshot): String {
        if (!s.hasAnyPermission) return "Toque para conectar ao Health Connect"
        return when (type) {
            HealthWidgetType.SUMMARY_2X1 ->
                "${formatInt(s.steps)} passos · ${s.heartRateBpm ?: "—"} bpm · ${s.displayCaloriesKcal} kcal"
            HealthWidgetType.STEPS_1X1, HealthWidgetType.STEPS_2X1 ->
                "${formatInt(s.steps)} / ${formatInt(s.stepGoal.toLong())} passos (${(s.stepProgress * 100f).roundToInt()}%)"
            HealthWidgetType.HEART_1X1 ->
                s.heartRateBpm?.let { "$it bpm" } ?: "Sem medição recente"
            HealthWidgetType.SLEEP_2X1 ->
                s.sleepTotalMinutes?.let { formatDuration(it) } ?: "Sem registro de sono"
            HealthWidgetType.CALORIES_2X1 ->
                String.format(PT_BR, "%s kcal · %.1f km", formatInt(s.displayCaloriesKcal.toLong()), s.distanceKm)
            HealthWidgetType.HYDRATION_2X1 ->
                "${formatInt(s.hydrationMl.toLong())} ml · SpO₂ ${s.spo2Percent?.let { "$it%" } ?: "—"}"
            HealthWidgetType.VITALS_2X1 ->
                "BPM ${s.heartRateBpm ?: "—"} · SpO₂ ${s.spo2Percent?.let { "$it%" } ?: "—"}"
        }
    }
}
