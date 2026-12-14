package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CombatStrikeEntry
import com.example.engine.CombatStrikeType
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonNexus
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.LegendaryAmber
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class CombatStrikeVfxEvent(
    val id: String,
    val entry: CombatStrikeEntry,
    val attackerNorm: Offset,
    val targetNorm: Offset,
    val enemyNexusNorm: Offset
)

@Composable
fun CombatStrikeEffectOverlay(
    events: List<CombatStrikeVfxEvent>,
    onFinished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("combat_strike_vfx_overlay")
    ) {
        events.takeLast(8).forEach { ev ->
            key(ev.id) {
                CombatStrikeVfxLayer(
                    event = ev,
                    onFinished = onFinished
                )
            }
        }
    }
}

@Composable
private fun CombatStrikeVfxLayer(
    event: CombatStrikeVfxEvent,
    onFinished: (String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }
    val entry = event.entry
    val hasExtendedBeat = entry.isDoubleAttack || entry.nexusOverflowDamage > 0 || entry.impactDamage > 0
    val durationMs = when {
        hasExtendedBeat -> 1080 + (entry.laneIndex.coerceAtMost(5) * 65)
        entry.strikeType == CombatStrikeType.NON_COMBAT_STRIKE -> 860
        else -> 940 + (entry.laneIndex.coerceAtMost(5) * 65)
    }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
        onFinished(event.id)
    }

    val primaryColor = when {
        entry.isFirstStrike -> ArcaneCyan
        entry.isOverwhelm -> LegendaryAmber
        entry.attackerIsPlayer -> HextechGoldBright
        else -> CrimsonNexus
    }
    val retaliationColor = if (entry.attackerIsPlayer) CrimsonNexus else EmeraldHeal

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val atkPt = Offset(
            x = (event.attackerNorm.x * w).coerceIn(w * 0.06f, w * 0.94f),
            y = (event.attackerNorm.y * h).coerceIn(h * 0.08f, h * 0.92f)
        )
        val tgtPt = Offset(
            x = (event.targetNorm.x * w).coerceIn(w * 0.06f, w * 0.94f),
            y = (event.targetNorm.y * h).coerceIn(h * 0.08f, h * 0.92f)
        )
        val nexusPt = Offset(
            x = (event.enemyNexusNorm.x * w).coerceIn(w * 0.05f, w * 0.95f),
            y = (event.enemyNexusNorm.y * h).coerceIn(h * 0.08f, h * 0.92f)
        )
        val laneDelayFrac = (entry.laneIndex.coerceAtMost(5) * 0.045f).coerceIn(0f, 0.22f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val reusablePath = Path()
                    onDrawBehind {
                        if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                        val rawP = progress.value
                        val p = ((rawP - laneDelayFrac) / (1f - laneDelayFrac)).coerceIn(0f, 1f)
                        if (p <= 0.002f) return@onDrawBehind

                        val fadeAlpha = when {
                            p < 0.10f -> (p / 0.10f)
                            p > 0.78f -> ((1f - p) / 0.22f)
                            else -> 1f
                        }.coerceIn(0f, 1f)

                        when (entry.strikeType) {
                            CombatStrikeType.CLASH_EXCHANGE -> {
                                val clashPt = Offset(
                                    x = (atkPt.x + tgtPt.x) * 0.5f,
                                    y = (atkPt.y + tgtPt.y) * 0.5f
                                )
                                val lunge1P = (p / 0.34f).coerceIn(0f, 1f)
                                val impact1P = ((p - 0.22f) / 0.54f).coerceIn(0f, 1f)

                                // Attacker lunge arc to blocker
                                drawStrikeTrajectory(
                                    p = lunge1P,
                                    alpha = fadeAlpha * (1f - impact1P * 0.75f),
                                    origin = atkPt,
                                    target = tgtPt,
                                    accent = primaryColor,
                                    curveSign = if (entry.attackerIsPlayer) 1f else -1f,
                                    reusablePath = reusablePath
                                )

                                // Clash burst & slash at impact
                                if (impact1P > 0f) {
                                    drawClashSparkBurst(
                                        p = impact1P,
                                        alpha = fadeAlpha,
                                        center = clashPt,
                                        accent = primaryColor,
                                        reusablePath = reusablePath
                                    )
                                    drawDiagonalSlashArc(
                                        p = impact1P,
                                        alpha = fadeAlpha,
                                        target = tgtPt,
                                        accent = primaryColor,
                                        flip = false,
                                        reusablePath = reusablePath
                                    )
                                }

                                // Double Attack second crescent strike
                                if (entry.isDoubleAttack) {
                                    val secondP = ((p - 0.36f) / 0.44f).coerceIn(0f, 1f)
                                    if (secondP > 0f) {
                                        drawDiagonalSlashArc(
                                            p = secondP,
                                            alpha = fadeAlpha,
                                            target = tgtPt,
                                            accent = HextechGoldBright,
                                            flip = true,
                                            reusablePath = reusablePath
                                        )
                                    }
                                }

                                // Blocker retaliation strike (simultaneous or after First Strike)
                                if (entry.blockerDamage > 0) {
                                    val blkDelay = if (entry.isFirstStrike) 0.32f else 0.08f
                                    val blkLungeP = ((p - blkDelay) / 0.34f).coerceIn(0f, 1f)
                                    val blkImpactP = ((p - (blkDelay + 0.16f)) / 0.50f).coerceIn(0f, 1f)
                                    if (blkLungeP > 0f) {
                                        drawStrikeTrajectory(
                                            p = blkLungeP,
                                            alpha = fadeAlpha * (1f - blkImpactP * 0.72f),
                                            origin = tgtPt,
                                            target = atkPt,
                                            accent = retaliationColor,
                                            curveSign = if (entry.attackerIsPlayer) -1f else 1f,
                                            reusablePath = reusablePath
                                        )
                                    }
                                    if (blkImpactP > 0f) {
                                        drawDiagonalSlashArc(
                                            p = blkImpactP,
                                            alpha = fadeAlpha,
                                            target = atkPt,
                                            accent = retaliationColor,
                                            flip = true,
                                            reusablePath = reusablePath
                                        )
                                    }
                                }

                                // Barrier hexagonal deflection flashes
                                if (entry.blockerHitBarrier && impact1P > 0f) {
                                    drawBarrierHexFlash(impact1P, fadeAlpha, tgtPt, reusablePath)
                                }
                                if (entry.attackerHitBarrier && impact1P > 0f) {
                                    drawBarrierHexFlash(impact1P, fadeAlpha, atkPt, reusablePath)
                                }

                                // Slain unit shatter rays
                                if (entry.attackerKilledTarget && impact1P > 0.15f) {
                                    drawKillShatter(
                                        p = ((impact1P - 0.15f) / 0.85f).coerceIn(0f, 1f),
                                        alpha = fadeAlpha,
                                        center = tgtPt,
                                        accent = primaryColor
                                    )
                                }
                                if (entry.blockerKilledAttacker && impact1P > 0.22f) {
                                    drawKillShatter(
                                        p = ((impact1P - 0.22f) / 0.78f).coerceIn(0f, 1f),
                                        alpha = fadeAlpha,
                                        center = atkPt,
                                        accent = retaliationColor
                                    )
                                }

                                // Overwhelm / Impact shock-beam blasting from defeated blocker into Nexus
                                val overflowTotal = entry.nexusOverflowDamage + entry.impactDamage
                                if (overflowTotal > 0) {
                                    val overP = ((p - 0.34f) / 0.54f).coerceIn(0f, 1f)
                                    if (overP > 0f) {
                                        drawStrikeTrajectory(
                                            p = (overP / 0.55f).coerceIn(0f, 1f),
                                            alpha = fadeAlpha,
                                            origin = tgtPt,
                                            target = nexusPt,
                                            accent = LegendaryAmber,
                                            curveSign = 0.6f,
                                            reusablePath = reusablePath
                                        )
                                        if (overP > 0.42f) {
                                            drawClashSparkBurst(
                                                p = ((overP - 0.42f) / 0.58f).coerceIn(0f, 1f),
                                                alpha = fadeAlpha,
                                                center = nexusPt,
                                                accent = LegendaryAmber,
                                                reusablePath = reusablePath
                                            )
                                        }
                                    }
                                }
                            }

                            CombatStrikeType.UNBLOCKED_NEXUS,
                            CombatStrikeType.OVERWHELM_NEXUS -> {
                                val travelP = (p / 0.44f).coerceIn(0f, 1f)
                                val hitP = ((p - 0.30f) / 0.64f).coerceIn(0f, 1f)
                                drawStrikeTrajectory(
                                    p = travelP,
                                    alpha = fadeAlpha * (1f - hitP * 0.72f),
                                    origin = atkPt,
                                    target = tgtPt,
                                    accent = primaryColor,
                                    curveSign = if (entry.attackerIsPlayer) 1f else -1f,
                                    reusablePath = reusablePath
                                )
                                if (hitP > 0f) {
                                    drawClashSparkBurst(
                                        p = hitP,
                                        alpha = fadeAlpha,
                                        center = tgtPt,
                                        accent = primaryColor,
                                        reusablePath = reusablePath
                                    )
                                    drawDiagonalSlashArc(
                                        p = hitP,
                                        alpha = fadeAlpha,
                                        target = tgtPt,
                                        accent = primaryColor,
                                        flip = false,
                                        reusablePath = reusablePath
                                    )
                                }
                                if (entry.isDoubleAttack) {
                                    val secondHitP = ((p - 0.46f) / 0.50f).coerceIn(0f, 1f)
                                    if (secondHitP > 0f) {
                                        drawDiagonalSlashArc(
                                            p = secondHitP,
                                            alpha = fadeAlpha,
                                            target = tgtPt,
                                            accent = HextechGoldBright,
                                            flip = true,
                                            reusablePath = reusablePath
                                        )
                                    }
                                }
                            }

                            CombatStrikeType.NON_COMBAT_STRIKE -> {
                                val travelP = (p / 0.38f).coerceIn(0f, 1f)
                                val hitP = ((p - 0.24f) / 0.66f).coerceIn(0f, 1f)
                                drawStrikeTrajectory(
                                    p = travelP,
                                    alpha = fadeAlpha * (1f - hitP * 0.72f),
                                    origin = atkPt,
                                    target = tgtPt,
                                    accent = HextechGoldBright,
                                    curveSign = 0.8f,
                                    reusablePath = reusablePath
                                )
                                if (hitP > 0f) {
                                    drawDiagonalSlashArc(
                                        p = hitP,
                                        alpha = fadeAlpha,
                                        target = tgtPt,
                                        accent = HextechGoldBright,
                                        flip = false,
                                        reusablePath = reusablePath
                                    )
                                    drawClashSparkBurst(
                                        p = hitP,
                                        alpha = fadeAlpha,
                                        center = tgtPt,
                                        accent = HextechGoldBright,
                                        reusablePath = reusablePath
                                    )
                                    if (entry.blockerHitBarrier) {
                                        drawBarrierHexFlash(hitP, fadeAlpha, tgtPt, reusablePath)
                                    }
                                    if (entry.attackerKilledTarget && hitP > 0.18f) {
                                        drawKillShatter(
                                            p = ((hitP - 0.18f) / 0.82f).coerceIn(0f, 1f),
                                            alpha = fadeAlpha,
                                            center = tgtPt,
                                            accent = HextechGoldBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        )

        // Floating damage / keyword callout pills synced with impact beat
        val rawP = progress.value
        val p = ((rawP - laneDelayFrac) / (1f - laneDelayFrac)).coerceIn(0f, 1f)
        val badgeAlpha = when {
            p < 0.24f -> 0f
            p < 0.36f -> (p - 0.24f) / 0.12f
            p > 0.80f -> (1f - p) / 0.20f
            else -> 1f
        }.coerceIn(0f, 1f)

        if (badgeAlpha > 0.02f) {
            val floatRise = ((p - 0.24f).coerceAtLeast(0f)) * 28f
            // Target unit or Nexus damage pill
            val targetBadgeText = when {
                entry.blockerHitBarrier -> "KHIÊN CHẮN"
                entry.strikeType == CombatStrikeType.UNBLOCKED_NEXUS || entry.strikeType == CombatStrikeType.OVERWHELM_NEXUS ->
                    "-${entry.attackerDamage + entry.impactDamage}"
                entry.attackerDamage > 0 -> "-${entry.attackerDamage}"
                else -> null
            }
            if (targetBadgeText != null) {
                val badgeBg = when {
                    entry.blockerHitBarrier -> Color(0xEB78350F)
                    entry.isFirstStrike -> Color(0xEB0E4A68)
                    else -> Color(0xEB881337)
                }
                val badgeBorder = when {
                    entry.blockerHitBarrier -> HextechGoldBright
                    entry.isFirstStrike -> ArcaneCyan
                    else -> Color(0xFFFDA4AF)
                }
                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (tgtPt.x - 36f).roundToInt().coerceIn(8, (w - 86f).roundToInt().coerceAtLeast(8)),
                                y = (tgtPt.y - 34f - floatRise).roundToInt().coerceAtLeast(10)
                            )
                        }
                        .graphicsLayer { alpha = badgeAlpha },
                    shape = RoundedCornerShape(9.dp),
                    color = badgeBg,
                    border = BorderStroke(1.3.dp, badgeBorder),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                entry.blockerHitBarrier -> Icons.Default.Shield
                                entry.isFirstStrike -> Icons.Default.Bolt
                                else -> Icons.Default.SportsKabaddi
                            },
                            contentDescription = null,
                            tint = badgeBorder,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = targetBadgeText,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // Blocker retaliation damage pill on attacker
            if (entry.strikeType == CombatStrikeType.CLASH_EXCHANGE && (entry.blockerDamage > 0 || entry.attackerHitBarrier)) {
                val retText = if (entry.attackerHitBarrier) "KHIÊN" else "-${entry.blockerDamage}"
                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (atkPt.x - 28f).roundToInt().coerceIn(8, (w - 72f).roundToInt().coerceAtLeast(8)),
                                y = (atkPt.y - 26f - floatRise).roundToInt().coerceAtLeast(10)
                            )
                        }
                        .graphicsLayer { alpha = badgeAlpha },
                    shape = RoundedCornerShape(8.dp),
                    color = if (entry.attackerHitBarrier) Color(0xEB78350F) else Color(0xEB7F1D1D),
                    border = BorderStroke(1.1.dp, if (entry.attackerHitBarrier) HextechGoldBright else Color(0xFFFCA5A5))
                ) {
                    Text(
                        text = retText,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                    )
                }
            }

            // Overwhelm / Impact overflow badge on Nexus
            val overflowTotal = entry.nexusOverflowDamage + entry.impactDamage
            if (entry.strikeType == CombatStrikeType.CLASH_EXCHANGE && overflowTotal > 0 && p >= 0.45f) {
                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (nexusPt.x - 36f).roundToInt().coerceIn(8, (w - 86f).roundToInt().coerceAtLeast(8)),
                                y = (nexusPt.y - 38f - (p - 0.45f) * 26f).roundToInt().coerceAtLeast(10)
                            )
                        }
                        .graphicsLayer { alpha = badgeAlpha },
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xEB9A3412),
                    border = BorderStroke(1.3.dp, HextechGoldBright),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "ÁP ĐẢO -$overflowTotal",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStrikeTrajectory(
    p: Float,
    alpha: Float,
    origin: Offset,
    target: Offset,
    accent: Color,
    curveSign: Float,
    reusablePath: Path
) {
    if (p <= 0.01f || alpha <= 0.01f) return
    val dx = target.x - origin.x
    val dy = target.y - origin.y
    val perp = Offset(-dy, dx)
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val ctrl = Offset(
        x = (origin.x + target.x) * 0.5f + (perp.x / len) * 22.dp.toPx() * curveSign,
        y = (origin.y + target.y) * 0.5f + (perp.y / len) * 22.dp.toPx() * curveSign
    )

    fun eval(t: Float): Offset {
        val inv = 1f - t
        return Offset(
            x = inv * inv * origin.x + 2f * inv * t * ctrl.x + t * t * target.x,
            y = inv * inv * origin.y + 2f * inv * t * ctrl.y + t * t * target.y
        )
    }

    val head = eval(p)
    val tail = eval((p - 0.42f).coerceIn(0f, 1f))
    val mid = eval(((p - 0.42f).coerceIn(0f, 1f) + p) * 0.5f)

    reusablePath.reset()
    reusablePath.moveTo(tail.x, tail.y)
    reusablePath.quadraticTo(mid.x, mid.y, head.x, head.y)

    drawPath(
        path = reusablePath,
        color = accent.copy(alpha = 0.28f * alpha),
        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = reusablePath,
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = 0.92f * alpha), Color.White.copy(alpha = alpha)),
            start = tail,
            end = head
        ),
        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
    )
    drawCircle(
        color = accent.copy(alpha = 0.50f * alpha),
        radius = 8.dp.toPx(),
        center = head
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha),
        radius = 3.8.dp.toPx(),
        center = head
    )
}

