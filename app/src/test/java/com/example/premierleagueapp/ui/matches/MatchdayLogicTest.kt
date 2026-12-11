package com.example.premierleagueapp.ui.matches

import com.example.premierleagueapp.domain.model.Competition
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.Team
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MatchdayLogicTest {

    private val warsaw = ZoneId.of("Europe/Warsaw")
    private val home = Team(1, "Home FC", "Home", "HOM")
    private val away = Team(2, "Away FC", "Away", "AWA")

    private fun match(
        id: Int,
        kickoff: String,
        status: MatchStatus = MatchStatus.FINISHED,
        matchday: Int = 8
    ) = Match(
        id = id,
        matchday = matchday,
        kickoff = Instant.parse(kickoff),
        status = status,
        homeTeam = home,
        awayTeam = away,
        homeScore = if (status == MatchStatus.FINISHED) 1 else null,
        awayScore = if (status == MatchStatus.FINISHED) 0 else null
    )

    private fun competition(current: Int = 8, total: Int = 38) =
        Competition("Premier League", "PL", 2026, 2027, current, total)

    // ---------- groupByDay ----------

    @Test
    fun `groups matches by local day sorted by kickoff`() {
        val sundayLate = match(3, "2026-10-04T15:30:00Z")
        val saturdayLate = match(2, "2026-10-03T16:30:00Z")
        val saturdayEarly = match(1, "2026-10-03T11:30:00Z")
        val sundayEarly = match(4, "2026-10-04T13:00:00Z")

        val days = groupByDay(listOf(sundayLate, saturdayLate, saturdayEarly, sundayEarly), warsaw)

        assertEquals(
            listOf(
                MatchDay(LocalDate.of(2026, 10, 3), listOf(saturdayEarly, saturdayLate)),
                MatchDay(LocalDate.of(2026, 10, 4), listOf(sundayEarly, sundayLate))
            ),
            days
        )
    }

    @Test
    fun `day boundary follows the zone, not UTC`() {
        // Sobota 23:30 UTC to już niedziela 01:30 w Warszawie (CEST, UTC+2).
        val lateSaturdayUtc = match(1, "2026-10-03T23:30:00Z")

        assertEquals(LocalDate.of(2026, 10, 4), groupByDay(listOf(lateSaturdayUtc), warsaw).single().date)
        assertEquals(
            LocalDate.of(2026, 10, 3),
            groupByDay(listOf(lateSaturdayUtc), ZoneId.of("UTC")).single().date
        )
    }

    @Test
    fun `empty matchday gives no days`() {
        assertEquals(emptyList<MatchDay>(), groupByDay(emptyList(), warsaw))
    }

    // ---------- matchdayStatus ----------

    @Test
    fun `status of finished, upcoming and mixed matchdays`() {
        val finished = match(1, "2026-10-03T11:30:00Z", MatchStatus.FINISHED)
        val scheduled = match(2, "2026-10-04T11:30:00Z", MatchStatus.SCHEDULED)
        val inPlay = match(3, "2026-10-04T11:30:00Z", MatchStatus.IN_PLAY)

        assertEquals(MatchdayStatus.FINISHED, matchdayStatus(listOf(finished, finished)))
        assertEquals(MatchdayStatus.UPCOMING, matchdayStatus(listOf(scheduled, scheduled)))
        assertEquals(MatchdayStatus.IN_PROGRESS, matchdayStatus(listOf(finished, scheduled)))
        assertEquals(MatchdayStatus.IN_PROGRESS, matchdayStatus(listOf(inPlay)))
    }

    @Test
    fun `postponed matches are ignored`() {
        val finished = match(1, "2026-10-03T11:30:00Z", MatchStatus.FINISHED)
        val scheduled = match(2, "2026-10-04T11:30:00Z", MatchStatus.SCHEDULED)
        val postponed = match(3, "2026-10-04T11:30:00Z", MatchStatus.POSTPONED)

        assertEquals(MatchdayStatus.FINISHED, matchdayStatus(listOf(finished, postponed)))
        assertEquals(MatchdayStatus.UPCOMING, matchdayStatus(listOf(scheduled, postponed)))
        assertEquals(MatchdayStatus.UPCOMING, matchdayStatus(listOf(postponed)))
    }

    @Test
    fun `empty matchday has no status`() {
        assertNull(matchdayStatus(emptyList()))
    }

    // ---------- currentMatchday / totalMatchdays ----------

    private val season = listOf(
        match(701, "2026-09-26T11:30:00Z", MatchStatus.FINISHED, matchday = 7),
        match(801, "2026-10-03T11:30:00Z", MatchStatus.FINISHED, matchday = 8),
        match(802, "2026-10-03T14:00:00Z", MatchStatus.POSTPONED, matchday = 8),
        match(901, "2026-10-17T14:00:00Z", MatchStatus.SCHEDULED, matchday = 9),
        match(1001, "2026-10-24T14:00:00Z", MatchStatus.SCHEDULED, matchday = 10)
    )

    @Test
    fun `competition decides current matchday and range`() {
        assertEquals(8, currentMatchday(competition(current = 8), season))
        assertEquals(38, totalMatchdays(competition(total = 38), season))
        assertEquals(8, currentMatchday(competition(current = 8), emptyList()))
    }

    @Test
    fun `without competition the first unplayed matchday is current`() {
        // Przełożony mecz kolejki 8 nie czyni jej bieżącą.
        assertEquals(9, currentMatchday(null, season))
        assertEquals(10, totalMatchdays(null, season))
    }

    @Test
    fun `without competition and with everything played the last matchday is current`() {
        val played = season.filter { it.status == MatchStatus.FINISHED }

        assertEquals(8, currentMatchday(null, played))
    }

    @Test
    fun `no competition and no matches give no matchday`() {
        assertNull(currentMatchday(null, emptyList()))
        assertNull(totalMatchdays(null, emptyList()))
    }
}
