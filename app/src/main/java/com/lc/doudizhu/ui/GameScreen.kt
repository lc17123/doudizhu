package com.lc.doudizhu.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lc.doudizhu.GameController
import com.lc.doudizhu.engine.Card
import com.lc.doudizhu.engine.GameEngine
import com.lc.doudizhu.engine.Phase
import com.lc.doudizhu.engine.PlayerState
import com.lc.doudizhu.engine.Role

private val TableTop = Color(0xFF1C7A53)
private val TableMid = Color(0xFF0E5238)
private val TableBottom = Color(0xFF06291B)
private val Gold = Color(0xFFF2C14E)
private val GoldDeep = Color(0xFFB8860B)
private val CardInk = Color(0xFF202020)
private val CardRed = Color(0xFFC62828)
private val PanelInk = Color(0xCC0B2418)

@Composable
fun GameScreen(controller: GameController, onExit: () -> Unit = {}) {
    controller.version // 订阅状态变化

    val engine = controller.engine
    val human = engine.players[0]
    val left = engine.players[2]
    val right = engine.players[1]

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(TableTop, TableMid, TableBottom))
            )
    ) {
        TableDecor()

        Row(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            OpponentPanel(
                player = left,
                label = "左侧电脑",
                seat = 2,
                isLandlord = engine.landlordSeat == 2,
                score = controller.scores[2],
                active = engine.currentSeat == 2 && engine.phase == Phase.PLAYING
            )

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp)
            ) {
                TopBar(engine, controller, human)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CenterPlay(engine, controller)
                }
                ActionBar(controller, engine)
                HandArea(controller, human)
            }

            OpponentPanel(
                player = right,
                label = "右侧电脑",
                seat = 1,
                isLandlord = engine.landlordSeat == 1,
                score = controller.scores[1],
                active = engine.currentSeat == 1 && engine.phase == Phase.PLAYING
            )
        }

        if (engine.phase == Phase.FINISHED) {
            ResultOverlay(controller, onExit)
        }
    }
}

/* ---------------- 桌面装饰 ---------------- */

@Composable
private fun TableDecor() {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 中央桌面亮区
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4027C285), Color(0x1027C285), Color(0x0027C285)),
                center = Offset(w / 2f, h * 0.46f),
                radius = w * 0.40f
            ),
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.78f)
        )

        // 金色细框
        drawRoundRect(
            color = Color(0x30F2C14E),
            topLeft = Offset(w * 0.012f, h * 0.025f),
            size = Size(w * 0.976f, h * 0.95f),
            cornerRadius = CornerRadius(28f),
            style = Stroke(width = 2f)
        )

        // 四角暗角
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x00000000), Color(0x55000000)),
                center = Offset(w / 2f, h / 2f),
                radius = w * 0.62f
            )
        )
    }
}

/* ---------------- 顶部信息条 ---------------- */

