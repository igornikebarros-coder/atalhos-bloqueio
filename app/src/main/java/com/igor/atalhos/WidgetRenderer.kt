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

    /** Cor do texto/ícone mono na tela inicial (o bloqueio é sempre branco, como no v1.0.0). */
    fun contentColor(theme: ResolvedTheme): Int =
        if (theme == ResolvedTheme.CLARO) 0xFF1A1C1E.toInt() else Color.WHITE

    fun fgColor(theme: ResolvedTheme, home: Boolean): Int =
        if (home) contentColor(theme) else Color.WHITE

    fun bgRes(theme: ResolvedTheme): Int = when (theme) {
        ResolvedTheme.CLARO -> R.drawable.bg_home_claro
        ResolvedTheme.ESCURO -> R.drawable.bg_home_escuro
        ResolvedTheme.AMOLED -> R.drawable.bg_home_amoled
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
        if (kind.year) {
            rv = yearViews(ctx, id, kind, theme)
        } else if (kind.saudacao) {
            rv = RemoteViews(ctx.packageName, R.layout.widget_saudacao)
            rv.setTextViewText(R.id.greeting, greet.text)
            rv.setTextColor(R.id.greeting, fgColor(theme, kind.home))
            rv.setContentDescription(R.id.greeting, greet.text)
            val open = Intent(ctx, MainActivity::class.java)
                .setData("atalhos://saudacao/$id".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            rv.setOnClickPendingIntent(R.id.root, activity(ctx, PICK_REQUEST_OFFSET + id, open))
        } else if (kind.frase) {
            val text = cfg?.frase?.trim().orEmpty()
            if (text.isEmpty()) {
                rv = empty(ctx, id, ctx.getString(R.string.tap_to_write), FraseActivity::class.java, kind.wide)
            } else {
                rv = RemoteViews(ctx.packageName, R.layout.widget_frase)
                rv.setTextViewText(R.id.frase, text)
                rv.setTextColor(R.id.frase, fgColor(theme, kind.home))
                rv.setOnClickPendingIntent(R.id.root, editFrase(ctx, id))
            }
        } else {
            val launch = cfg?.pkg?.let { src.launchIntent(it) }
            val icon = cfg?.let { iconBitmap(ctx, it, theme, ICON_PX, kind.home) }
            if (cfg?.pkg == null || launch == null || icon == null) {
                rv = empty(ctx, id, ctx.getString(R.string.tap_to_choose), PickerActivity::class.java, kind.wide)
            } else {
                val label = src.label(cfg.pkg) ?: cfg.pkg
                val notifCount = NotificationBadges.badgeCount(ctx, cfg.pkg)
                val badgedIcon = NotificationBadgeRenderer.overlay(icon, notifCount, kind.home)
                val contentDesc = if (notifCount > 0) "$label, $notifCount notificações" else label
                rv = RemoteViews(ctx.packageName, if (kind.wide) R.layout.widget_2x1 else R.layout.widget_1x1)
                rv.setImageViewBitmap(R.id.icon, badgedIcon)
                rv.setContentDescription(R.id.icon, contentDesc)
                if (kind.wide) {
                    rv.setTextViewText(R.id.label, label)
                    rv.setTextColor(R.id.label, fgColor(theme, kind.home))
                }
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                rv.setOnClickPendingIntent(R.id.root, activity(ctx, id, launch))
            }
        }
        // Tela inicial: fundo do tema. Bloqueio: root transparente para a pílula com blur nativo do One UI (v1.0.0).
        if (kind.home) rv.setInt(R.id.root, "setBackgroundResource", bgRes(theme))
        if (rv.layoutId == R.layout.widget_empty) {
            rv.setTextColor(R.id.hint, fgColor(theme, kind.home))
            rv.setTextColor(R.id.plus, fgColor(theme, kind.home))
        }
        return rv
    }

    private fun yearViews(ctx: Context, id: Int, kind: Kind, theme: ResolvedTheme): RemoteViews {
        val yp = yearProgress(When.now().toLocalDate())
        val open = Intent(ctx, MainActivity::class.java)
            .setData("atalhos://year/$id".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val click = activity(ctx, PICK_REQUEST_OFFSET + id, open)
        if (!kind.home) {
            // Bloqueio: root transparente (blur nativo do One UI), tudo branco.
            val rv = RemoteViews(ctx.packageName, R.layout.widget_year_lock)
            rv.setTextViewText(R.id.year_text, yp.lockText)
            rv.setTextColor(R.id.year_text, Color.WHITE)
            // Tira de pontos: um por semana (53), 18 colunas x 3 linhas; decorridas branco sólido, restantes branco ~30%.
            rv.setImageViewBitmap(R.id.year_lock_dots, YearDots.weeks(540, 90, yp.weeksInYear, yp.elapsedWeeks, Color.WHITE, 0x4DFFFFFF))
            rv.setContentDescription(R.id.root, "Progresso do ano: ${yp.lockText}")
            rv.setOnClickPendingIntent(R.id.root, click)
            return rv
        }
        val rv = RemoteViews(ctx.packageName, R.layout.widget_year_home)
        val light = theme == ResolvedTheme.CLARO
        val header = if (light) 0xFF5C5F66.toInt() else 0xFFB8B8B8.toInt()
        val done = if (light) 0xFF1A1C1E.toInt() else Color.WHITE
        val todo = if (light) 0xFFC9CCD4.toInt() else 0xFF3A3A3A.toInt()
        rv.setTextViewText(R.id.year_label, yp.yearText)
        rv.setTextViewText(R.id.year_percent, yp.percentText)
        rv.setTextColor(R.id.year_label, header)
        rv.setTextColor(R.id.year_percent, header)
        rv.setImageViewBitmap(R.id.year_dots, YearDots.grid(600, 520, yp.daysInYear, yp.dayOfYear, done, todo))
        rv.setContentDescription(R.id.root, "Progresso do ano ${yp.year}: ${yp.percentText}")
        rv.setOnClickPendingIntent(R.id.root, click)
        rv.setInt(R.id.root, "setBackgroundResource", bgRes(theme))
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
    fun iconBitmap(ctx: Context, cfg: WidgetCfg, theme: ResolvedTheme, px: Int, home: Boolean = true): Bitmap? {
        val tint = fgColor(theme, home)
        val key = cfg.icon
        // v1.2.9: a One UI não aceita ícone colorido em widget da tela de bloqueio → bloqueio é sempre monocromático.
        val mono = cfg.mono || !home
        return when {
            key.startsWith("sym:") -> {
                val res = BuiltinIcons.byId(key.removePrefix("sym:"))?.res ?: return null
                val d = ContextCompat.getDrawable(ctx, res) ?: return null
                drawBuiltin(d, mono, tint, px)
            }
            key.startsWith("photo:") -> {
                val f = Store.iconFile(ctx, key.removePrefix("photo:"))
                if (!f.isFile) return null
                val raw = BitmapFactory.decodeFile(f.absolutePath) ?: return null
                val scaled = Bitmap.createScaledBitmap(raw, px, px, true)
                when {
                    !mono -> scaled
                    home -> tintBitmap(scaled, tint)
                    else -> plateMono(scaled, px, tint)
                }
            }
            else -> {
                val pkg = cfg.pkg ?: return null
                val src = Apps.source(ctx)
                if (!mono) return loadIcon(src.icon(pkg), false, px, tint)
                appMono(ctx, src, pkg, cfg.pack ?: Store.globalPackCache, px, tint)
            }
        }
    }

    /**
     * Ícone monocromático de um app (v1.2.9):
     * 1) pacote de ícones escolhido, se ele desenhou esse app (placas removidas);
     * 2) senão o ícone do próprio APK (sem tema/Theme Park/pacote) → monochrome nativo ou MonoFallback;
     * 3) só se o APK não puder ser lido, o ícone do sistema, tratado como ícone em placa.
     * iconback/iconmask/iconupon dos pacotes nunca são usados: app não mapeado não vira quadrado branco.
     */
    fun appMono(ctx: Context, src: AppSource, pkg: String, pack: String, px: Int, tint: Int): Bitmap? {
        if (pack != IconPacks.ORIGINAL) {
            val d = try { IconPacks.drawableFor(ctx, pack, src.launchComponent(pkg)) } catch (_: Exception) { null }
            if (d != null) return packDrawableMono(d, px, tint)
        }
        src.originalIcon(pkg)?.let { return loadIcon(it, true, px, tint) }
        val themed = src.icon(pkg) ?: return null
        return packDrawableMono(themed, px, tint)
    }

    /** Desenho pronto (pacote de ícones ou ícone já composto pelo tema) → glifo branco/preto sem placa. */
    fun packDrawableMono(d: Drawable, px: Int, tint: Int): Bitmap? {
        if (d is AdaptiveIconDrawable) return loadIcon(d, true, px, tint)
        val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, px, px)
        d.draw(Canvas(tmp))
        return plateMono(tmp, px, tint)
    }

    private fun plateMono(bmp: Bitmap, px: Int, tint: Int): Bitmap {
        val p = IntArray(px * px)
        bmp.getPixels(p, 0, px, 0, 0, px, px)
        return MonoFallback.tinted(MonoFallback.packMask(p, px, px), px, px, tint)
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
        val adaptive = d is AdaptiveIconDrawable
        val native: Drawable? = if (d is AdaptiveIconDrawable && Build.VERSION.SDK_INT >= 33) d.monochrome else null
        if (native != null) {
            // Camada monochrome nativa: exatamente como no v1.2.2.
            return legacyMono(d, native!!, px, tint)
        }
        val layer: Drawable = if (d is AdaptiveIconDrawable) d.foreground ?: d else d
        val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        if (adaptive) {
            val o = px / 4
            layer.setBounds(-o, -o, px + o, px + o)
        } else {
            layer.setBounds(0, 0, px, px)
        }
        layer.draw(Canvas(tmp))
        val p = IntArray(px * px)
        tmp.getPixels(p, 0, px, 0, 0, px, px)
        tmp.recycle()
        return MonoFallback.tinted(MonoFallback.mask(p, px, px), px, px, tint)
    }

    /** Caminho monocromático do v1.2.2 (usado quando existe camada monochrome nativa). */
    private fun legacyMono(d: Drawable, layer: Drawable, px: Int, tint: Int): Bitmap {
        val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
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
