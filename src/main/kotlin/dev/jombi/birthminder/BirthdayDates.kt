package dev.jombi.birthminder

import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

val SEOUL: TimeZone = TimeZone.of("Asia/Seoul")

// The original database stores every birthday in the leap year 2000.
internal fun LocalDate.asBirthday(): LocalDate = LocalDate(2000, month, day)

internal fun parseBirthday(value: String): LocalDate? {
    val parts = value.split('/')
    if (parts.size != 2) return null
    val month = parts[0].toIntOrNull() ?: return null
    val day = parts[1].toIntOrNull() ?: return null
    return try {
        LocalDate(2000, month, day)
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal fun birthdayDatesFor(today: LocalDate): List<LocalDate> = listOf(
    today.asBirthday(),
    today.minus(1, DateTimeUnit.DAY).asBirthday(),
)

internal fun nextSeoulMidnight(now: Instant): Instant =
    now.toLocalDateTime(SEOUL).date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(SEOUL)
