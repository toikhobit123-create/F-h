package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsKabaddi
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upgrade
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.ChampionLoadout
import com.example.model.ChampionTemplate
import com.example.model.LegendProfile
import com.example.model.Region
import com.example.model.RunState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.ChampionAvatarBadge
import com.example.ui.components.KeywordGlossaryDialog
import com.example.ui.components.LorBrassButton
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.LorSecondaryMetalButton
import com.example.ui.components.championPortraitRes
import com.example.ui.components.regionAccentColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.HextechGoldBright
import com.example.ui.theme.PlusJakartaSansFamily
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

private enum class ChampionSortMode(val label: String) {
    UPGRADABLE("KHẢ NĂNG NÂNG CẤP"),
    STAR_LEVEL("CẤP SAO"),
    CHAMPION_LEVEL("CẤP ĐỘ"),
    NAME("TÊN A-Z"),
    REGION("KHU VỰC")
}

private enum class ChampionUnlockFilter(val label: String) {
    ALL("Tất cả"),
    UNLOCKED("Đã mở khóa"),
    UPGRADABLE("Có thể nâng cấp"),
    LOCKED("Chưa mở khóa")
}

private val FULL_FRAME_CHAMPS = setOf(
    "champ_tryndamere",
    "champ_tahm_kench",
    "champ_lux",
    "champ_lissandra",
    "champ_vladimir",
    "champ_zed",
    "champ_xin_zhao",
    "champ_reksai",
    "champ_mordekaiser",
    "champ_baron_nashor"
)

private val HexagonLevelShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w * 0.96f, h * 0.24f)
    lineTo(w * 0.96f, h * 0.76f)
    lineTo(w * 0.5f, h)
    lineTo(w * 0.04f, h * 0.76f)
    lineTo(w * 0.04f, h * 0.24f)
    close()
}

private fun canUpgradeOrUnlockChampion(
    champ: ChampionTemplate,
    loadout: ChampionLoadout?,
    legendProfile: LegendProfile
): Boolean {
    val totalFrags = (loadout?.fragments ?: 0) + legendProfile.wildFragments
    if (loadout == null || !loadout.isUnlocked) {
        return totalFrags >= champ.unlockFragmentCost
    }
    val nextStar = champ.nextStarPower(loadout.starLevel)
    if (nextStar != null &&
        totalFrags >= nextStar.fragmentCost &&
        legendProfile.starCrystals >= nextStar.starCrystalCost &&
        legendProfile.novaCrystals >= nextStar.novaCrystalCost
    ) {
        return true
    }
    return champ.constellationNodes.any { node ->
        !loadout.unlockedConstellationNodes.contains(node.id) &&
            totalFrags >= node.fragmentCost &&
            legendProfile.gemstones >= node.gemstoneCost
    }
}

