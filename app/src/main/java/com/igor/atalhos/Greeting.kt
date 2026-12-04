package com.igor.atalhos

import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Relógio trocável nos testes. */
object When {
    @Volatile
    var now: () -> LocalDateTime = { LocalDateTime.now() }
}

private val ptBR = Locale("pt", "BR")
private val dateFmt = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", ptBR)

enum class NameSource { GOOGLE, CUSTOM }

fun NameSource.label(): String = when (this) {
    NameSource.GOOGLE -> "Google"
    NameSource.CUSTOM -> "Personalizado"
}

/** Primeiro nome (Google ou digitado), ou null se não houver. */
fun firstNameOf(displayName: String?): String? =
    displayName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotBlank() }

/** "Bom dia" (5–11h), "Boa tarde" (12–17h), "Boa noite" (18–4h). */
fun greetingWord(hour: Int): String = when (hour) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

/** "Bom dia, Igor" com nome; "Bom dia!" sem nome. */
fun greetingText(hour: Int, firstName: String? = null): String {
    val word = greetingWord(hour)
    val name = firstNameOf(firstName)
    return if (name != null) "$word, $name" else "$word!"
}

fun dateSubtitle(date: LocalDate = When.now().toLocalDate()): String =
    date.format(dateFmt).replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptBR) else it.toString() }

data class GreetingState(val name: String?, val at: LocalDateTime = When.now()) {
    val text: String get() = greetingText(at.hour, name)
    val date: String get() = dateSubtitle(at.toLocalDate())
}

/**
 * Mostra a data se couber abaixo da saudação no 7sp mínimo (2 linhas) + a linha da data.
 * Nomes longos continuam cabendo porque o autoSize encolhe a saudação.
 */
fun dateFits(widthPx: Int, heightPx: Int, density: Float, scaledDensity: Float): Boolean {
    if (widthPx <= 0 || heightPx <= 0) return false
    val greetMin = lineHeight(7f, scaledDensity) * 2
    val dateH = lineHeight(8.5f, scaledDensity)
    val gap = 1f * density
    return greetMin + dateH + gap <= heightPx + 0.5f
}

private fun lineHeight(sp: Float, scaledDensity: Float): Float {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp * scaledDensity
        typeface = Typeface.DEFAULT_BOLD
        isSubpixelText = true
    }
    return paint.fontMetrics.let { it.descent - it.ascent + it.leading }
}

fun dp(ctx: android.content.Context, dp: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, ctx.resources.displayMetrics).toInt()
