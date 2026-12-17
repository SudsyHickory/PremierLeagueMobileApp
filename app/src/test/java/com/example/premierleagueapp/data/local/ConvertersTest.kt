package com.example.premierleagueapp.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `instant is stored as epoch millis`() {
        val instant = Instant.parse("2026-10-03T16:42:00.123Z")

        assertEquals(instant.toEpochMilli(), converters.instantToEpochMillis(instant))
        assertEquals(instant, converters.epochMillisToInstant(instant.toEpochMilli()))
    }

    @Test
    fun `precision below a millisecond is dropped`() {
        val instant = Instant.parse("2026-10-03T16:42:00.123456Z")

        val restored = converters.epochMillisToInstant(converters.instantToEpochMillis(instant))

        assertEquals(Instant.parse("2026-10-03T16:42:00.123Z"), restored)
    }

    @Test
    fun `null stays null`() {
        assertNull(converters.instantToEpochMillis(null))
        assertNull(converters.epochMillisToInstant(null))
    }
}
