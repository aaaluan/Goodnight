package com.jinye.haomian.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class SleepDayTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun sleepDayRollsOverAtFourAm() {
        assertEquals(LocalDate.of(2026, 12, 26), SleepDay.of(millis(2026, 12, 26, 23, 30), zone))
        assertEquals(LocalDate.of(2026, 12, 26), SleepDay.of(millis(2026, 12, 27, 0, 5), zone))
        assertEquals(LocalDate.of(2026, 12, 26), SleepDay.of(millis(2026, 12, 27, 3, 59), zone))
        assertEquals(LocalDate.of(2026, 12, 27), SleepDay.of(millis(2026, 12, 27, 4, 0), zone))
        assertEquals(LocalDate.of(2026, 12, 27), SleepDay.of(millis(2026, 12, 27, 12, 0), zone))
    }

    @Test
    fun sleepDayAcrossMonthAndYearBoundary() {
        assertEquals(LocalDate.of(2026, 12, 31), SleepDay.of(millis(2027, 1, 1, 2, 30), zone))
        assertEquals(LocalDate.of(2026, 11, 30), SleepDay.of(millis(2026, 12, 1, 0, 0), zone))
    }

    @Test
    fun instantForPlacesEarlyMorningTimesOnNextCalendarDay() {
        val day = LocalDate.of(2026, 12, 26)
        assertEquals(millis(2026, 12, 26, 22, 30), SleepDay.instantFor(day, LocalTime.of(22, 30), zone))
        assertEquals(millis(2026, 12, 27, 0, 10), SleepDay.instantFor(day, LocalTime.of(0, 10), zone))
        assertEquals(millis(2026, 12, 27, 3, 30), SleepDay.instantFor(day, LocalTime.of(3, 30), zone))
        assertEquals(millis(2026, 12, 26, 4, 0), SleepDay.instantFor(day, LocalTime.of(4, 0), zone))
    }

    @Test
    fun roundTripForAfterMidnightCheckIn() {
        val checkInAt = millis(2026, 12, 27, 1, 20)
        val day = SleepDay.of(checkInAt, zone)
        assertEquals(LocalDate.of(2026, 12, 26), day)
        val clock = SleepDay.clockTimeOf(checkInAt, zone)
        assertEquals(LocalTime.of(1, 20), clock)
        assertEquals(checkInAt, SleepDay.instantFor(day, clock, zone))
    }

    @Test
    fun formatAndParseRoundTrip() {
        val day = LocalDate.of(2026, 12, 26)
        assertEquals("2026-12-26", SleepDay.format(day))
        assertEquals(day, SleepDay.parse("2026-12-26"))
        assertEquals("22:05", SleepDay.formatClock(22, 5))
        assertEquals("22:05", SleepDay.formatClock(millis(2026, 12, 26, 22, 5), zone))
    }
}
