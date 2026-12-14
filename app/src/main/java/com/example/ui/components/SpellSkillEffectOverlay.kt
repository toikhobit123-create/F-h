package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.UnitOnBoard
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.BgDeep
import com.example.ui.theme.CrimsonNexus
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.EpicViolet
import com.example.ui.theme.HextechGold
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LegendaryAmber
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class SpellSkillVfxEvent(
    val id: String,
    val card: CardTemplate,
    val sourceIsPlayer: Boolean,
    val targetCenterNorm: Offset? = null,
    val extraTargetNorms: List<Offset> = emptyList(),
    val isSkill: Boolean = card.spellSpeed == SpellSpeed.SKILL,
    val casterCenterNorm: Offset? = null,
    val casterUnitId: String? = null,
    val casterIsLeveledUp: Boolean = false,
    val allyDrainOriginNorms: List<Offset> = emptyList(),
    val allyTargetNames: List<String> = emptyList(),
    val allyDrainAmount: Int = 0,
    val receiverNexusNorm: Offset? = null,
    val repeatCount: Int = 1,
    val targetResultLabel: String? = null
)

private enum class SpellVisualStyle {
    BLIZZARD_AOE,
    FROST_TARGET,
    ARCANE_PROJECTILE,
    CRIMSON_SIPHON,
    TEMPEST_LIGHTNING,
    SHADOW_IONIA,
    SHIELD_GOLDEN_BUFF,
    ABYSSAL_CAPTURE,
    VOID_RUSH_LUNGE,
    SEISMIC_COSMIC
}

private fun visualStyleFor(card: CardTemplate): SpellVisualStyle = when {
    card.id == "skill_glacial_storm" ||
        card.id == "card_wings_of_cryophoenix" ||
        card.id == "card_crystal_stormbird" ||
        card.effectType == CardEffectType.GLACIAL_STORM_SKILL ||
        card.effectType == CardEffectType.WINGS_OF_CRYOPHOENIX ||
        card.effectType == CardEffectType.ICE_SHARD_DAMAGE -> SpellVisualStyle.BLIZZARD_AOE

    card.id == "card_icevale_archer" ||
        card.effectType == CardEffectType.FROSTBITE_TARGET ||
        card.effectType == CardEffectType.FROSTBITE_TWO ||
        card.effectType == CardEffectType.SUCCUMB_TO_THE_COLD ||
        card.effectType == CardEffectType.BURIED_IN_ICE ||
        card.effectType == CardEffectType.ENTOMB_UNIT ||
        card.effectType == CardEffectType.ANIVIA_CHAMPION_SPELL -> SpellVisualStyle.FROST_TARGET

    card.effectType == CardEffectType.VLADIMIR_ATTACK_SKILL -> SpellVisualStyle.CRIMSON_SIPHON

    card.id == "card_flame_eyed_caprine" ||
        card.effectType == CardEffectType.DEAL_DAMAGE_ANY ||
        card.effectType == CardEffectType.FINAL_SPARK_DAMAGE ||
        card.effectType == CardEffectType.DEAL_DAMAGE_NEXUS ||
        card.effectType == CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS ||
        card.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
        card.effectType == CardEffectType.NO_MAU_TRA_MAU ||
        card.effectType == CardEffectType.KE_DU_CUOC_VUI ||
        card.effectType == CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL ||
        card.effectType == CardEffectType.HUYET_THUAT_CHOICE ||
        card.effectType == CardEffectType.THUONG_VU_HUYET_SAC ||
        card.effectType == CardEffectType.HO_MAU ||
        card.effectType == CardEffectType.THUY_TRIEU_MAU ||
        card.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL ||
        card.effectType == CardEffectType.CANNON_BARRAGE_SKILL ||
        card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_1 ||
        card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_2 ||
        card.effectType == CardEffectType.XIN_ZHAO_SKILL_4STAR ||
        card.effectType == CardEffectType.MAU_TRONG_NUOC -> SpellVisualStyle.ARCANE_PROJECTILE

    card.id == "card_nghe_nhan" ||
        card.effectType == CardEffectType.RECALL_OR_STUN ||
        card.effectType == CardEffectType.ZED_SHADOWSHIFT ||
        card.effectType == CardEffectType.DEATH_MARK_TRANSFER ||
        card.effectType == CardEffectType.DAWN_AND_DUSK -> SpellVisualStyle.SHADOW_IONIA

    card.effectType == CardEffectType.STUN_TARGET ||
        card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_3 -> SpellVisualStyle.TEMPEST_LIGHTNING

    card.effectType == CardEffectType.ACQUIRED_TASTE_CAPTURE ||
        card.effectType == CardEffectType.BAYOU_BRUNCH_CAPTURE -> SpellVisualStyle.ABYSSAL_CAPTURE

    card.id == "card_tiana_crownguard" ||
        card.effectType == CardEffectType.GIVE_BARRIER_AND_DRAW ||
        card.effectType == CardEffectType.LUX_CHAMPION_SPELL ||
        card.effectType == CardEffectType.FOR_DEMACIA_BUFF ||
        card.effectType == CardEffectType.RALLY_AND_SHIELD ||
        card.effectType == CardEffectType.RALLY ||
        card.effectType == CardEffectType.FREE_ATTACK ||
        card.effectType == CardEffectType.SINGLE_COMBAT_STRIKE ||
        card.effectType == CardEffectType.MORDEKAISER_DEATH_REALM ||
        card.effectType == CardEffectType.GRANT_DEATHLESS_ALLY ||
        card.effectType == CardEffectType.GHOST_ELUSIVE ||
        card.effectType == CardEffectType.REDOUBLED_VALOR ||
        card.effectType == CardEffectType.PLANT_CHIMES -> SpellVisualStyle.SHIELD_GOLDEN_BUFF

    card.id == "card_toc_hanh_hu_khong" ||
        card.effectType == CardEffectType.TOC_HANH_HU_KHONG -> SpellVisualStyle.VOID_RUSH_LUNGE

    card.id == "card_may_sao_chep" ||
        card.effectType == CardEffectType.EXACT_COPY_ALLY -> SpellVisualStyle.SEISMIC_COSMIC

    else -> SpellVisualStyle.SEISMIC_COSMIC
}

private fun accentColorFor(card: CardTemplate, style: SpellVisualStyle, sourceIsPlayer: Boolean): Color = when (style) {
    SpellVisualStyle.BLIZZARD_AOE,
    SpellVisualStyle.FROST_TARGET -> ArcaneCyan
    SpellVisualStyle.CRIMSON_SIPHON -> CrimsonNexus
    SpellVisualStyle.ARCANE_PROJECTILE -> when {
        card.id == "card_final_spark" ||
            card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_1 ||
            card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_2 ||
            card.effectType == CardEffectType.XIN_ZHAO_SKILL_4STAR -> HextechGoldBright
        card.id == "card_super_mega_rocket" || card.id == "card_flame_eyed_caprine" || card.id == "skill_cannon_barrage" -> LegendaryAmber
        card.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
            card.effectType == CardEffectType.NO_MAU_TRA_MAU ||
            card.effectType == CardEffectType.KE_DU_CUOC_VUI ||
            card.effectType == CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL ||
            card.effectType == CardEffectType.HUYET_THUAT_CHOICE ||
            card.effectType == CardEffectType.THUONG_VU_HUYET_SAC ||
            card.effectType == CardEffectType.HO_MAU ||
            card.effectType == CardEffectType.THUY_TRIEU_MAU ||
            card.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL ||
            card.effectType == CardEffectType.MAU_TRONG_NUOC -> CrimsonNexus
        !sourceIsPlayer -> CrimsonNexus
        else -> Color(0xFF38BDF8)
    }
    SpellVisualStyle.TEMPEST_LIGHTNING -> Color(0xFF5EEAD4)
    SpellVisualStyle.SHADOW_IONIA -> if (card.id == "card_nghe_nhan") Color(0xFF34D399) else Color(0xFFF43F5E)
    SpellVisualStyle.SHIELD_GOLDEN_BUFF -> HextechGoldBright
    SpellVisualStyle.ABYSSAL_CAPTURE -> Color(0xFF14B8A6)
    SpellVisualStyle.VOID_RUSH_LUNGE -> Color(0xFFE879F9)
    SpellVisualStyle.SEISMIC_COSMIC -> if (card.effectType == CardEffectType.DRAIN || card.effectType == CardEffectType.VILE_FEAST) EmeraldHeal else EpicViolet
}

