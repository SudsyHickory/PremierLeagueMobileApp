package com.example.premierleagueapp.ui.matches

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MatchdayFormatTest {

    @Test
    fun `day header is upper case weekday and day with month in genitive`() {
        assertEquals("SOBOTA, 3 PAŹDZIERNIKA", formatDayHeader(LocalDate.of(2026, 10, 3)))
        assertEquals("NIEDZIELA, 4 PAŹDZIERNIKA", formatDayHeader(LocalDate.of(2026, 10, 4)))
    }

    @Test
    fun `single day range`() {
        val day = LocalDate.of(2026, 10, 3)

        assertEquals("3 października", formatDateRange(day, day))
    }

    @Test
    fun `range within one month`() {
        assertEquals(
            "3–4 października",
            formatDateRange(LocalDate.of(2026, 10, 3), LocalDate.of(2026, 10, 4))
        )
    }

    @Test
    fun `range across months`() {
        assertEquals(
            "30 września – 1 października",
            formatDateRange(LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 1))
        )
    }

    @Test
    fun `range across years shows years`() {
        assertEquals(
            "30 grudnia 2026 – 2 stycznia 2027",
            formatDateRange(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 2))
        )
    }
}
