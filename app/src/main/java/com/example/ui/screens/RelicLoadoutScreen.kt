package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.ChampionLoadout
import com.example.model.ChampionTemplate
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Rarity
import com.example.model.RelicLoadoutLogic
import com.example.model.RelicStatusFilter
import com.example.model.RelicTemplate
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.HandCardView
import com.example.ui.components.championPortraitRes
import com.example.ui.components.fantasyHeadingStyle
import com.example.ui.components.interBodyStyle
import com.example.ui.components.tabularStatStyle
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ParchmentWhite
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val RelicTopBarBg = Color(0xFF121622)
private val RelicRightPaneBg = Color(0xFF171B26)
private val RelicLeftPaneBg = Color(0xFF0B0E17)
private val RelicDividerColor = Color(0xFF283040)

private val PointyHexShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w * 0.96f, h * 0.25f)
    lineTo(w * 0.96f, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(w * 0.04f, h * 0.75f)
    lineTo(w * 0.04f, h * 0.25f)
    close()
}

private fun relicRarityAccentColor(rarity: Rarity): Color = when (rarity) {
    Rarity.COMMON -> Color(0xFF4ADE80)
    Rarity.RARE -> Color(0xFF60A5FA)
    Rarity.EPIC -> Color(0xFFC084FC)
    Rarity.LEGENDARY -> Color(0xFFFBBF24)
}

