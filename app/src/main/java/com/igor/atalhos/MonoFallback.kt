package com.igor.atalhos

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Monocromático para ícones SEM camada monochrome nativa (v1.2.8).
 * Entrada: o bitmap do primeiro plano (adaptativo, já com o recorte da área visível) ou do ícone antigo.
 * 1. silhueta pelo alfa, quando o alfa já é um desenho (contorno/traço, ou com furos internos);
 * 2. senão (alfa é uma "placa" cheia: quadrado arredondado, círculo, oval), separa o desenho do fundo
 *    pela cor (agrupamento de cores; o fundo é a cor que domina a borda da placa);
 * 3. último recurso: contorno (traço) da forma, nunca um bloco cheio.
 * Resultado: só alfa (0..255), que quem chama pinta de branco.
 */
object MonoFallback {

    fun mask(px: IntArray, w: Int, h: Int): IntArray {
        val n = w * h
        val a = FloatArray(n) { Color.alpha(px[it]) / 255f }
        val (fill, holes) = shapeStats(a, w, h)
        if (holes > 0.05f || fill < 0.62f) {
            val cov = coverage(a)
            if (cov > 0.01f) { return fit(a, w, h) }
        }
        // placa cheia: extrai o desenho por cor
        val best = contrastMask(px, a, w, h)
        if (best != null) { return fit(best, w, h) }
        // último recurso: contorno
        return fit(outline(a, w, h), w, h)
    }

    private fun coverage(a: FloatArray): Float {
        var c = 0f; for (v in a) c += v; return c / a.size
    }

