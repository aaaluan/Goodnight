package com.jinye.haomian.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.floor

enum class OccasionKind { FESTIVAL, SOLAR_TERM }

/** A traditional Chinese festival or one of the 24 solar terms. */
data class Occasion(
    val key: String,
    val name: String,
    val shortName: String,
    val kind: OccasionKind,
)

data class LunarDate(
    val year: Int,
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean,
)

/**
 * Chinese calendar helper: lunar conversion (1900-2100), traditional festivals and the 24 solar
 * terms (2000-2099, "寿星公式" with the published 21st-century constants and exception years).
 */
object ChineseCalendar {
    val FIRST_SUPPORTED_DATE: LocalDate = LocalDate.of(1900, 1, 31)
    val LAST_SUPPORTED_DATE: LocalDate = LocalDate.of(2100, 12, 31)
    const val SOLAR_TERM_FIRST_YEAR = 2000
    const val SOLAR_TERM_LAST_YEAR = 2099

    private val LUNAR_BASE: LocalDate = LocalDate.of(1900, 1, 31)
    private const val LUNAR_FIRST_YEAR = 1900
    private const val LUNAR_LAST_YEAR = 2100

    // Lunar year info for 1900..2100: low 4 bits = leap month (0 = none), bit 0x10000 = leap month
    // has 30 days, bits 0x8000..0x10 = months 1..12 (1 = 30 days, 0 = 29 days).
    private val LUNAR_INFO = intArrayOf(
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900-1909
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910-1919
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920-1929
        0x06566, 0x0d4a0, 0x0ea50, 0x16a95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930-1939
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940-1949
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950-1959
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960-1969
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970-1979
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980-1989
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x05ac0, 0x0ab60, 0x096d5, 0x092e0, // 1990-1999
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000-2009
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010-2019
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020-2029
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030-2039
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040-2049
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06aa0, 0x1a6c4, 0x0aae0, // 2050-2059
        0x092e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060-2069
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070-2079
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080-2089
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090-2099
        0x0d520, // 2100
    )

    private val SPRING_FESTIVAL = Occasion("春节", "春节", "春节", OccasionKind.FESTIVAL)
    private val LANTERN_FESTIVAL = Occasion("元宵", "元宵节", "元宵", OccasionKind.FESTIVAL)
    private val DRAGON_HEAD_RAISING = Occasion("龙抬头", "龙抬头", "龙抬头", OccasionKind.FESTIVAL)
    private val DRAGON_BOAT_FESTIVAL = Occasion("端午", "端午节", "端午", OccasionKind.FESTIVAL)
    private val QIXI_FESTIVAL = Occasion("七夕", "七夕节", "七夕", OccasionKind.FESTIVAL)
    private val MID_AUTUMN_FESTIVAL = Occasion("中秋", "中秋节", "中秋", OccasionKind.FESTIVAL)
    private val DOUBLE_NINTH_FESTIVAL = Occasion("重阳", "重阳节", "重阳", OccasionKind.FESTIVAL)
    private val LABA_FESTIVAL = Occasion("腊八", "腊八节", "腊八", OccasionKind.FESTIVAL)
    private val NEW_YEARS_EVE = Occasion("除夕", "除夕", "除夕", OccasionKind.FESTIVAL)

