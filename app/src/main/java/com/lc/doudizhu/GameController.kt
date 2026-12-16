package com.lc.doudizhu

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lc.doudizhu.engine.AiPlayer
import com.lc.doudizhu.engine.Card
import com.lc.doudizhu.engine.GameEngine
import com.lc.doudizhu.engine.Move
import com.lc.doudizhu.engine.Phase
import com.lc.doudizhu.engine.Role

class GameController(context: Context? = null) {

    val engine = GameEngine()

    private val store = context?.let { ScoreStore(it) }

    var version by mutableIntStateOf(0)
        private set
    var selected by mutableStateOf<List<Card>>(emptyList())
        private set
    var toast by mutableStateOf<String?>(null)
        private set

    /** 三个座位的累计分，持久化保存 */
    var scores by mutableStateOf(store?.load() ?: IntArray(3))
        private set

    /** 本局分数变化，用于结算展示 */
    var roundDelta by mutableStateOf(IntArray(3))
        private set

    private var scoreApplied = false
    private var hintPool: List<List<Card>> = emptyList()
    private var hintCursor = 0

    init {
        engine.startNewGame()
    }

    fun refresh() {
        version++
    }

    fun newGame() {
        engine.startNewGame()
        selected = emptyList()
        toast = null
        hintPool = emptyList()
        hintCursor = 0
        scoreApplied = false
        roundDelta = IntArray(3)
        refresh()
    }

    fun resetScores() {
        scores = store?.reset() ?: IntArray(3)
        refresh()
    }

    /** 结算页“保存并退出”：落盘当前累计积分 */
    fun saveNow() {
        store?.save(scores)
    }

    fun bid(call: Boolean) {
        if (engine.phase != Phase.BIDDING || engine.currentSeat != 0) return
        engine.bid(0, call)
        toast = null
        afterAction()
    }

    fun toggleCard(card: Card) {
        selected = if (selected.contains(card)) selected - card else selected + card
        toast = null
    }

    fun playSelected() {
        if (selected.isEmpty()) {
            toast = "请先选择要出的牌"
            refresh()
            return
        }
        val err = engine.play(0, selected)
        toast = err
        if (err == null) {
            selected = emptyList()
            hintPool = emptyList()
            hintCursor = 0
        }
        afterAction()
    }

    fun pass() {
        val err = engine.pass(0)
        toast = err
        if (err == null) {
            selected = emptyList()
            hintPool = emptyList()
            hintCursor = 0
        }
        afterAction()
    }

    fun hint() {
        val last = engine.lastPlay
        val hand = engine.humanHand
        if (hand.isEmpty()) return

        if (last == null || last.seat == 0) {
            selected = AiPlayer.chooseLead(hand)
            toast = null
        } else {
            if (hintPool.isEmpty()) {
                hintPool = AiPlayer.allBeats(hand, last.combo)
                hintCursor = 0
            }
            if (hintPool.isEmpty()) {
                toast = "没有能压过的牌，只能不出"
            } else {
                selected = hintPool[hintCursor % hintPool.size]
                hintCursor++
                toast = null
            }
        }
        refresh()
    }

    /** 让当前 AI 玩家做一次叫 / 抢地主决策 */
    fun aiBid() {
        if (engine.phase != Phase.BIDDING) return
        val seat = engine.currentSeat
        if (seat == 0) return
        val hand = engine.players[seat].hand
        val call = if (engine.isGrabbing) AiPlayer.shouldGrab(hand) else AiPlayer.shouldBid(hand)
        engine.bid(seat, call)
        afterAction()
    }

    /** 让当前 AI 玩家走一步 */
    fun aiPlay() {
        if (engine.phase != Phase.PLAYING) return
        val seat = engine.currentSeat
        if (seat == 0) return

        val move = AiPlayer.chooseMove(engine, seat)
        val played = when (move) {
            is Move.Play -> engine.play(seat, move.cards) == null
            Move.Pass -> false
        }
        if (!played) {
            // 兜底：出最小的单张；再不行就不出
            val smallest = engine.players[seat].hand.minByOrNull { it.rank }
            val fallbackOk = smallest != null && engine.play(seat, listOf(smallest)) == null
            if (!fallbackOk) engine.pass(seat)
        }
        afterAction()
    }

    /** 每次状态推进后结算分数（仅一次） */
    private fun afterAction() {
        applyScoreIfNeeded()
        refresh()
    }

    private fun applyScoreIfNeeded() {
        if (engine.phase != Phase.FINISHED || scoreApplied || engine.winnerSeat < 0) return
        scoreApplied = true

        val landlord = engine.landlordSeat
        val landlordWin = engine.players[engine.winnerSeat].role == Role.LANDLORD
        val mult = engine.multiplier
        val delta = IntArray(3)
        if (landlordWin) {
            delta[landlord] = 2 * mult
            for (i in delta.indices) if (i != landlord) delta[i] = -mult
        } else {
            delta[landlord] = -2 * mult
            for (i in delta.indices) if (i != landlord) delta[i] = mult
        }
        roundDelta = delta
        scores = IntArray(3) { scores[it] + delta[it] }
        store?.save(scores)
    }
}
