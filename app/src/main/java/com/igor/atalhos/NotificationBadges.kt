package com.igor.atalhos

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Representação leve e testável de uma notificação ativa. */
data class NotifInfo(
    val pkg: String,
    val groupKey: String? = null,
    val isGroupSummary: Boolean = false,
    val isOngoing: Boolean = false,
    val number: Int = 0,
)

/** Contagem precisa de notificações ativas por pacote. */
object NotificationCounter {
    fun countByPackage(items: List<NotifInfo>, ignorePkg: String? = null): Map<String, Int> {
        val filtered = items.filter { n ->
            n.pkg.isNotEmpty() &&
                n.pkg != ignorePkg &&
                !n.isOngoing
        }
        if (filtered.isEmpty()) return emptyMap()

        val result = linkedMapOf<String, Int>()
        val byPkg = filtered.groupBy { it.pkg }
        for ((pkg, list) in byPkg) {
            var total = 0
            val ungrouped = list.filter { it.groupKey.isNullOrEmpty() }
            for (n in ungrouped) {
                total += if (n.isGroupSummary) n.number.coerceAtLeast(1) else 1
            }
            val grouped = list.filter { !it.groupKey.isNullOrEmpty() }.groupBy { it.groupKey!! }
            for ((_, members) in grouped) {
                val children = members.filter { !it.isGroupSummary }
                if (children.isNotEmpty()) {
                    // Conta cada notificação filha sem duplicar o resumo do grupo.
                    total += children.size
                } else {
                    // Apenas resumo (sem filhos individuais): usa notification.number ou 1.
                    total += members.maxOfOrNull { it.number.coerceAtLeast(1) } ?: 0
                }
            }
            if (total > 0) result[pkg] = total
        }
        return result
    }
}

/** Armazena estado e contagens ao vivo das notificações por pacote. */
object NotificationBadges {
    private const val PREFS = "atalhos_notifications"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_COUNTS = "counts"

    @Volatile
    private var countsCache: Map<String, Int>? = null

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_ENABLED, true)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** Verifica se o serviço de acesso às notificações está ativado nas configurações do Android. */
    fun isListenerEnabled(ctx: Context): Boolean {
        val flat = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
        if (flat.isBlank()) return false
        val full = ComponentName(ctx, AtalhosNotificationListener::class.java).flattenToString()
        val short = ComponentName(ctx, AtalhosNotificationListener::class.java).flattenToShortString()
        return flat.split(':').any { entry ->
            entry == full || entry == short ||
                (entry.contains(ctx.packageName) && entry.contains("AtalhosNotificationListener"))
        }
    }

    fun counts(ctx: Context): Map<String, Int> {
        countsCache?.let { return it }
        val raw = prefs(ctx).getString(KEY_COUNTS, null).orEmpty()
        val parsed = deserialize(raw)
        countsCache = parsed
        return parsed
    }

    fun badgeCount(ctx: Context, pkg: String?): Int {
        if (pkg.isNullOrEmpty() || !isEnabled(ctx)) return 0
        return counts(ctx)[pkg] ?: 0
    }

    /** Salva as contagens; retorna true se houve alteração em relação ao estado anterior. */
    fun saveCounts(ctx: Context, next: Map<String, Int>): Boolean {
        val prev = counts(ctx)
        if (prev == next) return false
        countsCache = next
        prefs(ctx).edit().putString(KEY_COUNTS, serialize(next)).apply()
        return true
    }

    fun clear(ctx: Context) {
        countsCache = emptyMap()
        prefs(ctx).edit().remove(KEY_COUNTS).apply()
    }

    private fun serialize(map: Map<String, Int>): String =
        map.entries.filter { it.value > 0 }.joinToString("\n") { "${it.key}=${it.value}" }

    private fun deserialize(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        val out = linkedMapOf<String, Int>()
        raw.lineSequence().forEach { line ->
            val eq = line.indexOf('=')
            if (eq > 0) {
                val pkg = line.substring(0, eq).trim()
                val cnt = line.substring(eq + 1).trim().toIntOrNull() ?: 0
                if (pkg.isNotEmpty() && cnt > 0) out[pkg] = cnt
            }
        }
        return out
    }
}

/**
 * Sobrepõe um selo minimalista de contagem no canto superior direito do ícone do atalho.
 * Quando count <= 0, devolve o bitmap original intacto (zero alteração visual).
 */
object NotificationBadgeRenderer {
    private const val HOME_BADGE_BG = 0xFFE53935.toInt()
    private const val HOME_BADGE_RING = 0xCC121318.toInt()

