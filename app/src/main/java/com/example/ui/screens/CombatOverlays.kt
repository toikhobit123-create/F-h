package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.HandShuffleMode
import com.example.engine.ManaPaymentPreview
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.HandCardInstance
import com.example.model.UnitOnBoard
import com.example.model.effectiveStats
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CardInspectionHelper
import com.example.ui.components.CardTile
import com.example.ui.components.LoRCardInspectOverlay
import com.example.ui.components.MordekaiserLevelUpVideoOverlay
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.shouldPlayMordekaiserLevelUpVideo
import com.example.ui.components.isFullFrameCardArt
import com.example.ui.components.unitPortraitRes
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.AccentSpellMana
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SemanticAttack
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticHeal
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle

data class CombatEmoteOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

val defaultCombatEmotes = listOf(
    CombatEmoteOption("gg", "Đánh hay lắm", Icons.Outlined.ThumbUp),
    CombatEmoteOption("watch", "Xem này", Icons.Outlined.Bolt),
    CombatEmoteOption("shield", "Giữ vững đội hình", Icons.Outlined.Shield),
    CombatEmoteOption("star", "Tính toán cả đấy", Icons.Outlined.StarOutline),
    CombatEmoteOption("spark", "Rực cháy", Icons.Outlined.AutoAwesome),
    CombatEmoteOption("cheer", "Trận hay quá", Icons.Outlined.EmojiEmotions)
)

@Composable
fun ManaPaymentBreakdownBox(
    preview: ManaPaymentPreview,
    descFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val borderCol = when {
        !preview.hasEnoughMana -> SemanticDanger
        preview.isSpellLike && preview.spellManaUsed > 0 -> AccentSpellMana
        preview.canPlay -> AccentIce.copy(alpha = 0.75f)
        else -> BorderGoldMuted
    }
    val breakdownText = when {
        !preview.hasEnoughMana -> buildString {
            append(preview.blockReason ?: "Không đủ Năng Lượng")
            if (!preview.isSpellLike) {
                append(" • Không dùng NL Phép cho Quân")
            }
        }
        preview.isSpellLike -> buildString {
            val parts = mutableListOf<String>()
            if (preview.spellManaUsed > 0) parts += "${preview.spellManaUsed} NL Phép"
            if (preview.regularManaUsed > 0) parts += "${preview.regularManaUsed} NL Thường"
            if (parts.isEmpty()) parts += "0 NL"
            append("Trừ: ${parts.joinToString(" + ")}")
            append(" • Còn ${preview.regularManaRemaining} NL Thường")
        }
        else -> "Chỉ trừ NL Thường: ${preview.regularManaUsed} NL • Còn ${preview.regularManaRemaining} NL Thường"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_mana_breakdown_box"),
        shape = RoundedCornerShape(GameRadius.control),
        color = if (!preview.hasEnoughMana) Color(0xFF2B1318) else BgDeep,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (preview.isSpellLike) "Bài Phép (ưu tiên NL Phép)" else "Bài Quân / Tướng",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (descFontSize.value * 0.88f).coerceAtLeast(9.5f).sp,
                    color = if (preview.isSpellLike) AccentSpellMana else AccentIce
                )
                Text(
                    text = "Chi phí: ${preview.cardCost} NL",
                    style = statNumericStyle(
                        (descFontSize.value * 0.92f).coerceAtLeast(10f).sp,
                        if (preview.hasEnoughMana) AccentGold else SemanticDanger
                    )
                )
            }
            Text(
                text = breakdownText,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = (descFontSize.value * 0.88f).coerceAtLeast(9.5f).sp,
                color = if (!preview.hasEnoughMana) Color(0xFFFCA5A5) else TextPrimary,
                modifier = Modifier.testTag("card_mana_breakdown_text")
            )
            if (preview.canPlay && preview.requiresBoardReplacement) {
                Text(
                    text = "Hàng chờ 6/6: Sẽ chọn 1 quân hoặc Địa Danh để Hủy Diệt thay thế",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (descFontSize.value * 0.85f).coerceAtLeast(9f).sp,
                    color = AccentGold,
                    modifier = Modifier.testTag("card_board_replacement_hint")
                )
            } else if (preview.hasEnoughMana && !preview.canPlay && preview.blockReason != null) {
                Text(
                    text = preview.blockReason,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (descFontSize.value * 0.85f).coerceAtLeast(9f).sp,
                    color = AccentGold
                )
            }
        }
    }
}

