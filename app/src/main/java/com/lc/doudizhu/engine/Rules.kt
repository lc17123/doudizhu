package com.lc.doudizhu.engine

enum class ComboType(val chinese: String) {
    SINGLE("单张"),
    PAIR("对子"),
    TRIPLE("三张"),
    TRIPLE_ONE("三带一"),
    TRIPLE_PAIR("三带二"),
    STRAIGHT("顺子"),
    DOUBLE_STRAIGHT("连对"),
    PLANE("飞机"),
    PLANE_ONE("飞机带单"),
    PLANE_PAIR("飞机带对"),
    FOUR_TWO("四带二"),
    FOUR_TWO_PAIR("四带两对"),
    BOMB("炸弹"),
    ROCKET("王炸")
}

/**
 * @param mainRank 用于比大小的主牌点数（顺子/连对/飞机取最大点）
 * @param chainLength 顺子取张数，连对取对子数，飞机取三张组数，其余为 1
 */
data class Combo(
    val type: ComboType,
    val mainRank: Int,
    val chainLength: Int = 1
) {
    val isBombLike: Boolean get() = type == ComboType.BOMB || type == ComboType.ROCKET
}

object Rules {

    /** 解析牌型，null 表示不是合法牌型 */
    fun parse(cards: List<Card>): Combo? {
        if (cards.isEmpty()) return null
        val n = cards.size
        val counts = sortedMapOf<Int, Int>()
        cards.forEach { counts[it.rank] = (counts[it.rank] ?: 0) + 1 }
        val ranks = counts.keys.toList()

        // 王炸
        if (n == 2 && ranks.size == 2 && ranks[0] == 16 && ranks[1] == 17) {
            return Combo(ComboType.ROCKET, 17)
        }
        // 炸弹（四张同点）
        if (n == 4 && counts.size == 1) return Combo(ComboType.BOMB, ranks[0])
        // 单张 / 对子 / 三张
        if (n == 1) return Combo(ComboType.SINGLE, ranks[0])
        if (n == 2 && counts.size == 1) return Combo(ComboType.PAIR, ranks[0])
        if (n == 3 && counts.size == 1) return Combo(ComboType.TRIPLE, ranks[0])
        // 三带一
        if (n == 4) {
            val triple = ranks.firstOrNull { counts[it] == 3 } ?: return null
            return Combo(ComboType.TRIPLE_ONE, triple)
        }
        // 三带二
        if (n == 5 && counts.size == 2) {
            val triple = ranks.firstOrNull { counts[it] == 3 } ?: return null
            val other = ranks.first { it != triple }
            if (counts[other] == 2) return Combo(ComboType.TRIPLE_PAIR, triple)
        }
        // 顺子：>=5 张连续单牌，不含 2 和王
        if (n >= 5 && counts.size == n && ranks.last() <= 14 && isConsecutive(ranks)) {
            return Combo(ComboType.STRAIGHT, ranks.last(), n)
        }
        // 连对：>=3 组连续对子，不含 2 和王
        if (n >= 6 && n % 2 == 0 && counts.size == n / 2 &&
            counts.values.all { it == 2 } && ranks.last() <= 14 && isConsecutive(ranks)
        ) {
            return Combo(ComboType.DOUBLE_STRAIGHT, ranks.last(), n / 2)
        }
        // 飞机系列
        parsePlane(counts, n)?.let { return it }
        // 四带二
        parseFourWithTwo(counts, n)?.let { return it }
        return null
    }

    private fun parsePlane(counts: Map<Int, Int>, n: Int): Combo? {
        val tripleRanks = counts.filterValues { it == 3 }.keys.toList()
        if (tripleRanks.size < 2) return null
        if (tripleRanks.last() > 14) return null
        if (!isConsecutive(tripleRanks)) return null
        val k = tripleRanks.size
        val remaining = n - 3 * k
        val wings = counts.filterKeys { it !in tripleRanks }
        return when {
            remaining == 0 -> Combo(ComboType.PLANE, tripleRanks.last(), k)
            remaining == k -> Combo(ComboType.PLANE_ONE, tripleRanks.last(), k)
            remaining == 2 * k && wings.isNotEmpty() && wings.values.all { it == 2 } ->
                Combo(ComboType.PLANE_PAIR, tripleRanks.last(), k)
            else -> null
        }
    }

    private fun parseFourWithTwo(counts: Map<Int, Int>, n: Int): Combo? {
        val quad = counts.entries.firstOrNull { it.value == 4 } ?: return null
        val rest = n - 4
        return when {
            rest == 2 -> Combo(ComboType.FOUR_TWO, quad.key)
            rest == 4 -> {
                val others = counts.filterKeys { it != quad.key }
                if (others.size == 2 && others.values.all { it == 2 }) {
                    Combo(ComboType.FOUR_TWO_PAIR, quad.key)
                } else null
            }
            else -> null
        }
    }

    private fun isConsecutive(ranks: List<Int>): Boolean {
        if (ranks.size < 2) return true
        for (i in 1 until ranks.size) {
            if (ranks[i] != ranks[i - 1] + 1) return false
        }
        return true
    }

    /** candidate 能否压过 previous；previous 为 null 表示自由出牌 */
    fun beats(candidate: Combo, previous: Combo?): Boolean {
        if (previous == null) return true
        if (candidate.type == ComboType.ROCKET) return previous.type != ComboType.ROCKET
        if (previous.type == ComboType.ROCKET) return false
        if (candidate.type == ComboType.BOMB && previous.type != ComboType.BOMB) return true
        if (previous.type == ComboType.BOMB && candidate.type != ComboType.BOMB) return false
        if (candidate.type != previous.type) return false
        if (candidate.chainLength != previous.chainLength) return false
        return candidate.mainRank > previous.mainRank
    }
}
