package com.example.premierleagueapp.ui.start

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

const val START_MATCHES_LIMIT = 3

const val START_TOP_STANDINGS = 5

fun recentResults(matches: List<Match>, limit: Int = START_MATCHES_LIMIT): List<Match> =
    matches
        .filter { it.status == MatchStatus.FINISHED }
        .sortedWith(compareByDescending<Match> { it.kickoff }.thenByDescending { it.id })
        .take(limit)

fun upcomingMatches(
    matches: List<Match>,
    zone: ZoneId,
    limit: Int = START_MATCHES_LIMIT
): List<UpcomingMatch> =
    matches
        .filter { it.status == MatchStatus.SCHEDULED }
        .sortedWith(compareBy<Match> { it.kickoff }.thenBy { it.id })
        .take(limit)
        .map { UpcomingMatch(it, LocalDateTime.ofInstant(it.kickoff, zone)) }

fun oldestUpdate(vararg times: Instant?): Instant? = times.filterNotNull().minOrNull()
