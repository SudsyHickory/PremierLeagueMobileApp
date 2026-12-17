package com.example.premierleagueapp.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import app.cash.turbine.test
import com.example.premierleagueapp.domain.model.Match
import com.example.premierleagueapp.domain.model.MatchStatus
import com.example.premierleagueapp.domain.model.MediaType
import com.example.premierleagueapp.domain.model.Memory
import com.example.premierleagueapp.domain.model.MemoryMedia
import com.example.premierleagueapp.domain.model.Team
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.Instant

/**
 * [MemoryDao] na prawdziwym SQLite (baza w pamięci). Dane budowane w teście, bez `MockData`,
 * żeby test nie zależał od wariantu `mock`.
 */
class MemoryDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: MemoryDao

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = database.memoryDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun testMatch(id: Int = 1) = Match(
        id = id,
        matchday = 8,
        kickoff = Instant.parse("2026-10-03T14:00:00Z"),
        status = MatchStatus.FINISHED,
        homeTeam = Team(57, "Arsenal FC", "Arsenal", "ARS"),
        awayTeam = Team(61, "Chelsea FC", "Chelsea", "CHE"),
        homeScore = 2,
        awayScore = 1
    )

    private fun testMemory(
        createdAt: String = "2026-10-03T16:42:00Z",
        media: List<MemoryMedia> = listOf(
            MemoryMedia(type = MediaType.PHOTO, path = "media/a.jpg"),
            MemoryMedia(type = MediaType.VIDEO, path = "media/b.mp4", durationMs = 24_000),
            MemoryMedia(type = MediaType.PHOTO, path = "media/c.jpg")
        )
    ) = Memory(
        match = testMatch(),
        createdAt = Instant.parse(createdAt),
        media = media,
        voiceNotePath = "audio/note.m4a",
        voiceNoteDurationMs = 42_000,
        address = "Londyn, Hornsey Road",
        latitude = 51.5549,
        longitude = -0.1084
    )

    private suspend fun save(memory: Memory): Long = dao.save(memory.toEntity(), memory.toMediaEntities())

    private fun mediaRowCount(): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM memory_media").use {
            it.moveToFirst()
            it.getInt(0)
        }

    @Test
    fun newMemoryIsStoredWithMediaInOrder() = runTest {
        val memory = testMemory()

        val id = save(memory)

        val stored = dao.getById(id)!!.toDomain()
        assertNotEquals(0L, id)
        assertEquals(id, stored.id)
        assertEquals(memory.match, stored.match)
        assertEquals(memory.copy(id = id, media = stored.media), stored)
        assertEquals(listOf("media/a.jpg", "media/b.mp4", "media/c.jpg"), stored.media.map { it.path })
        assertEquals(listOf(null, 24_000L, null), stored.media.map { it.durationMs })
        assertTrue(stored.media.all { it.id != 0L })
    }

    @Test
    fun memoryWithoutOptionalFieldsRoundTrips() = runTest {
        val memory = Memory(match = testMatch().copy(homeScore = null, awayScore = null), createdAt = Instant.parse("2026-10-03T16:42:00Z"))

        val id = save(memory)

        assertEquals(memory.copy(id = id), dao.getById(id)!!.toDomain())
    }

    @Test
    fun observeAllReturnsNewestFirstAndEmitsOnChange() = runTest {
        dao.observeAll().test {
            assertTrue(awaitItem().isEmpty())

            val older = save(testMemory(createdAt = "2026-10-03T16:42:00Z"))
            assertEquals(listOf(older), awaitItem().map { it.memory.id })

            val newer = save(testMemory(createdAt = "2026-10-04T19:15:00Z"))
            assertEquals(listOf(newer, older), awaitItem().map { it.memory.id })

            dao.delete(older)
            assertEquals(listOf(newer), awaitItem().map { it.memory.id })
        }
    }

    @Test
    fun severalMemoriesCanReferToTheSameMatch() = runTest {
        save(testMemory())
        save(testMemory(createdAt = "2026-10-03T18:00:00Z"))

        assertEquals(2, dao.observeAll().first().count { it.memory.match.id == testMatch().id })
    }

    @Test
    fun updatingMemoryKeepsIdAndReplacesMedia() = runTest {
        val id = save(testMemory())
        val stored = dao.getById(id)!!.toDomain()

        val edited = stored.copy(
            address = "Wrocław, ul. Świdnicka",
            media = listOf(stored.media[2], MemoryMedia(type = MediaType.PHOTO, path = "media/d.jpg"))
        )
        assertEquals(id, save(edited))

        val updated = dao.getById(id)!!.toDomain()
        assertEquals("Wrocław, ul. Świdnicka", updated.address)
        assertEquals(listOf("media/c.jpg", "media/d.jpg"), updated.media.map { it.path })
        assertEquals(2, mediaRowCount())
    }

    @Test
    fun updatingMissingMemoryFailsWithoutChanges() = runTest {
        try {
            save(testMemory().copy(id = 42))
            fail("Expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            // Transakcja wycofana – nic nie zostało zapisane.
        }

        assertTrue(dao.observeAll().first().isEmpty())
        assertEquals(0, mediaRowCount())
    }

    @Test
    fun deletingMemoryRemovesItsMedia() = runTest {
        val kept = save(testMemory(media = listOf(MemoryMedia(type = MediaType.PHOTO, path = "media/kept.jpg"))))
        val removed = save(testMemory())
        assertEquals(4, mediaRowCount())

        dao.observeById(removed).test {
            assertEquals(removed, awaitItem()?.memory?.id)

            assertEquals(1, dao.delete(removed))
            assertNull(awaitItem())
        }

        assertEquals(1, mediaRowCount())
        assertEquals(listOf("media/kept.jpg"), dao.getById(kept)!!.media.map { it.path })
        assertEquals(0, dao.delete(removed))
    }
}