    // ---------- forma ----------
    private fun erode(op: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        var cur = op
        repeat(r) {
            val e = cur.copyOf()
            for (y in 0 until h) for (x in 0 until w) {
                val i = y * w + x
                if (!cur[i]) continue
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1 ||
                    !cur[i - 1] || !cur[i + 1] || !cur[i - w] || !cur[i + w]
                ) e[i] = false
            }
            cur = e
        }
        return cur
    }

    /** Fração da caixa envolvente preenchida, e área dos furos internos / área opaca. */
    private fun shapeStats(a: FloatArray, w: Int, h: Int): Pair<Float, Float> {
        var x0 = w; var y0 = h; var x1 = -1; var y1 = -1; var op = 0
        val opaque = BooleanArray(a.size)
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if (a[i] > 0.5f) {
                opaque[i] = true; op++
                if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
            }
        }
        if (op == 0) return 0f to 0f
        val bb = (x1 - x0 + 1) * (y1 - y0 + 1)
        val outside = outsideTransparent(opaque, w, h)
        var holes = 0
        for (i in a.indices) if (!opaque[i] && !outside[i]) holes++
        return op.toFloat() / bb to holes.toFloat() / op
    }

    /** Pixels transparentes alcançáveis a partir da borda da imagem. */
    private fun outsideTransparent(opaque: BooleanArray, w: Int, h: Int): BooleanArray {
        val out = BooleanArray(opaque.size)
        val stack = IntArray(opaque.size)
        var sp = 0
        fun push(i: Int) { if (!opaque[i] && !out[i]) { out[i] = true; stack[sp++] = i } }
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        while (sp > 0) {
            val i = stack[--sp]; val x = i % w; val y = i / w
            if (x > 0) push(i - 1); if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w); if (y < h - 1) push(i + w)
        }
        return out
    }

    // ---------- cor ----------
    private fun feat(c: Int): FloatArray {
        val r = Color.red(c).toFloat(); val g = Color.green(c).toFloat(); val b = Color.blue(c).toFloat()
        return floatArrayOf(r, g, b, 0.2126f * r + 0.7152f * g + 0.0722f * b)
    }

    private fun dist(p: FloatArray, q: FloatArray): Float {
        var s = 0f; for (k in 0 until 4) { val d = p[k] - q[k]; s += d * d }
        return sqrt(s)
    }

    private fun kmeans(pts: Array<FloatArray>, k: Int): Array<FloatArray> {
        val centers = ArrayList<FloatArray>()
        val mean = FloatArray(4)
        for (p in pts) for (j in 0 until 4) mean[j] += p[j] / pts.size
        centers.add(mean)
        while (centers.size < k) {
            var bi = 0; var bd = -1f
            for (i in pts.indices) {
                var d = Float.MAX_VALUE
                for (c in centers) d = min(d, dist(pts[i], c))
                if (d > bd) { bd = d; bi = i }
            }
            centers.add(pts[bi].copyOf())
        }
        val cs = centers.toTypedArray()
        repeat(15) {
            val sum = Array(cs.size) { FloatArray(4) }; val cnt = IntArray(cs.size)
            for (p in pts) {
                var bj = 0; var bd = Float.MAX_VALUE
                for (j in cs.indices) { val d = dist(p, cs[j]); if (d < bd) { bd = d; bj = j } }
                for (j in 0 until 4) sum[bj][j] += p[j]; cnt[bj]++
            }
            for (j in cs.indices) if (cnt[j] > 0) for (q in 0 until 4) cs[j][q] = sum[j][q] / cnt[j]
        }
        return cs
    }

    private fun smooth(x: Float, lo: Float, hi: Float): Float {
        val t = ((x - lo) / (hi - lo)).coerceIn(0f, 1f)
        return t * t * (3 - 2 * t)
    }

    /** Null se nenhum agrupamento separar um desenho razoável. */
    private fun contrastMask(px: IntArray, a: FloatArray, w: Int, h: Int): FloatArray? {
        val opaque = BooleanArray(a.size) { a[it] > 0.5f }
        val idx = opaque.indices.filter { opaque[it] }
        if (idx.size < 20) return null
        val feats = Array(px.size) { feat(px[it]) }
        val pts = Array(idx.size) { feats[idx[it]] }
        val outside = outsideTransparent(opaque, w, h)
        for (k in 2..3) {
            val cs = kmeans(pts, k)
            val lab = IntArray(a.size) { -1 }
            val oshare = FloatArray(cs.size)
            for (i in a.indices) {
                if (!opaque[i]) continue
                var bj = 0; var bd = Float.MAX_VALUE
                for (j in cs.indices) { val d = dist(feats[i], cs[j]); if (d < bd) { bd = d; bj = j } }
                lab[i] = bj; oshare[bj]++
            }
            // "região de fundo": cluster que encosta no transparente de fora (ou, se a placa cobre tudo, o maior)
            var touchTot = 0f
            val touch = FloatArray(cs.size)
            for (y in 0 until h) for (x in 0 until w) {
                val i = y * w + x
                if (!opaque[i]) continue
                val nb = (x > 0 && outside[i - 1]) || (x < w - 1 && outside[i + 1]) ||
                    (y > 0 && outside[i - w]) || (y < h - 1 && outside[i + w]) ||
                    x == 0 || y == 0 || x == w - 1 || y == h - 1
                if (nb) { touch[lab[i]]++; touchTot++ }
            }
            val bg = if (touchTot >= 5) touch.indices.maxBy { touch[it] } else oshare.indices.maxBy { oshare[it] }
            val m = FloatArray(a.size)
            for (i in a.indices) {
                if (a[i] <= 0f || lab[i] == bg) continue
                val d = dist(feats[i], cs[bg]) / (255f * sqrt(3f))
                m[i] = smooth(d, 0.06f, 0.18f) * a[i]
            }
            var logo = 0f; var tot = 0f
            for (i in a.indices) if (opaque[i]) { tot++; if (m[i] > 0.5f) logo++ }
            val frac = logo / max(1f, tot)
            val holes = enclosedHoleFrac(m, w, h)
            if (frac in 0.03f..0.70f || (frac <= 0.90f && holes > 0.03f)) return m
        }
        return null
    }

    /** Área de furos internos (transparentes cercados) da máscara / área da máscara. */
    private fun enclosedHoleFrac(m: FloatArray, w: Int, h: Int): Float {
        val op = BooleanArray(m.size) { m[it] > 0.5f }
        val cnt = op.count { it }
        if (cnt == 0) return 0f
        val outside = outsideTransparent(op, w, h)
        var holes = 0
        for (i in m.indices) if (!op[i] && !outside[i]) holes++
        return holes.toFloat() / cnt
    }

    // ---------- contorno ----------
    private fun outline(a: FloatArray, w: Int, h: Int): FloatArray {
        val opaque = BooleanArray(a.size) { a[it] > 0.5f }
        val r = max(2, w / 32)
        val inner = erode(opaque, w, h, r)
        return FloatArray(a.size) { if (opaque[it] && !inner[it]) a[it] else 0f }
    }

    // ---------- enquadramento ----------
    /** Centraliza o desenho e o escala para ocupar [target] do lado (sem ampliar mais que 1.35×). */
    private fun fit(a: FloatArray, w: Int, h: Int, target: Float = 0.80f): IntArray {
        var x0 = w; var y0 = h; var x1 = -1; var y1 = -1
        for (y in 0 until h) for (x in 0 until w) if (a[y * w + x] > 0.27f) {
            if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        if (x1 < 0) return IntArray(a.size)
        val bw = (x1 - x0 + 1).toFloat(); val bh = (y1 - y0 + 1).toFloat()
        val scale = min(w * target / max(bw, bh), 1.35f)
        val cx = (x0 + x1 + 1) / 2f; val cy = (y0 + y1 + 1) / 2f
        val out = IntArray(a.size)
        for (y in 0 until h) for (x in 0 until w) {
            val sx = cx + (x + 0.5f - w / 2f) / scale
            val sy = cy + (y + 0.5f - h / 2f) / scale
            out[y * w + x] = (bilinear(a, w, h, sx - 0.5f, sy - 0.5f) * 255f + 0.5f).toInt().coerceIn(0, 255)
        }
        return out
    }

    private fun bilinear(a: FloatArray, w: Int, h: Int, x: Float, y: Float): Float {
        if (x < -1f || y < -1f || x > w.toFloat() || y > h.toFloat()) return 0f
        val x0 = kotlin.math.floor(x).toInt(); val y0 = kotlin.math.floor(y).toInt()
        val fx = x - x0; val fy = y - y0
        fun g(xx: Int, yy: Int) = if (xx < 0 || yy < 0 || xx >= w || yy >= h) 0f else a[yy * w + xx]
        return g(x0, y0) * (1 - fx) * (1 - fy) + g(x0 + 1, y0) * fx * (1 - fy) +
            g(x0, y0 + 1) * (1 - fx) * fy + g(x0 + 1, y0 + 1) * fx * fy
    }

    fun tinted(alpha: IntArray, w: Int, h: Int, tint: Int): Bitmap {
        val out = IntArray(alpha.size) { Color.argb(alpha[it], Color.red(tint), Color.green(tint), Color.blue(tint)) }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }
}
