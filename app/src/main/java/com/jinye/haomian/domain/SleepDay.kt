package com.jinye.haomian.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * A "sleep day" runs from 04:00 to 04:00 the next morning, so anything logged between
 * midnight and 04:00 belongs to the previous evening's record.
 */
object SleepDay {
    const val BOUNDARY_HOUR = 4
    private val ISO: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun of(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate {
        val dateTime = Instant.ofEpochMilli(epochMillis).atZone(zone)
        return if (dateTime.hour < BOUNDARY_HOUR) dateTime.toLocalDate().minusDays(1) else dateTime.toLocalDate()
    }

    fun instantFor(day: LocalDate, time: LocalTime, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = if (time.hour < BOUNDARY_HOUR) day.plusDays(1) else day
        return ZonedDateTime.of(date, time, zone).toInstant().toEpochMilli()
    }

    fun clockTimeOf(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime().withSecond(0).withNano(0)

    fun format(day: LocalDate): String = day.format(ISO)

    fun parse(value: String): LocalDate = LocalDate.parse(value, ISO)

    fun formatClock(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = clockTimeOf(epochMillis, zone)
        return formatClock(time.hour, time.minute)
    }

    fun formatClock(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
}

object DateLabels {
    fun monthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    fun weekday(date: LocalDate): String = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "周一"
        java.time.DayOfWeek.TUESDAY -> "周二"
        java.time.DayOfWeek.WEDNESDAY -> "周三"
        java.time.DayOfWeek.THURSDAY -> "周四"
        java.time.DayOfWeek.FRIDAY -> "周五"
        java.time.DayOfWeek.SATURDAY -> "周六"
        java.time.DayOfWeek.SUNDAY -> "周日"
    }

    fun weekdayShort(date: LocalDate): String = when (date.dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> "一"
        java.time.DayOfWeek.TUESDAY -> "二"
        java.time.DayOfWeek.WEDNESDAY -> "三"
        java.time.DayOfWeek.THURSDAY -> "四"
        java.time.DayOfWeek.FRIDAY -> "五"
        java.time.DayOfWeek.SATURDAY -> "六"
        java.time.DayOfWeek.SUNDAY -> "日"
    }

    fun full(date: LocalDate): String = "${monthDay(date)} ${weekday(date)}"
}