@Composable
private fun TopBar(engine: GameEngine, controller: GameController, human: PlayerState) {
    Row(
        Modifier.fillMaxWidth().height(42.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarWithBadge(
            seat = 0,
            isLandlord = human.role == Role.LANDLORD,
            avatarSize = 32.dp
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text("你", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                "${controller.scores[0]} 分",
                color = Gold,
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.weight(1f))

        // 中间：底牌（仅叫 / 抢地主阶段）
        if (engine.phase == Phase.BIDDING) {
            Text("底牌", color = Color(0xCCFFFFFF), fontSize = 9.sp)
            Spacer(Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                engine.bottomCards.forEach { _ ->
                    CardBack(Modifier.size(17.dp, 24.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
        }

        MultiplierBadge(engine.multiplier)

        Spacer(Modifier.weight(1f))

        Text(
            text = controller.toast ?: "剩 ${human.hand.size} 张",
            color = if (controller.toast != null) Color(0xFFFF8A80) else Color(0xCCFFFFFF),
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun MultiplierBadge(multiplier: Int) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(Color(0xB30B2418))
            .border(1.dp, Color(0x66F2C14E), shape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("倍数", color = Color(0xFFB9C9BF), fontSize = 9.sp)
        Spacer(Modifier.width(4.dp))
        Text("×$multiplier", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/* ---------------- 中央出牌区 ---------------- */

@Composable
private fun CenterPlay(engine: GameEngine, controller: GameController) {
    val last = engine.lastPlay
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val title = if (last != null) {
            "${engine.players[last.seat].name} · ${last.combo.type.chinese}"
        } else if (engine.phase == Phase.PLAYING) {
            "自由出牌"
        } else {
            engine.statusText
        }
        PillLabel(title)

        Spacer(Modifier.height(5.dp))

        if (last != null) {
            // 牌少时放大，牌多时收小，保证一屏放得下
            val (cardW, cardH) = when {
                last.cards.size <= 6 -> 62.dp to 88.dp
                last.cards.size <= 10 -> 54.dp to 76.dp
                else -> 44.dp to 62.dp
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // 大牌在左、小牌在右
                last.cards.sorted().asReversed().forEach { card ->
                    PokerFace(card, modifier = Modifier.size(cardW, cardH))
                }
            }
        } else {
            Box(Modifier.height(88.dp))
        }
    }
}

@Composable
private fun PillLabel(text: String) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(Color(0x99112E20))
            .padding(horizontal = 12.dp, vertical = 3.dp)
    ) {
        Text(text, color = Color(0xFFB9F6CA), fontSize = 10.sp, maxLines = 1)
    }
}

/* ---------------- 操作按钮 ---------------- */

@Composable
private fun ActionBar(controller: GameController, engine: GameEngine) {
    val myTurn = engine.currentSeat == 0
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            engine.phase == Phase.BIDDING && myTurn -> {
                val grabbing = engine.isGrabbing
                // 从右往左：最常用的「叫/抢地主」放在右手侧
                GameButton(
                    text = if (grabbing) "不抢" else "不叫",
                    primary = false,
                    onClick = { controller.bid(false) }
                )
                Spacer(Modifier.width(12.dp))
                GameButton(
                    text = if (grabbing) "抢地主" else "叫地主",
                    primary = true,
                    onClick = { controller.bid(true) }
                )
            }

            engine.phase == Phase.PLAYING && myTurn -> {
                // 从右往左：出牌放最右，右手最好点
                GameButton(
                    text = "不出",
                    primary = false,
                    onClick = { controller.pass() }
                )
                Spacer(Modifier.width(10.dp))
                GameButton(
                    text = "提示",
                    primary = false,
                    onClick = { controller.hint() }
                )
                Spacer(Modifier.width(10.dp))
                GameButton(
                    text = "出牌",
                    primary = true,
                    onClick = { controller.playSelected() }
                )
            }

            // 电脑回合：提示轮到谁；叫牌阶段的状态已由出牌区胶囊展示
            engine.phase == Phase.PLAYING -> Text(
                text = "轮到 ${engine.players[engine.currentSeat].name}",
                color = Color(0x99FFFFFF),
                fontSize = 11.sp,
                maxLines = 1
            )

            else -> Box(Modifier.height(1.dp))
        }
    }
}

/** 仿休闲棋牌的金色圆角按钮 */
@Composable
private fun GameButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val background = if (primary) {
        Brush.verticalGradient(listOf(Color(0xFFFFE08A), Color(0xFFF2B23C), Color(0xFFD98A1E)))
    } else {
        Brush.verticalGradient(listOf(Color(0xE61C5A40), Color(0xE60F3B2A)))
    }
    Box(
        modifier
            .height(34.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(background)
            .border(
                width = if (primary) 1.5.dp else 1.dp,
                color = if (primary) Color(0xFFFFF3C4) else Color(0x55FFFFFF),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) Color(0xFF6B3D05) else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/* ---------------- 手牌 ---------------- */

@Composable
private fun HandArea(controller: GameController, human: PlayerState) {
    val hand = human.hand
    if (hand.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(84.dp))
        return
    }
    Box(Modifier.fillMaxWidth().height(98.dp)) {
        // 手牌区底衬，让牌从桌面上浮起来
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x00000000), Color(0x66000000))
                    )
                )
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cardW = 58.dp
            val cardH = 82.dp
            val n = hand.size
            // 牌少时保持紧凑并居中，牌多时铺满
            val spacing: Dp = if (n > 1) minOf((maxWidth - cardW) / (n - 1), 64.dp) else 0.dp
            val totalWidth = cardW + spacing * (n - 1)
            val startX = (maxWidth - totalWidth) / 2
            // 大牌在左、小牌在右，右手侧更好出小牌
            hand.asReversed().forEachIndexed { index, card ->
                val selected = controller.selected.contains(card)
                Box(
                    Modifier
                        .offset(x = startX + spacing * index, y = if (selected) (-12).dp else 2.dp)
                        .align(Alignment.BottomStart)
                        .width(cardW)
                        .height(cardH)
                        .zIndex(if (selected) 100f else index.toFloat())
                        .clickable { controller.toggleCard(card) }
                ) {
                    PokerFace(card, selected = selected, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

/* ---------------- 对手面板 ---------------- */

@Composable
private fun OpponentPanel(
    player: PlayerState,
    label: String,
    seat: Int,
    isLandlord: Boolean,
    score: Int,
    active: Boolean
) {
    Column(
        Modifier
            .width(116.dp)
            .fillMaxHeight()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AvatarWithBadge(
            seat = seat,
            isLandlord = isLandlord,
            avatarSize = 46.dp,
            active = active
        )
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        ScoreChip(score)
        Spacer(Modifier.height(2.dp))
        Text("剩 ${player.hand.size} 张", color = Color(0xCCFFFFFF), fontSize = 9.sp)

        Spacer(Modifier.height(6.dp))

        // 剩余牌用牌背示意
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (player.hand.isNotEmpty()) {
                StackedCardBacks(player.hand.size)
            }
        }

        val hint = when {
            player.passed -> "不出"
            player.lastAction != null -> player.lastAction
            else -> null
        }
        if (hint != null) {
            SpeechBubble(hint)
        }

        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun ScoreChip(score: Int) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(Color(0x990B2418))
            .border(0.7.dp, Color(0x44F2C14E), shape)
            .padding(horizontal = 8.dp, vertical = 1.dp)
    ) {
        Text(
            "$score 分",
            color = if (score < 0) Color(0xFFFFAB91) else Color(0xFFFFF59D),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SpeechBubble(text: String) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .clip(shape)
            .background(Color(0xD90F2B1D))
            .border(0.8.dp, Color(0x66F2C14E), shape)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text, color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StackedCardBacks(count: Int) {
    val show = count.coerceAtMost(6)
    Box(Modifier.size(46.dp, 34.dp)) {
        for (i in 0 until show) {
            CardBack(
                Modifier
                    .offset(x = (i * 4).dp, y = (i * 2).dp)
                    .size(24.dp, 34.dp)
            )
        }
    }
}

/* ---------------- 头像与徽章 ---------------- */

private val HairColors = listOf(
    Color(0xFF5B3A2E), // 你：棕色
    Color(0xFF2F4B7C), // 右侧电脑：蓝色
    Color(0xFF6B3A5E)  // 左侧电脑：紫色
)

@Composable
private fun AvatarWithBadge(
    seat: Int,
    isLandlord: Boolean,
    avatarSize: Dp,
    active: Boolean = false
) {
    Box(Modifier.size(avatarSize)) {
        Avatar(seat, Modifier.fillMaxSize())
        if (active) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(2.dp, Color(0xFF7CFFB2), CircleShape)
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = avatarSize * 0.10f, y = avatarSize * 0.10f)
                .size(avatarSize * 0.42f)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFF0A2A1E))
                .border(1.dp, Gold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            RoleIcon(isLandlord, avatarSize * 0.27f)
        }
    }
}

@Composable
private fun Avatar(seat: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val c = Offset(w / 2f, w / 2f)

        // 外圈
        drawCircle(Color(0xFF091E14), radius = w * 0.50f, center = c)
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFFFFE9A8), Color(0xFFC9972E)),
                start = Offset(0f, 0f),
                end = Offset(w, w)
            ),
            radius = w * 0.475f,
            center = c
        )
        // 脸
        drawCircle(Color(0xFFFFD9B0), radius = w * 0.395f, center = c)
        // 头发
        drawArc(
            color = HairColors[seat % HairColors.size],
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(c.x - w * 0.395f, c.y - w * 0.395f),
            size = Size(w * 0.79f, w * 0.79f)
        )
        // 刘海
        drawArc(
            color = HairColors[seat % HairColors.size],
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(c.x - w * 0.30f, c.y - w * 0.34f),
            size = Size(w * 0.60f, w * 0.42f)
        )
        // 眼睛
        drawCircle(Color(0xFF2B2B2B), radius = w * 0.042f, center = Offset(c.x - w * 0.13f, c.y + w * 0.02f))
        drawCircle(Color(0xFF2B2B2B), radius = w * 0.042f, center = Offset(c.x + w * 0.13f, c.y + w * 0.02f))
        // 笑嘴
        drawArc(
            color = Color(0xFF8D4A3A),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(c.x - w * 0.09f, c.y + w * 0.08f),
            size = Size(w * 0.18f, w * 0.12f),
            style = Stroke(width = w * 0.022f)
        )
    }
}

/* ---------------- 角色图标 ---------------- */

/** 地主：金色皇冠；农民：绿色草帽。替代文字标注 */
@Composable
private fun RoleIcon(isLandlord: Boolean, iconSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        if (isLandlord) {
            val crown = Path().apply {
                moveTo(w * 0.08f, h * 0.80f)
                lineTo(w * 0.08f, h * 0.28f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.92f, h * 0.28f)
                lineTo(w * 0.92f, h * 0.80f)
                close()
            }
            drawPath(crown, Gold)
            drawRect(
                color = Gold,
                topLeft = Offset(w * 0.08f, h * 0.74f),
                size = Size(w * 0.84f, h * 0.16f)
            )
            drawCircle(Gold, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.07f))
        } else {
            val green = Color(0xFFA5D6A7)
            // 帽顶
            drawArc(
                color = green,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.22f, h * 0.30f),
                size = Size(w * 0.56f, h * 0.56f)
            )
            // 帽檐
            drawRoundRect(
                color = green,
                topLeft = Offset(w * 0.02f, h * 0.66f),
                size = Size(w * 0.96f, h * 0.18f),
                cornerRadius = CornerRadius(h * 0.09f)
            )
        }
    }
}

