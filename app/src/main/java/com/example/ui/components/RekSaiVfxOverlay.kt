package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BgDeep
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val VoidCorePurple = Color(0xFFA855F7)
private val VoidBrightMagenta = Color(0xFFE879F9)
private val VoidChasmDark = Color(0xFF1E0B36)
private val ShurimaSandLight = Color(0xFFFDE68A)
private val ShurimaSandMid = Color(0xFFD97706)
private val ShurimaEarthDark = Color(0xFF78350F)
private val VoidSlashCrimson = Color(0xFFF43F5E)

/**
 * Canvas layer for Tốc Hành Hư Không (Void Rush Lunge):
 * 1) Origin sand/void fissure cracks & erupting debris
 * 2) Burrow/pounce sand-wake trench & void dorsal energy trail toward target
 * 3) Target jaw/claw X-slash impact, earth-shatter cracks & shockwave
 */
internal fun DrawScope.drawVoidRushLungeCanvas(
    p: Float,
    alpha: Float,
    origin: Offset,
    target: Offset,
    accent: Color,
    reusablePath: Path
) {
    val eruptP = (p / 0.34f).coerceIn(0f, 1f)
    val dashP = ((p - 0.26f) / 0.36f).coerceIn(0f, 1f)
    val impactP = ((p - 0.56f) / 0.44f).coerceIn(0f, 1f)

    // 1. Origin underground fissure & sand eruption
    val originFissureFade = (1f - ((p - 0.52f) / 0.36f).coerceIn(0f, 1f)) * alpha
    if (originFissureFade > 0.02f) {
        val openScale = (eruptP * 1.25f).coerceIn(0f, 1f)
        val chasmW = 68.dp.toPx() * (0.4f + 0.6f * openScale)
        val chasmH = 22.dp.toPx() * (0.4f + 0.6f * openScale)
        drawGroundFissure(
            center = origin + Offset(0f, 14.dp.toPx()),
            rx = chasmW * 0.5f,
            ry = chasmH * 0.5f,
            openP = openScale,
            alpha = originFissureFade,
            accent = accent,
            reusablePath = reusablePath,
            crackCount = 7
        )

        // Flying sand clods & void sparks spraying upward out of origin pit
        for (i in 0 until 10) {
            val side = if (i % 2 == 0) -1f else 1f
            val spread = (0.25f + (i / 2) * 0.18f) * side
            val debrisP = (p / 0.58f).coerceIn(0f, 1f)
            val dx = spread * 46.dp.toPx() * debrisP
            val dy = -((36.dp.toPx() + (i % 3) * 14.dp.toPx()) * sin(debrisP * PI.toFloat())) + 10.dp.toPx()
            val pos = Offset(origin.x + dx, origin.y + 10.dp.toPx() + dy)
            val speckAlpha = (1f - debrisP * 0.85f) * originFissureFade
            drawCircle(
                color = if (i % 3 == 0) VoidBrightMagenta.copy(alpha = speckAlpha) else ShurimaSandLight.copy(alpha = speckAlpha),
                radius = (3.4f - (i % 3) * 0.6f).dp.toPx(),
                center = pos
            )
        }
    }

    // 2. Churning burrow / pounce trail from origin to target
    if (dashP > 0.01f && p < 0.86f) {
        val trailFade = if (p > 0.60f) (1f - (p - 0.60f) / 0.26f).coerceIn(0f, 1f) * alpha else alpha
        val leapT = dashP * dashP * (3f - 2f * dashP)
        val head = evalLungeArc(origin, target, leapT, arcLiftPx = 28.dp.toPx())
        val tailT = (leapT - 0.55f).coerceIn(0f, 1f)
        val tail = evalLungeArc(origin, target, tailT, arcLiftPx = 28.dp.toPx())
        val midPt = evalLungeArc(origin, target, (tailT + leapT) * 0.5f, arcLiftPx = 28.dp.toPx())

        // Displaced sand wake along path
        reusablePath.reset()
        reusablePath.moveTo(tail.x, tail.y)
        reusablePath.quadraticTo(midPt.x, midPt.y, head.x, head.y)
        drawPath(
            path = reusablePath,
            color = ShurimaSandMid.copy(alpha = 0.34f * trailFade),
            style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = reusablePath,
            color = VoidCorePurple.copy(alpha = 0.52f * trailFade),
            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = reusablePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    VoidBrightMagenta.copy(alpha = 0.92f * trailFade),
                    ShurimaSandLight.copy(alpha = trailFade)
                ),
                start = tail,
                end = head
            ),
            style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Sand & void furrow spikes kicking up along the pounce
        for (i in 0 until 6) {
            val segT = (leapT - i * 0.085f).coerceIn(0f, 1f)
            if (segT > 0.02f) {
                val pt = evalLungeArc(origin, target, segT, arcLiftPx = 28.dp.toPx())
                val side = if (i % 2 == 0) 1f else -1f
                val kick = Offset(
                    x = pt.x + side * (8f + i * 2.5f).dp.toPx(),
                    y = pt.y + (6f - (i % 3) * 4f).dp.toPx()
                )
                drawCircle(
                    color = if (i % 2 == 0) ShurimaSandLight.copy(alpha = 0.82f * trailFade) else VoidBrightMagenta.copy(alpha = 0.78f * trailFade),
                    radius = (3.6f - i * 0.35f).dp.toPx(),
                    center = kick
                )
            }
        }
    }

    // 3. Predator impact bite/claw slashes & earth shatter at target
    if (impactP > 0.01f) {
        val impAlpha = (1f - impactP * 0.55f).coerceIn(0f, 1f) * alpha
        val ringR = size.minDimension * (0.04f + 0.175f * impactP)

        // Earth shatter fissure behind target
        drawGroundFissure(
            center = target + Offset(0f, 8.dp.toPx()),
            rx = ringR * 0.95f,
            ry = ringR * 0.42f,
            openP = (impactP * 1.6f).coerceIn(0f, 1f),
            alpha = impAlpha * 0.9f,
            accent = VoidSlashCrimson,
            reusablePath = reusablePath,
            crackCount = 8
        )

        // Shockwave rings
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.42f * impAlpha),
                    VoidBrightMagenta.copy(alpha = 0.34f * impAlpha),
                    Color.Transparent
                ),
                center = target,
                radius = ringR * 1.35f
            ),
            radius = ringR * 1.35f,
            center = target
        )
        drawCircle(
            color = VoidBrightMagenta.copy(alpha = 0.90f * impAlpha),
            radius = ringR,
            center = target,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = HextechGoldBright.copy(alpha = 0.72f * impAlpha),
            radius = ringR * 0.62f,
            center = target,
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Dual crossing Void-predator claw / jaw slash arcs
        val slashSpan = 34.dp.toPx() * (0.55f + 0.55f * (impactP * 1.7f).coerceIn(0f, 1f))
        val slashFade = (1f - (impactP * 0.85f)).coerceIn(0f, 1f) * alpha
        for (slashIdx in 0..1) {
            val dir = if (slashIdx == 0) 1f else -1f
            val sStart = Offset(target.x - slashSpan * dir, target.y - slashSpan * 0.72f)
            val sEnd = Offset(target.x + slashSpan * dir, target.y + slashSpan * 0.72f)
            val sCtrl = Offset(target.x + 12.dp.toPx() * dir, target.y - 12.dp.toPx())
            reusablePath.reset()
            reusablePath.moveTo(sStart.x, sStart.y)
            reusablePath.quadraticTo(sCtrl.x, sCtrl.y, sEnd.x, sEnd.y)
            drawPath(
                path = reusablePath,
                color = VoidSlashCrimson.copy(alpha = 0.42f * slashFade),
                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = reusablePath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        VoidBrightMagenta.copy(alpha = 0.96f * slashFade),
                        Color.White.copy(alpha = slashFade),
                        Color.Transparent
                    ),
                    start = sStart,
                    end = sEnd
                ),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Flying amethyst & sand splinters radiating from impact
        for (i in 0 until 10) {
            val ang = (i * 36f + impactP * 24f) * (PI.toFloat() / 180f)
            val dist = ringR * (0.52f + 0.82f * impactP)
            val pt = Offset(target.x + cos(ang) * dist, target.y + sin(ang) * dist * 0.82f)
            drawCircle(
                color = if (i % 2 == 0) ShurimaSandLight.copy(alpha = 0.88f * impAlpha) else VoidBrightMagenta.copy(alpha = 0.88f * impAlpha),
                radius = (2.8f - (i % 2) * 0.6f).dp.toPx(),
                center = pt
            )
        }
    }
}

