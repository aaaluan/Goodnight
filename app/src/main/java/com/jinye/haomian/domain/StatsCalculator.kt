package com.jinye.haomian.domain

import com.jinye.haomian.data.db.SleepRecordEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class DayStat(
    val date: LocalDate,
    val bedMinutes: Int?,
    val phoneMinutes: Int?,
    val intervalMinutes: Int?,
    val complete: Boolean,
    val isFuture: Boolean,
)

data class WeeklyStats(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val completedDays: Int,
    val avgBedMinutes: Int?,
    val avgPhoneMinutes: Int?,
    val avgIntervalMinutes: Int?,
    val days: List<DayStat>,
)

object StatsCalculator {
    private const val NOON_MINUTES = 12 * 60
    private const val DAY_MINUTES = 24 * 60

    /**
     * Shifts clock minutes into a continuous evening-to-night axis: times before noon are
     * treated as after midnight (00:10 → 1450) so averaging 22:30 and 00:30 lands on 23:30.
     */
    fun normalizeClockMinutes(minutesOfDay: Int): Int =
        if (minutesOfDay < NOON_MINUTES) minutesOfDay + DAY_MINUTES else minutesOfDay

    fun formatNormalized(minutes: Int): String {
        val m = ((minutes % DAY_MINUTES) + DAY_MINUTES) % DAY_MINUTES
        return "%02d:%02d".format(m / 60, m % 60)
    }

    fun minutesOfDay(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val time = Instant.ofEpochMilli(epochMillis).atZone(zone)
        return time.hour * 60 + time.minute
    }

    fun compute(
        records: List<SleepRecordEntity>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WeeklyStats {
        val byDay = records.associateBy { SleepDay.parse(it.sleepDay) }
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)

        val days = (0..6).map { offset ->
            val date = weekStart.plusDays(offset.toLong())
            val record = byDay[date]
            val isFuture = date.isAfter(today)
            if (isFuture || record == null) {
                DayStat(date, null, null, null, complete = false, isFuture = isFuture)
            } else {
                val bed = record.bedTime?.let { normalizeClockMinutes(minutesOfDay(it, zone)) }
                val phone = record.phoneDownTime?.let { normalizeClockMinutes(minutesOfDay(it, zone)) }
                val interval = if (record.bedTime != null && record.phoneDownTime != null) {
                    ((record.phoneDownTime - record.bedTime) / 60_000L).toInt().coerceAtLeast(0)
                } else {
                    null
                }
                DayStat(date, bed, phone, interval, record.isComplete, isFuture = false)
            }
        }

        val elapsedDays = days.filter { !it.isFuture }
        val bedValues = elapsedDays.mapNotNull { it.bedMinutes }
        val phoneValues = elapsedDays.mapNotNull { it.phoneMinutes }
        val intervalValues = elapsedDays.mapNotNull { it.intervalMinutes }

        return WeeklyStats(
            weekStart = weekStart,
            weekEnd = weekEnd,
            completedDays = elapsedDays.count { it.complete },
            avgBedMinutes = bedValues.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            avgPhoneMinutes = phoneValues.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            avgIntervalMinutes = intervalValues.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            days = days,
        )
    }
}