/* ---------------- 牌面 ---------------- */

@Composable
fun PokerFace(
    card: Card,
    selected: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val corner = if (compact) 3.dp else 7.dp
    val shape = RoundedCornerShape(corner)
    val ink = when {
        card.isJoker -> if (card.rank == 17) CardRed else CardInk
        card.isRed -> CardRed
        else -> CardInk
    }

    Box(
        modifier
            .shadow(if (selected) 8.dp else 2.dp, shape)
            .background(Color(0xFFFFFEF8), shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Gold else Color(0xFFDADADA),
                shape = shape
            )
    ) {
        if (compact) {
            CompactFace(card, ink)
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val cw = maxWidth
                val ch = maxHeight
                val cornerFont = cw.value * 0.30f

                CornerLabel(
                    card = card,
                    ink = ink,
                    fontValue = cornerFont,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = cw * 0.06f, top = ch * 0.02f)
                )

                CardCenter(card, ink, cw, ch)
            }
        }
    }
}

/** 小尺寸牌：只保留角标，避免图案糊成一团 */
@Composable
private fun CompactFace(card: Card, ink: Color) {
    if (card.isJoker) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (card.rank == 17) "大\n王" else "小\n王",
                color = ink,
                fontSize = 8.sp,
                lineHeight = 8.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(start = 1.5.dp, top = 1.dp)) {
        Text(
            card.rankLabel(),
            color = ink,
            fontSize = 8.sp,
            lineHeight = 8.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            card.suit?.symbol ?: "",
            color = ink,
            fontSize = 7.sp,
            lineHeight = 7.sp
        )
    }
}

