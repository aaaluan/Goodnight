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
        assertTrue("expected at least 60 poems, got ${PoemLibrary.all.size}", PoemLibrary.all.size >= 60)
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
}
