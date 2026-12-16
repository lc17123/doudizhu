package com.lc.doudizhu.engine

sealed class Move {
    data class Play(val cards: List<Card>) : Move()
    object Pass : Move()
}

object AiPlayer {

    fun shouldBid(hand: List<Card>): Boolean {
        val score = handStrength(hand)
        return score >= 2
    }

    /** 抢地主更谨慎：需要明显强牌 */
    fun shouldGrab(hand: List<Card>): Boolean {
        val score = handStrength(hand)
        return score >= 4
    }

    private fun handStrength(hand: List<Card>): Int {
        val counts = hand.groupingBy { it.rank }.eachCount()
        val bigJoker = counts[17] ?: 0
        val smallJoker = counts[16] ?: 0
        val twos = counts[15] ?: 0
        val bombs = counts.values.count { it == 4 }
        return bigJoker * 2 + smallJoker + twos + bombs * 2
    }

    /** 首出：挑一个容易打出的组合 */
    fun chooseLead(hand: List<Card>): List<Card> {
        if (hand.isEmpty()) return emptyList()
        // 能一把走完就一把走
        if (Rules.parse(hand) != null) return hand

        val groups = hand.groupBy { it.rank }.toSortedMap()
        val candidates = mutableListOf<List<Card>>()

        for ((_, cards) in groups) {
            candidates.add(listOf(cards.first()))
            if (cards.size >= 2) candidates.add(cards.take(2))
            if (cards.size >= 3) candidates.add(cards.take(3))
        }
        // 顺子
        for (len in 5..12) {
            for (start in 3..(15 - len)) {
                val end = start + len - 1
                if (end > 14) continue
                val picked = (start..end).map { groups[it]?.firstOrNull() }
                if (picked.all { it != null }) candidates.add(picked.filterNotNull())
            }
        }
        // 连对
        for (pairs in 3..6) {
            for (start in 3..(15 - pairs)) {
                val end = start + pairs - 1
                if (end > 14) continue
                val picked = (start..end).map { groups[it]?.take(2)?.takeIf { c -> c.size == 2 } }
                if (picked.all { it != null }) candidates.add(picked.filterNotNull().flatten())
            }
        }

        val valid = candidates.mapNotNull { cards ->
            Rules.parse(cards)?.let { combo -> cards to combo }
        }.filter { it.second.type != ComboType.BOMB && it.second.type != ComboType.ROCKET }

        if (valid.isEmpty()) return hand

        // 偏好：点数小、张数多（长顺子优先消耗），但不拆开炸弹
        val scored = valid.minByOrNull { (cards, combo) ->
            combo.mainRank.toDouble() - cards.size * 1.5
        }
        return scored?.first ?: hand
    }

