package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardCatalog
import com.example.model.ItemTemplate
import com.example.model.MapNode
import com.example.model.RunState
import com.example.model.effectiveStats
import com.example.ui.components.CardTile
import com.example.ui.components.LorBrassButton
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorSecondaryMetalButton
import com.example.ui.components.rarityColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.BgDeep
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticEpic
import com.example.ui.theme.SemanticHeal
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.titleHeadingStyle
import com.example.ui.theme.uiBodyStyle
import com.example.viewmodel.ShopCardOffer
import com.example.viewmodel.ShopItemOffer
import com.example.viewmodel.ShopPowerOffer

@Composable
fun ShopScreen(
    run: RunState,
    shopCards: List<ShopCardOffer>,
    shopItems: List<ShopItemOffer>,
    shopPower: ShopPowerOffer?,
    pendingShopItemIndex: Int?,
    onBuyCard: (Int) -> Unit,
    onSelectItem: (Int?) -> Unit,
    onAttachItemToCard: (String) -> Unit,
    onBuyPower: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onLeave)

    EncounterFrame(
        title = "Thương nhân nhạc công",
        subtitle = if (shopItems.isEmpty()) "Dùng vàng mua bài & sức mạnh" else "Dùng vàng mua bài, vật phẩm cộng dồn & sức mạnh",
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    // Left Pane: Power + Items + Leave button
                    Column(
                        modifier = Modifier
                            .weight(0.39f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            shopPower?.let { powOffer ->
                                item {
                                    Text(
                                        text = "Sức mạnh nổi bật",
                                        style = titleHeadingStyle(12.sp, SemanticEpic)
                                    )
                                    Spacer(modifier = Modifier.height(GameSpacing.xs))
                                    ShopOfferRowCard(
                                        title = powOffer.power.name,
                                        description = powOffer.power.description,
                                        borderColor = rarityColor(powOffer.power.rarity),
                                        buttonText = if (powOffer.purchased) "Đã sở hữu" else "${powOffer.goldCost}V",
                                        enabled = !powOffer.purchased && run.gold >= powOffer.goldCost,
                                        isCyan = false,
                                        testTag = "buy_shop_power_button",
                                        onClick = onBuyPower
                                    )
                                }
                            }

                            if (shopItems.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Vật phẩm cộng dồn",
                                        style = titleHeadingStyle(12.sp, AccentIce)
                                    )
                                }
                                itemsIndexed(shopItems) { idx, itemOffer ->
                                    ShopOfferRowCard(
                                        title = itemOffer.item.name,
                                        description = itemOffer.item.description,
                                        borderColor = rarityColor(itemOffer.item.rarity),
                                        buttonText = if (itemOffer.purchased) "Đã mua" else "${itemOffer.goldCost}V",
                                        enabled = !itemOffer.purchased && run.gold >= itemOffer.goldCost,
                                        isCyan = true,
                                        testTag = "buy_shop_item_$idx",
                                        onClick = { onSelectItem(idx) }
                                    )
                                }
                            }
                        }

                        LorSecondaryMetalButton(
                            text = "Tiếp tục hành trình",
                            onClick = onLeave,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leave_shop_button")
                        )
                    }

                    // Right Pane: 3 Shop Cards side-by-side
                    Column(
                        modifier = Modifier
                            .weight(0.61f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        Text(
                            text = "Bài đang bán",
                            style = titleHeadingStyle(12.5.sp, AccentGold)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            shopCards.forEachIndexed { idx, cardOffer ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                                ) {
                                    val attached = listOfNotNull(cardOffer.attachedItem)
                                    val stats = cardOffer.card.effectiveStats(attached)
                                    val canBuy = !cardOffer.purchased && run.gold >= cardOffer.goldCost
                                    LandscapeCompactCardTile(
                                        template = cardOffer.card,
                                        effectiveCost = stats.effectiveCost,
                                        bonusPower = stats.bonusPower,
                                        bonusHealth = stats.bonusHealth,
                                        attachedItems = attached,
                                        playable = canBuy,
                                        testTag = "shop_card_tile_$idx",
                                        onClick = if (canBuy) ({ onBuyCard(idx) }) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                    LorBrassButton(
                                        text = if (cardOffer.purchased) "Đã mua" else "${cardOffer.goldCost} Vàng",
                                        onClick = { onBuyCard(idx) },
                                        enabled = canBuy,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("buy_shop_card_$idx"),
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.ShoppingBag,
                                                contentDescription = null,
                                                tint = BgDeep,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        shopPower?.let { powOffer ->
                            item {
                                Text(
                                    text = "Sức mạnh nổi bật",
                                    style = titleHeadingStyle(13.sp, SemanticEpic)
                                )
                                Spacer(modifier = Modifier.height(GameSpacing.xs))
                                ShopOfferRowCard(
                                    title = powOffer.power.name,
                                    description = powOffer.power.description,
                                    borderColor = rarityColor(powOffer.power.rarity),
                                    buttonText = if (powOffer.purchased) "Đã sở hữu" else "${powOffer.goldCost} Vàng",
                                    enabled = !powOffer.purchased && run.gold >= powOffer.goldCost,
                                    isCyan = false,
                                    testTag = "buy_shop_power_button",
                                    onClick = onBuyPower
                                )
                            }
                        }

                        if (shopItems.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Vật phẩm cộng dồn (gắn vào bộ bài)",
                                    style = titleHeadingStyle(13.sp, AccentIce)
                                )
                            }
                            itemsIndexed(shopItems) { idx, itemOffer ->
                                ShopOfferRowCard(
                                    title = itemOffer.item.name,
                                    description = itemOffer.item.description,
                                    borderColor = rarityColor(itemOffer.item.rarity),
                                    buttonText = if (itemOffer.purchased) "Đã mua" else "${itemOffer.goldCost} Vàng",
                                    enabled = !itemOffer.purchased && run.gold >= itemOffer.goldCost,
                                    isCyan = true,
                                    testTag = "buy_shop_item_$idx",
                                    onClick = { onSelectItem(idx) }
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Bài đang bán",
                                style = titleHeadingStyle(13.sp, AccentGold)
                            )
                            Spacer(modifier = Modifier.height(GameSpacing.sm))
                            Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.md)) {
                                shopCards.forEachIndexed { idx, cardOffer ->
                                    val attached = listOfNotNull(cardOffer.attachedItem)
                                    val stats = cardOffer.card.effectiveStats(attached)
                                    val canBuy = !cardOffer.purchased && run.gold >= cardOffer.goldCost
                                    Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                                        CardTile(
                                            template = cardOffer.card,
                                            effectiveCost = stats.effectiveCost,
                                            bonusPower = stats.bonusPower,
                                            bonusHealth = stats.bonusHealth,
                                            attachedItems = attached,
                                            playable = canBuy,
                                            testTag = "shop_card_tile_$idx",
                                            onClick = if (canBuy) ({ onBuyCard(idx) }) else null
                                        )
                                        LorBrassButton(
                                            text = if (cardOffer.purchased) "Đã mua" else "Mua bài (${cardOffer.goldCost} Vàng)",
                                            onClick = { onBuyCard(idx) },
                                            enabled = canBuy,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("buy_shop_card_$idx"),
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.ShoppingBag,
                                                    contentDescription = null,
                                                    tint = BgDeep,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(GameSpacing.sm))
                    LorSecondaryMetalButton(
                        text = "Tiếp tục hành trình",
                        onClick = onLeave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leave_shop_button")
                    )
                }
            }
        }
    }

    if (pendingShopItemIndex != null) {
        val selectedShopItem = shopItems.getOrNull(pendingShopItemIndex)?.item
        val eligibleDeck = if (selectedShopItem != null) {
            filterCompatibleDeckEntries(run.runDeck, selectedShopItem)
        } else {
            run.runDeck
        }
        DeckCardTargetDialog(
            title = "Gắn vật phẩm vào bài",
            deck = eligibleDeck,
            previewItem = selectedShopItem,
            onSelectCard = onAttachItemToCard,
            onDismiss = { onSelectItem(null) }
        )
    }
}

@Composable
private fun ShopOfferRowCard(
    title: String,
    description: String,
    borderColor: Color,
    buttonText: String,
    enabled: Boolean,
    isCyan: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GameRadius.card),
        color = SurfaceBase,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = if (isCyan) TextPrimary else AccentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = uiBodyStyle(11.sp, TextSecondary),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LorBrassButton(
                text = buttonText,
                onClick = onClick,
                enabled = enabled,
                isCyanVariant = isCyan,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .widthIn(min = 84.dp)
                    .testTag(testTag)
            )
        }
    }
}

