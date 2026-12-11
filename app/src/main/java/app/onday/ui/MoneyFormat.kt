package app.onday.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val wonFormat = DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.KOREA))

fun formatKrw(amount: Long): String {
    val body = wonFormat.format(kotlin.math.abs(amount))
    return if (amount < 0) "-₩$body" else "₩$body"
}

fun formatSignedKrw(amount: Long, expense: Boolean): String {
    val body = formatKrw(kotlin.math.abs(amount))
    return if (expense) "-$body" else "+$body"
}

fun formatMonth(month: YearMonth, locale: Locale): String {
    return if (locale.language.startsWith("zh")) {
        "${month.year}年${month.monthValue}月"
    } else {
        val name = month.month.getDisplayName(java.time.format.TextStyle.FULL, locale)
        "$name ${month.year}"
    }
}

fun formatDay(epochMillis: Long, zone: ZoneId, locale: Locale): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
}

fun formatTime(epochMillis: Long, zone: ZoneId): String {
    return Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm"))
}