@Composable
fun RelicLoadoutOverlay(
    champion: ChampionTemplate,
    loadout: ChampionLoadout,
    ownedRelicIds: List<String>,
    initialSelectedSlot: Int,
    onSaveAndExit: (List<String?>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    var draftSlots by remember(champion.id, loadout.equippedRelics, loadout.unlockedRelicSlots) {
        mutableStateOf(
            RelicLoadoutLogic.normalizeDraftSlots(
                equippedRelics = loadout.equippedRelics,
                unlockedSlots = loadout.unlockedRelicSlots
            )
        )
    }
    var selectedSlot by remember(champion.id, initialSelectedSlot, loadout.unlockedRelicSlots) {
        mutableIntStateOf(
            RelicLoadoutLogic.firstAvailableOrSelectedSlot(
                currentSelectedSlot = initialSelectedSlot,
                draftSlots = loadout.equippedRelics,
                unlockedSlots = loadout.unlockedRelicSlots
            )
        )
    }
    var showEquippableOnly by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRarity by remember { mutableStateOf<Rarity?>(null) }
    var statusFilter by remember { mutableStateOf(RelicStatusFilter.ALL) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showDeckDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val ownedCounts = remember(ownedRelicIds) {
        ownedRelicIds.groupingBy { it }.eachCount()
    }

    val filteredRelics = remember(
        ownedCounts,
        draftSlots,
        showEquippableOnly,
        selectedRarity,
        statusFilter,
        searchQuery
    ) {
        RelicLoadoutLogic.filterRelics(
            allRelics = CardCatalog.relics,
            ownedCounts = ownedCounts,
            draftSlots = draftSlots,
            showEquippableOnly = showEquippableOnly,
            selectedRarity = selectedRarity,
            statusFilter = statusFilter,
            searchQuery = searchQuery
        )
    }

    val championCard = remember(champion.cardId) { CardCatalog.getCard(champion.cardId) }
    val championHandCard = remember(championCard) {
        HandCardInstance(
            instanceId = "relic_preview_${championCard.id}",
            template = championCard,
            effectiveCost = championCard.cost
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RelicLeftPaneBg)
            .testTag("relic_loadout_screen")
    ) {
        RelicLoadoutTopBar(
            showEquippableOnly = showEquippableOnly,
            onToggleEquippableOnly = { showEquippableOnly = !showEquippableOnly },
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            selectedRarity = selectedRarity,
            statusFilter = statusFilter,
            showFilterMenu = showFilterMenu,
            onToggleFilterMenu = { showFilterMenu = !showFilterMenu },
            onDismissFilterMenu = { showFilterMenu = false },
            onSelectRarity = { selectedRarity = it },
            onSelectStatusFilter = { statusFilter = it },
            onResetFilters = {
                selectedRarity = null
                statusFilter = RelicStatusFilter.ALL
                searchQuery = ""
                showFilterMenu = false
            },
            onBack = onDismiss
        )

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    RelicLeftLoadoutPane(
                        champion = champion,
                        championHandCard = championHandCard,
                        loadout = loadout,
                        draftSlots = draftSlots,
                        selectedSlot = selectedSlot,
                        statusBanner = statusBanner,
                        onSelectSlot = { slotIdx ->
                            if (slotIdx < loadout.unlockedRelicSlots) {
                                selectedSlot = slotIdx
                                statusBanner = null
                            } else {
                                statusBanner =
                                    "Đạt tới Cấp Anh Hùng ${RelicLoadoutLogic.requiredLevelForSlot(slotIdx)} để mở khóa ô này"
                            }
                        },
                        onUnequipSlot = { slotIdx ->
                            draftSlots = RelicLoadoutLogic.equipInDraft(
                                draftSlots = draftSlots,
                                slotIndex = slotIdx,
                                relicId = null,
                                unlockedSlots = loadout.unlockedRelicSlots
                            )
                            selectedSlot = slotIdx
                            statusBanner = null
                        },
                        onSaveAndExit = { onSaveAndExit(draftSlots) },
                        onOpenDeck = { showDeckDialog = true },
                        modifier = Modifier
                            .weight(0.495f)
                            .fillMaxHeight()
                    )

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(RelicDividerColor)
                    )

                    RelicRightCatalogPane(
                        relics = filteredRelics,
                        ownedCounts = ownedCounts,
                        draftSlots = draftSlots,
                        onRelicClick = { relic ->
                            val ownedCount = ownedCounts[relic.id] ?: 0
                            if (ownedCount <= 0) {
                                statusBanner = "Bạn chưa sở hữu Cổ Vật ${relic.name}"
                            } else if (loadout.unlockedRelicSlots <= 0) {
                                statusBanner = "Chưa có ô Cổ Vật nào được mở khóa"
                            } else {
                                val targetSlot = selectedSlot.coerceIn(0, loadout.unlockedRelicSlots - 1)
                                if (draftSlots.getOrNull(targetSlot) == relic.id) {
                                    draftSlots = RelicLoadoutLogic.equipInDraft(
                                        draftSlots = draftSlots,
                                        slotIndex = targetSlot,
                                        relicId = null,
                                        unlockedSlots = loadout.unlockedRelicSlots,
                                        maxCopies = ownedCount
                                    )
                                } else {
                                    val updated = RelicLoadoutLogic.equipInDraft(
                                        draftSlots = draftSlots,
                                        slotIndex = targetSlot,
                                        relicId = relic.id,
                                        unlockedSlots = loadout.unlockedRelicSlots,
                                        maxCopies = ownedCount
                                    )
                                    draftSlots = updated
                                    selectedSlot = RelicLoadoutLogic.nextAutoSlotAfterEquip(
                                        equippedSlot = targetSlot,
                                        updatedDraftSlots = updated,
                                        unlockedSlots = loadout.unlockedRelicSlots
                                    )
                                }
                                statusBanner = null
                            }
                        },
                        onResetFilters = {
                            showEquippableOnly = false
                            selectedRarity = null
                            statusFilter = RelicStatusFilter.ALL
                            searchQuery = ""
                        },
                        modifier = Modifier
                            .weight(0.505f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    RelicLeftLoadoutPane(
                        champion = champion,
                        championHandCard = championHandCard,
                        loadout = loadout,
                        draftSlots = draftSlots,
                        selectedSlot = selectedSlot,
                        statusBanner = statusBanner,
                        onSelectSlot = { slotIdx ->
                            if (slotIdx < loadout.unlockedRelicSlots) {
                                selectedSlot = slotIdx
                                statusBanner = null
                            } else {
                                statusBanner =
                                    "Đạt tới Cấp Anh Hùng ${RelicLoadoutLogic.requiredLevelForSlot(slotIdx)} để mở khóa ô này"
                            }
                        },
                        onUnequipSlot = { slotIdx ->
                            draftSlots = RelicLoadoutLogic.equipInDraft(
                                draftSlots = draftSlots,
                                slotIndex = slotIdx,
                                relicId = null,
                                unlockedSlots = loadout.unlockedRelicSlots
                            )
                            selectedSlot = slotIdx
                            statusBanner = null
                        },
                        onSaveAndExit = { onSaveAndExit(draftSlots) },
                        onOpenDeck = { showDeckDialog = true },
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxWidth()
                    )

                    HorizontalDivider(thickness = 1.dp, color = RelicDividerColor)

                    RelicRightCatalogPane(
                        relics = filteredRelics,
                        ownedCounts = ownedCounts,
                        draftSlots = draftSlots,
                        onRelicClick = { relic ->
                            val ownedCount = ownedCounts[relic.id] ?: 0
                            if (ownedCount <= 0) {
                                statusBanner = "Bạn chưa sở hữu Cổ Vật ${relic.name}"
                            } else if (loadout.unlockedRelicSlots > 0) {
                                val targetSlot = selectedSlot.coerceIn(0, loadout.unlockedRelicSlots - 1)
                                if (draftSlots.getOrNull(targetSlot) == relic.id) {
                                    draftSlots = RelicLoadoutLogic.equipInDraft(
                                        draftSlots = draftSlots,
                                        slotIndex = targetSlot,
                                        relicId = null,
                                        unlockedSlots = loadout.unlockedRelicSlots,
                                        maxCopies = ownedCount
                                    )
                                } else {
                                    val updated = RelicLoadoutLogic.equipInDraft(
                                        draftSlots = draftSlots,
                                        slotIndex = targetSlot,
                                        relicId = relic.id,
                                        unlockedSlots = loadout.unlockedRelicSlots,
                                        maxCopies = ownedCount
                                    )
                                    draftSlots = updated
                                    selectedSlot = RelicLoadoutLogic.nextAutoSlotAfterEquip(
                                        equippedSlot = targetSlot,
                                        updatedDraftSlots = updated,
                                        unlockedSlots = loadout.unlockedRelicSlots
                                    )
                                }
                                statusBanner = null
                            }
                        },
                        onResetFilters = {
                            showEquippableOnly = false
                            selectedRarity = null
                            statusFilter = RelicStatusFilter.ALL
                            searchQuery = ""
                        },
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showDeckDialog) {
        StarterDeckPreviewDialog(
            champion = champion,
            championLevel = loadout.championLevel,
            unlockedConstellationNodes = loadout.unlockedConstellationNodes,
            onDismiss = { showDeckDialog = false }
        )
    }
}

@Composable
private fun RelicLoadoutTopBar(
    showEquippableOnly: Boolean,
    onToggleEquippableOnly: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedRarity: Rarity?,
    statusFilter: RelicStatusFilter,
    showFilterMenu: Boolean,
    onToggleFilterMenu: () -> Unit,
    onDismissFilterMenu: () -> Unit,
    onSelectRarity: (Rarity?) -> Unit,
    onSelectStatusFilter: (RelicStatusFilter) -> Unit,
    onResetFilters: () -> Unit,
    onBack: () -> Unit
) {
    val hasActiveFilter = selectedRarity != null || statusFilter != RelicStatusFilter.ALL

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(RelicTopBarBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular dark-navy & antique-gold Back Button (<)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("relic_back_button")
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = Color(0xFF101726),
                    border = BorderStroke(1.5.dp, Color(0xFF9C7E3B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .border(0.7.dp, Color(0x55D4AF37), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Quay lại",
                            tint = Color(0xFFE6EDF7),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // "CHỈ HIỆN VẬT PHẨM CÓ THỂ TRANG BỊ" + Gold Checkbox
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("relic_equippable_checkbox")
                    .clickable(onClick = onToggleEquippableOnly)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "CHỈ HIỆN VẬT PHẨM CÓ THỂ TRANG BỊ",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 0.35.sp,
                    color = Color(0xFFF1F5F9),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (showEquippableOnly) {
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFFF2BE52), Color(0xFFCC8C23))
                                )
                            } else {
                                SolidColor(Color(0xFF0E131D))
                            }
                        )
                        .border(
                            width = 1.2.dp,
                            color = if (showEquippableOnly) Color(0xFFFFDF8E) else Color(0xFF6B5A34),
                            shape = RoundedCornerShape(3.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (showEquippableOnly) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Đang lọc vật phẩm có thể trang bị",
                            tint = Color(0xFF1A1408),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Compact Search Input "Tìm kiếm" + magnifying glass
            Box(
                modifier = Modifier
                    .widthIn(min = 160.dp, max = 270.dp)
                    .weight(0.75f, fill = false)
                    .height(38.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF0B0F17))
                    .border(
                        width = 1.dp,
                        color = if (searchQuery.isNotEmpty()) AccentGold else Color(0xFF3E4759),
                        shape = RoundedCornerShape(3.dp)
                    )
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Tìm kiếm",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = Color(0xFFA8B3C5),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = ParchmentWhite
                            ),
                            cursorBrush = SolidColor(HextechGoldBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("relic_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Xóa tìm kiếm",
                            tint = Color(0xFFA8B3C5),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm kiếm cổ vật",
                        tint = Color(0xFFF1F5F9),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Square Filter Button [=] + Dropdown Filter Menu
            Box {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("relic_filter_button")
                        .clickable(onClick = onToggleFilterMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF151C2B))
                            .border(
                                width = 1.dp,
                                color = if (hasActiveFilter) AccentGold else Color(0xFF475266),
                                shape = RoundedCornerShape(3.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Bộ lọc cổ vật",
                            tint = if (hasActiveFilter) HextechGoldBright else Color(0xFFCBD5E1),
                            modifier = Modifier.size(20.dp)
                        )
                        if (hasActiveFilter) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(HextechGoldBright)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = showFilterMenu,
                    onDismissRequest = onDismissFilterMenu,
                    containerColor = Color(0xFF151A26),
                    border = BorderStroke(1.dp, Color(0xFF3E485B))
                ) {
                    Text(
                        text = "ĐỘ HIẾM",
                        style = fantasyHeadingStyle(10.sp, HextechGoldBright),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    val rarityItems = listOf(
                        null to "Tất cả độ hiếm",
                        Rarity.COMMON to "Thường",
                        Rarity.RARE to "Hiếm",
                        Rarity.EPIC to "Sử Thi"
                    )
                    rarityItems.forEach { (rarityVal, label) ->
                        val active = selectedRarity == rarityVal
                        val accent = rarityVal?.let { relicRarityAccentColor(it) } ?: ParchmentWhite
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = if (active) accent else Color(0xFFCBD5E1)
                                )
                            },
                            trailingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectRarity(rarityVal)
                                onDismissFilterMenu()
                            }
                        )
                    }

                    HorizontalDivider(color = RelicDividerColor, modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "TRẠNG THÁI",
                        style = fantasyHeadingStyle(10.sp, HextechGoldBright),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    RelicStatusFilter.entries.forEach { filterOption ->
                        val active = statusFilter == filterOption
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = filterOption.label,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = if (active) HextechGoldBright else Color(0xFFCBD5E1)
                                )
                            },
                            trailingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = HextechGoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectStatusFilter(filterOption)
                                onDismissFilterMenu()
                            }
                        )
                    }

                    if (hasActiveFilter) {
                        HorizontalDivider(color = RelicDividerColor, modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Đặt lại bộ lọc",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = AccentIce
                                )
                            },
                            onClick = onResetFilters
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = RelicDividerColor)
    }
}

