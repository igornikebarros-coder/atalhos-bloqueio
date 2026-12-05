package com.igor.atalhos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Máscara monocromática para QUALQUER app:
 * 1. camada monochrome nativa do ícone adaptativo (Android 13+), quando existe;
 * 2. senão, silhueta do primeiro plano (se tiver transparência);
 * 3. senão (primeiro plano/ícone antigo opaco), o desenho é separado do fundo por diferença de cor.
 * O resultado é só alfa; quem chama pinta com a cor desejada.
 */
object IconMono {
    /** Alfa 0..255 por pixel, px × px. Nunca devolve máscara vazia (último recurso: o contorno do ícone). */
    fun alphaMask(d: Drawable, px: Int): IntArray {
        if (d is AdaptiveIconDrawable) adaptive(d, px)?.let { return it }
        else legacy(d, px)?.let { return it }
        return silhouetteOfWhole(d, px)
    }

    // ---------- adaptativo ----------
    private fun adaptive(d: AdaptiveIconDrawable, px: Int): IntArray? {
        val n = px * 3 / 2                       // espaço de 108dp; a área visível (72dp) é o miolo
        val lo = n / 6; val hi = n - n / 6
        if (Build.VERSION.SDK_INT >= 33) {
            val mono = d.monochrome
            if (mono != null) {
                val bmp = render(mono, n)
                val a = alphaOf(bmp)
                if (filled(a, n, lo, hi) > 0.004) return cropFit(a, n, lo, hi, px, 0.86f, normalize = false)
            }
        }
        val fg = d.foreground ?: return null
        val fgBmp = render(fg, n)
        val fgA = alphaOf(fgBmp)
        val cov = coverage(fgA, n, lo, hi)
        if (cov < 0.55) {
            if (filled(fgA, n, lo, hi) > 0.004) {
                // detalhes do desenho quase da cor do fundo (ex.: miolo branco) viram "furos", como num ícone monocromático de verdade
                val holes = knockOutBackground(d, fg, fgA, n)
                val use = if (holes != null && filled(holes, n, lo, hi) >= 0.5 * filled(fgA, n, lo, hi)) holes else fgA
                return cropFit(use, n, lo, hi, px, 0.80f, normalize = true)
            }
        } else {
            // primeiro plano opaco (ícone "cheio"): separa o desenho da cor de fundo, como no ícone antigo
            val m = removeBackground(fgBmp, n, lo, hi)
            if (m != null && filled(m, n, lo, hi) > 0.004) return cropFit(m, n, lo, hi, px, 0.80f, normalize = true)
            if (filled(fgA, n, lo, hi) > 0.004) return cropFit(fgA, n, lo, hi, px, 0.80f, normalize = true)
        }
        return null
    }

    /** Alfa do primeiro plano menos os pixels que não se distinguem do fundo. */
    private fun knockOutBackground(d: AdaptiveIconDrawable, fg: Drawable, fgA: IntArray, n: Int): IntArray? {
        val bg = d.background ?: return null
        val bgBmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bg.setBounds(0, 0, n, n); bg.draw(Canvas(bgBmp))
        val full = bgBmp.copy(Bitmap.Config.ARGB_8888, true)
        fg.setBounds(0, 0, n, n); fg.draw(Canvas(full))
        val bp = IntArray(n * n); bgBmp.getPixels(bp, 0, n, 0, 0, n, n)
        val fp = IntArray(n * n); full.getPixels(fp, 0, n, 0, 0, n, n)
        if (bp.any { Color.alpha(it) < 200 }) return null
        return IntArray(n * n) { (fgA[it] * smooth(dist(fp[it], bp[it]))).roundToInt() }
    }

    // ---------- ícone antigo (bitmap/vetor) ----------
    private fun legacy(d: Drawable, px: Int): IntArray? {
        val bmp = render(d, px)
        val a = alphaOf(bmp)
        val cov = coverage(a, px, 0, px)
        if (cov < 0.55) {
            // desenho solto sobre transparente: o próprio alfa
            return if (filled(a, px, 0, px) > 0.004) cropFit(a, px, 0, px, px, 0.80f, normalize = true) else null
        }
        val m = removeBackground(bmp, px, 0, px)
        return if (m != null && filled(m, px, 0, px) > 0.004) cropFit(m, px, 0, px, px, 0.80f, normalize = true) else null
    }

    /** Zera os pixels parecidos com a cor de fundo (amostrada nas bordas da área visível). Null se não achar fundo opaco. */
    private fun removeBackground(bmp: Bitmap, n: Int, lo: Int, hi: Int): IntArray? {
        val p = IntArray(n * n); bmp.getPixels(p, 0, n, 0, 0, n, n)
        val refs = edgeColors(p, n, lo, hi) ?: return null
        val out = IntArray(n * n)
        for (i in out.indices) {
            if (Color.alpha(p[i]) < 20) continue
            var m = 10f
            for (r in refs) m = min(m, dist(p[i], r))
            out[i] = (smooth(m) * Color.alpha(p[i])).roundToInt()
        }
        return out
    }

