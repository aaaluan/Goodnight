package com.jinye.haomian.domain

import kotlin.random.Random

data class PoemDeckState(
    val date: String?,
    val currentId: Int?,
    val remaining: List<Int>,
)

data class PoemDraw(
    val state: PoemDeckState,
    val poemId: Int,
)

/**
 * Shuffle-bag scheduler: the whole library is shuffled into a draw pile and dealt one poem per
 * day; the pile is reshuffled only after every poem has appeared once, and never starts with
 * the previous day's poem. When [preferred] ids are still in the pile, one of them is dealt
 * first (festival / solar-term days), without breaking the no-repeat and full-cycle rules.
 */
object PoemDeck {
    fun draw(
        state: PoemDeckState?,
        today: String,
        allIds: List<Int>,
        random: Random = Random.Default,
        preferred: Set<Int> = emptySet(),
    ): PoemDraw? {
        if (allIds.isEmpty()) return null
        val valid = allIds.toSet()
        val current = state?.currentId?.takeIf { it in valid }
        if (state != null && state.date == today && current != null) {
            return PoemDraw(state, current)
        }
        val previous = current
        var remaining = state?.remaining.orEmpty()
            .filter { it in valid && it != previous }
            .distinct()
        if (remaining.isEmpty()) {
            remaining = reshuffle(allIds, previous, random)
        }
        val candidates = remaining.filter { it in preferred && it != previous }
        val picked = if (candidates.isNotEmpty()) {
            candidates[random.nextInt(candidates.size)]
        } else {
            remaining.first()
        }
        return PoemDraw(PoemDeckState(today, picked, remaining.filter { it != picked }), picked)
    }

    private fun reshuffle(allIds: List<Int>, previous: Int?, random: Random): List<Int> {
        val pile = allIds.distinct().shuffled(random).toMutableList()
        if (pile.size > 1 && pile.first() == previous) {
            val swapWith = 1 + random.nextInt(pile.size - 1)
            val first = pile[0]
            pile[0] = pile[swapWith]
            pile[swapWith] = first
        }
        return pile
    }
}
