package dev.jombi.birthminder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class BirthdayDatesTest {
    @Test
    fun `birthdays use year 2000 and accept leap day`() {
        assertEquals(LocalDate(2000, 12, 31), parseBirthday("12/31"))
        assertEquals(LocalDate(2000, 2, 29), parseBirthday("02/29"))
        assertEquals(LocalDate(2000, 1, 2), parseBirthday("1/2"))
    }

    @Test
    fun `invalid dates and extra components are rejected`() {
        for (input in listOf("", "0229", "2/30", "13/1", "0/1", "1/0", "hello/world", "1/2/3", "1/")) {
            assertNull(parseBirthday(input), input)
        }
    }

    @Test
    fun `new year still removes December 31 birthday roles`() {
        assertEquals(
            listOf(LocalDate(2000, 1, 1), LocalDate(2000, 12, 31)),
            birthdayDatesFor(LocalDate(2026, 1, 1)),
        )
    }

    @Test
    fun `March first uses the actual previous day before normalizing year`() {
        assertEquals(
            listOf(LocalDate(2000, 3, 1), LocalDate(2000, 2, 28)),
            birthdayDatesFor(LocalDate(2026, 3, 1)),
        )
        assertEquals(
            listOf(LocalDate(2000, 3, 1), LocalDate(2000, 2, 29)),
            birthdayDatesFor(LocalDate(2028, 3, 1)),
        )
    }

    @Test
    fun `next midnight uses Seoul even when UTC has a different date`() {
        assertEquals(
            Instant.parse("2026-09-19T15:00:00Z"),
            nextSeoulMidnight(Instant.parse("2026-09-18T15:01:00Z")),
        )
        assertEquals(
            Instant.parse("2026-09-18T15:00:00Z"),
            nextSeoulMidnight(Instant.parse("2026-09-18T14:59:59Z")),
        )
    }
}
