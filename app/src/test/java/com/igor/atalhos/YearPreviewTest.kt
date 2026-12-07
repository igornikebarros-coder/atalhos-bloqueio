package com.igor.atalhos

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime

/** Aplica o RemoteViews dos widgets "Progresso do ano" (tela inicial 2x2 e bloqueio 2x1) e salva as prévias. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class YearPreviewTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val dp get() = ctx.resources.displayMetrics.density
    private val out = File("/workspace/atalhos_previews/parts").also { it.mkdirs() }

    private fun place(kind: Kind, sizeDp: Pair<Float, Float>, theme: ResolvedTheme): View {
        val rv = WidgetRenderer.render(ctx, 77, null, kind, theme)
        val view = rv.apply(ctx, android.widget.FrameLayout(ctx))
        val w = (sizeDp.first * dp).toInt(); val h = (sizeDp.second * dp).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        return view
    }

    private fun shot(view: View, sizeDp: Pair<Float, Float>, home: Boolean, name: String, theme: ResolvedTheme) {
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

    @Test fun yearWidgetsApplyAndRender() {
        val saved = When.now
        try {
            val dates = listOf(
                LocalDateTime.of(2026, 12, 7, 10, 0) to "dez07",
                LocalDateTime.of(2026, 1, 1, 10, 0) to "jan01",
                LocalDateTime.of(2024, 12, 31, 10, 0) to "bissexto_dez31",
            )
            for ((at, tag) in dates) {
                When.now = { at }
                val yp = yearProgress(at.toLocalDate())
                for (theme in ResolvedTheme.entries) {
                    val home = place(Kind.HomeYear, 168f to 168f, theme)
                    assertEquals(yp.yearText, home.findViewById<TextView>(R.id.year_label).text.toString())
                    assertEquals(yp.percentText, home.findViewById<TextView>(R.id.year_percent).text.toString())
                    val dots = home.findViewById<ImageView>(R.id.year_dots)
                    val b = (dots.drawable as android.graphics.drawable.BitmapDrawable).bitmap
                    assertTrue("bitmap grande demais", b.byteCount < 2_000_000)
                    assertTrue(home.background != null)
                    shot(home, 168f to 168f, true, "year_home_${theme.name.lowercase()}_$tag", theme)

                    val lock = place(Kind.LockYear, 154f to 68f, theme)
                    assertEquals(yp.lockText, lock.findViewById<TextView>(R.id.year_text).text.toString())
                    val bg = lock.background
                    assertTrue("bloqueio não deve ter fundo pintado", bg == null || (bg is ColorDrawable && Color.alpha(bg.color) == 0))
                    val tv = lock.findViewById<TextView>(R.id.year_text)
                    assertTrue(Color.red(tv.currentTextColor) > 250 && Color.green(tv.currentTextColor) > 250)
                    shot(lock, 154f to 68f, false, "year_lock_${theme.name.lowercase()}_$tag", theme)
                }
            }
        } finally { When.now = saved }
    }
}
