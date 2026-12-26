package com.jinye.haomian.domain

import java.time.LocalDate

object StreakCalculator {
    /**
     * Counts consecutive complete days ending today (or yesterday if today is not complete yet),
     * so an unfinished "today" never breaks the streak.
     */
    fun currentStreak(completedDays: Set<LocalDate>, today: LocalDate): Int {
        var cursor = if (today in completedDays) today else today.minusDays(1)
        var count = 0
        while (cursor in completedDays) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }
}
