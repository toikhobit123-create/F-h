package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.DeckCardEntry
import com.example.model.ItemTemplate
import com.example.model.RunState
import com.example.model.effectiveStats
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CurrencyPill
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.isFullFrameCardArt
import com.example.ui.components.rarityColor
import com.example.ui.components.regionAccentColor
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
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle
import com.example.ui.theme.titleHeadingStyle
import com.example.ui.theme.uiBodyStyle

@Composable
internal fun EncounterFrame(
    title: String,
    subtitle: String,
    run: RunState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    var showDeckDialog by remember { mutableStateOf(false) }

    LorScreenBackdrop(modifier = modifier) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1080.dp)
                    .padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm)
            ) {
                LorMetallicPanel(
                    modifier = Modifier.fillMaxWidth(),
                    tone = LorMetalTone.GOLD,
                    cornerRadius = GameRadius.card,
                    borderWidth = 1.dp,
                    contentPadding = PaddingValues(horizontal = GameSpacing.md, vertical = GameSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = title,
                                style = titleHeadingStyle(15.sp, AccentGold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = uiBodyStyle(11.sp, TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(GameSpacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyPill(
                                icon = Icons.Outlined.FavoriteBorder,
                                label = "${run.currentNexusHp}/${run.maxNexusHp}",
                                tint = SemanticDanger
                            )
                            CurrencyPill(
                                icon = Icons.Outlined.MonetizationOn,
                                label = "${run.gold} Vàng",
                                tint = AccentGold
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("encounter_deck_button")
                                    .clickable { showDeckDialog = true },
                                shape = RoundedCornerShape(GameRadius.control),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, BorderGoldMuted)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Style,
                                        contentDescription = "Xem bộ bài hiện tại",
                                        tint = AccentGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${run.runDeck.sumOf { it.copies }}",
                                        style = statNumericStyle(11.sp, TextPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(GameSpacing.sm))
                content()
            }
        }
    }

    if (showDeckDialog) {
        RunDeckDialog(
            runDeck = run.runDeck,
            onDismiss = { showDeckDialog = false }
        )
    }
}

@Composable
internal fun RunDeckDialog(
    runDeck: List<DeckCardEntry>,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LorMetallicPanel(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 820.dp)
                .heightIn(max = 336.dp),
            tone = LorMetalTone.GOLD,
            cornerRadius = GameRadius.panel,
            borderWidth = 1.dp,
            contentPadding = PaddingValues(GameSpacing.md)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bộ bài hiện tại (${runDeck.sumOf { it.copies }} lá)",
                        style = titleHeadingStyle(16.sp, AccentGold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Đóng bộ bài",
                            tint = TextSecondary
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    items(runDeck, key = { it.cardId }) { entry ->
                        val card = CardCatalog.getCard(entry.cardId)
                        val items = entry.attachedItemIds.map { CardCatalog.getItem(it) }
                        val stats = entry.effectiveStats()
                        val artRes = cardPortraitRes(card.id)
                        val hasStats = card.type == CardType.UNIT || card.type == CardType.CHAMPION || card.type == CardType.EQUIPMENT

                        Surface(
                            shape = RoundedCornerShape(GameRadius.control),
                            color = SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (card.isChampion) AccentGold.copy(alpha = 0.7f) else BorderSubtle
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(GameSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(GameRadius.badge))
                                        .background(BgDeep)
                                        .border(1.dp, BorderSubtle, RoundedCornerShape(GameRadius.badge)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (artRes != null) {
                                        AsyncDrawableImage(
                                            resId = artRes,
                                            contentDescription = card.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = "${stats.effectiveCost}",
                                            style = statNumericStyle(13.sp, AccentIce)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                                    ) {
                                        Text(
                                            text = "${stats.effectiveCost} NL",
                                            style = statNumericStyle(10.5.sp, AccentIce)
                                        )
                                        Text(
                                            text = card.name,
                                            fontFamily = CinzelFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (card.isChampion) AccentGold else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "x${entry.copies}",
                                            style = statNumericStyle(11.sp, AccentGold)
                                        )
                                    }
                                    if (items.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = AccentSpellMana,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = items.joinToString { it.name },
                                                style = uiBodyStyle(10.sp, AccentSpellMana),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = card.description,
                                            style = uiBodyStyle(10.5.sp, TextSecondary),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (hasStats) {
                                    Text(
                                        text = "${stats.effectivePower}|${stats.effectiveHealth}",
                                        style = statNumericStyle(11.sp, SemanticAttack)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LandscapeCompactCardTile(
    template: CardTemplate,
    effectiveCost: Int = template.cost,
    bonusPower: Int = 0,
    bonusHealth: Int = 0,
    attachedItems: List<ItemTemplate> = emptyList(),
    playable: Boolean = true,
    testTag: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val artRes = cardPortraitRes(template.id)
    val regionColor = regionAccentColor(template.region)
    val hasUnitStats = template.type == CardType.UNIT ||
        template.type == CardType.CHAMPION ||
        template.type == CardType.EQUIPMENT

    Surface(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (onClick != null) Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(GameRadius.card),
        color = if (playable) SurfaceBase else BgDeep,
        border = BorderStroke(
            width = if (template.isChampion) 1.5.dp else 1.dp,
            color = if (template.isChampion) AccentGold else BorderSubtle
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(GameSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            // Header: Mana + Name + Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, AccentIce, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$effectiveCost",
                        style = statNumericStyle(11.5.sp, TextPrimary)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (template.isChampion) AccentGold else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${template.allRegions.joinToString(" • ") { it.displayName }} • ${template.type.displayName}",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 9.5.sp,
                        color = regionColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasUnitStats) {
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderGoldMuted)
                    ) {
                        val basePow = if (attachedItems.any { it.setStatsToOneOne }) 1 else template.basePower
                        val baseHp = if (attachedItems.any { it.setStatsToOneOne }) 1 else template.baseHealth
                        Text(
                            text = "${basePow + bonusPower}|${baseHp + bonusHealth}",
                            style = statNumericStyle(11.sp, SemanticAttack),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Compact Art Strip
            if (artRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(GameRadius.control))
                        .background(BgDeep)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(GameRadius.control)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncDrawableImage(
                        resId = artRes,
                        contentDescription = template.name,
                        contentScale = if (isFullFrameCardArt(template.id)) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Keywords & Description
            val allKeywords = (template.keywords + attachedItems.flatMap { it.allGrantedKeywords }).toList()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(GameRadius.control))
                    .background(BgDeep)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(GameRadius.control))
                    .padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (allKeywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        allKeywords.take(3).forEach { kw ->
                            Text(
                                text = kw.displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentIce
                            )
                        }
                    }
                }
                if (template.description.isNotBlank()) {
                    Text(
                        text = template.description,
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = TextPrimary
                    )
                }
            }

            // Attached Item Strip
            if (attachedItems.isNotEmpty()) {
                val firstItem = attachedItems.first()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(GameRadius.badge),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, AccentSpellMana.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = GameSpacing.xs, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Vật phẩm",
                            tint = AccentSpellMana,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${firstItem.name}: ${firstItem.description}",
                            fontFamily = InterFontFamily,
                            fontSize = 9.5.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeckTargetGridRow(
    entry: DeckCardEntry,
    testTag: String,
    onClick: () -> Unit
) {
    val card = CardCatalog.getCard(entry.cardId)
    val stats = entry.effectiveStats()
    val artRes = cardPortraitRes(card.id)
    val hasStats = card.type == CardType.UNIT || card.type == CardType.CHAMPION || card.type == CardType.EQUIPMENT

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(GameRadius.control),
        color = SurfaceBase,
        border = BorderStroke(1.dp, if (card.isChampion) AccentGold.copy(alpha = 0.7f) else BorderSubtle),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(GameSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(GameRadius.badge))
                    .background(BgDeep)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(GameRadius.badge)),
                contentAlignment = Alignment.Center
            ) {
                if (artRes != null) {
                    AsyncDrawableImage(
                        resId = artRes,
                        contentDescription = card.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("${stats.effectiveCost}", style = statNumericStyle(13.sp, AccentIce))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    Text("${entry.copies}x", style = statNumericStyle(11.sp, AccentGold))
                    Text(
                        text = card.name,
                        style = titleHeadingStyle(12.5.sp, if (card.isChampion) AccentGold else TextPrimary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (entry.attachedItemIds.isNotEmpty()) "${entry.attachedItemIds.size} vật phẩm • ${card.description}" else card.description,
                    style = uiBodyStyle(10.5.sp, TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("${stats.effectiveCost} NL", style = statNumericStyle(10.5.sp, AccentIce))
                if (hasStats) {
                    Text("${stats.effectivePower}|${stats.effectiveHealth}", style = statNumericStyle(10.5.sp, SemanticAttack))
                }
            }
        }
    }
}

@Composable
internal fun DeckCardTargetDialog(
    title: String,
    deck: List<DeckCardEntry>,
    onSelectCard: (String) -> Unit,
    onDismiss: () -> Unit,
    previewItem: ItemTemplate? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LorMetallicPanel(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 780.dp)
                .heightIn(max = 340.dp),
            tone = LorMetalTone.GOLD,
            cornerRadius = GameRadius.panel,
            borderWidth = 1.dp,
            contentPadding = PaddingValues(GameSpacing.md)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = titleHeadingStyle(16.sp, AccentGold))
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Hủy",
                            tint = TextSecondary
                        )
                    }
                }
                if (previewItem != null) {
                    val itemAccent = rarityColor(previewItem.rarity)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_item_preview_strip"),
                        shape = RoundedCornerShape(GameRadius.control),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, itemAccent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = previewItem.name,
                                tint = itemAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${previewItem.name} (${previewItem.rarity.displayName})",
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = itemAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = previewItem.description,
                                    style = uiBodyStyle(11.sp, TextPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 240.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    items(deck, key = { it.cardId }) { entry ->
                        DeckTargetGridRow(
                            entry = entry,
                            testTag = "dialog_target_${entry.cardId}",
                            onClick = { onSelectCard(entry.cardId) }
                        )
                    }
                }
            }
        }
    }
}

internal fun filterCompatibleDeckEntries(
    deck: List<DeckCardEntry>,
    item: ItemTemplate
): List<DeckCardEntry> {
    val compatible = deck.filter { entry ->
        val card = CardCatalog.findCardOrNull(entry.cardId) ?: return@filter false
        if (card.type == CardType.SPELL || card.type == CardType.LANDMARK) {
            item.costReduction > 0 ||
                item.farsightGameStartDraw ||
                item.forSpellsOnly ||
                item.onPlayDrawOne ||
                item.refillManaOnPlay > 0 ||
                item.onPlayHealNexusEqualToCurrentMana ||
                item.onPlayHealNexusEqualToCardCost
        } else {
            !item.forSpellsOnly && (item.minBaseCost == 0 || card.cost >= item.minBaseCost)
        }
    }
    return compatible.ifEmpty { deck }
}