private fun DrawScope.drawDiagonalSlashArc(
    p: Float,
    alpha: Float,
    target: Offset,
    accent: Color,
    flip: Boolean,
    reusablePath: Path
) {
    val slashP = (p / 0.68f).coerceIn(0f, 1f)
    val slashAlpha = alpha * (1f - (p * 0.62f)).coerceIn(0f, 1f)
    if (slashAlpha <= 0.02f) return
    val halfSpan = 26.dp.toPx() * (0.55f + 0.55f * slashP)
    val dir = if (flip) -1f else 1f
    val start = Offset(target.x - halfSpan * dir, target.y - halfSpan * 0.72f)
    val end = Offset(target.x + halfSpan * dir, target.y + halfSpan * 0.72f)
    val ctrl = Offset(target.x + 8.dp.toPx() * dir, target.y - 10.dp.toPx())

    reusablePath.reset()
    reusablePath.moveTo(start.x, start.y)
    reusablePath.quadraticTo(ctrl.x, ctrl.y, end.x, end.y)

    drawPath(
        path = reusablePath,
        color = accent.copy(alpha = 0.36f * slashAlpha),
        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
    )
    drawPath(
        path = reusablePath,
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, accent.copy(alpha = 0.95f * slashAlpha), Color.White.copy(alpha = slashAlpha), Color.Transparent),
            start = start,
            end = end
        ),
        style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawClashSparkBurst(
    p: Float,
    alpha: Float,
    center: Offset,
    accent: Color,
    reusablePath: Path
) {
    val burstAlpha = alpha * (1f - p * 0.55f)
    val ringR = size.minDimension * (0.025f + 0.095f * p)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.48f * burstAlpha), accent.copy(alpha = 0.28f * burstAlpha), Color.Transparent),
            center = center,
            radius = ringR * 1.4f
        ),
        radius = ringR * 1.4f,
        center = center
    )
    drawCircle(
        color = accent.copy(alpha = 0.88f * burstAlpha),
        radius = ringR,
        center = center,
        style = Stroke(width = 2.6.dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.76f * burstAlpha),
        radius = ringR * 0.56f,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )

    // Crisp 4-point star glint at clash center
    val starLen = ringR * 1.15f
    reusablePath.reset()
    for (i in 0 until 4) {
        val a = (i * 90f + 45f * p) * (PI.toFloat() / 180f)
        val tip = Offset(center.x + cos(a) * starLen, center.y + sin(a) * starLen)
        val sideA = a + PI.toFloat() * 0.5f
        val side1 = Offset(center.x + cos(sideA) * (starLen * 0.16f), center.y + sin(sideA) * (starLen * 0.16f))
        val side2 = Offset(center.x - cos(sideA) * (starLen * 0.16f), center.y - sin(sideA) * (starLen * 0.16f))
        reusablePath.moveTo(side1.x, side1.y)
        reusablePath.lineTo(tip.x, tip.y)
        reusablePath.lineTo(side2.x, side2.y)
    }
    reusablePath.close()
    drawPath(path = reusablePath, color = Color.White.copy(alpha = 0.85f * burstAlpha))

    // Directional sparks
    for (i in 0 until 8) {
        val ang = (i * 45f + p * 22f) * (PI.toFloat() / 180f)
        val inner = ringR * 0.55f
        val outer = ringR * 1.28f
        drawLine(
            color = if (i % 2 == 0) HextechGoldBright.copy(alpha = 0.90f * burstAlpha) else accent.copy(alpha = 0.85f * burstAlpha),
            start = Offset(center.x + cos(ang) * inner, center.y + sin(ang) * inner),
            end = Offset(center.x + cos(ang) * outer, center.y + sin(ang) * outer),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBarrierHexFlash(
    p: Float,
    alpha: Float,
    center: Offset,
    reusablePath: Path
) {
    val hexR = size.minDimension * (0.04f + 0.075f * p)
    val hexAlpha = alpha * (1f - p * 0.45f)
    reusablePath.reset()
    for (i in 0 until 6) {
        val a = (i * 60f - 30f) * (PI.toFloat() / 180f)
        val pt = Offset(center.x + cos(a) * hexR, center.y + sin(a) * hexR)
        if (i == 0) reusablePath.moveTo(pt.x, pt.y) else reusablePath.lineTo(pt.x, pt.y)
    }
    reusablePath.close()
    drawPath(path = reusablePath, color = HextechGoldBright.copy(alpha = 0.22f * hexAlpha))
    drawPath(
        path = reusablePath,
        color = HextechGoldBright.copy(alpha = 0.95f * hexAlpha),
        style = Stroke(width = 2.6.dp.toPx())
    )
}

private fun DrawScope.drawKillShatter(
    p: Float,
    alpha: Float,
    center: Offset,
    accent: Color
) {
    val shatterAlpha = alpha * (1f - p * 0.6f)
    val dist = size.minDimension * (0.02f + 0.085f * p)
    for (i in 0 until 6) {
        val a = (i * 60f + 18f) * (PI.toFloat() / 180f)
        val dir = Offset(cos(a), sin(a))
        val p1 = center + dir * (dist * 0.35f)
        val p2 = center + dir * dist
        drawLine(
            color = if (i % 2 == 0) CrimsonNexus.copy(alpha = 0.92f * shatterAlpha) else accent.copy(alpha = 0.88f * shatterAlpha),
            start = p1,
            end = p2,
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = HextechGoldBright.copy(alpha = shatterAlpha),
            radius = 2.2.dp.toPx(),
            center = p2
        )
    }
}