@Composable
fun SpellSkillEffectOverlay(
    events: List<SpellSkillVfxEvent>,
    topBannerOffset: Dp,
    onFinished: (String) -> Unit,
    modifier: Modifier = Modifier,
    resolveUnitNorm: (String) -> Offset? = { null }
) {
    if (events.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("spell_skill_vfx_overlay")
    ) {
        events.takeLast(4).forEachIndexed { index, event ->
            key(event.id) {
                SpellSkillVfxLayer(
                    event = event,
                    topBannerOffset = topBannerOffset + (index * 36).dp,
                    resolveUnitNorm = resolveUnitNorm,
                    onFinished = onFinished
                )
            }
        }
    }
}

private fun computeFadeAlpha(p: Float): Float = when {
    p < 0.10f -> (0.22f + (p / 0.10f) * 0.78f).coerceIn(0f, 1f)
    p > 0.78f -> ((1f - p) / 0.22f).coerceIn(0f, 1f)
    else -> 1f
}

@Composable
private fun SpellSkillVfxLayer(
    event: SpellSkillVfxEvent,
    topBannerOffset: Dp,
    resolveUnitNorm: (String) -> Offset?,
    onFinished: (String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }
    val bannerScale = remember(event.id) { Animatable(0.82f) }

    val style = remember(event.card.id, event.card.effectType) { visualStyleFor(event.card) }
    val shotCount = event.repeatCount.coerceIn(1, 6)
    val durationMs = when {
        style == SpellVisualStyle.CRIMSON_SIPHON -> 1520
        style == SpellVisualStyle.VOID_RUSH_LUNGE -> 1240
        shotCount > 1 -> 980 + (shotCount - 1) * 160
        else -> 980
    }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing)
        )
        onFinished(event.id)
    }
    LaunchedEffect(event.id) {
        bannerScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    val accent = remember(event.card.id, style, event.sourceIsPlayer) {
        accentColorFor(event.card, style, event.sourceIsPlayer)
    }
    val isFullBoardBlizzard = remember(event.card.id) {
        event.card.id == "card_wings_of_cryophoenix" || event.card.id == "card_crystal_stormbird"
    }
    val isClash = event.card.effectType == CardEffectType.SINGLE_COMBAT_STRIKE ||
        event.card.effectType == CardEffectType.MORDEKAISER_DEATH_REALM
    val isCannonBarrage = event.card.effectType == CardEffectType.CANNON_BARRAGE_SKILL
    val isAllyTargeted = event.card.targeting.targetSide == TargetSide.ALLY

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val defaultTargetNorm = if (isAllyTargeted) {
            if (event.sourceIsPlayer) Offset(0.50f, 0.76f) else Offset(0.50f, 0.24f)
        } else {
            if (event.sourceIsPlayer) Offset(0.52f, 0.24f) else Offset(0.52f, 0.76f)
        }
        val resolvedTargetNorms = buildList {
            val primary = event.targetCenterNorm ?: defaultTargetNorm
            add(Offset(primary.x.coerceIn(0.10f, 0.90f), primary.y.coerceIn(0.10f, 0.90f)))
            event.extraTargetNorms.forEach { norm ->
                add(Offset(norm.x.coerceIn(0.10f, 0.90f), norm.y.coerceIn(0.10f, 0.90f)))
            }
        }
        val resolvedCasterNorm = event.casterUnitId?.let { resolveUnitNorm(it) } ?: event.casterCenterNorm
        // 1. Full-board elemental / arcane Canvas animation (drawWithCache avoids per-frame allocations)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val reusablePath = Path()
                    val w = size.width
                    val h = size.height
                    val minX = w * 0.10f
                    val maxX = w * 0.90f
                    val minY = h * 0.10f
                    val maxY = h * 0.90f
                    val targetPt = Offset(
                        x = (resolvedTargetNorms[0].x * w).coerceIn(minX, maxX),
                        y = (resolvedTargetNorms[0].y * h).coerceIn(minY, maxY)
                    )
                    val allTargets = ArrayList<Offset>(resolvedTargetNorms.size).apply {
                        resolvedTargetNorms.forEach { norm ->
                            add(
                                Offset(
                                    x = (norm.x * w).coerceIn(minX, maxX),
                                    y = (norm.y * h).coerceIn(minY, maxY)
                                )
                            )
                        }
                    }
                    val originPt = resolvedCasterNorm?.let { norm ->
                        Offset(
                            x = (norm.x * w).coerceIn(w * 0.12f, w * 0.88f),
                            y = (norm.y * h).coerceIn(h * 0.16f, h * 0.84f)
                        )
                    } ?: if (event.card.spellSpeed == SpellSpeed.FAST ||
                        event.card.spellSpeed == SpellSpeed.SLOW ||
                        event.isSkill
                    ) {
                        Offset(w * 0.50f, h * 0.49f)
                    } else {
                        Offset(
                            x = w * 0.50f,
                            y = if (event.sourceIsPlayer) h * 0.84f else h * 0.16f
                        )
                    }

                    onDrawBehind {
                        if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                        val p = progress.value
                        val fadeAlpha = computeFadeAlpha(p)

                        when (style) {
                            SpellVisualStyle.BLIZZARD_AOE -> drawBlizzardAoeVfx(
                                p = p,
                                alpha = fadeAlpha,
                                accent = accent,
                                targetEnemyHalf = event.sourceIsPlayer,
                                fullBoard = isFullBoardBlizzard,
                                reusablePath = reusablePath
                            )
                            SpellVisualStyle.FROST_TARGET -> {
                                for (idx in allTargets.indices) {
                                    drawFrostTargetVfx(
                                        p = p,
                                        alpha = fadeAlpha,
                                        target = allTargets[idx],
                                        accent = accent,
                                        reusablePath = reusablePath
                                    )
                                }
                            }
                            SpellVisualStyle.ARCANE_PROJECTILE -> {
                                if (shotCount > 1 && allTargets.size == 1) {
                                    val baseTarget = allTargets[0]
                                    val staggerWindow = 0.42f / (shotCount - 1).coerceAtLeast(1)
                                    val burstSpan = 0.58f
                                    val fanPx = 22.dp.toPx()
                                    for (s in 0 until shotCount) {
                                        val startP = s * staggerWindow
                                        val localP = ((p - startP) / burstSpan).coerceIn(0f, 1f)
                                        if (localP > 0f && localP < 1f) {
                                            val localAlpha = computeFadeAlpha(localP)
                                            val spreadRatio = (s - (shotCount - 1) / 2f) / ((shotCount - 1).coerceAtLeast(1) / 2f)
                                            val shotOrigin = originPt + Offset(spreadRatio * 14.dp.toPx(), 0f)
                                            val shotTarget = baseTarget + Offset(spreadRatio * fanPx * 0.45f, 0f)
                                            drawArcaneProjectileVfx(
                                                p = localP,
                                                alpha = localAlpha,
                                                origin = shotOrigin,
                                                target = shotTarget,
                                                accent = accent,
                                                reusablePath = reusablePath,
                                                curveBias = spreadRatio,
                                                isCannonBarrage = isCannonBarrage
                                            )
                                        }
                                    }
                                } else {
                                    for (idx in allTargets.indices) {
                                        val tgt = allTargets[idx]
                                        val bias = if (allTargets.size <= 1) 0f else (idx - (allTargets.size - 1) / 2f) * 0.4f
                                        drawArcaneProjectileVfx(
                                            p = p,
                                            alpha = fadeAlpha,
                                            origin = originPt,
                                            target = tgt,
                                            accent = accent,
                                            reusablePath = reusablePath,
                                            curveBias = bias,
                                            isCannonBarrage = isCannonBarrage
                                        )
                                    }
                                }
                            }
                            SpellVisualStyle.CRIMSON_SIPHON -> {
                                val fallbackCaster = Offset(
                                    x = w * 0.36f,
                                    y = if (event.sourceIsPlayer) h * 0.62f else h * 0.38f
                                )
                                val casterPt = event.casterCenterNorm?.let { norm ->
                                    Offset(
                                        x = (norm.x * w).coerceIn(w * 0.06f, w * 0.94f),
                                        y = (norm.y * h).coerceIn(h * 0.08f, h * 0.92f)
                                    )
                                } ?: fallbackCaster
                                val allyPts = if (event.allyDrainOriginNorms.isNotEmpty()) {
                                    event.allyDrainOriginNorms.map { norm ->
                                        Offset(
                                            x = (norm.x * w).coerceIn(w * 0.06f, w * 0.94f),
                                            y = (norm.y * h).coerceIn(h * 0.08f, h * 0.92f)
                                        )
                                    }
                                } else {
                                    event.extraTargetNorms.map { norm ->
                                        Offset(
                                            x = (norm.x * w).coerceIn(w * 0.06f, w * 0.94f),
                                            y = (norm.y * h).coerceIn(h * 0.08f, h * 0.92f)
                                        )
                                    }
                                }
                                val enemyNexusPt = event.targetCenterNorm?.let { norm ->
                                    Offset(
                                        x = (norm.x * w).coerceIn(w * 0.05f, w * 0.95f),
                                        y = (norm.y * h).coerceIn(h * 0.08f, h * 0.92f)
                                    )
                                } ?: Offset(w * 0.14f, if (event.sourceIsPlayer) h * 0.22f else h * 0.78f)
                                val receiverPt = event.receiverNexusNorm?.let { norm ->
                                    Offset(
                                        x = (norm.x * w).coerceIn(w * 0.05f, w * 0.95f),
                                        y = (norm.y * h).coerceIn(h * 0.08f, h * 0.92f)
                                    )
                                } ?: Offset(w * 0.14f, if (event.sourceIsPlayer) h * 0.78f else h * 0.22f)
                                drawCrimsonSiphonVfx(
                                    p = p,
                                    alpha = fadeAlpha,
                                    caster = casterPt,
                                    allies = allyPts,
                                    enemyNexus = enemyNexusPt,
                                    receiverNexus = receiverPt,
                                    accent = accent,
                                    reusablePath = reusablePath
                                )
                            }
                            SpellVisualStyle.TEMPEST_LIGHTNING -> {
                                for (idx in allTargets.indices) {
                                    drawTempestVfx(
                                        p = p,
                                        alpha = fadeAlpha,
                                        target = allTargets[idx],
                                        accent = accent,
                                        reusablePath = reusablePath
                                    )
                                }
                            }
                            SpellVisualStyle.SHADOW_IONIA -> {
                                for (idx in allTargets.indices) {
                                    drawShadowIoniaVfx(
                                        p = p,
                                        alpha = fadeAlpha,
                                        origin = originPt,
                                        target = allTargets[idx],
                                        accent = accent,
                                        reusablePath = reusablePath
                                    )
                                }
                            }
                            SpellVisualStyle.SHIELD_GOLDEN_BUFF -> {
                                for (idx in allTargets.indices) {
                                    drawGoldenShieldVfx(
                                        p = p,
                                        alpha = fadeAlpha,
                                        target = allTargets[idx],
                                        accent = accent,
                                        isClash = isClash,
                                        reusablePath = reusablePath
                                    )
                                }
                            }
                            SpellVisualStyle.ABYSSAL_CAPTURE -> {
                                val victimPt = targetPt
                                val captorPt = allTargets.getOrNull(1)
                                drawAbyssalCaptureVfx(
                                    p = p,
                                    alpha = fadeAlpha,
                                    victim = victimPt,
                                    captor = captorPt,
                                    accent = accent
                                )
                            }
                            SpellVisualStyle.VOID_RUSH_LUNGE -> {
                                drawVoidRushLungeCanvas(
                                    p = p,
                                    alpha = fadeAlpha,
                                    origin = originPt,
                                    target = targetPt,
                                    accent = accent,
                                    reusablePath = reusablePath
                                )
                            }
                            SpellVisualStyle.SEISMIC_COSMIC -> {
                                for (idx in allTargets.indices) {
                                    drawSeismicCosmicVfx(
                                        p = p,
                                        alpha = fadeAlpha,
                                        target = allTargets[idx],
                                        accent = accent
                                    )
                                }
                            }
                        }
                    }
                }
        )

        if (style == SpellVisualStyle.VOID_RUSH_LUNGE) {
            val actorOrigin = resolvedCasterNorm?.let { norm ->
                Offset(
                    x = (norm.x * widthPx).coerceIn(widthPx * 0.12f, widthPx * 0.88f),
                    y = (norm.y * heightPx).coerceIn(heightPx * 0.16f, heightPx * 0.84f)
                )
            } ?: Offset(widthPx * 0.42f, if (event.sourceIsPlayer) heightPx * 0.77f else heightPx * 0.23f)
            val actorTarget = Offset(
                x = (resolvedTargetNorms[0].x * widthPx).coerceIn(widthPx * 0.10f, widthPx * 0.90f),
                y = (resolvedTargetNorms[0].y * heightPx).coerceIn(heightPx * 0.10f, heightPx * 0.90f)
            )
            VoidRushLungeActorLayer(
                p = progress.value,
                origin = actorOrigin,
                target = actorTarget,
                isLeveledUp = event.casterIsLeveledUp,
                widthPx = widthPx,
                heightPx = heightPx
            )
        }

        // Floating per-ally hit & Nexus siphon pills for Vladimir Lv2 Crimson Siphon
        if (style == SpellVisualStyle.CRIMSON_SIPHON && event.allyDrainAmount > 0) {
            val p = progress.value
            val fadeAlpha = computeFadeAlpha(p)
            val allyPts = event.allyDrainOriginNorms.map { norm ->
                Offset(
                    x = (norm.x * widthPx).coerceIn(widthPx * 0.06f, widthPx * 0.94f),
                    y = (norm.y * heightPx).coerceIn(heightPx * 0.08f, heightPx * 0.92f)
                )
            }
            allyPts.forEachIndexed { idx, allyPt ->
                if (p in 0.06f..0.85f) {
                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (allyPt.x - 38f).roundToInt().coerceIn(8, (widthPx - 76f).roundToInt().coerceAtLeast(8)),
                                    y = (allyPt.y - 54f - p * 18f).roundToInt().coerceAtLeast(10)
                                )
                            }
                            .graphicsLayer { alpha = fadeAlpha }
                            .testTag("vlad_vfx_ally_hit_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xEB7F1D1D),
                        border = BorderStroke(1.3.dp, Color(0xFFFCA5A5))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "-${event.allyDrainAmount}",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                                color = Color(0xFFFEE2E2)
                            )
                        }
                    }
                }
            }

            if (allyPts.isNotEmpty() && p >= 0.34f) {
                val totalDrain = event.allyDrainAmount * allyPts.size
                val enemyPt = event.targetCenterNorm?.let { norm ->
                    Offset(
                        x = (norm.x * widthPx).coerceIn(widthPx * 0.05f, widthPx * 0.95f),
                        y = (norm.y * heightPx).coerceIn(heightPx * 0.08f, heightPx * 0.92f)
                    )
                } ?: Offset(widthPx * 0.14f, if (event.sourceIsPlayer) heightPx * 0.22f else heightPx * 0.78f)
                Surface(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (enemyPt.x - 32f).roundToInt().coerceIn(8, (widthPx - 72f).roundToInt().coerceAtLeast(8)),
                                y = (enemyPt.y - 44f - (p - 0.34f) * 20f).roundToInt().coerceAtLeast(10)
                            )
                        }
                        .graphicsLayer { alpha = fadeAlpha }
                        .testTag("vlad_vfx_enemy_nexus_hit"),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xEB991B1B),
                    border = BorderStroke(1.3.dp, HextechGoldBright)
                ) {
                    Text(
                        text = "-$totalDrain",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (p >= 0.56f) {
                    val receiverPt = event.receiverNexusNorm?.let { norm ->
                        Offset(
                            x = (norm.x * widthPx).coerceIn(widthPx * 0.05f, widthPx * 0.95f),
                            y = (norm.y * heightPx).coerceIn(heightPx * 0.08f, heightPx * 0.92f)
                        )
                    } ?: Offset(widthPx * 0.14f, if (event.sourceIsPlayer) heightPx * 0.78f else heightPx * 0.22f)
                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (receiverPt.x - 38f).roundToInt().coerceIn(8, (widthPx - 80f).roundToInt().coerceAtLeast(8)),
                                    y = (receiverPt.y - 44f - (p - 0.56f) * 20f).roundToInt().coerceAtLeast(10)
                                )
                            }
                            .graphicsLayer { alpha = fadeAlpha }
                            .testTag("vlad_vfx_player_nexus_heal"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xEB065F46),
                        border = BorderStroke(1.3.dp, Color(0xFF6EE7B7))
                    ) {
                        Text(
                            text = "+$totalDrain HP",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = Color(0xFFD1FAE5),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Floating target result callout pills (e.g. -3, ĐÓNG BĂNG, THU VỀ, CHOÁNG, KHIÊN)
        val resultLabel = event.targetResultLabel
        if (!resultLabel.isNullOrBlank() && style != SpellVisualStyle.CRIMSON_SIPHON) {
            val p = progress.value
            val pillAlpha = when {
                p < 0.26f -> 0f
                p < 0.38f -> (p - 0.26f) / 0.12f
                p > 0.80f -> (1f - p) / 0.20f
                else -> 1f
            }.coerceIn(0f, 1f)
            if (pillAlpha > 0.02f) {
                resolvedTargetNorms.take(4).forEach { norm ->
                    val tx = norm.x * widthPx
                    val ty = norm.y * heightPx
                    val rise = ((p - 0.26f).coerceAtLeast(0f)) * 26f
                    Surface(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (tx - 38f).roundToInt().coerceIn(8, (widthPx - 96f).roundToInt().coerceAtLeast(8)),
                                    y = (ty - 42f - rise).roundToInt().coerceAtLeast(10)
                                )
                            }
                            .graphicsLayer { alpha = pillAlpha },
                        shape = RoundedCornerShape(9.dp),
                        color = Color(0xEB0B172B),
                        border = BorderStroke(1.3.dp, accent),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = resultLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.5.sp,
                            color = ParchmentWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 2. Non-touch-blocking Spell/Skill Cast Banner Crest near upper center
        val badgeText = if (event.isSkill || event.card.spellSpeed == SpellSpeed.SKILL) {
            "KỸ NĂNG"
        } else {
            event.card.spellSpeed.displayName.uppercase()
        }
        val portraitRes = cardPortraitRes(event.card.id)
        val ownerBorder = if (event.sourceIsPlayer) accent else CrimsonNexus
        val ownerTag = if (event.sourceIsPlayer) "BẠN" else "ĐỊCH"

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topBannerOffset)
                .testTag("spell_skill_vfx_${event.card.id}")
                .graphicsLayer {
                    scaleX = bannerScale.value
                    scaleY = bannerScale.value
                    alpha = computeFadeAlpha(progress.value)
                }
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEB0A1322), Color(0xEB152540), Color(0xEB0A1322))
                    )
                )
                .border(1.5.dp, ownerBorder.copy(alpha = 0.94f), RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF172742))
                    .border(1.3.dp, HextechGoldBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (portraitRes != null) {
                    val isFullFrame = isFullFrameCardArt(event.card.id)
                    AsyncDrawableImage(
                        resId = portraitRes,
                        contentDescription = null,
                        contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isFullFrame) Modifier.padding(1.5.dp) else Modifier)
                    )
                } else {
                    val iconVector = when (style) {
                        SpellVisualStyle.BLIZZARD_AOE, SpellVisualStyle.FROST_TARGET -> Icons.Default.AcUnit
                        SpellVisualStyle.SHIELD_GOLDEN_BUFF -> Icons.Default.Shield
                        SpellVisualStyle.CRIMSON_SIPHON -> Icons.Default.WaterDrop
                        SpellVisualStyle.ARCANE_PROJECTILE,
                        SpellVisualStyle.TEMPEST_LIGHTNING,
                        SpellVisualStyle.SHADOW_IONIA,
                        SpellVisualStyle.VOID_RUSH_LUNGE -> Icons.Default.Bolt
                        SpellVisualStyle.ABYSSAL_CAPTURE, SpellVisualStyle.SEISMIC_COSMIC -> Icons.Default.AutoAwesome
                    }
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(0.5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = ownerBorder.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, ownerBorder.copy(alpha = 0.85f))
                    ) {
                        Text(
                            text = ownerTag,
                            fontFamily = InterFontFamily,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (event.sourceIsPlayer) HextechGoldBright else Color(0xFFFCA5A5),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                        )
                    }
                    Text(
                        text = event.card.name,
                        style = fantasyHeadingStyle(11.5.sp, ParchmentWhite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 185.dp)
                    )
                    if (event.repeatCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.24f),
                            border = BorderStroke(0.9.dp, accent)
                        ) {
                            Text(
                                text = "×${event.repeatCount}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = HextechGoldBright,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontFamily = InterFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                    if (event.card.keywords.contains(Keyword.ELEMENTAL)) {
                        Text(
                            text = "• NGUYÊN TỐ",
                            fontFamily = InterFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = HextechGoldBright
                        )
                    }
                    if (!resultLabel.isNullOrBlank() && style != SpellVisualStyle.CRIMSON_SIPHON) {
                        Text(
                            text = "• $resultLabel",
                            fontFamily = InterFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ParchmentWhite
                        )
                    }
                }
                if (style == SpellVisualStyle.CRIMSON_SIPHON && event.allyTargetNames.isNotEmpty()) {
                    Text(
                        text = "Hút ${event.allyDrainAmount} máu: ${event.allyTargetNames.joinToString(", ")}",
                        fontFamily = InterFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFCA5A5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 240.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBlizzardAoeVfx(
    p: Float,
    alpha: Float,
    accent: Color,
    targetEnemyHalf: Boolean,
    fullBoard: Boolean,
    reusablePath: Path
) {
    val zoneCenterY = when {
        fullBoard -> size.height * 0.50f
        targetEnemyHalf -> size.height * 0.27f
        else -> size.height * 0.73f
    }
    val zoneCenter = Offset(size.width * 0.50f, zoneCenterY)
    val sweepRadius = size.maxDimension * (0.16f + 0.48f * p)

    // Soft translucent frost mist over target arena (keeps card stats legible)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f * alpha),
                accent.copy(alpha = 0.20f * alpha),
                Color.Transparent
            ),
            center = zoneCenter,
            radius = sweepRadius
        ),
        radius = sweepRadius,
        center = zoneCenter
    )

    // Sweeping curved blizzard wind ribbons across the lane
    for (i in 0 until 4) {
        val yOffset = zoneCenterY + (i - 1.5f) * (size.height * 0.08f)
        val sweepStartX = -size.width * 0.12f + size.width * 0.90f * p
        val sweepEndX = sweepStartX + size.width * 0.36f
        val startPt = Offset(sweepStartX, yOffset + 10.dp.toPx())
        val endPt = Offset(sweepEndX, yOffset - 10.dp.toPx())
        val ctrlPt = Offset((sweepStartX + sweepEndX) * 0.5f, yOffset - 22.dp.toPx())
        reusablePath.reset()
        reusablePath.moveTo(startPt.x, startPt.y)
        reusablePath.quadraticTo(ctrlPt.x, ctrlPt.y, endPt.x, endPt.y)
        drawPath(
            path = reusablePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.58f * alpha),
                    Color.White.copy(alpha = 0.78f * alpha),
                    Color.Transparent
                ),
                startX = sweepStartX,
                endX = sweepEndX
            ),
            style = Stroke(width = (3.4f - i * 0.45f).dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Concentric crystal frost shockwaves
    val ring1R = size.minDimension * (0.12f + 0.52f * p)
    val ring2R = size.minDimension * (0.05f + 0.36f * p)
    drawCircle(
        color = accent.copy(alpha = 0.62f * alpha),
        radius = ring1R,
        center = zoneCenter,
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.66f * alpha),
        radius = ring2R,
        center = zoneCenter,
        style = Stroke(width = 1.8.dp.toPx())
    )

    // 14 crisp bursting ice crystal shards
    val shardCount = 14
    for (i in 0 until shardCount) {
        val angle = (i * (360f / shardCount) + p * 42f) * (PI.toFloat() / 180f)
        val dist = size.minDimension * (0.08f + (0.34f + (i % 3) * 0.09f) * p)
        val cx = zoneCenter.x + cos(angle) * dist
        val cy = zoneCenter.y + sin(angle) * dist * 0.60f
        val shardLen = (8f + (i % 3) * 3.2f).dp.toPx() * (1f - p * 0.35f)
        drawIceDiamond(
            path = reusablePath,
            center = Offset(cx, cy),
            angleRad = angle,
            length = shardLen,
            color = if (i % 2 == 0) Color.White.copy(alpha = 0.86f * alpha) else accent.copy(alpha = 0.80f * alpha)
        )
    }
}