@Composable
fun HomeHubScreen(
    selectedChampionId: String,
    legendProfile: LegendProfile,
    championLoadouts: Map<String, ChampionLoadout>,
    savedRun: RunState?,
    onSelectChampion: (String) -> Unit,
    onUnlockChampion: (String) -> Unit,
    onOpenChampionDetail: (String) -> Unit,
    onOpenAdventures: () -> Unit,
    onQuickBattle: () -> Unit = {},
    onResumeRun: () -> Unit,
    onAbandonRun: () -> Unit,
    onGrantUnlimitedTestResources: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showGlossary by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(ChampionSortMode.UPGRADABLE) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var unlockFilter by remember { mutableStateOf(ChampionUnlockFilter.ALL) }
    var selectedRegionFilter by remember { mutableStateOf<Region?>(null) }

    val allChampions = CardCatalog.champions
    val selectedChamp = CardCatalog.findChampionOrNull(selectedChampionId)
        ?: allChampions.firstOrNull()
        ?: return
    val selectedLoadout = championLoadouts[selectedChamp.id]
    val selectedAccent = regionAccentColor(selectedChamp.region)
    val selectedPortrait = championPortraitRes(selectedChamp.id)

    val unlockedCount = remember(allChampions, championLoadouts) {
        allChampions.count { championLoadouts[it.id]?.isUnlocked == true }
    }
    val totalStars = remember(allChampions, championLoadouts) {
        allChampions.sumOf { champ ->
            val l = championLoadouts[champ.id]
            if (l?.isUnlocked == true) l.starLevel else 0
        }
    }
    val maxStars = allChampions.size * 6
    val totalLevels = remember(allChampions, championLoadouts) {
        allChampions.sumOf { champ ->
            val l = championLoadouts[champ.id]
            if (l?.isUnlocked == true) l.championLevel else 0
        }
    }
    val maxLevels = allChampions.size * 30
    val availableRegions = remember(allChampions) {
        allChampions.map { it.region }.distinct()
    }

    val displayedChampions by remember(
        allChampions,
        championLoadouts,
        legendProfile,
        searchQuery,
        sortMode,
        unlockFilter,
        selectedRegionFilter
    ) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            val filtered = allChampions.filter { champ ->
                val loadout = championLoadouts[champ.id]
                val isUnlocked = loadout?.isUnlocked == true
                val matchesQuery = query.isEmpty() ||
                    champ.name.lowercase().contains(query) ||
                    champ.title.lowercase().contains(query) ||
                    champ.region.displayName.lowercase().contains(query)
                val matchesUnlock = when (unlockFilter) {
                    ChampionUnlockFilter.ALL -> true
                    ChampionUnlockFilter.UNLOCKED -> isUnlocked
                    ChampionUnlockFilter.UPGRADABLE -> canUpgradeOrUnlockChampion(champ, loadout, legendProfile)
                    ChampionUnlockFilter.LOCKED -> !isUnlocked
                }
                val matchesRegion = selectedRegionFilter == null || champ.region == selectedRegionFilter
                matchesQuery && matchesUnlock && matchesRegion
            }

            when (sortMode) {
                ChampionSortMode.UPGRADABLE -> filtered.sortedWith(
                    compareByDescending<ChampionTemplate> {
                        val l = championLoadouts[it.id]
                        l?.isUnlocked == true && canUpgradeOrUnlockChampion(it, l, legendProfile)
                    }.thenByDescending {
                        val l = championLoadouts[it.id]
                        (l == null || !l.isUnlocked) && canUpgradeOrUnlockChampion(it, l, legendProfile)
                    }.thenByDescending {
                        championLoadouts[it.id]?.isUnlocked == true
                    }.thenByDescending {
                        championLoadouts[it.id]?.starLevel ?: 0
                    }.thenByDescending {
                        championLoadouts[it.id]?.championLevel ?: 0
                    }.thenBy { it.name }
                )
                ChampionSortMode.STAR_LEVEL -> filtered.sortedWith(
                    compareByDescending<ChampionTemplate> { championLoadouts[it.id]?.isUnlocked == true }
                        .thenByDescending { championLoadouts[it.id]?.starLevel ?: 0 }
                        .thenByDescending { championLoadouts[it.id]?.championLevel ?: 0 }
                        .thenBy { it.name }
                )
                ChampionSortMode.CHAMPION_LEVEL -> filtered.sortedWith(
                    compareByDescending<ChampionTemplate> { championLoadouts[it.id]?.isUnlocked == true }
                        .thenByDescending { championLoadouts[it.id]?.championLevel ?: 0 }
                        .thenByDescending { championLoadouts[it.id]?.starLevel ?: 0 }
                        .thenBy { it.name }
                )
                ChampionSortMode.NAME -> filtered.sortedBy { it.name }
                ChampionSortMode.REGION -> filtered.sortedWith(
                    compareBy<ChampionTemplate> { it.region.displayName }.thenBy { it.name }
                )
            }
        }
    }

    val gridState = rememberLazyGridState()

    LorScreenBackdrop(
        modifier = modifier,
        accentGlow = selectedAccent
    ) {
        if (selectedPortrait != null) {
            AsyncDrawableImage(
                resId = selectedPortrait,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                alpha = 0.14f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xE60B0F17),
                                Color(0xCC0D121B),
                                Color(0xF7080B10)
                            )
                        )
                    )
            )
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 600.dp
            val columns = when {
                isWide -> 4
                maxWidth >= 360.dp -> 3
                else -> 2
            }
            val rosterMaxWidth = if (isWide) 650.dp else 600.dp

            Column(
                modifier = Modifier
                    .widthIn(max = 1080.dp)
                    .fillMaxSize()
            ) {
                // 1. Header Bar: "ĐỘI HÌNH ANH HÙNG" + 4 Roster Counters + Utility Pills
                RosterTopHeaderBar(
                    isWide = isWide,
                    unlockedCount = unlockedCount,
                    totalChampions = allChampions.size,
                    totalStars = totalStars,
                    maxStars = maxStars,
                    totalLevels = totalLevels,
                    maxLevels = maxLevels,
                    wildFragments = legendProfile.wildFragments,
                    onGrantUnlimitedTestResources = onGrantUnlimitedTestResources,
                    onOpenGlossary = { showGlossary = true }
                )

                // Centered LoR Roster Workspace (Search/Sort/Filter + 4-column Compact Grid)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = rosterMaxWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                ) {
                    // 2. Search + Sort Dropdown + Filter Toggle Toolbar
                    RosterToolbarRow(
                        isWide = isWide,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        sortMode = sortMode,
                        sortMenuExpanded = sortMenuExpanded,
                        onOpenSortMenu = { sortMenuExpanded = true },
                        onDismissSortMenu = { sortMenuExpanded = false },
                        onSelectSortMode = {
                            sortMode = it
                            sortMenuExpanded = false
                        },
                        filterActive = unlockFilter != ChampionUnlockFilter.ALL || selectedRegionFilter != null,
                        onToggleFilterStrip = { showFilterStrip = !showFilterStrip }
                    )

                    // Optional inline filter chips row
                    AnimatedVisibility(visible = showFilterStrip) {
                        RosterFilterChipsStrip(
                            unlockFilter = unlockFilter,
                            onSelectUnlockFilter = { unlockFilter = it },
                            availableRegions = availableRegions,
                            selectedRegionFilter = selectedRegionFilter,
                            onSelectRegionFilter = { selectedRegionFilter = it }
                        )
                    }

                    // 3. Optional Active Saved Run Strip
                    if (savedRun != null) {
                        CompactSavedRunStrip(
                            savedRun = savedRun,
                            onResumeRun = onResumeRun,
                            onAbandonRun = onAbandonRun,
                            modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs)
                        )
                    }

                    // 4. Champion Grid + Custom Gold Scrollbar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (displayedChampions.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(GameSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Không tìm thấy anh hùng phù hợp",
                                    style = titleHeadingStyle(15.sp, AccentGold)
                                )
                                Spacer(modifier = Modifier.height(GameSpacing.xs))
                                Text(
                                    text = "Thử từ khóa khác hoặc đặt lại bộ lọc tìm kiếm.",
                                    style = uiBodyStyle(12.sp, TextSecondary)
                                )
                                Spacer(modifier = Modifier.height(GameSpacing.md))
                                LorSecondaryMetalButton(
                                    text = "Xóa bộ lọc",
                                    onClick = {
                                        searchQuery = ""
                                        unlockFilter = ChampionUnlockFilter.ALL
                                        selectedRegionFilter = null
                                    },
                                    modifier = Modifier.width(140.dp)
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                state = gridState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 10.dp)
                                    .testTag("champion_roster_grid"),
                                contentPadding = PaddingValues(
                                    start = GameSpacing.md,
                                    end = GameSpacing.sm,
                                    top = GameSpacing.xs,
                                    bottom = GameSpacing.sm
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(displayedChampions, key = { it.id }) { champ ->
                                    val loadout = championLoadouts[champ.id]
                                    val isSelected = champ.id == selectedChampionId
                                    val canUpgrade = canUpgradeOrUnlockChampion(champ, loadout, legendProfile)
                                    ChampionRosterTile(
                                        champion = champ,
                                        loadout = loadout,
                                        isSelected = isSelected,
                                        canUpgrade = canUpgrade,
                                        onClick = { onSelectChampion(champ.id) }
                                    )
                                }
                            }

                            GridVerticalScrollbar(
                                gridState = gridState,
                                totalItems = displayedChampions.size,
                                columns = columns,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = GameSpacing.sm, horizontal = 4.dp)
                            )
                        }
                    }
                }

                // 5. Compact Bottom Action Bar for Selected Champion
                SelectedChampionActionBar(
                    isWide = isWide,
                    champion = selectedChamp,
                    loadout = selectedLoadout,
                    onOpenChampionDetail = { onOpenChampionDetail(selectedChamp.id) },
                    onOpenAdventures = onOpenAdventures,
                    onQuickBattle = onQuickBattle,
                    onUnlockChampion = { onUnlockChampion(selectedChamp.id) }
                )
            }
        }
    }

    if (showGlossary) {
        KeywordGlossaryDialog(onDismiss = { showGlossary = false })
    }
}