    /** 找出所有可以压过 last 的出牌 */
    fun allBeats(hand: List<Card>, last: Combo?): List<List<Card>> {
        if (last == null) return emptyList()
        val groups = hand.groupBy { it.rank }.toSortedMap()
        val result = mutableListOf<List<Card>>()

        when (last.type) {
            ComboType.SINGLE -> groups.forEach { (rank, cards) ->
                if (rank > last.mainRank) result.add(listOf(cards.first()))
            }

            ComboType.PAIR -> groups.forEach { (rank, cards) ->
                if (rank > last.mainRank && cards.size >= 2) result.add(cards.take(2))
            }

            ComboType.TRIPLE -> groups.forEach { (rank, cards) ->
                if (rank > last.mainRank && cards.size >= 3) result.add(cards.take(3))
            }

            ComboType.TRIPLE_ONE -> groups.forEach { (rank, cards) ->
                if (rank > last.mainRank && cards.size >= 3) {
                    val kicker = hand.filter { it.rank != rank }.minByOrNull { it.rank }
                    if (kicker != null) result.add(cards.take(3) + kicker)
                }
            }

            ComboType.TRIPLE_PAIR -> groups.forEach { (rank, cards) ->
                if (rank > last.mainRank && cards.size >= 3) {
                    val pairRank = groups.keys.firstOrNull { it != rank && (groups[it]?.size ?: 0) >= 2 }
                    if (pairRank != null) result.add(cards.take(3) + groups[pairRank]!!.take(2))
                }
            }

            ComboType.STRAIGHT -> {
                val len = last.chainLength
                for (start in 3..(15 - len)) {
                    val end = start + len - 1
                    if (end > 14 || end <= last.mainRank) continue
                    val picked = (start..end).map { groups[it]?.firstOrNull() }
                    if (picked.all { it != null }) result.add(picked.filterNotNull())
                }
            }

            ComboType.DOUBLE_STRAIGHT -> {
                val len = last.chainLength
                for (start in 3..(15 - len)) {
                    val end = start + len - 1
                    if (end > 14 || end <= last.mainRank) continue
                    val picked = (start..end).map { r -> groups[r]?.takeIf { it.size >= 2 }?.take(2) }
                    if (picked.all { it != null }) result.add(picked.filterNotNull().flatten())
                }
            }

            ComboType.PLANE, ComboType.PLANE_ONE, ComboType.PLANE_PAIR -> {
                val k = last.chainLength
                for (start in 3..(15 - k)) {
                    val end = start + k - 1
                    if (end > 14 || end <= last.mainRank) continue
                    val body = (start..end).map { r -> groups[r]?.takeIf { it.size >= 3 }?.take(3) }
                    if (!body.all { it != null }) continue
                    val bodyCards = body.filterNotNull().flatten()
                    val bodyRanks = (start..end).toSet()
                    val rest = hand.filter { it.rank !in bodyRanks }
                    when (last.type) {
                        ComboType.PLANE -> result.add(bodyCards)
                        ComboType.PLANE_ONE -> {
                            val kickers = rest.sortedBy { it.rank }.take(k)
                            if (kickers.size == k) result.add(bodyCards + kickers)
                        }
                        ComboType.PLANE_PAIR -> {
                            val restGroups = rest.groupBy { it.rank }.filterValues { it.size >= 2 }
                            val pairRanks = restGroups.keys.sorted().take(k)
                            if (pairRanks.size == k) {
                                result.add(bodyCards + pairRanks.flatMap { restGroups[it]!!.take(2) })
                            }
                        }
                        else -> {}
                    }
                }
            }

            else -> {}
        }

        // 炸弹与王炸永远可以尝试
        groups.forEach { (_, cards) ->
            if (cards.size == 4) result.add(cards.toList())
        }
        val small = groups[16]?.firstOrNull()
        val big = groups[17]?.firstOrNull()
        if (small != null && big != null) result.add(listOf(small, big))

        return result
            .distinct()
            .filter { cards ->
                val combo = Rules.parse(cards) ?: return@filter false
                Rules.beats(combo, last)
            }
            .sortedWith(compareBy({ Rules.parse(it)?.isBombLike ?: true }, { it.size }))
    }

    fun chooseMove(engine: GameEngine, seat: Int): Move {
        val me = engine.players[seat]
        val hand = me.hand
        val last = engine.lastPlay

        if (last == null || last.seat == seat) {
            return Move.Play(chooseLead(hand))
        }

        val options = allBeats(hand, last.combo)
        if (options.isEmpty()) return Move.Pass

        // 能一手走完，直接赢
        val finishing = options.firstOrNull { it.size == hand.size }
        if (finishing != null) return Move.Play(finishing)

        val lastSeat = last.seat
        val teammate = engine.isTeammate(seat, lastSeat)
        if (teammate) {
            val partnerCount = engine.players[lastSeat].hand.size
            // 队友快走完了或者出的是大牌，不压
            if (partnerCount <= 2) return Move.Pass
            if (last.combo.mainRank >= 14 && last.combo.type != ComboType.BOMB) return Move.Pass
        }

        // 对手只剩一张牌时，尽量用对子/大牌封锁
        val opponentDanger = engine.players.any {
            it.seat != seat && !engine.isTeammate(seat, it.seat) && it.hand.size == 1
        }
        if (opponentDanger) {
            val nonSingle = options.firstOrNull { it.size > 1 }
            if (nonSingle != null) return Move.Play(nonSingle)
        }

        // 优先用非炸弹的、点数最小的牌压
        val normal = options.firstOrNull { cards ->
            val c = Rules.parse(cards)
            c != null && !c.isBombLike
        }
        val chosen = normal ?: options.first()
        return Move.Play(chosen)
    }
}