    fun formatCount(count: Int): String = when {
        count <= 0 -> ""
        count > 99 -> "99+"
        else -> count.toString()
    }

    fun overlay(icon: Bitmap, count: Int, home: Boolean): Bitmap {
        if (count <= 0) return icon
        val label = formatCount(count)
        val w = icon.width
        val h = icon.height
        val size = minOf(w, h).toFloat()

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawBitmap(icon, 0f, 0f, null)

        val bh = (size * 0.36f).coerceAtLeast(18f)
        val bw = when (label.length) {
            1 -> bh
            2 -> bh * 1.24f
            else -> bh * 1.48f
        }
        val margin = size * 0.02f
        val right = w - margin
        val top = margin
        val left = (right - bw).coerceAtLeast(0f)
        val bottom = (top + bh).coerceAtMost(h.toFloat())
        val rect = RectF(left, top, right, bottom)
        val radius = bh / 2f

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = when (label.length) {
                1 -> bh * 0.64f
                2 -> bh * 0.58f
                else -> bh * 0.50f
            }
        }
        val fm = textPaint.fontMetrics
        val textX = rect.centerX()
        val textY = rect.centerY() - (fm.ascent + fm.descent) / 2f

        if (!home) {
            // Tela de bloqueio (monocromático One UI): halo recortado + pílula branca + número vazado nítido.
            val gap = (size * 0.03f).coerceAtLeast(2f)
            val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            val haloRect = RectF(rect.left - gap, rect.top - gap, rect.right + gap, rect.bottom + gap)
            c.drawRoundRect(haloRect, radius + gap, radius + gap, clearPaint)

            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            c.drawRoundRect(rect, radius, radius, pillPaint)

            textPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            c.drawText(label, textX, textY, textPaint)
        } else {
            // Tela inicial: anel sutil para destaque em qualquer ícone + pílula vermelha + número branco.
            val ring = (size * 0.022f).coerceAtLeast(1.5f)
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = HOME_BADGE_RING
                style = Paint.Style.FILL
            }
            val ringRect = RectF(rect.left - ring, rect.top - ring, rect.right + ring, rect.bottom + ring)
            c.drawRoundRect(ringRect, radius + ring, radius + ring, ringPaint)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = HOME_BADGE_BG
                style = Paint.Style.FILL
            }
            c.drawRoundRect(rect, radius, radius, bgPaint)

            textPaint.color = Color.WHITE
            c.drawText(label, textX, textY, textPaint)
        }
        return out
    }
}

/** Ouve notificações do sistema e atualiza os widgets de aplicativos em tempo real. */
class AtalhosNotificationListener : NotificationListenerService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshRunnable = Runnable { syncActiveNotifications(forceRefresh = false) }
    private val initialRunnable = Runnable { syncActiveNotifications(forceRefresh = true) }

    override fun onListenerConnected() {
        super.onListenerConnected()
        schedule(force = true)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        schedule(force = false)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        schedule(force = false)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.removeCallbacks(initialRunnable)
        NotificationBadges.clear(applicationContext)
        scope.launch {
            try { Widgets.updateShortcuts(applicationContext) } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.removeCallbacks(initialRunnable)
        scope.cancel()
        super.onDestroy()
    }

    private fun schedule(force: Boolean) {
        mainHandler.removeCallbacks(refreshRunnable)
        mainHandler.removeCallbacks(initialRunnable)
        mainHandler.postDelayed(if (force) initialRunnable else refreshRunnable, DEBOUNCE_MS)
    }

    private fun syncActiveNotifications(forceRefresh: Boolean) {
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (_: Exception) {
            return
        }
        val items = active.map { sbn ->
            val n = sbn.notification
            val flags = n?.flags ?: 0
            val ongoing = sbn.isOngoing ||
                (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
                (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
            val summary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
            val group = n?.group?.takeIf { it.isNotEmpty() } ?: sbn.groupKey?.takeIf { sbn.isGroup }
            NotifInfo(
                pkg = sbn.packageName.orEmpty(),
                groupKey = group,
                isGroupSummary = summary,
                isOngoing = ongoing,
                number = n?.number ?: 0,
            )
        }
        val counts = NotificationCounter.countByPackage(items, ignorePkg = packageName)
        val changed = NotificationBadges.saveCounts(applicationContext, counts)
        if (changed || forceRefresh) {
            scope.launch {
                try { Widgets.updateShortcuts(applicationContext) } catch (_: Exception) {}
            }
        }
    }

    companion object {
        private const val DEBOUNCE_MS = 150L
    }
}