@Composable
private fun RosterTopHeaderBar(
    isWide: Boolean,
    unlockedCount: Int,
    totalChampions: Int,
    totalStars: Int,
    maxStars: Int,
    totalLevels: Int,
    maxLevels: Int,
    wildFragments: Int,
    onGrantUnlimitedTestResources: () -> Unit,
    onOpenGlossary: () -> Unit
) {
    val countersRow: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 14.dp else 10.dp)
        ) {
            RosterCounterStat(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.SportsKabaddi,
                        contentDescription = "Số tướng",
                        tint = TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                },
                value = "$unlockedCount",
                total = "/$totalChampions"
            )
            RosterCounterStat(
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Tổng số sao",
                        tint = Color(0xFFFF7A45),
                        modifier = Modifier.size(15.dp)
                    )
                },
                value = "$totalStars",
                total = "/$maxStars"
            )
            RosterCounterStat(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Tổng cấp độ",
                        tint = Color(0xFF93A3B8),
                        modifier = Modifier.size(15.dp)
                    )
                },
                value = "$totalLevels",
                total = "/$maxLevels"
            )
            RosterCounterStat(
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Mảnh vạn năng",
                        tint = AccentIce,
                        modifier = Modifier.size(15.dp)
                    )
                },
                value = "$wildFragments",
                total = ""
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = "ĐỘI HÌNH ANH HÙNG",
                    style = titleHeadingStyle(if (isWide) 18.sp else 15.sp, HextechGoldBright),
                    maxLines = 1
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                if (isWide) {
                    countersRow()
                }
                CompactUtilityPill(
                    label = "∞",
                    tint = SemanticHeal,
                    testTag = "grant_unlimited_resources_button",
                    onClick = onGrantUnlimitedTestResources
                )
                CompactUtilityPill(
                    icon = Icons.Outlined.AutoStories,
                    contentDescription = "Sổ tay từ khóa",
                    tint = AccentIce,
                    testTag = "open_glossary_button",
                    onClick = onOpenGlossary
                )
            }
        }
        if (!isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                countersRow()
            }
        }
    }
}

