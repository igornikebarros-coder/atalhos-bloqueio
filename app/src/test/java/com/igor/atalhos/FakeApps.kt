package com.igor.atalhos

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable

/** Apps falsos para os testes (ícones adaptativos coloridos). */
class FakeAppSource : AppSource {
    data class Fake(val pkg: String, val label: String, val color: Int, val glyph: String)

    val fakes = listOf(
        Fake("com.spotify.music", "Spotify", Color.rgb(30, 215, 96), "♪"),
        Fake("com.whatsapp", "WhatsApp", Color.rgb(37, 211, 102), "W"),
        Fake("com.google.android.apps.maps", "Maps", Color.rgb(66, 133, 244), "M"),
        Fake("com.google.android.youtube", "YouTube", Color.rgb(255, 0, 0), "▶"),
        Fake("com.android.chrome", "Chrome", Color.rgb(250, 190, 40), "C"),
        Fake("com.google.android.apps.photos", "Fotos", Color.rgb(234, 67, 53), "F"),
        Fake("com.google.android.gm", "Gmail", Color.rgb(219, 68, 55), "G"),
        Fake("com.android.camera", "Câmera", Color.rgb(90, 90, 100), "O"),
        Fake("com.netflix.mediaclient", "Netflix", Color.rgb(20, 20, 20), "N"),
        Fake("com.nubank.app", "Nubank (nome bem longo)", Color.rgb(130, 10, 209), "n"),
    )

    private fun find(pkg: String) = fakes.firstOrNull { it.pkg == pkg }

    override fun launchables() = fakes.map { LaunchableApp(it.pkg, it.label) }
    override fun label(pkg: String) = find(pkg)?.label
    override fun launchIntent(pkg: String): Intent? = find(pkg)?.let { Intent(Intent.ACTION_MAIN).setClassName(it.pkg, it.pkg + ".Main") }
    override fun icon(pkg: String): Drawable? {
        val f = find(pkg) ?: return null
        val s = 216
        val fg = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(fg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; textSize = s * 0.38f; isFakeBoldText = true }
        c.drawRoundRect(RectF(s * 0.3f, s * 0.3f, s * 0.7f, s * 0.7f), s * 0.1f, s * 0.1f, p)
        p.color = f.color
        c.drawText(f.glyph, s / 2f, s * 0.5f + p.textSize * 0.33f, p)
        return AdaptiveIconDrawable(ColorDrawable(f.color), BitmapDrawable(fg))
    }
}

/** Ícones de vários tipos (com e sem camada monochrome nativa) para os testes de ícone original/monocromático. */
class IconFixtureSource : AppSource {
    data class Fx(val pkg: String, val label: String, val kind: String, val native: Boolean)

    val items = listOf(
        Fx("fx.native", "Adaptativo + mono nativo", "adaptive_native", true),
        Fx("fx.alphafg", "Adaptativo (fg transparente)", "adaptive_alpha", false),
        Fx("fx.opaquefg", "Adaptativo (fg opaco)", "adaptive_opaque", false),
        Fx("fx.legacysq", "Antigo quadrado cheio", "legacy_square", false),
        Fx("fx.legacyalpha", "Antigo transparente", "legacy_alpha", false),
        Fx("fx.multicolor", "Adaptativo multicolor", "adaptive_multi", false),
    )

    private fun find(pkg: String) = items.firstOrNull { it.pkg == pkg }
    override fun launchables() = items.map { LaunchableApp(it.pkg, it.label) }
    override fun label(pkg: String) = find(pkg)?.label
    override fun launchIntent(pkg: String): Intent? = find(pkg)?.let { Intent(Intent.ACTION_MAIN).setClassName(it.pkg, it.pkg + ".Main") }

