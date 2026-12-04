package com.igor.atalhos

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Aplica (RemoteViews.apply de verdade) cada widget, mede, desenha e clica. Qualquer apply() que lançar falha o teste. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class WidgetRenderTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val dp get() = ctx.resources.displayMetrics.density
    private val out = File("/workspace/atalhos_previews/parts").also { it.mkdirs() }

    @Before fun setUp() { Apps.factory = { FakeAppSource() } }

    private fun place(kind: Kind, cfg: WidgetCfg?, sizeDp: Pair<Float, Float>, theme: ResolvedTheme = ResolvedTheme.ESCURO): Pair<Int, View> {
        val mgr = AppWidgetManager.getInstance(ctx)
        val sam = shadowOf(mgr)
        val layout = when {
            kind.frase -> R.layout.widget_frase
            cfg?.pkg == null -> R.layout.widget_empty
            kind.wide -> R.layout.widget_2x1
            else -> R.layout.widget_1x1
        }
        val id = sam.createWidget(kind.provider, layout)
        mgr.updateAppWidgetOptions(id, android.os.Bundle().apply {
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(android.util.SizeF(sizeDp.first, sizeDp.second)))
        })
        val rv = WidgetRenderer.render(ctx, id, cfg, kind, theme)
        mgr.updateAppWidget(id, rv)
        val view = rv.apply(ctx, android.widget.FrameLayout(ctx))
        val w = (sizeDp.first * dp).toInt(); val h = (sizeDp.second * dp).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        return id to view
    }

    private fun shot(view: View, sizeDp: Pair<Float, Float>, home: Boolean, name: String, theme: ResolvedTheme = ResolvedTheme.ESCURO) {
        val w = (sizeDp.first * dp).toInt(); val h = (sizeDp.second * dp).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint()
        if (home) {
            bg.color = when (theme) {
                ResolvedTheme.CLARO -> Color.rgb(232, 234, 239)
                ResolvedTheme.ESCURO -> Color.rgb(14, 16, 20)
                ResolvedTheme.AMOLED -> Color.BLACK
            }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        } else {
            bg.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(52, 70, 130), Color.rgb(70, 80, 110), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
            val r = h * 0.42f
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 255, 255) })
        }
        view.draw(c)
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun writePhoto(): String {
        val name = "test_photo.png"
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(230, 90, 40))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = 72f; isFakeBoldText = true }
        c.drawText("P", 128f, 150f, p)
        FileOutputStream(Store.iconFile(ctx, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return "photo:$name"
    }

    private val sizes = mapOf(
        Kind.Lock1x1 to (68f to 68f), Kind.Lock2x1 to (154f to 68f),
        Kind.Home1x1 to (72f to 72f), Kind.Home2x1 to (160f to 72f),
        Kind.LockFrase to (154f to 68f), Kind.HomeFrase to (160f to 72f),
    )

    @Test fun allWidgets_applyDrawAndClick() {
        for ((kind, size) in sizes.filterKeys { !it.frase }) {
            val tag = kind.name.lowercase()
            for ((suffix, pkg, mono) in listOf(
                Triple("spotify", "com.spotify.music", false), Triple("maps_mono", "com.google.android.apps.maps", true),
                Triple("longname", "com.nubank.app", false),
            )) {
                val (id, v) = place(kind, WidgetCfg(pkg, mono), size)
                val icon = v.findViewById<ImageView>(R.id.icon)
                assertNotNull(icon)
                val bmp = (icon.drawable as BitmapDrawable).bitmap
                assertTrue("ícone pequeno demais", bmp.width in 1..256 && bmp.byteCount < 200_000)
                if (kind.wide) {
                    val label = v.findViewById<TextView>(R.id.label)
                    assertEquals(FakeAppSource().label(pkg), label.text.toString())
                    assertTrue("texto sem largura", label.width > 0 && label.layout.getLineWidth(0) > 0)
                }
                v.findViewById<View>(R.id.root).performClick()
                val started = shadowOf(ctx as Application).nextStartedActivity
                assertNotNull("clique não abriu nada ($tag/$suffix)", started)
                assertEquals(pkg, started.component!!.packageName)
                shot(v, size, kind.home, "${tag}_$suffix")
                assertTrue(id > 0)
            }
            val (id, empty) = place(kind, null, size)
            assertEquals("Toque para escolher", empty.findViewById<TextView>(R.id.hint).text.toString())
            empty.findViewById<View>(R.id.root).performClick()
            val started = shadowOf(ctx as Application).nextStartedActivity
            assertEquals(PickerActivity::class.java.name, started.component!!.className)
            assertEquals(id, started.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
            shot(empty, size, kind.home, "${tag}_empty")
        }
    }

    @Test fun allThemesAndCustomIcons_apply() {
        val photo = writePhoto()
        val variants = listOf(
            "app" to WidgetCfg("com.spotify.music", false, "app"),
            "sym" to WidgetCfg("com.spotify.music", false, "sym:music"),
            "sym_mono" to WidgetCfg("com.google.android.apps.maps", true, "sym:place"),
            "photo" to WidgetCfg("com.spotify.music", false, photo),
        )
        for (theme in ResolvedTheme.entries) {
            for ((kind, size) in sizes.filterKeys { !it.frase }) {
                for ((suffix, cfg) in variants) {
                    val (_, v) = place(kind, cfg, size, theme)
                    val icon = v.findViewById<ImageView>(R.id.icon)
                    assertNotNull("$kind $theme $suffix", icon)
                    val bmp = (icon.drawable as BitmapDrawable).bitmap
                    assertTrue(bmp.width in 1..256 && bmp.byteCount < 200_000)
                    shot(v, size, kind.home, "t_${theme.name.lowercase()}_${kind.name.lowercase()}_$suffix", theme)
                }
            }
        }
        // mono no tema claro deve ser escuro, não branco
        val light = WidgetRenderer.iconBitmap(ctx, WidgetCfg("com.spotify.music", true, "sym:music"), ResolvedTheme.CLARO, 128)!!
        var darkPx = 0; var whitePx = 0
        for (x in 0 until 128) for (y in 0 until 128) {
            val p = light.getPixel(x, y)
            if (Color.alpha(p) > 200) {
                if (Color.red(p) < 40 && Color.green(p) < 40 && Color.blue(p) < 40) darkPx++ else if (Color.red(p) > 250) whitePx++
            }
        }
        assertTrue("mono claro deveria ser escuro ($darkPx dark, $whitePx white)", darkPx > 50 && whitePx == 0)
    }

    @Test fun fraseWidgets_centeredAutosizeNoClip() {
        val phrases = listOf(
            "Bom dia",
            "A vida é feita de pequenos momentos.",
            "Uma frase bem mais longa para o widget encolher o texto e ainda assim caber sem cortar nada nas bordas da pílula.",
        )
        for (theme in ResolvedTheme.entries) {
            for ((kind, size) in sizes.filterKeys { it.frase }) {
                for ((i, text) in phrases.withIndex()) {
                    val (_, v) = place(kind, WidgetCfg(frase = text), size, theme)
                    // autoSize às vezes precisa de um segundo layout
                    v.measure(View.MeasureSpec.makeMeasureSpec((size.first * dp).toInt(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((size.second * dp).toInt(), View.MeasureSpec.EXACTLY))
                    v.layout(0, 0, (size.first * dp).toInt(), (size.second * dp).toInt())
                    val tv = v.findViewById<TextView>(R.id.frase)
                    assertEquals(text, tv.text.toString())
                    assertTrue("não está centralizado", tv.gravity and Gravity.CENTER_HORIZONTAL != 0)
                    val lay = tv.layout
                    assertNotNull(lay)
                    val availH = tv.height - tv.paddingTop - tv.paddingBottom
                    val availW = tv.width - tv.paddingLeft - tv.paddingRight
                    val inset = ((14 + 8) * dp).toInt()
                    val slack = dp // 1dp: folga de arredondamento do autoSize/fonte
                    // posição do TextView no widget (root 14dp + wrapper 8dp)
                    var origin = 0
                    var walk: View? = tv
                    while (walk != null && walk !== v) {
                        origin += walk.left
                        walk = walk.parent as? View
                    }
                    assertTrue("frase cortada verticalmente theme=$theme kind=$kind: ${lay.height} > $availH", lay.height <= availH + 1)
                    assertEquals("texto com reticências ou cortado", text.length, lay.getLineEnd(lay.lineCount - 1))
                    for (line in 0 until lay.lineCount) {
                        assertEquals("reticências na linha $line", 0, lay.getEllipsisCount(line))
                        assertTrue("linha $line maior que a área útil ($availW): ${lay.getLineWidth(line)} theme=$theme kind=$kind", lay.getLineWidth(line) <= availW + slack)
                        val left = origin + tv.paddingLeft + lay.getLineLeft(line)
                        val right = origin + tv.paddingLeft + lay.getLineRight(line)
                        assertTrue("linha $line cola na esquerda (left=$left inset=$inset) theme=$theme kind=$kind", left + slack >= inset)
                        assertTrue("linha $line cola na direita (w=${v.width} right=$right inset=$inset) theme=$theme kind=$kind texto=$text", v.width - right + slack >= inset)
                    }
                    val sp = tv.textSize / ctx.resources.displayMetrics.scaledDensity
                    assertTrue("tamanho $sp fora de 7–13sp", sp in 6.5f..13.5f)
                    shot(v, size, kind.home, "frase_${theme.name.lowercase()}_${kind.name.lowercase()}_$i", theme)
                }
                val (id, empty) = place(kind, null, size, theme)
                assertEquals("Toque para escrever", empty.findViewById<TextView>(R.id.hint).text.toString())
                empty.findViewById<View>(R.id.root).performClick()
                val started = shadowOf(ctx as Application).nextStartedActivity
                assertEquals(FraseActivity::class.java.name, started.component!!.className)
                assertEquals(id, started.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
                shot(empty, size, kind.home, "frase_${theme.name.lowercase()}_${kind.name.lowercase()}_empty", theme)
            }
        }
    }

    @Test fun configuredFrase_tapOpensEditor() {
        val (_, v) = place(Kind.LockFrase, WidgetCfg(frase = "Olá"), 154f to 68f)
        v.findViewById<View>(R.id.root).performClick()
        val started = shadowOf(ctx as Application).nextStartedActivity
        assertEquals(FraseActivity::class.java.name, started.component!!.className)
    }

    @Test fun monoIconIsWhiteAndColorIsNot() {
        val src = FakeAppSource()
        val mono = WidgetRenderer.loadIcon(src.icon("com.spotify.music"), true, 128)!!
        val color = WidgetRenderer.loadIcon(src.icon("com.spotify.music"), false, 128)!!
        var nonWhiteOpaque = 0; var whiteOpaque = 0
        for (x in 0 until 128) for (y in 0 until 128) {
            val p = mono.getPixel(x, y)
            if (Color.alpha(p) > 200) { if (Color.red(p) > 250 && Color.green(p) > 250 && Color.blue(p) > 250) whiteOpaque++ else nonWhiteOpaque++ }
        }
        assertEquals(0, nonWhiteOpaque); assertTrue(whiteOpaque > 100)
        assertTrue("colorido deveria ter o verde", Color.green(color.getPixel(8, 64)) > 150 && Color.red(color.getPixel(8, 64)) < 100)
    }

    @Test fun storeRoundTrip() = runBlocking {
        Store.set(ctx, 7, WidgetCfg("com.whatsapp", true, "sym:chat", null))
        assertEquals(WidgetCfg("com.whatsapp", true, "sym:chat", null), Store.get(ctx, 7))
        Store.setTheme(ctx, ThemeMode.AMOLED)
        assertEquals(ThemeMode.AMOLED, Store.theme(ctx))
        Store.set(ctx, 8, WidgetCfg(frase = "Oi"))
        assertEquals("Oi", Store.get(ctx, 8)?.frase)
        Store.remove(ctx, intArrayOf(7, 8))
        assertEquals(null, Store.get(ctx, 7))
        assertEquals(null, Store.get(ctx, 8))
        Store.setTheme(ctx, ThemeMode.SISTEMA)
    }
}
