package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.DeckCardEntry
import com.example.model.ItemTemplate
import com.example.model.Rarity
import com.example.model.RunState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.LorBrassButton
import com.example.ui.components.LorCarvedTopBar
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.LorSecondaryMetalButton
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.rarityColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.AccentSpellMana
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SemanticAttack
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticHeal
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle
import com.example.ui.theme.titleHeadingStyle
import com.example.ui.theme.uiBodyStyle

private enum class ItemRarityFilter(val label: String, val rarity: Rarity?) {
    ALL("Tất cả", null),
    COMMON("Thường", Rarity.COMMON),
    RARE("Hiếm", Rarity.RARE),
    EPIC("Sử Thi", Rarity.EPIC)
}

@Composable
fun SandboxItemLabScreen(
    run: RunState,
    isItemCompatible: (ItemTemplate, CardTemplate) -> Boolean,
    onAttachItem: (cardId: String, itemId: String) -> Unit,
    onRemoveItemAtIndex: (cardId: String, itemIndex: Int) -> Unit,
    onClearCardItems: (cardId: String) -> Unit,
    onAddCardToDeck: (cardId: String) -> Unit,
    onRemoveCardFromDeck: (cardId: String) -> Unit,
    onLaunchTestCombat: (nodeId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedCardId by remember {
        mutableStateOf(run.runDeck.firstOrNull()?.cardId.orEmpty())
    }
    LaunchedEffect(run.runDeck) {
        if (run.runDeck.none { it.cardId == selectedCardId }) {
            selectedCardId = run.runDeck.firstOrNull()?.cardId.orEmpty()
        }
    }

    var leftTabIndex by remember { mutableIntStateOf(0) } // 0 = Bộ bài, 1 = Thêm bài
    var cardSearch by remember { mutableStateOf("") }
    var itemSearch by remember { mutableStateOf("") }
    var rarityFilter by remember { mutableStateOf(ItemRarityFilter.ALL) }

    val selectedEntry = run.runDeck.find { it.cardId == selectedCardId } ?: run.runDeck.firstOrNull()
    val selectedCard = selectedEntry?.let { CardCatalog.findCardOrNull(it.cardId) }

    val catalogCards = remember(cardSearch) {
        val q = cardSearch.trim().lowercase()
        CardCatalog.cards.values
            .filter { it.isCollectibleReward || it.isChampion || it.id == "card_baron_nashor" }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
            .sortedWith(compareBy<CardTemplate>({ it.cost }, { it.name }))
    }

    val filteredItems = remember(rarityFilter, itemSearch) {
        val q = itemSearch.trim().lowercase()
        CardCatalog.mapItems
            .filter { rarityFilter.rarity == null || it.rarity == rarityFilter.rarity }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
    }

    LorScreenBackdrop(modifier = modifier, accentGlow = AccentGold) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth >= 560.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1140.dp)
            ) {
                LorCarvedTopBar(
                    title = "Xưởng Thử Nghiệm Vật Phẩm",
                    subtitle = "Tự do gắn ${CardCatalog.mapItems.size} item lên bất kỳ quân/phép • Ra trận 10 Năng Lượng",
                    onBack = onBack,
                    backTestTag = "sandbox_lab_back_button",
                    backDescription = "Quay lại bản đồ",
                    trailingSlot = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LorSecondaryMetalButton(
                                text = "Đấu Hình Nhân",
                                onClick = { onLaunchTestCombat("sb_dummy_basic") },
                                accentColor = AccentIce,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("sandbox_launch_basic_button")
                            )
                            LorBrassButton(
                                text = "Đấu Trùm Test",
                                onClick = { onLaunchTestCombat("sb_dummy_boss") },
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("sandbox_launch_boss_button"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = BgDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                )

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        SandboxDeckAndCatalogPane(
                            runDeck = run.runDeck,
                            catalogCards = catalogCards,
                            selectedCardId = selectedCardId,
                            leftTabIndex = leftTabIndex,
                            cardSearch = cardSearch,
                            onTabChange = { leftTabIndex = it },
                            onCardSearchChange = { cardSearch = it },
                            onSelectDeckCard = { selectedCardId = it },
                            onAddCard = { cardId ->
                                onAddCardToDeck(cardId)
                                selectedCardId = cardId
                            },
                            onRemoveCard = onRemoveCardFromDeck,
                            modifier = Modifier
                                .weight(0.43f)
                                .fillMaxHeight()
                        )

                        SandboxItemPickerPane(
                            selectedEntry = selectedEntry,
                            selectedCard = selectedCard,
                            items = filteredItems,
                            rarityFilter = rarityFilter,
                            itemSearch = itemSearch,
                            isItemCompatible = isItemCompatible,
                            onRarityFilterChange = { rarityFilter = it },
                            onItemSearchChange = { itemSearch = it },
                            onAttachItem = { itemId ->
                                selectedEntry?.let { onAttachItem(it.cardId, itemId) }
                            },
                            onRemoveItemAtIndex = { idx ->
                                selectedEntry?.let { onRemoveItemAtIndex(it.cardId, idx) }
                            },
                            onClearItems = {
                                selectedEntry?.let { onClearCardItems(it.cardId) }
                            },
                            modifier = Modifier
                                .weight(0.57f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        SandboxDeckAndCatalogPane(
                            runDeck = run.runDeck,
                            catalogCards = catalogCards,
                            selectedCardId = selectedCardId,
                            leftTabIndex = leftTabIndex,
                            cardSearch = cardSearch,
                            onTabChange = { leftTabIndex = it },
                            onCardSearchChange = { cardSearch = it },
                            onSelectDeckCard = { selectedCardId = it },
                            onAddCard = { cardId ->
                                onAddCardToDeck(cardId)
                                selectedCardId = cardId
                            },
                            onRemoveCard = onRemoveCardFromDeck,
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxWidth()
                        )
                        SandboxItemPickerPane(
                            selectedEntry = selectedEntry,
                            selectedCard = selectedCard,
                            items = filteredItems,
                            rarityFilter = rarityFilter,
                            itemSearch = itemSearch,
                            isItemCompatible = isItemCompatible,
                            onRarityFilterChange = { rarityFilter = it },
                            onItemSearchChange = { itemSearch = it },
                            onAttachItem = { itemId ->
                                selectedEntry?.let { onAttachItem(it.cardId, itemId) }
                            },
                            onRemoveItemAtIndex = { idx ->
                                selectedEntry?.let { onRemoveItemAtIndex(it.cardId, idx) }
                            },
                            onClearItems = {
                                selectedEntry?.let { onClearCardItems(it.cardId) }
                            },
                            modifier = Modifier
                                .weight(0.55f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SandboxDeckAndCatalogPane(
    runDeck: List<DeckCardEntry>,
    catalogCards: List<CardTemplate>,
    selectedCardId: String,
    leftTabIndex: Int,
    cardSearch: String,
    onTabChange: (Int) -> Unit,
    onCardSearchChange: (String) -> Unit,
    onSelectDeckCard: (String) -> Unit,
    onAddCard: (String) -> Unit,
    onRemoveCard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LorMetallicPanel(
        modifier = modifier,
        tone = LorMetalTone.SILVER,
        cornerRadius = GameRadius.panel,
        contentPadding = PaddingValues(GameSpacing.sm)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
            ) {
                SandboxTabChip(
                    text = "Bộ bài (${runDeck.sumOf { it.copies }})",
                    selected = leftTabIndex == 0,
                    onClick = { onTabChange(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sandbox_tab_deck")
                )
                SandboxTabChip(
                    text = "Thêm quân/phép",
                    selected = leftTabIndex == 1,
                    onClick = { onTabChange(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sandbox_tab_catalog")
                )
            }

            if (leftTabIndex == 1) {
                CompactSearchInput(
                    value = cardSearch,
                    onValueChange = onCardSearchChange,
                    placeholder = "Tìm tên quân, phép, anh hùng..."
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leftTabIndex == 0) {
                    items(runDeck, key = { it.cardId }) { entry ->
                        val card = CardCatalog.getCard(entry.cardId)
                        val isSelected = entry.cardId == selectedCardId
                        SandboxDeckCardRow(
                            entry = entry,
                            card = card,
                            selected = isSelected,
                            onSelect = { onSelectDeckCard(entry.cardId) },
                            onAddCopy = { onAddCard(entry.cardId) },
                            onRemove = { onRemoveCard(entry.cardId) }
                        )
                    }
                } else {
                    items(catalogCards, key = { it.id }) { card ->
                        val existingCopies = runDeck.find { it.cardId == card.id }?.copies ?: 0
                        SandboxCatalogCardRow(
                            card = card,
                            existingCopies = existingCopies,
                            onAdd = { onAddCard(card.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SandboxItemPickerPane(
    selectedEntry: DeckCardEntry?,
    selectedCard: CardTemplate?,
    items: List<ItemTemplate>,
    rarityFilter: ItemRarityFilter,
    itemSearch: String,
    isItemCompatible: (ItemTemplate, CardTemplate) -> Boolean,
    onRarityFilterChange: (ItemRarityFilter) -> Unit,
    onItemSearchChange: (String) -> Unit,
    onAttachItem: (String) -> Unit,
    onRemoveItemAtIndex: (Int) -> Unit,
    onClearItems: () -> Unit,
    modifier: Modifier = Modifier
) {
    LorMetallicPanel(
        modifier = modifier,
        tone = LorMetalTone.GOLD,
        cornerRadius = GameRadius.panel,
        contentPadding = PaddingValues(GameSpacing.sm)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            if (selectedCard != null && selectedEntry != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    CardThumb(card = selectedCard)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedCard.name} • ${selectedCard.cost} NL",
                            style = titleHeadingStyle(13.5.sp, AccentGold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedCard.description.ifBlank { selectedCard.type.name },
                            style = uiBodyStyle(10.5.sp, TextSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selectedEntry.attachedItemIds.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sandbox_clear_items_button")
                                .clickable(onClick = onClearItems),
                            shape = RoundedCornerShape(GameRadius.control),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, SemanticDanger.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Gỡ hết item",
                                    tint = SemanticDanger,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Gỡ hết",
                                    style = uiBodyStyle(10.5.sp, SemanticDanger)
                                )
                            }
                        }
                    }
                }

                if (selectedEntry.attachedItemIds.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectedEntry.attachedItemIds.forEachIndexed { idx, itemId ->
                            val item = CardCatalog.getItem(itemId)
                            val rColor = rarityColor(item.rarity)
                            Surface(
                                modifier = Modifier
                                    .testTag("sandbox_remove_item_${selectedCard.id}_$idx")
                                    .clickable { onRemoveItemAtIndex(idx) },
                                shape = RoundedCornerShape(GameRadius.badge),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, rColor.copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = uiBodyStyle(10.5.sp, rColor),
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Gỡ ${item.name}",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ItemRarityFilter.entries.forEach { filter ->
                    val count = if (filter.rarity == null) {
                        CardCatalog.mapItems.size
                    } else {
                        CardCatalog.mapItems.count { it.rarity == filter.rarity }
                    }
                    SandboxTabChip(
                        text = "${filter.label} ($count)",
                        selected = rarityFilter == filter,
                        onClick = { onRarityFilterChange(filter) },
                        accentColor = filter.rarity?.let { rarityColor(it) } ?: AccentGold,
                        modifier = Modifier.testTag("sandbox_rarity_${filter.name}")
                    )
                }
            }

            CompactSearchInput(
                value = itemSearch,
                onValueChange = onItemSearchChange,
                placeholder = "Tìm vật phẩm theo tên hoặc hiệu ứng..."
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    val compatible = selectedCard != null && isItemCompatible(item, selectedCard)
                    val attachedCount = selectedEntry?.attachedItemIds?.count { it == item.id } ?: 0
                    val rColor = rarityColor(item.rarity)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("sandbox_item_${item.id}")
                            .clickable(enabled = compatible) { onAttachItem(item.id) },
                        shape = RoundedCornerShape(GameRadius.control),
                        color = if (compatible) SurfaceElevated else BgDeep,
                        border = BorderStroke(
                            1.dp,
                            if (attachedCount > 0) AccentGold else if (compatible) rColor.copy(alpha = 0.55f) else BorderSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = GameSpacing.sm, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            Icon(
                                imageVector = if (attachedCount > 0) Icons.Outlined.CheckCircle else Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (compatible) rColor else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (compatible) rColor else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (attachedCount > 0) {
                                        Text(
                                            text = "x$attachedCount",
                                            style = statNumericStyle(10.5.sp, AccentGold)
                                        )
                                    }
                                    if (!compatible && selectedCard != null) {
                                        Text(
                                            text = when {
                                                item.forSpellsOnly -> "• Chỉ Phép"
                                                item.minBaseCost > 0 -> "• Cần ${item.minBaseCost}+ NL"
                                                else -> "• Chỉ Quân"
                                            },
                                            style = uiBodyStyle(10.sp, SemanticDanger)
                                        )
                                    }
                                }
                                Text(
                                    text = item.description,
                                    style = uiBodyStyle(10.5.sp, if (compatible) TextSecondary else TextMuted),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (compatible) {
                                Text(
                                    text = "+ Gắn",
                                    style = statNumericStyle(11.sp, AccentGold)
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
private fun SandboxDeckCardRow(
    entry: DeckCardEntry,
    card: CardTemplate,
    selected: Boolean,
    onSelect: () -> Unit,
    onAddCopy: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("sandbox_deck_card_${entry.cardId}")
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(GameRadius.control),
        color = if (selected) SurfaceElevated else BgDeep,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) AccentGold else BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GameSpacing.xs, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            CardThumb(card = card)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${card.cost}",
                        style = statNumericStyle(11.sp, AccentIce)
                    )
                    Text(
                        text = card.name,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (selected) AccentGold else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "x${entry.copies}",
                        style = statNumericStyle(10.5.sp, AccentGold)
                    )
                }
                val itemNames = entry.attachedItemIds.map { CardCatalog.getItem(it).name }
                Text(
                    text = if (itemNames.isEmpty()) "Chưa gắn vật phẩm" else itemNames.joinToString(", "),
                    style = uiBodyStyle(10.sp, if (itemNames.isEmpty()) TextMuted else AccentSpellMana),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onAddCopy,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("sandbox_copy_card_${entry.cardId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Thêm bản sao",
                    tint = SemanticHeal,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("sandbox_remove_card_${entry.cardId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Xóa lá bài",
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun SandboxCatalogCardRow(
    card: CardTemplate,
    existingCopies: Int,
    onAdd: () -> Unit
) {
    val hasStats = card.type == CardType.UNIT || card.type == CardType.CHAMPION
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("sandbox_add_card_${card.id}")
            .clickable(onClick = onAdd),
        shape = RoundedCornerShape(GameRadius.control),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, if (existingCopies > 0) SemanticHeal.copy(alpha = 0.6f) else BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GameSpacing.sm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            CardThumb(card = card)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(text = "${card.cost} NL", style = statNumericStyle(10.5.sp, AccentIce))
                    Text(
                        text = card.name,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = if (card.isChampion) AccentGold else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasStats) {
                        Text(
                            text = "${card.basePower}|${card.baseHealth}",
                            style = statNumericStyle(10.5.sp, SemanticAttack)
                        )
                    }
                }
                Text(
                    text = card.description.ifBlank { card.type.name },
                    style = uiBodyStyle(10.sp, TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (existingCopies > 0) "+1 ($existingCopies)" else "+ Thêm",
                style = statNumericStyle(10.5.sp, SemanticHeal)
            )
        }
    }
}

@Composable
private fun CardThumb(card: CardTemplate) {
    val artRes = cardPortraitRes(card.id)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(GameRadius.badge))
            .background(BgDeep)
            .border(1.dp, BorderGoldMuted, RoundedCornerShape(GameRadius.badge)),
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
            Icon(
                imageVector = Icons.Outlined.Style,
                contentDescription = null,
                tint = AccentIce,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SandboxTabChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: androidx.compose.ui.graphics.Color = AccentGold
) {
    Surface(
        modifier = modifier
            .height(36.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(GameRadius.control),
        color = if (selected) accentColor.copy(alpha = 0.16f) else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) accentColor else BorderSubtle)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                color = if (selected) accentColor else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactSearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                style = uiBodyStyle(11.sp, TextMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Xóa tìm kiếm",
                        tint = TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        } else null,
        textStyle = uiBodyStyle(11.5.sp, TextPrimary),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AccentGold,
            unfocusedBorderColor = BorderSubtle,
            focusedContainerColor = BgDeep,
            unfocusedContainerColor = BgDeep,
            cursorColor = AccentGold
        ),
        shape = RoundedCornerShape(GameRadius.control),
        modifier = Modifier.fillMaxWidth()
    )
}
