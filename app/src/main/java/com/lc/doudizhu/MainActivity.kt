package com.lc.doudizhu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.lc.doudizhu.engine.Phase
import com.lc.doudizhu.ui.GameScreen
import kotlinx.coroutines.delay

private val AppColors = darkColorScheme(
    primary = Color(0xFFF2C14E),
    onPrimary = Color.Black,
    background = Color(0xFF0C3B2E),
    surface = Color(0xFF0C3B2E),
    onBackground = Color.White,
    onSurface = Color.White
)

/**
 * 仅用于 Robolectric 截图/冒烟测试注入预置状态，正式运行时为 null。
 */
object TestHooks {
    @Volatile
    var controllerOverride: GameController? = null
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = AppColors) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0C3B2E)) {
                    DoudizhuApp()
                }
            }
        }
    }
}

@Composable
fun DoudizhuApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val controller = remember {
        TestHooks.controllerOverride ?: GameController(context.applicationContext)
    }
    val engine = controller.engine

    // 每次状态变化后，如果轮到电脑就延迟自动行动
    LaunchedEffect(engine.phase, engine.currentSeat, controller.version) {
        when (engine.phase) {
            Phase.BIDDING -> {
                if (engine.currentSeat != 0) {
                    delay(700)
                    controller.aiBid()
                }
            }
            Phase.PLAYING -> {
                if (engine.currentSeat != 0) {
                    delay(900)
                    controller.aiPlay()
                }
            }
            Phase.FINISHED -> Unit
        }
    }

    GameScreen(controller, onExit = { (context as? android.app.Activity)?.finish() })
}
