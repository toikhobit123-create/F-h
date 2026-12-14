package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.model.HandCardInstance
import com.example.model.SpellSpeed
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonNexus
import com.example.ui.theme.HextechGold
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.HextechGoldDeep
import com.example.ui.theme.LegendaryAmber
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class CardDrawAnimEvent(
    val id: String,
    val handCard: HandCardInstance,
    val effectiveCost: Int,
    val playable: Boolean,
    val isFleeting: Boolean,
    val isLeveledUp: Boolean,
    val isLevel3: Boolean = false,
    val extraPowerBonus: Int,
    val spellSpeedOverride: SpellSpeed,
    val fromDeck: Boolean,
    val delayMs: Long = 0L,
    val isOpeningHand: Boolean = false
)

@Immutable
data class EnemyDrawAnimEvent(
    val id: String,
    val delayMs: Long = 0L
)

@Composable
fun CardDrawAnimationOverlay(
    playerDrawEvents: List<CardDrawAnimEvent>,
    enemyDrawEvents: List<EnemyDrawAnimEvent>,
    rootOrigin: Offset,
    playerDeckBounds: Rect,
    enemyDeckBounds: Rect,
    enemyHandBounds: Rect,
    handCardBounds: Map<String, Rect>,
    cardFullWidth: Dp,
    cardFullHeight: Dp,
    isHandExpanded: Boolean,
    descFontSize: TextUnit,
    statFontSize: TextUnit,
    onPlayerDrawFinished: (eventId: String, cardInstanceId: String) -> Unit,
    onEnemyDrawFinished: (eventId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (playerDrawEvents.isEmpty() && enemyDrawEvents.isEmpty()) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("card_draw_animation_overlay")
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current
        val cardFullWidthPx = with(density) { cardFullWidth.toPx() }.coerceAtLeast(1f)
        val cardFullHeightPx = with(density) { cardFullHeight.toPx() }.coerceAtLeast(1f)

        enemyDrawEvents.forEach { ev ->
            key(ev.id) {
                EnemyCardDrawItem(
                    event = ev,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    rootOrigin = rootOrigin,
                    enemyDeckBounds = enemyDeckBounds,
                    enemyHandBounds = enemyHandBounds,
                    onFinished = onEnemyDrawFinished
                )
            }
        }

        playerDrawEvents.forEach { ev ->
            key(ev.id) {
                PlayerCardDrawItem(
                    event = ev,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    rootOrigin = rootOrigin,
                    playerDeckBounds = playerDeckBounds,
                    targetHandRect = handCardBounds[ev.handCard.instanceId],
                    cardFullWidth = cardFullWidth,
                    cardFullHeight = cardFullHeight,
                    cardFullWidthPx = cardFullWidthPx,
                    cardFullHeightPx = cardFullHeightPx,
                    isHandExpanded = isHandExpanded,
                    descFontSize = descFontSize,
                    statFontSize = statFontSize,
                    onFinished = onPlayerDrawFinished
                )
            }
        }
    }
}

