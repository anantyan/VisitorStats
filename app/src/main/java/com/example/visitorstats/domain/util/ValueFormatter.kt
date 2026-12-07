package com.example.visitorstats.domain.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object ValueFormatter {

    const val EMPTY_PLACEHOLDER = "-"

    private val numberSymbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = '.'
    }

    fun formatText(value: String?): String {
        return if (value.isNullOrBlank()) EMPTY_PLACEHOLDER else value.trim()
    }

    fun formatId(value: Int?): String {
        return if (value == null) EMPTY_PLACEHOLDER else "#$value"
    }

    fun formatNumber(value: Int?): String {
        if (value == null) return EMPTY_PLACEHOLDER
        val formatter = DecimalFormat("#,##0", numberSymbols)
        return formatter.format(value)
    }

    fun formatDuration(seconds: Int?): String {
        if (seconds == null) return EMPTY_PLACEHOLDER
        return "${formatNumber(seconds)} detik"
    }

    fun calculateTrafficProgress(visits: Int?, maxVisits: Int): Int {
        if (visits == null || visits <= 0 || maxVisits <= 0) return 0
        return ((visits.toFloat() / maxVisits) * 100f).toInt().coerceIn(4, 100)
    }
}
