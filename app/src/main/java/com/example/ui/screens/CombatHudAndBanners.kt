package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.OraclePreviewResult
import com.example.engine.PriorityHolder
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import com.example.ui.components.HandCardView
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
import kotlin.math.roundToInt

internal sealed interface ActiveDragState {
    val pointerInRoot: Offset

    data class HandCardDrag(
        val card: HandCardInstance,
        override val pointerInRoot: Offset,
        val startPointerInRoot: Offset = pointerInRoot
    ) : ActiveDragState

    data class BenchUnitDrag(
        val unit: UnitOnBoard,
        override val pointerInRoot: Offset
    ) : ActiveDragState

    data class CombatUnitDrag(
        val unit: UnitOnBoard,
        override val pointerInRoot: Offset
    ) : ActiveDragState
}

@Composable
internal fun BoxScope.EnemyTopLeftHudBar(
    combat: CombatState,
    safeStart: Dp,
    safeTop: Dp,
    maxEnemyNameWidth: Dp,
    fannedCardWidth: Dp,
    fannedCardHeight: Dp,
    enemyDeckWidth: Dp,
    enemyDeckHeight: Dp,
    descFontSize: TextUnit,
    onEnemyHandBoundsChanged: (Rect) -> Unit = {},
    onEnemyDeckBoundsChanged: (Rect) -> Unit = {},
    onShowPowerInfo: () -> Unit,
    onShowMatchInfo: () -> Unit
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = safeStart + 8.dp, top = safeTop + 6.dp)
            .zIndex(20f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            modifier = Modifier
                .testTag("enemy_hand_count")
                .clickable(onClick = onShowPowerInfo),
            shape = RoundedCornerShape(6.dp),
            color = Color(0xE8243854),
            border = BorderStroke(1.3.dp, HextechGold.copy(alpha = 0.85f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = combat.encounterNode.enemyName,
                    style = fantasyHeadingStyle(
                        fontSize = (descFontSize.value * 0.96f).coerceIn(10f, 13.5f).sp,
                        color = ParchmentWhite
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = maxEnemyNameWidth)
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF203A5C),
                    border = BorderStroke(0.8.dp, ArcaneCyan.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "Bài:${combat.enemyHandCount}",
                        style = tabularStatStyle(
                            fontSize = (descFontSize.value * 0.84f).coerceAtLeast(9f).sp,
                            color = ArcaneCyan
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // Match Info circular badge
        Surface(
            modifier = Modifier
                .size(34.dp)
                .minimumInteractiveComponentSize()
                .testTag("match_info_button")
                .clickable(onClick = onShowMatchInfo),
            shape = CircleShape,
            color = Color(0xD9273D5E),
            border = BorderStroke(1.2.dp, HextechGold.copy(alpha = 0.8f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Thông Tin Trận Đấu",
                    tint = ArcaneCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (combat.enemyHandCount > 0) {
            Box(
                modifier = Modifier.onGloballyPositioned { onEnemyHandBoundsChanged(it.boundsInRoot()) }
            ) {
                EnemyFannedCardBacks(
                    count = minOf(combat.enemyHandCount, 6),
                    cardWidth = fannedCardWidth,
                    cardHeight = fannedCardHeight
                )
            }
        }
        if (combat.enemyDrawPool.isNotEmpty()) {
            StackedDeckPile(
                cardCount = combat.enemyDrawPool.size,
                deckWidth = enemyDeckWidth,
                deckHeight = enemyDeckHeight,
                fontSize = (descFontSize.value * 0.72f).coerceAtLeast(8f).sp,
                modifier = Modifier
                    .onGloballyPositioned { onEnemyDeckBoundsChanged(it.boundsInRoot()) }
                    .testTag("enemy_deck_pile"),
                isInfinite = true
            )
        }
    }
}

@Composable
internal fun BoxScope.EnemyTopRightStatusPill(
    combat: CombatState,
    safeEnd: Dp,
    safeTop: Dp,
    maxPowerTitleWidth: Dp,
    descFontSize: TextUnit,
    onShowPowerInfo: () -> Unit,
    onRequestForfeit: () -> Unit
) {
    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = safeEnd + 8.dp, top = safeTop + 6.dp)
            .zIndex(20f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xE8243854),
            border = BorderStroke(1.2.dp, HextechGold.copy(alpha = 0.75f)),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (combat.encounterNode.enemyPowerTitle.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onShowPowerInfo)
                            .padding(horizontal = 3.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Sức Mạnh Địch",
                            tint = LegendaryAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = combat.encounterNode.enemyPowerTitle,
                            fontSize = (descFontSize.value * 0.88f).coerceAtLeast(9.5f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ParchmentWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = maxPowerTitleWidth)
                        )
                    }
                }

                Text(
                    text = "Địch ${combat.enemyMana.coerceIn(0, 10)}/${combat.enemyMaxMana.coerceIn(1, 10)}",
                    style = tabularStatStyle(
                        fontSize = (descFontSize.value * 0.88f).coerceAtLeast(9.5f).sp,
                        color = Color(0xFF93C5FD)
                    )
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = HextechGold.copy(alpha = 0.22f),
                    border = BorderStroke(0.8.dp, HextechGoldBright)
                ) {
                    Text(
                        text = "V${combat.round}",
                        style = tabularStatStyle(
                            fontSize = (descFontSize.value * 0.86f).coerceAtLeast(9.5f).sp,
                            color = HextechGoldBright
                        ),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // Compact Forfeit / Surrender button
        Surface(
            modifier = Modifier
                .size(34.dp)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onRequestForfeit),
            shape = CircleShape,
            color = Color(0xD92B4368),
            border = BorderStroke(1.2.dp, CrimsonNexus.copy(alpha = 0.7f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = "Đầu Hàng",
                    tint = MutedSilver,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
internal fun BoxScope.PlayerBottomLeftHudBar(
    combat: CombatState,
    championName: String,
    activeEmote: CombatEmoteOption?,
    safeStart: Dp,
    safeBottom: Dp,
    playerDeckWidth: Dp,
    playerDeckHeight: Dp,
    descFontSize: TextUnit,
    onPlayerDeckBoundsChanged: (Rect) -> Unit = {},
    onShowMatchInfo: () -> Unit,
    onToggleEmotePicker: () -> Unit,
    onShowGraveyard: () -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = safeStart + 8.dp, bottom = safeBottom + 6.dp)
            .zIndex(20f),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Active Emote Speech Bubble
        AnimatedVisibility(
            visible = activeEmote != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(250))
        ) {
            activeEmote?.let { emote ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = HextechGold.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, ParchmentWhite)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(emote.icon, contentDescription = emote.label, tint = DarkButtonInk, modifier = Modifier.size(13.dp))
                        Text(
                            text = emote.label,
                            fontSize = (descFontSize.value * 0.88f).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkButtonInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Player Nameplate Banner + Active PoC Powers + Emote Button
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xE8243854),
                border = BorderStroke(1.3.dp, HextechGold.copy(alpha = 0.85f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = championName,
                        style = fantasyHeadingStyle(
                            fontSize = (descFontSize.value * 0.95f).coerceIn(10f, 13.5f).sp,
                            color = HextechGoldBright
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (combat.activePowers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable(onClick = onShowMatchInfo)
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            combat.activePowers.take(3).forEach { _ ->
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = "Sức Mạnh Đang Kích Hoạt",
                                    tint = ArcaneCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(28.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("emote_button")
                            .clickable(onClick = onToggleEmotePicker),
                        shape = CircleShape,
                        color = Color(0xFF3D3428),
                        border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.7f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EmojiEmotions,
                                contentDescription = "Biểu Cảm",
                                tint = HextechGoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Stacked Deck Pile beside lower-left stone border
            StackedDeckPile(
                cardCount = combat.playerDrawPile.size,
                deckWidth = playerDeckWidth,
                deckHeight = playerDeckHeight,
                fontSize = (descFontSize.value * 0.92f).coerceAtLeast(10f).sp,
                modifier = Modifier
                    .onGloballyPositioned { onPlayerDeckBoundsChanged(it.boundsInRoot()) }
                    .testTag("player_deck_pile")
            )

            // Compact Graveyard Pill
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("graveyard_button")
                    .clickable(onClick = onShowGraveyard),
                shape = RoundedCornerShape(6.dp),
                color = Color(0xD9273D5E),
                border = BorderStroke(1.dp, HextechGold.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Nghĩa Địa",
                        tint = MutedSilver,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${combat.playerGraveyard.size + combat.enemyGraveyard.size}",
                        style = tabularStatStyle(
                            fontSize = (descFontSize.value * 0.85f).coerceAtLeast(9.5f).sp,
                            color = ParchmentWhite
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.CenterTurnPhaseBannerOverlay(
    combat: CombatState
) {
    var centerBannerLabel by remember { mutableStateOf<String?>(null) }
    var centerBannerSubtitle by remember { mutableStateOf<String?>(null) }
    var centerBannerIsPlayer by remember { mutableStateOf(true) }
    var centerBannerSeq by remember { mutableIntStateOf(0) }

    LaunchedEffect(
        combat.round,
        combat.phase,
        combat.priorityHolder,
        combat.playerInitiatedCombat,
        combat.blockCommitted
    ) {
        val bannerSpec: Triple<String, String?, Boolean>? = when {
            combat.phase == CombatPhase.GAME_OVER -> null
            combat.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE && combat.playerInitiatedCombat ->
                Triple("TẤN CÔNG", "Chọn quân xuất kích", true)
            combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                !combat.playerInitiatedCombat &&
                combat.priorityHolder == PriorityHolder.PLAYER &&
                !combat.blockCommitted ->
                Triple("PHÒNG THỦ", "Xếp quân chặn đòn địch", false)
            combat.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
                combat.playerInitiatedCombat &&
                combat.priorityHolder == PriorityHolder.ENEMY ->
                Triple("TẤN CÔNG", "Đối thủ đang chọn quân chặn", true)
            combat.phase == CombatPhase.MAIN_ACTION_PHASE && combat.priorityHolder == PriorityHolder.PLAYER ->
                Triple(
                    "TỚI LƯỢT BẠN",
                    when {
                        combat.playerHasAttackToken && combat.enemyHasAttackToken -> "Cả hai bên đều giữ Kiếm Tấn Công"
                        combat.playerHasAttackToken -> "Bạn đang giữ Kiếm Tấn Công"
                        else -> null
                    },
                    true
                )
            combat.phase == CombatPhase.MAIN_ACTION_PHASE && combat.priorityHolder == PriorityHolder.ENEMY ->
                Triple("TỚI LƯỢT ĐỐI THỦ", null, false)
            else -> null
        }
        if (bannerSpec != null && bannerSpec.first != centerBannerLabel) {
            centerBannerLabel = bannerSpec.first
            centerBannerSubtitle = bannerSpec.second
            centerBannerIsPlayer = bannerSpec.third
            centerBannerSeq++
        }
    }

    LaunchedEffect(centerBannerSeq) {
        if (centerBannerLabel != null) {
            kotlinx.coroutines.delay(1180L)
            centerBannerLabel = null
        }
    }

    AnimatedVisibility(
        visible = centerBannerLabel != null,
        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
        exit = fadeOut(tween(240)) + scaleOut(targetScale = 0.95f, animationSpec = tween(220)),
        modifier = Modifier
            .align(Alignment.Center)
            .zIndex(72f)
    ) {
        val accent = if (centerBannerIsPlayer) HextechGoldBright else CrimsonNexus
        Box(
            modifier = Modifier
                .testTag("center_turn_phase_banner")
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xE80A1220))
                .border(1.8.dp, accent, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                accent.copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 26.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = centerBannerLabel.orEmpty(),
                    style = fantasyHeadingStyle(
                        fontSize = 17.5.sp,
                        color = if (centerBannerIsPlayer) HextechGoldBright else ParchmentWhite
                    ),
                    letterSpacing = 1.4.sp
                )
                centerBannerSubtitle?.let { sub ->
                    Text(
                        text = sub,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (centerBannerIsPlayer) ArcaneCyan else Color(0xFFFCA5A5)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.TargetingAndDragOverlays(
    combat: CombatState,
    activeReplaceCard: HandCardInstance? = null,
    activePendingCard: HandCardInstance?,
    pendingTargetTemplateOverride: CardTemplate? = null,
    pendingFirstUnitId: String?,
    pendingMultiAllyCount: Int = 0,
    thuyTrieuPerAllyDmg: Int = 1,
    thuyTrieuPickingFinalTarget: Boolean = false,
    onToggleThuyTrieuTargetStep: () -> Unit = {},
    currentDrag: ActiveDragState?,
    inspectedHandCard: HandCardInstance?,
    dragWarningText: String?,
    rootOrigin: Offset,
    arenaStartPadding: Dp,
    arenaEndPadding: Dp,
    maxBannerWidth: Dp,
    warningBottomOffset: Dp,
    handCardWidth: Dp,
    handCardHeight: Dp,
    unitTileWidth: Dp,
    unitTileHeight: Dp,
    combatTileWidth: Dp = unitTileWidth * 2.15f,
    combatTileHeight: Dp = unitTileHeight * 1.06f,
    dragExpandThresholdY: Dp = 260.dp,
    descFontSize: TextUnit,
    statFontSize: TextUnit,
    onConfirmSingleTarget: (HandCardInstance, String?) -> Unit,
    onTargetEnemyNexus: (HandCardInstance) -> Unit,
    onTargetPlayerNexus: (HandCardInstance) -> Unit = {},
    onCancelPendingReplace: () -> Unit = {},
    onCancelPendingTarget: () -> Unit,
    onCancelChallenger: () -> Unit
) {
    val activeTargetTemplate = pendingTargetTemplateOverride ?: activePendingCard?.template
    val activePendingSpec = activeTargetTemplate?.targeting
    val activeChallenger = combat.selectedAttackerForChallenger?.let { cid ->
        combat.playerBoard.find { it.instanceId == cid }
    }
    val isPendingTwoTargetEnemy = activePendingSpec != null &&
        activePendingSpec.targetType == TargetType.UNIT &&
        activePendingSpec.targetSide == TargetSide.ENEMY &&
        activePendingSpec.targetCount >= 2
    val canConfirmSingleOfTwoEnemy = isPendingTwoTargetEnemy &&
        activeTargetTemplate?.effectType != CardEffectType.BAY_DAN_QUAI_SUNG_PLAY
    val isPendingTwoAllyTarget = activePendingSpec != null &&
        activePendingSpec.targetType == TargetType.UNIT &&
        activePendingSpec.targetSide == TargetSide.ALLY &&
        activePendingSpec.targetCount >= 2
    val canSkipOptionalAllyTargets = isPendingTwoAllyTarget && activePendingSpec?.allowFewerTargets == true
    val pendingEnemyTargetCount = combat.enemyBoard.count { it.template.type != CardType.LANDMARK }
    val pendingName = activeTargetTemplate?.name ?: ""
    val promptMessage = when {
        activeReplaceCard != null ->
            "Hàng chờ đầy (6/6) — Chọn 1 quân hoặc Địa Danh để Hủy Diệt thay thế cho ${activeReplaceCard.template.name}"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ->
            "Đã chọn $pendingMultiAllyCount đồng minh — Chọn đồng minh bất kỳ rồi bấm KẺ ĐỊCH cho $pendingName"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.THUY_TRIEU_MAU &&
            !thuyTrieuPickingFinalTarget ->
            "Đã chọn $pendingMultiAllyCount đồng minh (${pendingMultiAllyCount * thuyTrieuPerAllyDmg} ST) — Chọn thêm đồng minh hoặc chọn Địch / Nhà Chính"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.THUY_TRIEU_MAU ->
            "Gây ${pendingMultiAllyCount * thuyTrieuPerAllyDmg} ST lên 1 mục tiêu bất kỳ & Nhà Chính bạn — Chọn Quân hoặc Nhà Chính"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.SACRIFICE_DAMAGE &&
            pendingFirstUnitId == null ->
            "Chọn ĐỒNG MINH để hy sinh cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.SACRIFICE_DAMAGE ->
            "Chọn KẺ ĐỊCH gây sát thương cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL &&
            pendingFirstUnitId == null ->
            "Chọn 1 ĐỒNG MINH nhận 3 sát thương cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL ->
            "Chọn 1 KẺ ĐỊCH nhận 3 sát thương cho $pendingName"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.ACQUIRED_TASTE_CAPTURE ->
            "Chọn KẺ ĐỊCH để Tahm Kench Bắt Giữ ($pendingName)"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.HO_MAU ->
            "Chọn 1 ĐỒNG MINH nhận Khiên Phép & rời giao tranh ($pendingName)"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.DEATH_MARK_TRANSFER &&
            pendingFirstUnitId == null ->
            "Chọn 1 ĐỒNG MINH [Cảm Tử] cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            activeTargetTemplate.effectType == CardEffectType.DEATH_MARK_TRANSFER ->
            "Chọn 1 KẺ ĐỊCH để chuyển [Cảm Tử] cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR &&
            pendingFirstUnitId == null ->
            "Chọn ĐỒNG MINH đánh cặp cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_PAIR ->
            "Chọn KẺ ĐỊCH đối đầu cho $pendingName"
        activePendingCard != null && activeTargetTemplate?.id == "card_bong_ma_co_ngu" ->
            "Chọn 1 ĐỒNG MINH để hy sinh và hồi sinh cho $pendingName"
        activePendingCard != null && activeTargetTemplate?.requiresAllySacrificeOnPlay == true ->
            "Chọn 1 ĐỒNG MINH để hy sinh khi triệu hồi $pendingName"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL &&
            pendingFirstUnitId == null ->
            "Chọn ĐỒNG MINH 1 (nhận 1 sát thương) cho $pendingName"
        activePendingCard != null &&
            activeTargetTemplate?.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL &&
            pendingFirstUnitId != null ->
            "Đã chọn 1/2 — Chọn ĐỒNG MINH 2 (nhận +2|+2 vòng này) cho $pendingName"
        isPendingTwoAllyTarget && canSkipOptionalAllyTargets && pendingFirstUnitId == null ->
            "Chọn tối đa 2 ĐỒNG MINH để hy sinh cho $pendingName"
        isPendingTwoAllyTarget && canSkipOptionalAllyTargets && pendingFirstUnitId != null ->
            "Đã chọn 1/2 — Chọn ĐỒNG MINH 2 để hy sinh hoặc bấm Chỉ Hy Sinh 1"
        isPendingTwoAllyTarget && pendingFirstUnitId == null ->
            "Chọn ĐỒNG MINH 1 (đi Bắt Giữ) cho $pendingName"
        isPendingTwoAllyTarget && pendingFirstUnitId != null ->
            "Đã chọn 1/2 — Chọn ĐỒNG MINH 2 (bị Bắt Giữ) cho $pendingName"
        isPendingTwoTargetEnemy && activeTargetTemplate?.effectType == CardEffectType.CAT_LUN && pendingFirstUnitId == null ->
            if (pendingEnemyTargetCount <= 1) {
                "Chọn 1 KẺ ĐỊCH (-4|-0) cho $pendingName"
            } else {
                "Chọn KẺ ĐỊCH 1 (-4|-0 nếu 1 mục tiêu, -1|-0 nếu 2 mục tiêu) cho $pendingName"
            }
        isPendingTwoTargetEnemy && activeTargetTemplate?.effectType == CardEffectType.CAT_LUN && pendingFirstUnitId != null ->
            "Đã chọn 1/2 — Chọn KẺ ĐỊCH 2 (-1|-0) hoặc bấm Chỉ Chọn 1 (-4|-0)"
        isPendingTwoTargetEnemy && pendingFirstUnitId == null ->
            if (pendingEnemyTargetCount <= 1) {
                "Chọn 1 KẺ ĐỊCH cho $pendingName"
            } else {
                "Chọn KẺ ĐỊCH thứ 1/2 cho $pendingName"
            }
        isPendingTwoTargetEnemy && pendingFirstUnitId != null ->
            "Đã chọn 1/2 — Chọn KẺ ĐỊCH thứ 2 cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_OR_NEXUS &&
            activePendingSpec.targetSide == TargetSide.ALLY ->
            "Chọn ĐỒNG MINH hoặc NHÀ CHÍNH BẠN cho $pendingName"
        activePendingCard != null &&
            activePendingSpec?.targetType == TargetType.UNIT_OR_NEXUS &&
            activePendingSpec.targetSide == TargetSide.ANY ->
            "Chọn BÀI QUÂN hoặc NHÀ CHÍNH cho $pendingName"
        activePendingCard != null && activePendingSpec?.targetType == TargetType.UNIT_OR_NEXUS ->
            "Chọn QUÂN ĐỊCH hoặc NHÀ CHÍNH ĐỊCH cho $pendingName"
        activePendingCard != null && activePendingSpec?.targetType == TargetType.SPELL_STACK ->
            "Chọn 1 Phép Nhanh, Phép Chậm hoặc Kỹ Năng trên hàng chờ cho $pendingName"
        activePendingCard != null ->
            "Chọn mục tiêu cho $pendingName"
        activeChallenger != null ->
            if (activeChallenger.keywords.contains(Keyword.CHALLENGER)) {
                "Chọn QUÂN ĐỊCH để ${activeChallenger.template.name} kéo vào Thách Đấu"
            } else {
                "Chọn quân ĐỊCH Dễ Bị Tổn Thương để ${activeChallenger.template.name} kéo"
            }
        else -> null
    }

    val dragOrTargetCard = (currentDrag as? ActiveDragState.HandCardDrag)?.card ?: activeReplaceCard ?: activePendingCard
    val dragOrTargetPreview = dragOrTargetCard?.let { combat.previewManaPayment(it) }
    val showManaBanner = inspectedHandCard == null && dragOrTargetCard != null && dragOrTargetPreview != null
    val bannerTextSize = (descFontSize.value * 0.80f).coerceIn(9f, 11f).sp
    val bannerLineHeight = (descFontSize.value * 0.96f).coerceIn(11f, 13.5f).sp
    val chipTextSize = (descFontSize.value * 0.78f).coerceIn(8.8f, 10.5f).sp

    // Compact Center-Arena Targeting Prompt & Spell/Card Mana Preview (keeps enemy & player benches unobstructed)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = arenaStartPadding, end = arenaEndPadding)
            .zIndex(75f),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = maxBannerWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AnimatedVisibility(
                visible = promptMessage != null,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(180))
            ) {
                Surface(
                    modifier = Modifier.testTag("targeting_prompt_banner"),
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xEA102038),
                    border = BorderStroke(1.1.dp, ArcaneCyan.copy(alpha = 0.9f)),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = promptMessage ?: "",
                            fontSize = bannerTextSize,
                            lineHeight = bannerLineHeight,
                            fontWeight = FontWeight.SemiBold,
                            color = ParchmentWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (activePendingCard != null && activeTargetTemplate?.effectType == CardEffectType.THUY_TRIEU_MAU) {
                            CompactBannerActionChip(
                                label = if (thuyTrieuPickingFinalTarget) "Chọn Đồng Minh" else "Chọn Mục Tiêu",
                                containerColor = if (thuyTrieuPickingFinalTarget) Color(0xFF1F4B6E) else Color(0xFF4C1D95),
                                contentColor = ParchmentWhite,
                                borderColor = if (thuyTrieuPickingFinalTarget) ArcaneCyan.copy(alpha = 0.7f) else HextechGold.copy(alpha = 0.8f),
                                fontSize = chipTextSize,
                                testTag = "thuy_trieu_target_step_button",
                                onClick = onToggleThuyTrieuTargetStep
                            )
                        }
                        if (canConfirmSingleOfTwoEnemy && pendingFirstUnitId != null && activePendingCard != null) {
                            CompactBannerActionChip(
                                label = if (activeTargetTemplate?.effectType == CardEffectType.CAT_LUN) {
                                    "Chỉ Chọn 1 (-4|-0)"
                                } else {
                                    "Chỉ Đóng Băng 1"
                                },
                                containerColor = Color(0xFF1F4B6E),
                                contentColor = ParchmentWhite,
                                borderColor = ArcaneCyan.copy(alpha = 0.7f),
                                fontSize = chipTextSize,
                                testTag = "confirm_single_target_button",
                                onClick = { onConfirmSingleTarget(activePendingCard, pendingFirstUnitId) }
                            )
                        }
                        if (canSkipOptionalAllyTargets && activePendingCard != null) {
                            if (pendingFirstUnitId == null) {
                                CompactBannerActionChip(
                                    label = "Triệu Hồi (0 Hy Sinh)",
                                    containerColor = Color(0xFF1F4B6E),
                                    contentColor = ParchmentWhite,
                                    borderColor = ArcaneCyan.copy(alpha = 0.7f),
                                    fontSize = chipTextSize,
                                    testTag = "confirm_zero_target_button",
                                    onClick = { onConfirmSingleTarget(activePendingCard, null) }
                                )
                            } else {
                                CompactBannerActionChip(
                                    label = "Chỉ Hy Sinh 1",
                                    containerColor = Color(0xFF1F4B6E),
                                    contentColor = ParchmentWhite,
                                    borderColor = ArcaneCyan.copy(alpha = 0.7f),
                                    fontSize = chipTextSize,
                                    testTag = "confirm_single_target_button",
                                    onClick = { onConfirmSingleTarget(activePendingCard, pendingFirstUnitId) }
                                )
                            }
                        }
                        if (activePendingSpec?.targetType == TargetType.UNIT_OR_NEXUS && activePendingCard != null) {
                            if (activePendingSpec.targetSide == TargetSide.ALLY || activePendingSpec.targetSide == TargetSide.ANY) {
                                CompactBannerActionChip(
                                    label = "Nhà Chính Bạn",
                                    containerColor = Color(0xFF15655C),
                                    contentColor = ParchmentWhite,
                                    borderColor = ArcaneCyan.copy(alpha = 0.65f),
                                    fontSize = chipTextSize,
                                    testTag = "target_player_nexus_button",
                                    onClick = { onTargetPlayerNexus(activePendingCard) }
                                )
                            }
                            if (activePendingSpec.targetSide == TargetSide.ENEMY || activePendingSpec.targetSide == TargetSide.ANY) {
                                CompactBannerActionChip(
                                    label = "Nhà Chính Địch",
                                    containerColor = CrimsonNexus,
                                    contentColor = ParchmentWhite,
                                    borderColor = HextechGold.copy(alpha = 0.75f),
                                    fontSize = chipTextSize,
                                    testTag = "target_enemy_nexus_button",
                                    onClick = { onTargetEnemyNexus(activePendingCard) }
                                )
                            }
                        }
                        CompactBannerActionChip(
                            label = "Hủy",
                            containerColor = Color(0xFF2B3E5A),
                            contentColor = HextechGoldBright,
                            borderColor = HextechGold.copy(alpha = 0.65f),
                            fontSize = chipTextSize,
                            testTag = "cancel_target_button",
                            onClick = {
                                when {
                                    activeReplaceCard != null -> onCancelPendingReplace()
                                    activePendingCard != null -> onCancelPendingTarget()
                                    else -> onCancelChallenger()
                                }
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showManaBanner,
                enter = fadeIn(tween(110)),
                exit = fadeOut(tween(160))
            ) {
                if (dragOrTargetCard != null && dragOrTargetPreview != null) {
                    CardManaPreviewBanner(
                        cardName = dragOrTargetCard.template.name,
                        preview = dragOrTargetPreview,
                        descFontSize = descFontSize
                    )
                }
            }
        }
    }

    // Drag Warning Toast
    AnimatedVisibility(
        visible = dragWarningText != null,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(220)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = warningBottomOffset)
            .zIndex(80f)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CrimsonNexus.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, ParchmentWhite)
        ) {
            Text(
                text = dragWarningText ?: "",
                fontSize = descFontSize,
                fontWeight = FontWeight.Bold,
                color = ParchmentWhite,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // Floating Drag Preview Overlay
    if (currentDrag != null) {
        val localOffset = currentDrag.pointerInRoot - rootOrigin
        when (currentDrag) {
            is ActiveDragState.HandCardDrag -> {
                val card = currentDrag.card
                Box(
                    modifier = Modifier
                        .zIndex(95f)
                        .offset {
                            IntOffset(
                                (localOffset.x - handCardWidth.toPx() / 2f).roundToInt(),
                                (localOffset.y - handCardHeight.toPx() * 0.56f).roundToInt()
                            )
                        }
                ) {
                    HandCardView(
                        handCard = card,
                        effectiveCost = combat.effectivePlayCost(card),
                        playable = combat.canPlayCard(card),
                        isFocused = true,
                        cardWidth = handCardWidth,
                        cardHeight = handCardHeight,
                        descFontSize = descFontSize,
                        statFontSize = statFontSize,
                        enablePressElevation = false,
                        isFleeting = combat.effectiveIsFleeting(card),
                        isLeveledUp = card.template.isChampion && combat.leveledUpPlayerChampionIds.contains(card.template.id),
                        isLevel3 = card.template.id == "card_mordekaiser" && combat.mordekaiserLv3Unlocked,
                        onClick = {}
                    )
                }
            }
            is ActiveDragState.BenchUnitDrag -> {
                val unit = currentDrag.unit
                val isOverField = localOffset.y < with(androidx.compose.ui.platform.LocalDensity.current) { dragExpandThresholdY.toPx() }
                val previewW = if (isOverField) combatTileWidth else unitTileWidth * 1.08f
                val previewH = if (isOverField) combatTileHeight else unitTileHeight * 1.08f
                Box(
                    modifier = Modifier
                        .zIndex(95f)
                        .offset {
                            IntOffset(
                                (localOffset.x - previewW.toPx() / 2f).roundToInt(),
                                (localOffset.y - previewH.toPx() * 0.65f).roundToInt()
                            )
                        }
                ) {
                    UnitToken(
                        unit = unit,
                        isSelected = true,
                        isCombatExpanded = isOverField,
                        tileWidth = previewW,
                        tileHeight = previewH,
                        statFontSize = statFontSize,
                        onClick = {}
                    )
                }
            }
            is ActiveDragState.CombatUnitDrag -> {
                val unit = currentDrag.unit
                Box(
                    modifier = Modifier
                        .zIndex(95f)
                        .offset {
                            IntOffset(
                                (localOffset.x - combatTileWidth.toPx() / 2f).roundToInt(),
                                (localOffset.y - combatTileHeight.toPx() * 0.65f).roundToInt()
                            )
                        }
                ) {
                    UnitToken(
                        unit = unit,
                        isSelected = true,
                        isCombatExpanded = true,
                        tileWidth = combatTileWidth,
                        tileHeight = combatTileHeight,
                        statFontSize = statFontSize,
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactBannerActionChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    fontSize: TextUnit,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(0.9.dp, borderColor)
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun EnemyFannedCardBacks(
    count: Int,
    cardWidth: Dp,
    cardHeight: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-cardWidth * 0.45f)),
        verticalAlignment = Alignment.Top
    ) {
        val mid = (count - 1) / 2f
        repeat(count) { idx ->
            val angle = ((idx - mid) * 4.5f).coerceIn(-12f, 12f)
            Box(
                modifier = Modifier
                    .size(width = cardWidth, height = cardHeight)
                    .offset(y = (abs(idx - mid) * 1.5f).dp)
                    .graphicsLayer { rotationZ = angle }
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1C3359), Color(0xFF0C172B))
                        )
                    )
                    .border(1.1.dp, HextechGold.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    drawCircle(
                        color = Color(0x5500BFFF),
                        radius = size.minDimension * 0.25f
                    )
                    drawCircle(
                        color = HextechGold.copy(alpha = 0.7f),
                        radius = size.minDimension * 0.28f,
                        style = Stroke(1.2f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.OraclePreviewTopBanner(
    preview: OraclePreviewResult,
    safeTop: Dp,
    arenaStartPadding: Dp,
    arenaEndPadding: Dp,
    maxBannerWidth: Dp,
    descFontSize: TextUnit,
    onDismiss: () -> Unit
) {
    val accent = when {
        preview.isPlayerVictory -> HextechGoldBright
        preview.isPlayerDefeat -> CrimsonNexus
        else -> ArcaneCyan
    }
    val statusTitle = when {
        preview.isPlayerVictory -> "THẮNG TRẬN!"
        preview.isPlayerDefeat -> "THUA TRẬN!"
        else -> "Mắt Tiên Tri"
    }
    fun formatDelta(delta: Int): String = when {
        delta > 0 -> " (+$delta)"
        delta < 0 -> " ($delta)"
        else -> ""
    }
    val summary = buildString {
        append("Địch ${preview.projectedEnemyNexusHp}${formatDelta(preview.enemyNexusDelta)}")
        append(" • Bạn ${preview.projectedPlayerNexusHp}${formatDelta(preview.playerNexusDelta)}")
        if (preview.isApproximateDueToUnchosenBlocks) {
            append(" • Chưa tính địch chặn")
        }
    }
    val textSize = (descFontSize.value * 0.80f).coerceIn(9f, 11f).sp

    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = safeTop + 6.dp, start = arenaStartPadding, end = arenaEndPadding)
            .zIndex(68f)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = maxBannerWidth)
                .testTag("oracle_preview_banner")
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onDismiss),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xF00B1B2E),
            border = BorderStroke(1.3.dp, accent.copy(alpha = 0.92f)),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Mắt Tiên Tri",
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = statusTitle,
                    fontSize = textSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = summary,
                    fontSize = textSize,
                    fontWeight = FontWeight.SemiBold,
                    color = ParchmentWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "Đóng",
                    fontSize = (textSize.value * 0.92f).coerceAtLeast(8.5f).sp,
                    fontWeight = FontWeight.Bold,
                    color = HextechGoldBright,
                    maxLines = 1
                )
            }
        }
    }
}

