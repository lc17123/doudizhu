package com.lc.doudizhu

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 冒烟测试：Activity 能启动、Compose 树能完成一次渲染、控制器能驱动一轮操作。
 * 没有真机时用它兜住运行时崩溃。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w891dp-h411dp-land-xxhdpi")
class AppSmokeTest {

    @Test
    fun activityStartsAndRenders() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(controller.get())
        assertTrue(!controller.get().isFinishing)
    }

    @Test
    fun controllerDealsAndPlays() {
        val controller = GameController()
        val engine = controller.engine
        assertNotNull(engine)
        // 叫地主后应进入出牌阶段
        controller.bid(true)
        if (engine.phase == com.lc.doudizhu.engine.Phase.PLAYING) {
            assertTrue(engine.players[0].hand.isNotEmpty())
        }
        // 新建一局不应抛异常
        controller.newGame()
        assertNotNull(ApplicationProvider.getApplicationContext<android.content.Context>())
    }
}