    private fun bmp(s: Int, draw: (Canvas, Int) -> Unit): Bitmap =
        Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888).also { draw(Canvas(it), s) }

    private fun paint(c: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c }

    /** Câmera simples: corpo + lente. */
    private fun camera(c: Canvas, s: Int, body: Int, lens: Int, scale: Float = 1f) {
        val r = s * 0.5f; val k = s * scale
        c.drawRoundRect(RectF(r - k * 0.26f, r - k * 0.17f, r + k * 0.26f, r + k * 0.17f), k * 0.05f, k * 0.05f, paint(body))
        c.drawRect(RectF(r - k * 0.1f, r - k * 0.22f, r + k * 0.1f, r - k * 0.15f), paint(body))
        c.drawCircle(r, r, k * 0.1f, paint(lens))
        c.drawCircle(r, r, k * 0.05f, paint(body))
    }

    override fun icon(pkg: String): Drawable? {
        val f = find(pkg) ?: return null
        val s = 432
        return when (f.kind) {
            "adaptive_native" -> {
                val bg = ColorDrawable(Color.rgb(25, 118, 210))
                val fg = BitmapDrawable(bmp(s) { c, n -> camera(c, n, Color.WHITE, Color.rgb(25, 118, 210)) })
                val mono = BitmapDrawable(bmp(s) { c, n -> camera(c, n, Color.BLACK, Color.TRANSPARENT).also {
                    val p = paint(Color.TRANSPARENT).apply { xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }
                    c.drawCircle(n / 2f, n / 2f, n * 0.1f, p); c.drawCircle(n / 2f, n / 2f, n * 0.05f, paint(Color.BLACK)) } })
                AdaptiveIconDrawable(bg, fg, mono)
            }
            "adaptive_alpha" -> {
                val bg = ColorDrawable(Color.rgb(30, 215, 96))
                val fg = BitmapDrawable(bmp(s) { c, n ->
                    val p = paint(Color.BLACK).apply { style = Paint.Style.STROKE; strokeWidth = n * 0.035f; strokeCap = Paint.Cap.ROUND }
                    for (i in 0..2) c.drawArc(RectF(n * (0.33f - i * 0.03f), n * (0.36f + i * 0.045f), n * (0.67f + i * 0.03f), n * (0.62f + i * 0.045f)), 200f, 140f, false, p)
                })
                AdaptiveIconDrawable(bg, fg)
            }
            "adaptive_opaque" -> {
                val bg = ColorDrawable(Color.WHITE)
                // primeiro plano que cobre tudo: gradiente roxo + letra branca
                val fg = BitmapDrawable(bmp(s) { c, n ->
                    c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), Paint().apply {
                        shader = android.graphics.LinearGradient(0f, 0f, n.toFloat(), n.toFloat(), Color.rgb(130, 10, 209), Color.rgb(200, 60, 160), android.graphics.Shader.TileMode.CLAMP) })
                    val p = paint(Color.WHITE).apply { textAlign = Paint.Align.CENTER; textSize = n * 0.42f; isFakeBoldText = true }
                    c.drawText("n", n / 2f, n * 0.5f + p.textSize * 0.33f, p)
                })
                AdaptiveIconDrawable(bg, fg)
            }
            "legacy_square" -> BitmapDrawable(bmp(192) { c, n ->
                c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), paint(Color.rgb(220, 40, 40)))
                val p = paint(Color.WHITE).apply { textAlign = Paint.Align.CENTER; textSize = n * 0.55f; isFakeBoldText = true }
                c.drawText("G", n / 2f, n * 0.5f + p.textSize * 0.35f, p)
            })
            "legacy_alpha" -> BitmapDrawable(bmp(192) { c, n ->
                c.drawCircle(n / 2f, n / 2f, n * 0.38f, paint(Color.rgb(255, 160, 0)))
                c.drawCircle(n / 2f, n / 2f, n * 0.2f, paint(Color.rgb(255, 235, 150)))
            })
            else -> { // multicolor, fg transparente com vários tons
                val bg = ColorDrawable(Color.rgb(245, 245, 245))
                val fg = BitmapDrawable(bmp(s) { c, n ->
                    val cs = intArrayOf(Color.rgb(66, 133, 244), Color.rgb(234, 67, 53), Color.rgb(251, 188, 5), Color.rgb(52, 168, 83))
                    for (i in 0..3) c.drawArc(RectF(n * 0.3f, n * 0.3f, n * 0.7f, n * 0.7f), i * 90f, 90f, true, paint(cs[i]))
                    c.drawCircle(n / 2f, n / 2f, n * 0.1f, paint(Color.WHITE))
                })
                AdaptiveIconDrawable(bg, fg)
            }
        }
    }
}
