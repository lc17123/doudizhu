package com.lc.doudizhu.engine

import kotlin.random.Random

enum class Phase { BIDDING, PLAYING, FINISHED }

enum class Role { LANDLORD, FARMER }

class PlayerState(val seat: Int, val name: String) {
    val hand: MutableList<Card> = mutableListOf()
    var role: Role = Role.FARMER
    var passed: Boolean = false
    var lastAction: String? = null

    fun hasCards(cards: List<Card>): Boolean = hand.containsAll(cards)

    fun addAll(cards: List<Card>) {
        hand.addAll(cards)
        sortHand()
    }

    fun remove(cards: List<Card>) {
        hand.removeAll(cards)
    }

    fun sortHand() {
        hand.sort()
    }
}

data class PlayRecord(val seat: Int, val cards: List<Card>, val combo: Combo)

class GameEngine(private val rnd: Random = Random.Default) {

    companion object {
        /** 叫/抢地主阶段倍数封顶 */
        const val MAX_BID_MULTIPLIER = 16
    }

    val players: List<PlayerState> = listOf(
        PlayerState(0, "你"),
        PlayerState(1, "右侧电脑"),
        PlayerState(2, "左侧电脑")
    )

    var phase: Phase = Phase.BIDDING
        private set
    var bottomCards: List<Card> = emptyList()
        private set

    /** 当前地主候选（叫/抢地主阶段），-1 表示还没人叫 */
    var landlordSeat: Int = -1
        private set
    var currentSeat: Int = 0
        private set
    var lastPlay: PlayRecord? = null
        private set
    var winnerSeat: Int = -1
        private set
    var statusText: String = ""
        private set
    var bidCount: Int = 0
        private set
    var roundNo: Int = 1
        private set

    /** 当前倍数：叫/抢地主与炸弹都会翻倍 */
    var multiplier: Int = 1
        private set

    /** 发牌时随机指定的明牌，持有者先叫地主 */
    var starterCard: Card? = null
        private set
    var firstBidderSeat: Int = -1
        private set

    private var passCount = 0
    private var consecutiveDeclines = 0

    /** 已经有人叫过地主，当前处于抢地主阶段 */
    val isGrabbing: Boolean get() = phase == Phase.BIDDING && landlordSeat >= 0

    fun startNewGame() {
        players.forEach {
            it.hand.clear()
            it.role = Role.FARMER
            it.passed = false
            it.lastAction = null
        }
        val deck = Deck.newDeck().shuffled(rnd)
        for (i in 0 until 3) {
            players[i].hand.addAll(deck.subList(i * 17, i * 17 + 17))
            players[i].sortHand()
        }
        bottomCards = deck.subList(51, 54).sorted()
        phase = Phase.BIDDING
        landlordSeat = -1
        winnerSeat = -1
        lastPlay = null
        passCount = 0
        bidCount = 0
        consecutiveDeclines = 0
        multiplier = 1

        // 明牌：随机指定一张已发出的牌，谁拿着它谁先叫
        val starter = deck[rnd.nextInt(51)]
        starterCard = starter
        firstBidderSeat = players.indexOfFirst { it.hand.contains(starter) }
        currentSeat = firstBidderSeat
        statusText = "明牌 ${starter.displayName()}，持有者 ${players[currentSeat].name} 先叫地主"
    }

