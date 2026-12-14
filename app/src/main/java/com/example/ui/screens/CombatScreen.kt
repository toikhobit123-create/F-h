package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.CombatStrikeType
import com.example.engine.OracleEyeSimulator
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.EffectScope
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import com.example.model.isBaronNashorCardId
import com.example.model.isLurker
import com.example.ui.components.ArenaBoardNexusOverlay
import com.example.ui.components.BattleBoard
import com.example.ui.components.BattleBoardDropHighlight
import com.example.ui.components.CardDrawAnimEvent
import com.example.ui.components.CardDrawAnimationOverlay
import com.example.ui.components.CenterlineScrollButton
import com.example.ui.components.CombatStrikeEffectOverlay
import com.example.ui.components.CombatStrikeVfxEvent
import com.example.ui.components.EnemyDrawAnimEvent
import com.example.ui.components.FilmGrainOverlay
import com.example.ui.components.FreljordBattlefieldBackground
import com.example.ui.components.HandCardView
import com.example.ui.components.ManaConversionVisual
import com.example.ui.components.OracleEyeButton
import com.example.ui.components.PlayerHandOverlay
import com.example.ui.components.PredictBurrowSummonOverlay
import com.example.ui.components.PredictBurrowSummonVfxEvent
import com.example.ui.components.RightManaActionDial
import com.example.ui.components.SpellSkillEffectOverlay
import com.example.ui.components.SpellSkillVfxEvent
import com.example.ui.components.TahmFeastReleaseOverlay
import com.example.ui.components.TahmFeastVfxEvent
import com.example.ui.components.StackedDeckPile
import com.example.ui.components.UnitToken
import com.example.ui.components.fantasyHeadingStyle
import com.example.ui.components.tabularStatStyle
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonNexus
import com.example.ui.theme.DarkButtonInk
import com.example.ui.theme.HextechGold
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.LegendaryAmber
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ParchmentWhite
import kotlin.math.abs

