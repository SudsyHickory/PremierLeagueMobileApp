package com.example.premierleagueapp.ui.start

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class StartFormatTest {

    @Test
    fun `kickoff label matches the mockup`() {
        assertEquals("sob 17.10 • 16:00", formatKickoffLabel(LocalDateTime.of(2026, 10, 17, 16, 0)))
        assertEquals("nd 18.10 • 17:30", formatKickoffLabel(LocalDateTime.of(2026, 10, 18, 17, 30)))
    }

    @Test
    fun `kickoff label uses short polish weekday names`() {
        // 12–18 października 2026 to poniedziałek–niedziela.
        val names = (12..18).map { day ->
            formatKickoffLabel(LocalDateTime.of(2026, 10, day, 12, 0)).substringBefore(' ')
        }

        assertEquals(listOf("pon", "wt", "śr", "czw", "pt", "sob", "nd"), names)
    }

    @Test
    fun `kickoff label pads day, month, hour and minute`() {
        assertEquals("sob 02.01 • 09:05", formatKickoffLabel(LocalDateTime.of(2027, 1, 2, 9, 5)))
    }
}