@Composable
private fun PlayerCardDrawItem(
    event: CardDrawAnimEvent,
    widthPx: Float,
    heightPx: Float,
    rootOrigin: Offset,
    playerDeckBounds: Rect,
    targetHandRect: Rect?,
    cardFullWidth: Dp,
    cardFullHeight: Dp,
    cardFullWidthPx: Float,
    cardFullHeightPx: Float,
    isHandExpanded: Boolean,
    descFontSize: TextUnit,
    statFontSize: TextUnit,
    onFinished: (String, String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }
    val durationMs = if (event.isOpeningHand) 580 else 845

    LaunchedEffect(event.id) {
        if (event.delayMs > 0L) {
            delay(event.delayMs)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
        onFinished(event.id, event.handCard.instanceId)
    }

    val p = progress.value
    if (p <= 0.001f) return

    val startCenter = if (event.fromDeck) {
        if (playerDeckBounds != Rect.Zero) {
            playerDeckBounds.center - rootOrigin
        } else {
            Offset(widthPx * 0.19f, heightPx * 0.87f)
        }
    } else {
        Offset(widthPx * 0.50f, heightPx * 0.48f)
    }

    val endCenter = if (targetHandRect != null && targetHandRect != Rect.Zero) {
        targetHandRect.center - rootOrigin
    } else {
        Offset(widthPx * 0.84f, heightPx * 0.85f)
    }

    val showcaseApex = if (event.fromDeck) {
        Offset(
            x = lerpFloat(startCenter.x, endCenter.x, 0.44f),
            y = minOf(startCenter.y, endCenter.y) - heightPx * (if (event.isOpeningHand) 0.24f else 0.34f)
        )
    } else {
        Offset(
            x = lerpFloat(startCenter.x, endCenter.x, 0.35f),
            y = startCenter.y - heightPx * 0.06f
        )
    }

    // Two-segment smooth curve: launch to showcase apex -> glide into hand
    val cardCenter: Offset
    val currentScale: Float
    val rotY: Float
    val rotZ: Float

    val endScale = if (isHandExpanded) 1.0f else 0.58f
    val peakScale = if (event.isOpeningHand) 0.80f else 1.02f
    val startScale = if (event.fromDeck) 0.30f else 0.45f

    if (p < 0.50f) {
        val t = (p / 0.50f).coerceIn(0f, 1f)
        val eased = FastOutSlowInEasing.transform(t)
        val ctrl = Offset(
            x = lerpFloat(startCenter.x, showcaseApex.x, 0.42f),
            y = minOf(startCenter.y, showcaseApex.y) - heightPx * 0.12f
        )
        cardCenter = evalQuad(startCenter, ctrl, showcaseApex, eased)
        currentScale = lerpFloat(startScale, peakScale, eased)
        rotY = if (event.fromDeck) {
            lerpFloat(180f, 0f, (t / 0.78f).coerceIn(0f, 1f))
        } else {
            lerpFloat(-32f, 0f, eased)
        }
        rotZ = if (event.fromDeck) lerpFloat(-12f, -2f, eased) else lerpFloat(6f, 0f, eased)
    } else {
        val t = ((p - 0.50f) / 0.50f).coerceIn(0f, 1f)
        // Brief readable pause at apex before gliding neatly into hand
        val glideT = ((t - 0.14f) / 0.86f).coerceIn(0f, 1f)
        val eased = FastOutSlowInEasing.transform(glideT)
        val ctrl = Offset(
            x = lerpFloat(showcaseApex.x, endCenter.x, 0.58f),
            y = minOf(showcaseApex.y, endCenter.y) - heightPx * 0.06f
        )
        cardCenter = evalQuad(showcaseApex, ctrl, endCenter, eased)
        currentScale = lerpFloat(peakScale, endScale, eased)
        rotY = 0f
        rotZ = lerpFloat(-2f, 2f, eased)
    }

    val accentColor = when {
        event.handCard.template.isChampion -> HextechGoldBright
        event.isFleeting || !event.fromDeck -> LegendaryAmber
        else -> ArcaneCyan
    }

    val density = LocalDensity.current.density
    val topLeftX = (cardCenter.x - cardFullWidthPx * 0.5f).roundToInt()
    val topLeftY = (cardCenter.y - cardFullHeightPx * 0.5f).roundToInt()
    val showCardBack = abs(rotY) > 90f

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Curved luminous draw trail + deck launch burst + landing halo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val trailPath = Path()
                    onDrawBehind {
                        // Launch ring at deck or summon center
                        if (p < 0.42f) {
                            val launchP = (p / 0.42f).coerceIn(0f, 1f)
                            val launchAlpha = (1f - launchP) * 0.88f
                            val ringR = (16f + 32f * launchP).dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accentColor.copy(alpha = 0.38f * launchAlpha), Color.Transparent),
                                    center = startCenter,
                                    radius = ringR * 1.4f
                                ),
                                radius = ringR * 1.4f,
                                center = startCenter
                            )
                            drawCircle(
                                color = accentColor.copy(alpha = launchAlpha),
                                radius = ringR,
                                center = startCenter,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                        }

                        // Glowing ribbon trail behind flying card
                        if (p in 0.04f..0.88f) {
                            val trailFade = when {
                                p < 0.14f -> (p / 0.14f)
                                p > 0.65f -> (1f - (p - 0.65f) / 0.23f)
                                else -> 1f
                            }.coerceIn(0f, 1f)
                            val tailAnchor = if (p < 0.50f) startCenter else showcaseApex
                            val midTrail = Offset(
                                x = (tailAnchor.x + cardCenter.x) * 0.5f,
                                y = minOf(tailAnchor.y, cardCenter.y) - 18.dp.toPx()
                            )
                            trailPath.reset()
                            trailPath.moveTo(tailAnchor.x, tailAnchor.y)
                            trailPath.quadraticTo(midTrail.x, midTrail.y, cardCenter.x, cardCenter.y)
                            drawPath(
                                path = trailPath,
                                color = accentColor.copy(alpha = 0.20f * trailFade),
                                style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = trailPath,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        accentColor.copy(alpha = 0.72f * trailFade),
                                        Color.White.copy(alpha = 0.85f * trailFade)
                                    ),
                                    start = tailAnchor,
                                    end = cardCenter
                                ),
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                            )

                            // Orbiting golden/cyan dust sparkles around card in flight
                            for (i in 0 until 4) {
                                val ang = (p * 320f + i * 90f) * (PI.toFloat() / 180f)
                                val r = (24f + i * 6f).dp.toPx() * currentScale
                                val pt = Offset(
                                    x = cardCenter.x + cos(ang) * r,
                                    y = cardCenter.y + sin(ang) * r * 0.72f
                                )
                                drawCircle(
                                    color = if (i % 2 == 0) HextechGoldBright.copy(alpha = 0.75f * trailFade)
                                    else accentColor.copy(alpha = 0.75f * trailFade),
                                    radius = 2.4.dp.toPx(),
                                    center = pt
                                )
                            }
                        }

                        // Crisp landing shimmer around the destination slot
                        if (p > 0.74f) {
                            val landP = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f)
                            val landAlpha = (1f - landP) * 0.90f
                            val landR = (18f + 34f * landP).dp.toPx() * endScale
                            drawCircle(
                                color = accentColor.copy(alpha = landAlpha),
                                radius = landR,
                                center = endCenter,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.65f * landAlpha),
                                radius = landR * 0.68f,
                                center = endCenter,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }
                }
        )

        // 2. Flying 3D Card (Card Back -> HandCardView Face)
        Box(
            modifier = Modifier
                .offset { IntOffset(x = topLeftX, y = topLeftY) }
                .size(width = cardFullWidth, height = cardFullHeight)
                .graphicsLayer {
                    transformOrigin = TransformOrigin.Center
                    cameraDistance = 16f * density
                    scaleX = currentScale
                    scaleY = currentScale
                    rotationY = rotY
                    rotationZ = rotZ
                }
        ) {
            if (showCardBack) {
                RuneterraCardBackSurface(
                    accent = accentColor,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    HandCardView(
                        handCard = event.handCard,
                        effectiveCost = event.effectiveCost,
                        playable = event.playable,
                        isFocused = false,
                        cardWidth = cardFullWidth,
                        cardHeight = cardFullHeight,
                        descFontSize = descFontSize,
                        statFontSize = statFontSize,
                        enablePressElevation = false,
                        showDetails = true,
                        isFleeting = event.isFleeting,
                        isLeveledUp = event.isLeveledUp,
                        isLevel3 = event.isLevel3,
                        extraPowerBonus = event.extraPowerBonus,
                        spellSpeedOverride = event.spellSpeedOverride,
                        interactive = false,
                        onClick = {}
                    )
                    // Subtle luminous aura rim while card is flying
                    val rimAlpha = (1f - ((p - 0.72f) / 0.28f).coerceIn(0f, 1f)) * 0.75f
                    if (rimAlpha > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .border(2.dp, accentColor.copy(alpha = rimAlpha), RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyCardDrawItem(
    event: EnemyDrawAnimEvent,
    widthPx: Float,
    heightPx: Float,
    rootOrigin: Offset,
    enemyDeckBounds: Rect,
    enemyHandBounds: Rect,
    onFinished: (String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        if (event.delayMs > 0L) {
            delay(event.delayMs)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 490, easing = FastOutSlowInEasing)
        )
        onFinished(event.id)
    }

    val p = progress.value
    if (p <= 0.001f) return

    val startCenter = if (enemyDeckBounds != Rect.Zero) {
        enemyDeckBounds.center - rootOrigin
    } else {
        Offset(widthPx * 0.25f, heightPx * 0.07f)
    }
    val endCenter = if (enemyHandBounds != Rect.Zero) {
        enemyHandBounds.center - rootOrigin
    } else {
        Offset(widthPx * 0.18f, heightPx * 0.07f)
    }
    val ctrl = Offset(
        x = (startCenter.x + endCenter.x) * 0.5f,
        y = maxOf(startCenter.y, endCenter.y) + heightPx * 0.07f
    )
    val cardCenter = evalQuad(startCenter, ctrl, endCenter, p)
    val cardW = 24.dp
    val cardH = 34.dp
    val density = LocalDensity.current
    val cardWPx = with(density) { cardW.toPx() }
    val cardHPx = with(density) { cardH.toPx() }
    val fadeAlpha = when {
        p < 0.15f -> p / 0.15f
        p > 0.78f -> (1f - p) / 0.22f
        else -> 1f
    }.coerceIn(0f, 1f)

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, CrimsonNexus.copy(alpha = 0.78f * fadeAlpha)),
                    start = startCenter,
                    end = cardCenter
                ),
                start = startCenter,
                end = cardCenter,
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (cardCenter.x - cardWPx * 0.5f).roundToInt(),
                        y = (cardCenter.y - cardHPx * 0.5f).roundToInt()
                    )
                }
                .size(width = cardW, height = cardH)
                .graphicsLayer {
                    alpha = fadeAlpha
                    rotationZ = lerpFloat(14f, -6f, p)
                    val s = 1f + sin(p * PI.toFloat()) * 0.22f
                    scaleX = s
                    scaleY = s
                }
        ) {
            RuneterraCardBackSurface(
                accent = CrimsonNexus,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun RuneterraCardBackSurface(
    accent: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E365E), Color(0xFF0C172B), Color(0xFF142442))
                )
            )
            .border(2.dp, HextechGoldBright, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .border(1.2.dp, HextechGoldDeep.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                .drawWithCache {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val diamond = Path().apply {
                        moveTo(cx, cy - size.height * 0.26f)
                        lineTo(cx + size.width * 0.30f, cy)
                        lineTo(cx, cy + size.height * 0.26f)
                        lineTo(cx - size.width * 0.30f, cy)
                        close()
                    }
                    val outerStroke = Stroke(width = 2.dp.toPx())
                    onDrawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = size.minDimension * 0.45f
                            ),
                            radius = size.minDimension * 0.45f,
                            center = Offset(cx, cy)
                        )
                        drawPath(path = diamond, color = accent.copy(alpha = 0.30f))
                        drawPath(path = diamond, color = HextechGold, style = outerStroke)
                    }
                }
        )
    }
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun evalQuad(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val inv = 1f - t
    return Offset(
        x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x,
        y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
    )
}
