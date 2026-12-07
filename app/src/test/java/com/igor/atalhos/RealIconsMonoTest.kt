package com.igor.atalhos

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.os.Build
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Ícones REAIS (camadas extraídas dos APKs oficiais baixados do APKPure, dez/2026):
 * Spotify, WhatsApp, Instagram, Nubank, Mercado Livre, YouTube, Chrome.
 * Renderiza pelo caminho monocromático do bloqueio (WidgetRenderer.iconBitmap, home=false).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class RealIconsMonoTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val out = File("/workspace/atalhos_previews/real_icons").apply { mkdirs() }

    data class Real(val pkg: String, val label: String, val bg: Int?, val bgRes: Int, val fg: Int, val mono: Int)

    private val reals = listOf(
        Real("real.spotify", "Spotify", Color.BLACK, 0, R.drawable.real_spotify_fg, R.drawable.real_spotify_fg),
        Real("real.whatsapp", "WhatsApp", null, R.drawable.real_whatsapp_bg, R.drawable.real_whatsapp_fg, R.drawable.real_whatsapp_mono),
        Real("real.instagram", "Instagram", null, R.drawable.real_instagram_bg, R.drawable.real_instagram_fg, R.drawable.real_instagram_mono),
        Real("real.nubank", "Nubank", 0xFF820AD1.toInt(), 0, R.drawable.real_nubank_fg, R.drawable.real_nubank_fg),
        Real("real.ml", "Mercado Livre", 0xFFFFE600.toInt(), 0, R.drawable.real_ml_fg, 0),
        Real("real.youtube", "YouTube", null, R.drawable.real_youtube_bg, R.drawable.real_youtube_fg, R.drawable.real_youtube_mono),
        Real("real.chrome", "Chrome", Color.WHITE, 0, R.drawable.real_chrome_fg, R.drawable.real_chrome_mono),
    )

    private fun d(id: Int): Drawable = ContextCompat.getDrawable(ctx, id)!!.mutate()

    /** Só o primeiro plano, desenhado como no pipeline (bounds -px/4..px+px/4). */
    inner class FgOnlySource : AppSource {
        override fun launchables() = reals.map { LaunchableApp(it.pkg, it.label) }
        override fun label(pkg: String) = reals.firstOrNull { it.pkg == pkg }?.label
        override fun launchIntent(pkg: String): Intent? = null
        override fun icon(pkg: String): Drawable? = reals.firstOrNull { it.pkg == pkg }?.let { d(it.fg) }
    }

    inner class RealSource : AppSource {
        override fun launchables() = reals.map { LaunchableApp(it.pkg, it.label) }
        override fun label(pkg: String) = reals.firstOrNull { it.pkg == pkg }?.label
        override fun launchIntent(pkg: String): Intent? = null
        override fun icon(pkg: String): Drawable? {
            val r = reals.firstOrNull { it.pkg == pkg } ?: return null
            val bg = if (r.bg != null) ColorDrawable(r.bg) else d(r.bgRes)
            val fg = d(r.fg)
            return if (r.mono != 0) AdaptiveIconDrawable(bg, fg, d(r.mono)) else AdaptiveIconDrawable(bg, fg)
        }
    }

    private fun save(b: Bitmap, name: String) = FileOutputStream(File(out, "$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }

    @Test fun renderRealIcons() {
        Apps.factory = { RealSource() }
        try {
            for (r in reals) {
                val mono = WidgetRenderer.iconBitmap(ctx, WidgetCfg(r.pkg, true), ResolvedTheme.ESCURO, 128, false)!!
                val orig = WidgetRenderer.iconBitmap(ctx, WidgetCfg(r.pkg, false), ResolvedTheme.ESCURO, 128, false)!!
                save(mono, "${r.pkg}_lock_mono")
                save(orig, "${r.pkg}_lock_orig")
                // mono: só branco com alfa
                var colored = 0
                for (x in 0 until mono.width) for (y in 0 until mono.height) {
                    val p = mono.getPixel(x, y)
                    if (Color.alpha(p) > 10 && (Color.red(p) < 250 || Color.green(p) < 250 || Color.blue(p) < 250)) colored++
                }
                assertEquals("${r.label}: mono deve ser branco", 0, colored)
                val hasNative = r.mono != 0
                val same = samePixels(oldMono(r), mono)
                if (hasNative) assertTrue("${r.label}: com mono nativo deve ser igual ao v1.2.2/v1.2.7", same)
                else assertTrue("${r.label}: sem mono nativo deve mudar (handshake em vez de oval cheio)", !same)
                // nunca um bloco cheio: a máscara não pode preencher toda a sua caixa
                assertTrue("${r.label}: bloco cheio", bboxFill(mono) < 0.93f)
            }
        } finally { Apps.factory = { FakeAppSource() } }
    }

    private fun oldMono(r: Real): Bitmap {
        val dd = RealSource().icon(r.pkg)!!
        val px = 128
        val layer: Drawable = if (dd is AdaptiveIconDrawable) {
            (if (Build.VERSION.SDK_INT >= 33) dd.monochrome else null) ?: dd.foreground ?: dd
        } else dd
        val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val o = px / 4
        layer.setBounds(-o, -o, px + o, px + o)
        layer.draw(Canvas(tmp))
        val outb = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        Canvas(outb).drawBitmap(tmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply { colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN) })
        return outb
    }

    private fun samePixels(a: Bitmap, b: Bitmap): Boolean {
        for (x in 0 until a.width) for (y in 0 until a.height) {
            val p = a.getPixel(x, y); val q = b.getPixel(x, y)
            if (maxOf(Math.abs(Color.alpha(p) - Color.alpha(q)), Math.abs(Color.red(p) - Color.red(q)), Math.abs(Color.green(p) - Color.green(q)), Math.abs(Color.blue(p) - Color.blue(q))) > 2) return false
        }
        return true
    }

    private fun bboxFill(b: Bitmap): Float {
        var x0 = b.width; var y0 = b.height; var x1 = -1; var y1 = -1; var cnt = 0
        for (y in 0 until b.height) for (x in 0 until b.width) if (Color.alpha(b.getPixel(x, y)) > 128) {
            cnt++; if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        return if (x1 < 0) 0f else cnt.toFloat() / ((x1 - x0 + 1) * (y1 - y0 + 1))
    }

    @Test fun dumpLayers() {
        Apps.factory = { FgOnlySource() }
        try {
            for (r in reals) {
                save(oldMono(r), "${r.pkg}_lock_mono_v127")
                val px = 128
                val fg = d(r.fg)
                val tmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                val o = px / 4
                fg.setBounds(-o, -o, px + o, px + o)
                fg.draw(Canvas(tmp))
                save(tmp, "${r.pkg}_fglayer")
            }
        } finally { Apps.factory = { FakeAppSource() } }
    }
}
