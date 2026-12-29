package com.jinye.haomian.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class PoemDeckTest {

    private val ids = PoemLibrary.ids

    private fun day(offset: Long): String =
        SleepDay.format(LocalDate.of(2026, 12, 29).plusDays(offset))

    @Test
    fun firstDrawStoresStateAndRemovesPickedPoemFromPile() {
        val draw = PoemDeck.draw(null, day(0), ids, Random(1))!!
        assertTrue(draw.poemId in ids)
        assertEquals(day(0), draw.state.date)
        assertEquals(draw.poemId, draw.state.currentId)
        assertEquals(ids.size - 1, draw.state.remaining.size)
        assertFalse(draw.poemId in draw.state.remaining)
        assertEquals(ids.toSet() - draw.poemId, draw.state.remaining.toSet())
    }

    @Test
    fun sameDayAlwaysReturnsTheSamePoemAndState() {
        val first = PoemDeck.draw(null, day(0), ids, Random(1))!!
        repeat(5) {
            val again = PoemDeck.draw(first.state, day(0), ids, Random(99))!!
            assertEquals(first.poemId, again.poemId)
            assertEquals(first.state, again.state)
        }
    }

    @Test
    fun fullCycleDealsEveryPoemExactlyOnce() {
        var state: PoemDeckState? = null
        val seen = mutableListOf<Int>()
        for (i in 0 until ids.size) {
            val draw = PoemDeck.draw(state, day(i.toLong()), ids, Random(7))!!
            seen += draw.poemId
            state = draw.state
        }
        assertEquals(ids.size, seen.toSet().size)
        assertEquals(ids.toSet(), seen.toSet())
        for (i in 1 until seen.size) assertNotEquals(seen[i - 1], seen[i])
    }

    @Test
    fun nextCycleCoversEveryPoemAgainAndNeverStartsWithYesterdaysPoem() {
        var state: PoemDeckState? = null
        var lastOfFirstCycle = -1
        for (i in 0 until ids.size) {
            val draw = PoemDeck.draw(state, day(i.toLong()), ids, Random(3))!!
            state = draw.state
            lastOfFirstCycle = draw.poemId
        }
        val second = mutableListOf<Int>()
        for (i in 0 until ids.size) {
            val draw = PoemDeck.draw(state, day((ids.size + i).toLong()), ids, Random(5))!!
            state = draw.state
            second += draw.poemId
        }
        assertNotEquals(lastOfFirstCycle, second.first())
        assertEquals(ids.toSet(), second.toSet())
        for (i in 1 until second.size) assertNotEquals(second[i - 1], second[i])
    }

    @Test
    fun manyCyclesNeverRepeatBackToBackAndKeepPileConsistent() {
        val rnd = Random(2026)
        var state: PoemDeckState? = null
        var previous = -1
        for (i in 0 until ids.size * 4) {
            val draw = PoemDeck.draw(state, day(i.toLong()), ids, rnd)!!
            assertNotEquals(previous, draw.poemId)
            assertEquals(draw.poemId, draw.state.currentId)
            assertEquals(day(i.toLong()), draw.state.date)
            assertTrue(draw.state.remaining.size < ids.size)
            assertEquals(draw.state.remaining.size, draw.state.remaining.toSet().size)
            assertTrue(draw.state.remaining.all { it in ids })
            assertFalse(draw.poemId in draw.state.remaining)
            previous = draw.poemId
            state = draw.state
        }
    }

    @Test
    fun removedPoemsAreDroppedFromPileAndStaleCurrentIsRedrawn() {
        val state = PoemDeckState(
            date = day(0),
            currentId = 999,
            remaining = listOf(2, 999, 3, 2),
        )
        val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3, 4), Random(1))!!
        assertEquals(2, draw.poemId)
        assertEquals(listOf(3), draw.state.remaining)
        assertEquals(day(1), draw.state.date)
    }

    @Test
    fun staleCurrentOnSameDayRedrawsFromSanitizedPile() {
        val state = PoemDeckState(date = day(0), currentId = 404, remaining = listOf(3, 4))
        val draw = PoemDeck.draw(state, day(0), listOf(1, 2, 3, 4), Random(1))!!
        assertEquals(3, draw.poemId)
        assertEquals(listOf(4), draw.state.remaining)
    }

    @Test
    fun reshuffleNeverStartsWithYesterdaysPoemEvenWhenPileRunsOut() {
        val state = PoemDeckState(date = day(0), currentId = 2, remaining = emptyList())
        repeat(30) { seed ->
            val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3), Random(seed))!!
            assertNotEquals(2, draw.poemId)
            assertEquals(setOf(1, 2, 3), setOf(draw.poemId) + draw.state.remaining)
            assertEquals(2, draw.state.remaining.size)
        }
    }

    @Test
    fun carriedOverPileDropsStalePreviousEntry() {
        val state = PoemDeckState(date = day(0), currentId = 2, remaining = listOf(2, 3))
        val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3), Random(1))!!
        assertEquals(3, draw.poemId)
        assertTrue(draw.state.remaining.isEmpty())
    }

    @Test
    fun singlePoemLibraryStillDrawsThatPoem() {
        val state = PoemDeckState(date = day(0), currentId = 7, remaining = emptyList())
        val draw = PoemDeck.draw(state, day(1), listOf(7), Random(1))!!
        assertEquals(7, draw.poemId)
        assertEquals(7, draw.state.currentId)
        assertTrue(draw.state.remaining.isEmpty())
        val sameDay = PoemDeck.draw(draw.state, day(1), listOf(7), Random(2))!!
        assertEquals(7, sameDay.poemId)
    }

    @Test
    fun emptyLibraryDrawsNothing() {
        assertNull(PoemDeck.draw(null, day(0), emptyList(), Random(1)))
    }

    @Test
    fun preferredPoemIsDealtWhenStillInThePile() {
        val preferredId = ids.last()
        val draw = PoemDeck.draw(null, day(0), ids, Random(1), preferred = setOf(preferredId))!!
        assertEquals(preferredId, draw.poemId)
        assertFalse(preferredId in draw.state.remaining)
        assertEquals(ids.toSet() - preferredId, draw.state.remaining.toSet())
    }

    @Test
    fun preferredChoiceComesFromPileWithoutReorderingTheRest() {
        val state = PoemDeckState(date = day(0), currentId = 1, remaining = listOf(2, 3, 4, 5, 6))
        val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3, 4, 5, 6), Random(1), preferred = setOf(4, 6))!!
        assertTrue(draw.poemId == 4 || draw.poemId == 6)
        assertEquals(listOf(2, 3, 4, 5, 6).filter { it != draw.poemId }, draw.state.remaining)
    }

    @Test
    fun preferredPoemAlreadyDealtFallsBackToNormalPick() {
        val state = PoemDeckState(date = day(0), currentId = 5, remaining = listOf(6, 7, 8))
        val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3, 4, 5, 6, 7, 8), Random(1), preferred = setOf(5))!!
        assertEquals(6, draw.poemId)
        assertEquals(listOf(7, 8), draw.state.remaining)
    }

    @Test
    fun preferredPoemNeverRepeatsYesterdaysPoem() {
        val state = PoemDeckState(date = day(0), currentId = 5, remaining = listOf(5, 6, 7))
        val draw = PoemDeck.draw(state, day(1), listOf(1, 2, 3, 4, 5, 6, 7), Random(1), preferred = setOf(5))!!
        assertEquals(6, draw.poemId)
        assertNotEquals(5, draw.poemId)
    }

    @Test
    fun sameDayDrawStaysFixedEvenIfPreferenceChanges() {
        val first = PoemDeck.draw(null, day(0), ids, Random(1), preferred = setOf(ids[2]))!!
        assertEquals(ids[2], first.poemId)
        val again = PoemDeck.draw(first.state, day(0), ids, Random(99), preferred = setOf(ids[3]))!!
        assertEquals(first.poemId, again.poemId)
        assertEquals(first.state, again.state)
    }

    @Test
    fun fullCycleWithFrequentPreferencesStillDealsEveryPoemOnce() {
        var state: PoemDeckState? = null
        val seen = mutableListOf<Int>()
        for (i in 0 until ids.size) {
            val preferred = setOf(ids[(i * 7) % ids.size], ids[(i * 7 + 1) % ids.size])
            val available = state?.remaining?.filter { it in preferred }.orEmpty()
            val draw = PoemDeck.draw(state, day(i.toLong()), ids, Random(i + 1), preferred = preferred)!!
            if (state == null || available.isNotEmpty()) {
                assertTrue("day $i: expected one of $preferred but got ${draw.poemId}", draw.poemId in preferred)
            }
            seen += draw.poemId
            state = draw.state
        }
        assertEquals(ids.size, seen.size)
        assertEquals(ids.toSet(), seen.toSet())
        for (i in 1 until seen.size) assertNotEquals(seen[i - 1], seen[i])
    }
}