@Composable
fun CombatScreen(
    combat: CombatState,
    revivesRemaining: Int,
    onPlayCard: (String) -> Unit,
    onPlayTargetedCard: (String, String?) -> Unit = { cardId, _ -> onPlayCard(cardId) },
    onPlayCardWithReplacement: (String, String?, String?) -> Unit = { cardId, targetId, _ ->
        onPlayTargetedCard(cardId, targetId)
    },
    onChooseFollowerTransform: (String) -> Unit = {},
    onChooseHandCardToShuffle: (String) -> Unit = {},
    onChooseHandCardToBuff: (String) -> Unit = {},
    onChoosePredictCard: (String) -> Unit = {},
    onEnterAttack: () -> Unit,
    onCancelAttack: () -> Unit,
    onToggleAttacker: (String) -> Unit,
    onSelectChallengerAttacker: (String?) -> Unit = {},
    onChallengeEnemyUnit: (String, String) -> Unit = { _, _ -> },
    onClearChallenge: (String) -> Unit = {},
    onDragBenchUnitToAttack: (String) -> Unit = {},
    onRemoveAttacker: (String) -> Unit = {},
    onCommitAttack: () -> Unit,
    onSelectEnemyAttackerForBlock: (String?) -> Unit,
    onAssignBlocker: (String, String) -> Unit,
    onRemoveBlocker: (String) -> Unit,
    onCommitBlock: () -> Unit,
    onResolveStack: () -> Unit,
    onPassTurn: () -> Unit,
    onVictoryContinue: () -> Unit,
    onUseRevive: () -> Unit,
    onAcceptDefeat: () -> Unit,
    onAbandonRun: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedHandCard by remember { mutableStateOf<HandCardInstance?>(null) }
    var inspectHandDetailOnly by remember { mutableStateOf(false) }
    var isHandExpanded by remember { mutableStateOf(false) }
    var inspectedUnit by remember { mutableStateOf<UnitOnBoard?>(null) }
    var inspectedStackEntry by remember { mutableStateOf<SpellStackEntry?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showPowerInfo by remember { mutableStateOf(false) }
    var showGraveyardDialog by remember { mutableStateOf(false) }
    var showMatchInfoDialog by remember { mutableStateOf(false) }
    var showEmotePicker by remember { mutableStateOf(false) }
    var activeEmote by remember { mutableStateOf<CombatEmoteOption?>(null) }
    var showForfeitConfirm by remember { mutableStateOf(false) }
    var showManaDetailDialog by remember { mutableStateOf(false) }
    var isOraclePreviewActive by remember { mutableStateOf(false) }
    val canUseOracle = remember(combat) { OracleEyeSimulator.canUseOracleEye(combat) }
    LaunchedEffect(
        canUseOracle,
        combat.phase,
        combat.priorityHolder,
        combat.round,
        combat.attackingUnitIds,
        combat.blockPairings,
        combat.spellStack
    ) {
        isOraclePreviewActive = false
    }
    val activeOraclePreview = remember(combat, isOraclePreviewActive) {
        if (isOraclePreviewActive && canUseOracle) OracleEyeSimulator.simulate(combat) else null
    }

    var pendingTargetCard by remember { mutableStateOf<HandCardInstance?>(null) }
    var pendingFirstUnitId by remember { mutableStateOf<String?>(null) }
    var pendingMultiAllyIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var thuyTrieuPickingFinalTarget by remember { mutableStateOf(false) }
    var pendingHuyetThuatCard by remember { mutableStateOf<HandCardInstance?>(null) }
    var pendingHuyetThuatSubSpell by remember { mutableStateOf<CardTemplate?>(null) }
    var pendingReplaceCard by remember { mutableStateOf<HandCardInstance?>(null) }
    var pendingReplaceUnitId by remember { mutableStateOf<String?>(null) }
    var dispatchedPlayInstanceId by remember(combat) { mutableStateOf<String?>(null) }

    var activeDrag by remember { mutableStateOf<ActiveDragState?>(null) }
    var dragWarningText by remember { mutableStateOf<String?>(null) }
    var activeLevelUpBanner by remember { mutableStateOf<UnitOnBoard?>(null) }
    var activeTahmLevelUpSummary by remember { mutableStateOf<TahmFeastSummary?>(null) }
    val activeTahmFeastVfx = remember { mutableStateListOf<TahmFeastVfxEvent>() }
    var lastHandledTahmFeastId by remember { mutableStateOf<String?>(null) }
    val activePredictSummonVfx = remember { mutableStateListOf<PredictBurrowSummonVfxEvent>() }
    var lastHandledPredictSummonId by remember { mutableStateOf<String?>(null) }
    var predictSummonTrackingInitialized by remember { mutableStateOf(false) }
    var emergingHiddenUnitIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val knownChampionLevels = remember { mutableStateMapOf<String, Int>() }
    val shownLevelUpTemplates = remember { mutableStateMapOf<String, Int>() }
    var champTrackingInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(activeEmote) {
        if (activeEmote != null) {
            kotlinx.coroutines.delay(2000)
            activeEmote = null
        }
    }
    LaunchedEffect(dragWarningText) {
        if (dragWarningText != null) {
            kotlinx.coroutines.delay(1550)
            dragWarningText = null
        }
    }
    LaunchedEffect(activeLevelUpBanner) {
        if (activeLevelUpBanner != null) {
            val stayMs = when {
                activeLevelUpBanner?.template?.id == "card_mordekaiser" &&
                    (activeLevelUpBanner?.isLeveledUp == true || activeLevelUpBanner?.isLevel3 == true) -> 8000L
                activeLevelUpBanner?.template?.id == "card_tahm_kench" &&
                    activeTahmLevelUpSummary != null &&
                    (activeTahmLevelUpSummary!!.obliteratedEnemies.isNotEmpty() || activeTahmLevelUpSummary!!.releasedAllies.isNotEmpty()) -> 3200L
                else -> 2350L
            }
            kotlinx.coroutines.delay(stayMs)
            activeLevelUpBanner = null
            activeTahmLevelUpSummary = null
        }
    }
    LaunchedEffect(combat.playerHand, combat.priorityHolder, combat.phase) {
        val current = inspectedHandCard
        if (current != null && combat.playerHand.none { it.instanceId == current.instanceId }) {
            inspectedHandCard = null
        }
        val currentTarget = pendingTargetCard
        val currentReplace = pendingReplaceCard
        val currentHuyetThuat = pendingHuyetThuatCard
        if ((currentTarget != null || currentReplace != null || currentHuyetThuat != null) &&
            (combat.priorityHolder != PriorityHolder.PLAYER ||
                combat.phase == CombatPhase.GAME_OVER ||
                (currentTarget != null && combat.playerHand.none { it.instanceId == currentTarget.instanceId }) ||
                (currentReplace != null && combat.playerHand.none { it.instanceId == currentReplace.instanceId }) ||
                (currentHuyetThuat != null && combat.playerHand.none { it.instanceId == currentHuyetThuat.instanceId }))
        ) {
            pendingTargetCard = null
            pendingFirstUnitId = null
            pendingMultiAllyIds = emptyList()
            thuyTrieuPickingFinalTarget = false
            pendingHuyetThuatCard = null
            pendingHuyetThuatSubSpell = null
            pendingReplaceCard = null
            pendingReplaceUnitId = null
        }
        if (combat.phase == CombatPhase.GAME_OVER || combat.playerHand.isEmpty()) {
            isHandExpanded = false
        }
    }
    LaunchedEffect(combat.playerBoard, combat.enemyBoard, combat.lastTahmFeastEvent) {
        val current = inspectedUnit
        if (current != null) {
            val liveUnit = (combat.playerBoard + combat.enemyBoard)
                .firstOrNull { it.instanceId == current.instanceId }
            inspectedUnit = liveUnit
        }

        val allChamps = (combat.playerBoard + combat.enemyBoard).filter { it.template.isChampion }
        fun levelTierOf(u: UnitOnBoard): Int = when {
            u.isLevel3 -> 3
            u.isLeveledUp -> 2
            else -> 1
        }
        if (!champTrackingInitialized) {
            allChamps.forEach {
                val tier = levelTierOf(it)
                knownChampionLevels[it.instanceId] = tier
                if (tier >= 2) {
                    val key = "${it.ownerIsPlayer}_${it.template.id}"
                    shownLevelUpTemplates[key] = maxOf(shownLevelUpTemplates[key] ?: 1, tier)
                }
            }
            lastHandledTahmFeastId = combat.lastTahmFeastEvent?.eventId
            champTrackingInitialized = true
        } else {
            val newlyLeveled = allChamps.firstOrNull { u ->
                val champKey = "${u.ownerIsPlayer}_${u.template.id}"
                val tier = levelTierOf(u)
                val knownTier = knownChampionLevels[u.instanceId] ?: 1
                val shownTier = shownLevelUpTemplates[champKey] ?: 1
                tier >= 2 && tier > knownTier && tier > shownTier
            }
            val feast = combat.lastTahmFeastEvent
            var tahmSummaryForBanner: TahmFeastSummary? = null
            if (feast != null && feast.eventId != lastHandledTahmFeastId) {
                lastHandledTahmFeastId = feast.eventId
                if (feast.obliteratedEnemies.isNotEmpty() || feast.releasedAllies.isNotEmpty()) {
                    if (feast.isLevelUp) {
                        tahmSummaryForBanner = TahmFeastSummary(
                            obliteratedEnemies = feast.obliteratedEnemies,
                            releasedAllies = feast.releasedAllies
                        )
                    }
                    activeTahmFeastVfx.add(
                        TahmFeastVfxEvent(
                            id = feast.eventId,
                            tahmInstanceId = feast.tahmInstanceId,
                            isLevelUp = feast.isLevelUp,
                            obliteratedEnemies = feast.obliteratedEnemies,
                            releasedAllies = feast.releasedAllies
                        )
                    )
                    while (activeTahmFeastVfx.size > 3) {
                        activeTahmFeastVfx.removeAt(0)
                    }
                }
            }

            if (newlyLeveled != null) {
                val tier = levelTierOf(newlyLeveled)
                val key = "${newlyLeveled.ownerIsPlayer}_${newlyLeveled.template.id}"
                shownLevelUpTemplates[key] = maxOf(shownLevelUpTemplates[key] ?: 1, tier)
                activeTahmLevelUpSummary = tahmSummaryForBanner
                activeLevelUpBanner = newlyLeveled
            } else if (tahmSummaryForBanner != null && activeLevelUpBanner?.template?.id == "card_tahm_kench") {
                activeTahmLevelUpSummary = tahmSummaryForBanner
            }
            allChamps.forEach { knownChampionLevels[it.instanceId] = levelTierOf(it) }
        }
    }

    LaunchedEffect(combat.lastPredictSummonEvent, combat.phase) {
        if (!predictSummonTrackingInitialized) {
            lastHandledPredictSummonId = combat.lastPredictSummonEvent?.eventId
            predictSummonTrackingInitialized = true
            return@LaunchedEffect
        }
        if (combat.phase == CombatPhase.GAME_OVER) {
            activePredictSummonVfx.clear()
            emergingHiddenUnitIds = emptySet()
            return@LaunchedEffect
        }
        val record = combat.lastPredictSummonEvent
        if (record != null && record.eventId != lastHandledPredictSummonId) {
            lastHandledPredictSummonId = record.eventId
            emergingHiddenUnitIds = emergingHiddenUnitIds + record.unitInstanceId
            activePredictSummonVfx += PredictBurrowSummonVfxEvent(
                id = record.eventId,
                unitInstanceId = record.unitInstanceId,
                cardId = record.cardId,
                power = record.power,
                health = record.health,
                isEvolvedStrike = record.isEvolvedStrike
            )
            while (activePredictSummonVfx.size > 4) {
                val dropped = activePredictSummonVfx.removeAt(0)
                emergingHiddenUnitIds = emergingHiddenUnitIds - dropped.unitInstanceId
            }
        }
    }

    // Track Nexus HP deltas for hit reaction
    var prevPlayerHp by remember { mutableIntStateOf(combat.playerNexusHp) }
    var playerNexusDelta by remember { mutableIntStateOf(0) }
    LaunchedEffect(combat.playerNexusHp) {
        if (combat.playerNexusHp < prevPlayerHp) {
            playerNexusDelta = prevPlayerHp - combat.playerNexusHp
            prevPlayerHp = combat.playerNexusHp
            kotlinx.coroutines.delay(760)
            playerNexusDelta = 0
        } else {
            prevPlayerHp = combat.playerNexusHp
        }
    }

    var prevEnemyHp by remember { mutableIntStateOf(combat.enemyNexusHp) }
    var enemyNexusDelta by remember { mutableIntStateOf(0) }
    LaunchedEffect(combat.enemyNexusHp) {
        if (combat.enemyNexusHp < prevEnemyHp) {
            enemyNexusDelta = prevEnemyHp - combat.enemyNexusHp
            prevEnemyHp = combat.enemyNexusHp
            kotlinx.coroutines.delay(760)
            enemyNexusDelta = 0
        } else {
            prevEnemyHp = combat.enemyNexusHp
        }
    }

    // Track Mana spending, round-start refill, and round-end Spell Mana conversion animations purely from CombatState truth
    var prevManaRound by remember { mutableIntStateOf(combat.round) }
    var prevPlayerMana by remember { mutableIntStateOf(combat.playerMana) }
    var prevPlayerSpellMana by remember { mutableIntStateOf(combat.playerSpellMana) }
    var spentRegularIndices by remember { mutableStateOf(IntRange.EMPTY) }
    var spentSpellIndices by remember { mutableStateOf(IntRange.EMPTY) }
    val spendPulseProgress = remember { Animatable(0f) }
    val refillProgress = remember { Animatable(1f) }
    var conversionVisual by remember { mutableStateOf<ManaConversionVisual?>(null) }
    var spendAnimSeq by remember { mutableIntStateOf(0) }
    var roundAnimSeq by remember { mutableIntStateOf(0) }

    LaunchedEffect(combat.round, combat.playerMana, combat.playerMaxMana, combat.playerSpellMana) {
        when {
            combat.round > prevManaRound -> {
                val unusedRegular = prevPlayerMana.coerceAtLeast(0)
                val gainedSpell = (combat.playerSpellMana - prevPlayerSpellMana).coerceAtLeast(0)
                val discarded = (unusedRegular - gainedSpell).coerceAtLeast(0)
                spentRegularIndices = IntRange.EMPTY
                spentSpellIndices = IntRange.EMPTY
                spendPulseProgress.snapTo(0f)
                conversionVisual = if (unusedRegular > 0 || gainedSpell > 0) {
                    ManaConversionVisual(
                        convertedToSpell = gainedSpell,
                        discardedExcess = discarded,
                        previousRegularRemaining = unusedRegular
                    )
                } else null
                roundAnimSeq++
                refillProgress.snapTo(0.08f)
                refillProgress.animateTo(1f, tween(durationMillis = 400))
            }
            combat.round == prevManaRound && (combat.playerMana < prevPlayerMana || combat.playerSpellMana < prevPlayerSpellMana) -> {
                spentRegularIndices = if (combat.playerMana < prevPlayerMana) {
                    combat.playerMana until prevPlayerMana
                } else IntRange.EMPTY
                spentSpellIndices = if (combat.playerSpellMana < prevPlayerSpellMana) {
                    combat.playerSpellMana until prevPlayerSpellMana
                } else IntRange.EMPTY
                spendAnimSeq++
            }
            combat.round == prevManaRound && combat.playerMana > prevPlayerMana -> {
                refillProgress.snapTo(0.45f)
                refillProgress.animateTo(1f, tween(durationMillis = 270))
            }
        }
        prevManaRound = combat.round
        prevPlayerMana = combat.playerMana
        prevPlayerSpellMana = combat.playerSpellMana
    }

    LaunchedEffect(spendAnimSeq) {
        if (spendAnimSeq > 0) {
            spendPulseProgress.snapTo(1f)
            spendPulseProgress.animateTo(0f, tween(durationMillis = 360))
            spentRegularIndices = IntRange.EMPTY
            spentSpellIndices = IntRange.EMPTY
        }
    }

    LaunchedEffect(roundAnimSeq) {
        if (roundAnimSeq > 0 && conversionVisual != null) {
            kotlinx.coroutines.delay(1060)
            conversionVisual = null
        }
    }

    // Drop target bounds in root coordinates
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var battleBoardBounds by remember { mutableStateOf(Rect.Zero) }
    var playerBenchBounds by remember { mutableStateOf(Rect.Zero) }
    var sharedBattlefieldBounds by remember { mutableStateOf(Rect.Zero) }
    val enemyAttackerBounds = remember { mutableStateMapOf<String, Rect>() }
    val enemyUnitBounds = remember { mutableStateMapOf<String, Rect>() }
    val playerUnitBounds = remember { mutableStateMapOf<String, Rect>() }
    val stackEntryBounds = remember { mutableStateMapOf<String, Rect>() }
    val lastStackCenterNorms = remember { mutableStateMapOf<String, Offset>() }
    var enemyNexusBounds by remember { mutableStateOf(Rect.Zero) }
    var playerNexusBounds by remember { mutableStateOf(Rect.Zero) }
    var playerDeckBounds by remember { mutableStateOf(Rect.Zero) }
    var enemyDeckBounds by remember { mutableStateOf(Rect.Zero) }
    var enemyHandBounds by remember { mutableStateOf(Rect.Zero) }
    val handCardBounds = remember { mutableStateMapOf<String, Rect>() }

    val activePlayerDraws = remember { mutableStateListOf<CardDrawAnimEvent>() }
    val activeEnemyDraws = remember { mutableStateListOf<EnemyDrawAnimEvent>() }
    var drawAnimSeq by remember { mutableIntStateOf(0) }
    var drawAnimInitialized by remember { mutableStateOf(false) }
    var prevHandIdsForDraw by remember { mutableStateOf<Set<String>>(emptySet()) }
    var prevDrawPileIdsForDraw by remember { mutableStateOf<Set<String>>(emptySet()) }
    var prevEnemyHandCountForDraw by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val boardDropPadPx = with(density) { 56.dp.toPx() }
    val benchDropPadPx = with(density) { 48.dp.toPx() }
    val targetHitPadPx = with(density) { 30.dp.toPx() }
    val cancelDragThresholdPx = with(density) { 44.dp.toPx() }
    val upwardPlayThresholdPx = with(density) { 52.dp.toPx() }
    val magneticLanePadPx = with(density) { 56.dp.toPx() }

    // Spell & Skill VFX + Combat Strike VFX event queues & snapshots
    val activeSpellVfx = remember { mutableStateListOf<SpellSkillVfxEvent>() }
    val activeCombatStrikes = remember { mutableStateListOf<CombatStrikeVfxEvent>() }
    var lastHandledStrikeBatchId by remember { mutableStateOf<String?>(null) }
    val lastKnownUnitNorms = remember { mutableStateMapOf<String, Offset>() }
    val lastCombatUnitCenterNorms = remember { mutableStateMapOf<String, Offset>() }
    var vfxSeq by remember { mutableIntStateOf(0) }
    var lastPlayerTargetHint by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var vfxTrackingInitialized by remember { mutableStateOf(false) }
    var prevSpellStackSnapshot by remember { mutableStateOf<List<SpellStackEntry>>(emptyList()) }
    var prevPlayerGraveyardSize by remember { mutableIntStateOf(0) }
    var prevEnemyGraveyardSize by remember { mutableIntStateOf(0) }
    var prevPlayerBoardIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var prevEnemyBoardIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val knownUnitNames = remember { mutableStateMapOf<String, String>() }
    var prevAttackingUnitIdsSnapshot by remember { mutableStateOf<List<String>>(emptyList()) }
    var prevPlayerBoardSnapshot by remember { mutableStateOf<List<UnitOnBoard>>(emptyList()) }
    var prevEnemyBoardSnapshot by remember { mutableStateOf<List<UnitOnBoard>>(emptyList()) }

    LaunchedEffect(combat.playerHand, combat.playerDrawPile.size, combat.enemyHandCount) {
        val currentHandIds = combat.playerHand.map { it.instanceId }.toSet()
        handCardBounds.keys.retainAll(currentHandIds)
        val currentDrawPileIds = combat.playerDrawPile.map { it.instanceId }.toSet()

        if (!drawAnimInitialized) {
            drawAnimInitialized = true
            prevHandIdsForDraw = currentHandIds
            prevDrawPileIdsForDraw = currentDrawPileIds
            prevEnemyHandCountForDraw = combat.enemyHandCount
            if (combat.round == 1 && combat.playerHand.isNotEmpty() && combat.phase != CombatPhase.GAME_OVER) {
                combat.playerHand.take(5).forEachIndexed { idx, handCard ->
                    drawAnimSeq++
                    activePlayerDraws += CardDrawAnimEvent(
                        id = "draw_${drawAnimSeq}_${handCard.instanceId}",
                        handCard = handCard,
                        effectiveCost = combat.effectivePlayCost(handCard),
                        playable = combat.canPlayCard(handCard),
                        isFleeting = combat.effectiveIsFleeting(handCard),
                        isLeveledUp = handCard.template.isChampion && combat.leveledUpPlayerChampionIds.contains(handCard.template.id),
                        isLevel3 = handCard.template.id == "card_mordekaiser" && combat.mordekaiserLv3Unlocked,
                        extraPowerBonus = if (handCard.isLurker()) {
                            combat.playerLurkBonus
                        } else 0,
                        spellSpeedOverride = combat.effectiveSpellSpeed(handCard.template),
                        fromDeck = !handCard.isCreated,
                        delayMs = idx * 95L,
                        isOpeningHand = true
                    )
                }
            }
            return@LaunchedEffect
        }

        val newlyAddedCards = combat.playerHand.filter { it.instanceId !in prevHandIdsForDraw }
        if (newlyAddedCards.isNotEmpty() && combat.phase != CombatPhase.GAME_OVER) {
            newlyAddedCards.take(5).forEachIndexed { idx, handCard ->
                val fromDeck = handCard.instanceId in prevDrawPileIdsForDraw || !handCard.isCreated
                drawAnimSeq++
                activePlayerDraws += CardDrawAnimEvent(
                    id = "draw_${drawAnimSeq}_${handCard.instanceId}",
                    handCard = handCard,
                    effectiveCost = combat.effectivePlayCost(handCard),
                    playable = combat.canPlayCard(handCard),
                    isFleeting = combat.effectiveIsFleeting(handCard),
                    isLeveledUp = handCard.template.isChampion && combat.leveledUpPlayerChampionIds.contains(handCard.template.id),
                    isLevel3 = handCard.template.id == "card_mordekaiser" && combat.mordekaiserLv3Unlocked,
                    extraPowerBonus = if (handCard.isLurker()) {
                        combat.playerLurkBonus
                    } else 0,
                    spellSpeedOverride = combat.effectiveSpellSpeed(handCard.template),
                    fromDeck = fromDeck,
                    delayMs = idx * 135L,
                    isOpeningHand = false
                )
            }
            while (activePlayerDraws.size > 6) {
                activePlayerDraws.removeAt(0)
            }
        }

        val enemyDelta = combat.enemyHandCount - prevEnemyHandCountForDraw
        if (enemyDelta > 0 && combat.phase != CombatPhase.GAME_OVER) {
            repeat(enemyDelta.coerceAtMost(4)) { idx ->
                drawAnimSeq++
                activeEnemyDraws += EnemyDrawAnimEvent(
                    id = "enemy_draw_${drawAnimSeq}_$idx",
                    delayMs = idx * 125L
                )
            }
            while (activeEnemyDraws.size > 5) {
                activeEnemyDraws.removeAt(0)
            }
        }

        if (combat.phase == CombatPhase.GAME_OVER) {
            activePlayerDraws.clear()
            activeEnemyDraws.clear()
        }

        prevHandIdsForDraw = currentHandIds
        prevDrawPileIdsForDraw = currentDrawPileIds
        prevEnemyHandCountForDraw = combat.enemyHandCount
    }

    fun rectCenterToNorm(rect: Rect?): Offset? {
        if (rect == null || rect == Rect.Zero || rootSize.width <= 0 || rootSize.height <= 0) return null
        val localCenter = rect.center - rootOrigin
        return Offset(
            x = (localCenter.x / rootSize.width.toFloat()).coerceIn(0.05f, 0.95f),
            y = (localCenter.y / rootSize.height.toFloat()).coerceIn(0.05f, 0.95f)
        )
    }

    fun resolveSingleTargetNorm(rawId: String): Offset? {
        if (rootSize.width <= 0 || rootSize.height <= 0) return null
        val rect = when (rawId) {
            "ENEMY_NEXUS", "NEXUS" -> enemyNexusBounds.takeIf { it != Rect.Zero }
            "PLAYER_NEXUS" -> playerNexusBounds.takeIf { it != Rect.Zero }
            else -> enemyUnitBounds[rawId] ?: playerUnitBounds[rawId]
        } ?: return null
        return rectCenterToNorm(rect)
    }

    fun resolveTargetNorms(card: CardTemplate, targetUnitId: String?): Pair<Offset?, List<Offset>> {
        val effectiveId = targetUnitId ?: when {
            CombatEngine.isBurstDirectNexusDamageSpell(card) ||
                card.targeting.scope == EffectScope.ENEMY_NEXUS ||
                card.targeting.scope == EffectScope.ALL_ENEMIES -> "ENEMY_NEXUS"
            else -> null
        }
        if (effectiveId == null || rootSize.width <= 0 || rootSize.height <= 0) return null to emptyList()
        val parts = effectiveId.split("|", ",").map { it.trim() }.filter {
            it.isNotBlank() &&
                it != "card_thuong_vu_huyet_sac" &&
                it != "card_ho_mau" &&
                it != "card_thuy_trieu_mau"
        }
        val offsets = parts.mapNotNull { part -> resolveSingleTargetNorm(part) }
        return when {
            offsets.isEmpty() -> null to emptyList()
            card.effectType == CardEffectType.ACQUIRED_TASTE_CAPTURE && offsets.size == 1 -> {
                val tahmNorm = combat.playerBoard
                    .filter { it.template.id == "card_tahm_kench" }
                    .sortedWith(compareByDescending<UnitOnBoard> { it.isLeveledUp }.thenByDescending { it.health })
                    .firstOrNull()
                    ?.let { resolveSingleTargetNorm(it.instanceId) }
                offsets.first() to listOfNotNull(tahmNorm)
            }
            (card.effectType == CardEffectType.SINGLE_COMBAT_STRIKE ||
                card.effectType == CardEffectType.MORDEKAISER_DEATH_REALM ||
                card.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
                card.effectType == CardEffectType.THUY_TRIEU_MAU) && offsets.size >= 2 ->
                offsets.last() to offsets.dropLast(1)
            card.effectType == CardEffectType.VLADIMIR_ATTACK_SKILL ->
                offsets.first() to (offsets.drop(1) + listOfNotNull(resolveSingleTargetNorm("ENEMY_NEXUS")))
            else -> offsets.first() to offsets.drop(1)
        }
    }

    fun resolveSpellResultLabel(card: CardTemplate, sourceIsPlayer: Boolean): String? = when (card.effectType) {
        CardEffectType.DEAL_DAMAGE_ANY,
        CardEffectType.FINAL_SPARK_DAMAGE,
        CardEffectType.DEAL_DAMAGE_NEXUS,
        CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS,
        CardEffectType.ICE_SHARD_DAMAGE,
        CardEffectType.CANNON_BARRAGE_SKILL,
        CardEffectType.GLACIAL_STORM_SKILL,
        CardEffectType.WINGS_OF_CRYOPHOENIX,
        CardEffectType.VLADIMIR_CRIMSON_PACT,
        CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL,
        CardEffectType.THUONG_VU_HUYET_SAC,
        CardEffectType.THUY_TRIEU_MAU,
        CardEffectType.VLADIMIR_CHAMPION_SPELL,
        CardEffectType.XIN_ZHAO_SPELL_STAGE_1,
        CardEffectType.XIN_ZHAO_SPELL_STAGE_2,
        CardEffectType.XIN_ZHAO_SKILL_4STAR -> {
            val dmg = CombatEngine.calculateFinalDamage(
                baseDamage = maxOf(1, card.effectValue),
                card = card,
                state = combat,
                sourceIsPlayer = sourceIsPlayer
            )
            "-$dmg"
        }
        CardEffectType.DRAIN,
        CardEffectType.VILE_FEAST -> "HÚT ${maxOf(1, card.effectValue)}"
        CardEffectType.MISTS_CALL -> "HỒI SINH"
        CardEffectType.FROSTBITE_TARGET,
        CardEffectType.FROSTBITE_TWO,
        CardEffectType.SUCCUMB_TO_THE_COLD,
        CardEffectType.BURIED_IN_ICE,
        CardEffectType.ENTOMB_UNIT,
        CardEffectType.ANIVIA_CHAMPION_SPELL -> "ĐÓNG BĂNG"
        CardEffectType.STUN_TARGET,
        CardEffectType.XIN_ZHAO_SPELL_STAGE_3 -> "CHOÁNG"
        CardEffectType.RECALL_OR_STUN -> "THU VỀ"
        CardEffectType.DEATH_MARK_TRANSFER -> "TỬ ẤN"
        CardEffectType.DAWN_AND_DUSK,
        CardEffectType.EXACT_COPY_ALLY -> "NHÂN BẢN"
        CardEffectType.GIVE_BARRIER_AND_DRAW,
        CardEffectType.LUX_CHAMPION_SPELL -> "KHIÊN PHÉP"
        CardEffectType.FOR_DEMACIA_BUFF -> "+3|+3"
        CardEffectType.RALLY,
        CardEffectType.RALLY_AND_SHIELD -> "TẤN CÔNG MỚI"
        CardEffectType.MAU_TRONG_NUOC -> "-1 & CÔNG"
        CardEffectType.KIET_SUC -> "-2|-0"
        CardEffectType.CAT_LUN -> "-4/-1"
        CardEffectType.SINGLE_COMBAT_STRIKE -> "ĐẤU TAY ĐÔI"
        CardEffectType.MORDEKAISER_DEATH_REALM -> "TỬ VONG"
        CardEffectType.GRANT_DEATHLESS_ALLY -> "BẤT TỬ"
        else -> when (card.id) {
            "card_nghe_nhan" -> "THU VỀ"
            "card_tiana_crownguard" -> "TẤN CÔNG MỚI"
            "card_icevale_archer" -> "ĐÓNG BĂNG"
            "card_bay_dan_quai_sung" -> "-1|-0"
            "card_flame_eyed_caprine", "card_crystal_stormbird" -> "-${maxOf(1, card.effectValue)}"
            else -> null
        }
    }

    LaunchedEffect(
        combat.spellStack,
        combat.playerGraveyard.size,
        combat.enemyGraveyard.size,
        combat.playerBoard,
        combat.enemyBoard,
        combat.attackingUnitIds,
        combat.lastCombatStrikeBatch
    ) {
        val currentPlayerIds = combat.playerBoard.map { it.instanceId }.toSet()
        val currentEnemyIds = combat.enemyBoard.map { it.instanceId }.toSet()

        if (!vfxTrackingInitialized) {
            combat.playerBoard.forEach {
                knownUnitNames[it.instanceId] = it.template.name
                resolveSingleTargetNorm(it.instanceId)?.let { norm -> lastKnownUnitNorms[it.instanceId] = norm }
            }
            combat.enemyBoard.forEach {
                knownUnitNames[it.instanceId] = it.template.name
                resolveSingleTargetNorm(it.instanceId)?.let { norm -> lastKnownUnitNorms[it.instanceId] = norm }
            }
            lastHandledStrikeBatchId = combat.lastCombatStrikeBatch?.batchId
            prevSpellStackSnapshot = combat.spellStack
            prevPlayerGraveyardSize = combat.playerGraveyard.size
            prevEnemyGraveyardSize = combat.enemyGraveyard.size
            prevPlayerBoardIds = currentPlayerIds
            prevEnemyBoardIds = currentEnemyIds
            prevAttackingUnitIdsSnapshot = combat.attackingUnitIds
            prevPlayerBoardSnapshot = combat.playerBoard
            prevEnemyBoardSnapshot = combat.enemyBoard
            vfxTrackingInitialized = true
            return@LaunchedEffect
        }

        val strikeBatch = combat.lastCombatStrikeBatch
        if (strikeBatch != null && strikeBatch.batchId != lastHandledStrikeBatchId) {
            lastHandledStrikeBatchId = strikeBatch.batchId
            strikeBatch.strikes.forEach { strike ->
                val isCombatStrike = strike.strikeType != CombatStrikeType.NON_COMBAT_STRIKE
                val atkNorm = (if (isCombatStrike) lastCombatUnitCenterNorms[strike.attackerId] else null)
                    ?: resolveSingleTargetNorm(strike.attackerId)
                    ?: lastKnownUnitNorms[strike.attackerId]
                    ?: Offset(0.50f, if (strike.attackerIsPlayer) 0.62f else 0.36f)
                val tgtNorm = when (strike.targetId) {
                    "ENEMY_NEXUS", "PLAYER_NEXUS" -> resolveSingleTargetNorm(strike.targetId)
                        ?: Offset(0.14f, if (strike.attackerIsPlayer) 0.22f else 0.78f)
                    else -> (if (isCombatStrike) lastCombatUnitCenterNorms[strike.targetId] else null)
                        ?: resolveSingleTargetNorm(strike.targetId)
                        ?: lastKnownUnitNorms[strike.targetId]
                        ?: Offset(0.50f, if (strike.attackerIsPlayer) 0.36f else 0.62f)
                }
                val nexusNorm = resolveSingleTargetNorm(
                    if (strike.attackerIsPlayer) "ENEMY_NEXUS" else "PLAYER_NEXUS"
                ) ?: Offset(0.14f, if (strike.attackerIsPlayer) 0.22f else 0.78f)
                vfxSeq++
                activeCombatStrikes += CombatStrikeVfxEvent(
                    id = "strike_${vfxSeq}_${strike.strikeId}",
                    entry = strike,
                    attackerNorm = atkNorm,
                    targetNorm = tgtNorm,
                    enemyNexusNorm = nexusNorm
                )
            }
            while (activeCombatStrikes.size > 12) {
                activeCombatStrikes.removeAt(0)
            }
            if (combat.attackingUnitIds.isEmpty()) {
                lastCombatUnitCenterNorms.clear()
            }
        } else if (combat.attackingUnitIds.isEmpty() && lastCombatUnitCenterNorms.isNotEmpty()) {
            lastCombatUnitCenterNorms.clear()
        }

        val currentStackIds = combat.spellStack.map { it.id }.toSet()
        val resolvedFromStack = prevSpellStackSnapshot
            .filterNot { it.id in currentStackIds }
            .reversed()

        val handledPlayerIds = mutableMapOf<String, Int>()
        val handledEnemyIds = mutableMapOf<String, Int>()
        val newEvents = mutableListOf<SpellSkillVfxEvent>()

        resolvedFromStack.forEach { entry ->
            val targetMap = if (entry.sourceIsPlayer) handledPlayerIds else handledEnemyIds
            targetMap[entry.card.id] = (targetMap[entry.card.id] ?: 0) + 1
            vfxSeq++
            if (entry.card.effectType == CardEffectType.VLADIMIR_ATTACK_SKILL) {
                val allyIds = entry.targetUnitId
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                val candidateBoard = (if (entry.sourceIsPlayer) {
                    combat.playerBoard + prevPlayerBoardSnapshot
                } else {
                    combat.enemyBoard + prevEnemyBoardSnapshot
                }).distinctBy { it.instanceId }
                val attackingOrder = prevAttackingUnitIdsSnapshot.ifEmpty { combat.attackingUnitIds }
                val firstAllyIdx = allyIds.firstOrNull()?.let { attackingOrder.indexOf(it) } ?: -1
                val vladUnit = candidateBoard
                    .filter { it.template.id == "card_vladimir" && it.isLeveledUp }
                    .let { vlads ->
                        if (firstAllyIdx > 0) {
                            vlads.filter { u ->
                                val idx = attackingOrder.indexOf(u.instanceId)
                                idx in 0 until firstAllyIdx
                            }.maxByOrNull { attackingOrder.indexOf(it.instanceId) }
                                ?: vlads.firstOrNull()
                        } else {
                            vlads.firstOrNull()
                        }
                    }
                val casterCenterNorm = vladUnit?.let { resolveSingleTargetNorm(it.instanceId) ?: lastKnownUnitNorms[it.instanceId] }
                val allyDrainOriginNorms = allyIds.mapNotNull { resolveSingleTargetNorm(it) ?: lastKnownUnitNorms[it] }
                val allyTargetNames = allyIds.mapNotNull { id ->
                    knownUnitNames[id] ?: candidateBoard.find { it.instanceId == id }?.template?.name
                }
                val allyDrainAmount = CombatEngine.calculateFinalDamage(
                    baseDamage = maxOf(1, entry.card.effectValue),
                    card = entry.card,
                    state = combat,
                    sourceIsPlayer = entry.sourceIsPlayer,
                    extraBonus = entry.damageBonus
                )
                val enemyNexusId = if (entry.sourceIsPlayer) "ENEMY_NEXUS" else "PLAYER_NEXUS"
                val receiverNexusId = if (entry.sourceIsPlayer) "PLAYER_NEXUS" else "ENEMY_NEXUS"
                newEvents += SpellSkillVfxEvent(
                    id = "vfx_${vfxSeq}_${entry.card.id}",
                    card = entry.card,
                    sourceIsPlayer = entry.sourceIsPlayer,
                    targetCenterNorm = resolveSingleTargetNorm(enemyNexusId),
                    extraTargetNorms = allyDrainOriginNorms,
                    isSkill = true,
                    casterCenterNorm = casterCenterNorm,
                    allyDrainOriginNorms = allyDrainOriginNorms,
                    allyTargetNames = allyTargetNames,
                    allyDrainAmount = allyDrainAmount,
                    receiverNexusNorm = resolveSingleTargetNorm(receiverNexusId)
                )
            } else if (entry.card.effectType == CardEffectType.TOC_HANH_HU_KHONG) {
                val (primaryNorm, extraNorms) = resolveTargetNorms(entry.card, entry.targetUnitId)
                val fallbackDeadTargetNorm = entry.targetUnitId
                    ?.split("|", ",")
                    ?.firstOrNull { it.isNotBlank() }
                    ?.let { lastKnownUnitNorms[it] }
                val casterBoard = if (entry.sourceIsPlayer) combat.playerBoard else combat.enemyBoard
                val rekSaiUnit = casterBoard.firstOrNull { it.template.id == "card_reksai" }
                val rekSaiOriginNorm = rekSaiUnit?.let {
                    resolveSingleTargetNorm(it.instanceId) ?: lastKnownUnitNorms[it.instanceId]
                } ?: if (entry.sourceIsPlayer) {
                    rectCenterToNorm(playerDeckBounds) ?: rectCenterToNorm(playerBenchBounds) ?: Offset(0.42f, 0.77f)
                } else {
                    rectCenterToNorm(enemyDeckBounds) ?: Offset(0.42f, 0.23f)
                }
                val rekSaiDmg = rekSaiUnit?.effectivePower?.takeIf { it > 0 }
                newEvents += SpellSkillVfxEvent(
                    id = "vfx_${vfxSeq}_${entry.card.id}",
                    card = entry.card,
                    sourceIsPlayer = entry.sourceIsPlayer,
                    targetCenterNorm = primaryNorm ?: fallbackDeadTargetNorm,
                    extraTargetNorms = extraNorms,
                    isSkill = entry.card.spellSpeed == SpellSpeed.SKILL,
                    casterCenterNorm = rekSaiOriginNorm,
                    casterUnitId = rekSaiUnit?.instanceId,
                    casterIsLeveledUp = rekSaiUnit?.isLeveledUp
                        ?: (entry.sourceIsPlayer && combat.leveledUpPlayerChampionIds.contains("card_reksai")),
                    targetResultLabel = rekSaiDmg?.let { "-$it" }
                )
            } else {
                val (primaryNorm, extraNorms) = resolveTargetNorms(entry.card, entry.targetUnitId)
                val fallbackDeadTargetNorm = entry.targetUnitId
                    ?.split("|", ",")
                    ?.firstOrNull { it.isNotBlank() }
                    ?.let { lastKnownUnitNorms[it] }
                val stackOriginNorm = lastStackCenterNorms.remove(entry.id)
                    ?: rectCenterToNorm(stackEntryBounds[entry.id])
                newEvents += SpellSkillVfxEvent(
                    id = "vfx_${vfxSeq}_${entry.card.id}",
                    card = entry.card,
                    sourceIsPlayer = entry.sourceIsPlayer,
                    targetCenterNorm = primaryNorm ?: fallbackDeadTargetNorm,
                    extraTargetNorms = extraNorms,
                    isSkill = entry.card.spellSpeed == SpellSpeed.SKILL,
                    casterCenterNorm = stackOriginNorm,
                    targetResultLabel = resolveSpellResultLabel(entry.card, entry.sourceIsPlayer)
                )
            }
        }

        val safePlayerStart = prevPlayerGraveyardSize.coerceAtMost(combat.playerGraveyard.size)
        if (combat.playerGraveyard.size > safePlayerStart) {
            combat.playerGraveyard.subList(safePlayerStart, combat.playerGraveyard.size).forEach { card ->
                if (card.type == CardType.SPELL || card.type == CardType.CURSE) {
                    val remainingSkip = handledPlayerIds[card.id] ?: 0
                    if (remainingSkip > 0) {
                        handledPlayerIds[card.id] = remainingSkip - 1
                    } else {
                        val hintTarget = lastPlayerTargetHint?.takeIf { it.first == card.id }?.second
                        if (lastPlayerTargetHint?.first == card.id) {
                            lastPlayerTargetHint = null
                        }
                        vfxSeq++
                        val (primaryNorm, extraNorms) = resolveTargetNorms(card, hintTarget)
                        val fallbackDeadTargetNorm = hintTarget?.let { lastKnownUnitNorms[it] }
                        newEvents += SpellSkillVfxEvent(
                            id = "vfx_${vfxSeq}_${card.id}",
                            card = card,
                            sourceIsPlayer = true,
                            targetCenterNorm = primaryNorm ?: fallbackDeadTargetNorm,
                            extraTargetNorms = extraNorms,
                            isSkill = card.spellSpeed == SpellSpeed.SKILL,
                            targetResultLabel = resolveSpellResultLabel(card, sourceIsPlayer = true)
                        )
                    }
                }
            }
        }

        val safeEnemyStart = prevEnemyGraveyardSize.coerceAtMost(combat.enemyGraveyard.size)
        if (combat.enemyGraveyard.size > safeEnemyStart) {
            combat.enemyGraveyard.subList(safeEnemyStart, combat.enemyGraveyard.size).forEach { card ->
                if (card.type == CardType.SPELL || card.type == CardType.CURSE) {
                    val remainingSkip = handledEnemyIds[card.id] ?: 0
                    if (remainingSkip > 0) {
                        handledEnemyIds[card.id] = remainingSkip - 1
                    } else {
                        vfxSeq++
                        val inferredEnemySpellTargetNorm = when {
                            card.targeting.scope == EffectScope.ENEMY_NEXUS ||
                                card.targeting.scope == EffectScope.ALL_ENEMIES ->
                                resolveSingleTargetNorm("PLAYER_NEXUS") ?: Offset(0.50f, 0.78f)
                            card.targeting.targetSide == TargetSide.ALLY ->
                                combat.enemyBoard.firstOrNull()?.let { resolveSingleTargetNorm(it.instanceId) }
                                    ?: Offset(0.50f, 0.24f)
                            else ->
                                combat.playerBoard.maxByOrNull { it.power + it.health }
                                    ?.let { resolveSingleTargetNorm(it.instanceId) }
                                    ?: Offset(0.50f, 0.74f)
                        }
                        newEvents += SpellSkillVfxEvent(
                            id = "vfx_${vfxSeq}_${card.id}",
                            card = card,
                            sourceIsPlayer = false,
                            targetCenterNorm = inferredEnemySpellTargetNorm,
                            isSkill = card.spellSpeed == SpellSpeed.SKILL,
                            targetResultLabel = resolveSpellResultLabel(card, sourceIsPlayer = false)
                        )
                    }
                }
            }
        }

        val onSummonSkillCardIds = setOf(
            "card_crystal_stormbird",
            "card_flame_eyed_caprine",
            "card_rhasa",
            "card_rumul",
            "card_icevale_archer",
            "card_nghe_nhan",
            "card_tiana_crownguard",
            "card_shadow_assassin"
        )
        combat.playerBoard
            .filter { it.instanceId !in prevPlayerBoardIds && it.template.id in onSummonSkillCardIds }
            .forEach { u ->
                val hintTargetId = lastPlayerTargetHint?.takeIf { it.first == u.template.id }?.second
                if (lastPlayerTargetHint?.first == u.template.id) {
                    lastPlayerTargetHint = null
                }
                val unitNorm = resolveSingleTargetNorm(u.instanceId)
                val targetNorm = hintTargetId?.let { resolveSingleTargetNorm(it) ?: lastKnownUnitNorms[it] } ?: unitNorm
                vfxSeq++
                newEvents += SpellSkillVfxEvent(
                    id = "vfx_${vfxSeq}_${u.template.id}",
                    card = u.template,
                    sourceIsPlayer = true,
                    targetCenterNorm = targetNorm,
                    casterCenterNorm = if (targetNorm != unitNorm) unitNorm else null,
                    isSkill = true,
                    targetResultLabel = resolveSpellResultLabel(u.template, sourceIsPlayer = true)
                )
            }
        combat.enemyBoard
            .filter { it.instanceId !in prevEnemyBoardIds && it.template.id in onSummonSkillCardIds }
            .forEach { u ->
                vfxSeq++
                newEvents += SpellSkillVfxEvent(
                    id = "vfx_${vfxSeq}_${u.template.id}",
                    card = u.template,
                    sourceIsPlayer = false,
                    targetCenterNorm = resolveSingleTargetNorm(u.instanceId),
                    isSkill = true,
                    targetResultLabel = resolveSpellResultLabel(u.template, sourceIsPlayer = false)
                )
            }

        if (newEvents.isNotEmpty()) {
            // Merge rapid identical multi-cast bursts (e.g. 6x Cannon Barrage on same target) into staggered burst shots
            val groupedEvents = mutableListOf<SpellSkillVfxEvent>()
            newEvents.forEach { ev ->
                val matchIdx = groupedEvents.indexOfLast { prev ->
                    prev.card.id == ev.card.id &&
                        prev.sourceIsPlayer == ev.sourceIsPlayer &&
                        prev.targetCenterNorm == ev.targetCenterNorm &&
                        prev.extraTargetNorms == ev.extraTargetNorms &&
                        ev.card.effectType != CardEffectType.VLADIMIR_ATTACK_SKILL
                }
                if (matchIdx >= 0) {
                    val prev = groupedEvents[matchIdx]
                    groupedEvents[matchIdx] = prev.copy(repeatCount = (prev.repeatCount + ev.repeatCount).coerceAtMost(6))
                } else {
                    groupedEvents += ev
                }
            }
            activeSpellVfx.addAll(groupedEvents)
            while (activeSpellVfx.size > 6) {
                activeSpellVfx.removeAt(0)
            }
        }

        combat.spellStack.forEach { entry ->
            rectCenterToNorm(stackEntryBounds[entry.id])?.let { norm ->
                lastStackCenterNorms[entry.id] = norm
            }
        }
        combat.playerBoard.forEach { u ->
            knownUnitNames[u.instanceId] = u.template.name
            resolveSingleTargetNorm(u.instanceId)?.let { norm ->
                lastKnownUnitNorms[u.instanceId] = norm
                if (combat.attackingUnitIds.isNotEmpty()) {
                    lastCombatUnitCenterNorms[u.instanceId] = norm
                }
            }
        }
        combat.enemyBoard.forEach { u ->
            knownUnitNames[u.instanceId] = u.template.name
            resolveSingleTargetNorm(u.instanceId)?.let { norm ->
                lastKnownUnitNorms[u.instanceId] = norm
                if (combat.attackingUnitIds.isNotEmpty()) {
                    lastCombatUnitCenterNorms[u.instanceId] = norm
                }
            }
        }
        prevSpellStackSnapshot = combat.spellStack
        prevPlayerGraveyardSize = combat.playerGraveyard.size
        prevEnemyGraveyardSize = combat.enemyGraveyard.size
        prevPlayerBoardIds = currentPlayerIds
        prevEnemyBoardIds = currentEnemyIds
        prevAttackingUnitIdsSnapshot = combat.attackingUnitIds
        prevPlayerBoardSnapshot = combat.playerBoard
        prevEnemyBoardSnapshot = combat.enemyBoard
    }

    LaunchedEffect(combat.attackingUnitIds) {
        val activeSet = combat.attackingUnitIds.toSet()
        enemyAttackerBounds.keys.retainAll(activeSet)
    }

    BackHandler {
        when {
            activeDrag != null -> activeDrag = null
            pendingHuyetThuatSubSpell != null -> {
                pendingHuyetThuatSubSpell = null
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
            }
            pendingHuyetThuatCard != null -> {
                pendingHuyetThuatCard = null
                pendingHuyetThuatSubSpell = null
                thuyTrieuPickingFinalTarget = false
            }
            pendingReplaceCard != null || pendingTargetCard != null -> {
                pendingReplaceCard = null
                pendingReplaceUnitId = null
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
            }
            combat.selectedAttackerForChallenger != null -> onSelectChallengerAttacker(null)
            showForfeitConfirm -> showForfeitConfirm = false
            showManaDetailDialog -> showManaDetailDialog = false
            showEmotePicker -> showEmotePicker = false
            showGraveyardDialog -> showGraveyardDialog = false
            showMatchInfoDialog -> showMatchInfoDialog = false
            inspectedHandCard != null -> inspectedHandCard = null
            isHandExpanded -> isHandExpanded = false
            inspectedUnit != null -> inspectedUnit = null
            inspectedStackEntry != null -> inspectedStackEntry = null
            showPowerInfo -> showPowerInfo = false
            else -> showForfeitConfirm = true
        }
    }

    val latestCombat by rememberUpdatedState(combat)

    val dispatchTargetedCard: (HandCardInstance, String?, String?) -> Unit = { card, targetId, replaceUnitId ->
        val c = latestCombat
        if (dispatchedPlayInstanceId != card.instanceId && c.canPlayCard(card)) {
            dispatchedPlayInstanceId = card.instanceId
            lastPlayerTargetHint = if (card.template.effectType == CardEffectType.HUYET_THUAT_CHOICE && targetId != null) {
                val sep = targetId.indexOf('|')
                if (sep >= 0) targetId.substring(0, sep) to targetId.substring(sep + 1)
                else targetId to null
            } else {
                card.template.id to targetId
            }
            onPlayCardWithReplacement(card.instanceId, targetId, replaceUnitId)
        }
    }

    val triggerCardPlayOrTargeting: (HandCardInstance, Offset?) -> Unit = { card, pointer ->
        val c = latestCombat
        if (c.requiresBoardReplacement(card)) {
            pendingReplaceCard = card
            pendingReplaceUnitId = null
            pendingTargetCard = null
            pendingFirstUnitId = null
            pendingMultiAllyIds = emptyList()
            thuyTrieuPickingFinalTarget = false
            pendingHuyetThuatCard = null
            pendingHuyetThuatSubSpell = null
        } else {
            val enemyTargets = c.enemyBoard.filter { it.template.type != CardType.LANDMARK }
            val allyTargets = c.playerBoard.filter { it.template.type != CardType.LANDMARK }
            val hitEnemyId = pointer?.let { ptr ->
                enemyUnitBounds.entries.firstOrNull { (id, rect) ->
                    enemyTargets.any { it.instanceId == id } && rect.inflate(targetHitPadPx).contains(ptr)
                }?.key
            }
            val hitAllyId = pointer?.let { ptr ->
                playerUnitBounds.entries.firstOrNull { (id, rect) ->
                    allyTargets.any { it.instanceId == id } && rect.inflate(targetHitPadPx).contains(ptr)
                }?.key
            }
            val hitEnemyNexus = pointer != null && enemyNexusBounds.inflate(targetHitPadPx).contains(pointer)
            val hitPlayerNexus = pointer != null && playerNexusBounds.inflate(targetHitPadPx).contains(pointer)

            val spec = card.template.targeting
            val (validEnemyIds, validAllyIds) = CombatEngine.getValidSpellTargetIds(c, card)
            val validHitEnemyId = hitEnemyId?.takeIf { it in validEnemyIds }
            val validHitAllyId = hitAllyId?.takeIf { it in validAllyIds }

            when {
                card.template.effectType == CardEffectType.HUYET_THUAT_CHOICE -> {
                    pendingHuyetThuatCard = card
                    pendingHuyetThuatSubSpell = null
                    pendingTargetCard = null
                    pendingFirstUnitId = null
                    pendingMultiAllyIds = emptyList()
                    thuyTrieuPickingFinalTarget = false
                }
                card.template.effectType == CardEffectType.THUY_TRIEU_MAU -> {
                    when {
                        hitEnemyNexus -> dispatchTargetedCard(card, "|ENEMY_NEXUS", null)
                        hitPlayerNexus -> dispatchTargetedCard(card, "|PLAYER_NEXUS", null)
                        validHitEnemyId != null -> dispatchTargetedCard(card, "|$validHitEnemyId", null)
                        validAllyIds.isEmpty() && validHitAllyId == null ->
                            dispatchTargetedCard(card, "|ENEMY_NEXUS", null)
                        validHitAllyId != null -> {
                            pendingTargetCard = card
                            pendingMultiAllyIds = listOf(validHitAllyId)
                            pendingFirstUnitId = null
                            thuyTrieuPickingFinalTarget = false
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingMultiAllyIds = emptyList()
                            pendingFirstUnitId = null
                            thuyTrieuPickingFinalTarget = false
                        }
                    }
                }
                CombatEngine.isBurstDirectNexusDamageSpell(card.template) -> {
                    // Bài phép Siêu Tốc gây sát thương lên Nhà Chính: thi triển ngay lập tức không cần chọn mục tiêu
                    dispatchTargetedCard(card, "ENEMY_NEXUS", null)
                }
                !spec.requiresManualTarget -> {
                    dispatchTargetedCard(card, null, null)
                }
                spec.targetType == TargetType.UNIT_OR_NEXUS -> {
                    when {
                        hitEnemyNexus && (spec.targetSide == TargetSide.ENEMY || spec.targetSide == TargetSide.ANY) ->
                            dispatchTargetedCard(card, "ENEMY_NEXUS", null)
                        hitPlayerNexus && (spec.targetSide == TargetSide.ALLY || spec.targetSide == TargetSide.ANY) ->
                            dispatchTargetedCard(card, "PLAYER_NEXUS", null)
                        validHitEnemyId != null -> dispatchTargetedCard(card, validHitEnemyId, null)
                        validHitAllyId != null -> dispatchTargetedCard(card, validHitAllyId, null)
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.SPELL_STACK -> {
                    val deniableEntries = c.spellStack.filter { CombatEngine.isDeniableStackEntry(c, it) }
                    val hitStackEntryId = pointer?.let { ptr ->
                        stackEntryBounds.entries.firstOrNull { (id, rect) ->
                            deniableEntries.any { it.id == id } && rect.inflate(targetHitPadPx).contains(ptr)
                        }?.key
                    }
                    when {
                        deniableEntries.isEmpty() -> {
                            dragWarningText = "Cần có Phép Nhanh, Phép Chậm hoặc Kỹ Năng trên hàng chờ!"
                        }
                        hitStackEntryId != null -> dispatchTargetedCard(card, hitStackEntryId, null)
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                card.template.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                    when {
                        validAllyIds.isEmpty() || validEnemyIds.isEmpty() -> {
                            dispatchTargetedCard(card, null, null)
                        }
                        validHitEnemyId != null -> {
                            dispatchTargetedCard(card, "|$validHitEnemyId", null)
                        }
                        validHitAllyId != null -> {
                            pendingTargetCard = card
                            pendingMultiAllyIds = listOf(validHitAllyId)
                            pendingFirstUnitId = null
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingMultiAllyIds = emptyList()
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT_PAIR -> {
                    when {
                        validAllyIds.isEmpty() || validEnemyIds.isEmpty() -> {
                            if (spec.allowFewerTargets || card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = when (card.template.effectType) {
                                    CardEffectType.SACRIFICE_DAMAGE -> "Cần ít nhất 1 đồng minh và 1 kẻ địch!"
                                    CardEffectType.DEATH_MARK_TRANSFER -> "Cần ít nhất 1 đồng minh Cảm Tử và 1 kẻ địch!"
                                    else -> "Cần ít nhất 1 đồng minh và 1 kẻ địch để Đấu Tay Đôi!"
                                }
                            }
                        }
                        validHitAllyId != null -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = validHitAllyId
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ALLY && spec.targetCount >= 2 -> {
                    when {
                        validAllyIds.isEmpty() -> {
                            if (spec.allowFewerTargets) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = "Cần ít nhất 2 đồng minh trên bàn!"
                            }
                        }
                        validAllyIds.size < 2 && !spec.allowFewerTargets -> {
                            dragWarningText = "Cần ít nhất 2 đồng minh trên bàn!"
                        }
                        validAllyIds.size == 1 && spec.allowFewerTargets -> {
                            if (validHitAllyId != null) {
                                dispatchTargetedCard(card, validHitAllyId, null)
                            } else {
                                pendingTargetCard = card
                                pendingFirstUnitId = null
                            }
                        }
                        validHitAllyId != null -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = validHitAllyId
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ALLY -> {
                    when {
                        validHitAllyId != null -> dispatchTargetedCard(card, validHitAllyId, null)
                        validAllyIds.isEmpty() -> {
                            if (spec.allowFewerTargets) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = if (card.template.type == CardType.EQUIPMENT || card.template.requiresAllySacrificeOnPlay) {
                                    "Cần có đồng minh trên bàn!"
                                } else {
                                    "Không có đồng minh hợp lệ để chọn mục tiêu!"
                                }
                            }
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ENEMY && spec.targetCount >= 2 -> {
                    when {
                        validEnemyIds.isEmpty() -> {
                            if (spec.allowFewerTargets) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = "Không có kẻ địch hợp lệ để chọn mục tiêu!"
                            }
                        }
                        validEnemyIds.size == 1 -> {
                            if (validHitEnemyId != null) {
                                dispatchTargetedCard(card, validHitEnemyId, null)
                            } else {
                                pendingTargetCard = card
                                pendingFirstUnitId = null
                            }
                        }
                        validHitEnemyId != null -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = validHitEnemyId
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ENEMY -> {
                    when {
                        validEnemyIds.isEmpty() -> {
                            if (spec.allowFewerTargets) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = "Không có kẻ địch hợp lệ để chọn mục tiêu!"
                            }
                        }
                        validHitEnemyId != null -> dispatchTargetedCard(card, validHitEnemyId, null)
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ANY -> {
                    when {
                        validHitEnemyId != null -> dispatchTargetedCard(card, validHitEnemyId, null)
                        validHitAllyId != null -> dispatchTargetedCard(card, validHitAllyId, null)
                        validEnemyIds.isEmpty() && validAllyIds.isEmpty() -> {
                            if (spec.allowFewerTargets) {
                                dispatchTargetedCard(card, null, null)
                            } else {
                                dragWarningText = "Không có mục tiêu hợp lệ để chọn!"
                            }
                        }
                        else -> {
                            pendingTargetCard = card
                            pendingFirstUnitId = null
                        }
                    }
                }
                else -> dispatchTargetedCard(card, null, null)
            }
        }
    }

    val handleHandCardDrop: (HandCardInstance, Offset) -> Unit = { card, pointer ->
        if (pointer.x < -5000f || pointer.y < -5000f) {
            activeDrag = null
        } else {
            val c = latestCombat
            val startPtr = (activeDrag as? ActiveDragState.HandCardDrag)?.startPointerInRoot ?: pointer
            val dragDx = pointer.x - startPtr.x
            val dragDyUp = startPtr.y - pointer.y
            val dragDistSq = dragDx * dragDx + dragDyUp * dragDyUp
            val handZoneTopY = if (rootSize.height > 0) {
                rootOrigin.y + rootSize.height * 0.85f
            } else {
                Float.MAX_VALUE
            }
            val inBottomHandDock = pointer.y >= handZoneTopY
            val handFanBandTopY = if (rootSize.height > 0) {
                rootOrigin.y + rootSize.height * 0.55f
            } else {
                Float.MAX_VALUE
            }
            val onTargetRect = enemyUnitBounds.values.any { it.inflate(targetHitPadPx).contains(pointer) } ||
                playerUnitBounds.values.any { it.inflate(targetHitPadPx).contains(pointer) } ||
                enemyNexusBounds.inflate(targetHitPadPx).contains(pointer)
            val minCancelDistPx = with(density) { 16.dp.toPx() }
            val isTinyAccidentalDrag = dragDistSq < minCancelDistPx * minCancelDistPx && !onTargetRect
            val droppedBackInHand = isTinyAccidentalDrag ||
                (inBottomHandDock && dragDyUp < with(density) { 36.dp.toPx() }) ||
                (pointer.y >= handFanBandTopY && dragDyUp < with(density) { 24.dp.toPx() } && !onTargetRect)

            if (droppedBackInHand) {
                activeDrag = null
            } else {
                val isUnitLike = card.template.type == CardType.UNIT ||
                    card.template.type == CardType.CHAMPION ||
                    card.template.type == CardType.LANDMARK
                val isInCombat = c.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
                    c.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
                val hPad = with(density) { 28.dp.toPx() }
                val expandedArenaRect = if (battleBoardBounds != Rect.Zero && rootSize.height > 0) {
                    Rect(
                        left = maxOf(rootOrigin.x, battleBoardBounds.left - hPad),
                        top = rootOrigin.y + rootSize.height * 0.08f,
                        right = minOf(rootOrigin.x + rootSize.width.toFloat(), battleBoardBounds.right + hPad),
                        bottom = handZoneTopY
                    )
                } else {
                    sharedBattlefieldBounds.inflate(boardDropPadPx)
                }
                val playerBenchDropRect = if (playerBenchBounds != Rect.Zero) {
                    val raw = playerBenchBounds.inflate(benchDropPadPx)
                    raw.copy(bottom = minOf(raw.bottom, handZoneTopY))
                } else {
                    Rect.Zero
                }
                val draggedUpwardInPlayArea = dragDyUp >= upwardPlayThresholdPx &&
                    !inBottomHandDock &&
                    (rootSize.width <= 0 || pointer.x in (rootOrigin.x + rootSize.width * 0.06f)..(rootOrigin.x + rootSize.width * 0.94f))
                val validZone = expandedArenaRect.contains(pointer) ||
                    playerBenchDropRect.contains(pointer) ||
                    sharedBattlefieldBounds.inflate(boardDropPadPx).contains(pointer) ||
                    onTargetRect ||
                    draggedUpwardInPlayArea

                if (!c.canPlayCard(card)) {
                    val preview = c.previewManaPayment(card)
                    dragWarningText = preview.blockReason ?: "Không thể ra lá ${card.template.name}"
                } else if (validZone) {
                    triggerCardPlayOrTargeting(card, pointer)
                    inspectedHandCard = null
                    isHandExpanded = false
                } else {
                    dragWarningText = if (isUnitLike) "Kéo lên bàn đấu để triệu hồi"
                    else "Kéo vào sân băng hoặc mục tiêu để dùng phép"
                }
                activeDrag = null
            }
        }
    }

    val blockRejectionMessage: (UnitOnBoard, UnitOnBoard) -> String = { blocker, attacker ->
        val enemyRageActive = latestCombat.enemyBoard.any {
            it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced
        }
        when {
            enemyRageActive && blocker.effectivePower <= 3 ->
                "Cơn Thịnh Nộ Của Freljord: Bài quân có 3- Sức Mạnh không thể chặn đòn!"
            attacker.keywords.contains(Keyword.FEARSOME) && blocker.effectivePower < 3 ->
                "Địch có Đáng Sợ — cần quân thủ có ít nhất 3 Công!"
            attacker.keywords.contains(Keyword.ELUSIVE) &&
                !blocker.keywords.contains(Keyword.ELUSIVE) &&
                !blocker.keywords.contains(Keyword.SHARPSIGHT) ->
                "Địch có Lẩn Tránh — cần quân có Lẩn Tránh hoặc Tinh Mắt!"
            attacker.keywords.contains(Keyword.BRASH) && blocker.health < 3 ->
                "Địch có Hung Hãn — cần quân thủ có ít nhất 3 Máu!"
            else -> "${blocker.template.name} không thể chặn ${attacker.template.name}"
        }
    }

    val findClosestHitAttackerId: (CombatState, Offset, Boolean) -> String? = { c, pointer, allowColumnFallback ->
        val activeIds = c.attackingUnitIds.toSet()
        val directHit = enemyAttackerBounds.entries
            .filter { (id, rect) -> activeIds.contains(id) && rect.inflate(targetHitPadPx).contains(pointer) }
            .minByOrNull { (_, rect) ->
                val dx = pointer.x - rect.center.x
                val dy = pointer.y - rect.center.y
                dx * dx + dy * dy
            }?.key
        directHit ?: if (allowColumnFallback) {
            enemyAttackerBounds.entries
                .filter { (id, rect) -> activeIds.contains(id) && abs(pointer.x - rect.center.x) <= magneticLanePadPx }
                .minByOrNull { (_, rect) -> abs(pointer.x - rect.center.x) }
                ?.key
        } else {
            null
        }
    }

    val handleBenchUnitDrop: (UnitOnBoard, Offset) -> Unit = { unit, pointer ->
        if (pointer.x < -5000f || pointer.y < -5000f) {
            activeDrag = null
        } else {
            val c = latestCombat
            val benchTopThreshold = if (playerBenchBounds != Rect.Zero) {
                playerBenchBounds.top + (playerBenchBounds.height * 0.45f)
            } else {
                sharedBattlefieldBounds.bottom + benchDropPadPx
            }
            val expandedFieldRect = if (battleBoardBounds != Rect.Zero) {
                Rect(
                    left = battleBoardBounds.left - boardDropPadPx,
                    top = rootOrigin.y,
                    right = battleBoardBounds.right + boardDropPadPx,
                    bottom = benchTopThreshold
                )
            } else {
                sharedBattlefieldBounds.inflate(benchDropPadPx)
            }
            val inField = expandedFieldRect.contains(pointer) ||
                sharedBattlefieldBounds.inflate(benchDropPadPx).contains(pointer)
            if (c.priorityHolder != PriorityHolder.PLAYER) {
                dragWarningText = "Hãy chờ tới lượt của bạn"
            } else if (c.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && !c.playerInitiatedCombat) {
                if (c.blockCommitted) {
                    dragWarningText = "Đã chốt đội hình chặn"
                } else if (!unit.canBlock) {
                    dragWarningText = "${unit.template.name} không thể chặn"
                } else {
                    val directHitId = findClosestHitAttackerId(c, pointer, inField)
                    val enemyRageActive = c.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
                    val targetAttackerId = directHitId ?: if (inField) {
                        c.selectedEnemyAttackerForBlock
                            ?: c.attackingUnitIds.firstOrNull { atkId ->
                                val atk = c.enemyBoard.find { it.instanceId == atkId }
                                !c.lockedBlockAttackerIds.contains(atkId) &&
                                    !c.blockPairings.containsKey(atkId) &&
                                    atk != null &&
                                    unit.canBlockAttacker(atk) &&
                                    (!enemyRageActive || unit.effectivePower > 3)
                            }
                    } else null
                    val targetEnemy = targetAttackerId?.let { id -> c.enemyBoard.find { it.instanceId == id } }
                    when {
                        targetEnemy == null -> if (inField) {
                            dragWarningText = "Kéo vào làn quân địch tấn công để chặn"
                        }
                        c.lockedBlockAttackerIds.contains(targetEnemy.instanceId) -> {
                            dragWarningText = "Kẻ địch này đã khóa chặn (Thách Đấu)"
                        }
                        !unit.canBlockAttacker(targetEnemy) || (enemyRageActive && unit.effectivePower <= 3) -> {
                            dragWarningText = blockRejectionMessage(unit, targetEnemy)
                        }
                        else -> {
                            onAssignBlocker(targetEnemy.instanceId, unit.instanceId)
                        }
                    }
                }
            } else if (((c.phase == CombatPhase.MAIN_ACTION_PHASE && c.playerHasAttackToken && c.spellStack.isEmpty()) ||
                    (c.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE && c.playerHasAttackToken && c.playerInitiatedCombat && c.spellStack.isEmpty()))
            ) {
                if (!unit.canAttack) {
                    dragWarningText = "${unit.template.name} không thể tấn công"
                } else if (inField) {
                    onDragBenchUnitToAttack(unit.instanceId)
                } else {
                    dragWarningText = "Kéo lên sân đấu để tấn công"
                }
            } else {
                dragWarningText = if (!c.playerHasAttackToken) "Chờ Thẻ Tấn Công của bạn" else "Không thể di chuyển bài quân lúc này"
            }
            activeDrag = null
        }
    }

    val handleCombatUnitDrop: (UnitOnBoard, Offset) -> Unit = { unit, pointer ->
        if (pointer.x < -5000f || pointer.y < -5000f) {
            activeDrag = null
        } else {
            val c = latestCombat
            val backToBench = playerBenchBounds.inflate(benchDropPadPx).contains(pointer) ||
                (sharedBattlefieldBounds != Rect.Zero && pointer.y >= sharedBattlefieldBounds.bottom - with(density) { 12.dp.toPx() })
            if (c.priorityHolder == PriorityHolder.PLAYER) {
                when (c.phase) {
                    CombatPhase.COMBAT_DECLARE_ATTACK_PHASE -> {
                        if (backToBench && c.playerHasAttackToken && c.spellStack.isEmpty()) {
                            onRemoveAttacker(unit.instanceId)
                        }
                    }
                    CombatPhase.COMBAT_DECLARE_BLOCK_PHASE -> {
                        if (!c.playerInitiatedCombat && !c.blockCommitted) {
                            if (backToBench) {
                                val attackerId = c.blockPairings.entries.firstOrNull { it.value == unit.instanceId }?.key
                                if (attackerId != null) onRemoveBlocker(attackerId)
                            } else {
                                val directHitId = findClosestHitAttackerId(c, pointer, true)
                                val targetEnemy = directHitId?.let { id -> c.enemyBoard.find { it.instanceId == id } }
                                if (targetEnemy != null) {
                                    val enemyRageActive = c.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
                                    when {
                                        c.lockedBlockAttackerIds.contains(targetEnemy.instanceId) -> {
                                            dragWarningText = "Kẻ địch này đã khóa chặn (Thách Đấu)"
                                        }
                                        !unit.canBlockAttacker(targetEnemy) || (enemyRageActive && unit.effectivePower <= 3) -> {
                                            dragWarningText = blockRejectionMessage(unit, targetEnemy)
                                        }
                                        else -> {
                                            onAssignBlocker(targetEnemy.instanceId, unit.instanceId)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {}
                }
            }
            activeDrag = null
        }
    }

    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val safeStart = safeInsets.calculateLeftPadding(layoutDirection)
    val safeEnd = safeInsets.calculateRightPadding(layoutDirection)
    val safeTop = safeInsets.calculateTopPadding()
    val safeBottom = safeInsets.calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned {
                rootOrigin = it.positionInRoot()
                rootSize = it.size
            }
            .clipToBounds()
    ) {
        val vw = { percent: Float -> maxWidth * (percent / 100f) }
        val vh = { percent: Float -> maxHeight * (percent / 100f) }

        val descFontSize = (maxHeight.value * 0.022f).coerceIn(10f, 13.5f).sp
        val statFontSize = (maxHeight.value * 0.028f).coerceIn(12f, 17f).sp

        // Authentic LoR mobile board proportions:
        // - Bench: ~22%H (3:4 portrait, width/height = 0.76), anchored neatly along bottom/top stone rims
        // - Combat (attack/block): expands ~2.1x horizontally (16:10 landscape, width/height = 1.58)
        val boardTopInset = maxOf(safeTop * 0.20f, vh(2.8f))
        val boardBottomInset = maxOf(safeBottom * 0.20f, vh(2.6f))
        val estBoardHeight = (maxHeight - boardTopInset - boardBottomInset).coerceAtLeast(180.dp)
        val maxBenchTileHeight = (estBoardHeight * 0.245f).coerceAtLeast(54.dp)
        val unitTileHeight = minOf(vh(17.0f), maxBenchTileHeight).coerceAtLeast(54.dp)
        val unitTileWidth = minOf(vw(11.5f), unitTileHeight * 0.76f).coerceAtLeast(48.dp)
        val maxCombatTileHeight = ((estBoardHeight * 0.51f - 10.dp) / 2f).coerceAtLeast(54.dp)
        val combatTileHeight = minOf(vh(18.5f), maxCombatTileHeight).coerceAtLeast(54.dp)
        val combatTileWidth = combatTileHeight * 1.58f
        val unitGap = vw(1.05f)

        // Exact img_board_arena_bg (2752x1536 ContentScale.Crop) geometry for right-side Mana/Action Dial
        val bgImgW = 2752f
        val bgImgH = 1536f
        val bgScaleDp = maxOf(maxWidth.value / bgImgW, maxHeight.value / bgImgH)
        val bgDrawnW = (bgImgW * bgScaleDp).dp
        val bgOffsetX = (maxWidth - bgDrawnW) / 2f
        val actionDiameter = (245f * bgScaleDp).dp.coerceIn(48.dp, 80.dp)
        val dialHeight = (610f * bgScaleDp).dp.coerceIn(136.dp, 202.dp)
        val dialWidth = (dialHeight * 0.94f).coerceIn(148.dp, 184.dp)
        val minOrbCenterX = maxOf(maxWidth * 0.72f, actionDiameter / 2f + safeStart + 120.dp)
        val maxOrbCenterX = (maxWidth - safeEnd - actionDiameter / 2f - 6.dp).coerceAtLeast(minOrbCenterX)
        val rawOrbCenterX = bgOffsetX + (2370f * bgScaleDp).dp
        val orbCenterX = rawOrbCenterX.coerceIn(minOf(minOrbCenterX, maxOrbCenterX), maxOrbCenterX)
        val dialEndPadding = (maxWidth - (orbCenterX + actionDiameter / 2f + 6.dp)).coerceAtLeast(safeEnd + 2.dp)
        val boardEndPadding = maxOf(
            safeEnd + vw(16.5f),
            maxWidth - (orbCenterX - actionDiameter * 0.65f)
        )

        // Floating drag preview card sizing (matches expanded hand card size)
        val handCardHeight = vh(39f).coerceIn(142.dp, 196.dp)
        val handCardWidth = handCardHeight * 0.6875f

        val championName = remember(combat.championId) {
            CardCatalog.getChampion(combat.championId).name
        }

        val activeReplaceCard = pendingReplaceCard
        val activeHuyetThuatCard = pendingHuyetThuatCard
        val activeHuyetThuatSubSpell = pendingHuyetThuatSubSpell
        val activePendingCard = if (activeHuyetThuatCard != null && activeHuyetThuatSubSpell != null) {
            activeHuyetThuatCard
        } else {
            pendingTargetCard
        }
        val activeTargetTemplate = activeHuyetThuatSubSpell ?: pendingTargetCard?.template
        val activePendingSpec = activeTargetTemplate?.targeting
        val thuyTrieuPerAllyDmg = remember(
            combat.equippedRelics,
            combat.activePowers,
            combat.bonusSpellDamage,
            combat.championId,
            combat.starLevel
        ) {
            val tmpl = CardCatalog.getCard("card_thuy_trieu_mau")
            CombatEngine.calculateFinalDamage(
                baseDamage = maxOf(1, tmpl.effectValue),
                card = tmpl,
                state = combat,
                sourceIsPlayer = true
            )
        }
        val encodeThuyTrieuTarget: (String) -> String = { finalTarget ->
            val rawPair = "${pendingMultiAllyIds.joinToString(",")}|$finalTarget"
            if (activeHuyetThuatSubSpell != null) "${activeHuyetThuatSubSpell.id}|$rawPair" else rawPair
        }
        val targetHandCard = pendingTargetCard
        val activePendingValidTargets = remember(
            activeHuyetThuatSubSpell,
            targetHandCard,
            combat.enemyBoard,
            combat.playerBoard,
            combat.playerCardsPlayedThisRound,
            combat.activePowers,
            combat.equippedRelics,
            combat.leveledUpPlayerChampionIds,
            combat.playerMistStatBonus,
            combat.playerViegoStatBonus,
            combat.playerLivingShadowStatBonus,
            combat.playerLurkBonus,
            combat.playerXersaiDeathHealthBonuses,
            combat.playerDrawPile.size
        ) {
            when {
                activeHuyetThuatSubSpell != null ->
                    CombatEngine.getValidSpellTargetIds(combat, activeHuyetThuatSubSpell)
                targetHandCard != null ->
                    CombatEngine.getValidSpellTargetIds(combat, targetHandCard)
                else -> emptySet<String>() to emptySet()
            }
        }
        val highlightedTargetEnemyIds by remember(
            activeReplaceCard,
            activePendingCard,
            activeTargetTemplate,
            activePendingSpec,
            activePendingValidTargets,
            pendingFirstUnitId
        ) {
            derivedStateOf {
                when {
                    activeReplaceCard != null -> emptySet()
                    activePendingCard == null || activePendingSpec == null -> emptySet()
                    activeTargetTemplate.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
                        activeTargetTemplate.effectType == CardEffectType.THUY_TRIEU_MAU ->
                        activePendingValidTargets.first
                    activePendingSpec.targetType == TargetType.UNIT_PAIR ->
                        if (pendingFirstUnitId != null) activePendingValidTargets.first else emptySet()
                    else -> activePendingValidTargets.first
                }
            }
        }
        val highlightedTargetAllyIds by remember(
            activeReplaceCard,
            activePendingCard,
            activeTargetTemplate,
            activePendingSpec,
            activePendingValidTargets,
            pendingFirstUnitId,
            pendingReplaceUnitId,
            combat.playerBoard
        ) {
            derivedStateOf {
                when {
                    activeReplaceCard != null -> combat.playerBoard
                        .filterNot { isBaronNashorCardId(it.template.id) }
                        .ifEmpty { combat.playerBoard }
                        .map { it.instanceId }
                        .toSet()
                    activePendingCard == null || activePendingSpec == null -> emptySet()
                    activeTargetTemplate.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
                        activeTargetTemplate.effectType == CardEffectType.THUY_TRIEU_MAU ->
                        activePendingValidTargets.second - setOfNotNull(pendingReplaceUnitId)
                    activePendingSpec.targetType == TargetType.UNIT_PAIR ->
                        if (pendingFirstUnitId == null) {
                            activePendingValidTargets.second - setOfNotNull(pendingReplaceUnitId)
                        } else emptySet()
                    activePendingSpec.targetType == TargetType.UNIT &&
                        activePendingSpec.targetSide == TargetSide.ALLY &&
                        activePendingSpec.targetCount >= 2 &&
                        pendingFirstUnitId != null ->
                        activePendingValidTargets.second - setOfNotNull(pendingFirstUnitId, pendingReplaceUnitId)
                    else -> activePendingValidTargets.second - setOfNotNull(pendingReplaceUnitId)
                }
            }
        }
        val highlightedStackEntryIds by remember(
            activeReplaceCard,
            activePendingCard,
            activePendingSpec,
            combat.spellStack,
            combat.playerBoard,
            combat.enemyBoard
        ) {
            derivedStateOf {
                if (activeReplaceCard == null &&
                    activePendingCard != null &&
                    activePendingSpec?.targetType == TargetType.SPELL_STACK
                ) {
                    combat.spellStack
                        .filter { CombatEngine.isDeniableStackEntry(combat, it) }
                        .map { it.id }
                        .toSet()
                } else {
                    emptySet()
                }
            }
        }

        val onEnemyUnitClick: (UnitOnBoard) -> Unit = { unit ->
            inspectedHandCard = null
            if (activePendingCard != null && activeTargetTemplate != null && highlightedTargetEnemyIds.contains(unit.instanceId)) {
                val spec = activeTargetTemplate.targeting
                val chosenReplaceId = pendingReplaceUnitId
                when {
                    activeTargetTemplate.effectType == CardEffectType.THUY_TRIEU_MAU -> {
                        dispatchTargetedCard(activePendingCard, encodeThuyTrieuTarget(unit.instanceId), chosenReplaceId)
                        pendingHuyetThuatCard = null
                        pendingHuyetThuatSubSpell = null
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                        pendingReplaceUnitId = null
                    }
                    activeHuyetThuatSubSpell != null -> {
                        dispatchTargetedCard(activePendingCard, "${activeHuyetThuatSubSpell.id}|${unit.instanceId}", chosenReplaceId)
                        pendingHuyetThuatCard = null
                        pendingHuyetThuatSubSpell = null
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                        pendingReplaceUnitId = null
                    }
                    activeTargetTemplate.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                        val encoded = "${pendingMultiAllyIds.joinToString(",")}|${unit.instanceId}"
                        dispatchTargetedCard(activePendingCard, encoded, chosenReplaceId)
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                        pendingReplaceUnitId = null
                    }
                    spec.targetType == TargetType.UNIT_PAIR -> {
                        val allyId = pendingFirstUnitId
                        if (allyId != null) {
                            dispatchTargetedCard(activePendingCard, "$allyId|${unit.instanceId}", chosenReplaceId)
                            pendingTargetCard = null
                            pendingFirstUnitId = null
                            pendingReplaceUnitId = null
                        }
                    }
                    spec.targetCount >= 2 -> {
                        val enemyCount = highlightedTargetEnemyIds.size
                        val firstId = pendingFirstUnitId
                        when {
                            firstId == null && enemyCount <= 1 -> {
                                dispatchTargetedCard(activePendingCard, unit.instanceId, chosenReplaceId)
                                pendingTargetCard = null
                                pendingFirstUnitId = null
                                pendingReplaceUnitId = null
                            }
                            firstId == null -> {
                                pendingFirstUnitId = unit.instanceId
                            }
                            firstId == unit.instanceId -> {
                                // Bấm lại mục tiêu #1 để bỏ chọn và chọn lại
                                pendingFirstUnitId = null
                            }
                            else -> {
                                dispatchTargetedCard(activePendingCard, "$firstId|${unit.instanceId}", chosenReplaceId)
                                pendingTargetCard = null
                                pendingFirstUnitId = null
                                pendingReplaceUnitId = null
                            }
                        }
                    }
                    else -> {
                        dispatchTargetedCard(activePendingCard, unit.instanceId, chosenReplaceId)
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingReplaceUnitId = null
                    }
                }
            } else if (combat.priorityHolder == PriorityHolder.PLAYER &&
                combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                combat.selectedAttackerForChallenger != null
            ) {
                val activeChallengerId = combat.selectedAttackerForChallenger
                val activeChallengerUnit = combat.playerBoard.find { it.instanceId == activeChallengerId }
                val canPullTarget = activeChallengerUnit != null &&
                    (activeChallengerUnit.keywords.contains(Keyword.CHALLENGER) ||
                        unit.keywords.contains(Keyword.VULNERABLE) ||
                        unit.keywords.contains(Keyword.AGITATED))
                if (unit.canBeChallenged && canPullTarget) {
                    onChallengeEnemyUnit(activeChallengerId, unit.instanceId)
                } else {
                    dragWarningText = "Không thể Thách Đấu mục tiêu này"
                }
            } else if (combat.priorityHolder == PriorityHolder.PLAYER &&
                combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                combat.challengedPairings.containsValue(unit.instanceId)
            ) {
                val pairedAtk = combat.challengedPairings.entries.firstOrNull { it.value == unit.instanceId }?.key
                if (pairedAtk != null) onClearChallenge(pairedAtk)
            } else if (combat.priorityHolder == PriorityHolder.PLAYER &&
                combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                !combat.playerInitiatedCombat &&
                !combat.blockCommitted &&
                combat.attackingUnitIds.contains(unit.instanceId)
            ) {
                if (combat.lockedBlockAttackerIds.contains(unit.instanceId)) {
                    dragWarningText = "Đơn vị bị Thách Đấu bắt buộc phải chặn"
                } else if (combat.blockPairings.containsKey(unit.instanceId)) {
                    onRemoveBlocker(unit.instanceId)
                } else {
                    onSelectEnemyAttackerForBlock(unit.instanceId)
                }
            } else {
                inspectedUnit = unit
            }
        }

        val onPlayerUnitClick: (UnitOnBoard) -> Unit = { unit ->
            inspectedHandCard = null
            if (activeReplaceCard != null && highlightedTargetAllyIds.contains(unit.instanceId)) {
                val spec = activeReplaceCard.template.targeting
                if (!spec.requiresManualTarget) {
                    dispatchTargetedCard(activeReplaceCard, null, unit.instanceId)
                    pendingReplaceCard = null
                    pendingReplaceUnitId = null
                } else {
                    val (validEnemies, validAllies) = CombatEngine.getValidSpellTargetIds(combat, activeReplaceCard)
                    val remainingAllies = validAllies - unit.instanceId
                    val noRemainingTarget = when {
                        activeReplaceCard.template.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ->
                            remainingAllies.isEmpty() || validEnemies.isEmpty()
                        spec.targetType == TargetType.UNIT_OR_NEXUS -> false
                        else -> when (spec.targetSide) {
                            TargetSide.ALLY -> remainingAllies.isEmpty()
                            TargetSide.ENEMY -> validEnemies.isEmpty()
                            TargetSide.ALLY_AND_ENEMY -> remainingAllies.isEmpty() || validEnemies.isEmpty()
                            TargetSide.ANY -> validEnemies.isEmpty() && remainingAllies.isEmpty()
                            TargetSide.NONE -> true
                        }
                    }
                    if (noRemainingTarget && spec.allowFewerTargets) {
                        dispatchTargetedCard(activeReplaceCard, null, unit.instanceId)
                        pendingReplaceCard = null
                        pendingReplaceUnitId = null
                        pendingMultiAllyIds = emptyList()
                    } else {
                        pendingReplaceUnitId = unit.instanceId
                        pendingTargetCard = activeReplaceCard
                        pendingReplaceCard = null
                        pendingFirstUnitId = null
                        pendingMultiAllyIds = emptyList()
                    }
                }
            } else if (activePendingCard != null && activeTargetTemplate != null && highlightedTargetAllyIds.contains(unit.instanceId)) {
                val spec = activeTargetTemplate.targeting
                val chosenReplaceId = pendingReplaceUnitId
                when {
                    activeTargetTemplate.effectType == CardEffectType.THUY_TRIEU_MAU -> {
                        if (thuyTrieuPickingFinalTarget) {
                            dispatchTargetedCard(activePendingCard, encodeThuyTrieuTarget(unit.instanceId), chosenReplaceId)
                            pendingHuyetThuatCard = null
                            pendingHuyetThuatSubSpell = null
                            pendingTargetCard = null
                            pendingFirstUnitId = null
                            pendingMultiAllyIds = emptyList()
                            thuyTrieuPickingFinalTarget = false
                            pendingReplaceUnitId = null
                        } else {
                            pendingMultiAllyIds = if (pendingMultiAllyIds.contains(unit.instanceId)) {
                                pendingMultiAllyIds - unit.instanceId
                            } else {
                                pendingMultiAllyIds + unit.instanceId
                            }
                        }
                    }
                    activeHuyetThuatSubSpell != null -> {
                        dispatchTargetedCard(activePendingCard, "${activeHuyetThuatSubSpell.id}|${unit.instanceId}", chosenReplaceId)
                        pendingHuyetThuatCard = null
                        pendingHuyetThuatSubSpell = null
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                        pendingReplaceUnitId = null
                    }
                    activeTargetTemplate.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                        pendingMultiAllyIds = if (pendingMultiAllyIds.contains(unit.instanceId)) {
                            pendingMultiAllyIds - unit.instanceId
                        } else {
                            pendingMultiAllyIds + unit.instanceId
                        }
                    }
                    spec.targetType == TargetType.UNIT_PAIR -> {
                        pendingFirstUnitId = unit.instanceId
                    }
                    spec.targetType == TargetType.UNIT && spec.targetSide == TargetSide.ALLY && spec.targetCount >= 2 -> {
                        val firstId = pendingFirstUnitId
                        val noOtherAllyTargets = (highlightedTargetAllyIds - unit.instanceId).isEmpty()
                        when {
                            firstId == null && spec.allowFewerTargets && noOtherAllyTargets -> {
                                dispatchTargetedCard(activePendingCard, unit.instanceId, chosenReplaceId)
                                pendingTargetCard = null
                                pendingFirstUnitId = null
                                pendingReplaceUnitId = null
                            }
                            firstId == null -> pendingFirstUnitId = unit.instanceId
                            firstId == unit.instanceId -> pendingFirstUnitId = null
                            else -> {
                                dispatchTargetedCard(activePendingCard, "$firstId|${unit.instanceId}", chosenReplaceId)
                                pendingTargetCard = null
                                pendingFirstUnitId = null
                                pendingReplaceUnitId = null
                            }
                        }
                    }
                    else -> {
                        dispatchTargetedCard(activePendingCard, unit.instanceId, chosenReplaceId)
                        pendingTargetCard = null
                        pendingFirstUnitId = null
                        pendingReplaceUnitId = null
                    }
                }
            } else if (combat.priorityHolder == PriorityHolder.PLAYER) {
                when (combat.phase) {
                    CombatPhase.COMBAT_DECLARE_ATTACK_PHASE -> {
                        if (combat.playerHasAttackToken && combat.playerInitiatedCombat && combat.spellStack.isEmpty()) {
                            val isAttacking = combat.attackingUnitIds.contains(unit.instanceId)
                            val hasVulnerableTarget = combat.enemyBoard.any {
                                (it.keywords.contains(Keyword.VULNERABLE) || it.keywords.contains(Keyword.AGITATED)) && it.canBeChallenged
                            }
                            val canChallenge = (unit.keywords.contains(Keyword.CHALLENGER) &&
                                combat.enemyBoard.any { it.canBeChallenged }) ||
                                hasVulnerableTarget
                            when {
                                isAttacking && combat.challengedPairings.containsKey(unit.instanceId) ->
                                    onClearChallenge(unit.instanceId)
                                isAttacking && canChallenge && combat.selectedAttackerForChallenger != unit.instanceId ->
                                    onSelectChallengerAttacker(unit.instanceId)
                                else -> onToggleAttacker(unit.instanceId)
                            }
                        } else {
                            inspectedUnit = unit
                        }
                    }
                    CombatPhase.COMBAT_DECLARE_BLOCK_PHASE -> {
                        if (!combat.playerInitiatedCombat && !combat.blockCommitted) {
                            val enemyRageActive = combat.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
                            val targetEnemy = combat.selectedEnemyAttackerForBlock
                                ?: combat.attackingUnitIds.firstOrNull { atkId ->
                                    val atk = combat.enemyBoard.find { it.instanceId == atkId }
                                    !combat.lockedBlockAttackerIds.contains(atkId) &&
                                        !combat.blockPairings.containsKey(atkId) &&
                                        atk != null &&
                                        unit.canBlockAttacker(atk) &&
                                        (!enemyRageActive || unit.effectivePower > 3)
                                }
                            if (targetEnemy != null && !combat.lockedBlockAttackerIds.contains(targetEnemy)) {
                                onAssignBlocker(targetEnemy, unit.instanceId)
                            } else {
                                inspectedUnit = unit
                            }
                        } else {
                            inspectedUnit = unit
                        }
                    }
                    else -> inspectedUnit = unit
                }
            } else {
                inspectedUnit = unit
            }
        }

        val currentDrag = activeDrag
        val activePreviewCard = (currentDrag as? ActiveDragState.HandCardDrag)?.card
            ?: activeReplaceCard
            ?: activePendingCard
            ?: inspectedHandCard
        val activeManaPreview = remember(activePreviewCard, combat.playerMana, combat.playerSpellMana, combat.playerBoard) {
            activePreviewCard?.let { combat.previewManaPayment(it) }
        }
        val playerBenchHighlight = remember(currentDrag, combat) {
            when (currentDrag) {
                is ActiveDragState.HandCardDrag -> {
                    val c = currentDrag.card
                    val isUnit = c.template.type == CardType.UNIT || c.template.type == CardType.CHAMPION || c.template.type == CardType.LANDMARK
                    if (isUnit) {
                        if (combat.canPlayCard(c)) BattleBoardDropHighlight.VALID else BattleBoardDropHighlight.INVALID
                    } else BattleBoardDropHighlight.NONE
                }
                is ActiveDragState.CombatUnitDrag -> BattleBoardDropHighlight.VALID
                else -> BattleBoardDropHighlight.NONE
            }
        }
        val battlefieldHighlight = remember(currentDrag, combat) {
            when (currentDrag) {
                is ActiveDragState.HandCardDrag -> {
                    val c = currentDrag.card
                    if (combat.canPlayCard(c)) BattleBoardDropHighlight.VALID else BattleBoardDropHighlight.INVALID
                }
                is ActiveDragState.BenchUnitDrag -> {
                    val canMoveToField = combat.priorityHolder == PriorityHolder.PLAYER && when (combat.phase) {
                        CombatPhase.MAIN_ACTION_PHASE ->
                            combat.playerHasAttackToken && combat.spellStack.isEmpty() && currentDrag.unit.canAttack
                        CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ->
                            combat.playerHasAttackToken && combat.playerInitiatedCombat && combat.spellStack.isEmpty() && currentDrag.unit.canAttack
                        CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ->
                            !combat.playerInitiatedCombat && !combat.blockCommitted && currentDrag.unit.canBlock
                        else -> false
                    }
                    if (canMoveToField) BattleBoardDropHighlight.VALID else BattleBoardDropHighlight.INVALID
                }
                else -> BattleBoardDropHighlight.NONE
            }
        }

        // LAYER 1: Full-Bleed Freljord Frosted Ice & Carved Stone Battlefield + Glowing Metallic-Gold Centerline
        FreljordBattlefieldBackground(modifier = Modifier.fillMaxSize())

        // LAYER 2: Central Seamless BattleBoard (AI Bench on top rim, Ice Combat Arena centered on centerline, Player Bench on bottom rim)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = safeStart + vw(16.5f),
                    end = boardEndPadding,
                    top = boardTopInset,
                    bottom = boardBottomInset
                )
                .onGloballyPositioned { battleBoardBounds = it.boundsInRoot() }
        ) {
            BattleBoard(
                combat = combat,
                modifier = Modifier.fillMaxSize(),
                playerBenchHighlight = playerBenchHighlight,
                battlefieldHighlight = battlefieldHighlight,
                draggingBenchUnitId = (currentDrag as? ActiveDragState.BenchUnitDrag)?.unit?.instanceId,
                draggingCombatUnitId = (currentDrag as? ActiveDragState.CombatUnitDrag)?.unit?.instanceId,
                isDraggingBenchBlocker = currentDrag is ActiveDragState.BenchUnitDrag &&
                    combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                    !combat.playerInitiatedCombat,
                draggedBenchUnit = (currentDrag as? ActiveDragState.BenchUnitDrag)?.unit,
                draggedCombatUnit = (currentDrag as? ActiveDragState.CombatUnitDrag)?.unit,
                tileWidthOverride = unitTileWidth,
                tileHeightOverride = unitTileHeight,
                combatTileWidthOverride = combatTileWidth,
                combatTileHeightOverride = combatTileHeight,
                unitGapOverride = unitGap,
                statFontSizeOverride = statFontSize,
                descFontSizeOverride = descFontSize,
                highlightedTargetEnemyIds = highlightedTargetEnemyIds,
                highlightedTargetAllyIds = highlightedTargetAllyIds,
                emergingHiddenUnitIds = emergingHiddenUnitIds,
                oraclePreview = activeOraclePreview,
                preselectedTargetIds = remember(activePendingCard, pendingFirstUnitId, pendingMultiAllyIds, pendingReplaceUnitId) {
                    buildSet {
                        pendingFirstUnitId?.takeIf { activePendingCard != null }?.let { add(it) }
                        if (activePendingCard != null) {
                            addAll(pendingMultiAllyIds)
                        }
                        pendingReplaceUnitId?.let { add(it) }
                    }
                },
                onPlayerBenchBoundsChanged = { playerBenchBounds = it },
                onSharedBattlefieldBoundsChanged = { sharedBattlefieldBounds = it },
                onEnemyAttackerBoundsChanged = { id, rect -> enemyAttackerBounds[id] = rect },
                onEnemyBenchUnitBoundsChanged = { id, rect -> enemyUnitBounds[id] = rect },
                onPlayerUnitBoundsChanged = { id, rect -> playerUnitBounds[id] = rect },
                onPlayerUnitClick = onPlayerUnitClick,
                onEnemyUnitClick = onEnemyUnitClick,
                onUnitLongClick = { inspectedUnit = it },
                onInspectStackEntry = { inspectedStackEntry = it },
                highlightedStackEntryIds = highlightedStackEntryIds,
                onStackEntryClick = if (highlightedStackEntryIds.isNotEmpty() && activePendingCard != null) {
                    { entry ->
                        if (highlightedStackEntryIds.contains(entry.id)) {
                            dispatchTargetedCard(activePendingCard, entry.id, pendingReplaceUnitId)
                            pendingTargetCard = null
                            pendingFirstUnitId = null
                            pendingReplaceUnitId = null
                        } else {
                            inspectedStackEntry = entry
                        }
                    }
                } else null,
                onStackEntryBoundsChanged = { id, rect -> stackEntryBounds[id] = rect },
                onBenchUnitDragStart = { unit, ptr ->
                    inspectedHandCard = null
                    activeDrag = ActiveDragState.BenchUnitDrag(unit, ptr)
                },
                onBenchUnitDrag = { unit, ptr -> activeDrag = ActiveDragState.BenchUnitDrag(unit, ptr) },
                onBenchUnitDragEnd = { unit, ptr -> handleBenchUnitDrop(unit, ptr) },
                onCombatUnitDragStart = { unit, ptr -> activeDrag = ActiveDragState.CombatUnitDrag(unit, ptr) },
                onCombatUnitDrag = { unit, ptr -> activeDrag = ActiveDragState.CombatUnitDrag(unit, ptr) },
                onCombatUnitDragEnd = { unit, ptr -> handleCombatUnitDrop(unit, ptr) },
                onResolveStack = onResolveStack
            )
        }

        val vladimirPreviewLinks = remember(
            combat.spellStack,
            combat.phase,
            combat.playerInitiatedCombat,
            combat.attackingUnitIds,
            combat.playerBoard,
            combat.enemyBoard
        ) {
            buildList<Pair<String, String>> {
                combat.spellStack.forEach { entry ->
                    when (entry.card.effectType) {
                        CardEffectType.VLADIMIR_ATTACK_SKILL -> {
                            val allyIds = entry.targetUnitId
                                ?.split(",")
                                ?.map { it.trim() }
                                ?.filter { it.isNotBlank() }
                                .orEmpty()
                            val board = if (entry.sourceIsPlayer) combat.playerBoard else combat.enemyBoard
                            val firstAllyIdx = allyIds.firstOrNull()?.let { combat.attackingUnitIds.indexOf(it) } ?: -1
                            val vlad = board
                                .filter { it.template.id == "card_vladimir" && it.isLeveledUp }
                                .let { vlads ->
                                    if (firstAllyIdx > 0) {
                                        vlads.filter { u ->
                                            val idx = combat.attackingUnitIds.indexOf(u.instanceId)
                                            idx in 0 until firstAllyIdx
                                        }.maxByOrNull { combat.attackingUnitIds.indexOf(it.instanceId) }
                                            ?: vlads.firstOrNull()
                                    } else {
                                        vlads.firstOrNull()
                                    }
                                }
                            if (vlad != null) {
                                allyIds.forEach { targetId -> add(vlad.instanceId to targetId) }
                            }
                        }
                        CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                            val parts = entry.targetUnitId?.split("|") ?: emptyList()
                            if (parts.size >= 2) {
                                val board = if (entry.sourceIsPlayer) combat.playerBoard else combat.enemyBoard
                                val vlad = board.firstOrNull { it.template.id == "card_vladimir" }
                                if (vlad != null) {
                                    parts[0].split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { targetId ->
                                        add(vlad.instanceId to targetId)
                                    }
                                }
                            }
                        }
                        else -> {}
                    }
                }
                if (combat.spellStack.isEmpty() &&
                    combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                    combat.playerInitiatedCombat
                ) {
                    combat.attackingUnitIds.forEachIndexed { idx, atkId ->
                        val atk = combat.playerBoard.find { it.instanceId == atkId }
                        if (atk != null && atk.template.id == "card_vladimir" && atk.isLeveledUp && !atk.isSilenced && !atk.isStunned) {
                            combat.attackingUnitIds.drop(idx + 1).forEach { rId ->
                                if (combat.playerBoard.any { it.instanceId == rId && it.template.type != CardType.LANDMARK }) {
                                    add(atk.instanceId to rId)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (vladimirPreviewLinks.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(19f)
                    .testTag("vlad_skill_preview_tethers")
            ) {
                val archLiftPx = 22.dp.toPx()
                val arrowSizePx = 7.dp.toPx()
                val path = Path()
                vladimirPreviewLinks.forEach { (sourceId, targetId) ->
                    val sourceRect = playerUnitBounds[sourceId] ?: enemyUnitBounds[sourceId] ?: return@forEach
                    val targetRect = playerUnitBounds[targetId] ?: enemyUnitBounds[targetId] ?: return@forEach
                    val start = sourceRect.center - rootOrigin
                    val end = targetRect.center - rootOrigin
                    val mid = Offset(
                        x = (start.x + end.x) * 0.5f,
                        y = minOf(start.y, end.y) - archLiftPx
                    )
                    path.reset()
                    path.moveTo(start.x, start.y)
                    path.quadraticTo(mid.x, mid.y, end.x, end.y)
                    drawPath(
                        path = path,
                        color = Color(0x4DEF4444),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = path,
                        color = Color(0xFFFCA5A5),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val curveMid = Offset(
                        x = 0.25f * start.x + 0.5f * mid.x + 0.25f * end.x,
                        y = 0.25f * start.y + 0.5f * mid.y + 0.25f * end.y
                    )
                    drawCircle(
                        color = Color(0xFFDC2626),
                        radius = 4.5.dp.toPx(),
                        center = curveMid
                    )
                    drawCircle(
                        color = Color(0xFFFEE2E2),
                        radius = 2.2.dp.toPx(),
                        center = curveMid
                    )
                    val tVec = end - mid
                    val tLen = kotlin.math.hypot(tVec.x, tVec.y).coerceAtLeast(1f)
                    val ux = tVec.x / tLen
                    val uy = tVec.y / tLen
                    val px = -uy
                    val py = ux
                    val tip = end
                    val base = Offset(tip.x - ux * arrowSizePx, tip.y - uy * arrowSizePx)
                    path.reset()
                    path.moveTo(base.x + px * (arrowSizePx * 0.65f), base.y + py * (arrowSizePx * 0.65f))
                    path.lineTo(tip.x, tip.y)
                    path.lineTo(base.x - px * (arrowSizePx * 0.65f), base.y - py * (arrowSizePx * 0.65f))
                    drawPath(
                        path = path,
                        color = Color(0xFFFCA5A5),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        LaunchedEffect(combat.spellStack) {
            val activeIds = combat.spellStack.map { it.id }.toSet()
            stackEntryBounds.keys.toList().forEach { key ->
                if (key !in activeIds && !key.startsWith("preview_")) {
                    stackEntryBounds.remove(key)
                }
            }
            if (combat.spellStack.isEmpty()) {
                stackEntryBounds.clear()
            }
        }

        data class SpellTargetBeamSpec(
            val srcRect: Rect,
            val dstRect: Rect,
            val sourceIsPlayer: Boolean,
            val cardId: String,
            val effectType: CardEffectType,
            val targetKey: String,
            val indexOnTarget: Int,
            val countOnTarget: Int
        )

        val spellTargetBeams = remember(
            combat.spellStack,
            combat.playerBoard,
            combat.enemyBoard,
            enemyNexusBounds,
            playerNexusBounds,
            stackEntryBounds.toMap(),
            enemyUnitBounds.toMap(),
            enemyAttackerBounds.toMap(),
            playerUnitBounds.toMap()
        ) {
            if (combat.spellStack.isEmpty()) {
                emptyList()
            } else {
                val liveEnemyIds = combat.enemyBoard.filter { it.template.type != CardType.LANDMARK }.map { it.instanceId }.toSet()
                val livePlayerIds = combat.playerBoard.filter { it.template.type != CardType.LANDMARK }.map { it.instanceId }.toSet()
                fun unitRect(id: String): Rect? = when {
                    id in liveEnemyIds -> (enemyUnitBounds[id] ?: enemyAttackerBounds[id])?.takeIf { it != Rect.Zero }
                    id in livePlayerIds -> playerUnitBounds[id]?.takeIf { it != Rect.Zero }
                    else -> null
                }
                fun oppNexusPair(sourceIsPlayer: Boolean): Pair<String, Rect>? {
                    val key = if (sourceIsPlayer) "ENEMY_NEXUS" else "PLAYER_NEXUS"
                    val rect = (if (sourceIsPlayer) enemyNexusBounds else playerNexusBounds).takeIf { it != Rect.Zero }
                    return rect?.let { key to it }
                }

                val rawPairs = buildList {
                    combat.spellStack.forEach { entry ->
                        val srcRect = stackEntryBounds[entry.id]?.takeIf { it != Rect.Zero } ?: return@forEach
                        val targets: List<Pair<String, Rect>> = when (entry.card.effectType) {
                            CardEffectType.CANNON_BARRAGE_SKILL -> {
                                val tid = entry.targetUnitId?.trim()
                                val unitHit = if (tid != null && tid != "ENEMY_NEXUS" && tid != "PLAYER_NEXUS" && tid != "NEXUS") {
                                    unitRect(tid)?.let { tid to it }
                                } else null
                                listOfNotNull(unitHit ?: oppNexusPair(entry.sourceIsPlayer))
                            }
                            CardEffectType.GLACIAL_STORM_SKILL -> {
                                val oppIds = if (entry.sourceIsPlayer) liveEnemyIds else livePlayerIds
                                oppIds.mapNotNull { id -> unitRect(id)?.let { id to it } } + listOfNotNull(oppNexusPair(entry.sourceIsPlayer))
                            }
                            CardEffectType.SKITTERING_RECLUSE_SKILL,
                            CardEffectType.BURIED_IN_ICE -> {
                                val oppIds = if (entry.sourceIsPlayer) liveEnemyIds else livePlayerIds
                                oppIds.mapNotNull { id -> unitRect(id)?.let { id to it } }
                            }
                            CardEffectType.ICE_SHARD_DAMAGE -> {
                                (liveEnemyIds + livePlayerIds).mapNotNull { id -> unitRect(id)?.let { id to it } } +
                                    listOfNotNull(
                                        enemyNexusBounds.takeIf { it != Rect.Zero }?.let { "ENEMY_NEXUS" to it },
                                        playerNexusBounds.takeIf { it != Rect.Zero }?.let { "PLAYER_NEXUS" to it }
                                    )
                            }
                            CardEffectType.WINGS_OF_CRYOPHOENIX -> {
                                val nonChampIds = (combat.enemyBoard + combat.playerBoard)
                                    .filter { it.template.type != CardType.LANDMARK && !it.template.isChampion }
                                    .map { it.instanceId }
                                nonChampIds.mapNotNull { id -> unitRect(id)?.let { id to it } }
                            }
                            CardEffectType.VLADIMIR_ATTACK_SKILL -> {
                                listOfNotNull(oppNexusPair(entry.sourceIsPlayer))
                            }
                            CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                                val enemyPart = entry.targetUnitId?.split("|")?.lastOrNull()?.trim()
                                listOfNotNull(enemyPart?.let { id -> unitRect(id)?.let { id to it } })
                            }
                            else -> {
                                val raw = entry.targetUnitId
                                if (raw.isNullOrBlank()) {
                                    if (entry.card.targeting.scope == EffectScope.ENEMY_NEXUS ||
                                        entry.card.effectType == CardEffectType.DEAL_DAMAGE_NEXUS ||
                                        entry.card.effectType == CardEffectType.FINAL_SPARK_DAMAGE
                                    ) {
                                        listOfNotNull(oppNexusPair(entry.sourceIsPlayer))
                                    } else emptyList()
                                } else {
                                    raw.split("|", ",").map { it.trim() }.filter {
                                        it.isNotBlank() &&
                                            it != "card_thuong_vu_huyet_sac" &&
                                            it != "card_ho_mau" &&
                                            it != "card_thuy_trieu_mau"
                                    }.mapNotNull { token ->
                                        when (token) {
                                            "ENEMY_NEXUS", "NEXUS" -> enemyNexusBounds.takeIf { it != Rect.Zero }?.let { "ENEMY_NEXUS" to it }
                                            "PLAYER_NEXUS" -> playerNexusBounds.takeIf { it != Rect.Zero }?.let { "PLAYER_NEXUS" to it }
                                            else -> (unitRect(token) ?: stackEntryBounds[token]?.takeIf { it != Rect.Zero })?.let { token to it }
                                        }
                                    }
                                }
                            }
                        }
                        targets.distinctBy { it.first }.forEach { (targetKey, dstRect) ->
                            if (targetKey != entry.id) {
                                add(Triple(entry, targetKey, dstRect) to srcRect)
                            }
                        }
                    }
                }
                val countsByTarget = rawPairs.groupingBy { it.first.second }.eachCount()
                val seenByTarget = mutableMapOf<String, Int>()
                rawPairs.map { (triple, srcRect) ->
                    val (entry, targetKey, dstRect) = triple
                    val idx = seenByTarget[targetKey] ?: 0
                    seenByTarget[targetKey] = idx + 1
                    SpellTargetBeamSpec(
                        srcRect = srcRect,
                        dstRect = dstRect,
                        sourceIsPlayer = entry.sourceIsPlayer,
                        cardId = entry.card.id,
                        effectType = entry.card.effectType,
                        targetKey = targetKey,
                        indexOnTarget = idx,
                        countOnTarget = countsByTarget[targetKey] ?: 1
                    )
                }
            }
        }

        if (spellTargetBeams.isNotEmpty()) {
            val beamAnim = rememberInfiniteTransition(label = "spell_target_beam_flow")
            val flowPhase = beamAnim.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "spell_beam_pulse"
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20.5f)
                    .testTag("spell_stack_target_tethers")
            ) {
                val path = Path()
                val phase = flowPhase.value
                val arrowSizePx = 7.5.dp.toPx()
                val edgePadPx = 3.dp.toPx()
                spellTargetBeams.forEach { beam ->
                    val srcRect = beam.srcRect
                    val dstRect = beam.dstRect
                    val srcCenter = srcRect.center - rootOrigin
                    val dstCenter = dstRect.center - rootOrigin
                    val dx = dstCenter.x - srcCenter.x
                    val dyTotal = dstCenter.y - srcCenter.y
                    val mostlyHorizontal = abs(dyTotal) < srcRect.height * 0.55f

                    val fanRatio = if (beam.countOnTarget <= 1) {
                        0f
                    } else {
                        (beam.indexOnTarget - (beam.countOnTarget - 1) / 2f) /
                            ((beam.countOnTarget - 1) / 2f).coerceAtLeast(1f)
                    }

                    val start = if (mostlyHorizontal) {
                        Offset(
                            x = if (dx < 0f) srcRect.left - rootOrigin.x + edgePadPx else srcRect.right - rootOrigin.x - edgePadPx,
                            y = srcCenter.y
                        )
                    } else {
                        Offset(
                            x = srcCenter.x,
                            y = if (dyTotal < 0f) srcRect.top - rootOrigin.y + edgePadPx else srcRect.bottom - rootOrigin.y - edgePadPx
                        )
                    }
                    val end = if (mostlyHorizontal) {
                        val maxFanY = minOf(dstRect.height * 0.34f, 18.dp.toPx())
                        Offset(
                            x = if (dx < 0f) dstRect.right - rootOrigin.x + edgePadPx else dstRect.left - rootOrigin.x - edgePadPx,
                            y = dstCenter.y + fanRatio * maxFanY
                        )
                    } else {
                        val maxFanX = minOf(dstRect.width * 0.36f, 24.dp.toPx())
                        Offset(
                            x = dstCenter.x + fanRatio * maxFanX,
                            y = if (dyTotal < 0f) dstRect.bottom - rootOrigin.y + edgePadPx else dstRect.top - rootOrigin.y - edgePadPx
                        )
                    }

                    val cp1: Offset
                    val cp2: Offset
                    if (mostlyHorizontal) {
                        val spanX = end.x - start.x
                        val archLift = -24.dp.toPx() + fanRatio * 10.dp.toPx()
                        cp1 = Offset(start.x + spanX * 0.36f, start.y + archLift)
                        cp2 = Offset(end.x - spanX * 0.34f, end.y + archLift * 0.55f)
                    } else {
                        val spanY = end.y - start.y
                        val fanSpread = fanRatio * 18.dp.toPx()
                        cp1 = Offset(start.x, start.y + spanY * 0.52f)
                        cp2 = Offset(end.x + fanSpread * 0.35f, end.y - spanY * 0.44f)
                    }

                    path.reset()
                    path.moveTo(start.x, start.y)
                    path.cubicTo(cp1.x, cp1.y, cp2.x, cp2.y, end.x, end.y)

                    val isAmberSpell = beam.effectType == CardEffectType.CANNON_BARRAGE_SKILL ||
                        beam.effectType == CardEffectType.FINAL_SPARK_DAMAGE ||
                        beam.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_1 ||
                        beam.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_2 ||
                        beam.cardId == "card_super_mega_rocket"
                    val isCrimsonSpell = !beam.sourceIsPlayer ||
                        beam.effectType == CardEffectType.VLADIMIR_ATTACK_SKILL ||
                        beam.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
                        beam.effectType == CardEffectType.NO_MAU_TRA_MAU ||
                        beam.effectType == CardEffectType.THUY_TRIEU_MAU
                    val auraOuterColor = when {
                        isCrimsonSpell -> Color(0xFFEF4444)
                        isAmberSpell -> Color(0xFFF59E0B)
                        else -> Color(0xFF0EA5E9)
                    }
                    val ribbonColor = when {
                        isCrimsonSpell -> Color(0xFFF87171)
                        isAmberSpell -> Color(0xFFFBBF24)
                        else -> Color(0xFF38BDF8)
                    }
                    val coreColor = when {
                        isCrimsonSpell -> Color(0xFFFEE2E2)
                        isAmberSpell -> Color(0xFFFEF3C7)
                        else -> Color(0xFFE0F7FF)
                    }

                    // 1. Sleek outer aura (low alpha so multi-beams stay distinct & readable)
                    drawPath(
                        path = path,
                        color = auraOuterColor.copy(alpha = 0.18f),
                        style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // 2. Saturated thematic ribbon
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(ribbonColor.copy(alpha = 0.78f), auraOuterColor.copy(alpha = 0.92f)),
                            start = start,
                            end = end
                        ),
                        style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // 3. Crisp bright energy core
                    drawPath(
                        path = path,
                        color = coreColor.copy(alpha = 0.92f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 4. Travelling directional pulse comet from spell -> target
                    val t = phase
                    val u = 1f - t
                    val orb = Offset(
                        x = u * u * u * start.x + 3f * u * u * t * cp1.x + 3f * u * t * t * cp2.x + t * t * t * end.x,
                        y = u * u * u * start.y + 3f * u * u * t * cp1.y + 3f * u * t * t * cp2.y + t * t * t * end.y
                    )
                    drawCircle(
                        color = ribbonColor.copy(alpha = 0.42f),
                        radius = 5.5.dp.toPx(),
                        center = orb
                    )
                    drawCircle(
                        color = coreColor,
                        radius = 2.6.dp.toPx(),
                        center = orb
                    )

                    // 5. Directional arrowhead & hollow target lock ring at destination edge
                    val dirVec = end - cp2
                    val dirLen = kotlin.math.hypot(dirVec.x, dirVec.y).coerceAtLeast(1f)
                    val ux = dirVec.x / dirLen
                    val uy = dirVec.y / dirLen
                    val px = -uy
                    val py = ux
                    val base = Offset(end.x - ux * arrowSizePx, end.y - uy * arrowSizePx)
                    path.reset()
                    path.moveTo(base.x + px * (arrowSizePx * 0.62f), base.y + py * (arrowSizePx * 0.62f))
                    path.lineTo(end.x, end.y)
                    path.lineTo(base.x - px * (arrowSizePx * 0.62f), base.y - py * (arrowSizePx * 0.62f))
                    drawPath(
                        path = path,
                        color = coreColor.copy(alpha = 0.95f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = ribbonColor.copy(alpha = 0.85f),
                        radius = 4.6.dp.toPx(),
                        center = end,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }
        }

        // LAYER 3: Top-Left Opponent Nameplate + Hand Count + Match Info + Enemy Fanned Hand & Deck
        EnemyTopLeftHudBar(
            combat = combat,
            safeStart = safeStart,
            safeTop = safeTop,
            maxEnemyNameWidth = vw(12f),
            fannedCardWidth = vh(4.4f).coerceIn(16.dp, 24.dp),
            fannedCardHeight = vh(6.2f).coerceIn(22.dp, 32.dp),
            enemyDeckWidth = vh(4.2f).coerceIn(16.dp, 24.dp),
            enemyDeckHeight = vh(5.8f).coerceIn(22.dp, 30.dp),
            descFontSize = descFontSize,
            onEnemyHandBoundsChanged = { enemyHandBounds = it },
            onEnemyDeckBoundsChanged = { enemyDeckBounds = it },
            onShowPowerInfo = { showPowerInfo = true },
            onShowMatchInfo = { showMatchInfoDialog = true }
        )

        // LAYER 4: Top-Right Compact PoC Status Pill (⚡ Power, Foe Mana, Round, Forfeit)
        EnemyTopRightStatusPill(
            combat = combat,
            safeEnd = safeEnd,
            safeTop = safeTop,
            maxPowerTitleWidth = vw(14f),
            descFontSize = descFontSize,
            onShowPowerInfo = { showPowerInfo = true },
            onRequestForfeit = { showForfeitConfirm = true }
        )

        // LAYER 5: Built-in Arena Nexuses (Top-Left Red Enemy Nexus & Bottom-Left Blue Player Nexus) + Centerline Scroll Log Button
        ArenaBoardNexusOverlay(
            enemyHp = combat.enemyNexusHp,
            enemyMaxHp = combat.enemyMaxHp,
            enemyHitDelta = enemyNexusDelta,
            playerHp = combat.playerNexusHp,
            playerMaxHp = combat.playerMaxHp,
            playerHitDelta = playerNexusDelta,
            oracleProjectedEnemyHp = activeOraclePreview?.projectedEnemyNexusHp,
            oracleEnemyDelta = activeOraclePreview?.enemyNexusDelta,
            oracleProjectedPlayerHp = activeOraclePreview?.projectedPlayerNexusHp,
            oraclePlayerDelta = activeOraclePreview?.playerNexusDelta,
            highlightEnemyNexus = activePendingCard != null &&
                activeTargetTemplate?.targeting?.targetType == TargetType.UNIT_OR_NEXUS &&
                (activeTargetTemplate.targeting.targetSide == TargetSide.ENEMY ||
                    activeTargetTemplate.targeting.targetSide == TargetSide.ANY),
            highlightPlayerNexus = activePendingCard != null &&
                activeTargetTemplate?.targeting?.targetType == TargetType.UNIT_OR_NEXUS &&
                (activeTargetTemplate.targeting.targetSide == TargetSide.ALLY ||
                    activeTargetTemplate.targeting.targetSide == TargetSide.ANY),
            onEnemyNexusBoundsChanged = { enemyNexusBounds = it },
            onPlayerNexusBoundsChanged = { playerNexusBounds = it },
            onEnemyNexusClick = {
                val pending = activePendingCard
                val targetTmpl = activeTargetTemplate
                if (pending != null &&
                    targetTmpl != null &&
                    targetTmpl.targeting.targetType == TargetType.UNIT_OR_NEXUS &&
                    (targetTmpl.targeting.targetSide == TargetSide.ENEMY ||
                        targetTmpl.targeting.targetSide == TargetSide.ANY)
                ) {
                    val encoded = when {
                        targetTmpl.effectType == CardEffectType.THUY_TRIEU_MAU ->
                            encodeThuyTrieuTarget("ENEMY_NEXUS")
                        activeHuyetThuatSubSpell != null ->
                            "${activeHuyetThuatSubSpell.id}|ENEMY_NEXUS"
                        else -> "ENEMY_NEXUS"
                    }
                    dispatchTargetedCard(pending, encoded, pendingReplaceUnitId)
                    pendingHuyetThuatCard = null
                    pendingHuyetThuatSubSpell = null
                    pendingTargetCard = null
                    pendingFirstUnitId = null
                    pendingMultiAllyIds = emptyList()
                    thuyTrieuPickingFinalTarget = false
                    pendingReplaceUnitId = null
                } else {
                    showPowerInfo = true
                }
            },
            onPlayerNexusClick = {
                val pending = activePendingCard
                val targetTmpl = activeTargetTemplate
                if (pending != null &&
                    targetTmpl != null &&
                    targetTmpl.targeting.targetType == TargetType.UNIT_OR_NEXUS &&
                    (targetTmpl.targeting.targetSide == TargetSide.ALLY ||
                        targetTmpl.targeting.targetSide == TargetSide.ANY)
                ) {
                    val encoded = when {
                        targetTmpl.effectType == CardEffectType.THUY_TRIEU_MAU ->
                            encodeThuyTrieuTarget("PLAYER_NEXUS")
                        activeHuyetThuatSubSpell != null ->
                            "${activeHuyetThuatSubSpell.id}|PLAYER_NEXUS"
                        else -> "PLAYER_NEXUS"
                    }
                    dispatchTargetedCard(pending, encoded, pendingReplaceUnitId)
                    pendingHuyetThuatCard = null
                    pendingHuyetThuatSubSpell = null
                    pendingTargetCard = null
                    pendingFirstUnitId = null
                    pendingMultiAllyIds = emptyList()
                    thuyTrieuPickingFinalTarget = false
                    pendingReplaceUnitId = null
                } else {
                    showMatchInfoDialog = true
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(21f)
        )

        // Oracle's Eye + Square Carved-Gold Scroll Log Button stacked on left end of golden centerline
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = safeStart + vw(1.0f))
                .zIndex(22f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OracleEyeButton(
                size = vh(9.0f).coerceIn(36.dp, 44.dp),
                isAvailable = canUseOracle,
                isActive = isOraclePreviewActive && canUseOracle,
                onClick = {
                    if (canUseOracle) {
                        isOraclePreviewActive = !isOraclePreviewActive
                    }
                }
            )
            CenterlineScrollButton(
                size = vh(10.0f).coerceIn(38.dp, 46.dp),
                onClick = { showLogDialog = true }
            )
        }

        // LAYER 6: Bottom-Left Player Nameplate + PoC Powers + Emote + Stacked Deck Pile + Graveyard
        PlayerBottomLeftHudBar(
            combat = combat,
            championName = championName,
            activeEmote = activeEmote,
            safeStart = safeStart,
            safeBottom = safeBottom,
            playerDeckWidth = vh(7.2f).coerceIn(26.dp, 38.dp),
            playerDeckHeight = vh(10.0f).coerceIn(36.dp, 52.dp),
            descFontSize = descFontSize,
            onPlayerDeckBoundsChanged = { playerDeckBounds = it },
            onShowMatchInfo = { showMatchInfoDialog = true },
            onToggleEmotePicker = { showEmotePicker = !showEmotePicker },
            onShowGraveyard = { showGraveyardDialog = true }
        )

        // LAYER 7: Right-Edge Iconic Circular Pass/Action & Mechanical Mana Dial (aligned over img_board_arena_bg orb)
        RightManaActionDial(
            combat = combat,
            dialWidth = dialWidth,
            dialHeight = dialHeight,
            actionDiameter = actionDiameter,
            descFontSize = descFontSize,
            statFontSize = statFontSize,
            onEnterAttack = onEnterAttack,
            onCancelAttack = onCancelAttack,
            onCommitAttack = onCommitAttack,
            onCommitBlock = onCommitBlock,
            onPassTurn = onPassTurn,
            showBackdropHousing = true,
            manaPreview = activeManaPreview,
            spentRegularIndices = spentRegularIndices,
            spentSpellIndices = spentSpellIndices,
            spendAnimProgress = spendPulseProgress.value,
            refillProgress = refillProgress.value,
            conversionVisual = conversionVisual,
            onManaPlaqueClick = { showManaDetailDialog = true },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = dialEndPadding)
                .zIndex(38f)
        )

        // LAYER 7B: Center-Screen Turn & Combat Phase Banner (Tới lượt bạn / Tới lượt đối thủ / Tấn công / Phòng thủ)
        CenterTurnPhaseBannerOverlay(combat = combat)

        activeOraclePreview?.let { oracleResult ->
            OraclePreviewTopBanner(
                preview = oracleResult,
                safeTop = safeTop,
                arenaStartPadding = safeStart + vw(16.5f),
                arenaEndPadding = boardEndPadding,
                maxBannerWidth = ((maxWidth - safeStart - vw(16.5f) - boardEndPadding) * 0.85f).coerceIn(220.dp, 420.dp),
                descFontSize = descFontSize,
                onDismiss = { isOraclePreviewActive = false }
            )
        }

        // LAYER 8: Two-State Player Hand Overlay (Collapsed BottomEnd stack <-> Expanded BottomCenter fan)
        val isPlayerTurnForHand = combat.priorityHolder == PriorityHolder.PLAYER && combat.phase != CombatPhase.GAME_OVER
        val hiddenDrawnCardKeys by remember {
            derivedStateOf { activePlayerDraws.map { it.handCard.instanceId }.toSet<Any>() }
        }
        PlayerHandOverlay(
            cards = combat.playerHand,
            cardKey = { it.instanceId },
            isExpanded = isHandExpanded,
            onExpandedChange = { expanded ->
                isHandExpanded = expanded
                if (!expanded) {
                    inspectedHandCard = null
                }
            },
            canDragCards = isPlayerTurnForHand,
            draggingCardKey = (currentDrag as? ActiveDragState.HandCardDrag)?.card?.instanceId,
            hiddenCardKeys = hiddenDrawnCardKeys,
            rightCollapsedMargin = maxOf(16.dp, dialWidth * 0.18f),
            bottomCollapsedMargin = 6.dp,
            onCardBoundsChanged = { card, rect ->
                handCardBounds[card.instanceId] = rect
            },
            onCardDragStart = { card, ptr ->
                inspectedHandCard = null
                activeDrag = ActiveDragState.HandCardDrag(card, ptr, ptr)
            },
            onCardDrag = { card, ptr ->
                val startPtr = (activeDrag as? ActiveDragState.HandCardDrag)?.startPointerInRoot ?: ptr
                activeDrag = ActiveDragState.HandCardDrag(card, ptr, startPtr)
            },
            onCardDragEnd = { card, ptr -> handleHandCardDrop(card, ptr) },
            modifier = Modifier
                .fillMaxSize()
                .padding(start = safeStart, end = safeEnd, bottom = safeBottom)
                .zIndex(if (isHandExpanded) 42f else 25f)
        ) { handCard, expanded, isDragging, cardW, cardH ->
            HandCardView(
                handCard = handCard,
                effectiveCost = combat.effectivePlayCost(handCard),
                playable = combat.canPlayCard(handCard),
                isFocused = expanded && inspectedHandCard?.instanceId == handCard.instanceId,
                cardWidth = cardW,
                cardHeight = cardH,
                descFontSize = descFontSize,
                statFontSize = statFontSize,
                fanAngle = 0f,
                fanLiftY = 0.dp,
                isDragging = isDragging,
                enablePressElevation = expanded,
                showDetails = expanded || isDragging || handCard.instanceId == combat.playerHand.lastOrNull()?.instanceId,
                isFleeting = combat.effectiveIsFleeting(handCard),
                isLeveledUp = handCard.template.isChampion && combat.leveledUpPlayerChampionIds.contains(handCard.template.id),
                isLevel3 = handCard.template.id == "card_mordekaiser" && combat.mordekaiserLv3Unlocked,
                extraPowerBonus = (if (handCard.isLurker()) {
                    combat.playerLurkBonus
                } else 0) + when (handCard.template.id) {
                    "card_encroaching_mist" -> combat.playerMistStatBonus
                    "card_viego" -> combat.playerViegoStatBonus
                    "card_living_shadow" -> combat.playerLivingShadowStatBonus
                    else -> 0
                },
                extraHealthBonus = (combat.playerXersaiDeathHealthBonuses[handCard.template.id] ?: 0) + when (handCard.template.id) {
                    "card_encroaching_mist" -> combat.playerMistStatBonus
                    "card_viego" -> combat.playerViegoStatBonus
                    "card_living_shadow" -> combat.playerLivingShadowStatBonus
                    else -> 0
                },
                spellSpeedOverride = combat.effectiveSpellSpeed(handCard.template),
                testTag = "hand_card_${handCard.template.id}",
                onClick = {
                    if (!expanded) {
                        inspectedUnit = null
                        isHandExpanded = true
                    } else {
                        inspectedUnit = null
                        inspectHandDetailOnly = combat.priorityHolder != PriorityHolder.PLAYER
                        inspectedHandCard = if (inspectedHandCard?.instanceId == handCard.instanceId) null else handCard
                    }
                },
                onLongClick = {
                    inspectedUnit = null
                    inspectedStackEntry = null
                    inspectHandDetailOnly = true
                    inspectedHandCard = handCard
                }
            )
        }

        // Targeting Prompt, Drag Mana Preview, Warning Toast & Floating Drag Preview Overlays
        TargetingAndDragOverlays(
            combat = combat,
            activeReplaceCard = activeReplaceCard,
            activePendingCard = activePendingCard,
            pendingTargetTemplateOverride = activeHuyetThuatSubSpell,
            pendingFirstUnitId = pendingFirstUnitId,
            pendingMultiAllyCount = pendingMultiAllyIds.size,
            thuyTrieuPerAllyDmg = thuyTrieuPerAllyDmg,
            thuyTrieuPickingFinalTarget = thuyTrieuPickingFinalTarget,
            onToggleThuyTrieuTargetStep = { thuyTrieuPickingFinalTarget = !thuyTrieuPickingFinalTarget },
            currentDrag = currentDrag,
            inspectedHandCard = inspectedHandCard,
            dragWarningText = dragWarningText,
            rootOrigin = rootOrigin,
            arenaStartPadding = safeStart + vw(16.5f),
            arenaEndPadding = boardEndPadding,
            maxBannerWidth = ((maxWidth - safeStart - vw(16.5f) - boardEndPadding) * 0.78f).coerceIn(220.dp, 360.dp),
            warningBottomOffset = vh(24f),
            handCardWidth = handCardWidth,
            handCardHeight = handCardHeight,
            unitTileWidth = unitTileWidth,
            unitTileHeight = unitTileHeight,
            combatTileWidth = combatTileWidth,
            combatTileHeight = combatTileHeight,
            dragExpandThresholdY = maxHeight - boardBottomInset - unitTileHeight * 1.15f,
            descFontSize = descFontSize,
            statFontSize = statFontSize,
            onConfirmSingleTarget = { card, firstId ->
                dispatchTargetedCard(card, firstId, pendingReplaceUnitId)
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
                pendingReplaceUnitId = null
            },
            onTargetEnemyNexus = { card ->
                val encoded = when {
                    activeTargetTemplate?.effectType == CardEffectType.THUY_TRIEU_MAU ->
                        encodeThuyTrieuTarget("ENEMY_NEXUS")
                    activeHuyetThuatSubSpell != null ->
                        "${activeHuyetThuatSubSpell.id}|ENEMY_NEXUS"
                    else -> "ENEMY_NEXUS"
                }
                dispatchTargetedCard(card, encoded, pendingReplaceUnitId)
                pendingHuyetThuatCard = null
                pendingHuyetThuatSubSpell = null
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
                pendingReplaceUnitId = null
            },
            onTargetPlayerNexus = { card ->
                val encoded = when {
                    activeTargetTemplate?.effectType == CardEffectType.THUY_TRIEU_MAU ->
                        encodeThuyTrieuTarget("PLAYER_NEXUS")
                    activeHuyetThuatSubSpell != null ->
                        "${activeHuyetThuatSubSpell.id}|PLAYER_NEXUS"
                    else -> "PLAYER_NEXUS"
                }
                dispatchTargetedCard(card, encoded, pendingReplaceUnitId)
                pendingHuyetThuatCard = null
                pendingHuyetThuatSubSpell = null
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
                pendingReplaceUnitId = null
            },
            onCancelPendingTarget = {
                pendingHuyetThuatCard = null
                pendingHuyetThuatSubSpell = null
                pendingTargetCard = null
                pendingFirstUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
                pendingReplaceUnitId = null
            },
            onCancelPendingReplace = {
                pendingReplaceCard = null
                pendingReplaceUnitId = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
            },
            onCancelChallenger = { onSelectChallengerAttacker(null) }
        )

        // Tactile 6.5% Film Grain Overlay across the battlefield & cards
        FilmGrainOverlay(
            alpha = 0.065f,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(50f)
        )

        // Hand Card Inspect / Quick-Play Overlay
        inspectedHandCard?.let { card ->
            val inspectPreview = combat.previewManaPayment(card)
            HandCardInspectOverlay(
                card = card,
                canPlay = inspectPreview.canPlay,
                effectiveCost = inspectPreview.cardCost,
                detailOnly = inspectHandDetailOnly,
                minWidth = vw(28f),
                maxWidth = vw(42f),
                buttonHeight = maxOf(48.dp, vh(7f)),
                offsetY = -vh(5f),
                padH = vw(1.2f),
                padV = vh(1f),
                descFontSize = descFontSize,
                manaPreview = inspectPreview,
                isFleeting = combat.effectiveIsFleeting(card),
                isLeveledUp = card.template.isChampion && combat.leveledUpPlayerChampionIds.contains(card.template.id),
                spellSpeedOverride = combat.effectiveSpellSpeed(card.template),
                combat = combat,
                onPlay = {
                    triggerCardPlayOrTargeting(card, null)
                    inspectedHandCard = null
                    isHandExpanded = false
                },
                onDismiss = { inspectedHandCard = null }
            )
        }

        // Board Unit Inspect Side Popup
        inspectedUnit?.let { unit ->
            UnitInspectOverlay(
                unit = unit,
                sidePadding = vw(16f),
                minWidth = vw(26f),
                maxWidth = vw(36f),
                padH = vw(1.2f),
                padV = vh(0.8f),
                descFontSize = descFontSize,
                combat = combat,
                onDismiss = { inspectedUnit = null }
            )
        }

        // Spell Stack Inspect Popup
        inspectedStackEntry?.let { entry ->
            SpellStackInspectOverlay(
                entry = entry,
                onDismiss = { inspectedStackEntry = null }
            )
        }

        // Emote Picker Overlay
        if (showEmotePicker) {
            EmotePickerOverlay(
                safeStartPadding = safeStart + vw(3f),
                bottomPadding = safeBottom + vh(11f),
                descFontSize = descFontSize,
                onSelectEmote = { emote ->
                    activeEmote = emote
                    showEmotePicker = false
                },
                onDismiss = { showEmotePicker = false }
            )
        }

        // Card Draw Flight & 3D Flip Animation Overlay (non-touch-blocking)
        val drawOverlayCardFullHeight = ((maxHeight - safeBottom) * 0.39f).coerceIn(142.dp, 196.dp)
        val drawOverlayCardFullWidth = drawOverlayCardFullHeight * 0.6875f
        CardDrawAnimationOverlay(
            playerDrawEvents = activePlayerDraws,
            enemyDrawEvents = activeEnemyDraws,
            rootOrigin = rootOrigin,
            playerDeckBounds = playerDeckBounds,
            enemyDeckBounds = enemyDeckBounds,
            enemyHandBounds = enemyHandBounds,
            handCardBounds = handCardBounds,
            cardFullWidth = drawOverlayCardFullWidth,
            cardFullHeight = drawOverlayCardFullHeight,
            isHandExpanded = isHandExpanded,
            descFontSize = descFontSize,
            statFontSize = statFontSize,
            onPlayerDrawFinished = { finishedId, _ ->
                activePlayerDraws.removeAll { it.id == finishedId }
            },
            onEnemyDrawFinished = { finishedId ->
                activeEnemyDraws.removeAll { it.id == finishedId }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(73f)
        )

        // Spell & Skill Cast / Impact VFX Overlay (non-touch-blocking)
        SpellSkillEffectOverlay(
            events = activeSpellVfx,
            topBannerOffset = safeTop + vh(8.5f),
            resolveUnitNorm = { unitId -> resolveSingleTargetNorm(unitId) ?: lastKnownUnitNorms[unitId] },
            onFinished = { finishedId ->
                activeSpellVfx.removeAll { it.id == finishedId }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(74f)
        )

        // Predict Xer'sai Mới Nở Underground Emergence Overlay (non-touch-blocking)
        PredictBurrowSummonOverlay(
            events = activePredictSummonVfx,
            rootOrigin = rootOrigin,
            playerBenchBounds = playerBenchBounds,
            resolveUnitBounds = { unitId -> playerUnitBounds[unitId] },
            onUnitRevealed = { revealedId ->
                emergingHiddenUnitIds = emergingHiddenUnitIds - revealedId
            },
            onFinished = { finishedId ->
                val removed = activePredictSummonVfx.firstOrNull { it.id == finishedId }
                activePredictSummonVfx.removeAll { it.id == finishedId }
                if (removed != null) {
                    emergingHiddenUnitIds = emergingHiddenUnitIds - removed.unitInstanceId
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(74.5f)
        )

        // Combat Attack, Clash, Overwhelm & Strike VFX Overlay (non-touch-blocking)
        CombatStrikeEffectOverlay(
            events = activeCombatStrikes,
            onFinished = { finishedId ->
                activeCombatStrikes.removeAll { it.id == finishedId }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(75f)
        )

        // Tahm Kench Lv2 Obliterate Enemies & Release Allies Board VFX Overlay
        TahmFeastReleaseOverlay(
            events = activeTahmFeastVfx,
            resolveUnitNorm = { unitId -> resolveSingleTargetNorm(unitId) },
            onFinished = { finishedId ->
                activeTahmFeastVfx.removeAll { it.id == finishedId }
            },
            modifier = Modifier
                .fillMaxSize()
                .zIndex(76f)
        )

        // Champion Level-Up (Lv2) Showcase Overlay Animation
        activeLevelUpBanner?.let { leveledChamp ->
            ChampionLevelUpBannerOverlay(
                unit = leveledChamp,
                tahmFeastSummary = if (leveledChamp.template.id == "card_tahm_kench") activeTahmLevelUpSummary else null,
                onDismiss = {
                    activeLevelUpBanner = null
                    activeTahmLevelUpSummary = null
                }
            )
        }
    }

    if (showPowerInfo) {
        EnemyPowerDialog(combat = combat, onDismiss = { showPowerInfo = false })
    }
    if (showLogDialog) {
        CombatLogDialog(combat = combat, onDismiss = { showLogDialog = false })
    }
    if (showGraveyardDialog) {
        GraveyardDialog(combat = combat, onDismiss = { showGraveyardDialog = false })
    }
    if (showMatchInfoDialog) {
        MatchInfoDialog(combat = combat, onDismiss = { showMatchInfoDialog = false })
    }
    if (showManaDetailDialog) {
        ManaDetailDialog(combat = combat, onDismiss = { showManaDetailDialog = false })
    }
    if (showForfeitConfirm) {
        ForfeitConfirmDialog(
            onConfirmForfeit = {
                showForfeitConfirm = false
                onAbandonRun()
            },
            onDismiss = { showForfeitConfirm = false }
        )
    }
    combat.pendingTransformChoice?.let { choice ->
        FollowerTransformChoiceDialog(
            optionCardIds = choice.optionCardIds,
            onChoose = onChooseFollowerTransform
        )
    }
    combat.pendingHandShuffleChoice?.let { choice ->
        val candidates = combat.playerHand.filter { it.instanceId in choice.candidateInstanceIds }
        if (candidates.isNotEmpty()) {
            HandShuffleChoiceDialog(
                title = choice.sourceSpellName,
                handCards = candidates,
                mode = choice.mode,
                onChoose = onChooseHandCardToShuffle
            )
        }
    }
    combat.pendingHandBuffChoice?.let { choice ->
        val candidates = combat.playerHand.filter { it.instanceId in choice.candidateInstanceIds }
        if (candidates.isNotEmpty()) {
            HandBuffChoiceDialog(
                title = choice.sourceName,
                powerGain = choice.powerGain,
                healthGain = choice.healthGain,
                handCards = candidates,
                onChoose = onChooseHandCardToBuff
            )
        }
    }
    combat.pendingPredictChoice?.let { choice ->
        val candidates = choice.candidateInstanceIds.mapNotNull { cid ->
            combat.playerDrawPile.find { it.instanceId == cid }
        }
        if (candidates.isNotEmpty()) {
            PredictChoiceDialog(
                title = choice.sourceName,
                candidates = candidates,
                onChoose = onChoosePredictCard
            )
        }
    }
    pendingHuyetThuatCard?.takeIf { pendingHuyetThuatSubSpell == null }?.let { huyetCard ->
        val thuyTrieuPerAllyDmg = remember(
            combat.equippedRelics,
            combat.activePowers,
            combat.bonusSpellDamage,
            combat.championId,
            combat.starLevel
        ) {
            val tmpl = CardCatalog.getCard("card_thuy_trieu_mau")
            CombatEngine.calculateFinalDamage(
                baseDamage = maxOf(1, tmpl.effectValue),
                card = tmpl,
                state = combat,
                sourceIsPlayer = true
            )
        }
        val hasAllyTarget = remember(combat.playerBoard) {
            combat.playerBoard.any { it.template.type != CardType.LANDMARK }
        }
        HuyetThuatChoiceDialog(
            thuyTrieuPerAllyDmg = thuyTrieuPerAllyDmg,
            hasAllyTarget = hasAllyTarget,
            onChooseSpell = { chosenId ->
                when (chosenId) {
                    "card_thuong_vu_huyet_sac" -> {
                        dispatchTargetedCard(huyetCard, "card_thuong_vu_huyet_sac", null)
                        pendingHuyetThuatCard = null
                        pendingHuyetThuatSubSpell = null
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                    }
                    "card_ho_mau" -> {
                        if (hasAllyTarget) {
                            pendingHuyetThuatSubSpell = CardCatalog.getCard("card_ho_mau")
                            pendingMultiAllyIds = emptyList()
                            thuyTrieuPickingFinalTarget = false
                        } else {
                            dragWarningText = "Cần ít nhất 1 đồng minh trên bàn cho Hồ Máu!"
                        }
                    }
                    "card_thuy_trieu_mau" -> {
                        pendingHuyetThuatSubSpell = CardCatalog.getCard("card_thuy_trieu_mau")
                        pendingMultiAllyIds = emptyList()
                        thuyTrieuPickingFinalTarget = false
                    }
                }
            },
            onDismiss = {
                pendingHuyetThuatCard = null
                pendingHuyetThuatSubSpell = null
                pendingMultiAllyIds = emptyList()
                thuyTrieuPickingFinalTarget = false
            }
        )
    }
    CombatGameOverDialog(
        combat = combat,
        revivesRemaining = revivesRemaining,
        onVictoryContinue = onVictoryContinue,
        onUseRevive = onUseRevive,
        onAcceptDefeat = onAcceptDefeat
    )
}
