package com.jinye.haomian.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PoemLibraryTest {

    @Test
    fun libraryIsLargeEnoughForLongNonRepeatingCycle() {
        assertTrue("expected at least 100 poems, got ${PoemLibrary.all.size}", PoemLibrary.all.size >= 100)
    }

    @Test
    fun idsAreUniqueAndSequential() {
        assertEquals(PoemLibrary.all.indices.map { it + 1 }, PoemLibrary.ids)
        assertEquals(PoemLibrary.all.size, PoemLibrary.ids.toSet().size)
        assertEquals(PoemLibrary.all.size, PoemLibrary.all.map { it.title }.toSet().size)
    }

    @Test
    fun everyPoemIsWellFormed() {
        PoemLibrary.all.forEach { poem ->
            val label = "poem ${poem.id} ${poem.title}"
            assertTrue("$label has blank title", poem.title.isNotBlank())
            assertTrue("$label has blank dynasty", poem.dynasty.isNotBlank())
            assertTrue("$label has blank author", poem.author.isNotBlank())
            assertTrue("$label has too few lines", poem.lines.size >= 4)
            poem.lines.forEach { line ->
                assertTrue("$label has blank line", line.isNotBlank())
                assertTrue("$label line too short: $line", line.length >= 2)
                assertTrue("$label line too long for a column: $line (${line.length})", line.length <= 9)
                assertFalse("$label line contains whitespace: $line", line.any { it.isWhitespace() })
            }
            assertEquals(poem.lines.sumOf { it.length }, poem.charCount)
            assertEquals("${poem.dynasty}·${poem.author}", poem.authorLine)
        }
    }

    @Test
    fun lookupByIdFindsEveryPoemAndRejectsUnknownIds() {
        PoemLibrary.all.forEach { poem ->
            assertEquals(poem, PoemLibrary.byId(poem.id))
        }
        assertNull(PoemLibrary.byId(-1))
        assertNull(PoemLibrary.byId(PoemLibrary.all.size + 100))
        assertNotNull(PoemLibrary.byId(PoemLibrary.ids.first()))
    }

    @Test
    fun fallbackIsStablePerDayAndCoversWholeLibraryWithinOneCycle() {
        val start = LocalDate.of(2026, 12, 29)
        assertEquals(PoemLibrary.fallbackFor(start), PoemLibrary.fallbackFor(start))
        val seen = (0 until PoemLibrary.all.size).map { PoemLibrary.fallbackFor(start.plusDays(it.toLong())).id }
        assertEquals(PoemLibrary.ids.toSet(), seen.toSet())
    }

    @Test
    fun everyFestivalAndSolarTermHasRelatedPoems() {
        val keys = ChineseCalendar.festivalKeys + ChineseCalendar.solarTermNames
        keys.forEach { key ->
            val related = PoemLibrary.poemsForOccasion(key)
            assertTrue("no poems mapped to $key", related.isNotEmpty())
            assertEquals("duplicate poem ids for $key", related.size, related.toSet().size)
            related.forEach { id ->
                assertNotNull("$key maps to unknown poem id $id", PoemLibrary.byId(id))
            }
        }
        assertTrue(PoemLibrary.poemsForOccasion("不存在的节日").isEmpty())
    }

    @Test
    fun everyAddedOccasionPoemIsTaggedToAnOccasion() {
        val tagged = (ChineseCalendar.festivalKeys + ChineseCalendar.solarTermNames)
            .flatMap { PoemLibrary.poemsForOccasion(it) }
            .toSet()
        val untagged = PoemLibrary.all.filter { it.id > 70 && it.id !in tagged }.map { it.title }
        assertTrue("untagged occasion poems: $untagged", untagged.isEmpty())
    }

    @Test
    fun preferredPoemIdsFollowTheCalendarOccasions() {
        assertEquals(setOf(71, 73, 77), PoemLibrary.preferredPoemIds(LocalDate.of(2026, 2, 17)))
        assertEquals(setOf(72), PoemLibrary.preferredPoemIds(LocalDate.of(2026, 2, 16)))

        val combined = PoemLibrary.preferredPoemIds(LocalDate.of(2026, 3, 20))
        assertEquals(
            PoemLibrary.poemsForOccasion("龙抬头").toSet() + PoemLibrary.poemsForOccasion("春分").toSet(),
            combined,
        )
        assertTrue(111 in combined)

        val snowy = PoemLibrary.preferredPoemIds(LocalDate.of(2026, 12, 7))
        assertEquals(PoemLibrary.poemsForOccasion("大雪").toSet(), snowy)
        assertTrue(snowy.containsAll(setOf(14, 19, 20, 106, 107)))

        assertTrue(PoemLibrary.preferredPoemIds(LocalDate.of(2026, 12, 29)).isEmpty())
    }
}