    val solarTermNames: List<String> = listOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分",
        "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分",
        "寒露", "霜降", "立冬", "小雪", "大雪", "冬至",
    )

    private val solarTermOccasions: List<Occasion> =
        solarTermNames.map { Occasion(it, it, it, OccasionKind.SOLAR_TERM) }

    val festivalKeys: List<String> = listOf("春节", "元宵", "龙抬头", "端午", "七夕", "中秋", "重阳", "腊八", "除夕")

    /** 21st-century C constants of the "寿星公式", in [solarTermNames] order. */
    private val SOLAR_TERM_C = doubleArrayOf(
        5.39, 20.12, 3.87, 18.73, 5.63, 20.645, 4.81, 20.10,
        5.52, 21.04, 5.675, 21.37, 7.105, 22.83, 7.50, 23.13,
        7.645, 23.04, 8.32, 23.45, 7.45, 22.36, 7.18, 21.93,
    )

    // Published exception years of the 21st-century formula: year -> (term index -> day offset).
    private val SOLAR_TERM_DELTA: Map<Int, Map<Int, Int>> = mapOf(
        2002 to mapOf(14 to 1),   // 立秋 8月8日
        2008 to mapOf(9 to 1),    // 小满 5月21日
        2016 to mapOf(12 to 1),   // 小暑 7月7日
        2021 to mapOf(23 to -1),  // 冬至 12月21日
        2026 to mapOf(3 to -1),   // 雨水 2月18日
        2082 to mapOf(1 to 1),    // 大寒 1月20日
    )

    private fun leapMonth(year: Int): Int = LUNAR_INFO[year - LUNAR_FIRST_YEAR] and 0xf

    private fun leapDays(year: Int): Int =
        if (leapMonth(year) != 0) {
            if (LUNAR_INFO[year - LUNAR_FIRST_YEAR] and 0x10000 != 0) 30 else 29
        } else {
            0
        }

    private fun monthDays(year: Int, month: Int): Int =
        if (LUNAR_INFO[year - LUNAR_FIRST_YEAR] and (0x10000 shr month) != 0) 30 else 29

    private fun yearDays(year: Int): Int {
        var sum = 348
        var bit = 0x8000
        while (bit > 0x8) {
            if (LUNAR_INFO[year - LUNAR_FIRST_YEAR] and bit != 0) sum += 1
            bit = bit shr 1
        }
        return sum + leapDays(year)
    }

    fun lunarOf(date: LocalDate): LunarDate? {
        if (date.isBefore(FIRST_SUPPORTED_DATE) || date.isAfter(LAST_SUPPORTED_DATE)) return null
        var offset = ChronoUnit.DAYS.between(LUNAR_BASE, date).toInt()
        var year = LUNAR_FIRST_YEAR
        while (year <= LUNAR_LAST_YEAR) {
            val days = yearDays(year)
            if (offset < days) break
            offset -= days
            year++
        }
        if (year > LUNAR_LAST_YEAR) return null
        val leap = leapMonth(year)
        var month = 1
        var isLeap = false
        while (true) {
            val days = if (isLeap) leapDays(year) else monthDays(year, month)
            if (offset < days) break
            offset -= days
            if (leap > 0 && !isLeap && month == leap) {
                isLeap = true
            } else {
                isLeap = false
                month++
            }
        }
        return LunarDate(year, month, offset + 1, isLeap)
    }

    fun festivalOf(date: LocalDate): Occasion? {
        val lunar = lunarOf(date) ?: return null
        if (lunar.isLeapMonth) return null
        return when {
            lunar.month == 1 && lunar.day == 1 -> SPRING_FESTIVAL
            lunar.month == 1 && lunar.day == 15 -> LANTERN_FESTIVAL
            lunar.month == 2 && lunar.day == 2 -> DRAGON_HEAD_RAISING
            lunar.month == 5 && lunar.day == 5 -> DRAGON_BOAT_FESTIVAL
            lunar.month == 7 && lunar.day == 7 -> QIXI_FESTIVAL
            lunar.month == 8 && lunar.day == 15 -> MID_AUTUMN_FESTIVAL
            lunar.month == 9 && lunar.day == 9 -> DOUBLE_NINTH_FESTIVAL
            lunar.month == 12 && lunar.day == 8 -> LABA_FESTIVAL
            lunar.month == 12 && lunar.day == monthDays(lunar.year, 12) -> NEW_YEARS_EVE
            else -> null
        }
    }

    /** The solar term falling on [date], or null when [date] is not a term day. */
    fun solarTermOf(date: LocalDate): Occasion? {
        val year = date.year
        if (year < SOLAR_TERM_FIRST_YEAR || year > SOLAR_TERM_LAST_YEAR) return null
        val first = (date.monthValue - 1) * 2
        for (index in intArrayOf(first, first + 1)) {
            if (solarTermDate(year, index) == date) return solarTermOccasions[index]
        }
        return null
    }

    /** Date of the [index]-th solar term of [year] (0 = 小寒 … 23 = 冬至); null outside 2000-2099. */
    fun solarTermDate(year: Int, index: Int): LocalDate? {
        if (year < SOLAR_TERM_FIRST_YEAR || year > SOLAR_TERM_LAST_YEAR) return null
        if (index !in 0 until 24) return null
        val y = year - SOLAR_TERM_FIRST_YEAR
        // January/February terms count the leap day of 2000 (a leap year) differently.
        val leapYears = if (index <= 3) Math.floorDiv(y - 1, 4) else y / 4
        val base = floor(y * 0.24219 + SOLAR_TERM_C[index]).toInt()
        val day = base - leapYears + (SOLAR_TERM_DELTA[year]?.get(index) ?: 0)
        return LocalDate.of(year, index / 2 + 1, day)
    }

    /** Traditional festival first, then solar term; empty on ordinary days. */
    fun occasionsOf(date: LocalDate): List<Occasion> = buildList {
        festivalOf(date)?.let { add(it) }
        solarTermOf(date)?.let { add(it) }
    }

    /** All festivals and solar terms of [month], sorted by date (festival before term on one day). */
    fun occasionsInMonth(month: YearMonth): List<Pair<LocalDate, Occasion>> {
        val result = mutableListOf<Pair<LocalDate, Occasion>>()
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            festivalOf(date)?.let { result += date to it }
        }
        if (month.year in SOLAR_TERM_FIRST_YEAR..SOLAR_TERM_LAST_YEAR) {
            val first = (month.monthValue - 1) * 2
            for (index in intArrayOf(first, first + 1)) {
                val date = solarTermDate(month.year, index) ?: continue
                result += date to solarTermOccasions[index]
            }
        }
        return result.sortedWith(compareBy({ it.first }, { it.second.kind.ordinal }))
    }
}
