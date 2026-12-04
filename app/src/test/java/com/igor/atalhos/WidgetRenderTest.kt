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

/** Aplica (RemoteViews.apply de verdade) cada widget, mede, desenha e clica. Qualquer apply() que lançar falha o teste. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h800dp-xxhdpi")
class WidgetRenderTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val dp get() = ctx.resources.displayMetrics.density
    private val out = File("/workspace/atalhos_previews/parts").also { it.mkdirs() }

    @Before fun setUp() { Apps.factory = { FakeAppSource() } }

    private fun place(kind: Kind, cfg: WidgetCfg?, sizeDp: Pair<Float, Float>): Pair<Int, View> {
        val mgr = AppWidgetManager.getInstance(ctx)
        val sam = shadowOf(mgr)
        val layout = if (cfg == null) R.layout.widget_empty else if (kind.wide) R.layout.widget_2x1 else R.layout.widget_1x1
        val id = sam.createWidget(kind.provider, layout)
        mgr.updateAppWidgetOptions(id, android.os.Bundle().apply {
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(android.util.SizeF(sizeDp.first, sizeDp.second)))
        })
        val rv = WidgetRenderer.render(ctx, id, cfg, kind.wide, kind.home)
        mgr.updateAppWidget(id, rv)
        // RemoteViews.apply() real: lança se algo não for remotável
        val view = rv.apply(ctx, android.widget.FrameLayout(ctx))
        val w = (sizeDp.first * dp).toInt(); val h = (sizeDp.second * dp).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        return id to view
    }

    private fun shot(view: View, sizeDp: Pair<Float, Float>, home: Boolean, name: String) {
        val w = (sizeDp.first * dp).toInt(); val h = (sizeDp.second * dp).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(52, 70, 130), Color.rgb(70, 80, 110), Shader.TileMode.CLAMP)
        })
        if (!home) {
            val r = h * 0.42f
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 255, 255) })
        }
        view.draw(c)
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val spotify = WidgetCfg("com.spotify.music", false)

    @Test fun allWidgets_applyDrawAndClick() {
        val sizes = mapOf(
            Kind.Lock1x1 to (68f to 68f), Kind.Lock2x1 to (154f to 68f),
            Kind.Home1x1 to (72f to 72f), Kind.Home2x1 to (160f to 72f),
        )
        for ((kind, size) in sizes) {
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
                // clique abre o app escolhido
                v.findViewById<View>(R.id.root).performClick()
                val started = shadowOf(ctx as Application).nextStartedActivity
                assertNotNull("clique não abriu nada ($tag/$suffix)", started)
                assertEquals(pkg, started.component!!.packageName)
                shot(v, size, kind.home, "${tag}_$suffix")
                assertTrue(id > 0)
            }
            // sem app escolhido: "Toque para escolher" abre o seletor deste widget
            val (id, empty) = place(kind, null, size)
            assertEquals("Toque para escolher", empty.findViewById<TextView>(R.id.hint).text.toString())
            empty.findViewById<View>(R.id.root).performClick()
            val started = shadowOf(ctx as Application).nextStartedActivity
            assertEquals(PickerActivity::class.java.name, started.component!!.className)
            assertEquals(id, started.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1))
            shot(empty, size, kind.home, "${tag}_empty")
        }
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
        Store.set(ctx, 7, WidgetCfg("com.whatsapp", true))
        assertEquals(WidgetCfg("com.whatsapp", true), Store.get(ctx, 7))
        Store.remove(ctx, intArrayOf(7))
        assertEquals(null, Store.get(ctx, 7))
    }
}