@Composable
fun HealerScreen(
    run: RunState,
    activeNode: MapNode? = null,
    onHeal: () -> Unit,
    onCutCard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { /* Choose Heal or Cut Card */ }
    var showCutDialog by remember { mutableStateOf(false) }

    val healTitle = when {
        activeNode?.isFullHeal == true -> "Hồi đầy 100% máu Nhà Chính"
        (activeNode?.healAmount ?: 0) > 0 -> "Hồi +${activeNode!!.healAmount} máu Nhà Chính"
        else -> "Hồi 40% máu Nhà Chính"
    }
    val healSubtitle = when {
        activeNode?.isFullHeal == true ->
            "Hồi phục toàn bộ về ${run.maxNexusHp}/${run.maxNexusHp} Máu (Hiện tại: ${run.currentNexusHp}/${run.maxNexusHp})"
        (activeNode?.healAmount ?: 0) > 0 ->
            "Hồi +${activeNode!!.healAmount} Máu (Hiện tại: ${run.currentNexusHp}/${run.maxNexusHp})"
        else ->
            "Hồi tối đa +${maxOf(6, (run.maxNexusHp * 0.4f).toInt())} Máu (Hiện tại: ${run.currentNexusHp}/${run.maxNexusHp})"
    }

    EncounterFrame(
        title = activeNode?.title?.takeIf { it.isNotBlank() } ?: "Thánh đường trị liệu",
        subtitle = "Hồi máu Nhà Chính hoặc loại bỏ 1 lá bài yếu khỏi bộ bài",
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HealerOptionCard(
                        icon = Icons.Outlined.FavoriteBorder,
                        iconDesc = "Hồi máu",
                        accent = SemanticHeal,
                        title = healTitle,
                        subtitle = healSubtitle,
                        hpProgress = (run.currentNexusHp.toFloat() / run.maxNexusHp.coerceAtLeast(1)).coerceIn(0f, 1f),
                        testTag = "healer_restore_button",
                        onClick = onHeal,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(0.82f)
                    )
                    HealerOptionCard(
                        icon = Icons.Outlined.ContentCut,
                        iconDesc = "Loại bỏ bài",
                        accent = SemanticDanger,
                        title = "Cắt 1 lá khỏi bộ bài",
                        subtitle = "Tăng độ ổn định khi rút bài bằng cách bỏ 1 bản sao yếu khỏi bộ bài (${run.runDeck.sumOf { it.copies }} lá).",
                        testTag = "healer_cut_button",
                        onClick = { showCutDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(0.82f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    HealerOptionCard(
                        icon = Icons.Outlined.FavoriteBorder,
                        iconDesc = "Hồi máu",
                        accent = SemanticHeal,
                        title = healTitle,
                        subtitle = healSubtitle,
                        hpProgress = (run.currentNexusHp.toFloat() / run.maxNexusHp.coerceAtLeast(1)).coerceIn(0f, 1f),
                        testTag = "healer_restore_button",
                        onClick = onHeal,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HealerOptionCard(
                        icon = Icons.Outlined.ContentCut,
                        iconDesc = "Loại bỏ bài",
                        accent = SemanticDanger,
                        title = "Cắt 1 lá khỏi bộ bài",
                        subtitle = "Tăng độ ổn định khi rút bài bằng cách bỏ 1 bản sao.",
                        testTag = "healer_cut_button",
                        onClick = { showCutDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showCutDialog) {
        DeckCardTargetDialog(
            title = "Chọn lá bài để loại bỏ",
            deck = run.runDeck,
            onSelectCard = {
                showCutDialog = false
                onCutCard(it)
            },
            onDismiss = { showCutDialog = false }
        )
    }
}

@Composable
private fun HealerOptionCard(
    icon: ImageVector,
    iconDesc: String,
    accent: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hpProgress: Float? = null
) {
    LorMetallicPanel(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        tone = LorMetalTone.CUSTOM,
        customBorderColor = accent,
        cornerRadius = GameRadius.card,
        borderWidth = 1.5.dp,
        onClick = onClick,
        contentPadding = PaddingValues(GameSpacing.lg)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconDesc,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = title,
                    style = titleHeadingStyle(15.5.sp, accent)
                )
            }
            Spacer(modifier = Modifier.height(GameSpacing.sm))
            Text(
                text = subtitle,
                style = uiBodyStyle(12.5.sp, TextSecondary)
            )
            if (hpProgress != null) {
                Spacer(modifier = Modifier.height(GameSpacing.md))
                LinearProgressIndicator(
                    progress = { hpProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(GameRadius.badge)),
                    color = SemanticHeal,
                    trackColor = SurfaceElevated
                )
            }
        }
    }
}

@Composable
fun ItemChestScreen(
    run: RunState,
    item: ItemTemplate?,
    championItemOptions: List<ItemTemplate> = emptyList(),
    onAttachToCard: (String) -> Unit,
    onPickChampionItem: (String) -> Unit = {},
    onSkipEmptyChest: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (championItemOptions.isNotEmpty()) {
        BackHandler { championItemOptions.firstOrNull()?.let { onPickChampionItem(it.id) } }

        val champCardName = CardCatalog.findChampionOrNull(run.championId)?.cardId
            ?.let { CardCatalog.findCardOrNull(it)?.name }
            ?: run.runDeck.firstOrNull { CardCatalog.findCardOrNull(it.cardId)?.isChampion == true }
                ?.let { CardCatalog.findCardOrNull(it.cardId)?.name }
            ?: "Anh Hùng"

        EncounterFrame(
            title = "Rương Vật Phẩm Anh Hùng",
            subtitle = "Chọn 1 vật phẩm để gắn trực tiếp vào $champCardName",
            run = run,
            modifier = modifier
        ) {
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                if (maxWidth >= 560.dp) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        championItemOptions.forEach { opt ->
                            ChampionChestItemCard(
                                opt = opt,
                                targetName = champCardName,
                                onClick = { onPickChampionItem(opt.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        items(championItemOptions, key = { it.id }) { opt ->
                            ChampionChestItemCard(
                                opt = opt,
                                targetName = champCardName,
                                onClick = { onPickChampionItem(opt.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        return
    }

    if (item == null) {
        BackHandler(onBack = onSkipEmptyChest)

        EncounterFrame(
            title = "Rương vật phẩm",
            subtitle = "Vật phẩm nhận trong bản đồ đã được xóa để thay bộ mới",
            run = run,
            modifier = modifier
        ) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LorMetallicPanel(
                    modifier = Modifier.widthIn(max = 460.dp),
                    tone = LorMetalTone.CUSTOM,
                    customBorderColor = AccentGold,
                    cornerRadius = GameRadius.card,
                    borderWidth = 1.5.dp,
                    contentPadding = PaddingValues(GameSpacing.lg)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = "Rương trống",
                            tint = AccentGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Kho vật phẩm hiện đang trống",
                            style = titleHeadingStyle(16.sp, AccentGold)
                        )
                        Text(
                            text = "Toàn bộ vật phẩm nhận được trong map đã được xóa để sẵn sàng thêm bộ vật phẩm mới.",
                            style = uiBodyStyle(12.5.sp, TextPrimary)
                        )
                        LorBrassButton(
                            text = "Tiếp tục hành trình",
                            onClick = onSkipEmptyChest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("skip_empty_chest_button")
                        )
                    }
                }
            }
        }
        return
    }

    val eligibleDeck = remember(run.runDeck, item) {
        filterCompatibleDeckEntries(run.runDeck, item)
    }

    BackHandler { eligibleDeck.firstOrNull()?.let { onAttachToCard(it.cardId) } }

    EncounterFrame(
        title = "Kho vật phẩm",
        subtitle = "Chọn 1 lá bài trong bộ bài để gắn vĩnh viễn vật phẩm này",
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    // Left Pane: Offered Item Showcase
                    val rarityTint = rarityColor(item.rarity)
                    LorMetallicPanel(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxHeight(),
                        tone = LorMetalTone.CUSTOM,
                        customBorderColor = rarityTint,
                        cornerRadius = GameRadius.card,
                        borderWidth = 1.5.dp,
                        contentPadding = PaddingValues(GameSpacing.md)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceElevated)
                                    .border(1.dp, rarityTint.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = item.name,
                                    tint = rarityTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = item.rarity.displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = rarityTint
                            )
                            Text(
                                text = item.name,
                                style = titleHeadingStyle(15.sp, AccentGold)
                            )
                            Text(
                                text = item.description,
                                style = uiBodyStyle(12.sp, TextPrimary)
                            )
                            Text(
                                text = "Chạm vào lá bài bên phải để gắn trang bị.",
                                style = uiBodyStyle(11.sp, TextSecondary)
                            )
                        }
                    }

                    // Right Pane: 2-Column Grid of Deck Card Targets
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(0.68f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        items(eligibleDeck, key = { it.cardId }) { entry ->
                            DeckTargetGridRow(
                                entry = entry,
                                testTag = "chest_target_${entry.cardId}",
                                onClick = { onAttachToCard(entry.cardId) }
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(GameRadius.card),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, rarityColor(item.rarity).copy(alpha = 0.7f)),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(GameSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = item.name,
                                tint = rarityColor(item.rarity),
                                modifier = Modifier.size(26.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                                Text(
                                    text = "${item.name} (${item.rarity.displayName})",
                                    style = titleHeadingStyle(15.sp, AccentGold)
                                )
                                Text(
                                    text = item.description,
                                    style = uiBodyStyle(12.5.sp, TextPrimary)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(GameSpacing.md))
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        items(eligibleDeck, key = { it.cardId }) { entry ->
                            val card = CardCatalog.getCard(entry.cardId)
                            val items = entry.attachedItemIds.map { CardCatalog.getItem(it) }
                            val stats = entry.effectiveStats()
                            CardTile(
                                template = card,
                                effectiveCost = stats.effectiveCost,
                                bonusPower = stats.bonusPower,
                                bonusHealth = stats.bonusHealth,
                                attachedItems = items,
                                testTag = "chest_target_${entry.cardId}",
                                onClick = { onAttachToCard(entry.cardId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChampionChestItemCard(
    opt: ItemTemplate,
    targetName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = rarityColor(opt.rarity)
    LorMetallicPanel(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("champ_chest_item_${opt.id}"),
        tone = LorMetalTone.CUSTOM,
        customBorderColor = accent,
        cornerRadius = GameRadius.card,
        borderWidth = 1.5.dp,
        onClick = onClick,
        contentPadding = PaddingValues(GameSpacing.md)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = opt.name,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = opt.rarity.displayName,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = accent
                )
            }
            Text(
                text = opt.name,
                style = titleHeadingStyle(15.sp, accent)
            )
            Text(
                text = opt.description,
                style = uiBodyStyle(12.5.sp, TextPrimary)
            )
            Text(
                text = "Gắn trực tiếp vào $targetName",
                style = uiBodyStyle(11.sp, TextSecondary)
            )
        }
    }
}
