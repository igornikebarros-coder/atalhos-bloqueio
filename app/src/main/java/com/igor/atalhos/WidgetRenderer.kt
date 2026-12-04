package com.igor.atalhos

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

/** Monta os RemoteViews. Só usa chamadas seguras em RemoteViews (nada de setInt em métodos não remotáveis). */
object WidgetRenderer {
    const val ICON_PX = 128
    private const val PICK_REQUEST_OFFSET = 1_000_000
    private const val ACCENT = 0xFF0B7A5B.toInt()

    fun contentColor(theme: ResolvedTheme): Int =
        if (theme == ResolvedTheme.CLARO) 0xFF1A1C1E.toInt() else Color.WHITE

    fun bgRes(theme: ResolvedTheme, home: Boolean): Int = when (theme) {
        ResolvedTheme.CLARO -> if (home) R.drawable.bg_home_claro else R.drawable.bg_lock_claro
        ResolvedTheme.ESCURO -> if (home) R.drawable.bg_home_escuro else R.drawable.bg_lock_escuro
        ResolvedTheme.AMOLED -> if (home) R.drawable.bg_home_amoled else R.drawable.bg_lock_amoled
    }

    fun render(
        ctx: Context,
        id: Int,
        cfg: WidgetCfg?,
        kind: Kind,
        theme: ResolvedTheme,
        greet: GreetingState = GreetingState(null),
    ): RemoteViews {
        val src = Apps.source(ctx)
        val rv: RemoteViews
        if (kind.saudacao) {
            rv = RemoteViews(ctx.packageName, R.layout.widget_saudacao)
            rv.setTextViewText(R.id.greeting, greet.text)
            rv.setTextColor(R.id.greeting, contentColor(theme))
            rv.setContentDescription(R.id.greeting, greet.text)
            val open = Intent(ctx, MainActivity::class.java)
                .setData("atalhos://saudacao/$id".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(R.id.root, activity(ctx, PICK_REQUEST_OFFSET + id, open))
            val density = ctx.resources.displayMetrics.density
            val inset = ((14 + 8) * density)
            val wDp = if (kind.home) 160f else 154f
            val hDp = if (kind.home) 72f else 68f
            val availW = (wDp * density - 2 * inset).toInt()
            val availH = ((hDp - 16) * density).toInt() // root 8+8 vertical
            if (dateFits(availW, availH, density, ctx.resources.displayMetrics.scaledDensity)) {
                rv.setTextViewText(R.id.date, greet.date)
                val muted = (contentColor(theme) and 0x00FFFFFF) or 0xB3000000.toInt()
                rv.setTextColor(R.id.date, muted)
                rv.setViewVisibility(R.id.date, android.view.View.VISIBLE)
            } else {
                rv.setViewVisibility(R.id.date, android.view.View.GONE)
            }
        } else if (kind.frase) {
            val text = cfg?.frase?.trim().orEmpty()
            if (text.isEmpty()) {
                rv = empty(ctx, id, ctx.getString(R.string.tap_to_write), FraseActivity::class.java, kind.wide)
            } else {
                rv = RemoteViews(ctx.packageName, R.layout.widget_frase)
                rv.setTextViewText(R.id.frase, text)
                rv.setTextColor(R.id.frase, contentColor(theme))
                rv.setOnClickPendingIntent(R.id.root, editFrase(ctx, id))
            }
        } else {
            val launch = cfg?.pkg?.let { src.launchIntent(it) }
            val icon = cfg?.let { iconBitmap(ctx, it, theme, ICON_PX) }
            if (cfg?.pkg == null || launch == null || icon == null) {
                rv = empty(ctx, id, ctx.getString(R.string.tap_to_choose), PickerActivity::class.java, kind.wide)
            } else {
                val label = src.label(cfg.pkg) ?: cfg.pkg
                rv = RemoteViews(ctx.packageName, if (kind.wide) R.layout.widget_2x1 else R.layout.widget_1x1)
                rv.setImageViewBitmap(R.id.icon, icon)
                rv.setContentDescription(R.id.icon, label)
                if (kind.wide) {
                    rv.setTextViewText(R.id.label, label)
                    rv.setTextColor(R.id.label, contentColor(theme))
                }
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, id, launch))
            }
        }
        rv.setInt(R.id.root, "setBackgroundResource", bgRes(theme, kind.home))
        if (rv.layoutId == R.layout.widget_empty) {
            rv.setTextColor(R.id.hint, contentColor(theme))
            // plus pode estar GONE no 1x1, mas setTextColor é seguro
            rv.setTextColor(R.id.plus, contentColor(theme))
        }
        return rv
    }

    private fun empty(ctx: Context, id: Int, hint: String, cls: Class<*>, wide: Boolean): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_empty)
        rv.setTextViewText(R.id.hint, hint)
        val pick = Intent(ctx, cls)
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .setData("atalhos://pick/$id".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        rv.setOnClickPendingIntent(R.id.root, activity(ctx, PICK_REQUEST_OFFSET + id, pick))
        if (!wide) rv.setViewVisibility(R.id.plus, android.view.View.GONE)
        return rv
    }

    private fun editFrase(ctx: Context, id: Int): PendingIntent {
        val i = Intent(ctx, FraseActivity::class.java)
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .setData("atalhos://frase/$id".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return activity(ctx, PICK_REQUEST_OFFSET + id, i)
    }

    private fun activity(ctx: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(ctx, request, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** Ícone que o widget mostra (app, galeria interna ou foto), já no tamanho certo. */
    fun iconBitmap(ctx: Context, cfg: WidgetCfg, theme: ResolvedTheme, px: Int): Bitmap? {
        val tint = contentColor(theme)
        val key = cfg.icon
        return when {
            key.startsWith("sym:") -> {
                val res = BuiltinIcons.byId(key.removePrefix("sym:"))?.res ?: return null
                val d = ContextCompat.getDrawable(ctx, res) ?: return null
                drawBuiltin(d, cfg.mono, tint, px)
            }
            key.startsWith("photo:") -> {
                val f = Store.iconFile(ctx, key.removePrefix("photo:"))
                if (!f.isFile) return null
                val raw = BitmapFactory.decodeFile(f.absolutePath) ?: return null
                val scaled = Bitmap.createScaledBitmap(raw, px, px, true)
                if (cfg.mono) tintBitmap(scaled, tint) else scaled
            }
            else -> {
                val pkg = cfg.pkg ?: return null
                loadIcon(Apps.source(ctx).icon(pkg), cfg.mono, px, tint)
            }
        }
    }

    fun drawBuiltin(d: Drawable, mono: Boolean, tint: Int, px: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        if (!mono) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ACCENT }
            c.drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), px * 0.22f, px * 0.22f, paint)
            c.drawBitmap(vectorToTinted(d, px, Color.WHITE, 0.18f), 0f, 0f, null)
        } else {
            c.drawBitmap(vectorToTinted(d, px, tint, 0.08f), 0f, 0f, null)
        }
        return out
    }

    private fun vectorToTinted(d: Drawable, px: Int, tint: Int, inset: Float): Bitmap {
        val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val pad = (px * inset).toInt()
        d.mutate()
        d.setBounds(pad, pad, px - pad, px - pad)
        d.draw(Canvas(tmp))
        return tintBitmap(tmp, tint)
    }

    private fun tintBitmap(src: Bitmap, tint: Int): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
        }
        Canvas(out).drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /** Ícone pequeno (evita estourar o limite de memória dos RemoteViews). */
    fun loadIcon(d: Drawable?, mono: Boolean, px: Int, tint: Int = Color.WHITE): Bitmap? {
        d ?: return null
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        if (!mono) {
            d.setBounds(0, 0, px, px)
            d.draw(Canvas(out))
            return out
        }
        val layer: Drawable = if (d is AdaptiveIconDrawable) {
            (if (Build.VERSION.SDK_INT >= 33) d.monochrome else null) ?: d.foreground ?: d
        } else d
        val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        if (d is AdaptiveIconDrawable) {
            val o = px / 4
            layer.setBounds(-o, -o, px + o, px + o)
        } else {
            layer.setBounds(0, 0, px, px)
        }
        layer.draw(Canvas(tmp))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN) }
        Canvas(out).drawBitmap(tmp, 0f, 0f, paint)
        tmp.recycle()
        return out
    }
}
