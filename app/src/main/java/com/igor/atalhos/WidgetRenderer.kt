package com.igor.atalhos

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.net.toUri

/** Monta os RemoteViews. Só usa chamadas seguras em RemoteViews (nada de setInt em métodos não remotáveis). */
object WidgetRenderer {
    const val ICON_PX = 128
    private const val PICK_REQUEST_OFFSET = 1_000_000

    fun render(ctx: Context, id: Int, cfg: WidgetCfg?, wide: Boolean, home: Boolean): RemoteViews {
        val src = Apps.source(ctx)
        val launch = cfg?.let { src.launchIntent(it.pkg) }
        val icon = cfg?.let { loadIcon(src.icon(it.pkg), it.mono, ICON_PX) }
        val rv: RemoteViews
        if (cfg == null || launch == null || icon == null) {
            rv = RemoteViews(ctx.packageName, R.layout.widget_empty)
            val pick = Intent(ctx, PickerActivity::class.java)
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .setData("atalhos://pick/$id".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(R.id.root, activity(ctx, PICK_REQUEST_OFFSET + id, pick))
            if (!wide) rv.setViewVisibility(R.id.plus, android.view.View.GONE)
        } else {
            val label = src.label(cfg.pkg) ?: cfg.pkg
            rv = RemoteViews(ctx.packageName, if (wide) R.layout.widget_2x1 else R.layout.widget_1x1)
            rv.setImageViewBitmap(R.id.icon, icon)
            rv.setContentDescription(R.id.icon, label)
            if (wide) rv.setTextViewText(R.id.label, label)
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(R.id.root, activity(ctx, id, launch))
        }
        if (home) rv.setInt(R.id.root, "setBackgroundResource", R.drawable.bg_home)
        return rv
    }

    private fun activity(ctx: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getActivity(ctx, request, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** Ícone pequeno (evita estourar o limite de memória dos RemoteViews). */
    fun loadIcon(d: Drawable?, mono: Boolean, px: Int): Bitmap? {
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
            // camadas têm 108dp, a área visível é 72dp no centro
            val o = px / 4
            layer.setBounds(-o, -o, px + o, px + o)
        } else {
            layer.setBounds(0, 0, px, px)
        }
        layer.draw(Canvas(tmp))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN) }
        Canvas(out).drawBitmap(tmp, 0f, 0f, paint)
        tmp.recycle()
        return out
    }
}
