package com.jinye.haomian.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ChineseCalendarTest {

    private fun date(year: Int, month: Int, day: Int): LocalDate = LocalDate.of(year, month, day)

    private fun occasionsOfYear(year: Int): List<Pair<LocalDate, Occasion>> =
        (1..12).flatMap { month -> ChineseCalendar.occasionsInMonth(YearMonth.of(year, month)) }

    private fun festivalsOf(year: Int): List<Pair<LocalDate, String>> =
        occasionsOfYear(year)
            .filter { it.second.kind == OccasionKind.FESTIVAL }
            .map { it.first to it.second.key }

    private fun termsOf(year: Int): List<Pair<LocalDate, String>> =
        occasionsOfYear(year)
            .filter { it.second.kind == OccasionKind.SOLAR_TERM }
            .map { it.first to it.second.name }

    @Test
    fun lunarConversionMatchesKnownAnchors() {
        assertEquals(LunarDate(1900, 1, 1, false), ChineseCalendar.lunarOf(date(1900, 1, 31)))
        assertEquals(LunarDate(2026, 1, 1, false), ChineseCalendar.lunarOf(date(2026, 2, 17)))
        assertEquals(LunarDate(2025, 12, 17, false), ChineseCalendar.lunarOf(date(2026, 2, 4)))
        assertEquals(LunarDate(2026, 1, 2, false), ChineseCalendar.lunarOf(date(2026, 2, 18)))
        assertEquals(LunarDate(2026, 2, 2, false), ChineseCalendar.lunarOf(date(2026, 3, 20)))
        assertEquals(LunarDate(2026, 8, 13, false), ChineseCalendar.lunarOf(date(2026, 9, 23)))
        assertEquals(LunarDate(2026, 11, 14, false), ChineseCalendar.lunarOf(date(2026, 12, 22)))
        assertEquals(LunarDate(2025, 6, 1, true), ChineseCalendar.lunarOf(date(2025, 7, 25)))
        assertEquals(LunarDate(2026, 12, 13, false), ChineseCalendar.lunarOf(date(2027, 1, 20)))
    }

    @Test
    fun lunarConversionRejectsDatesOutsideSupportedRange() {
        assertNull(ChineseCalendar.lunarOf(date(1900, 1, 30)))
        assertNull(ChineseCalendar.lunarOf(date(2101, 1, 1)))
        assertNotNull(ChineseCalendar.lunarOf(date(2100, 12, 31)))
    }

    @Test
    fun lunarFestivalsMatchPublishedDates() {
        assertEquals(
            listOf(
                date(2024, 1, 18) to "腊八",
                date(2024, 2, 9) to "除夕",
                date(2024, 2, 10) to "春节",
                date(2024, 2, 24) to "元宵",
                date(2024, 3, 11) to "龙抬头",
                date(2024, 6, 10) to "端午",
                date(2024, 8, 10) to "七夕",
                date(2024, 9, 17) to "中秋",
                date(2024, 10, 11) to "重阳",
            ),
            festivalsOf(2024),
        )
        assertEquals(
            listOf(
                date(2025, 1, 7) to "腊八",
                date(2025, 1, 28) to "除夕",
                date(2025, 1, 29) to "春节",
                date(2025, 2, 12) to "元宵",
                date(2025, 3, 1) to "龙抬头",
                date(2025, 5, 31) to "端午",
                date(2025, 8, 29) to "七夕",
                date(2025, 10, 6) to "中秋",
                date(2025, 10, 29) to "重阳",
            ),
            festivalsOf(2025),
        )
        assertEquals(
            listOf(
                date(2026, 1, 26) to "腊八",
                date(2026, 2, 16) to "除夕",
                date(2026, 2, 17) to "春节",
                date(2026, 3, 3) to "元宵",
                date(2026, 3, 20) to "龙抬头",
                date(2026, 6, 19) to "端午",
                date(2026, 8, 19) to "七夕",
                date(2026, 9, 25) to "中秋",
                date(2026, 10, 18) to "重阳",
            ),
            festivalsOf(2026),
        )
        assertEquals(
            listOf(
                date(2027, 1, 15) to "腊八",
                date(2027, 2, 5) to "除夕",
                date(2027, 2, 6) to "春节",
                date(2027, 2, 20) to "元宵",
                date(2027, 3, 9) to "龙抬头",
                date(2027, 6, 9) to "端午",
                date(2027, 8, 8) to "七夕",
                date(2027, 9, 15) to "中秋",
                date(2027, 10, 8) to "重阳",
            ),
            festivalsOf(2027),
        )
    }

    @Test
    fun newYearsEveFollowsTheLengthOfTheTwelfthMonth() {
        assertEquals("除夕", ChineseCalendar.festivalOf(date(2026, 2, 16))?.key)
        assertNull(ChineseCalendar.festivalOf(date(2026, 2, 15)))
        assertEquals("除夕", ChineseCalendar.festivalOf(date(2025, 1, 28))?.key)
        assertNull(ChineseCalendar.festivalOf(date(2025, 1, 27)))
        assertEquals("除夕", ChineseCalendar.festivalOf(date(2024, 2, 9))?.key)
        assertEquals("春节", ChineseCalendar.festivalOf(date(2024, 2, 10))?.key)
    }

    @Test
    fun leapMonthsNeverCountAsFestivals() {
        // 2025 闰六月初一
        assertNull(ChineseCalendar.festivalOf(date(2025, 7, 25)))
        assertTrue(ChineseCalendar.occasionsOf(date(2025, 7, 25)).isEmpty())
        // 2023 闰二月初二不是龙抬头
        val leapSecond = ChineseCalendar.lunarOf(date(2023, 3, 23))!!
        assertEquals(LunarDate(2023, 2, 2, true), leapSecond)
        assertNull(ChineseCalendar.festivalOf(date(2023, 3, 23)))
    }

    @Test
    fun solarTermsMatchPublishedTables() {
        assertEquals(
            listOf(
                date(2000, 1, 6) to "小寒", date(2000, 1, 21) to "大寒", date(2000, 2, 4) to "立春", date(2000, 2, 19) to "雨水",
                date(2000, 3, 5) to "惊蛰", date(2000, 3, 20) to "春分", date(2000, 4, 4) to "清明", date(2000, 4, 20) to "谷雨",
                date(2000, 5, 5) to "立夏", date(2000, 5, 21) to "小满", date(2000, 6, 5) to "芒种", date(2000, 6, 21) to "夏至",
                date(2000, 7, 7) to "小暑", date(2000, 7, 22) to "大暑", date(2000, 8, 7) to "立秋", date(2000, 8, 23) to "处暑",
                date(2000, 9, 7) to "白露", date(2000, 9, 23) to "秋分", date(2000, 10, 8) to "寒露", date(2000, 10, 23) to "霜降",
                date(2000, 11, 7) to "立冬", date(2000, 11, 22) to "小雪", date(2000, 12, 7) to "大雪", date(2000, 12, 21) to "冬至",
            ),
            termsOf(2000),
        )
        assertEquals(
            listOf(
                date(2024, 1, 6) to "小寒", date(2024, 1, 20) to "大寒", date(2024, 2, 4) to "立春", date(2024, 2, 19) to "雨水",
                date(2024, 3, 5) to "惊蛰", date(2024, 3, 20) to "春分", date(2024, 4, 4) to "清明", date(2024, 4, 19) to "谷雨",
                date(2024, 5, 5) to "立夏", date(2024, 5, 20) to "小满", date(2024, 6, 5) to "芒种", date(2024, 6, 21) to "夏至",
                date(2024, 7, 6) to "小暑", date(2024, 7, 22) to "大暑", date(2024, 8, 7) to "立秋", date(2024, 8, 22) to "处暑",
                date(2024, 9, 7) to "白露", date(2024, 9, 22) to "秋分", date(2024, 10, 8) to "寒露", date(2024, 10, 23) to "霜降",
                date(2024, 11, 7) to "立冬", date(2024, 11, 22) to "小雪", date(2024, 12, 6) to "大雪", date(2024, 12, 21) to "冬至",
            ),
            termsOf(2024),
        )
        assertEquals(
            listOf(
                date(2025, 1, 5) to "小寒", date(2025, 1, 20) to "大寒", date(2025, 2, 3) to "立春", date(2025, 2, 18) to "雨水",
                date(2025, 3, 5) to "惊蛰", date(2025, 3, 20) to "春分", date(2025, 4, 4) to "清明", date(2025, 4, 20) to "谷雨",
                date(2025, 5, 5) to "立夏", date(2025, 5, 21) to "小满", date(2025, 6, 5) to "芒种", date(2025, 6, 21) to "夏至",
                date(2025, 7, 7) to "小暑", date(2025, 7, 22) to "大暑", date(2025, 8, 7) to "立秋", date(2025, 8, 23) to "处暑",
                date(2025, 9, 7) to "白露", date(2025, 9, 23) to "秋分", date(2025, 10, 8) to "寒露", date(2025, 10, 23) to "霜降",
                date(2025, 11, 7) to "立冬", date(2025, 11, 22) to "小雪", date(2025, 12, 7) to "大雪", date(2025, 12, 21) to "冬至",
            ),
            termsOf(2025),
        )
        assertEquals(
            listOf(
                date(2026, 1, 5) to "小寒", date(2026, 1, 20) to "大寒", date(2026, 2, 4) to "立春", date(2026, 2, 18) to "雨水",
                date(2026, 3, 5) to "惊蛰", date(2026, 3, 20) to "春分", date(2026, 4, 5) to "清明", date(2026, 4, 20) to "谷雨",
                date(2026, 5, 5) to "立夏", date(2026, 5, 21) to "小满", date(2026, 6, 5) to "芒种", date(2026, 6, 21) to "夏至",
                date(2026, 7, 7) to "小暑", date(2026, 7, 23) to "大暑", date(2026, 8, 7) to "立秋", date(2026, 8, 23) to "处暑",
                date(2026, 9, 7) to "白露", date(2026, 9, 23) to "秋分", date(2026, 10, 8) to "寒露", date(2026, 10, 23) to "霜降",
                date(2026, 11, 7) to "立冬", date(2026, 11, 22) to "小雪", date(2026, 12, 7) to "大雪", date(2026, 12, 22) to "冬至",
            ),
            termsOf(2026),
        )
        assertEquals(
            listOf(
                date(2027, 1, 5) to "小寒", date(2027, 1, 20) to "大寒", date(2027, 2, 4) to "立春", date(2027, 2, 19) to "雨水",
                date(2027, 3, 6) to "惊蛰", date(2027, 3, 21) to "春分", date(2027, 4, 5) to "清明", date(2027, 4, 20) to "谷雨",
                date(2027, 5, 6) to "立夏", date(2027, 5, 21) to "小满", date(2027, 6, 6) to "芒种", date(2027, 6, 21) to "夏至",
                date(2027, 7, 7) to "小暑", date(2027, 7, 23) to "大暑", date(2027, 8, 8) to "立秋", date(2027, 8, 23) to "处暑",
                date(2027, 9, 8) to "白露", date(2027, 9, 23) to "秋分", date(2027, 10, 8) to "寒露", date(2027, 10, 23) to "霜降",
                date(2027, 11, 7) to "立冬", date(2027, 11, 22) to "小雪", date(2027, 12, 7) to "大雪", date(2027, 12, 22) to "冬至",
            ),
            termsOf(2027),
        )
    }

    @Test
    fun publishedExceptionYearsAreHonoured() {
        assertEquals("立秋", ChineseCalendar.solarTermOf(date(2002, 8, 8))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2002, 8, 7)))
        assertEquals("小满", ChineseCalendar.solarTermOf(date(2008, 5, 21))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2008, 5, 20)))
        assertEquals("小暑", ChineseCalendar.solarTermOf(date(2016, 7, 7))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2016, 7, 6)))
        assertEquals("冬至", ChineseCalendar.solarTermOf(date(2021, 12, 21))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2021, 12, 22)))
        assertEquals("雨水", ChineseCalendar.solarTermOf(date(2026, 2, 18))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2026, 2, 19)))
        assertEquals("大寒", ChineseCalendar.solarTermOf(date(2082, 1, 20))?.key)
        assertNull(ChineseCalendar.solarTermOf(date(2082, 1, 21)))
    }

    @Test
    fun everyYearFrom2000To2099HasAll24TermsInOrder() {
        for (year in 2000..2099) {
            var previous = LocalDate.MIN
            for (index in 0 until 24) {
                val term = ChineseCalendar.solarTermDate(year, index)
                assertNotNull("missing $year/$index", term)
                term!!
                assertTrue("$year term $index out of order", term.isAfter(previous))
                assertEquals(index / 2 + 1, term.monthValue)
                previous = term
            }
        }
        assertNull(ChineseCalendar.solarTermDate(1999, 0))
        assertNull(ChineseCalendar.solarTermDate(2100, 0))
        assertNull(ChineseCalendar.solarTermDate(2026, 24))
        assertNull(ChineseCalendar.solarTermDate(2026, -1))
        assertNull(ChineseCalendar.solarTermOf(date(1999, 12, 22)))
        assertNull(ChineseCalendar.solarTermOf(date(2100, 1, 5)))
    }

    @Test
    fun combinedFestivalAndTermDaysListFestivalFirst() {
        val spring = ChineseCalendar.occasionsOf(date(2026, 3, 20))
        assertEquals(listOf("龙抬头", "春分"), spring.map { it.key })
        val autumn = ChineseCalendar.occasionsOf(date(2027, 8, 8))
        assertEquals(listOf("七夕", "立秋"), autumn.map { it.key })
        assertTrue(ChineseCalendar.occasionsOf(date(2026, 12, 29)).isEmpty())
    }

    @Test
    fun monthOccasionsAreSortedAndIncludeBothKinds() {
        assertEquals(
            listOf(
                date(2026, 2, 4) to "立春",
                date(2026, 2, 16) to "除夕",
                date(2026, 2, 17) to "春节",
                date(2026, 2, 18) to "雨水",
            ),
            ChineseCalendar.occasionsInMonth(YearMonth.of(2026, 2)).map { it.first to it.second.key },
        )
        assertEquals(
            listOf(
                date(2026, 3, 3) to "元宵",
                date(2026, 3, 5) to "惊蛰",
                date(2026, 3, 20) to "龙抬头",
                date(2026, 3, 20) to "春分",
            ),
            ChineseCalendar.occasionsInMonth(YearMonth.of(2026, 3)).map { it.first to it.second.key },
        )
        assertEquals(
            listOf(
                date(2026, 12, 7) to "大雪",
                date(2026, 12, 22) to "冬至",
            ),
            ChineseCalendar.occasionsInMonth(YearMonth.of(2026, 12)).map { it.first to it.second.key },
        )
    }

    @Test
    fun occasionsCarryDisplayNamesAndKinds() {
        val lantern = ChineseCalendar.festivalOf(date(2026, 3, 3))!!
        assertEquals("元宵", lantern.key)
        assertEquals("元宵节", lantern.name)
        assertEquals("元宵", lantern.shortName)
        assertEquals(OccasionKind.FESTIVAL, lantern.kind)

        val doubleNinth = ChineseCalendar.festivalOf(date(2026, 10, 18))!!
        assertEquals("重阳节", doubleNinth.name)
        assertEquals("重阳", doubleNinth.shortName)

        val qingming = ChineseCalendar.solarTermOf(date(2026, 4, 5))!!
        assertEquals("清明", qingming.key)
        assertEquals("清明", qingming.name)
        assertEquals(OccasionKind.SOLAR_TERM, qingming.kind)

        assertEquals(
            listOf("春节", "元宵", "龙抬头", "端午", "七夕", "中秋", "重阳", "腊八", "除夕"),
            ChineseCalendar.festivalKeys,
        )
        assertEquals(24, ChineseCalendar.solarTermNames.size)
    }
}