    private fun edgeColors(p: IntArray, n: Int, lo: Int, hi: Int): List<Int>? {
        val span = hi - lo
        val inset = (span * 0.06f).toInt().coerceAtLeast(1)
        fun median(pts: List<Int>): Int? {
            val c = pts.filter { Color.alpha(it) > 200 }
            if (c.size < pts.size * 0.7) return null
            fun med(sel: (Int) -> Int) = c.map(sel).sorted()[c.size / 2]
            return Color.rgb(med { Color.red(it) }, med { Color.green(it) }, med { Color.blue(it) })
        }
        val range = (lo + span * 0.3f).toInt()..(lo + span * 0.7f).toInt()
        val t = lo + inset; val bt = hi - 1 - inset
        val refs = listOfNotNull(
            median(range.map { p[t * n + it] }), median(range.map { p[bt * n + it] }),
            median(range.map { p[it * n + t] }), median(range.map { p[it * n + bt] }),
        )
        return refs.ifEmpty { null }
    }

    /** Último recurso: contorno cheio do ícone (nunca fica sem ícone monocromático). */
    private fun silhouetteOfWhole(d: Drawable, px: Int): IntArray {
        val a = alphaOf(render(d, px))
        if (a.any { it > 0 }) return a
        val out = IntArray(px * px)
        val r = px * 0.2f; val s = px * 0.15f
        for (y in 0 until px) for (x in 0 until px) {
            if (x >= s && x < px - s && y >= s && y < px - s) out[y * px + x] = 255
        }
        return out
    }

    // ---------- utilidades ----------
    private fun render(d: Drawable, size: Int): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, size, size)
        d.draw(Canvas(b))
        return b
    }

    private fun alphaOf(b: Bitmap): IntArray {
        val p = IntArray(b.width * b.height); b.getPixels(p, 0, b.width, 0, 0, b.width, b.height)
        return IntArray(p.size) { Color.alpha(p[it]) }
    }

    private fun coverage(a: IntArray, n: Int, lo: Int, hi: Int): Double {
        var c = 0; var t = 0
        for (y in lo until hi) for (x in lo until hi) { t++; if (a[y * n + x] > 128) c++ }
        return c.toDouble() / t
    }

    private fun filled(a: IntArray, n: Int, lo: Int, hi: Int): Double {
        var c = 0; var t = 0
        for (y in lo until hi) for (x in lo until hi) { t++; if (a[y * n + x] > 60) c++ }
        return c.toDouble() / t
    }

    private fun dist(c1: Int, c2: Int): Float {
        val dr = (Color.red(c1) - Color.red(c2)) / 255f
        val dg = (Color.green(c1) - Color.green(c2)) / 255f
        val db = (Color.blue(c1) - Color.blue(c2)) / 255f
        return sqrt(dr * dr + dg * dg + db * db)
    }

    private fun smooth(d: Float): Float {
        val t = ((d - 0.10f) / 0.30f).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    /**
     * Recorta a área visível [lo,hi) e coloca em px × px. Com [normalize], o desenho ocupa [fill] do lado
     * (nunca aumenta mais que 1.35×), centralizado; sem, só mantém a escala natural dentro de [fill].
     */
    private fun cropFit(a: IntArray, n: Int, lo: Int, hi: Int, px: Int, fill: Float, normalize: Boolean): IntArray {
        var x0 = n; var y0 = n; var x1 = -1; var y1 = -1
        for (y in lo until hi) for (x in lo until hi) if (a[y * n + x] > 70) {
            x0 = min(x0, x); y0 = min(y0, y); x1 = max(x1, x); y1 = max(y1, y)
        }
        if (x1 < 0) return IntArray(px * px)
        val visible = (hi - lo).toFloat()
        val scale: Float
        val cx: Float; val cy: Float
        if (normalize) {
            val bw = (x1 - x0 + 1).toFloat(); val bh = (y1 - y0 + 1).toFloat()
            scale = min(px * fill / max(bw, bh), (px / visible) * 1.35f)
            cx = (x0 + x1 + 1) / 2f; cy = (y0 + y1 + 1) / 2f
        } else {
            scale = (px / visible) * fill
            cx = n / 2f; cy = n / 2f
        }
        val out = IntArray(px * px)
        for (y in 0 until px) for (x in 0 until px) {
            val sx = cx + (x + 0.5f - px / 2f) / scale
            val sy = cy + (y + 0.5f - px / 2f) / scale
            out[y * px + x] = bilinear(a, n, sx - 0.5f, sy - 0.5f)
        }
        return out
    }

    private fun bilinear(a: IntArray, n: Int, x: Float, y: Float): Int {
        if (x < -1f || y < -1f || x > n.toFloat() || y > n.toFloat()) return 0
        val x0 = kotlin.math.floor(x).toInt(); val y0 = kotlin.math.floor(y).toInt()
        val fx = x - x0; val fy = y - y0
        fun g(xx: Int, yy: Int) = if (xx < 0 || yy < 0 || xx >= n || yy >= n) 0f else a[yy * n + xx].toFloat()
        val v = g(x0, y0) * (1 - fx) * (1 - fy) + g(x0 + 1, y0) * fx * (1 - fy) + g(x0, y0 + 1) * (1 - fx) * fy + g(x0 + 1, y0 + 1) * fx * fy
        return v.roundToInt().coerceIn(0, 255)
    }

    /** Pinta a máscara de alfa com [tint]. */
    fun tinted(alpha: IntArray, px: Int, tint: Int): Bitmap {
        val out = IntArray(alpha.size) { Color.argb(alpha[it], Color.red(tint), Color.green(tint), Color.blue(tint)) }
        return Bitmap.createBitmap(out, px, px, Bitmap.Config.ARGB_8888)
    }
}
