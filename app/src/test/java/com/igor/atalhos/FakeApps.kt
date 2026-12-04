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
