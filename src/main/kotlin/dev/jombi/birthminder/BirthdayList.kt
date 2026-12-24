package dev.jombi.birthminder

import kotlinx.datetime.LocalDate

internal fun formatBirthdayList(birthdays: List<Pair<Long, LocalDate>>): List<String> {
    if (birthdays.isEmpty()) return listOf("등록된 생일이 없습니다.")

    val months = birthdays
        .sortedWith(compareBy({ it.second.month.ordinal }, { it.second.day }, { it.first }))
        .groupBy { it.second.month }
    val pages = mutableListOf<String>()
    val page = StringBuilder()

    for ((month, members) in months) {
        val monthNumber = month.ordinal + 1
        val heading = "**${monthNumber}월**"
        for ((index, entry) in members.withIndex()) {
            val (userId, birthday) = entry
            val date = "${monthNumber.toString().padStart(2, '0')}/${birthday.day.toString().padStart(2, '0')}"
            val line = "$date · <@$userId>"
            var prefix = if (index == 0) {
                (if (page.isEmpty()) "" else "\n\n") + heading + "\n"
            } else {
                "\n"
            }

            // Repeat the month heading when a group spans multiple Discord messages.
            if (page.length + prefix.length + line.length > 2_000) {
                pages += page.toString()
                page.clear()
                prefix = heading + (if (index == 0) "" else " (계속)") + "\n"
            }
            page.append(prefix).append(line)
        }
    }
    pages += page.toString()
    return pages
}