@Composable
private fun RosterCounterStat(
    icon: @Composable () -> Unit,
    value: String,
    total: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icon()
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = statNumericStyle(13.5.sp, TextPrimary)
            )
            if (total.isNotEmpty()) {
                Text(
                    text = total,
                    style = statNumericStyle(10.5.sp, TextSecondary, FontWeight.Medium)
                )
            }
        }
    }
}

@Composable
private fun RosterToolbarRow(
    isWide: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortMode: ChampionSortMode,
    sortMenuExpanded: Boolean,
    onOpenSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSelectSortMode: (ChampionSortMode) -> Unit,
    filterActive: Boolean,
    onToggleFilterStrip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
    ) {
        // Search Input matching LoR dark gold-bordered search field
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(38.dp),
            shape = RoundedCornerShape(4.dp),
            color = Color(0xCC0A0F18),
            border = BorderStroke(1.dp, BorderGoldMuted)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = GameSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Tìm kiếm",
                            style = uiBodyStyle(12.5.sp, TextSecondary)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextPrimary
                        ),
                        cursorBrush = SolidColor(AccentGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("roster_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Xóa tìm kiếm",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = "Tìm kiếm",
                    tint = TextSecondary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Sort Dropdown
        Box {
            Surface(
                modifier = Modifier
                    .widthIn(min = if (isWide) 195.dp else 138.dp, max = 230.dp)
                    .height(38.dp)
                    .testTag("roster_sort_dropdown")
                    .clickable(onClick = onOpenSortMenu),
                shape = RoundedCornerShape(4.dp),
                color = Color(0xDD152032),
                border = BorderStroke(1.dp, Color(0xFF3E4C63))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = GameSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sortMode.label,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Sắp xếp",
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = onDismissSortMenu,
                containerColor = SurfaceElevated
            ) {
                ChampionSortMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = mode.label,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = if (mode == sortMode) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (mode == sortMode) HextechGoldBright else TextPrimary
                            )
                        },
                        onClick = { onSelectSortMode(mode) }
                    )
                }
            }
        }

        // Filter Sliders Button
        Surface(
            modifier = Modifier
                .size(38.dp)
                .testTag("roster_filter_button")
                .clickable(onClick = onToggleFilterStrip),
            shape = RoundedCornerShape(4.dp),
            color = if (filterActive) Color(0xFF1F2D42) else Color(0xDD152032),
            border = BorderStroke(1.dp, if (filterActive) AccentGold else Color(0xFF3E4C63))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Bộ lọc",
                    tint = if (filterActive) HextechGoldBright else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RosterFilterChipsStrip(
    unlockFilter: ChampionUnlockFilter,
    onSelectUnlockFilter: (ChampionUnlockFilter) -> Unit,
    availableRegions: List<Region>,
    selectedRegionFilter: Region?,
    onSelectRegionFilter: (Region?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChampionUnlockFilter.entries.forEach { filter ->
            val active = unlockFilter == filter
            FilterPill(
                label = filter.label,
                selected = active,
                accentColor = AccentGold,
                onClick = { onSelectUnlockFilter(filter) }
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(BorderSubtle)
        )
        FilterPill(
            label = "Mọi khu vực",
            selected = selectedRegionFilter == null,
            accentColor = AccentIce,
            onClick = { onSelectRegionFilter(null) }
        )
        availableRegions.forEach { region ->
            FilterPill(
                label = region.displayName,
                selected = selectedRegionFilter == region,
                accentColor = regionAccentColor(region),
                onClick = {
                    onSelectRegionFilter(if (selectedRegionFilter == region) null else region)
                }
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(30.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(GameRadius.badge),
        color = if (selected) accentColor.copy(alpha = 0.18f) else SurfaceBase,
        border = BorderStroke(1.dp, if (selected) accentColor else BorderSubtle)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = GameSpacing.sm),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.sp,
                color = if (selected) accentColor else TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChampionRosterTile(
    champion: ChampionTemplate,
    loadout: ChampionLoadout?,
    isSelected: Boolean,
    canUpgrade: Boolean,
    onClick: () -> Unit
) {
    val portraitRes = championPortraitRes(champion.id)
    val isUnlocked = loadout?.isUnlocked == true
    val starLevel = if (isUnlocked) loadout?.starLevel ?: 1 else 0
    val championLevel = if (isUnlocked) loadout?.championLevel ?: 1 else 1
    val isFullFrame = champion.id in FULL_FRAME_CHAMPS
    val regionColor = regionAccentColor(champion.region)

    val borderColor = when {
        isSelected -> HextechGoldBright
        canUpgrade -> AccentGold.copy(alpha = 0.85f)
        isUnlocked -> BorderGoldMuted
        else -> BorderSubtle
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.48f)
            .testTag("roster_champ_${champion.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        color = BgDeep,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            // 1. Champion Splash Artwork
            if (portraitRes != null) {
                AsyncDrawableImage(
                    resId = portraitRes,
                    contentDescription = champion.name,
                    contentScale = ContentScale.Crop,
                    alignment = if (isFullFrame) BiasAlignment(0f, -0.58f) else Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (isUnlocked) 1f else 0.45f)
                        .then(
                            if (isFullFrame) {
                                Modifier.graphicsLayer {
                                    scaleX = 1.24f
                                    scaleY = 1.24f
                                    transformOrigin = TransformOrigin(0.54f, 0.28f)
                                }
                            } else {
                                Modifier
                            }
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(regionColor.copy(alpha = 0.25f), BgDeep)
                            )
                        )
                )
            }

            // 2. Bottom gradient scrim so Cinzel name, level hex, stars, and crest pop cleanly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.38f to Color(0x2806090F),
                            0.72f to Color(0xCC070B12),
                            1.0f to Color(0xF505080E)
                        )
                    )
            )

            // 3. Top-right status pill (Locked cost OR Upgradable indicator)
            if (!isUnlocked) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xDD0B1018),
                    border = BorderStroke(
                        1.dp,
                        if (canUpgrade) SemanticHeal else SemanticDanger.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Chưa mở khóa",
                            tint = if (canUpgrade) SemanticHeal else SemanticDanger,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${champion.unlockFragmentCost}",
                            style = statNumericStyle(
                                10.sp,
                                if (canUpgrade) SemanticHeal else TextPrimary
                            )
                        )
                    }
                }
            } else if (canUpgrade) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xCC0A1914),
                    border = BorderStroke(1.dp, SemanticHeal.copy(alpha = 0.85f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Upgrade,
                        contentDescription = "Có thể nâng cấp",
                        tint = SemanticHeal,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(13.dp)
                    )
                }
            }

            // 4. Bottom-left: Champion Name + Hexagon Level Badge + 6 Stars Row
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, end = 26.dp, bottom = 5.dp),
                verticalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                Text(
                    text = champion.name.uppercase(),
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (isSelected) HextechGoldBright else Color(0xFFE7C778),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    letterSpacing = 0.25.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Hexagon Champion Level Badge
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 18.dp)
                            .clip(HexagonLevelShape)
                            .background(Color(0xEE0B1018))
                            .border(
                                width = 1.dp,
                                color = if (isUnlocked) Color(0xFF9FB2CC) else TextMuted,
                                shape = HexagonLevelShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUnlocked) {
                            Text(
                                text = "$championLevel",
                                style = statNumericStyle(8.5.sp, TextPrimary)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(8.dp)
                            )
                        }
                    }

                    // 6-Star Row
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (star in 1..6) {
                            val filled = star <= starLevel
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (filled) Color(0xFFFF7A45) else Color(0xFF495264),
                                modifier = Modifier.size(9.5.dp)
                            )
                        }
                    }
                }
            }

            // 5. Bottom-right: Region Crest Emblem
            RegionEmblemIcon(
                region = champion.region,
                size = 17.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp, bottom = 5.dp)
            )
        }
    }
}