private fun evalLungeArc(origin: Offset, target: Offset, t: Float, arcLiftPx: Float): Offset {
    val cx = (origin.x + target.x) * 0.5f
    val cy = minOf(origin.y, target.y) - arcLiftPx
    val inv = 1f - t
    return Offset(
        x = inv * inv * origin.x + 2f * inv * t * cx + t * t * target.x,
        y = inv * inv * origin.y + 2f * inv * t * cy + t * t * target.y
    )
}

private fun DrawScope.drawGroundFissure(
    center: Offset,
    rx: Float,
    ry: Float,
    openP: Float,
    alpha: Float,
    accent: Color,
    reusablePath: Path,
    crackCount: Int = 7
) {
    if (openP <= 0.01f || alpha <= 0.01f) return
    // Dark void chasm pit
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                VoidChasmDark.copy(alpha = 0.92f * alpha),
                VoidCorePurple.copy(alpha = 0.52f * alpha),
                Color.Transparent
            ),
            center = center,
            radius = rx.coerceAtLeast(1f)
        ),
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f)
    )
    // Glowing rim of the earth pit
    drawOval(
        color = ShurimaSandMid.copy(alpha = 0.85f * alpha),
        topLeft = Offset(center.x - rx * 0.92f, center.y - ry * 0.88f),
        size = Size(rx * 1.84f, ry * 1.76f),
        style = Stroke(width = 2.6.dp.toPx())
    )
    drawOval(
        color = accent.copy(alpha = 0.82f * alpha),
        topLeft = Offset(center.x - rx * 0.72f, center.y - ry * 0.68f),
        size = Size(rx * 1.44f, ry * 1.36f),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // Jagged radiating earth cracks
    for (i in 0 until crackCount) {
        val baseAngle = (i * (360f / crackCount) - 12f) * (PI.toFloat() / 180f)
        val inner = Offset(
            center.x + cos(baseAngle) * rx * 0.48f,
            center.y + sin(baseAngle) * ry * 0.48f
        )
        val midA = baseAngle + (if (i % 2 == 0) 0.14f else -0.14f)
        val mid = Offset(
            center.x + cos(midA) * rx * (0.96f + 0.25f * openP),
            center.y + sin(midA) * ry * (1.05f + 0.30f * openP)
        )
        val outer = Offset(
            center.x + cos(baseAngle) * rx * (1.28f + 0.38f * openP),
            center.y + sin(baseAngle) * ry * (1.36f + 0.42f * openP)
        )
        reusablePath.reset()
        reusablePath.moveTo(inner.x, inner.y)
        reusablePath.lineTo(mid.x, mid.y)
        reusablePath.lineTo(outer.x, outer.y)
        drawPath(
            path = reusablePath,
            color = ShurimaEarthDark.copy(alpha = 0.88f * alpha),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = reusablePath,
            color = ShurimaSandLight.copy(alpha = 0.76f * alpha),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Compose actor layer for Tốc Hành Hư Không:
 * Shows Rek'Sai bursting upward out of the earth fissure at origin, then lunging forward onto the enemy.
 */
@Composable
internal fun VoidRushLungeActorLayer(
    p: Float,
    origin: Offset,
    target: Offset,
    isLeveledUp: Boolean,
    widthPx: Float,
    heightPx: Float
) {
    val actorAlpha = when {
        p < 0.08f -> (p / 0.08f).coerceIn(0f, 1f)
        p > 0.72f -> (1f - (p - 0.72f) / 0.16f).coerceIn(0f, 1f)
        else -> 1f
    }
    if (actorAlpha <= 0.01f) return

    val density = LocalDensity.current
    val tokenWidthDp = 62.dp
    val tokenHeightDp = 82.dp
    val tokenWidthPx = with(density) { tokenWidthDp.toPx() }
    val tokenHeightPx = with(density) { tokenHeightDp.toPx() }
    val portraitRes = remember(isLeveledUp) {
        championPortraitRes("card_reksai", isLeveledUp)
    } ?: return

    val isEruptingPhase = p < 0.28f
    val arcLiftPx = with(density) { 28.dp.toPx() }

    if (isEruptingPhase) {
        // Ground-clipped emergence box anchored directly above the origin fissure
        val riseT = (p / 0.25f).coerceIn(0f, 1f)
        val easeOutCubic = 1f - (1f - riseT).pow(3)
        val rumbleX = sin(p * 82f) * with(density) { 2.6.dp.toPx() } * (1f - riseT)
        val translateY = tokenHeightPx * 1.05f * (1f - easeOutCubic)
        val popScale = 0.86f + 0.22f * easeOutCubic

        val boxLeft = (origin.x - tokenWidthPx * 0.5f).roundToInt().coerceIn(4, (widthPx - tokenWidthPx - 4f).roundToInt().coerceAtLeast(4))
        val groundLineY = (origin.y + with(density) { 14.dp.toPx() }).roundToInt()
        val boxTop = (groundLineY - tokenHeightPx).roundToInt().coerceAtLeast(4)

        Box(
            modifier = Modifier
                .offset { IntOffset(boxLeft, boxTop) }
                .size(width = tokenWidthDp, height = tokenHeightDp)
                .clipToBounds()
                .testTag("reksai_void_rush_erupt_actor")
        ) {
            RekSaiLungeTokenCard(
                portraitRes = portraitRes,
                isLeveledUp = isLeveledUp,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = rumbleX
                        translationY = translateY
                        scaleX = popScale
                        scaleY = popScale
                        alpha = actorAlpha
                    }
            )
        }
    } else {
        // Lunging pounce phase from origin to target
        val dashP = ((p - 0.26f) / 0.36f).coerceIn(0f, 1f)
        val leapT = dashP * dashP * (3f - 2f * dashP)
        val pos = if (p <= 0.62f) {
            evalLungeArc(origin, target, leapT, arcLiftPx = arcLiftPx)
        } else {
            // Brief recoil after slam
            val recoilP = ((p - 0.62f) / 0.26f).coerceIn(0f, 1f)
            val dx = (origin.x - target.x)
            val dy = (origin.y - target.y)
            val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
            target + Offset((dx / len) * recoilP * with(density) { 16.dp.toPx() }, (dy / len) * recoilP * with(density) { 16.dp.toPx() })
        }

        val dirAngleDeg = atan2(target.y - origin.y, target.x - origin.x) * (180f / PI.toFloat())
        // Subtle aggressive tilt leaning into the pounce direction
        val tiltZ = when {
            p <= 0.62f -> ((dirAngleDeg + 90f).coerceIn(-24f, 24f)) * (0.4f + 0.6f * sin(leapT * PI.toFloat()))
            else -> 0f
        }
        val lungeScale = when {
            p <= 0.62f -> 1.06f + 0.24f * sin(leapT * PI.toFloat())
            else -> 1.08f - 0.22f * ((p - 0.62f) / 0.26f).coerceIn(0f, 1f)
        }

        val leftPx = (pos.x - tokenWidthPx * 0.5f).roundToInt().coerceIn(4, (widthPx - tokenWidthPx - 4f).roundToInt().coerceAtLeast(4))
        val topPx = (pos.y - tokenHeightPx * 0.5f).roundToInt().coerceIn(4, (heightPx - tokenHeightPx - 4f).roundToInt().coerceAtLeast(4))

        RekSaiLungeTokenCard(
            portraitRes = portraitRes,
            isLeveledUp = isLeveledUp,
            modifier = Modifier
                .offset { IntOffset(leftPx, topPx) }
                .size(width = tokenWidthDp, height = tokenHeightDp)
                .graphicsLayer {
                    scaleX = lungeScale
                    scaleY = lungeScale
                    rotationZ = tiltZ
                    alpha = actorAlpha
                }
                .testTag("reksai_void_rush_lunge_actor")
        )
    }
}

@Composable
private fun RekSaiLungeTokenCard(
    portraitRes: Int,
    isLeveledUp: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isLeveledUp) VoidBrightMagenta else HextechGoldBright
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = BgDeep,
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncDrawableImage(
                resId = portraitRes,
                contentDescription = "Rek'Sai",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.45f, 0.14f)
                        scaleX = 1.62f
                        scaleY = 1.62f
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                VoidCorePurple.copy(alpha = 0.24f),
                                VoidChasmDark.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }
    }
}

