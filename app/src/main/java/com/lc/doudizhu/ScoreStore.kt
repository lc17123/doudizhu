package com.lc.doudizhu

import android.content.Context

/** 累计分数持久化，三条记录对应三个座位（0=玩家, 1=右侧电脑, 2=左侧电脑） */
class ScoreStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): IntArray = IntArray(3) { prefs.getInt(KEY_PREFIX + it, 0) }

    fun save(scores: IntArray) {
        prefs.edit().apply {
            scores.forEachIndexed { index, value -> putInt(KEY_PREFIX + index, value) }
        }.apply()
    }

    fun reset(): IntArray {
        val zeros = IntArray(3)
        save(zeros)
        return zeros
    }

    private companion object {
        const val PREFS = "doudizhu_scores"
        const val KEY_PREFIX = "seat_"
    }
}
