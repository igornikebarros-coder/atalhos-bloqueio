package com.igor.atalhos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.min

/** Progresso do ano: um ponto por dia (365/366). O dia de hoje conta como decorrido. */
data class YearProgress(val year: Int, val dayOfYear: Int, val daysInYear: Int) {
    val percent: Int get() = dayOfYear * 100 / daysInYear
    val yearText: String get() = year.toString()
    val percentText: String get() = "$percent%"
    val lockText: String get() = "$year · $percent%"
    /** Semanas do ano (53) e quantas já contam (a semana de hoje conta). */
    val weeksInYear: Int get() = (daysInYear + 6) / 7
    val elapsedWeeks: Int get() = (dayOfYear + 6) / 7
}

fun yearProgress(date: LocalDate): YearProgress =
    YearProgress(date.year, date.dayOfYear, if (date.isLeapYear) 366 else 365)

object YearDots {
    const val COLUMNS = 20
    const val LOCK_COLUMNS = 18

    /** Grade de pontos: os [elapsed] primeiros brancos/escuros (decorridos), o resto apagado. */
    fun grid(w: Int, h: Int, days: Int, elapsed: Int, done: Int, todo: Int, cols: Int = COLUMNS): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val rows = ceil(days / cols.toDouble()).toInt()
        val cell = min(bmp.width / cols.toFloat(), bmp.height / rows.toFloat())
        val gridW = cell * cols
        val gridH = cell * rows
        val left = (bmp.width - gridW) / 2f
        val top = (bmp.height - gridH) / 2f
        val r = cell * 0.27f
        val pDone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = done }
        val pTodo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = todo }
        val c = Canvas(bmp)
        for (i in 0 until days) {
            val col = i % cols
            val row = i / cols
            c.drawCircle(left + (col + 0.5f) * cell, top + (row + 0.5f) * cell, r, if (i < elapsed) pDone else pTodo)
        }
        return bmp
    }

    /** Tira do bloqueio: um ponto por semana, [cols] colunas x ceil(weeks/cols) linhas, pontos grandes. */
    fun weeks(w: Int, h: Int, weeks: Int, elapsed: Int, done: Int, todo: Int, cols: Int = LOCK_COLUMNS): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val rows = ceil(weeks / cols.toDouble()).toInt()
        val cell = min(bmp.width / cols.toFloat(), bmp.height / rows.toFloat())
        val left = (bmp.width - cell * cols) / 2f
        val top = (bmp.height - cell * rows) / 2f
        val r = cell * 0.36f
        val pDone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = done }
        val pTodo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = todo }
        val c = Canvas(bmp)
        for (i in 0 until weeks) {
            c.drawCircle(left + (i % cols + 0.5f) * cell, top + (i / cols + 0.5f) * cell, r, if (i < elapsed) pDone else pTodo)
        }
        return bmp
    }
}