private fun DrawScope.drawFrostTargetVfx(
    p: Float,
    alpha: Float,
    target: Offset,
    accent: Color,
    reusablePath: Path
) {
    val ringR = size.minDimension * (0.045f + 0.165f * p)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f * alpha), accent.copy(alpha = 0.22f * alpha), Color.Transparent),
            center = target,
            radius = ringR * 1.45f
        ),
        radius = ringR * 1.45f,
        center = target
    )
    drawCircle(
        color = accent.copy(alpha = 0.85f * alpha),
        radius = ringR,
        center = target,
        style = Stroke(width = 2.8.dp.toPx())
    )
    // Inner rotating hexagonal frost rune
    val hexR = ringR * 0.72f
    reusablePath.reset()
    for (i in 0 until 6) {
        val a = (i * 60f + p * 45f) * (PI.toFloat() / 180f)
        val pt = Offset(target.x + cos(a) * hexR, target.y + sin(a) * hexR)
        if (i == 0) reusablePath.moveTo(pt.x, pt.y) else reusablePath.lineTo(pt.x, pt.y)
    }
    reusablePath.close()
    drawPath(
        path = reusablePath,
        color = Color.White.copy(alpha = 0.74f * alpha),
        style = Stroke(width = 1.6.dp.toPx())
    )
    for (i in 0 until 8) {
        val angle = (i * 45f - p * 38f) * (PI.toFloat() / 180f)
        val dist = size.minDimension * (0.145f * (1f - p * 0.62f))
        val pos = Offset(target.x + cos(angle) * dist, target.y + sin(angle) * dist)
        drawIceDiamond(
            path = reusablePath,
            center = pos,
            angleRad = angle,
            length = 9.5.dp.toPx(),
            color = if (i % 2 == 0) Color.White.copy(alpha = 0.90f * alpha) else accent.copy(alpha = 0.86f * alpha)
        )
    }
}

