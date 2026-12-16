package com.lc.doudizhu.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    /** 让某家叫地主，其余两家不抢，进入出牌阶段 */
    private fun kickOff(engine: GameEngine): Int {
        engine.bid(engine.currentSeat, true)
        while (engine.phase == Phase.BIDDING) {
            engine.bid(engine.currentSeat, false)
        }
        return engine.landlordSeat
    }

    @Test
    fun dealGives17CardsAndThreeBottom() {
        val engine = GameEngine(Random(7))
        engine.startNewGame()
        assertEquals(Phase.BIDDING, engine.phase)
        engine.players.forEach { assertEquals(17, it.hand.size) }
        assertEquals(3, engine.bottomCards.size)
    }

    /** 明牌：随机指定一张牌，持有者先叫地主 */
    @Test
    fun starterCardDecidesFirstBidder() {
        val engine = GameEngine(Random(7))
        engine.startNewGame()
        val starter = engine.starterCard
        assertNotNull(starter)
        val holder = engine.players.first { it.hand.contains(starter) }
        assertEquals(holder.seat, engine.currentSeat)
        assertEquals(holder.seat, engine.firstBidderSeat)
        assertEquals(1, engine.multiplier)
    }

    @Test
    fun landlordGetsBottomCards() {
        val engine = GameEngine(Random(11))
        engine.startNewGame()
        val landlord = kickOff(engine)
        assertEquals(Phase.PLAYING, engine.phase)
        assertEquals(20, engine.players[landlord].hand.size)
        assertEquals(Role.LANDLORD, engine.players[landlord].role)
        engine.players.forEach {
            if (it.seat != landlord) assertEquals(Role.FARMER, it.role)
        }
        assertEquals(2, engine.multiplier)
    }

    /** 抢地主：每抢一次翻倍，最后抢的人当地主 */
    @Test
    fun grabWalksMultiplierAndTransfersLandlord() {
        val engine = GameEngine(Random(11))
        engine.startNewGame()
        val first = engine.currentSeat
        val second = (first + 1) % 3
        val third = (first + 2) % 3

        engine.bid(first, true)
        assertEquals(first, engine.landlordSeat)
        assertEquals(2, engine.multiplier)

        engine.bid(second, true)
        assertEquals(second, engine.landlordSeat)
        assertEquals(4, engine.multiplier)

        engine.bid(third, false)
        engine.bid(first, false)

        assertEquals(Phase.PLAYING, engine.phase)
        assertEquals(second, engine.landlordSeat)
        assertEquals(4, engine.multiplier)
        assertEquals(Role.LANDLORD, engine.players[second].role)
        assertEquals(Role.FARMER, engine.players[first].role)
        assertEquals(20, engine.players[second].hand.size)
    }

    /** 叫抢倍数封顶 16，达到后立即开打 */
    @Test
    fun bidMultiplierCapsAt16() {
        val engine = GameEngine(Random(11))
        engine.startNewGame()
        repeat(4) { engine.bid(engine.currentSeat, true) }
        assertEquals(Phase.PLAYING, engine.phase)
        assertEquals(16, engine.multiplier)
    }

    /** 炸弹（含王炸）翻倍 */
    @Test
    fun bombDoublesMultiplier() {
        val engine = GameEngine(Random(11))
        engine.startNewGame()
        val seat = kickOff(engine)
        val before = engine.multiplier

        val hand = engine.players[seat].hand
        hand.clear()
        val bomb = listOf(
            Card(7, Suit.SPADE),
            Card(7, Suit.HEART),
            Card(7, Suit.CLUB),
            Card(7, Suit.DIAMOND)
        )
        hand.addAll(bomb + listOf(Card(9, Suit.SPADE)))

        assertEquals(null, engine.play(seat, bomb))
        assertEquals(before * 2, engine.multiplier)
    }

    @Test
    fun threePassesRedeal() {
        val engine = GameEngine(Random(3))
        engine.startNewGame()
        repeat(3) { engine.bid(engine.currentSeat, false) }
        assertEquals(Phase.BIDDING, engine.phase)
        assertEquals(2, engine.roundNo)
        assertEquals(1, engine.multiplier)
    }

    @Test
    fun playRemovesCardsAndAdvancesTurn() {
        val engine = GameEngine(Random(5))
        engine.startNewGame()
        val seat = kickOff(engine)
        val card = engine.players[seat].hand.first()
        val before = engine.players[seat].hand.size
        val err = engine.play(seat, listOf(card))
        assertEquals(null, err)
        assertEquals(before - 1, engine.players[seat].hand.size)
        assertEquals((seat + 1) % 3, engine.currentSeat)
    }

    @Test
    fun cannotPlayOutOfTurn() {
        val engine = GameEngine(Random(5))
        engine.startNewGame()
        val seat = kickOff(engine)
        val notTurn = (seat + 1) % 3
        val err = engine.play(notTurn, listOf(engine.players[notTurn].hand.first()))
        assertNotNull(err)
    }

    /** AI 能完成一整局并产生赢家 */
    @Test
    fun aiPlaysFullGameToCompletion() {
        repeat(40) { seed ->
            val engine = GameEngine(Random(seed))
            engine.startNewGame()
            var guard = 0
            // 叫 / 抢地主阶段自动进行
            while (engine.phase == Phase.BIDDING && guard++ < 300) {
                val seat = engine.currentSeat
                val hand = engine.players[seat].hand
                val call = if (engine.isGrabbing) AiPlayer.shouldGrab(hand) else AiPlayer.shouldBid(hand)
                engine.bid(seat, call)
            }
            guard = 0
            while (engine.phase == Phase.PLAYING && guard++ < 500) {
                val seat = engine.currentSeat
                val move = AiPlayer.chooseMove(engine, seat)
                val ok = when (move) {
                    is Move.Play -> engine.play(seat, move.cards) == null
                    Move.Pass -> false
                }
                if (!ok) {
                    val smallest = engine.players[seat].hand.minByOrNull { it.rank }
                    if (smallest == null || engine.play(seat, listOf(smallest)) != null) {
                        engine.pass(seat)
                    }
                }
            }
            assertTrue("seed=$seed 应该能结束，guard=$guard", guard < 500)
            assertEquals("seed=$seed 应该有赢家", Phase.FINISHED, engine.phase)
            assertTrue(engine.winnerSeat in 0..2)
            assertTrue("seed=$seed 倍数至少 2", engine.multiplier >= 2)
        }
    }
}
