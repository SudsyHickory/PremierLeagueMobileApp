package com.example.premierleagueapp.ui.matches

import com.example.premierleagueapp.domain.model.Competition
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import java.time.LocalDate
import java.time.ZoneId


data class MatchDay(val date: LocalDate, val matches: List<Match>)


enum class MatchdayStatus {
    UPCOMING,
    IN_PROGRESS,
    FINISHED
}


fun groupByDay(matches: List<Match>, zone: ZoneId): List<MatchDay> =
    matches
        .sortedBy { it.kickoff }
        .groupBy { it.kickoff.atZone(zone).toLocalDate() }
        .map { (date, dayMatches) -> MatchDay(date, dayMatches) }


fun matchdayStatus(matches: List<Match>): MatchdayStatus? {
    if (matches.isEmpty()) return null
    val relevant = matches.filter { it.status != MatchStatus.POSTPONED }
    return when {
        relevant.isEmpty() -> MatchdayStatus.UPCOMING
        relevant.all { it.status == MatchStatus.FINISHED } -> MatchdayStatus.FINISHED
        relevant.all { it.status == MatchStatus.SCHEDULED } -> MatchdayStatus.UPCOMING
        else -> MatchdayStatus.IN_PROGRESS
    }
}


fun currentMatchday(competition: Competition?, matches: List<Match>): Int? {
    competition?.let { return it.currentMatchday }
    if (matches.isEmpty()) return null
    return matches
        .filter { it.status == MatchStatus.SCHEDULED || it.status == MatchStatus.IN_PLAY }
        .minOfOrNull { it.matchday }
        ?: matches.maxOf { it.matchday }
}

fun totalMatchdays(competition: Competition?, matches: List<Match>): Int? =
    competition?.totalMatchdays ?: matches.maxOfOrNull { it.matchday }