private fun DrawScope.drawArcaneProjectileVfx(
    p: Float,
    alpha: Float,
    origin: Offset,
    target: Offset,
    accent: Color,
    reusablePath: Path,
    curveBias: Float = 0f,
    isCannonBarrage: Boolean = false
) {
    val travelP = (p / 0.46f).coerceIn(0f, 1f)
    val impactP = ((p - 0.34f) / 0.66f).coerceIn(0f, 1f)

    // Smooth curved parabolic trajectory from stack/caster to target
    val midX = (origin.x + target.x) * 0.5f + curveBias * 42.dp.toPx()
    val archOffset = if (isCannonBarrage) -34.dp.toPx() else -24.dp.toPx()
    val ctrl = Offset(midX, minOf(origin.y, target.y) + archOffset)

    fun evalQuad(t: Float): Offset {
        val inv = 1f - t
        return Offset(
            x = inv * inv * origin.x + 2f * inv * t * ctrl.x + t * t * target.x,
            y = inv * inv * origin.y + 2f * inv * t * ctrl.y + t * t * target.y
        )
    }

    val head = evalQuad(travelP)
    val tailP = (travelP - 0.34f).coerceIn(0f, 1f)
    val tail = evalQuad(tailP)
    val midArcP = (tailP + travelP) * 0.5f
    val midArcPt = evalQuad(midArcP)
    val beamAlpha = (1f - impactP * 0.88f) * alpha

    // Subtle casting origin rune pulse
    if (p < 0.44f) {
        val origP = (p / 0.44f).coerceIn(0f, 1f)
        val origAlpha = (1f - origP) * 0.72f * alpha
        drawCircle(
            color = accent.copy(alpha = origAlpha),
            radius = (10f + 22f * origP).dp.toPx(),
            center = origin,
            style = Stroke(width = 2.dp.toPx())
        )
    }

    if (beamAlpha > 0.02f && travelP > 0.01f) {
        reusablePath.reset()
        reusablePath.moveTo(tail.x, tail.y)
        reusablePath.quadraticTo(midArcPt.x, midArcPt.y, head.x, head.y)

        // Outer soft glow ribbon
        drawPath(
            path = reusablePath,
            color = accent.copy(alpha = 0.32f * beamAlpha),
            style = Stroke(width = if (isCannonBarrage) 12.dp.toPx() else 10.dp.toPx(), cap = StrokeCap.Round)
        )
        // Bright trail core
        drawPath(
            path = reusablePath,
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.92f * beamAlpha), Color.White.copy(alpha = beamAlpha)),
                start = tail,
                end = head
            ),
            style = Stroke(width = if (isCannonBarrage) 4.8.dp.toPx() else 4.dp.toPx(), cap = StrokeCap.Round)
        )
        // Spark droplets trailing behind projectile
        for (i in 1..3) {
            val spT = (travelP - i * 0.08f).coerceIn(0f, 1f)
            val spPt = evalQuad(spT)
            val jitter = Offset(
                x = cos(spT * 14f + i * 2f) * 5.dp.toPx(),
                y = sin(spT * 14f + i * 2f) * 5.dp.toPx()
            )
            drawCircle(
                color = HextechGoldBright.copy(alpha = 0.78f * beamAlpha),
                radius = (2.8f - i * 0.5f).dp.toPx(),
                center = spPt + jitter
            )
        }
        // Glowing projectile orb
        drawCircle(
            color = accent.copy(alpha = 0.48f * beamAlpha),
            radius = if (isCannonBarrage) 11.dp.toPx() else 9.5.dp.toPx(),
            center = head
        )
        drawCircle(
            color = if (isCannonBarrage) HextechGoldBright.copy(alpha = beamAlpha) else Color.White.copy(alpha = beamAlpha),
            radius = if (isCannonBarrage) 5.2.dp.toPx() else 4.5.dp.toPx(),
            center = head
        )
    }

    // Crisp impact shockwave & spark burst (sized so unit numbers remain easy to read)
    if (impactP > 0f) {
        val burstR = size.minDimension * (0.032f + (if (isCannonBarrage) 0.145f else 0.18f) * impactP)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f * alpha * (1f - impactP * 0.55f)),
                    accent.copy(alpha = 0.26f * alpha * (1f - impactP * 0.55f)),
                    Color.Transparent
                ),
                center = target,
                radius = burstR * 1.3f
            ),
            radius = burstR * 1.3f,
            center = target
        )
        drawCircle(
            color = accent.copy(alpha = 0.85f * (1f - impactP * 0.55f) * alpha),
            radius = burstR,
            center = target,
            style = Stroke(width = 2.8.dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * (1f - impactP * 0.65f) * alpha),
            radius = burstR * 0.62f,
            center = target,
            style = Stroke(width = 1.6.dp.toPx())
        )
        val rayCount = if (isCannonBarrage) 8 else 10
        for (i in 0 until rayCount) {
            val angle = (i * (360f / rayCount) + impactP * 18f) * (PI.toFloat() / 180f)
            val innerR = burstR * 0.48f
            val outerR = burstR * 1.12f
            drawLine(
                color = if (i % 2 == 0) HextechGoldBright.copy(alpha = 0.90f * alpha) else accent.copy(alpha = 0.85f * alpha),
                start = Offset(target.x + cos(angle) * innerR, target.y + sin(angle) * innerR),
                end = Offset(target.x + cos(angle) * outerR, target.y + sin(angle) * outerR),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawCrimsonSiphonVfx(
    p: Float,
    alpha: Float,
    caster: Offset,
    allies: List<Offset>,
    enemyNexus: Offset,
    receiverNexus: Offset,
    accent: Color,
    reusablePath: Path
) {
    val paleCrimson = Color(0xFFFCA5A5)
    val deepCrimson = Color(0xFF991B1B)
    val drainP = (p / 0.46f).coerceIn(0f, 1f)
    val strikeP = ((p - 0.34f) / 0.40f).coerceIn(0f, 1f)
    val healP = ((p - 0.60f) / 0.40f).coerceIn(0f, 1f)

    // Caster crimson aura pulse around Vladimir Lv2
    val casterR = size.minDimension * (0.04f + 0.05f * drainP)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.34f * alpha), Color.Transparent),
            center = caster,
            radius = casterR * 1.45f
        ),
        radius = casterR * 1.45f,
        center = caster
    )
    drawCircle(
        color = paleCrimson.copy(alpha = 0.88f * alpha),
        radius = casterR,
        center = caster,
        style = Stroke(width = 2.4.dp.toPx())
    )

    // Phase 1: Vladimir -> each targeted right-hand ally (curved blood trail + ring)
    allies.forEach { ally ->
        val ctrlY = maxOf(caster.y, ally.y) + size.height * 0.08f
        val ctrl = Offset((caster.x + ally.x) * 0.5f, ctrlY.coerceAtMost(size.height * 0.94f))
        val inv = 1f - drainP
        val orb = Offset(
            x = inv * inv * caster.x + 2f * inv * drainP * ctrl.x + drainP * drainP * ally.x,
            y = inv * inv * caster.y + 2f * inv * drainP * ctrl.y + drainP * drainP * ally.y
        )
        val midCtrl = Offset(
            x = (caster.x + orb.x) * 0.5f,
            y = ((caster.y + orb.y) * 0.5f + ctrl.y) * 0.5f
        )
        val linkAlpha = (1f - strikeP * 0.65f) * alpha
        reusablePath.reset()
        reusablePath.moveTo(caster.x, caster.y)
        reusablePath.quadraticTo(midCtrl.x, midCtrl.y, orb.x, orb.y)
        drawPath(
            path = reusablePath,
            brush = Brush.linearGradient(
                colors = listOf(deepCrimson.copy(alpha = 0.25f * linkAlpha), accent.copy(alpha = 0.88f * linkAlpha), paleCrimson.copy(alpha = linkAlpha)),
                start = caster,
                end = orb
            ),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = paleCrimson.copy(alpha = linkAlpha),
            radius = 5.5.dp.toPx(),
            center = orb
        )

        // Impact pulse on the drained ally card
        val allyImpactP = ((p - 0.16f) / 0.52f).coerceIn(0f, 1f)
        if (allyImpactP > 0f) {
            val ringR = size.minDimension * (0.04f + 0.085f * allyImpactP)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.30f * alpha), Color.Transparent),
                    center = ally,
                    radius = ringR * 1.3f
                ),
                radius = ringR * 1.3f,
                center = ally
            )
            drawCircle(
                color = paleCrimson.copy(alpha = 0.88f * alpha * (1f - allyImpactP * 0.35f)),
                radius = ringR,
                center = ally,
                style = Stroke(width = 2.6.dp.toPx())
            )
            drawCircle(
                color = HextechGoldBright.copy(alpha = 0.68f * alpha * (1f - allyImpactP * 0.5f)),
                radius = ringR * 0.65f,
                center = ally,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // Phase 2: Drained ally -> Enemy Nexus curved crimson siphon stream
        if (strikeP > 0f) {
            val sCtrl = Offset(
                x = (ally.x + enemyNexus.x) * 0.5f - size.width * 0.05f,
                y = (ally.y + enemyNexus.y) * 0.5f
            )
            val sInv = 1f - strikeP
            val sOrb = Offset(
                x = sInv * sInv * ally.x + 2f * sInv * strikeP * sCtrl.x + strikeP * strikeP * enemyNexus.x,
                y = sInv * sInv * ally.y + 2f * sInv * strikeP * sCtrl.y + strikeP * strikeP * enemyNexus.y
            )
            val sAlpha = (1f - healP * 0.7f) * alpha
            reusablePath.reset()
            reusablePath.moveTo(ally.x, ally.y)
            reusablePath.quadraticTo((ally.x + sCtrl.x) * 0.5f, (ally.y + sCtrl.y) * 0.5f, sOrb.x, sOrb.y)
            drawPath(
                path = reusablePath,
                brush = Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.25f * sAlpha), paleCrimson.copy(alpha = sAlpha)),
                    start = ally,
                    end = sOrb
                ),
                style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White.copy(alpha = sAlpha),
                radius = 5.5.dp.toPx(),
                center = sOrb
            )
        }
    }

    // Impact burst on Enemy Nexus
    if (strikeP > 0.45f) {
        val hitP = ((strikeP - 0.45f) / 0.55f).coerceIn(0f, 1f)
        val hitR = size.minDimension * (0.04f + 0.11f * hitP)
        drawCircle(
            color = accent.copy(alpha = 0.88f * alpha * (1f - hitP * 0.4f)),
            radius = hitR,
            center = enemyNexus,
            style = Stroke(width = 3.dp.toPx())
        )
    }

    // Phase 3: Drained vitality returns from Enemy Nexus to Player Nexus
    if (healP > 0f && allies.isNotEmpty()) {
        val hCtrl = Offset(
            x = minOf(enemyNexus.x, receiverNexus.x) + size.width * 0.08f,
            y = (enemyNexus.y + receiverNexus.y) * 0.5f
        )
        val hInv = 1f - healP
        val hOrb = Offset(
            x = hInv * hInv * enemyNexus.x + 2f * hInv * healP * hCtrl.x + healP * healP * receiverNexus.x,
            y = hInv * hInv * enemyNexus.y + 2f * hInv * healP * hCtrl.y + healP * healP * receiverNexus.y
        )
        reusablePath.reset()
        reusablePath.moveTo(enemyNexus.x, enemyNexus.y)
        reusablePath.quadraticTo(hCtrl.x, hCtrl.y, hOrb.x, hOrb.y)
        drawPath(
            path = reusablePath,
            brush = Brush.linearGradient(
                colors = listOf(paleCrimson.copy(alpha = 0.35f * alpha), EmeraldHeal.copy(alpha = 0.92f * alpha)),
                start = enemyNexus,
                end = hOrb
            ),
            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = EmeraldHeal.copy(alpha = alpha),
            radius = 6.5.dp.toPx(),
            center = hOrb
        )
        if (healP > 0.55f) {
            val haloP = ((healP - 0.55f) / 0.45f).coerceIn(0f, 1f)
            val haloR = size.minDimension * (0.04f + 0.10f * haloP)
            drawCircle(
                color = EmeraldHeal.copy(alpha = 0.88f * alpha),
                radius = haloR,
                center = receiverNexus,
                style = Stroke(width = 2.8.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawTempestVfx(
    p: Float,
    alpha: Float,
    target: Offset,
    accent: Color,
    reusablePath: Path
) {
    val radius = size.minDimension * (0.055f + 0.165f * p)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.28f * alpha), Color.Transparent),
            center = target,
            radius = radius * 1.4f
        ),
        radius = radius * 1.4f,
        center = target
    )
    // Jagged lightning strike from above into target
    if (p < 0.72f) {
        val boltAlpha = alpha * (1f - (p / 0.72f) * 0.55f)
        val skyPt = Offset(target.x + 12.dp.toPx(), (target.y - size.height * 0.24f).coerceAtLeast(8f))
        val mid1 = Offset(target.x - 14.dp.toPx(), (skyPt.y + target.y) * 0.42f)
        val mid2 = Offset(target.x + 10.dp.toPx(), (skyPt.y + target.y) * 0.72f)
        reusablePath.reset()
        reusablePath.moveTo(skyPt.x, skyPt.y)
        reusablePath.lineTo(mid1.x, mid1.y)
        reusablePath.lineTo(mid2.x, mid2.y)
        reusablePath.lineTo(target.x, target.y)
        drawPath(
            path = reusablePath,
            color = accent.copy(alpha = 0.35f * boltAlpha),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = reusablePath,
            color = Color.White.copy(alpha = 0.92f * boltAlpha),
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    for (i in 0 until 3) {
        val startAngle = p * 270f + i * 120f
        drawArc(
            color = if (i == 0) HextechGoldBright.copy(alpha = alpha) else accent.copy(alpha = 0.88f * alpha),
            startAngle = startAngle,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(target.x - radius, target.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
            style = Stroke(width = (3.6f - i * 0.7f).dp.toPx(), cap = StrokeCap.Round)
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.60f * alpha * (1f - p * 0.4f)),
        radius = radius * 0.62f,
        center = target,
        style = Stroke(width = 1.8.dp.toPx())
    )
}

private fun DrawScope.drawShadowIoniaVfx(
    p: Float,
    alpha: Float,
    origin: Offset,
    target: Offset,
    accent: Color,
    reusablePath: Path
) {
    val travelP = (p / 0.42f).coerceIn(0f, 1f)
    val swirlP = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)

    // Shadow/Ionian silk ribbon from caster to target
    if (travelP in 0.02f..0.99f || swirlP < 0.55f) {
        val ribbonAlpha = alpha * (1f - swirlP * 0.78f)
        val ctrl = Offset((origin.x + target.x) * 0.5f, minOf(origin.y, target.y) - 24.dp.toPx())
        val inv = 1f - travelP
        val head = Offset(
            x = inv * inv * origin.x + 2f * inv * travelP * ctrl.x + travelP * travelP * target.x,
            y = inv * inv * origin.y + 2f * inv * travelP * ctrl.y + travelP * travelP * target.y
        )
        reusablePath.reset()
        reusablePath.moveTo(origin.x, origin.y)
        reusablePath.quadraticTo(ctrl.x, ctrl.y, head.x, head.y)
        drawPath(
            path = reusablePath,
            color = accent.copy(alpha = 0.30f * ribbonAlpha),
            style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = reusablePath,
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.90f * ribbonAlpha), Color.White.copy(alpha = ribbonAlpha)),
                start = origin,
                end = head
            ),
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Twin spiraling Ionian crescent blades around the target
    val radius = size.minDimension * (0.045f + 0.14f * swirlP)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.28f * alpha), Color.Transparent),
            center = target,
            radius = radius * 1.45f
        ),
        radius = radius * 1.45f,
        center = target
    )
    for (i in 0 until 4) {
        val startA = swirlP * 320f + i * 90f
        drawArc(
            color = if (i % 2 == 0) accent.copy(alpha = 0.92f * alpha) else HextechGoldBright.copy(alpha = 0.85f * alpha),
            startAngle = startA,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = Offset(target.x - radius, target.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    // Floating blossom/shadow motes spiraling upward
    for (i in 0 until 6) {
        val ang = (i * 60f + swirlP * 180f) * (PI.toFloat() / 180f)
        val r = radius * (0.55f + 0.50f * swirlP)
        val motePt = Offset(
            x = target.x + cos(ang) * r,
            y = target.y + sin(ang) * r * 0.72f - swirlP * 16.dp.toPx()
        )
        drawCircle(
            color = if (i % 2 == 0) Color.White.copy(alpha = 0.85f * alpha) else accent.copy(alpha = 0.85f * alpha),
            radius = 2.8.dp.toPx(),
            center = motePt
        )
    }
}

private fun DrawScope.drawGoldenShieldVfx(
    p: Float,
    alpha: Float,
    target: Offset,
    accent: Color,
    isClash: Boolean,
    reusablePath: Path
) {
    val radius = size.minDimension * (0.05f + 0.155f * p)
    if (isClash) {
        val slashLen = size.minDimension * (0.105f + 0.085f * p)
        // Curved twin golden blade arcs instead of flat crossed lines
        reusablePath.reset()
        reusablePath.moveTo(target.x - slashLen, target.y - slashLen * 0.65f)
        reusablePath.quadraticTo(target.x, target.y - slashLen * 0.15f, target.x + slashLen, target.y + slashLen * 0.65f)
        drawPath(
            path = reusablePath,
            color = HextechGoldBright.copy(alpha = 0.94f * alpha),
            style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
        )
        reusablePath.reset()
        reusablePath.moveTo(target.x + slashLen, target.y - slashLen * 0.65f)
        reusablePath.quadraticTo(target.x, target.y + slashLen * 0.15f, target.x - slashLen, target.y + slashLen * 0.65f)
        drawPath(
            path = reusablePath,
            color = Color.White.copy(alpha = 0.92f * alpha),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HextechGold.copy(alpha = 0.28f * alpha), Color.Transparent),
            center = target,
            radius = radius * 1.4f
        ),
        radius = radius * 1.4f,
        center = target
    )
    // Expanding octagonal golden Demacian Aegis crest
    reusablePath.reset()
    for (i in 0 until 8) {
        val a = (i * 45f + 22.5f) * (PI.toFloat() / 180f)
        val pt = Offset(target.x + cos(a) * radius, target.y + sin(a) * radius)
        if (i == 0) reusablePath.moveTo(pt.x, pt.y) else reusablePath.lineTo(pt.x, pt.y)
    }
    reusablePath.close()
    drawPath(
        path = reusablePath,
        color = accent.copy(alpha = 0.90f * alpha),
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = ArcaneCyan.copy(alpha = 0.68f * alpha),
        radius = radius * 0.68f,
        center = target,
        style = Stroke(width = 1.8.dp.toPx())
    )
    // Ascending golden light motes
    for (i in 0 until 5) {
        val xOff = (i - 2) * 11.dp.toPx()
        val yOff = -radius * (0.25f + p * 0.85f) - (i % 2) * 6.dp.toPx()
        drawCircle(
            color = HextechGoldBright.copy(alpha = 0.84f * alpha),
            radius = 2.4.dp.toPx(),
            center = Offset(target.x + xOff, target.y + yOff)
        )
    }
}

private fun DrawScope.drawSeismicCosmicVfx(
    p: Float,
    alpha: Float,
    target: Offset,
    accent: Color
) {
    val r1 = size.minDimension * (0.06f + 0.24f * p)
    val r2 = size.minDimension * (0.03f + 0.16f * p)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.28f * alpha), Color.Transparent),
            center = target,
            radius = r1
        ),
        radius = r1,
        center = target
    )
    drawCircle(
        color = accent.copy(alpha = 0.84f * alpha),
        radius = r1,
        center = target,
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = HextechGoldBright.copy(alpha = 0.76f * alpha),
        radius = r2,
        center = target,
        style = Stroke(width = 1.8.dp.toPx())
    )
    for (i in 0 until 4) {
        val ang = (p * 220f + i * 90f) * (PI.toFloat() / 180f)
        val orb = Offset(target.x + cos(ang) * r2, target.y + sin(ang) * r2)
        drawCircle(
            color = Color.White.copy(alpha = 0.85f * alpha),
            radius = 2.8.dp.toPx(),
            center = orb
        )
    }
}

