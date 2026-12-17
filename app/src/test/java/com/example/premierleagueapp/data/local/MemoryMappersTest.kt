package com.example.premierleagueapp.data.local

import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.MediaType
import com.example.premierleagueapp.domain.model.Memory
import com.example.premierleagueapp.domain.model.MemoryMedia
import com.example.premierleagueapp.domain.model.Team
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class MemoryMappersTest {

    private val match = Match(
        id = 537_001,
        matchday = 8,
        kickoff = Instant.parse("2026-10-03T14:00:00Z"),
        status = MatchStatus.FINISHED,
        homeTeam = Team(57, "Arsenal FC", "Arsenal", "ARS", "https://crests.example/57.png"),
        awayTeam = Team(61, "Chelsea FC", "Chelsea", "CHE"),
        homeScore = 2,
        awayScore = 1
    )

    private val fullMemory = Memory(
        id = 7,
        match = match,
        createdAt = Instant.parse("2026-10-03T16:42:00Z"),
        media = listOf(
            MemoryMedia(id = 11, type = MediaType.PHOTO, path = "media/a.jpg"),
            MemoryMedia(id = 12, type = MediaType.VIDEO, path = "media/b.mp4", durationMs = 24_000),
            MemoryMedia(id = 13, type = MediaType.PHOTO, path = "media/c.jpg")
        ),
        voiceNotePath = "audio/note.m4a",
        voiceNoteDurationMs = 42_000,
        address = "Londyn, Hornsey Road",
        latitude = 51.5549,
        longitude = -0.1084
    )

    private fun Memory.roundTrip(): Memory =
        MemoryWithMedia(memory = toEntity(), media = toMediaEntities()).toDomain()

    @Test
    fun `full memory survives mapping to entities and back`() {
        assertEquals(fullMemory, fullMemory.roundTrip())
    }

    @Test
    fun `memory without optional fields survives mapping`() {
        val minimal = Memory(id = 3, match = match.copy(homeScore = null, awayScore = null), createdAt = fullMemory.createdAt)

        assertEquals(minimal, minimal.roundTrip())
    }

    @Test
    fun `media entities keep list order in position and point at the memory`() {
        val entities = fullMemory.toMediaEntities()

        assertEquals(listOf(0, 1, 2), entities.map { it.position })
        assertEquals(listOf(7L, 7L, 7L), entities.map { it.memoryId })
    }

    @Test
    fun `media are ordered by position, not by row order`() {
        val entities = fullMemory.toMediaEntities()
        val shuffled = MemoryWithMedia(fullMemory.toEntity(), listOf(entities[2], entities[0], entities[1]))

        assertEquals(listOf("media/a.jpg", "media/b.mp4", "media/c.jpg"), shuffled.toDomain().media.map { it.path })
    }

    @Test
    fun `match snapshot copies both teams`() {
        val snapshot = fullMemory.toEntity().match

        assertEquals("ARS", snapshot.homeTeam.tla)
        assertEquals("https://crests.example/57.png", snapshot.homeTeam.crestUrl)
        assertEquals("Chelsea", snapshot.awayTeam.shortName)
        assertEquals(null, snapshot.awayTeam.crestUrl)
    }
}