@Composable
private fun CornerLabel(card: Card, ink: Color, fontValue: Float, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = card.rankLabel(),
            color = ink,
            fontSize = fontValue.sp,
            lineHeight = (fontValue * 0.95f).sp,
            fontWeight = FontWeight.Bold
        )
        if (!card.isJoker) {
            Text(
                text = card.suit?.symbol ?: "",
                color = ink,
                fontSize = (fontValue * 0.86f).sp,
                lineHeight = (fontValue * 0.86f).sp
            )
        }
    }
}

@Composable
private fun CardCenter(card: Card, ink: Color, cw: Dp, ch: Dp) {
    Box(Modifier.fillMaxSize()) {
        when {
            card.isJoker -> {
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "JOKER",
                        color = ink.copy(alpha = 0.55f),
                        fontSize = (cw.value * 0.16f).sp
                    )
                    Text(
                        if (card.rank == 17) "大王" else "小王",
                        color = ink,
                        fontSize = (cw.value * 0.28f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            card.rank in 11..13 -> {
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        card.rankLabel(),
                        color = ink,
                        fontSize = (cw.value * 0.42f).sp,
                        lineHeight = (cw.value * 0.42f).sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        card.suit?.symbol ?: "",
                        color = ink.copy(alpha = 0.9f),
                        fontSize = (cw.value * 0.26f).sp,
                        lineHeight = (cw.value * 0.26f).sp
                    )
                }
            }

            else -> {
                // A~10：中间一个大花色，画面干净
                Text(
                    text = card.suit?.symbol ?: "",
                    color = ink,
                    fontSize = (cw.value * if (card.rank == 14) 0.46f else 0.42f).sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(top = ch * 0.05f)
                )
            }
        }
    }
}

