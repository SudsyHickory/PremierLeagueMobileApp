package com.example.premierleagueapp.ui.start

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.Team
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class StartLogicTest {

    private val home = Team(1, "Home FC", "Home", "HOM")
    private val away = Team(2, "Away FC", "Away", "AWY")
    private val warsaw = ZoneId.of("Europe/Warsaw")

    private fun match(id: Int, kickoff: String, status: MatchStatus) = Match(
        id = id,
        matchday = 1,
        kickoff = Instant.parse(kickoff),
        status = status,
        homeTeam = home,
        awayTeam = away,
        homeScore = if (status == MatchStatus.FINISHED) 1 else null,
        awayScore = if (status == MatchStatus.FINISHED) 0 else null
    )

    @Test
    fun `recent results are finished matches from the latest kickoff`() {
        val matches = listOf(
            match(1, "2026-10-03T11:30:00Z", MatchStatus.FINISHED),
            match(2, "2026-10-04T15:30:00Z", MatchStatus.FINISHED),
            match(3, "2026-10-17T14:00:00Z", MatchStatus.SCHEDULED),
            match(4, "2026-10-04T13:00:00Z", MatchStatus.FINISHED),
            match(5, "2026-10-02T19:00:00Z", MatchStatus.FINISHED),
            match(6, "2026-10-05T19:00:00Z", MatchStatus.IN_PLAY),
            match(7, "2026-10-05T19:00:00Z", MatchStatus.POSTPONED)
        )

        assertEquals(listOf(2, 4, 1), recentResults(matches).map { it.id })
    }

    @Test
    fun `recent results with equal kickoff are ordered by id descending`() {
        val matches = listOf(
            match(807, "2026-10-04T13:00:00Z", MatchStatus.FINISHED),
            match(809, "2026-10-04T13:00:00Z", MatchStatus.FINISHED),
            match(808, "2026-10-04T13:00:00Z", MatchStatus.FINISHED),
            match(810, "2026-10-04T15:30:00Z", MatchStatus.FINISHED)
        )

        assertEquals(listOf(810, 809, 808), recentResults(matches).map { it.id })
    }

    @Test
    fun `recent results can be fewer than the limit or empty`() {
        val one = listOf(match(1, "2026-10-03T11:30:00Z", MatchStatus.FINISHED))

        assertEquals(1, recentResults(one).size)
        assertTrue(recentResults(emptyList()).isEmpty())
        assertTrue(recentResults(listOf(match(2, "2026-10-17T14:00:00Z", MatchStatus.SCHEDULED))).isEmpty())
    }

    @Test
    fun `upcoming matches are scheduled matches from the earliest kickoff`() {
        val matches = listOf(
            match(1, "2026-10-18T15:30:00Z", MatchStatus.SCHEDULED),
            match(2, "2026-10-17T14:00:00Z", MatchStatus.SCHEDULED),
            match(3, "2026-10-03T11:30:00Z", MatchStatus.FINISHED),
            match(4, "2026-10-16T19:00:00Z", MatchStatus.POSTPONED),
            match(5, "2026-10-16T19:00:00Z", MatchStatus.IN_PLAY),
            match(6, "2026-10-18T15:30:00Z", MatchStatus.SCHEDULED),
            match(7, "2026-10-25T15:30:00Z", MatchStatus.SCHEDULED)
        )

        assertEquals(listOf(2, 1, 6), upcomingMatches(matches, warsaw).map { it.match.id })
    }

    @Test
    fun `upcoming kickoff is converted to the given zone`() {
        val late = match(1, "2026-10-17T22:30:00Z", MatchStatus.SCHEDULED)

        val upcoming = upcomingMatches(listOf(late), warsaw).single()

        // 22:30 UTC to w Warszawie (CEST, UTC+2) już 00:30 następnego dnia.
        assertEquals(LocalDateTime.of(2026, 10, 18, 0, 30), upcoming.localKickoff)
        assertEquals(LocalDateTime.of(2026, 10, 17, 22, 30), upcomingMatches(listOf(late), ZoneId.of("UTC")).single().localKickoff)
    }

    @Test
    fun `oldest update ignores missing times`() {
        val older = Instant.parse("2026-10-05T08:00:00Z")
        val newer = Instant.parse("2026-10-05T10:00:00Z")

        assertEquals(older, oldestUpdate(newer, older))
        assertEquals(newer, oldestUpdate(null, newer))
        assertNull(oldestUpdate(null, null))
    }
}
