package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.OraclePreviewResult
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.UnitOnBoard
import com.example.ui.theme.ArcaneCyan
import com.example.ui.theme.CrimsonNexus
import com.example.ui.theme.DarkButtonInk
import com.example.ui.theme.EmeraldHeal
import com.example.ui.theme.HextechGold
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.LegendaryAmber
import com.example.ui.theme.ParchmentWhite

enum class BattleBoardDropHighlight {
    NONE,
    VALID,
    INVALID
}

/**
 * Seamless LoR Path of Champions three-tier landscape battlefield:
 * 1. Top: AI Bench anchored along top carved stone rim (up to 6 units, no empty slot boxes)
 * 2. Center: Frosted ice arena over the golden centerline for active combat lanes & floating circular spell stack
 * 3. Bottom: Player Bench anchored along bottom carved stone rim (up to 6 units)
 */
@Composable
fun BattleBoard(
    combat: CombatState,
    modifier: Modifier = Modifier,
    playerBenchHighlight: BattleBoardDropHighlight = BattleBoardDropHighlight.NONE,
    battlefieldHighlight: BattleBoardDropHighlight = BattleBoardDropHighlight.NONE,
    draggingBenchUnitId: String? = null,
    draggingCombatUnitId: String? = null,
    isDraggingBenchBlocker: Boolean = false,
    draggedBenchUnit: UnitOnBoard? = null,
    draggedCombatUnit: UnitOnBoard? = null,
    tileWidthOverride: Dp? = null,
    tileHeightOverride: Dp? = null,
    combatTileWidthOverride: Dp? = null,
    combatTileHeightOverride: Dp? = null,
    unitGapOverride: Dp? = null,
    statFontSizeOverride: TextUnit? = null,
    descFontSizeOverride: TextUnit? = null,
    highlightedTargetEnemyIds: Set<String> = emptySet(),
    highlightedTargetAllyIds: Set<String> = emptySet(),
    preselectedTargetIds: Set<String> = emptySet(),
    emergingHiddenUnitIds: Set<String> = emptySet(),
    oraclePreview: OraclePreviewResult? = null,
    onPlayerBenchBoundsChanged: (Rect) -> Unit = {},
    onSharedBattlefieldBoundsChanged: (Rect) -> Unit = {},
    onEnemyAttackerBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onEnemyBenchUnitBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onPlayerUnitBoundsChanged: (String, Rect) -> Unit = { _, _ -> },
    onPlayerUnitClick: (UnitOnBoard) -> Unit = {},
    onEnemyUnitClick: (UnitOnBoard) -> Unit = {},
    onUnitLongClick: (UnitOnBoard) -> Unit = {},
    onBenchUnitDragStart: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onBenchUnitDrag: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onBenchUnitDragEnd: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onCombatUnitDragStart: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onCombatUnitDrag: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onCombatUnitDragEnd: (UnitOnBoard, Offset) -> Unit = { _, _ -> },
    onResolveStack: () -> Unit = {},
    onInspectStackEntry: (SpellStackEntry) -> Unit = {},
    highlightedStackEntryIds: Set<String> = emptySet(),
    onStackEntryClick: ((SpellStackEntry) -> Unit)? = null,
    onStackEntryBoundsChanged: (String, Rect) -> Unit = { _, _ -> }
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("battle_board")
    ) {
        val boardWidth = maxWidth
        val zoneSpacing = (maxHeight * 0.008f).coerceIn(2.dp, 4.dp)
        val usableHeight = (maxHeight - zoneSpacing * 2).coerceAtLeast(156.dp)

        val benchWeight = 0.245f
        val fieldWeight = 0.51f
        val benchZoneHeight = usableHeight * benchWeight
        val fieldZoneHeight = usableHeight * fieldWeight

        val unitGap = unitGapOverride ?: (boardWidth * 0.014f).coerceIn(5.dp, 14.dp)
        val maxSlotWidth = ((boardWidth - 16.dp - unitGap * 5) / 6f).coerceAtLeast(48.dp)
        val computedTileHeight = (usableHeight * 0.23f).coerceAtLeast(54.dp)
        val computedTileWidth = minOf(maxSlotWidth, computedTileHeight * 0.76f).coerceAtLeast(48.dp)

        val tileHeight = tileHeightOverride?.let { minOf(it, benchZoneHeight.coerceAtLeast(54.dp)) } ?: computedTileHeight
        val tileWidth = tileWidthOverride?.let { minOf(it, maxSlotWidth, tileHeight * 0.78f).coerceAtLeast(48.dp) } ?: computedTileWidth
        val computedCombatHeight = (usableHeight * 0.205f).coerceAtLeast(54.dp)
        val computedCombatWidth = computedCombatHeight * 1.58f
        val combatTileHeight = combatTileHeightOverride ?: computedCombatHeight
        val combatTileWidth = combatTileWidthOverride ?: computedCombatWidth
        val statFontSize = statFontSizeOverride ?: (usableHeight.value * 0.036f).coerceIn(11f, 17f).sp
        val descFontSize = descFontSizeOverride ?: (usableHeight.value * 0.025f).coerceIn(9.5f, 13f).sp

        // Partition units so no unit renders simultaneously on Bench and Shared Battlefield
        val (enemyBenchUnits, playerBenchUnits) = remember(
            combat.phase,
            combat.playerInitiatedCombat,
            combat.challengedPairings,
            combat.attackingUnitIds,
            combat.blockPairings,
            combat.enemyBoard,
            combat.playerBoard
        ) {
            val enemyCombatIds = when {
                combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE && combat.playerInitiatedCombat ->
                    combat.challengedPairings.values.toSet()
                combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && !combat.playerInitiatedCombat ->
                    combat.attackingUnitIds.toSet()
                combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && combat.playerInitiatedCombat ->
                    combat.blockPairings.values.toSet()
                else -> emptySet()
            }
            val enemyBench = combat.enemyBoard.filterNot { enemyCombatIds.contains(it.instanceId) }

            val playerAttackingIds = if (combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
                (combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && combat.playerInitiatedCombat)
            ) {
                combat.attackingUnitIds.toSet()
            } else {
                emptySet()
            }
            val playerBlockingIds = if (combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && !combat.playerInitiatedCombat) {
                combat.blockPairings.values.toSet()
            } else {
                emptySet()
            }
            val playerBench = combat.playerBoard.filterNot {
                playerAttackingIds.contains(it.instanceId) || playerBlockingIds.contains(it.instanceId)
            }
            enemyBench to playerBench
        }

        val vladimirDrainTargets = remember(
            combat.spellStack,
            combat.phase,
            combat.playerInitiatedCombat,
            combat.attackingUnitIds,
            combat.playerBoard,
            combat.enemyBoard,
            combat.activePowers,
            combat.equippedRelics,
            combat.bonusSpellDamage
        ) {
            buildMap<String, Int> {
                combat.spellStack.forEach { entry ->
                    when (entry.card.effectType) {
                        CardEffectType.VLADIMIR_ATTACK_SKILL -> {
                            val dmg = CombatEngine.calculateFinalDamage(
                                baseDamage = maxOf(1, entry.card.effectValue),
                                card = entry.card,
                                state = combat,
                                sourceIsPlayer = entry.sourceIsPlayer,
                                extraBonus = entry.damageBonus
                            )
                            entry.targetUnitId?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach { id ->
                                put(id, (get(id) ?: 0) + dmg)
                            }
                        }
                        CardEffectType.VLADIMIR_CRIMSON_PACT,
                        CardEffectType.THUY_TRIEU_MAU -> {
                            val parts = entry.targetUnitId?.split("|") ?: emptyList()
                            if (parts.size >= 2) {
                                val dmg = CombatEngine.calculateFinalDamage(
                                    baseDamage = maxOf(1, entry.card.effectValue),
                                    card = entry.card,
                                    state = combat,
                                    sourceIsPlayer = entry.sourceIsPlayer,
                                    extraBonus = entry.damageBonus
                                )
                                parts[0].split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { id ->
                                    put(id, (get(id) ?: 0) + dmg)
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
                    val skillCard = CardCatalog.getCard("skill_vladimir_attack")
                    val dmg = CombatEngine.calculateFinalDamage(
                        baseDamage = maxOf(1, skillCard.effectValue),
                        card = skillCard,
                        state = combat,
                        sourceIsPlayer = true,
                        extraBonus = 0
                    )
                    combat.attackingUnitIds.forEachIndexed { idx, atkId ->
                        val atk = combat.playerBoard.find { it.instanceId == atkId }
                        if (atk != null && atk.template.id == "card_vladimir" && atk.isLeveledUp && !atk.isSilenced && !atk.isStunned) {
                            combat.attackingUnitIds.drop(idx + 1).forEach { rId ->
                                if (combat.playerBoard.any { it.instanceId == rId && it.template.type != CardType.LANDMARK }) {
                                    put(rId, (get(rId) ?: 0) + dmg)
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(zoneSpacing)
        ) {
            // 1. TOP RIM: Seamless AI Bench (up to 6 units, auto-centered)
            SeamlessBenchZone(
                units = enemyBenchUnits,
                isEnemy = true,
                combat = combat,
                availableWidth = boardWidth,
                tileWidth = tileWidth,
                tileHeight = tileHeight,
                unitGap = unitGap,
                statFontSize = statFontSize,
                dropHighlight = BattleBoardDropHighlight.NONE,
                draggingUnitId = null,
                highlightedTargetIds = highlightedTargetEnemyIds,
                preselectedTargetIds = preselectedTargetIds,
                oracleOutcomes = oraclePreview?.enemyUnitOutcomes ?: emptyMap(),
                zoneTestTag = "enemy_bench_zone",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(benchWeight),
                onUnitBoundsChanged = onEnemyBenchUnitBoundsChanged,
                onUnitClick = onEnemyUnitClick,
                onUnitLongClick = onUnitLongClick,
                onUnitDragStart = null,
                onUnitDrag = null,
                onUnitDragEnd = null
            )

            // 2. CENTER ARENA: Open Frosted Ice Battlefield + Floating Center-Left Circular Spell Stack
            SeamlessIceBattlefieldZone(
                combat = combat,
                availableWidth = boardWidth,
                zoneHeight = fieldZoneHeight,
                combatTileWidth = combatTileWidth,
                combatTileHeight = combatTileHeight,
                unitGap = unitGap,
                statFontSize = statFontSize,
                descFontSize = descFontSize,
                dropHighlight = battlefieldHighlight,
                draggingUnitId = draggingCombatUnitId,
                isDraggingBenchBlocker = isDraggingBenchBlocker,
                draggedBenchUnit = draggedBenchUnit,
                draggedCombatUnit = draggedCombatUnit,
                highlightedTargetEnemyIds = highlightedTargetEnemyIds,
                highlightedTargetAllyIds = highlightedTargetAllyIds,
                preselectedTargetIds = preselectedTargetIds,
                vladimirDrainTargets = vladimirDrainTargets,
                oraclePreview = oraclePreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(fieldWeight),
                onBoundsChanged = onSharedBattlefieldBoundsChanged,
                onEnemyAttackerBoundsChanged = onEnemyAttackerBoundsChanged,
                onEnemyUnitBoundsChanged = onEnemyBenchUnitBoundsChanged,
                onPlayerUnitBoundsChanged = onPlayerUnitBoundsChanged,
                onPlayerUnitClick = onPlayerUnitClick,
                onEnemyUnitClick = onEnemyUnitClick,
                onUnitLongClick = onUnitLongClick,
                onCombatUnitDragStart = onCombatUnitDragStart,
                onCombatUnitDrag = onCombatUnitDrag,
                onCombatUnitDragEnd = onCombatUnitDragEnd,
                onResolveStack = onResolveStack,
                onInspectStackEntry = onInspectStackEntry,
                highlightedStackEntryIds = highlightedStackEntryIds,
                onStackEntryClick = onStackEntryClick,
                onStackEntryBoundsChanged = onStackEntryBoundsChanged
            )

            // 3. BOTTOM RIM: Seamless Player Bench (up to 6 units, anchored near bottom)
            SeamlessBenchZone(
                units = playerBenchUnits,
                isEnemy = false,
                combat = combat,
                availableWidth = boardWidth,
                tileWidth = tileWidth,
                tileHeight = tileHeight,
                unitGap = unitGap,
                statFontSize = statFontSize,
                dropHighlight = playerBenchHighlight,
                draggingUnitId = draggingBenchUnitId,
                highlightedTargetIds = highlightedTargetAllyIds,
                preselectedTargetIds = preselectedTargetIds,
                hiddenUnitIds = emergingHiddenUnitIds,
                vladimirDrainTargets = vladimirDrainTargets,
                oracleOutcomes = oraclePreview?.playerUnitOutcomes ?: emptyMap(),
                zoneTestTag = "player_bench_zone",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(benchWeight)
                    .onGloballyPositioned { onPlayerBenchBoundsChanged(it.boundsInRoot()) },
                onUnitBoundsChanged = onPlayerUnitBoundsChanged,
                onUnitClick = onPlayerUnitClick,
                onUnitLongClick = onUnitLongClick,
                onUnitDragStart = onBenchUnitDragStart,
                onUnitDrag = onBenchUnitDrag,
                onUnitDragEnd = onBenchUnitDragEnd
            )
        }
    }
}

@Composable
private fun SeamlessBenchZone(
    units: List<UnitOnBoard>,
    isEnemy: Boolean,
    combat: CombatState,
    availableWidth: Dp,
    tileWidth: Dp,
    tileHeight: Dp,
    unitGap: Dp,
    statFontSize: TextUnit,
    dropHighlight: BattleBoardDropHighlight,
    draggingUnitId: String?,
    highlightedTargetIds: Set<String>,
    preselectedTargetIds: Set<String> = emptySet(),
    hiddenUnitIds: Set<String> = emptySet(),
    vladimirDrainTargets: Map<String, Int> = emptyMap(),
    oracleOutcomes: Map<String, com.example.engine.OracleUnitOutcome> = emptyMap(),
    zoneTestTag: String,
    modifier: Modifier = Modifier,
    onUnitBoundsChanged: (String, Rect) -> Unit,
    onUnitClick: (UnitOnBoard) -> Unit,
    onUnitLongClick: (UnitOnBoard) -> Unit,
    onUnitDragStart: ((UnitOnBoard, Offset) -> Unit)?,
    onUnitDrag: ((UnitOnBoard, Offset) -> Unit)?,
    onUnitDragEnd: ((UnitOnBoard, Offset) -> Unit)?
) {
    val dropModifier = when (dropHighlight) {
        BattleBoardDropHighlight.VALID -> Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ArcaneCyan.copy(alpha = 0.14f), ArcaneCyan.copy(alpha = 0.05f))
                )
            )
            .border(1.6.dp, ArcaneCyan.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
        BattleBoardDropHighlight.INVALID -> Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CrimsonNexus.copy(alpha = 0.12f))
            .border(1.4.dp, CrimsonNexus.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
        BattleBoardDropHighlight.NONE -> Modifier
    }

    Box(
        modifier = modifier
            .testTag(zoneTestTag)
            .then(dropModifier),
        contentAlignment = if (isEnemy) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        if (units.isNotEmpty()) {
            val isBlockCandidatePhase = !isEnemy &&
                combat.priorityHolder == PriorityHolder.PLAYER &&
                combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                !combat.playerInitiatedCombat &&
                combat.selectedEnemyAttackerForBlock != null
            val targetEnemy = if (isBlockCandidatePhase) {
                combat.enemyBoard.find { it.instanceId == combat.selectedEnemyAttackerForBlock }
            } else {
                null
            }

            val visibleUnits = units.take(6)
            val totalRowWidth = tileWidth * visibleUnits.size + unitGap * (visibleUnits.size - 1).coerceAtLeast(0)
            val needsScroll = totalRowWidth > (availableWidth - 8.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(unitGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                visibleUnits.forEach { unit ->
                    key(unit.instanceId) {
                    val canDragUnit = !isEnemy &&
                        onUnitDragStart != null &&
                        combat.priorityHolder == PriorityHolder.PLAYER &&
                        ((combat.phase == CombatPhase.MAIN_ACTION_PHASE &&
                            combat.playerHasAttackToken &&
                            combat.spellStack.isEmpty() &&
                            unit.canAttack) ||
                            (combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                                combat.playerHasAttackToken &&
                                combat.playerInitiatedCombat &&
                                combat.spellStack.isEmpty() &&
                                unit.canAttack) ||
                            (combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                                !combat.playerInitiatedCombat &&
                                !combat.blockCommitted &&
                                unit.canBlock))

                    var itemCoords by remember(unit.instanceId) { mutableStateOf<LayoutCoordinates?>(null) }
                    val latestUnit by rememberUpdatedState(unit)
                    val latestOnDragStart by rememberUpdatedState(onUnitDragStart)
                    val latestOnDrag by rememberUpdatedState(onUnitDrag)
                    val latestOnDragEnd by rememberUpdatedState(onUnitDragEnd)

                    Box(
                        modifier = Modifier
                            .onGloballyPositioned {
                                itemCoords = it
                                onUnitBoundsChanged(unit.instanceId, it.boundsInRoot())
                            }
                            .then(
                                if (canDragUnit) {
                                    Modifier.pointerInput(unit.instanceId, canDragUnit) {
                                        var latestRootPos = Offset.Zero
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                latestRootPos = itemCoords?.localToRoot(localOffset) ?: localOffset
                                                latestOnDragStart?.invoke(latestUnit, latestRootPos)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                latestRootPos = itemCoords?.localToRoot(change.position) ?: change.position
                                                latestOnDrag?.invoke(latestUnit, latestRootPos)
                                            },
                                            onDragEnd = { latestOnDragEnd?.invoke(latestUnit, latestRootPos) },
                                            onDragCancel = { latestOnDragEnd?.invoke(latestUnit, Offset(-9999f, -9999f)) }
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        val selectedChallengerUnit = combat.selectedAttackerForChallenger?.let { cid ->
                            combat.playerBoard.find { it.instanceId == cid }
                        }
                        val isChallengerEligible = isEnemy &&
                            selectedChallengerUnit != null &&
                            unit.template.type != CardType.LANDMARK &&
                            !unit.isStunned &&
                            !unit.isShackled &&
                            (selectedChallengerUnit.keywords.contains(Keyword.CHALLENGER) ||
                                unit.keywords.contains(Keyword.VULNERABLE) ||
                                unit.keywords.contains(Keyword.AGITATED))
                        val isTargetHighlighted = highlightedTargetIds.contains(unit.instanceId)
                        val enemyRageActive = combat.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
                        UnitToken(
                            unit = unit,
                            isAttacking = combat.attackingUnitIds.contains(unit.instanceId),
                            isSelected = (isEnemy && combat.selectedEnemyAttackerForBlock == unit.instanceId) ||
                                isTargetHighlighted ||
                                isChallengerEligible,
                            isTargetLocked = preselectedTargetIds.contains(unit.instanceId),
                            isValidBlockCandidate = targetEnemy != null &&
                                unit.canBlockAttacker(targetEnemy) &&
                                (!enemyRageActive || unit.effectivePower > 3),
                            isDragging = draggingUnitId == unit.instanceId,
                            oracleOutcome = oracleOutcomes[unit.instanceId],
                            skillDrainDamage = vladimirDrainTargets[unit.instanceId],
                            tileWidth = tileWidth,
                            tileHeight = tileHeight,
                            statFontSize = statFontSize,
                            testTag = "board_unit_${unit.instanceId}",
                            modifier = Modifier.graphicsLayer {
                                alpha = if (unit.instanceId in hiddenUnitIds) 0f else 1f
                            },
                            onClick = { onUnitClick(unit) },
                            onLongClick = { onUnitLongClick(unit) }
                        )
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeamlessIceBattlefieldZone(
    combat: CombatState,
    availableWidth: Dp,
    zoneHeight: Dp,
    combatTileWidth: Dp,
    combatTileHeight: Dp,
    unitGap: Dp,
    statFontSize: TextUnit,
    descFontSize: TextUnit,
    dropHighlight: BattleBoardDropHighlight,
    draggingUnitId: String?,
    isDraggingBenchBlocker: Boolean,
    draggedBenchUnit: UnitOnBoard?,
    draggedCombatUnit: UnitOnBoard? = null,
    highlightedTargetEnemyIds: Set<String>,
    highlightedTargetAllyIds: Set<String>,
    preselectedTargetIds: Set<String> = emptySet(),
    vladimirDrainTargets: Map<String, Int> = emptyMap(),
    oraclePreview: OraclePreviewResult? = null,
    modifier: Modifier = Modifier,
    onBoundsChanged: (Rect) -> Unit,
    onEnemyAttackerBoundsChanged: (String, Rect) -> Unit,
    onEnemyUnitBoundsChanged: (String, Rect) -> Unit,
    onPlayerUnitBoundsChanged: (String, Rect) -> Unit,
    onPlayerUnitClick: (UnitOnBoard) -> Unit,
    onEnemyUnitClick: (UnitOnBoard) -> Unit,
    onUnitLongClick: (UnitOnBoard) -> Unit,
    onCombatUnitDragStart: (UnitOnBoard, Offset) -> Unit,
    onCombatUnitDrag: (UnitOnBoard, Offset) -> Unit,
    onCombatUnitDragEnd: (UnitOnBoard, Offset) -> Unit,
    onResolveStack: () -> Unit,
    onInspectStackEntry: (SpellStackEntry) -> Unit,
    highlightedStackEntryIds: Set<String> = emptySet(),
    onStackEntryClick: ((SpellStackEntry) -> Unit)? = null,
    onStackEntryBoundsChanged: (String, Rect) -> Unit
) {
    val isPlayerPriority = combat.priorityHolder == PriorityHolder.PLAYER
    val hasActiveCombatUnits = combat.attackingUnitIds.isNotEmpty() &&
        (combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE || combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE)

    val dropModifier = when (dropHighlight) {
        BattleBoardDropHighlight.VALID -> Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ArcaneCyan.copy(alpha = 0.14f), ArcaneCyan.copy(alpha = 0.06f))
                )
            )
            .border(1.6.dp, ArcaneCyan.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
        BattleBoardDropHighlight.INVALID -> Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CrimsonNexus.copy(alpha = 0.12f))
            .border(1.4.dp, CrimsonNexus.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        BattleBoardDropHighlight.NONE -> Modifier
    }

    Box(
        modifier = modifier
            .testTag("shared_battlefield_zone")
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .then(dropModifier),
        contentAlignment = Alignment.Center
    ) {
        // Active Combat Lanes split cleanly above (enemy side) and below (player side) the golden centerline
        if (hasActiveCombatUnits) {
            val connectorHeight = (zoneHeight * 0.03f).coerceIn(4.dp, 8.dp)
            val laneHalfHeight = ((zoneHeight - connectorHeight - 4.dp) / 2f).coerceAtLeast(50.dp)
            val laneCombatHeight = minOf(combatTileHeight, laneHalfHeight - 2.dp).coerceAtLeast(50.dp)
            val idealCombatWidth = maxOf(combatTileWidth, laneCombatHeight * 1.58f)

            if (combat.playerInitiatedCombat) {
                val attackers = remember(combat.attackingUnitIds, combat.playerBoard) {
                    combat.attackingUnitIds.mapNotNull { id ->
                        combat.playerBoard.find { it.instanceId == id }
                    }.take(6)
                }
                val showEmptyAttackSlot = combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                    isPlayerPriority &&
                    combat.spellStack.isEmpty() &&
                    attackers.size < 6
                val slotCount = (attackers.size + if (showEmptyAttackSlot) 1 else 0).coerceAtLeast(1)
                val maxItemWidth = ((availableWidth - 8.dp - unitGap * (slotCount - 1).coerceAtLeast(0)) / slotCount)
                val laneCombatWidth = minOf(idealCombatWidth, maxItemWidth).coerceAtLeast(62.dp)
                val totalRowWidth = laneCombatWidth * slotCount + unitGap * (slotCount - 1).coerceAtLeast(0)
                val needsScroll = totalRowWidth > (availableWidth - 8.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(zoneHeight)
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                        .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp) else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(unitGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    attackers.forEach { atk ->
                        key(atk.instanceId) {
                        var atkCoords by remember(atk.instanceId) { mutableStateOf<LayoutCoordinates?>(null) }
                        val latestAtk by rememberUpdatedState(atk)
                        val aiBlockerId = combat.blockPairings[atk.instanceId] ?: combat.challengedPairings[atk.instanceId]
                        val aiBlocker = aiBlockerId?.let { id -> combat.enemyBoard.find { it.instanceId == id } }
                        val isGhostBlocked = aiBlocker == null && combat.confirmedBlockedAttackerIds.contains(atk.instanceId)
                        val isChallengerSelected = combat.selectedAttackerForChallenger == atk.instanceId
                        val isChallengedPreview = combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                            combat.challengedPairings[atk.instanceId] != null
                        val hasPullableEnemy = if (atk.keywords.contains(Keyword.CHALLENGER)) {
                            combat.enemyBoard.any { it.canBeChallenged }
                        } else {
                            combat.enemyBoard.any {
                                (it.keywords.contains(Keyword.VULNERABLE) || it.keywords.contains(Keyword.AGITATED)) && it.canBeChallenged
                            }
                        }
                        val canPullHint = aiBlocker == null &&
                            !isGhostBlocked &&
                            combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                            hasPullableEnemy
                        val showClashLine = aiBlocker != null || isGhostBlocked

                        Column(
                            modifier = Modifier.height(zoneHeight),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // UPPER HALF (strictly above golden centerline): Opposing AI blocker, Ghost-Block, or compact Challenger pull pill
                            Box(
                                modifier = Modifier
                                    .size(width = laneCombatWidth, height = laneHalfHeight)
                                    .padding(top = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (aiBlocker != null) {
                                    Box(
                                        modifier = Modifier.onGloballyPositioned {
                                            onEnemyUnitBoundsChanged(aiBlocker.instanceId, it.boundsInRoot())
                                        }
                                    ) {
                                        UnitToken(
                                            unit = aiBlocker,
                                            isBlockingLabel = if (isChallengedPreview) "BỊ KÉO" else "CHẶN",
                                            isSelected = highlightedTargetEnemyIds.contains(aiBlocker.instanceId),
                                            isTargetLocked = preselectedTargetIds.contains(aiBlocker.instanceId),
                                            isCombatExpanded = true,
                                            oracleOutcome = oraclePreview?.enemyUnitOutcomes?.get(aiBlocker.instanceId),
                                            tileWidth = laneCombatWidth,
                                            tileHeight = laneCombatHeight,
                                            statFontSize = (statFontSize.value * 0.90f).coerceAtLeast(10f).sp,
                                            testTag = "board_unit_${aiBlocker.instanceId}",
                                            onClick = { onEnemyUnitClick(aiBlocker) },
                                            onLongClick = { onUnitLongClick(aiBlocker) }
                                        )
                                    }
                                } else if (isGhostBlocked) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = laneCombatWidth, height = (laneCombatHeight * 0.68f).coerceAtLeast(32.dp))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ArcaneCyan.copy(alpha = 0.14f))
                                            .border(1.3.dp, ArcaneCyan.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                            .testTag("ghost_block_${atk.instanceId}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = "Đã Bị Chặn",
                                                tint = ArcaneCyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "ĐÃ CHẶN",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ArcaneCyan
                                            )
                                        }
                                    }
                                } else if (canPullHint) {
                                    Surface(
                                        modifier = Modifier
                                            .padding(bottom = 4.dp)
                                            .clickable { onPlayerUnitClick(atk) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isChallengerSelected) ArcaneCyan.copy(alpha = 0.25f) else Color(0xD91A2B45),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (isChallengerSelected) ArcaneCyan else HextechGoldBright
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SportsKabaddi,
                                                contentDescription = "Kéo Địch Thách Đấu",
                                                tint = if (isChallengerSelected) ArcaneCyan else HextechGoldBright,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (isChallengerSelected) "CHỌN ĐỊCH" else "KÉO",
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isChallengerSelected) ArcaneCyan else HextechGoldBright
                                            )
                                        }
                                    }
                                }
                            }

                            // CENTER CLASH CONNECTOR across the golden centerline
                            Box(
                                modifier = Modifier.size(width = 14.dp, height = connectorHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                if (showClashLine) {
                                    val clashColor = if (aiBlocker != null) CrimsonNexus else ArcaneCyan
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        if (size.width <= 1f || size.height <= 1f) return@Canvas
                                        val midX = size.width / 2f
                                        val midY = size.height / 2f
                                        drawLine(
                                            color = clashColor.copy(alpha = 0.35f),
                                            start = Offset(midX, size.height),
                                            end = Offset(midX, 0f),
                                            strokeWidth = 7f,
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = clashColor,
                                            start = Offset(midX, size.height),
                                            end = Offset(midX, 0f),
                                            strokeWidth = 3.6f,
                                            cap = StrokeCap.Round
                                        )
                                        drawCircle(
                                            color = HextechGoldBright,
                                            radius = 2.6.dp.toPx(),
                                            center = Offset(midX, midY)
                                        )
                                    }
                                }
                            }

                            // LOWER HALF (strictly below golden centerline, ~Y: 58%–76%): Wide 16:10 Player Attacker Token
                            val canDragAttacker = combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                                isPlayerPriority &&
                                combat.playerHasAttackToken &&
                                combat.spellStack.isEmpty()
                            val latestDragStart by rememberUpdatedState(onCombatUnitDragStart)
                            val latestDrag by rememberUpdatedState(onCombatUnitDrag)
                            val latestDragEnd by rememberUpdatedState(onCombatUnitDragEnd)
                            Box(
                                modifier = Modifier
                                    .size(width = laneCombatWidth, height = laneHalfHeight)
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .onGloballyPositioned {
                                            atkCoords = it
                                            onPlayerUnitBoundsChanged(atk.instanceId, it.boundsInRoot())
                                        }
                                        .then(
                                            if (canDragAttacker) {
                                                Modifier.pointerInput(atk.instanceId, canDragAttacker) {
                                                    var latestRoot = Offset.Zero
                                                    detectDragGestures(
                                                        onDragStart = { local ->
                                                            latestRoot = atkCoords?.localToRoot(local) ?: local
                                                            latestDragStart(latestAtk, latestRoot)
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            latestRoot = atkCoords?.localToRoot(change.position) ?: change.position
                                                            latestDrag(latestAtk, latestRoot)
                                                        },
                                                        onDragEnd = { latestDragEnd(latestAtk, latestRoot) },
                                                        onDragCancel = { latestDragEnd(latestAtk, Offset(-9999f, -9999f)) }
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    UnitToken(
                                        unit = atk,
                                        isAttacking = true,
                                        isSelected = isChallengerSelected || highlightedTargetAllyIds.contains(atk.instanceId) ||
                                            (combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE && highlightedTargetAllyIds.isEmpty() && highlightedTargetEnemyIds.isEmpty()),
                                        isTargetLocked = preselectedTargetIds.contains(atk.instanceId),
                                        isDragging = draggingUnitId == atk.instanceId,
                                        isCombatExpanded = true,
                                        oracleOutcome = oraclePreview?.playerUnitOutcomes?.get(atk.instanceId),
                                        skillDrainDamage = vladimirDrainTargets[atk.instanceId],
                                        tileWidth = laneCombatWidth,
                                        tileHeight = laneCombatHeight,
                                        statFontSize = (statFontSize.value * 0.94f).coerceAtLeast(10.5f).sp,
                                        testTag = "board_unit_${atk.instanceId}",
                                        onClick = { onPlayerUnitClick(atk) },
                                        onLongClick = { onUnitLongClick(atk) }
                                    )
                                }
                            }
                        }
                        }
                    }

                    // LoR Golden Glowing Empty Attack Slot beside active attackers (opens next attack slot & balances left offset)
                    if (showEmptyAttackSlot) {
                        Column(
                            modifier = Modifier.height(zoneHeight),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(width = laneCombatWidth, height = laneHalfHeight + connectorHeight)
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = laneCombatWidth, height = laneHalfHeight)
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = laneCombatWidth, height = (laneCombatHeight - 7.dp).coerceAtLeast(44.dp))
                                        .padding(bottom = 3.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    LegendaryAmber.copy(alpha = 0.26f),
                                                    HextechGoldBright.copy(alpha = 0.14f)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(HextechGoldBright, LegendaryAmber, HextechGoldBright)
                                            ),
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .testTag("empty_attack_slot"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsKabaddi,
                                        contentDescription = "Ô Tấn Công Trống",
                                        tint = HextechGoldBright.copy(alpha = 0.55f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val enemyAttackers = remember(combat.attackingUnitIds, combat.enemyBoard) {
                    combat.attackingUnitIds.mapNotNull { id ->
                        combat.enemyBoard.find { it.instanceId == id }
                    }.take(6)
                }
                val slotCount = enemyAttackers.size.coerceAtLeast(1)
                val maxItemWidth = ((availableWidth - 8.dp - unitGap * (slotCount - 1).coerceAtLeast(0)) / slotCount)
                val laneCombatWidth = minOf(idealCombatWidth, maxItemWidth).coerceAtLeast(62.dp)
                val totalRowWidth = laneCombatWidth * slotCount + unitGap * (slotCount - 1).coerceAtLeast(0)
                val needsScroll = totalRowWidth > (availableWidth - 8.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(zoneHeight)
                        .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                        .then(if (needsScroll) Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp) else Modifier),
                    horizontalArrangement = Arrangement.spacedBy(unitGap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeBlockDragUnit = when {
                        isDraggingBenchBlocker -> draggedBenchUnit
                        combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                            !combat.playerInitiatedCombat &&
                            !combat.blockCommitted -> draggedCombatUnit
                        else -> null
                    }
                    enemyAttackers.forEach { enemyAtk ->
                        key(enemyAtk.instanceId) {
                        val blockerId = combat.blockPairings[enemyAtk.instanceId]
                        val blocker = blockerId?.let { id -> combat.playerBoard.find { it.instanceId == id } }
                        val isGhostBlocked = blocker == null && combat.confirmedBlockedAttackerIds.contains(enemyAtk.instanceId)
                        val isLockedBlock = combat.lockedBlockAttackerIds.contains(enemyAtk.instanceId)
                        val isTargeted = combat.selectedEnemyAttackerForBlock == enemyAtk.instanceId
                        val enemyRageActive = combat.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
                        val canDraggedBlockThis = activeBlockDragUnit != null &&
                            !isLockedBlock &&
                            activeBlockDragUnit.canBlockAttacker(enemyAtk) &&
                            (!enemyRageActive || activeBlockDragUnit.effectivePower > 3)

                        Column(
                            modifier = Modifier
                                .height(zoneHeight)
                                .onGloballyPositioned {
                                    onEnemyAttackerBoundsChanged(enemyAtk.instanceId, it.boundsInRoot())
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // UPPER HALF (above centerline): Top Enemy Attacker Token (wide 16:10)
                            Box(
                                modifier = Modifier
                                    .size(width = laneCombatWidth, height = laneHalfHeight)
                                    .padding(top = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier.onGloballyPositioned {
                                        onEnemyUnitBoundsChanged(enemyAtk.instanceId, it.boundsInRoot())
                                    }
                                ) {
                                    UnitToken(
                                        unit = enemyAtk,
                                        isAttacking = true,
                                        isSelected = isTargeted || canDraggedBlockThis || highlightedTargetEnemyIds.contains(enemyAtk.instanceId),
                                        isTargetLocked = preselectedTargetIds.contains(enemyAtk.instanceId),
                                        isCombatExpanded = true,
                                        oracleOutcome = oraclePreview?.enemyUnitOutcomes?.get(enemyAtk.instanceId),
                                        tileWidth = laneCombatWidth,
                                        tileHeight = laneCombatHeight,
                                        statFontSize = (statFontSize.value * 0.90f).coerceAtLeast(10f).sp,
                                        testTag = "board_unit_${enemyAtk.instanceId}",
                                        onClick = { onEnemyUnitClick(enemyAtk) },
                                        onLongClick = { onUnitLongClick(enemyAtk) }
                                    )
                                }
                            }

                            // Clash Connector
                            Canvas(modifier = Modifier.size(width = 14.dp, height = connectorHeight)) {
                                if (size.width <= 1f || size.height <= 1f) return@Canvas
                                val midX = size.width / 2f
                                val midY = size.height / 2f
                                val lineColor = when {
                                    blocker != null -> EmeraldHeal
                                    isGhostBlocked -> ArcaneCyan
                                    else -> CrimsonNexus.copy(alpha = 0.85f)
                                }
                                drawLine(
                                    color = lineColor.copy(alpha = 0.32f),
                                    start = Offset(midX, 0f),
                                    end = Offset(midX, size.height),
                                    strokeWidth = if (blocker != null || isGhostBlocked) 7.5f else 5.5f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = lineColor,
                                    start = Offset(midX, 0f),
                                    end = Offset(midX, size.height),
                                    strokeWidth = if (blocker != null || isGhostBlocked) 4f else 2.6f,
                                    cap = StrokeCap.Round
                                )
                                if (blocker != null || isGhostBlocked) {
                                    drawCircle(
                                        color = HextechGoldBright,
                                        radius = 2.6.dp.toPx(),
                                        center = Offset(midX, midY)
                                    )
                                }
                            }

                            // LOWER HALF (below centerline): Bottom Player Blocker, Ghost-Block Indicator, or Blocker Target Slot
                            Box(
                                modifier = Modifier
                                    .size(width = laneCombatWidth, height = laneHalfHeight)
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (blocker != null) {
                                    var blkCoords by remember(blocker.instanceId) { mutableStateOf<LayoutCoordinates?>(null) }
                                    val latestBlocker by rememberUpdatedState(blocker)
                                    val canDragBlocker = isPlayerPriority && !combat.blockCommitted && !isLockedBlock
                                    val latestBlockerDragStart by rememberUpdatedState(onCombatUnitDragStart)
                                    val latestBlockerDrag by rememberUpdatedState(onCombatUnitDrag)
                                    val latestBlockerDragEnd by rememberUpdatedState(onCombatUnitDragEnd)
                                    Box(
                                        modifier = Modifier
                                            .onGloballyPositioned {
                                                blkCoords = it
                                                onPlayerUnitBoundsChanged(blocker.instanceId, it.boundsInRoot())
                                            }
                                            .then(
                                                if (canDragBlocker) {
                                                    Modifier.pointerInput(blocker.instanceId, canDragBlocker) {
                                                        var latestRoot = Offset.Zero
                                                        detectDragGestures(
                                                            onDragStart = { local ->
                                                                latestRoot = blkCoords?.localToRoot(local) ?: local
                                                                latestBlockerDragStart(latestBlocker, latestRoot)
                                                            },
                                                            onDrag = { change, _ ->
                                                                change.consume()
                                                                latestRoot = blkCoords?.localToRoot(change.position) ?: change.position
                                                                latestBlockerDrag(latestBlocker, latestRoot)
                                                            },
                                                            onDragEnd = { latestBlockerDragEnd(latestBlocker, latestRoot) },
                                                            onDragCancel = { latestBlockerDragEnd(latestBlocker, Offset(-9999f, -9999f)) }
                                                        )
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        UnitToken(
                                            unit = blocker,
                                            isBlockingLabel = if (isLockedBlock) "BỊ KÉO" else "CHẶN",
                                            isSelected = (canDraggedBlockThis && blocker.instanceId != activeBlockDragUnit.instanceId) ||
                                                highlightedTargetAllyIds.contains(blocker.instanceId),
                                            isTargetLocked = preselectedTargetIds.contains(blocker.instanceId),
                                            isDragging = draggingUnitId == blocker.instanceId,
                                            isCombatExpanded = true,
                                            oracleOutcome = oraclePreview?.playerUnitOutcomes?.get(blocker.instanceId),
                                            tileWidth = laneCombatWidth,
                                            tileHeight = laneCombatHeight,
                                            statFontSize = (statFontSize.value * 0.90f).coerceAtLeast(10f).sp,
                                            testTag = "board_unit_${blocker.instanceId}",
                                            onClick = { onPlayerUnitClick(blocker) },
                                            onLongClick = { onUnitLongClick(blocker) }
                                        )
                                    }
                                } else if (isGhostBlocked) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = laneCombatWidth, height = (laneCombatHeight - 7.dp).coerceAtLeast(44.dp))
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(ArcaneCyan.copy(alpha = 0.14f))
                                            .border(1.3.dp, ArcaneCyan.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                                            .testTag("ghost_block_${enemyAtk.instanceId}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = "Đã Bị Chặn",
                                                tint = ArcaneCyan,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "ĐÃ CHẶN",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ArcaneCyan
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = laneCombatWidth, height = (laneCombatHeight - 7.dp).coerceAtLeast(44.dp))
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(
                                                if (canDraggedBlockThis) ArcaneCyan.copy(alpha = 0.22f) else Color(0x361C3454)
                                            )
                                            .border(
                                                if (isTargeted || canDraggedBlockThis) 1.8.dp else 1.2.dp,
                                                if (isTargeted || canDraggedBlockThis) ArcaneCyan else CrimsonNexus.copy(alpha = 0.65f),
                                                RoundedCornerShape(9.dp)
                                            )
                                            .clickable(enabled = isPlayerPriority && !combat.blockCommitted) {
                                                onEnemyUnitClick(enemyAtk)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = "Chọn Bài Chặn",
                                            tint = if (isTargeted || canDraggedBlockThis) ArcaneCyan else ParchmentWhite.copy(alpha = 0.65f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }

        // Floating Circular Spell/Skill Stack Medallions (Center-Left Lane, Auto-Hidden When Empty)
        val previewAttackSkills = remember(
            combat.spellStack,
            combat.phase,
            combat.playerInitiatedCombat,
            combat.attackingUnitIds,
            combat.playerBoard
        ) {
            if (combat.spellStack.isEmpty() &&
                combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
                combat.playerInitiatedCombat
            ) {
                combat.attackingUnitIds.mapIndexedNotNull { idx, atkId ->
                    val atk = combat.playerBoard.find { it.instanceId == atkId }
                    when {
                        atk != null && atk.template.id == "card_anivia" && !atk.isSilenced && !atk.isStunned -> {
                            val dmg = if (atk.isLeveledUp) 2 else 1
                            SpellStackEntry(
                                id = "preview_${atk.instanceId}",
                                sourceIsPlayer = true,
                                card = CardCatalog.getCard("skill_glacial_storm").copy(effectValue = dmg),
                                targetUnitId = null,
                                damageBonus = 0
                            )
                        }
                        atk != null && atk.template.id == "card_vladimir" && atk.isLeveledUp && !atk.isSilenced && !atk.isStunned -> {
                            val rightIds = combat.attackingUnitIds.drop(idx + 1).filter { rId ->
                                combat.playerBoard.any { it.instanceId == rId && it.template.type != CardType.LANDMARK }
                            }
                            if (rightIds.isNotEmpty()) {
                                SpellStackEntry(
                                    id = "preview_${atk.instanceId}",
                                    sourceIsPlayer = true,
                                    card = CardCatalog.getCard("skill_vladimir_attack"),
                                    targetUnitId = rightIds.joinToString(","),
                                    damageBonus = 0
                                )
                            } else null
                        }
                        else -> null
                    }
                }
            } else {
                emptyList()
            }
        }
        val displayedStack = if (combat.spellStack.isNotEmpty()) combat.spellStack else previewAttackSkills
        val isPreviewStack = combat.spellStack.isEmpty() && previewAttackSkills.isNotEmpty()
        val stackAlignment = if (hasActiveCombatUnits) Alignment.CenterStart else Alignment.Center
        val stackPadding = if (hasActiveCombatUnits) PaddingValues(start = 6.dp) else PaddingValues(horizontal = 6.dp)

        AnimatedVisibility(
            visible = displayedStack.isNotEmpty(),
            enter = fadeIn() + scaleIn(initialScale = 0.82f),
            exit = fadeOut() + scaleOut(targetScale = 0.82f),
            modifier = Modifier
                .align(stackAlignment)
                .padding(stackPadding)
        ) {
            FloatingSpellStackLane(
                stack = displayedStack,
                availableWidth = availableWidth,
                isPreview = isPreviewStack,
                isConfirmingPlayerAttack = combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                    combat.playerInitiatedCombat &&
                    combat.blockCommitted,
                isPlayerPriority = isPlayerPriority,
                medallionSize = (zoneHeight * 0.36f).coerceIn(40.dp, 56.dp),
                descFontSize = descFontSize,
                onInspectEntry = onInspectStackEntry,
                highlightedEntryIds = highlightedStackEntryIds,
                onEntryClick = onStackEntryClick,
                onEntryBoundsChanged = onStackEntryBoundsChanged,
                onResolveStack = onResolveStack
            )
        }
    }
}

@Composable
private fun FloatingSpellStackLane(
    stack: List<SpellStackEntry>,
    availableWidth: Dp,
    isPreview: Boolean,
    isConfirmingPlayerAttack: Boolean,
    isPlayerPriority: Boolean,
    medallionSize: Dp,
    descFontSize: TextUnit,
    onInspectEntry: (SpellStackEntry) -> Unit,
    highlightedEntryIds: Set<String> = emptySet(),
    onEntryClick: ((SpellStackEntry) -> Unit)? = null,
    onEntryBoundsChanged: (String, Rect) -> Unit,
    onResolveStack: () -> Unit
) {
    val stackAnim = rememberInfiniteTransition(label = "stack_medallion_orbit")
    val orbitAngleState = stackAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stack_orbit_angle"
    )
    val pulseScaleState = stackAnim.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stack_pulse_scale"
    )

    val itemGap = if (stack.size >= 6) 5.dp else 8.dp
    val actionButtonReserve = if (isPlayerPriority && !isPreview) 84.dp else 16.dp
    val maxRowForMedallions = (availableWidth - actionButtonReserve).coerceAtLeast(120.dp)
    val effectiveMedallionSize = if (stack.size <= 5) {
        medallionSize
    } else {
        minOf(
            medallionSize,
            ((maxRowForMedallions - itemGap * (stack.size - 1)) / stack.size.toFloat()).coerceAtLeast(38.dp)
        )
    }
    val totalMedallionsWidth = effectiveMedallionSize * stack.size + itemGap * (stack.size - 1).coerceAtLeast(0)
    val needsHorizontalScroll = totalMedallionsWidth > maxRowForMedallions

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (needsHorizontalScroll) {
                        Modifier
                            .weight(1f, fill = false)
                            .horizontalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0x99091324),
                            Color(0x99091324),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemGap, Alignment.CenterHorizontally)
        ) {
            stack.forEachIndexed { idx, item ->
                key(item.id) {
                    val isCannon = item.card.effectType == CardEffectType.CANNON_BARRAGE_SKILL ||
                        item.card.effectType == CardEffectType.FINAL_SPARK_DAMAGE ||
                        item.card.id == "card_super_mega_rocket"
                    val isHighlightedTarget = !isPreview && item.id in highlightedEntryIds
                    val ringColor = when {
                        isHighlightedTarget -> HextechGoldBright
                        isPreview -> HextechGoldBright
                        !item.sourceIsPlayer -> CrimsonNexus
                        isCannon -> LegendaryAmber
                        else -> ArcaneCyan
                    }
                    val isTopOfStack = idx == stack.lastIndex && !isPreview
                    val portraitRes = cardPortraitRes(item.card.id)
                    val entryScale = remember(item.id) { Animatable(0.6f) }
                    LaunchedEffect(item.id) {
                        entryScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(effectiveMedallionSize)
                            .onGloballyPositioned { onEntryBoundsChanged(item.id, it.boundsInRoot()) }
                            .graphicsLayer {
                                val combinedScale = entryScale.value * if (isTopOfStack || isHighlightedTarget) pulseScaleState.value else 1f
                                scaleX = combinedScale
                                scaleY = combinedScale
                            }
                            .testTag("spell_stack_entry_${item.card.id}")
                            .clip(CircleShape)
                            .background(Color(0xF0121E32))
                            .border(
                                width = if (isHighlightedTarget) 3.dp else if (isTopOfStack) 2.2.dp else 1.8.dp,
                                color = ringColor,
                                shape = CircleShape
                            )
                            .clickable {
                                if (isHighlightedTarget && onEntryClick != null) {
                                    onEntryClick(item)
                                } else {
                                    onInspectEntry(item)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (portraitRes != null) {
                            val isFullFrame = isFullFrameCardArt(item.card.id)
                            AsyncDrawableImage(
                                resId = portraitRes,
                                contentDescription = item.card.name,
                                contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = item.card.name,
                                tint = ringColor,
                                modifier = Modifier.size(effectiveMedallionSize * 0.48f)
                            )
                        }

                        // Rotating glowing arcane rune arc around each queued spell/skill medallion
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                                    val arcColor = ringColor.copy(alpha = 0.88f)
                                    val goldColor = HextechGoldBright.copy(alpha = 0.72f)
                                    onDrawBehind {
                                        val angle = orbitAngleState.value
                                        drawArc(
                                            color = arcColor,
                                            startAngle = angle,
                                            sweepAngle = 68f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            color = goldColor,
                                            startAngle = angle + 180f,
                                            sweepAngle = 52f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                }
                        )

                        // Speed / Owner mini badge
                        Surface(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            shape = RoundedCornerShape(5.dp),
                            color = Color(0xF20D192B),
                            border = BorderStroke(0.8.dp, ringColor.copy(alpha = 0.9f))
                        ) {
                            Text(
                                text = if (isPreview) "KỸ NĂNG" else item.card.spellSpeed.shortBadge,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isPreview) HextechGoldBright else ParchmentWhite,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isPlayerPriority && !isPreview) {
            Button(
                onClick = onResolveStack,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("resolve_stack_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, ParchmentWhite.copy(alpha = 0.45f)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HextechGoldBright,
                    contentColor = DarkButtonInk
                )
            ) {
                Text(
                    text = if (isConfirmingPlayerAttack) "Xác Nhận" else "Dùng",
                    fontSize = descFontSize,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