@Composable
fun CardBack(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .shadow(1.5.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFCF4B4B), Color(0xFF8E2626))
                )
            )
            .border(1.dp, Color(0xFFF3D99B), shape)
    ) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
            drawRoundRect(
                color = Color(0x66FFE7B8),
                cornerRadius = CornerRadius(3f),
                style = Stroke(width = 1f)
            )
            // 中央菱形花纹
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.28f
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, Color(0x99FFE7B8), style = Stroke(width = 1.2f))
            drawCircle(Color(0x99FFE7B8), radius = r * 0.18f, center = Offset(cx, cy))
        }
    }
}

/* ---------------- 结算 ---------------- */

@Composable
private fun ResultOverlay(controller: GameController, onExit: () -> Unit) {
    val engine = controller.engine
    val winner = engine.players[engine.winnerSeat]
    val humanWon = if (winner.role == Role.LANDLORD) {
        engine.players[0].role == Role.LANDLORD
    } else {
        engine.players[0].role == Role.FARMER
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xD904170F))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .fillMaxWidth(0.76f)
                .shadow(16.dp, RoundedCornerShape(18.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF14503A), Color(0xFF0A2E20))),
                    RoundedCornerShape(18.dp)
                )
                .border(2.dp, Gold, RoundedCornerShape(18.dp))
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (humanWon) "胜 利" else "失 败",
                    color = if (humanWon) Color(0xFFFFD54F) else Color(0xFFB0BEC5),
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${winner.name} 先出完 · ${if (winner.role == Role.LANDLORD) "地主胜" else "农民胜"}",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth(0.9f)
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color(0x00F2C14E), Color(0x99F2C14E), Color(0x00F2C14E))))
            )
            Spacer(Modifier.height(8.dp))

            for (player in engine.players) {
                if (player.hand.isEmpty()) continue
                RemainingHandRow(player, controller.roundDelta[player.seat])
                Spacer(Modifier.height(8.dp))
            }

            Text(
                text = "本局倍数 ×${engine.multiplier}" +
                    (if (engine.multiplier > 1) "（含叫抢地主与炸弹翻倍）" else ""),
                color = Color(0xFFB0BEC5),
                fontSize = 11.sp
            )

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("累计积分：", color = Color(0xFFB0BEC5), fontSize = 11.sp)
                engine.players.forEach { p ->
                    Text(
                        "${p.name} ${controller.scores[p.seat]}  ",
                        color = Color(0xFFFFF59D),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                GameButton(
                    text = "再来一局",
                    primary = true,
                    onClick = { controller.newGame() }
                )
                Spacer(Modifier.width(12.dp))
                GameButton(
                    text = "清零积分",
                    primary = false,
                    onClick = { controller.resetScores() }
                )
                Spacer(Modifier.width(12.dp))
                GameButton(
                    text = "保存并退出",
                    primary = false,
                    onClick = {
                        controller.saveNow()
                        onExit()
                    }
                )
            }
        }
    }
}

@Composable
private fun RemainingHandRow(player: PlayerState, delta: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "${player.name} 剩 ${player.hand.size} 张",
            color = Color(0xFFE0E0E0),
            fontSize = 11.sp,
            modifier = Modifier.width(118.dp)
        )
        Text(
            text = if (delta >= 0) "+$delta" else "$delta",
            color = if (delta >= 0) Color(0xFF81C784) else Color(0xFFEF9A9A),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(48.dp)
        )
        // 一把亮牌，大牌在左、小牌在右，多余用省略提示
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            player.hand.sorted().asReversed().take(20).forEach { card ->
                PokerFace(card, compact = true, modifier = Modifier.size(19.dp, 27.dp))
            }
        }
    }
}