private fun DrawScope.drawIceDiamond(
    path: Path,
    center: Offset,
    angleRad: Float,
    length: Float,
    color: Color
) {
    val cosA = cos(angleRad)
    val sinA = sin(angleRad)
    val perpX = -sinA
    val perpY = cosA
    val halfW = length * 0.34f
    path.reset()
    path.moveTo(center.x + cosA * length, center.y + sinA * length)
    path.lineTo(center.x + perpX * halfW, center.y + perpY * halfW)
    path.lineTo(center.x - cosA * length * 0.65f, center.y - sinA * length * 0.65f)
    path.lineTo(center.x - perpX * halfW, center.y - perpY * halfW)
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawAbyssalCaptureVfx(
    p: Float,
    alpha: Float,
    victim: Offset,
    captor: Offset?,
    accent: Color
) {
    val biteRadius = size.minDimension * (0.14f * (1f - p * 0.65f)).coerceAtLeast(0.03f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0F766E).copy(alpha = 0.55f * alpha), Color.Transparent),
            center = victim,
            radius = biteRadius * 1.4f
        ),
        radius = biteRadius * 1.4f,
        center = victim
    )
    drawCircle(
        color = accent.copy(alpha = 0.85f * alpha),
        radius = biteRadius,
        center = victim,
        style = Stroke(width = 3.2.dp.toPx())
    )
    if (captor != null) {
        val travel = ((p - 0.15f) / 0.7f).coerceIn(0f, 1f)
        val ctrl = Offset((victim.x + captor.x) * 0.5f, minOf(victim.y, captor.y) - size.height * 0.08f)
        val inv = 1f - travel
        val orb = Offset(
            x = inv * inv * victim.x + 2f * inv * travel * ctrl.x + travel * travel * captor.x,
            y = inv * inv * victim.y + 2f * inv * travel * ctrl.y + travel * travel * captor.y
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(accent.copy(alpha = 0.2f * alpha), HextechGoldBright.copy(alpha = 0.85f * alpha)),
                start = victim,
                end = orb
            ),
            start = victim,
            end = orb,
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = HextechGoldBright.copy(alpha = 0.92f * alpha),
            radius = 8.dp.toPx(),
            center = orb
        )
        drawCircle(
            color = accent.copy(alpha = 0.75f * alpha),
            radius = size.minDimension * (0.04f + 0.09f * travel),
            center = captor,
            style = Stroke(width = 2.4.dp.toPx())
        )
    }
}

