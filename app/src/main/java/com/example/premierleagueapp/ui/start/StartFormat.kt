package com.example.premierleagueapp.ui.start

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM • HH:mm")


fun formatKickoffLabel(kickoff: LocalDateTime): String =
    "${kickoff.dayOfWeek.shortPolishName()} ${dateTimeFormatter.format(kickoff)}"

private fun DayOfWeek.shortPolishName(): String = when (this) {
    DayOfWeek.MONDAY -> "pon"
    DayOfWeek.TUESDAY -> "wt"
    DayOfWeek.WEDNESDAY -> "śr"
    DayOfWeek.THURSDAY -> "czw"
    DayOfWeek.FRIDAY -> "pt"
    DayOfWeek.SATURDAY -> "sob"
    DayOfWeek.SUNDAY -> "nd"
}
