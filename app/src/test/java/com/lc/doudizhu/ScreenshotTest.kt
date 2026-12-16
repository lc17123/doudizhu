package com.lc.doudizhu

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 在没有真机的情况下离屏渲染界面，用于核对横屏布局与牌面。
 * 产物：app/build/screenshots 目录下的 png
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w891dp-h411dp-land-xxhdpi")
class ScreenshotTest {

    private fun capture(name: String) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val decor = activity.window.decorView

        val width = decor.width.takeIf { it > 0 } ?: 2673
        val height = decor.height.takeIf { it > 0 } ?: 1233
        if (decor.width <= 0 || decor.height <= 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, width, height)
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))

        val out = File("build/screenshots/$name.png")
        out.parentFile?.mkdirs()
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("screenshot -> ${out.absolutePath} ${width}x$height")
    }

    @Test
    fun captureTable() {
        capture("table_landscape")
    }

    /** 抢地主阶段：玩家轮到抢，界面显示「抢地主 / 不抢」与倍数 */
    @Test
    fun captureGrabbing() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = GameController(context)
        val engine = controller.engine

        // 让一名电脑先叫地主（若先叫者是玩家，先让其不叫）
        if (engine.currentSeat == 0) engine.bid(0, false)
        engine.bid(engine.currentSeat, true)
        var guard = 0
        while (engine.phase == com.lc.doudizhu.engine.Phase.BIDDING &&
            engine.currentSeat != 0 && guard++ < 5
        ) {
            engine.bid(engine.currentSeat, false)
        }
        println("grabbing: phase=${engine.phase} seat=${engine.currentSeat} " +
            "landlord=${engine.landlordSeat} mult=${engine.multiplier}")

        TestHooks.controllerOverride = controller
        try {
            capture("table_grabbing")
        } finally {
            TestHooks.controllerOverride = null
        }
    }

    /** 玩家出牌回合：验证「不出 / 提示 / 出牌」从右向左的按钮顺序 */
    @Test
    fun captureMyTurn() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = GameController(context)
        val engine = controller.engine

        var guard = 0
        while (engine.phase != com.lc.doudizhu.engine.Phase.PLAYING && guard++ < 30) {
            if (engine.currentSeat == 0) controller.bid(false) else controller.aiBid()
        }
        guard = 0
        while (engine.phase == com.lc.doudizhu.engine.Phase.PLAYING &&
            engine.currentSeat != 0 && guard++ < 40
        ) {
            controller.aiPlay()
        }
        println("myTurn: phase=${engine.phase} seat=${engine.currentSeat} mult=${engine.multiplier}")

        TestHooks.controllerOverride = controller
        try {
            capture("table_my_turn")
        } finally {
            TestHooks.controllerOverride = null
        }
    }

    /** 出牌阶段：底牌收起、中央出牌区放大 */
    @Test
    fun capturePlaying() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = GameController(context)
        val engine = controller.engine

        var guard = 0
        while (engine.phase != com.lc.doudizhu.engine.Phase.PLAYING && guard++ < 20) {
            if (engine.currentSeat == 0) controller.bid(true) else controller.aiBid()
        }
        guard = 0
        while (engine.phase == com.lc.doudizhu.engine.Phase.PLAYING && guard++ < 40) {
            if (engine.currentSeat == 0) {
                controller.hint()
                if (controller.selected.isEmpty()) controller.pass() else controller.playSelected()
                break
            }
            controller.aiPlay()
        }
        println("playing: phase=${engine.phase} last=${engine.lastPlay?.cards?.map { it.displayName() }}")

        TestHooks.controllerOverride = controller
        try {
            capture("table_playing")
        } finally {
            TestHooks.controllerOverride = null
        }
    }

    @Test
    fun captureResultDialog() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val controller = GameController(context)
        val engine = controller.engine
        var guard = 0
        while (engine.phase != com.lc.doudizhu.engine.Phase.FINISHED && guard++ < 800) {
            when (engine.phase) {
                com.lc.doudizhu.engine.Phase.BIDDING ->
                    if (engine.currentSeat == 0) controller.bid(true) else controller.aiBid()
                com.lc.doudizhu.engine.Phase.PLAYING ->
                    if (engine.currentSeat == 0) {
                        controller.hint()
                        if (controller.selected.isEmpty()) controller.pass() else controller.playSelected()
                    } else {
                        controller.aiPlay()
                    }
                else -> Unit
            }
        }
        println("finished: winner=${engine.winnerSeat} scores=${controller.scores.toList()}")

        TestHooks.controllerOverride = controller
        try {
            capture("result_dialog")
        } finally {
            TestHooks.controllerOverride = null
        }
    }
}
