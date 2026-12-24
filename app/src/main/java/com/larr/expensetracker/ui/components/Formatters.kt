package com.larr.expensetracker.ui.components

import com.larr.expensetracker.Period
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The one place where the currency code lives. RWF has no decimals. */
private const val CURRENCY = "RWF"

fun formatMoney(amount: Long): String {
    val symbols = DecimalFormatSymbols(Locale.US)
    val formatter = java.text.DecimalFormat("#,###", symbols)
    return "${formatter.format(amount)} $CURRENCY"
}

fun formatQuantity(quantity: Double): String =
    BigDecimal.valueOf(quantity)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
        .toPlainString()

fun formatDate(iso: String, today: LocalDate = LocalDate.now()): String {
    val date = try {
        LocalDate.parse(iso)
    } catch (_: Exception) {
        return iso
    }
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
    }
}

fun formatReportRange(fromIso: String, toIso: String, period: Period): String {
    val from = try {
        LocalDate.parse(fromIso)
    } catch (_: Exception) {
        return ""
    }
    val to = try {
        LocalDate.parse(toIso)
    } catch (_: Exception) {
        return ""
    }

    if (period == Period.MONTH) {
        return from.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
    }

    val sameYear = from.year == to.year
    val sameMonth = sameYear && from.month == to.month
    val sameAsCurrentYear = from.year == LocalDate.now().year && to.year == LocalDate.now().year
    return when {
        sameMonth -> {
            "${from.format(DateTimeFormatter.ofPattern("d", Locale.ENGLISH))}–" +
                to.format(
                    DateTimeFormatter.ofPattern(
                        if (sameAsCurrentYear) "d MMM" else "d MMM yyyy",
                        Locale.ENGLISH
                    )
                )
        }
        sameYear -> {
            val suffix = if (sameAsCurrentYear) "" else " yyyy"
            "${from.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))} – " +
                to.format(DateTimeFormatter.ofPattern("d MMM$suffix", Locale.ENGLISH))
        }
        else -> "${from.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))} – " +
            to.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
    }
}
