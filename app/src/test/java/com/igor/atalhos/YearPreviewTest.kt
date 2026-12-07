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
                    val tv = lock.findViewById<TextView>(R.id.year_text)
                    assertEquals(yp.lockText, tv.text.toString())
                    val bg = lock.background
                    assertTrue("bloqueio não deve ter fundo pintado", bg == null || (bg is ColorDrawable && Color.alpha(bg.color) == 0))
                    assertTrue(Color.red(tv.currentTextColor) > 250 && Color.green(tv.currentTextColor) > 250)
                    // texto inteiro, sem corte vertical/horizontal e longe das curvas da pílula (folga 14dp+8dp, como a Frase)
                    val lay = tv.layout
                    assertEquals("uma linha", 1, lay.lineCount)
                    assertEquals(0, lay.getEllipsisCount(0))
                    assertTrue("texto cortado na vertical", lay.height <= tv.height - tv.paddingTop - tv.paddingBottom + 1)
                    var origin = 0; var walk: View? = tv
                    while (walk != null && walk !== lock) { origin += walk.left; walk = walk.parent as? View }
                    val inset = ((14 + 8) * dp)
                    assertTrue("cola na esquerda", origin + lay.getLineLeft(0) + dp >= inset)
                    assertTrue("cola na direita", lock.width - (origin + lay.getLineRight(0)) + dp >= inset)
                    val topPx = run { var t = 0; var w2: View? = tv; while (w2 != null && w2 !== lock) { t += w2.top; w2 = w2.parent as? View }; t }
                    assertTrue("texto muito perto do topo ($topPx px)", topPx >= 8 * dp)
                    // tira de pontos: um ponto por semana (53), decorridas branco sólido, restantes ~30%
                    val strip = lock.findViewById<ImageView>(R.id.year_lock_dots)
                    val lockDots = (strip.drawable as android.graphics.drawable.BitmapDrawable).bitmap
                    assertTrue(lockDots.byteCount < 2_000_000)
                    val comps = countDots(lockDots)
                    assertEquals("$tag: um ponto por semana", 53, comps.size)
                    assertEquals("$tag: semanas decorridas", yp.elapsedWeeks, comps.count { it >= 250 })
                    assertEquals("$tag: semanas restantes", 53 - yp.elapsedWeeks, comps.count { it in 40..110 })
                    // legível: cada ponto com pelo menos ~3dp de diâmetro na tela
                    val shownW = strip.width - strip.paddingLeft - strip.paddingRight
                    val pitchDp = shownW / 18f / dp
                    assertTrue("pontos pequenos demais (passo ${pitchDp}dp)", pitchDp >= 5f)
                    shot(lock, 154f to 68f, false, "year_lock_${theme.name.lowercase()}_$tag", theme)
                }
            }
        } finally { When.now = saved }
    }
    /** Conta os componentes conexos (pontos) e devolve o alfa máximo de cada um. */
    private fun countDots(b: Bitmap): List<Int> {
        val w = b.width; val h = b.height
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        val seen = BooleanArray(w * h)
        val out = mutableListOf<Int>()
        for (start in 0 until w * h) {
            if (seen[start] || Color.alpha(px[start]) < 30) continue
            var maxA = 0
            val st = ArrayDeque<Int>(); st.add(start); seen[start] = true
            while (st.isNotEmpty()) {
                val i = st.removeLast()
                maxA = maxOf(maxA, Color.alpha(px[i]))
                val x = i % w; val y = i / w
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = x + dx; val ny = y + dy
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                    val j = ny * w + nx
                    if (!seen[j] && Color.alpha(px[j]) >= 30) { seen[j] = true; st.add(j) }
                }
            }
            out += maxA
        }
        return out
    }
}