@Composable
fun CardManaPreviewBanner(
    cardName: String,
    preview: ManaPaymentPreview,
    descFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val summary = when {
        !preview.hasEnoughMana -> "${preview.blockReason ?: "Không đủ Năng Lượng"}"
        preview.isSpellLike -> buildString {
            val parts = mutableListOf<String>()
            if (preview.spellManaUsed > 0) parts += "${preview.spellManaUsed} Phép"
            if (preview.regularManaUsed > 0) parts += "${preview.regularManaUsed} Thường"
            if (parts.isEmpty()) parts += "0 NL"
            append("Dùng ${parts.joinToString(" + ")} • Còn ${preview.regularManaRemaining} Thường")
        }
        else -> buildString {
            append("Dùng ${preview.regularManaUsed} NL Thường • Còn ${preview.regularManaRemaining} Thường")
            if (preview.canPlay && preview.requiresBoardReplacement) {
                append(" • Thay 1 ô (6/6)")
            }
        }
    }
    Surface(
        modifier = modifier.testTag("card_mana_preview_banner"),
        shape = RoundedCornerShape(8.dp),
        color = if (!preview.hasEnoughMana) Color(0xEA2B1218) else Color(0xEA0F1B2E),
        border = BorderStroke(
            1.dp,
            when {
                !preview.hasEnoughMana -> SemanticDanger
                preview.isSpellLike && preview.spellManaUsed > 0 -> AccentSpellMana
                else -> AccentGold
            }
        ),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "$cardName (${preview.cardCost} NL)",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (descFontSize.value * 0.78f).coerceIn(8.8f, 10.5f).sp,
                color = if (!preview.hasEnoughMana) Color(0xFFFCA5A5) else AccentGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp)
            )
            Text(
                text = summary,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (descFontSize.value * 0.74f).coerceIn(8.4f, 10f).sp,
                color = if (!preview.hasEnoughMana) Color(0xFFFECACA) else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ManaDetailDialog(
    combat: CombatState,
    onDismiss: () -> Unit
) {
    val milestoneBonus = combat.championMilestoneManaBonus
    val star2Unlocked = combat.starLevel >= 2
    val star5Unlocked = combat.starLevel >= 5
    val playerRegular = combat.playerMana.coerceIn(0, 10)
    val playerRegularMax = combat.playerMaxMana.coerceIn(1, 10)
    val playerSpell = combat.playerSpellMana.coerceIn(0, 3)
    val enemyRegular = combat.enemyMana.coerceIn(0, 10)
    val enemyRegularMax = combat.enemyMaxMana.coerceIn(1, 10)
    val enemySpell = combat.enemySpellMana.coerceIn(0, 3)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("mana_detail_dialog"),
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = "Chi tiết Năng Lượng — Vòng ${combat.round}",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AccentGold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)) {
                Surface(
                    shape = RoundedCornerShape(GameRadius.control),
                    color = BgDeep,
                    border = BorderStroke(1.dp, AccentIce.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(GameSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Năng Lượng Thường: $playerRegular / $playerRegularMax (Trần tổng tối đa: 10)",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = AccentIce
                        )
                        Text(
                            text = "Thưởng Sức Mạnh Tướng (cộng mỗi lượt): +$milestoneBonus NL Thường (2★: ${if (star2Unlocked) "+1 đã mở" else "Chưa mở"} • 5★: ${if (star5Unlocked) "+1 đã mở" else "Chưa mở"})",
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            color = if (milestoneBonus > 0) AccentGold else TextSecondary
                        )
                        if (combat.playerTempManaFromEmptyGems > 0 || combat.pendingEmptyManaGems > 0) {
                            Text(
                                text = "Mana rỗng: +${combat.playerTempManaFromEmptyGems} tạm thời vòng này • +${combat.pendingEmptyManaGems} chờ vòng sau",
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = AccentIce
                            )
                        }
                        Text(
                            text = "Quân & Tướng chỉ dùng NL Thường. Cuối vòng, lượng dư chuyển sang NL Phép (tối đa 3), phần thừa hơn sẽ mất.",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(GameRadius.control),
                    color = BgDeep,
                    border = BorderStroke(1.dp, AccentSpellMana.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(GameSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Năng Lượng Phép: $playerSpell / 3 (tính riêng, ngoài giới hạn 10)",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = AccentSpellMana
                        )
                        Text(
                            text = "Bảo lưu qua các vòng. Chỉ dùng cho Bài Phép / Lời Nguyền (ưu tiên trừ trước NL Thường) — không dùng cho Quân hoặc Tướng.",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Text(
                    text = "Đối thủ (${combat.encounterNode.enemyName}): $enemyRegular/$enemyRegularMax NL Thường • $enemySpell/3 NL Phép",
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun HandCardInspectOverlay(
    card: HandCardInstance,
    canPlay: Boolean,
    effectiveCost: Int,
    detailOnly: Boolean,
    minWidth: Dp,
    maxWidth: Dp,
    buttonHeight: Dp,
    offsetY: Dp,
    padH: Dp,
    padV: Dp,
    descFontSize: TextUnit,
    onPlay: () -> Unit,
    onDismiss: () -> Unit,
    manaPreview: ManaPaymentPreview? = null,
    isFleeting: Boolean = card.isFleeting,
    isLeveledUp: Boolean = false,
    spellSpeedOverride: com.example.model.SpellSpeed = card.template.spellSpeed,
    combat: CombatState? = null
) {
    val resolvedCanPlay = canPlay && (manaPreview?.canPlay ?: true)
    val baseDeck = remember(combat?.championId) {
        combat?.championId?.let { CardCatalog.findChampionOrNull(it)?.baseDeck }
    }
    val isLevel3 = card.template.id == "card_mordekaiser" && combat?.mordekaiserLv3Unlocked == true
    val model = remember(card, combat, baseDeck, effectiveCost, isFleeting, isLeveledUp, isLevel3, spellSpeedOverride) {
        val computed = CardInspectionHelper.fromHandCard(
            card = card,
            combat = combat,
            baseDeck = baseDeck,
            isFleetingOverride = isFleeting,
            isLeveledUpOverride = isLeveledUp,
            isLevel3Override = isLevel3,
            spellSpeedOverride = spellSpeedOverride
        )
        if (computed.effectiveCost != effectiveCost) {
            computed.copy(effectiveCost = effectiveCost)
        } else {
            computed
        }
    }
    val borderColor = when {
        manaPreview != null && !manaPreview.hasEnoughMana -> SemanticDanger
        resolvedCanPlay -> AccentIce
        else -> BorderGoldMuted
    }

    LoRCardInspectOverlay(
        model = model,
        onDismiss = onDismiss,
        zIndexValue = 60f,
        cardBorderColor = borderColor,
        footerContent = if (!detailOnly) {
            {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    if (manaPreview != null) {
                        ManaPaymentBreakdownBox(
                            preview = manaPreview,
                            descFontSize = descFontSize
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        val playButtonLabel = when {
                            resolvedCanPlay -> "Ra bài ($effectiveCost NL)"
                            manaPreview != null && !manaPreview.hasEnoughMana -> "Không đủ Năng Lượng"
                            else -> "Không thể ra bài"
                        }
                        Button(
                            enabled = resolvedCanPlay,
                            onClick = onPlay,
                            modifier = Modifier
                                .weight(1f)
                                .height(maxOf(48.dp, buttonHeight))
                                .testTag("confirm_play_card_button"),
                            shape = RoundedCornerShape(GameRadius.control),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (resolvedCanPlay) AccentGold else SurfaceElevated,
                                contentColor = BgDeep,
                                disabledContainerColor = if (manaPreview != null && !manaPreview.hasEnoughMana) Color(0xFF3A1A20) else SurfaceElevated,
                                disabledContentColor = if (manaPreview != null && !manaPreview.hasEnoughMana) Color(0xFFFCA5A5) else TextSecondary
                            )
                        ) {
                            Text(
                                text = playButtonLabel,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = descFontSize,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(maxOf(48.dp, buttonHeight))
                        ) {
                            Text(
                                "Đóng",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                                fontSize = descFontSize
                            )
                        }
                    }
                }
            }
        } else null
    )
}

@Composable
fun UnitInspectOverlay(
    unit: UnitOnBoard,
    sidePadding: Dp,
    minWidth: Dp,
    maxWidth: Dp,
    padH: Dp,
    padV: Dp,
    descFontSize: TextUnit,
    onDismiss: () -> Unit,
    combat: CombatState? = null
) {
    val baseDeck = remember(combat?.championId) {
        combat?.championId?.let { CardCatalog.findChampionOrNull(it)?.baseDeck }
    }
    val model = remember(unit, combat, baseDeck) {
        CardInspectionHelper.fromBoardUnit(
            unit = unit,
            combat = combat,
            baseDeck = baseDeck
        )
    }

    LoRCardInspectOverlay(
        model = model,
        onDismiss = onDismiss,
        zIndexValue = 65f
    )
}

@Composable
fun SpellStackInspectOverlay(
    entry: SpellStackEntry,
    onDismiss: () -> Unit
) {
    val model = remember(entry) {
        CardInspectionHelper.fromSpellStackEntry(entry)
    }
    LoRCardInspectOverlay(
        model = model,
        onDismiss = onDismiss,
        zIndexValue = 65f,
        cardBorderColor = if (entry.sourceIsPlayer) AccentIce else SemanticDanger
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotePickerOverlay(
    safeStartPadding: Dp,
    bottomPadding: Dp,
    descFontSize: TextUnit,
    onSelectEmote: (CombatEmoteOption) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(62f)
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = safeStartPadding, bottom = bottomPadding)
                .widthIn(max = 320.dp)
                .clickable(enabled = false, onClick = {}),
            shape = RoundedCornerShape(GameRadius.panel),
            color = SurfaceOverlay,
            border = BorderStroke(1.dp, BorderGoldMuted),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(GameSpacing.md),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "Gửi biểu cảm",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = descFontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    defaultCombatEmotes.forEach { emote ->
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectEmote(emote) },
                            shape = RoundedCornerShape(GameRadius.control),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = emote.icon,
                                    contentDescription = emote.label,
                                    tint = AccentGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = emote.label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = descFontSize,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GraveyardDialog(
    combat: CombatState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = "Nghĩa địa (${combat.playerGraveyard.size + combat.enemyGraveyard.size})",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AccentGold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                item {
                    Text(
                        text = "Nghĩa địa của bạn (${combat.playerGraveyard.size})",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = AccentIce
                    )
                }
                if (combat.playerGraveyard.isEmpty()) {
                    item(key = "player_graveyard_empty") {
                        Text(
                            text = "Chưa có đồng minh tử trận hoặc phép được thi triển.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    val pSize = combat.playerGraveyard.size
                    itemsIndexed(
                        items = combat.playerGraveyard.reversed(),
                        key = { idx, card -> "p_${pSize - 1 - idx}_${card.id}" }
                    ) { _, card ->
                        Text(
                            text = "• ${card.name} (${card.type.displayName}, ${card.cost} NL)",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }

                item(key = "enemy_graveyard_header") {
                    Spacer(modifier = Modifier.height(GameSpacing.xs))
                    HorizontalDivider(color = BorderSubtle)
                    Spacer(modifier = Modifier.height(GameSpacing.xs))
                    Text(
                        text = "Nghĩa địa kẻ địch (${combat.enemyGraveyard.size})",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SemanticDanger
                    )
                }
                if (combat.enemyGraveyard.isEmpty()) {
                    item(key = "enemy_graveyard_empty") {
                        Text(
                            text = "Chưa có kẻ địch bị tiêu diệt hoặc phép được thi triển.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                } else {
                    val eSize = combat.enemyGraveyard.size
                    itemsIndexed(
                        items = combat.enemyGraveyard.reversed(),
                        key = { idx, card -> "e_${eSize - 1 - idx}_${card.id}" }
                    ) { _, card ->
                        Text(
                            text = "• ${card.name} (${card.type.displayName}, ${card.cost} NL)",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun MatchInfoDialog(
    combat: CombatState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = "Trạng thái trận đấu — Vòng ${combat.round}",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AccentGold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                item {
                    Text(
                        text = "${combat.encounterNode.enemyName} — ${combat.encounterNode.enemyPowerTitle}",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = SemanticDanger
                    )
                    Text(
                        text = combat.encounterNode.enemyPowerDescription.ifBlank { combat.encounterNode.subtitle },
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                    if (combat.enemyDrawPool.isNotEmpty()) {
                        Text(
                            text = "Bộ bài địch: Bản sao vô hạn (${combat.enemyDrawPool.size} loại bài)",
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            color = AccentGold
                        )
                    }
                }
                if (combat.activePowers.isNotEmpty()) {
                    item(key = "powers_header") {
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(GameSpacing.xs))
                        Text(
                            text = "Sức mạnh đang kích hoạt",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AccentIce
                        )
                    }
                    itemsIndexed(combat.activePowers, key = { idx, power -> "pow_${idx}_${power.id}" }) { _, power ->
                        Text(
                            text = "• ${power.name}: ${power.description}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
                if (combat.equippedRelics.isNotEmpty()) {
                    item(key = "relics_header") {
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(GameSpacing.xs))
                        Text(
                            text = "Cổ vật đã trang bị",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = SemanticAttack
                        )
                    }
                    itemsIndexed(combat.equippedRelics, key = { idx, relic -> "rel_${idx}_${relic.id}" }) { _, relic ->
                        Text(
                            text = "• ${relic.name}: ${relic.description}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
                if (combat.mutators.isNotEmpty()) {
                    item(key = "mutators_header") {
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(GameSpacing.xs))
                        Text(
                            text = "Hiệu ứng cuộc phiêu lưu",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AccentSpellMana
                        )
                    }
                    items(combat.mutators, key = { it.id }) { mut ->
                        Text(
                            text = "• ${mut.name}: ${mut.description}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun EnemyPowerDialog(
    combat: CombatState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = combat.encounterNode.enemyPowerTitle.ifBlank { combat.encounterNode.enemyName },
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = SemanticDanger
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)) {
                Text(
                    text = combat.encounterNode.enemyPowerDescription.ifBlank { combat.encounterNode.subtitle },
                    color = TextPrimary,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp
                )
                if (combat.mutators.isNotEmpty()) {
                    HorizontalDivider(color = BorderSubtle)
                    combat.mutators.forEach { mut ->
                        Text(
                            text = "${mut.name}: ${mut.description}",
                            color = AccentIce,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun CombatLogDialog(
    combat: CombatState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                "Nhật ký giao tranh — Vòng ${combat.round}",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AccentGold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
            ) {
                val recentLogs = combat.combatLog.takeLast(16).reversed()
                itemsIndexed(recentLogs, key = { idx, entry -> "log_${idx}_${entry.hashCode()}" }) { _, entry ->
                    Text(
                        "• $entry",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun ForfeitConfirmDialog(
    onConfirmForfeit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                "Từ bỏ cuộc phiêu lưu?",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = SemanticDanger
            )
        },
        text = {
            Text(
                "Rời trận giữa chừng sẽ hủy bỏ hành trình hiện tại.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                color = TextPrimary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmForfeit,
                shape = RoundedCornerShape(GameRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SemanticDanger,
                    contentColor = TextPrimary
                )
            ) {
                Text("Đầu hàng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Ở lại", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentIce)
            }
        }
    )
}

@Composable
fun CombatGameOverDialog(
    combat: CombatState,
    revivesRemaining: Int,
    onVictoryContinue: () -> Unit,
    onUseRevive: () -> Unit,
    onAcceptDefeat: () -> Unit
) {
    if (combat.phase != CombatPhase.GAME_OVER) return
    val won = combat.playerWon == true
    AlertDialog(
        onDismissRequest = {},
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = if (won) "Chiến thắng" else "Nhà Chính bị phá hủy",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = if (won) AccentGold else SemanticDanger
            )
        },
        text = {
            Text(
                text = if (won) {
                    "Bạn đã đánh bại ${combat.encounterNode.enemyName} và nhận +${combat.encounterNode.goldReward} Vàng."
                } else if (revivesRemaining > 0) {
                    "Nhà Chính đã sụp đổ, nhưng bạn còn $revivesRemaining lần hồi sinh. Khôi phục 50% máu Nhà Chính và đấu lại trận này."
                } else {
                    "Nhà Chính đã sụp đổ và bạn không còn lần hồi sinh nào."
                },
                color = TextPrimary,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp
            )
        },
        confirmButton = {
            if (won) {
                Button(
                    onClick = onVictoryContinue,
                    modifier = Modifier.testTag("combat_victory_continue_button"),
                    shape = RoundedCornerShape(GameRadius.control),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDeep)
                ) {
                    Text("Nhận phần thưởng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                }
            } else if (revivesRemaining > 0) {
                Button(
                    onClick = onUseRevive,
                    modifier = Modifier.testTag("use_revive_button"),
                    shape = RoundedCornerShape(GameRadius.control),
                    colors = ButtonDefaults.buttonColors(containerColor = SemanticHeal, contentColor = BgDeep)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(GameSpacing.xs))
                    Text("Hồi sinh (50% máu)", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onAcceptDefeat,
                    modifier = Modifier.testTag("accept_defeat_button"),
                    shape = RoundedCornerShape(GameRadius.control),
                    colors = ButtonDefaults.buttonColors(containerColor = SemanticDanger, contentColor = TextPrimary)
                ) {
                    Text("Kết thúc", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            if (!won && revivesRemaining > 0) {
                TextButton(onClick = onAcceptDefeat) {
                    Text("Chấp nhận thua", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = TextSecondary)
                }
            }
        }
    )
}

@Immutable
data class TahmFeastSummary(
    val obliteratedEnemies: List<UnitOnBoard> = emptyList(),
    val releasedAllies: List<UnitOnBoard> = emptyList()
)

@Composable
fun ChampionLevelUpBannerOverlay(
    unit: UnitOnBoard,
    tahmFeastSummary: TahmFeastSummary? = null,
    onDismiss: () -> Unit
) {
    val shouldPlayMordekaiserVideo = shouldPlayMordekaiserLevelUpVideo(unit)
    var videoFallbackToCard by remember(unit.instanceId, unit.isLevel3) { mutableStateOf(false) }
    if (shouldPlayMordekaiserVideo && !videoFallbackToCard) {
        androidx.compose.runtime.key(unit.instanceId, unit.isLevel3) {
            MordekaiserLevelUpVideoOverlay(
                unit = unit,
                onDismiss = onDismiss,
                onVideoError = { videoFallbackToCard = true }
            )
        }
        return
    }

    val revealScale = remember(unit.instanceId) { Animatable(0.85f) }

    LaunchedEffect(unit.instanceId) {
        revealScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200)
        )
    }

    val portraitRes = unitPortraitRes(unit)
    val subtitleText = when (unit.template.id) {
        "card_anivia" -> "Khai Sáng — Phượng Hoàng Băng Thăng Hoa"
        "card_jinx" -> "Siêu Quậy Bùng Nổ — Tên Lửa Khổng Lồ"
        "card_lux" -> "Ánh Sáng Tối Thượng — Cầu Vồng Rực Rỡ"
        "card_yasuo" -> "Tuyệt Kỹ Kiếm Gió — Bão Thép"
        "card_tryndamere" -> "Cuồng Nộ Bất Diệt — 9|9 Áp Đảo, Kiên Cường, Đáng Sợ"
        "card_tahm_kench" -> "Thủy Quái Thức Tỉnh — Hủy Diệt Địch & Thả Đồng Minh"
        "card_lissandra" -> "Phù Thủy Băng Thăng Hoa — Nhà Chính Kiên Cường & Thần Vệ Diệt Vong"
        "card_reksai" -> "Nữ Hoàng Hư Không — Áp Đảo & Tạo 3 Kẻ Rình Rập"
        "card_mordekaiser" -> if (unit.isLevel3) {
            "Vương Quốc Linh Hồn (Lv3) — Miễn Nhiễm Mọi Loại Sát Thương"
        } else {
            "Ác Quỷ Thiết Giáp Thức Tỉnh"
        }
        else -> "Sức mạnh anh hùng thức tỉnh (+${unit.template.levelUpPowerBonus}/+${unit.template.levelUpHealthBonus})"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(88f)
            .background(BgDeep.copy(alpha = 0.72f))
            .testTag("champion_level_up_overlay")
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 240.dp, max = 328.dp)
                .graphicsLayer {
                    scaleX = revealScale.value
                    scaleY = revealScale.value
                },
            shape = RoundedCornerShape(GameRadius.panel),
            color = SurfaceBase,
            border = BorderStroke(1.5.dp, AccentGold),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(GameSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Surface(
                    shape = RoundedCornerShape(GameRadius.badge),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, BorderGoldMuted)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (unit.isLevel3) "Thăng cấp • Cấp 3" else "Thăng cấp • Cấp 2",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AccentGold
                        )
                    }
                }

                if (portraitRes != null) {
                    val isFullFrame = isFullFrameCardArt(unit.template.id)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isFullFrame) 200.dp else 128.dp)
                            .clip(RoundedCornerShape(GameRadius.card))
                            .background(BgDeep)
                            .border(1.5.dp, AccentIce, RoundedCornerShape(GameRadius.card))
                    ) {
                        AsyncDrawableImage(
                            resId = portraitRes,
                            contentDescription = "${unit.template.name} Cấp 2",
                            contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (isFullFrame) Modifier.padding(4.dp) else Modifier)
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(GameSpacing.sm),
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = SurfaceOverlay,
                            border = BorderStroke(1.dp, BorderGoldMuted)
                        ) {
                            Text(
                                text = if (unit.isLevel3) "Lv 3" else "Lv 2",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentIce,
                                modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = unit.template.name,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = subtitleText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AccentIce,
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SemanticAttack.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${unit.strikePower} Công",
                            style = statNumericStyle(12.sp, AccentGold),
                            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, SemanticDanger.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "${unit.health} Máu",
                            style = statNumericStyle(12.sp, TextPrimary),
                            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs)
                        )
                    }
                }

                if (unit.template.id == "card_tahm_kench" && tahmFeastSummary != null) {
                    if (tahmFeastSummary.obliteratedEnemies.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tahm_levelup_obliterated_box"),
                            shape = RoundedCornerShape(GameRadius.control),
                            color = BgDeep.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SemanticDanger)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "ĐÃ HỦY DIỆT (${tahmFeastSummary.obliteratedEnemies.size} Kẻ Địch)",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFCA5A5)
                                )
                                tahmFeastSummary.obliteratedEnemies.forEach { enemy ->
                                    Text(
                                        text = "• ${enemy.template.name} (${enemy.effectivePower}|${enemy.health}) — Bị xóa vĩnh viễn",
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.5.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (tahmFeastSummary.releasedAllies.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tahm_levelup_released_box"),
                            shape = RoundedCornerShape(GameRadius.control),
                            color = BgDeep.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, SemanticHeal)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "ĐÃ THẢ RA SÂN (${tahmFeastSummary.releasedAllies.size} Đồng Minh)",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF6EE7B7)
                                )
                                tahmFeastSummary.releasedAllies.forEach { ally ->
                                    Text(
                                        text = "• ${ally.template.name} (${ally.effectivePower}|${ally.health}) — Trở lại Hàng Chờ",
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.5.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
fun FollowerTransformChoiceDialog(
    optionCardIds: List<String>,
    onChoose: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier.testTag("follower_transform_dialog"),
        containerColor = SurfaceOverlay,
        titleContentColor = AccentGold,
        title = {
            Text(
                text = "Sức Mạnh Vô Tận",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                color = AccentGold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "Chọn 1 Tùy Tùng để biến hình và nhận +1|+1:",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                optionCardIds.forEach { cardId ->
                    val template = com.example.model.CardCatalog.getCard(cardId)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GameRadius.card))
                            .clickable { onChoose(cardId) }
                            .testTag("transform_choice_$cardId")
                    ) {
                        CardTile(
                            template = template,
                            effectiveCost = template.cost,
                            bonusPower = 1,
                            bonusHealth = 1,
                            playable = true
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun HandShuffleChoiceDialog(
    title: String,
    handCards: List<HandCardInstance>,
    mode: HandShuffleMode = HandShuffleMode.CALL_TO_ARMS_SHUFFLE_AND_SUMMON,
    onChoose: (String) -> Unit
) {
    val isCallThePack = mode == HandShuffleMode.PUT_ON_TOP_CALL_THE_PACK
    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier.testTag("hand_shuffle_choice_dialog"),
        containerColor = SurfaceOverlay,
        titleContentColor = AccentGold,
        title = {
            Text(
                text = if (isCallThePack) {
                    "$title — Chọn 1 lá đặt lên đỉnh bộ bài"
                } else {
                    "$title — Chọn 1 lá Thổi Bay"
                },
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                color = AccentGold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isCallThePack) {
                        "Chọn 1 lá bài trên tay để đặt lên trên cùng bộ bài, sau đó tạo 2 Kẻ Rình Rập ngẫu nhiên trên tay và 1 Rek'Sai trong bộ bài:"
                    } else {
                        "Chọn 1 lá bài bất kỳ trên tay để Thổi Bay (tráo vào bộ bài), sau đó rút ngẫu nhiên 1 bài quân trong bộ bài triệu hồi lên sân:"
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                handCards.forEach { card ->
                    Button(
                        onClick = { onChoose(card.instanceId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("shuffle_choice_${card.instanceId}")
                    ) {
                        Text("${card.template.name} (${card.effectiveCost} NL)")
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun HuyetThuatChoiceDialog(
    thuyTrieuPerAllyDmg: Int = 1,
    hasAllyTarget: Boolean,
    onChooseSpell: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = remember {
        listOf(
            CardCatalog.getCard("card_ho_mau"),
            CardCatalog.getCard("card_thuong_vu_huyet_sac"),
            CardCatalog.getCard("card_thuy_trieu_mau")
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
            .background(BgDeep.copy(alpha = 0.80f))
            .testTag("huyet_thuat_choice_dialog")
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(GameSpacing.md)
                .widthIn(min = 300.dp, max = 620.dp)
                .clickable(enabled = false, onClick = {}),
            shape = RoundedCornerShape(GameRadius.panel),
            color = SurfaceBase,
            border = BorderStroke(1.5.dp, AccentGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(GameSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "Huyết Thuật — Chọn 1 trong 3 lá phép",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = AccentGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Chọn phép để Xuất Trận (Tốc độ Nhanh):",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    options.forEach { spell ->
                        val isHoMau = spell.id == "card_ho_mau"
                        val isThuyTrieu = spell.id == "card_thuy_trieu_mau"
                        val isEnabled = !isHoMau || hasAllyTarget
                        val portrait = cardPortraitRes(spell.id)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .graphicsLayer { alpha = if (isEnabled) 1f else 0.48f }
                                .testTag("huyet_thuat_choice_${spell.id}")
                                .clickable(enabled = isEnabled) { onChooseSpell(spell.id) },
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceElevated,
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (isEnabled) BorderGoldMuted else BorderSubtle
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(GameSpacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (portrait != null) {
                                    AsyncDrawableImage(
                                        resId = portrait,
                                        contentDescription = spell.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(148.dp)
                                            .clip(RoundedCornerShape(GameRadius.control))
                                    )
                                }
                                Text(
                                    text = spell.name,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = AccentGold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                when {
                                    isHoMau && !hasAllyTarget -> {
                                        Text(
                                            text = "Cần 1 đồng minh trên sân",
                                            fontFamily = InterFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticDanger,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    isThuyTrieu -> {
                                        Text(
                                            text = "Chọn đồng minh: $thuyTrieuPerAllyDmg ST / quân",
                                            fontFamily = InterFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AccentIce,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("huyet_thuat_cancel_button")
                ) {
                    Text(
                        text = "Hủy",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun PredictChoiceDialog(
    title: String,
    candidates: List<HandCardInstance>,
    onChoose: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(93f)
            .background(BgDeep.copy(alpha = 0.82f))
            .testTag("predict_choice_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(GameSpacing.md)
                .widthIn(min = 300.dp, max = 640.dp),
            shape = RoundedCornerShape(GameRadius.panel),
            color = SurfaceBase,
            border = BorderStroke(1.5.dp, AccentGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(GameSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "$title — Tiên Đoán",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = AccentGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Chọn 1 trong ${candidates.size} lá bài trong bộ bài — lượt kế tiếp sẽ rút lá bài này:",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    candidates.forEach { card ->
                        val portrait = cardPortraitRes(card.template.id)
                        val stats = card.template.effectiveStats(card.attachedItems)
                        val totalPow = stats.effectivePower + card.bonusPower
                        val totalHp = stats.effectiveHealth + card.bonusHealth
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("predict_choice_${card.instanceId}")
                                .clickable { onChoose(card.instanceId) },
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceElevated,
                            border = BorderStroke(1.2.dp, BorderGoldMuted)
                        ) {
                            Column(
                                modifier = Modifier.padding(GameSpacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (portrait != null) {
                                    AsyncDrawableImage(
                                        resId = portrait,
                                        contentDescription = card.template.name,
                                        contentScale = if (isFullFrameCardArt(card.template.id)) ContentScale.Fit else ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(126.dp)
                                            .clip(RoundedCornerShape(GameRadius.control))
                                    )
                                }
                                Text(
                                    text = card.template.name,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = AccentGold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION) {
                                        "${card.effectiveCost} NL • $totalPow|$totalHp"
                                    } else {
                                        "${card.effectiveCost} NL • ${card.template.spellSpeed.defaultDisplayName}"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = AccentIce,
                                    textAlign = TextAlign.Center
                                )
                                if (card.attachedItems.isNotEmpty()) {
                                    Text(
                                        text = card.attachedItems.joinToString(", ") { it.name },
                                        fontFamily = InterFontFamily,
                                        fontSize = 9.5.sp,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
fun HandBuffChoiceDialog(
    title: String,
    powerGain: Int,
    healthGain: Int,
    handCards: List<HandCardInstance>,
    onChoose: (String) -> Unit
) {
    val bonusLabel = "+$powerGain|+$healthGain"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(93f)
            .background(BgDeep.copy(alpha = 0.82f))
            .testTag("hand_buff_choice_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(GameSpacing.md)
                .widthIn(min = 300.dp, max = 660.dp),
            shape = RoundedCornerShape(GameRadius.panel),
            color = SurfaceBase,
            border = BorderStroke(1.5.dp, AccentGold)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(GameSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "$title — Chọn 1 đồng minh trên tay",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = AccentGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Chọn 1 đồng minh trên tay để ban $bonusLabel:",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm, Alignment.CenterHorizontally)
                ) {
                    handCards.forEach { card ->
                        val portrait = cardPortraitRes(card.template.id)
                        val stats = card.template.effectiveStats(card.attachedItems)
                        val totalPow = stats.effectivePower + card.bonusPower
                        val totalHp = stats.effectiveHealth + card.bonusHealth
                        Surface(
                            modifier = Modifier
                                .widthIn(min = 112.dp, max = 148.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("hand_buff_choice_${card.instanceId}")
                                .clickable { onChoose(card.instanceId) },
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceElevated,
                            border = BorderStroke(1.2.dp, BorderGoldMuted)
                        ) {
                            Column(
                                modifier = Modifier.padding(GameSpacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (portrait != null) {
                                    AsyncDrawableImage(
                                        resId = portrait,
                                        contentDescription = card.template.name,
                                        contentScale = if (isFullFrameCardArt(card.template.id)) ContentScale.Fit else ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(116.dp)
                                            .clip(RoundedCornerShape(GameRadius.control))
                                    )
                                }
                                Text(
                                    text = card.template.name,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = AccentGold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${card.effectiveCost} NL • $totalPow|$totalHp → ${totalPow + powerGain}|${totalHp + healthGain}",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.5.sp,
                                    color = AccentIce,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