    /**
     * 叫 / 抢地主。
     * @param call true = 叫地主或抢地主，false = 不叫或不抢
     * @return true 表示本次操作后进入出牌阶段
     */
    fun bid(seat: Int, call: Boolean): Boolean {
        if (phase != Phase.BIDDING || seat != currentSeat) return false
        val grabbing = landlordSeat >= 0
        players[seat].lastAction = when {
            call && grabbing -> "抢地主"
            call -> "叫地主"
            grabbing -> "不抢"
            else -> "不叫"
        }

        if (call) {
            if (grabbing) players[landlordSeat].role = Role.FARMER
            landlordSeat = seat
            players[seat].role = Role.LANDLORD
            multiplier = (multiplier * 2).coerceAtMost(MAX_BID_MULTIPLIER)
            consecutiveDeclines = 0

            if (multiplier >= MAX_BID_MULTIPLIER) {
                startPlaying()
                return true
            }
            currentSeat = (seat + 1) % 3
            statusText = if (grabbing) {
                "${players[seat].name} 抢地主，${multiplier} 倍；轮到 ${players[currentSeat].name} 抢或不抢"
            } else {
                "${players[seat].name} 叫地主，${multiplier} 倍；轮到 ${players[currentSeat].name} 抢地主"
            }
            return false
        }

        if (!grabbing) {
            // 还没人叫地主
            bidCount++
            if (bidCount >= 3) {
                roundNo++
                startNewGame()
                statusText = "三家都不叫，重新发牌（第 $roundNo 局）"
                return false
            }
            currentSeat = (seat + 1) % 3
            statusText = "轮到 ${players[currentSeat].name} 叫地主"
            return false
        }

        // 已有人叫：连续两家不抢则定地主
        consecutiveDeclines++
        if (consecutiveDeclines >= 2) {
            startPlaying()
            return true
        }
        currentSeat = (seat + 1) % 3
        statusText = "轮到 ${players[currentSeat].name} 抢地主（当前 ${multiplier} 倍）"
        return false
    }

    private fun startPlaying() {
        val seat = landlordSeat
        players.forEach { it.role = if (it.seat == seat) Role.LANDLORD else Role.FARMER }
        players[seat].addAll(bottomCards)
        phase = Phase.PLAYING
        currentSeat = seat
        lastPlay = null
        statusText = "${players[seat].name} 成为地主（${multiplier} 倍），底牌 " +
            bottomCards.joinToString(" ") { it.displayName() }
    }

    /** 出牌；返回出错原因，成功返回 null */
    fun play(seat: Int, cards: List<Card>): String? {
        if (phase != Phase.PLAYING) return "当前不能出牌"
        if (seat != currentSeat) return "还没轮到你"
        val player = players[seat]
        if (!player.hasCards(cards)) return "你的手牌里没有这些牌"
        val combo = Rules.parse(cards) ?: return "牌型不合法"
        val target = lastPlay
        if (target != null && target.seat != seat && !Rules.beats(combo, target.combo)) {
            return "压不过上家的${target.combo.type.chinese}"
        }

        player.remove(cards)
        players.forEach {
            it.passed = false
            it.lastAction = null
        }
        player.lastAction = combo.type.chinese
        lastPlay = PlayRecord(seat, cards, combo)
        passCount = 0
        statusText = "${player.name} 出了${combo.type.chinese}"

        // 炸弹 / 王炸翻倍
        if (combo.isBombLike) {
            multiplier *= 2
            statusText += "，翻倍至 ${multiplier} 倍"
        }

        if (player.hand.isEmpty()) {
            phase = Phase.FINISHED
            winnerSeat = seat
            val landlordWin = player.role == Role.LANDLORD
            statusText = "${player.name} 出完牌，${if (landlordWin) "地主" else "农民"}获胜"
            return null
        }
        currentSeat = (seat + 1) % 3
        return null
    }

    /** 不出；返回出错原因，成功返回 null */
    fun pass(seat: Int): String? {
        if (phase != Phase.PLAYING) return "当前不能不出"
        if (seat != currentSeat) return "还没轮到你"
        val target = lastPlay
        if (target == null || target.seat == seat) return "你是首出，必须出牌"

        players[seat].passed = true
        players[seat].lastAction = "不出"
        passCount++
        statusText = "${players[seat].name} 不出"

        if (passCount >= 2) {
            currentSeat = target.seat
            lastPlay = null
            passCount = 0
            players.forEach { it.passed = false }
            statusText = "两家不出，${players[currentSeat].name} 重新出牌"
        } else {
            currentSeat = (seat + 1) % 3
        }
        return null
    }

    fun isTeammate(a: Int, b: Int): Boolean {
        val pa = players[a]
        val pb = players[b]
        return pa.role == pb.role && pa.role == Role.FARMER
    }

    val humanHand: List<Card> get() = players[0].hand
}
