package com.example.premierleagueapp.ui.matches

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val PolishLocale: Locale = Locale.forLanguageTag("pl-PL")

private val dayHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", PolishLocale)
private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMMM", PolishLocale)
private val dayMonthYearFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", PolishLocale)


fun formatDayHeader(date: LocalDate): String =
    dayHeaderFormatter.format(date).uppercase(PolishLocale)


fun formatDateRange(first: LocalDate, last: LocalDate): String = when {
    first == last -> dayMonthFormatter.format(first)
    first.year != last.year ->
        "${dayMonthYearFormatter.format(first)} – ${dayMonthYearFormatter.format(last)}"
    first.month == last.month -> "${first.dayOfMonth}–${dayMonthFormatter.format(last)}"
    else -> "${dayMonthFormatter.format(first)} – ${dayMonthFormatter.format(last)}"
}