// =============================================================================
// PREDICT BURROW SUMMON OVERLAY (Xer'sai Mới Nở emerging from underground)
// =============================================================================

@Immutable
data class PredictBurrowSummonVfxEvent(
    val id: String,
    val unitInstanceId: String,
    val cardId: String = "card_xersai_moi_no",
    val power: Int = 1,
    val health: Int = 1,
    val isEvolvedStrike: Boolean = false
)

@Composable
fun PredictBurrowSummonOverlay(
    events: List<PredictBurrowSummonVfxEvent>,
    rootOrigin: Offset,
    playerBenchBounds: Rect,
    resolveUnitBounds: (String) -> Rect?,
    onUnitRevealed: (String) -> Unit,
    onFinished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("predict_burrow_summon_vfx_overlay")
    ) {
        events.forEach { event ->
            key(event.id) {
                PredictBurrowSummonLayer(
                    event = event,
                    rootOrigin = rootOrigin,
                    playerBenchBounds = playerBenchBounds,
                    resolveUnitBounds = resolveUnitBounds,
                    onUnitRevealed = onUnitRevealed,
                    onFinished = onFinished
                )
            }
        }
    }
}

@Composable
private fun PredictBurrowSummonLayer(
    event: PredictBurrowSummonVfxEvent,
    rootOrigin: Offset,
    playerBenchBounds: Rect,
    resolveUnitBounds: (String) -> Rect?,
    onUnitRevealed: (String) -> Unit,
    onFinished: (String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }
    var revealedCalled by remember(event.id) { mutableStateOf(false) }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1040, easing = LinearEasing)
        )
        if (!revealedCalled) {
            revealedCalled = true
            onUnitRevealed(event.unitInstanceId)
        }
        onFinished(event.id)
    }

    val p = progress.value
    LaunchedEffect(p >= 0.72f) {
        if (p >= 0.72f && !revealedCalled) {
            revealedCalled = true
            onUnitRevealed(event.unitInstanceId)
        }
    }

    val density = LocalDensity.current
    val cardPortrait = remember(event.cardId) { cardPortraitRes(event.cardId) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val unitRootRect = resolveUnitBounds(event.unitInstanceId)?.takeIf { it != Rect.Zero }
        val localSlotRect = if (unitRootRect != null) {
            Rect(
                left = unitRootRect.left - rootOrigin.x,
                top = unitRootRect.top - rootOrigin.y,
                right = unitRootRect.right - rootOrigin.x,
                bottom = unitRootRect.bottom - rootOrigin.y
            )
        } else {
            val fallbackW = with(density) { 64.dp.toPx() }
            val fallbackH = with(density) { 82.dp.toPx() }
            val benchCenter = if (playerBenchBounds != Rect.Zero) {
                playerBenchBounds.center - rootOrigin
            } else {
                Offset(wPx * 0.50f, hPx * 0.77f)
            }
            Rect(
                left = benchCenter.x - fallbackW * 0.5f,
                top = benchCenter.y - fallbackH * 0.5f,
                right = benchCenter.x + fallbackW * 0.5f,
                bottom = benchCenter.y + fallbackH * 0.5f
            )
        }

        val slotW = localSlotRect.width.coerceAtLeast(with(density) { 52.dp.toPx() })
        val slotH = localSlotRect.height.coerceAtLeast(with(density) { 66.dp.toPx() })
        // Show the full Xer'sai card emerging cleanly above the ground plane
        val cardW = (slotW * 1.18f).coerceIn(with(density) { 62.dp.toPx() }, with(density) { 92.dp.toPx() })
        val cardH = (cardW / 0.6875f).coerceAtLeast(slotH * 1.15f)
        val cardWDp = with(density) { cardW.toDp() }
        val cardHDp = with(density) { cardH.toDp() }

        val slotCenterX = localSlotRect.center.x.coerceIn(cardW * 0.55f, (wPx - cardW * 0.55f).coerceAtLeast(cardW * 0.55f))
        val groundY = (localSlotRect.bottom - with(density) { 2.dp.toPx() }).coerceIn(cardH + 12f, hPx - 12f)
        val clipTop = (groundY - cardH * 1.12f).coerceAtLeast(0f)
        val clipHeight = (groundY - clipTop).coerceAtLeast(1f)
        val clipHeightDp = with(density) { clipHeight.toDp() }

        // Phase timings
        val openP = (p / 0.24f).coerceIn(0f, 1f)
        val riseP = ((p - 0.10f) / 0.42f).coerceIn(0f, 1f)
        val settleP = ((p - 0.52f) / 0.24f).coerceIn(0f, 1f)
        val crossfadeOut = if (p > 0.70f) (1f - (p - 0.70f) / 0.26f).coerceIn(0f, 1f) else 1f
        val groundFade = when {
            p < 0.10f -> (p / 0.10f).coerceIn(0f, 1f)
            p > 0.76f -> (1f - (p - 0.76f) / 0.24f).coerceIn(0f, 1f)
            else -> 1f
        }

        // Back-layer Canvas: underground Void-Sand pit & radiating ground cracks behind emerging card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val path = Path()
                    onDrawBehind {
                        drawGroundFissure(
                            center = Offset(slotCenterX, groundY),
                            rx = cardW * (0.48f + 0.26f * openP),
                            ry = 14.dp.toPx() * (0.5f + 0.5f * openP),
                            openP = openP,
                            alpha = groundFade,
                            accent = if (event.isEvolvedStrike) VoidBrightMagenta else EpicViolet,
                            reusablePath = path,
                            crackCount = 8
                        )
                    }
                }
        )

        // Clipped emergence viewport anchored right above the ground crack line
        val easeOutRise = 1f - (1f - riseP).pow(3)
        val overshootY = if (p < 0.52f) {
            -with(density) { 10.dp.toPx() } * sin(riseP * PI.toFloat())
        } else {
            0f
        }
        val emergeBottomOffsetY = (cardH * 1.06f * (1f - easeOutRise)) + overshootY
        val rumbleX = sin(p * 95f) * with(density) { 2.8.dp.toPx() } * (1f - riseP)
        val cardScale = when {
            p < 0.52f -> 0.88f + 0.20f * easeOutRise
            else -> 1.08f - 0.16f * FastOutSlowInEasing.transform(settleP)
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (slotCenterX - cardW * 0.5f).roundToInt(),
                        y = clipTop.roundToInt()
                    )
                }
                .size(width = cardWDp, height = clipHeightDp)
                .clipToBounds()
                .testTag("predict_burrow_card_${event.unitInstanceId}"),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .size(width = cardWDp, height = cardHDp)
                    .graphicsLayer {
                        translationX = rumbleX
                        translationY = emergeBottomOffsetY
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = crossfadeOut
                    },
                shape = RoundedCornerShape(9.dp),
                color = BgDeep,
                border = BorderStroke(
                    width = 1.8.dp,
                    color = if (event.isEvolvedStrike) VoidBrightMagenta else HextechGoldBright
                ),
                shadowElevation = 6.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (cardPortrait != null) {
                        AsyncDrawableImage(
                            resId = cardPortrait,
                            contentDescription = "Xer'sai Mới Nở",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(1.5.dp)
                                .clip(RoundedCornerShape(7.5.dp))
                        )
                    }
                    // Subtle Void-Sand bottom mist gradient while emerging
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        VoidCorePurple.copy(alpha = 0.22f * (1f - settleP))
                                    )
                                )
                            )
                    )
                }
            }
        }

        // Foreground Canvas: sand lip & flying sand clods/void sparks overlapping the emergence seam
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val path = Path()
                    onDrawBehind {
                        // Foreground earth lip arc overlapping card bottom while rising
                        if (p < 0.78f) {
                            val lipAlpha = groundFade * (1f - settleP * 0.85f)
                            val lipRx = cardW * 0.56f
                            val lipRy = 9.dp.toPx()
                            path.reset()
                            path.moveTo(slotCenterX - lipRx, groundY)
                            path.quadraticTo(slotCenterX, groundY + lipRy, slotCenterX + lipRx, groundY)
                            drawPath(
                                path = path,
                                color = ShurimaEarthDark.copy(alpha = 0.90f * lipAlpha),
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawPath(
                                path = path,
                                color = ShurimaSandMid.copy(alpha = 0.82f * lipAlpha),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        // Bursting sand clods & void sparks spraying outward as card breaks surface
                        if (p in 0.08f..0.82f) {
                            val sprayP = ((p - 0.08f) / 0.68f).coerceIn(0f, 1f)
                            val sprayAlpha = (1f - sprayP * 0.85f) * groundFade
                            for (i in 0 until 12) {
                                val side = if (i % 2 == 0) -1f else 1f
                                val spread = (0.28f + (i / 2) * 0.16f) * side
                                val dx = spread * cardW * 0.68f * sprayP
                                val peak = (28.dp.toPx() + (i % 4) * 11.dp.toPx())
                                val dy = -(peak * sin(sprayP * PI.toFloat())) + sprayP * 10.dp.toPx()
                                val pt = Offset(slotCenterX + dx, groundY + dy)
                                drawCircle(
                                    color = if (i % 3 == 0) VoidBrightMagenta.copy(alpha = sprayAlpha) else ShurimaSandLight.copy(alpha = sprayAlpha),
                                    radius = (3.2f - (i % 3) * 0.6f).dp.toPx(),
                                    center = pt
                                )
                            }
                        }

                        // Landing shockwave ring when the card settles onto its slot
                        if (p in 0.50f..0.95f) {
                            val landP = ((p - 0.50f) / 0.45f).coerceIn(0f, 1f)
                            val landAlpha = (1f - landP) * 0.85f
                            val ringR = cardW * (0.38f + 0.46f * landP)
                            drawOval(
                                color = (if (event.isEvolvedStrike) VoidBrightMagenta else ShurimaSandLight).copy(alpha = landAlpha),
                                topLeft = Offset(slotCenterX - ringR, groundY - ringR * 0.34f),
                                size = Size(ringR * 2f, ringR * 0.68f),
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                        }
                    }
                }
        )

        // Crisp floating callout pill ("TIÊN ĐOÁN • TRỒI LÊN" / "TIẾN HÓA • RA ĐÒN")
        val pillAlpha = when {
            p < 0.18f -> 0f
            p < 0.30f -> (p - 0.18f) / 0.12f
            p > 0.76f -> (1f - p) / 0.24f
            else -> 1f
        }.coerceIn(0f, 1f)
        if (pillAlpha > 0.02f) {
            val pillRise = (p - 0.18f).coerceAtLeast(0f) * with(density) { 18.dp.toPx() }
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (slotCenterX - with(density) { 64.dp.toPx() }).roundToInt().coerceIn(8, (wPx - with(density) { 136.dp.toPx() }).roundToInt().coerceAtLeast(8)),
                            y = (clipTop - with(density) { 18.dp.toPx() } - pillRise).roundToInt().coerceAtLeast(8)
                        )
                    }
                    .graphicsLayer { alpha = pillAlpha }
                    .testTag("predict_burrow_callout_${event.unitInstanceId}"),
                shape = RoundedCornerShape(9.dp),
                color = Color(0xEB1B0B2E),
                border = BorderStroke(
                    1.2.dp,
                    if (event.isEvolvedStrike) VoidBrightMagenta else HextechGoldBright
                ),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (event.isEvolvedStrike) "TIÊN ĐOÁN • XER'SAI RA ĐÒN" else "TIÊN ĐOÁN • XER'SAI TRỒI LÊN",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp,
                        color = ParchmentWhite
                    )
                }
            }
        }
    }
}