@Composable
private fun RelicLeftLoadoutPane(
    champion: ChampionTemplate,
    championHandCard: HandCardInstance,
    loadout: ChampionLoadout,
    draftSlots: List<String?>,
    selectedSlot: Int,
    statusBanner: String?,
    onSelectSlot: (Int) -> Unit,
    onUnequipSlot: (Int) -> Unit,
    onSaveAndExit: () -> Unit,
    onOpenDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val splashRes = championPortraitRes(champion.id)

    Box(modifier = modifier.background(RelicLeftPaneBg)) {
        if (splashRes != null) {
            AsyncDrawableImage(
                resId = splashRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.40f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x70080C14),
                                Color(0x9E090D16),
                                Color(0xEA0B0E17)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x68080B12),
                                Color.Transparent,
                                Color(0xCC0A0D15)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val compactHeight = maxHeight < 250.dp
                val mediumHeight = maxHeight < 305.dp
                val cardWidth = when {
                    compactHeight -> 124.dp
                    mediumHeight -> 148.dp
                    else -> 166.dp
                }
                val cardHeight = when {
                    compactHeight -> 180.dp
                    mediumHeight -> 215.dp
                    else -> 242.dp
                }
                val hexWidth = when {
                    compactHeight -> 48.dp
                    mediumHeight -> 56.dp
                    else -> 62.dp
                }
                val hexHeight = when {
                    compactHeight -> 55.dp
                    mediumHeight -> 64.dp
                    else -> 71.dp
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HandCardView(
                        handCard = championHandCard,
                        effectiveCost = championHandCard.effectiveCost,
                        playable = true,
                        isFocused = false,
                        cardWidth = cardWidth,
                        cardHeight = cardHeight,
                        descFontSize = if (compactHeight) 9.sp else 10.5.sp,
                        statFontSize = if (compactHeight) 13.sp else 15.sp,
                        isShowcasePreview = true,
                        onClick = {}
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp)
                    ) {
                        for (idx in 0..2) {
                            val unlocked = idx < loadout.unlockedRelicSlots
                            val isForged = idx < loadout.cosmicForgedSlots
                            val relicId = draftSlots.getOrNull(idx)
                            val relic = relicId?.let { CardCatalog.findRelicOrNull(it) }
                            val isSelected = unlocked && selectedSlot == idx

                            RelicEquippedSlotRow(
                                slotIndex = idx,
                                relic = relic,
                                unlocked = unlocked,
                                isCosmicForged = isForged,
                                isSelected = isSelected,
                                hexWidth = hexWidth,
                                hexHeight = hexHeight,
                                compact = compactHeight,
                                onClick = { onSelectSlot(idx) },
                                onUnequip = { onUnequipSlot(idx) }
                            )
                        }
                    }
                }
            }

            if (statusBanner != null) {
                Text(
                    text = statusBanner,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = HextechGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            // Bottom centered action row: Gold "LƯU VÀ THOÁT" + Square Deck View icon button
            Row(
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(42.dp)
                        .widthIn(min = 148.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFF3C65D), Color(0xFFC88820))
                            )
                        )
                        .border(1.1.dp, Color(0xFFFFE399), RoundedCornerShape(4.dp))
                        .testTag("relic_save_exit_button")
                        .clickable(onClick = onSaveAndExit)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "LƯU VÀ THOÁT",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.5.sp,
                        color = Color(0xFF1A1205),
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF152033))
                        .border(1.dp, Color(0xFF475B7A), RoundedCornerShape(4.dp))
                        .testTag("relic_view_deck_button")
                        .clickable(onClick = onOpenDeck),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        // Back card
                        drawRoundRect(
                            color = Color(0xFF94A3B8),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.22f),
                            size = Size(size.width * 0.48f, size.height * 0.68f),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                            style = stroke
                        )
                        // Front angled card
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(size.width * 0.36f, size.height * 0.10f),
                            size = Size(size.width * 0.48f, size.height * 0.68f),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                            style = stroke
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelicEquippedSlotRow(
    slotIndex: Int,
    relic: RelicTemplate?,
    unlocked: Boolean,
    isCosmicForged: Boolean,
    isSelected: Boolean,
    hexWidth: Dp,
    hexHeight: Dp,
    compact: Boolean,
    onClick: () -> Unit,
    onUnequip: () -> Unit
) {
    val frameRarity = when {
        relic != null -> relic.rarity
        isCosmicForged -> Rarity.EPIC
        else -> Rarity.COMMON
    }
    val glowColor = when {
        isSelected -> HextechGoldBright
        !unlocked -> Color(0xFF4ADE80).copy(alpha = 0.45f)
        relic != null -> relicRarityAccentColor(relic.rarity)
        isCosmicForged -> Color(0xFFC084FC)
        else -> Color(0xFF94A3B8)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("relic_loadout_slot_$slotIndex")
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Subtle glowing ray connector toward champion card
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(if (isSelected) 3.dp else 2.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, glowColor.copy(alpha = if (isSelected) 0.95f else 0.55f))
                    )
                )
        )

        HexRelicArtFrame(
            relic = relic,
            rarity = frameRarity,
            unlocked = unlocked,
            isSelected = isSelected,
            isCosmicForged = isCosmicForged,
            width = hexWidth,
            height = hexHeight
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            if (isSelected) Color(0xDB151D2F) else Color(0xC2090D16),
                            if (isSelected) Color(0x88151D2F) else Color(0x78090D16),
                            Color.Transparent
                        )
                    )
                )
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 0.8.dp,
                            brush = Brush.horizontalGradient(
                                colors = listOf(HextechGoldBright.copy(alpha = 0.75f), Color.Transparent)
                            ),
                            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                        )
                    } else Modifier
                )
                .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    when {
                        !unlocked -> {
                            Text(
                                text = "Đạt tới Cấp Anh Hùng ${RelicLoadoutLogic.requiredLevelForSlot(slotIndex)} để mở khóa ô vật phẩm cho Cổ Vật này",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                lineHeight = if (compact) 12.sp else 13.5.sp,
                                color = Color(0xFFD5DCE6),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        relic != null -> {
                            Text(
                                text = relic.name.uppercase(),
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (compact) 10.5.sp else 12.sp,
                                color = Color(0xFFF3F6FA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = relic.rarity.displayName.uppercase(),
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 9.sp else 10.sp,
                                color = relicRarityAccentColor(relic.rarity)
                            )
                            Text(
                                text = buildRelicDescriptionAnnotatedString(relic.description),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                lineHeight = if (compact) 12.sp else 13.5.sp,
                                color = Color(0xFFC9D2DF),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        else -> {
                            Text(
                                text = if (isCosmicForged) "Ô SỬ THI ${slotIndex + 1} (TRỐNG)" else "Ô CỔ VẬT ${slotIndex + 1} (TRỐNG)",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 10.5.sp else 11.5.sp,
                                color = if (isSelected) HextechGoldBright else Color(0xFFE2E8F0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isCosmicForged) "SỬ THI • HIẾM • THƯỜNG" else "THƯỜNG • HIẾM • SỬ THI",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (isCosmicForged) Color(0xFFC084FC) else Color(0xFF94A3B8)
                            )
                            Text(
                                text = if (isSelected) "Đang chọn ô này — bấm Cổ Vật bên phải để gắn" else "Bấm để chọn ô này",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (unlocked && relic != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("relic_unequip_slot_$slotIndex")
                            .clickable(onClick = onUnequip),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tháo ${relic.name}",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelicRightCatalogPane(
    relics: List<RelicTemplate>,
    ownedCounts: Map<String, Int>,
    draftSlots: List<String?>,
    onRelicClick: (RelicTemplate) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    Box(
        modifier = modifier
            .background(RelicRightPaneBg)
    ) {
        if (relics.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Không tìm thấy Cổ Vật phù hợp",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ParchmentWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Thử xóa từ khóa tìm kiếm hoặc điều chỉnh bộ lọc ở góc trên bên phải.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = MutedSilver
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onResetFilters),
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF1F2737),
                    border = BorderStroke(1.dp, AccentGold)
                ) {
                    Text(
                        text = "HIỆN TẤT CẢ CỔ VẬT",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = HextechGoldBright,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 10.dp)
                    .testTag("relic_list"),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(relics, key = { it.id }) { relic ->
                    val count = ownedCounts[relic.id] ?: 0
                    val equippedSlotIndices = draftSlots.indices.filter { draftSlots[it] == relic.id }
                    RelicCatalogListRow(
                        relic = relic,
                        count = count,
                        equippedSlotIndices = equippedSlotIndices,
                        onClick = { onRelicClick(relic) }
                    )
                }
            }

            RelicThinVerticalScrollbar(
                listState = listState,
                totalItems = relics.size,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp, horizontal = 3.dp)
            )
        }
    }
}

@Composable
private fun RelicCatalogListRow(
    relic: RelicTemplate,
    count: Int,
    equippedSlotIndices: List<Int>,
    onClick: () -> Unit
) {
    val isEquipped = equippedSlotIndices.isNotEmpty()
    val isOwned = count > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .background(if (isEquipped) Color(0x1FD4AF37) else Color.Transparent)
            .alpha(if (isOwned) 1f else 0.52f)
            .testTag("relic_item_${relic.id}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(width = 66.dp, height = 74.dp)) {
                HexRelicArtFrame(
                    relic = relic,
                    rarity = relic.rarity,
                    unlocked = true,
                    isSelected = isEquipped,
                    isCosmicForged = relic.rarity == Rarity.EPIC,
                    width = 60.dp,
                    height = 70.dp,
                    modifier = Modifier.align(Alignment.Center)
                )

                // Dark circular quantity badge at top-left vertex of hexagon
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0D14))
                        .border(1.dp, Color(0xFF7B879C), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$count",
                        style = tabularStatStyle(10.5.sp, Color(0xFFF1F5F9))
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = relic.name.uppercase(),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (isEquipped) HextechGoldBright else Color(0xFFF3F6FA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isEquipped) {
                        val slotBadgeText = "Ô ${equippedSlotIndices.joinToString(", ") { "${it + 1}" }}"
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = Color(0x33D4AF37),
                            border = BorderStroke(0.8.dp, AccentGold)
                        ) {
                            Text(
                                text = slotBadgeText,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = HextechGoldBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = relic.rarity.displayName.uppercase(),
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = relicRarityAccentColor(relic.rarity)
                )

                Text(
                    text = buildRelicDescriptionAnnotatedString(relic.description),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    color = Color(0xFFC7D0DD)
                )
            }
        }

        HorizontalDivider(
            thickness = 0.8.dp,
            color = Color(0xFF252B39),
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun RelicThinVerticalScrollbar(
    listState: LazyListState,
    totalItems: Int,
    modifier: Modifier = Modifier
) {
    val thumbMetrics by remember(listState, totalItems) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleCount = layoutInfo.visibleItemsInfo.size
            if (totalItems <= 0 || visibleCount <= 0 || visibleCount >= totalItems) {
                null
            } else {
                val fractionVisible = (visibleCount.toFloat() / totalItems.toFloat()).coerceIn(0.08f, 1f)
                val firstIdx = listState.firstVisibleItemIndex.toFloat()
                val progress = (firstIdx / (totalItems - visibleCount).coerceAtLeast(1)).coerceIn(0f, 1f)
                fractionVisible to progress
            }
        }
    }

    val metrics = thumbMetrics ?: return
    BoxWithConstraints(
        modifier = modifier
            .width(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF0E1118))
    ) {
        val thumbHeight = maxHeight * metrics.first
        val travelSpace = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
        val topOffset = travelSpace * metrics.second
        Box(
            modifier = Modifier
                .offset(y = topOffset)
                .fillMaxWidth()
                .height(thumbHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF8C96A8))
        )
    }
}

fun relicArtworkRes(relicId: String): Int? = when (relicId) {
    "R0191" -> R.drawable.relic_song_trao_bong_toi
    "R0190" -> R.drawable.relic_dinner_invitation
    "R0159" -> R.drawable.relic_sentinels_plate
    "R0060" -> R.drawable.relic_disciple_of_shadows
    "R0037" -> R.drawable.relic_anh_hung_ca
    "R0052" -> R.drawable.relic_bang_cau
    "R0017" -> R.drawable.relic_bao_to_luden
    "R0003" -> R.drawable.relic_bua_chien_caulfield
    "R0041" -> R.drawable.relic_chiec_la_greenglade
    "R0050" -> R.drawable.relic_cung_phong_linh
    "R0053" -> R.drawable.relic_dau_an_yeu_nu
    "R0169" -> R.drawable.relic_dau_an_mau
    "R0170" -> R.drawable.relic_day_suc_manh
    "R0001" -> R.drawable.relic_di_san_crownguard
    "R0040" -> R.drawable.relic_guom_truy_tung
    "R0011" -> R.drawable.relic_huy_hieu_ke_lua_dao
    "R0020" -> R.drawable.relic_ke_doi_pho_dai_tuong
    "R0031" -> R.drawable.relic_luoi_kiem_cuong_no
    "R0049" -> R.drawable.relic_mai_giap_hoa_hu_khong
    "R0045" -> R.drawable.relic_manh_sao_bien_doi
    "R0066" -> R.drawable.relic_may_sao_chep_hoa_ky
    "R0067" -> R.drawable.relic_nang_luong_thuy_trieu
    "R0068" -> R.drawable.relic_ngoc_sang_choi
    "R0043" -> R.drawable.relic_ngoc_tinh_tu
    "R0038" -> R.drawable.relic_nha_thong_thai_pha_thanh
    "R0022" -> R.drawable.relic_phao_mui_tau_dreadway
    "R0002" -> R.drawable.relic_quyen_truong_thien_than
    "R0019" -> R.drawable.relic_that_lung_cuong_binh
    "R0004" -> R.drawable.relic_thien_thach_bi_an
    "R0021" -> R.drawable.relic_thien_than_ho_menh
    else -> null
}

/**
 * Pointy-top Hexagonal Relic Frame matching LoR's layered metallic bezel + lower rarity gem trim + stylized vector emblem.
 */
@Composable
fun HexRelicArtFrame(
    relic: RelicTemplate?,
    rarity: Rarity,
    unlocked: Boolean,
    isSelected: Boolean,
    isCosmicForged: Boolean,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val customArtRes = if (unlocked && relic != null) relicArtworkRes(relic.id) else null

    val topFrameColors = when {
        !unlocked -> listOf(Color(0xFF475569), Color(0xFF2B3544))
        rarity == Rarity.EPIC || (relic == null && isCosmicForged) ->
            listOf(Color(0xFFBA68FF), Color(0xFF6D28D9))
        rarity == Rarity.RARE ->
            listOf(Color(0xFFF3C65D), Color(0xFF9E6E23))
        rarity == Rarity.LEGENDARY ->
            listOf(Color(0xFFFDE047), Color(0xFFD97706))
        else ->
            listOf(Color(0xFFCBD5E1), Color(0xFF64748B))
    }

    val bottomGemColor = when {
        !unlocked -> Color(0xFF22C55E).copy(alpha = 0.7f)
        rarity == Rarity.EPIC || (relic == null && isCosmicForged) -> Color(0xFFD8B4FE)
        rarity == Rarity.RARE -> Color(0xFF3B82F6)
        rarity == Rarity.LEGENDARY -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }

    Box(
        modifier = modifier.size(width = width, height = height),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun hexPoint(idx: Int, insetPx: Float = 0f): Offset {
                val cx = w * 0.5f
                val cy = h * 0.5f
                val rx = (w * 0.46f - insetPx).coerceAtLeast(1f)
                val ry = (h * 0.48f - insetPx).coerceAtLeast(1f)
                val angle = (-90.0 + idx * 60.0) * PI / 180.0
                return Offset(cx + (rx * cos(angle)).toFloat(), cy + (ry * sin(angle)).toFloat())
            }

            fun hexPath(insetPx: Float = 0f): Path = Path().apply {
                val p0 = hexPoint(0, insetPx)
                moveTo(p0.x, p0.y)
                for (i in 1..5) {
                    val p = hexPoint(i, insetPx)
                    lineTo(p.x, p.y)
                }
                close()
            }

            // Selection gold halo
            if (isSelected) {
                drawPath(
                    path = hexPath(0f),
                    color = HextechGoldBright.copy(alpha = 0.85f),
                    style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Miter)
                )
            }

            if (customArtRes == null) {
                // Outer dark metal shell
                drawPath(
                    path = hexPath(1.5.dp.toPx()),
                    color = Color(0xFF0A0D14)
                )

                // Main beveled metallic frame
                drawPath(
                    path = hexPath(3.dp.toPx()),
                    brush = Brush.verticalGradient(topFrameColors),
                    style = Stroke(width = 3.2.dp.toPx(), join = StrokeJoin.Miter)
                )

                // Lower two hexagon gem edges (LoR rarity indicator facets)
                val gemPath = Path().apply {
                    val pRightLow = hexPoint(2, 3.dp.toPx())
                    val pBottom = hexPoint(3, 3.dp.toPx())
                    val pLeftLow = hexPoint(4, 3.dp.toPx())
                    moveTo(pRightLow.x, pRightLow.y)
                    lineTo(pBottom.x, pBottom.y)
                    lineTo(pLeftLow.x, pLeftLow.y)
                }
                drawPath(
                    path = gemPath,
                    color = bottomGemColor,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Inner dark recessed backdrop
                val innerColor = if (relic != null && unlocked) {
                    relicThemeColor(relic).copy(alpha = 0.34f)
                } else {
                    Color(0xFF151C2B)
                }
                drawPath(
                    path = hexPath(5.5.dp.toPx()),
                    brush = Brush.radialGradient(
                        colors = listOf(innerColor, Color(0xFF0A0E17)),
                        center = Offset(w * 0.5f, h * 0.48f),
                        radius = w * 0.5f
                    )
                )

                // Inner hairline rim
                drawPath(
                    path = hexPath(5.5.dp.toPx()),
                    color = Color(0x55FFFFFF),
                    style = Stroke(width = 0.7.dp.toPx())
                )
            }
        }

        if (customArtRes != null && relic != null) {
            AsyncDrawableImage(
                resId = customArtRes,
                contentDescription = relic.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isSelected) 2.dp else 0.dp)
                    .testTag("relic_art_image_${relic.id}")
            )
        } else {
            // Inner art or state icon clipped cleanly inside the hexagon
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(7.dp)
                    .clip(PointyHexShape),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !unlocked -> {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Ô cổ vật bị khóa",
                            tint = Color(0xFFD5DCE6),
                            modifier = Modifier.size((width.value * 0.38f).dp)
                        )
                    }

                    relic != null -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRelicArtwork(relic = relic)
                        }
                    }

                    else -> {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Ô cổ vật trống",
                            tint = if (isSelected) HextechGoldBright else Color(0xFF94A3B8),
                            modifier = Modifier.size((width.value * 0.36f).dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class RelicArtMotif {
    COSMIC_ORB,
    BLADE,
    SHIELD,
    BLOOD_SIGIL,
    ARCANE_TOME,
    CROWN,
    GAUNTLET
}

private fun classifyRelicMotif(relic: RelicTemplate): RelicArtMotif {
    val combined = "${relic.name} ${relic.description}".lowercase()
    return when {
        "cosmic" in combined || "star" in combined || "celestial" in combined || "băng cầu" in combined -> RelicArtMotif.COSMIC_ORB
        "blood" in combined || "máu" in combined || "drain" in combined || "death" in combined || "nightfall" in combined || "gloom" in combined -> RelicArtMotif.BLOOD_SIGIL
        "shield" in combined || "tough" in combined || "armor" in combined || "plating" in combined || "nexus" in combined || "heal" in combined || "regen" in combined -> RelicArtMotif.SHIELD
        "tome" in combined || "spell" in combined || "phép" in combined || "mana" in combined || "luden" in combined || "tempest" in combined || "arcane" in combined || "anh hùng ca" in combined -> RelicArtMotif.ARCANE_TOME
        "gauntlet" in combined || "crusher" in combined || "hammer" in combined || "warhammer" in combined || "búa" in combined -> RelicArtMotif.GAUNTLET
        "crown" in combined || "gold" in combined || "rally" in combined || "king" in combined || "gambit" in combined -> RelicArtMotif.CROWN
        else -> RelicArtMotif.BLADE
    }
}

private fun relicThemeColor(relic: RelicTemplate): Color = when (classifyRelicMotif(relic)) {
    RelicArtMotif.COSMIC_ORB -> Color(0xFF9333EA)
    RelicArtMotif.BLOOD_SIGIL -> Color(0xFFDC2626)
    RelicArtMotif.SHIELD -> Color(0xFF0EA5E9)
    RelicArtMotif.ARCANE_TOME -> Color(0xFF6366F1)
    RelicArtMotif.GAUNTLET -> Color(0xFFD97706)
    RelicArtMotif.CROWN -> Color(0xFFEAB308)
    RelicArtMotif.BLADE -> Color(0xFF38BDF8)
}

private fun DrawScope.drawRelicArtwork(relic: RelicTemplate) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val hash = abs(relic.id.hashCode())
    val accent = relicRarityAccentColor(relic.rarity)
    val motif = classifyRelicMotif(relic)

    // Subtle atmospheric radial aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(relicThemeColor(relic).copy(alpha = 0.52f), Color.Transparent),
            center = Offset(cx, cy),
            radius = w * 0.56f
        ),
        radius = w * 0.56f,
        center = Offset(cx, cy)
    )

    when (motif) {
        RelicArtMotif.COSMIC_ORB -> {
            // Crescent cosmic ring + bright singularity core (reminiscent of Cosmic Blessing)
            drawCircle(
                color = Color(0xFF090414),
                radius = w * 0.16f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFE879F9),
                radius = w * 0.18f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2.dp.toPx())
            )
            drawArc(
                color = Color(0xFFFDE047),
                startAngle = -35f + (hash % 40),
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.30f, cy - h * 0.24f),
                size = Size(w * 0.60f, h * 0.48f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(cx - w * 0.28f, cy - h * 0.18f),
                end = Offset(cx + w * 0.28f, cy + h * 0.18f),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        RelicArtMotif.BLOOD_SIGIL -> {
            // Crimson rune diamond + jagged sigil lines
            val sigil = Path().apply {
                moveTo(cx, h * 0.16f)
                lineTo(w * 0.78f, cy)
                lineTo(cx, h * 0.84f)
                lineTo(w * 0.22f, cy)
                close()
            }
            drawPath(
                path = sigil,
                brush = Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFF7F1D1D)))
            )
            drawPath(
                path = sigil,
                color = Color(0xFFFCA5A5),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawLine(
                color = Color(0xFFFEF2F2),
                start = Offset(cx - w * 0.16f, cy - h * 0.10f),
                end = Offset(cx + w * 0.16f, cy + h * 0.12f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFEF2F2),
                start = Offset(cx + w * 0.14f, cy - h * 0.14f),
                end = Offset(cx - w * 0.12f, cy + h * 0.14f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        RelicArtMotif.SHIELD -> {
            val shield = Path().apply {
                moveTo(cx, h * 0.17f)
                lineTo(w * 0.78f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.62f)
                lineTo(cx, h * 0.85f)
                lineTo(w * 0.28f, h * 0.62f)
                lineTo(w * 0.22f, h * 0.28f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A)))
            )
            drawPath(
                path = shield,
                color = Color(0xFFE5C158),
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )
            drawCircle(
                color = accent,
                radius = w * 0.10f,
                center = Offset(cx, cy)
            )
        }

        RelicArtMotif.ARCANE_TOME -> {
            // Arcane orb + radiating spell rays
            for (i in 0..5) {
                val angle = (i * 60.0 + (hash % 30)) * PI / 180.0
                drawLine(
                    color = accent.copy(alpha = 0.8f),
                    start = Offset(cx + (w * 0.14f * cos(angle)).toFloat(), cy + (h * 0.14f * sin(angle)).toFloat()),
                    end = Offset(cx + (w * 0.34f * cos(angle)).toFloat(), cy + (h * 0.34f * sin(angle)).toFloat()),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, accent, Color(0xFF1E1B4B))),
                radius = w * 0.20f,
                center = Offset(cx, cy)
            )
        }

        RelicArtMotif.GAUNTLET -> {
            // Heavy armored crest / hammer head
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE5C158), Color(0xFF78350F))),
                topLeft = Offset(w * 0.24f, h * 0.22f),
                size = Size(w * 0.52f, h * 0.30f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRect(
                color = Color(0xFF94A3B8),
                topLeft = Offset(cx - w * 0.07f, h * 0.50f),
                size = Size(w * 0.14f, h * 0.32f)
            )
            drawCircle(
                color = accent,
                radius = w * 0.08f,
                center = Offset(cx, h * 0.37f)
            )
        }

        RelicArtMotif.CROWN -> {
            // Golden crown silhouette + gleaming center gem
            val crown = Path().apply {
                moveTo(w * 0.20f, h * 0.68f)
                lineTo(w * 0.16f, h * 0.32f)
                lineTo(w * 0.36f, h * 0.48f)
                lineTo(cx, h * 0.22f)
                lineTo(w * 0.64f, h * 0.48f)
                lineTo(w * 0.84f, h * 0.32f)
                lineTo(w * 0.80f, h * 0.68f)
                close()
            }
            drawPath(
                path = crown,
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFB45309)))
            )
            drawPath(
                path = crown,
                color = Color(0xFFFFFBEB),
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
            )
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = w * 0.07f,
                center = Offset(cx, h * 0.56f)
            )
        }

        RelicArtMotif.BLADE -> {
            // Crossed or angled blade + golden hilt
            val blade = Path().apply {
                moveTo(w * 0.72f, h * 0.16f)
                lineTo(w * 0.78f, h * 0.26f)
                lineTo(w * 0.38f, h * 0.68f)
                lineTo(w * 0.28f, h * 0.58f)
                close()
            }
            drawPath(
                path = blade,
                brush = Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8)))
            )
            drawLine(
                color = Color(0xFFE5C158),
                start = Offset(w * 0.22f, h * 0.50f),
                end = Offset(w * 0.46f, h * 0.74f),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFB45309),
                start = Offset(w * 0.32f, h * 0.64f),
                end = Offset(w * 0.20f, h * 0.78f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private val RELIC_HIGHLIGHT_REGEX = Regex(
    pattern = "\\b(Overwhelm|Challenger|Quick Attack|SpellShield|Spellshield|Regeneration|Tough|Elusive|Fearsome|Lifesteal|Impact|Spirit|Augment|Fated|Evolve|Sharpsight|Scout|Brash|Deathless|Rally|Frostbite|Stun|Plunder|Nightfall|Daybreak|Invoke|Manifest|Fleeting|Ephemeral|Titanic|Empowered|Gloom|Barrier|Power|Play|Game Start|Round Start|Round End|Attack|Support|Strike|Nexus Strike|Last Breath|Quest|Reward|Crimson|Huyết Thuật|Áp Đảo|Thách Đấu|Tấn Công Nhanh|Khiên Phép|Hồi Phục|Kiên Cường|Huyền Ảo|Ác Mộng|Hút Máu|Tác Động|Tiến Công|Đóng Băng|Choáng|Cướp Bóc|Nhiệm vụ|Phần thưởng)\\b|\\+\\d+\\|\\+\\d+",
    options = setOf(RegexOption.IGNORE_CASE)
)

fun buildRelicDescriptionAnnotatedString(description: String): AnnotatedString {
    return buildAnnotatedString {
        append(description)
        RELIC_HIGHLIGHT_REGEX.findAll(description).forEach { match ->
            val token = match.value
            val color = when {
                token.startsWith("+") -> Color(0xFFF8FAFC)
                token.equals("Quest", true) || token.equals("Reward", true) ||
                    token.equals("Power", true) || token.equals("Play", true) ||
                    token.equals("Nhiệm vụ", true) || token.equals("Phần thưởng", true) -> Color(0xFFE2E8F0)
                token.equals("SpellShield", true) || token.equals("Khiên Phép", true) ||
                    token.equals("Frostbite", true) || token.equals("Fleeting", true) -> Color(0xFF60A5FA)
                else -> Color(0xFFF5C451)
            }
            addStyle(
                style = SpanStyle(
                    color = color,
                    fontWeight = FontWeight.SemiBold
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
    }
}

@Composable
private fun StarterDeckPreviewDialog(
    champion: ChampionTemplate,
    championLevel: Int = 1,
    unlockedConstellationNodes: List<String> = emptyList(),
    onDismiss: () -> Unit
) {
    val effectiveDeck = remember(champion.id, champion.baseDeck, championLevel, unlockedConstellationNodes) {
        CardCatalog.applyLevelDeckItems(champion.id, champion.baseDeck, championLevel, unlockedConstellationNodes)
    }
    val totalCards = remember(effectiveDeck) { effectiveDeck.sumOf { it.copies } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BỘ BÀI ${champion.name.uppercase()}",
                    style = fantasyHeadingStyle(15.sp, HextechGoldBright)
                )
                Text(
                    text = "$totalCards LÁ",
                    style = tabularStatStyle(12.sp, MutedSilver)
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(effectiveDeck, key = { it.cardId }) { entry ->
                    val card: CardTemplate = CardCatalog.getCard(entry.cardId)
                    val attachedItems: List<ItemTemplate> = entry.attachedItemIds.mapNotNull { CardCatalog.findItemOrNull(it) }
                    val baseCost = if (attachedItems.any { it.overrideCostToOne }) 1 else card.cost
                    val effectiveCost = maxOf(0, baseCost - attachedItems.sumOf { it.costReduction })

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF101725),
                        border = BorderStroke(
                            width = 0.9.dp,
                            color = if (card.isChampion) AccentGold else Color(0xFF2D3748)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D4ED8))
                                    .border(1.dp, Color(0xFF93C5FD), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$effectiveCost",
                                    style = tabularStatStyle(11.sp, ParchmentWhite)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.name,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = if (card.isChampion) HextechGoldBright else ParchmentWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (card.description.isNotBlank()) {
                                    Text(
                                        text = card.description,
                                        style = interBodyStyle(10.5.sp, MutedSilver),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "x${entry.copies}",
                                style = tabularStatStyle(11.sp, HextechGoldBright)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", color = HextechGoldBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}
