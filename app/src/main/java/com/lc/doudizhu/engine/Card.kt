package com.lc.doudizhu.engine

enum class Suit(val symbol: String) {
    SPADE("♠"),
    HEART("♥"),
    CLUB("♣"),
    DIAMOND("♦")
}

/**
 * rank 取值：
 * 3..10 -> 3..10
 * 11 -> J, 12 -> Q, 13 -> K, 14 -> A, 15 -> 2
 * 16 -> 小王, 17 -> 大王
 */
data class Card(val rank: Int, val suit: Suit?) : Comparable<Card> {
    val isJoker: Boolean get() = rank >= 16
    val isRed: Boolean get() = suit == Suit.HEART || suit == Suit.DIAMOND

    fun rankLabel(): String = when (rank) {
        11 -> "J"
        12 -> "Q"
        13 -> "K"
        14 -> "A"
        15 -> "2"
        16 -> "小"
        17 -> "大"
        else -> rank.toString()
    }

    fun displayName(): String = if (isJoker) {
        if (rank == 17) "大王" else "小王"
    } else {
        rankLabel() + (suit?.symbol ?: "")
    }

    override fun compareTo(other: Card): Int =
        compareValuesBy(this, other, { it.rank }, { it.suit?.ordinal ?: 9 })
}

object Deck {
    /** 54 张标准牌 */
    fun newDeck(): List<Card> = buildList {
        for (suit in Suit.values()) {
            for (rank in 3..15) add(Card(rank, suit))
        }
        add(Card(16, null))
        add(Card(17, null))
    }
}
