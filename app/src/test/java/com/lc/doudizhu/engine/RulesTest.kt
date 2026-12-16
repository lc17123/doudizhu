package com.lc.doudizhu.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private fun cards(vararg ranks: Int): List<Card> =
        ranks.mapIndexed { i, r -> Card(r, if (r >= 16) null else Suit.values()[i % 4]) }

    @Test
    fun singleAndPair() {
        assertEquals(ComboType.SINGLE, Rules.parse(cards(3))?.type)
        assertEquals(ComboType.PAIR, Rules.parse(cards(7, 7))?.type)
        assertNull("两张不同点不是对子", Rules.parse(cards(7, 8)))
    }

    @Test
    fun rocketBeatsEverything() {
        val rocket = Rules.parse(cards(16, 17))!!
        assertEquals(ComboType.ROCKET, rocket.type)
        val bomb = Rules.parse(cards(9, 9, 9, 9))!!
        assertTrue(Rules.beats(rocket, bomb))
        assertFalse(Rules.beats(bomb, rocket))
    }

    @Test
    fun bombBeatsNormalButNotBiggerBomb() {
        val bomb5 = Rules.parse(cards(5, 5, 5, 5))!!
        val bomb9 = Rules.parse(cards(9, 9, 9, 9))!!
        val triple = Rules.parse(cards(3, 3, 3))!!
        assertTrue(Rules.beats(bomb5, triple))
        assertTrue(Rules.beats(bomb9, bomb5))
        assertFalse(Rules.beats(bomb5, bomb9))
    }

    @Test
    fun straightRules() {
        assertNotNull(Rules.parse(cards(3, 4, 5, 6, 7)))
        assertNull("顺子不能含 2", Rules.parse(cards(11, 12, 13, 14, 15)))
        assertNull("少于 5 张不是顺子", Rules.parse(cards(3, 4, 5, 6)))
        assertNull("不连续不是顺子", Rules.parse(cards(3, 4, 6, 7, 8)))

        val low = Rules.parse(cards(3, 4, 5, 6, 7))!!
        val high = Rules.parse(cards(5, 6, 7, 8, 9))!!
        assertTrue(Rules.beats(high, low))
        val shorter = Rules.parse(cards(4, 5, 6, 7, 8))!!
        assertFalse("长度不同不能比较", Rules.beats(shorter, high))
    }

    @Test
    fun doubleStraight() {
        assertNotNull(Rules.parse(cards(3, 3, 4, 4, 5, 5)))
        assertNull("只有两组对子不算连对", Rules.parse(cards(3, 3, 4, 4)))
        assertNull("不能含 2", Rules.parse(cards(13, 13, 14, 14, 15, 15)))
    }

    @Test
    fun tripleWithKickers() {
        assertEquals(ComboType.TRIPLE_ONE, Rules.parse(cards(5, 5, 5, 9))?.type)
        assertEquals(ComboType.TRIPLE_PAIR, Rules.parse(cards(5, 5, 5, 9, 9))?.type)
        assertEquals("四张同点应判为炸弹", ComboType.BOMB, Rules.parse(cards(5, 5, 5, 5))?.type)
    }

    @Test
    fun plane() {
        assertEquals(ComboType.PLANE, Rules.parse(cards(3, 3, 3, 4, 4, 4))?.type)
        assertEquals(ComboType.PLANE_ONE, Rules.parse(cards(3, 3, 3, 4, 4, 4, 7, 8))?.type)
        assertEquals(ComboType.PLANE_PAIR, Rules.parse(cards(3, 3, 3, 4, 4, 4, 7, 7, 8, 8))?.type)
        assertNull(Rules.parse(cards(3, 3, 3, 5, 5, 5)))
    }

    @Test
    fun fourWithTwo() {
        assertEquals(ComboType.FOUR_TWO, Rules.parse(cards(6, 6, 6, 6, 9, 10))?.type)
        assertEquals(ComboType.FOUR_TWO_PAIR, Rules.parse(cards(6, 6, 6, 6, 9, 9, 10, 10))?.type)
    }

    @Test
    fun deckIsComplete() {
        val deck = Deck.newDeck()
        assertEquals(54, deck.size)
        assertEquals(4, deck.count { it.rank == 15 })
        assertEquals(1, deck.count { it.rank == 17 })
    }
}
