package com.jinye.haomian.domain

import com.jinye.haomian.data.db.SleepRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class StatsCalculatorTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    // 2026-12-26 is a Saturday, so the week runs Mon 12-21 .. Sun 12-27.
    private val today: LocalDate = LocalDate.of(2026, 12, 26)

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun record(day: LocalDate, bed: Long? = null, phone: Long? = null) = SleepRecordEntity(
        sleepDay = SleepDay.format(day),
        bedTime = bed,
        phoneDownTime = phone,
    )

    @Test
    fun normalizeClockMinutesWrapsAfterMidnight() {
        assertEquals(1350, StatsCalculator.normalizeClockMinutes(22 * 60 + 30))
        assertEquals(1450, StatsCalculator.normalizeClockMinutes(10))
        assertEquals(720, StatsCalculator.normalizeClockMinutes(12 * 60))
        assertEquals(750, StatsCalculator.normalizeClockMinutes(12 * 60 + 30))
        assertEquals(1439, StatsCalculator.normalizeClockMinutes(23 * 60 + 59))
        assertEquals("23:30", StatsCalculator.formatNormalized(1410))
        assertEquals("00:10", StatsCalculator.formatNormalized(1450))
        assertEquals("22:30", StatsCalculator.formatNormalized(1350))
    }

    @Test
    fun averagesHandleTimesAfterMidnight() {
        val d1 = LocalDate.of(2026, 12, 21)
        val d2 = LocalDate.of(2026, 12, 22)
        val records = listOf(
            record(d1, bed = epoch(2026, 12, 21, 22, 30), phone = epoch(2026, 12, 21, 22, 45)),
            // Sleep day 12-22, checked in after midnight on 12-23.
            record(d2, bed = epoch(2026, 12, 23, 0, 30), phone = epoch(2026, 12, 23, 0, 50)),
        )
        val stats = StatsCalculator.compute(records, today, zone)

        assertEquals(LocalDate.of(2026, 12, 21), stats.weekStart)
        assertEquals(LocalDate.of(2026, 12, 27), stats.weekEnd)
        assertEquals(2, stats.successDays)
        // (22:30 = 1350, 00:30 = 1470) -> 1410 = 23:30
        assertEquals(1410, stats.avgBedMinutes)
        assertEquals("23:30", StatsCalculator.formatNormalized(stats.avgBedMinutes!!))
        // (22:45 = 1365, 00:50 = 1490) -> 1427.5 -> 1428 = 23:48
        assertEquals(1428, stats.avgPhoneMinutes)
        // intervals 15 and 20 minutes -> 17.5 -> 18
        assertEquals(18, stats.avgIntervalMinutes)
    }

    @Test
    fun onlyCurrentWeekUpToTodayIsCounted() {
        val lastSunday = LocalDate.of(2026, 12, 20)
        val nextMonday = LocalDate.of(2026, 12, 28)
        val records = listOf(
            record(lastSunday, bed = epoch(2026, 12, 20, 22, 0), phone = epoch(2026, 12, 20, 22, 10)),
            record(LocalDate.of(2026, 12, 21), bed = epoch(2026, 12, 21, 23, 0), phone = epoch(2026, 12, 21, 23, 30)),
            record(nextMonday, bed = epoch(2026, 12, 28, 22, 0), phone = epoch(2026, 12, 28, 22, 15)),
        )
        val stats = StatsCalculator.compute(records, today, zone)

        assertEquals(1, stats.successDays)
        assertEquals(7, stats.days.size)
        assertEquals(1380, stats.avgBedMinutes) // 23:00 from Monday only
        assertEquals(30, stats.avgIntervalMinutes)
        assertFalse(stats.days[0].isFuture)
        assertFalse(stats.days[5].isFuture) // Saturday = today
        assertTrue(stats.days[6].isFuture) // Sunday 12-27
        assertEquals(LocalDate.of(2026, 12, 21), stats.days[0].date)
        assertEquals(LocalDate.of(2026, 12, 27), stats.days[6].date)
    }

    @Test
    fun bedOnlyDayCountsAsSuccess() {
        val records = listOf(record(LocalDate.of(2026, 12, 23), bed = epoch(2026, 12, 23, 22, 30)))
        val stats = StatsCalculator.compute(records, today, zone)

        assertEquals(1, stats.successDays)
        assertEquals(1350, stats.avgBedMinutes)
        assertNull(stats.avgPhoneMinutes)
        assertNull(stats.avgIntervalMinutes)
        val day = stats.days[2]
        assertTrue(day.success)
        assertNotNull(day.bedMinutes)
        assertNull(day.phoneMinutes)
    }

    @Test
    fun phoneOnlyDayDoesNotCountAsSuccess() {
        val records = listOf(record(LocalDate.of(2026, 12, 23), phone = epoch(2026, 12, 23, 22, 30)))
        val stats = StatsCalculator.compute(records, today, zone)

        assertEquals(0, stats.successDays)
        assertNull(stats.avgBedMinutes)
        assertEquals(1350, stats.avgPhoneMinutes)
        assertNull(stats.avgIntervalMinutes)
        val day = stats.days[2]
        assertFalse(day.success)
        assertNull(day.bedMinutes)
        assertNotNull(day.phoneMinutes)
    }

    @Test
    fun emptyRecordsGiveNoAverages() {
        val stats = StatsCalculator.compute(emptyList(), today, zone)
        assertEquals(0, stats.successDays)
        assertNull(stats.avgBedMinutes)
        assertNull(stats.avgPhoneMinutes)
        assertNull(stats.avgIntervalMinutes)
        assertEquals(7, stats.days.size)
    }

    @Test
    fun intervalIsNeverNegative() {
        val day = LocalDate.of(2026, 12, 22)
        val records = listOf(
            record(day, bed = epoch(2026, 12, 22, 23, 0), phone = epoch(2026, 12, 22, 22, 40)),
        )
        val stats = StatsCalculator.compute(records, today, zone)
        assertEquals(0, stats.avgIntervalMinutes)
        assertEquals(1, stats.successDays)
    }

    @Test
    fun editingRecordChangesStats() {
        val d1 = LocalDate.of(2026, 12, 22)
        val d2 = LocalDate.of(2026, 12, 23)
        val initial = listOf(
            record(d1, bed = epoch(2026, 12, 22, 22, 30), phone = epoch(2026, 12, 22, 22, 45)),
            record(d2, bed = epoch(2026, 12, 23, 22, 30), phone = epoch(2026, 12, 23, 22, 45)),
        )
        assertEquals(2, StatsCalculator.compute(initial, today, zone).successDays)

        // Delete the phone-down time of the second day: still a success, only the interval is gone.
        val edited = listOf(initial[0], initial[1].copy(phoneDownTime = null))
        val stats = StatsCalculator.compute(edited, today, zone)
        assertEquals(2, stats.successDays)
        assertEquals(15, stats.avgIntervalMinutes)
        assertTrue(stats.days[2].success)
        assertNull(stats.days[2].intervalMinutes)

        // Delete the bed time of the first day: it is no longer a successful check-in.
        val withoutBed = listOf(initial[0].copy(bedTime = null), initial[1])
        val afterBedDelete = StatsCalculator.compute(withoutBed, today, zone)
        assertEquals(1, afterBedDelete.successDays)
        assertFalse(afterBedDelete.days[1].success)
        assertNotNull(afterBedDelete.days[1].phoneMinutes)
    }
}