@Composable
private fun RegionEmblemIcon(
    region: Region,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tint = when (region) {
        Region.FRELJORD -> Color(0xFF7DD3FC)
        Region.DEMACIA -> Color(0xFFF3E5AB)
        Region.BILGEWATER -> Color(0xFFD97736)
        Region.NOXUS -> Color(0xFFEF4444)
        Region.IONIA -> Color(0xFFF472B6)
        Region.PILTOVER_ZAUN -> Color(0xFFFBBF24)
        Region.SHADOW_ISLES -> Color(0xFF34D399)
        Region.TARGON -> Color(0xFFC084FC)
        Region.SHURIMA -> Color(0xFFF59E0B)
        Region.BANDLE_CITY -> Color(0xFF4ADE80)
        Region.RUNETERRA -> Color(0xFFE5C158)
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        when (region) {
            Region.FRELJORD -> {
                // Tri-shard Nordic ice crest
                val centerShard = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.64f, h * 0.42f)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.36f, h * 0.42f)
                    close()
                }
                val leftShard = Path().apply {
                    moveTo(w * 0.14f, h * 0.24f)
                    lineTo(w * 0.34f, h * 0.34f)
                    lineTo(w * 0.30f, h * 0.72f)
                    close()
                }
                val rightShard = Path().apply {
                    moveTo(w * 0.86f, h * 0.24f)
                    lineTo(w * 0.66f, h * 0.34f)
                    lineTo(w * 0.70f, h * 0.72f)
                    close()
                }
                drawPath(centerShard, color = tint)
                drawPath(leftShard, color = tint.copy(alpha = 0.85f))
                drawPath(rightShard, color = tint.copy(alpha = 0.85f))
            }
            Region.DEMACIA -> {
                // Winged sword emblem
                val sword = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.57f, h * 0.70f)
                    lineTo(cx, h * 0.92f)
                    lineTo(w * 0.43f, h * 0.70f)
                    close()
                }
                val leftWing = Path().apply {
                    moveTo(w * 0.12f, h * 0.22f)
                    lineTo(w * 0.42f, h * 0.48f)
                    lineTo(w * 0.38f, h * 0.74f)
                    lineTo(w * 0.18f, h * 0.56f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(w * 0.88f, h * 0.22f)
                    lineTo(w * 0.58f, h * 0.48f)
                    lineTo(w * 0.62f, h * 0.74f)
                    lineTo(w * 0.82f, h * 0.56f)
                    close()
                }
                drawPath(leftWing, color = tint.copy(alpha = 0.9f))
                drawPath(rightWing, color = tint.copy(alpha = 0.9f))
                drawPath(sword, color = tint)
            }
            Region.BILGEWATER -> {
                // Twin harpoon/serpent curve
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.10f),
                    end = Offset(cx, h * 0.90f),
                    strokeWidth = w * 0.12f
                )
                drawArc(
                    color = tint,
                    startAngle = 140f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.20f),
                    size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.56f),
                    style = Stroke(width = w * 0.12f)
                )
            }
            Region.NOXUS -> {
                // Twin iron battleaxe blades
                val axe = Path().apply {
                    moveTo(w * 0.16f, h * 0.18f)
                    lineTo(w * 0.44f, h * 0.34f)
                    lineTo(w * 0.44f, h * 0.72f)
                    lineTo(w * 0.16f, h * 0.84f)
                    lineTo(w * 0.26f, h * 0.50f)
                    close()
                }
                val axeRight = Path().apply {
                    moveTo(w * 0.84f, h * 0.18f)
                    lineTo(w * 0.56f, h * 0.34f)
                    lineTo(w * 0.56f, h * 0.72f)
                    lineTo(w * 0.84f, h * 0.84f)
                    lineTo(w * 0.74f, h * 0.50f)
                    close()
                }
                drawPath(axe, color = tint)
                drawPath(axeRight, color = tint)
                drawLine(
                    color = tint,
                    start = Offset(cx, h * 0.12f),
                    end = Offset(cx, h * 0.90f),
                    strokeWidth = w * 0.11f
                )
            }
            else -> {
                // Generic 4-point Runeterra diamond crest
                val crest = Path().apply {
                    moveTo(cx, h * 0.10f)
                    lineTo(w * 0.88f, cy)
                    lineTo(cx, h * 0.90f)
                    lineTo(w * 0.12f, cy)
                    close()
                }
                drawPath(crest, color = tint, style = Stroke(width = w * 0.11f))
                drawCircle(color = tint, radius = w * 0.16f, center = Offset(cx, cy))
            }
        }
    }
}