@Immutable
data class TahmFeastVfxEvent(
    val id: String,
    val tahmInstanceId: String,
    val isLevelUp: Boolean,
    val obliteratedEnemies: List<UnitOnBoard>,
    val releasedAllies: List<UnitOnBoard>
)

@Composable
fun TahmFeastReleaseOverlay(
    events: List<TahmFeastVfxEvent>,
    resolveUnitNorm: (String) -> Offset?,
    onFinished: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (events.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("tahm_feast_vfx_overlay")
    ) {
        events.forEach { event ->
            key(event.id) {
                TahmFeastReleaseLayer(
                    event = event,
                    resolveUnitNorm = resolveUnitNorm,
                    onFinished = onFinished
                )
            }
        }
    }
}

@Composable
private fun TahmFeastReleaseLayer(
    event: TahmFeastVfxEvent,
    resolveUnitNorm: (String) -> Offset?,
    onFinished: (String) -> Unit
) {
    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1680, easing = FastOutSlowInEasing)
        )
        onFinished(event.id)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val p = progress.value
        val fadeAlpha = when {
            p < 0.14f -> (p / 0.14f).coerceIn(0f, 1f)
            p > 0.78f -> ((1f - p) / 0.22f).coerceIn(0f, 1f)
            else -> 1f
        }
        val tahmNorm = resolveUnitNorm(event.tahmInstanceId) ?: Offset(0.45f, 0.72f)
        val tahmPt = Offset(tahmNorm.x * widthPx, tahmNorm.y * heightPx)
        val allyPoints = event.releasedAllies.mapIndexed { idx, ally ->
            val norm = resolveUnitNorm(ally.instanceId) ?: Offset(
                (0.28f + idx * 0.18f).coerceIn(0.15f, 0.85f),
                0.76f
            )
            ally to Offset(norm.x * widthPx, norm.y * heightPx)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val teal = Color(0xFF14B8A6)
            val mint = Color(0xFF34D399)
            val vortexRadius = size.minDimension * (0.07f + 0.16f * p)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(teal.copy(alpha = 0.42f * fadeAlpha), Color.Transparent),
                    center = tahmPt,
                    radius = vortexRadius * 1.35f
                ),
                radius = vortexRadius * 1.35f,
                center = tahmPt
            )
            drawCircle(
                color = HextechGoldBright.copy(alpha = 0.90f * fadeAlpha),
                radius = vortexRadius,
                center = tahmPt,
                style = Stroke(width = 3.2.dp.toPx())
            )
            drawCircle(
                color = teal.copy(alpha = 0.78f * fadeAlpha),
                radius = vortexRadius * 0.68f,
                center = tahmPt,
                style = Stroke(width = 2.dp.toPx())
            )

            // Obliterated enemies: crimson shatter rays bursting from Tahm Kench
            if (event.obliteratedEnemies.isNotEmpty()) {
                val shardCount = (event.obliteratedEnemies.size * 6).coerceIn(6, 18)
                val burstDist = size.minDimension * (0.04f + 0.18f * p)
                for (i in 0 until shardCount) {
                    val angle = (2.0 * PI * i / shardCount) + (p * 1.4)
                    val inner = Offset(
                        tahmPt.x + cos(angle).toFloat() * (burstDist * 0.45f),
                        tahmPt.y + sin(angle).toFloat() * (burstDist * 0.45f)
                    )
                    val outer = Offset(
                        tahmPt.x + cos(angle).toFloat() * burstDist,
                        tahmPt.y + sin(angle).toFloat() * burstDist
                    )
                    drawLine(
                        color = CrimsonNexus.copy(alpha = 0.92f * fadeAlpha),
                        start = inner,
                        end = outer,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = HextechGoldBright.copy(alpha = 0.8f * fadeAlpha),
                        radius = 2.6.dp.toPx(),
                        center = outer
                    )
                }
            }

            // Released allies: emerald rescue arcs flying from Tahm Kench to each released ally + arrival halo
            val arcT = (p / 0.65f).coerceIn(0f, 1f)
            allyPoints.forEach { (_, allyPt) ->
                val ctrl = Offset(
                    x = (tahmPt.x + allyPt.x) * 0.5f,
                    y = minOf(tahmPt.y, allyPt.y) - size.height * 0.09f
                )
                val inv = 1f - arcT
                val head = Offset(
                    x = inv * inv * tahmPt.x + 2f * inv * arcT * ctrl.x + arcT * arcT * allyPt.x,
                    y = inv * inv * tahmPt.y + 2f * inv * arcT * ctrl.y + arcT * arcT * allyPt.y
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(teal.copy(alpha = 0.25f * fadeAlpha), mint.copy(alpha = 0.95f * fadeAlpha)),
                        start = tahmPt,
                        end = head
                    ),
                    start = tahmPt,
                    end = head,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = mint.copy(alpha = 0.95f * fadeAlpha),
                    radius = 7.dp.toPx(),
                    center = head
                )
                if (arcT > 0.55f) {
                    val haloP = ((arcT - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    val haloR = size.minDimension * (0.04f + 0.08f * haloP)
                    drawCircle(
                        color = mint.copy(alpha = 0.9f * fadeAlpha),
                        radius = haloR,
                        center = allyPt,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
        }

        // Floating Obliterate badge above Tahm Kench
        if (event.obliteratedEnemies.isNotEmpty()) {
            val namesPreview = event.obliteratedEnemies.joinToString(", ") { it.template.name }
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (tahmPt.x - 110f).roundToInt().coerceIn(8, (widthPx - 220f).roundToInt().coerceAtLeast(8)),
                            y = (tahmPt.y - 96f - p * 26f).roundToInt().coerceAtLeast(12)
                        )
                    }
                    .widthIn(max = 220.dp)
                    .graphicsLayer { alpha = fadeAlpha }
                    .testTag("tahm_obliterate_vfx_badge"),
                shape = RoundedCornerShape(12.dp),
                color = BgDeep.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, CrimsonNexus)
            ) {
                Text(
                    text = "HỦY DIỆT ×${event.obliteratedEnemies.size}: $namesPreview",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    color = Color(0xFFFCA5A5),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Floating Release badges above each freed ally
        allyPoints.forEach { (ally, allyPt) ->
            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (allyPt.x - 80f).roundToInt().coerceIn(8, (widthPx - 160f).roundToInt().coerceAtLeast(8)),
                            y = (allyPt.y - 76f - p * 22f).roundToInt().coerceAtLeast(12)
                        )
                    }
                    .graphicsLayer { alpha = fadeAlpha }
                    .testTag("tahm_release_vfx_${ally.instanceId}"),
                shape = RoundedCornerShape(12.dp),
                color = BgDeep.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, Color(0xFF34D399))
            ) {
                Text(
                    text = "ĐƯỢC THẢ • ${ally.template.name}",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    color = Color(0xFF6EE7B7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
