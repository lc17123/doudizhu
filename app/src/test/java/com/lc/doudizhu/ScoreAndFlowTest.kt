package com.lc.doudizhu

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.lc.doudizhu.engine.Phase
import com.lc.doudizhu.engine.Role
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w891dp-h411dp-land-xxhdpi")
class ScoreAndFlowTest {

    private fun ctx(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun scoreStorePersistsAndResets() {
        val store = ScoreStore(ctx())
        store.save(intArrayOf(3, -1, -2))
        assertArrayEquals(intArrayOf(3, -1, -2), store.load())
        assertArrayEquals(IntArray(3), store.reset())
        assertArrayEquals(IntArray(3), ScoreStore(ctx()).load())
    }

    /** 打完整一局：分数必须按地主/农民规则变化且三方总和为 0 */
    @Test
    fun fullRoundUpdatesScores() {
        ScoreStore(ctx()).reset()
        var checked = 0

        repeat(6) { round ->
            val controller = GameController(ctx())
            val engine = controller.engine
            val before = controller.scores.copyOf()
            var guard = 0

            while (engine.phase != Phase.FINISHED && guard++ < 800) {
                when (engine.phase) {
                    Phase.BIDDING -> {
                        if (engine.currentSeat == 0) controller.bid(true) else controller.aiBid()
                    }
                    Phase.PLAYING -> {
                        if (engine.currentSeat == 0) {
                            controller.hint()
                            if (controller.selected.isEmpty()) {
                                controller.pass()
                            } else {
                                val seatBefore = engine.currentSeat
                                controller.playSelected()
                                if (engine.currentSeat == seatBefore && engine.phase != Phase.FINISHED) {
                                    controller.pass()
                                }
                            }
                        } else {
                            controller.aiPlay()
                        }
                    }
                    Phase.FINISHED -> Unit
                }
            }

            assertTrue("第 $round 局未结束 guard=$guard", engine.phase == Phase.FINISHED)
            assertNotNull(engine.winnerSeat.takeIf { it >= 0 })

            val after = controller.scores
            val sum = after.sum()
            assertEquals("三方分数总和应为 0，实际 ${after.toList()}", 0, sum)

            val landlord = engine.landlordSeat
            val landlordWin = engine.players[engine.winnerSeat].role == Role.LANDLORD
            val mult = engine.multiplier
            val delta = IntArray(3) { after[it] - before[it] }
            if (landlordWin) {
                assertEquals(2 * mult, delta[landlord])
                // 两个农民各 -mult
                assertEquals(-2 * mult, delta.filterIndexed { i, _ -> i != landlord }.sum())
            } else {
                assertEquals(-2 * mult, delta[landlord])
                // 两个农民各 +mult
                assertEquals(2 * mult, delta.filterIndexed { i, _ -> i != landlord }.sum())
            }
            checked++
        }
        assertEquals(6, checked)
    }

    /** 结算后新开一局，分数不应重复累加 */
    @Test
    fun newRoundDoesNotDoubleCount() {
        val controller = GameController(ctx())
        val engine = controller.engine
        var guard = 0
        while (engine.phase != Phase.FINISHED && guard++ < 800) {
            when (engine.phase) {
                Phase.BIDDING -> if (engine.currentSeat == 0) controller.bid(true) else controller.aiBid()
                Phase.PLAYING -> {
                    if (engine.currentSeat == 0) {
                        controller.hint()
                        if (controller.selected.isEmpty()) controller.pass() else controller.playSelected()
                    } else controller.aiPlay()
                }
                Phase.FINISHED -> Unit
            }
        }
        val finishedScores = controller.scores.copyOf()
        controller.newGame()
        val startedScores = controller.scores.copyOf()
        assertArrayEquals(finishedScores, startedScores)
        assertEquals(0, controller.roundDelta.sum())
    }
}