@Composable
private fun GridVerticalScrollbar(
    gridState: LazyGridState,
    totalItems: Int,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val totalRows = ((totalItems + columns - 1) / columns).coerceAtLeast(1)
    val firstVisibleRow by remember {
        derivedStateOf { gridState.firstVisibleItemIndex / columns }
    }
    val visibleRowCount by remember {
        derivedStateOf {
            val count = gridState.layoutInfo.visibleItemsInfo.size
            ((count + columns - 1) / columns).coerceAtLeast(1)
        }
    }

    if (totalRows > visibleRowCount) {
        val fraction = (visibleRowCount.toFloat() / totalRows.toFloat()).coerceIn(0.18f, 0.85f)
        val scrollProgress = (firstVisibleRow.toFloat() / (totalRows - visibleRowCount).coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)

        Box(
            modifier = modifier
                .width(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x33FFFFFF))
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val thumbHeight = maxHeight * fraction
                val availableTravel = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
                val offsetY = availableTravel * scrollProgress
                Box(
                    modifier = Modifier
                        .padding(top = offsetY)
                        .fillMaxWidth()
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFD1C59E))
                )
            }
        }
    }
}

@Composable
private fun CompactSavedRunStrip(
    savedRun: RunState,
    onResumeRun: () -> Unit,
    onAbandonRun: () -> Unit,
    modifier: Modifier = Modifier
) {
    val savedChampName = CardCatalog.findChampionOrNull(savedRun.championId)?.name ?: savedRun.championId
    val savedAdvName = AdventureCatalog.findAdventureOrNull(savedRun.adventureId)?.name ?: savedRun.adventureId

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GameRadius.control),
        color = SurfaceBase,
        border = BorderStroke(1.dp, AccentIce.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Đang chơi: $savedChampName • $savedAdvName",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = AccentIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Máu ${savedRun.currentNexusHp}/${savedRun.maxNexusHp} • ${savedRun.gold} Vàng • ${savedRun.battlesWon} Thắng",
                    style = statNumericStyle(10.5.sp, TextSecondary),
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("abandon_saved_run_button")
                    .clickable(onClick = onAbandonRun)
                    .padding(horizontal = GameSpacing.sm),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Bỏ",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = SemanticDanger
                )
            }
            LorBrassButton(
                text = "Tiếp tục",
                onClick = onResumeRun,
                isCyanVariant = true,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .height(36.dp)
                    .testTag("resume_run_button"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "Tiếp tục",
                        tint = BgDeep,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun SelectedChampionActionBar(
    isWide: Boolean,
    champion: ChampionTemplate,
    loadout: ChampionLoadout?,
    onOpenChampionDetail: () -> Unit,
    onOpenAdventures: () -> Unit,
    onQuickBattle: () -> Unit,
    onUnlockChampion: () -> Unit
) {
    val accent = regionAccentColor(champion.region)
    val unlocked = loadout?.isUnlocked == true
    val equippedCount = loadout?.equippedRelics?.count { it != null } ?: 0
    val unlockedSlots = loadout?.unlockedRelicSlots ?: 1
    val activeStarPower = loadout?.let { l ->
        champion.starPowers.lastOrNull { it.starLevel <= l.starLevel }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xF00B1019),
        border = BorderStroke(1.dp, BorderGoldMuted)
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = BorderGoldMuted)
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    ChampionAvatarBadge(
                        championId = champion.id,
                        name = champion.name,
                        region = champion.region,
                        size = 40.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                        ) {
                            Text(
                                text = champion.name.uppercase(),
                                style = titleHeadingStyle(14.sp, HextechGoldBright),
                                maxLines = 1
                            )
                            Text(
                                text = "• Cấp ${loadout?.championLevel ?: 1} • ${champion.region.displayName}",
                                style = uiBodyStyle(11.sp, accent),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (activeStarPower != null) {
                                "${activeStarPower.starLevel}★ ${activeStarPower.title} • Cổ vật $equippedCount/$unlockedSlots"
                            } else {
                                "${champion.title} • Cổ vật $equippedCount/$unlockedSlots"
                            },
                            style = uiBodyStyle(11.sp, TextSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    LorSecondaryMetalButton(
                        text = "Sao & Bộ bài",
                        onClick = onOpenChampionDetail,
                        accentColor = AccentGold,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("champion_mastery_button"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Chòm sao & Bộ bài",
                                tint = AccentGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    )

                    if (unlocked) {
                        LorBrassButton(
                            text = "Chọn Map",
                            onClick = onOpenAdventures,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("embark_adventure_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Explore,
                                    contentDescription = "Chọn Map phiêu lưu",
                                    tint = BgDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        LorBrassButton(
                            text = "Đấu nhanh",
                            onClick = onQuickBattle,
                            isCyanVariant = true,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_battle_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.SportsKabaddi,
                                    contentDescription = "Đấu nhanh",
                                    tint = BgDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    } else {
                        LorBrassButton(
                            text = "Mở khóa (${champion.unlockFragmentCost} mảnh)",
                            onClick = onUnlockChampion,
                            isCyanVariant = true,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("unlock_champion_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Mở khóa",
                                    tint = BgDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                    ) {
                        ChampionAvatarBadge(
                            championId = champion.id,
                            name = champion.name,
                            region = champion.region,
                            size = 38.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${champion.name.uppercase()} • Cấp ${loadout?.championLevel ?: 1}",
                                style = titleHeadingStyle(13.5.sp, HextechGoldBright),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeStarPower?.let { "${it.starLevel}★ ${it.title}" } ?: champion.title,
                                style = uiBodyStyle(11.sp, TextSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LorSecondaryMetalButton(
                            text = "Chi tiết",
                            onClick = onOpenChampionDetail,
                            accentColor = AccentGold,
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("champion_mastery_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = "Chi tiết",
                                    tint = AccentGold,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                    if (unlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            LorBrassButton(
                                text = "Chọn Map",
                                onClick = onOpenAdventures,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("embark_adventure_button"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Explore,
                                        contentDescription = "Chọn Map phiêu lưu",
                                        tint = BgDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            LorBrassButton(
                                text = "Đấu nhanh",
                                onClick = onQuickBattle,
                                isCyanVariant = true,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("quick_battle_button"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.SportsKabaddi,
                                        contentDescription = "Đấu nhanh",
                                        tint = BgDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    } else {
                        LorBrassButton(
                            text = "Mở khóa tướng (${champion.unlockFragmentCost} mảnh)",
                            onClick = onUnlockChampion,
                            isCyanVariant = true,
                            fontSize = 12.5.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("unlock_champion_button"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Mở khóa",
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
}

@Composable
private fun CompactUtilityPill(
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    label: String? = null,
    icon: ImageVector? = null,
    contentDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            color = SurfaceElevated,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
            shadowElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                } else if (label != null) {
                    Text(
                        text = label,
                        style = statNumericStyle(13.sp, tint)
                    )
                }
            }
        }
    }
}
