package com.jinye.haomian.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 26)

    private fun daysAgo(vararg offsets: Int): Set<LocalDate> =
        offsets.map { today.minusDays(it.toLong()) }.toSet()

    @Test
    fun emptyHistoryIsZero() {
        assertEquals(0, StreakCalculator.currentStreak(emptySet(), today))
    }

    @Test
    fun unfinishedTodayKeepsYesterdayStreak() {
        assertEquals(2, StreakCalculator.currentStreak(daysAgo(1, 2), today))
    }

    @Test
    fun completedTodayExtendsStreak() {
        assertEquals(3, StreakCalculator.currentStreak(daysAgo(0, 1, 2), today))
    }

    @Test
    fun gapResetsStreak() {
        assertEquals(1, StreakCalculator.currentStreak(daysAgo(1, 3, 4), today))
        assertEquals(0, StreakCalculator.currentStreak(daysAgo(2, 3), today))
    }

    @Test
    fun onlyConsecutiveDaysCount() {
        assertEquals(2, StreakCalculator.currentStreak(daysAgo(0, 1, 3, 4), today))
    }

    @Test
    fun editingHistoryRecalculatesStreak() {
        val before = daysAgo(0, 1, 2)
        assertEquals(3, StreakCalculator.currentStreak(before, today))
        val after = before - today.minusDays(1)
        assertEquals(1, StreakCalculator.currentStreak(after, today))
    }

    @Test
    fun futureDaysAreIgnored() {
        assertEquals(1, StreakCalculator.currentStreak(setOf(today, today.plusDays(1)), today))
    }

    @Test
    fun partialDaysAreNotIncludedInCompletedSet() {
        // A day where only one check-in is done is simply absent from the completed set.
        val completed = daysAgo(0, 2)
        assertEquals(1, StreakCalculator.currentStreak(completed, today))
    }
}
