package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsKabaddi
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.DeckCardEntry
import com.example.model.MapNode
import com.example.model.NodeType
import com.example.model.RunState
import com.example.ui.components.CurrencyPill
import com.example.ui.components.LorCarvedTopBar
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.PowerChip
import com.example.ui.components.RunResourceHud
import com.example.ui.components.cardPortraitRes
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
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SemanticAttack
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticHeal
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle
import com.example.ui.theme.titleHeadingStyle
import com.example.ui.theme.uiBodyStyle
import kotlin.math.roundToInt

@Composable
fun AdventureMapScreen(
    run: RunState,
    isNodeAvailable: (RunState, MapNode) -> Boolean,
    onSelectNode: (String) -> Unit,
    onAbandonRun: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSandboxLab: (() -> Unit)? = null
) {
    BackHandler(onBack = onBackHome)

    var showDeck by remember { mutableStateOf(false) }
    val adventure = AdventureCatalog.getAdventure(run.adventureId)
    val regionGlow = regionAccentColor(adventure.region)
    val maxRow = adventure.mapNodes.maxOfOrNull { it.row } ?: 6

    LorScreenBackdrop(
        modifier = modifier,
        accentGlow = regionGlow
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (maxWidth >= 560.dp) {
                // 16:9 Mobile Landscape Layout: Compact single-line HUD + Horizontal Left-to-Right Map
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    CompactMapTopHud(
                        adventureName = adventure.name,
                        difficultyLabel = adventure.difficultyLabel,
                        isSandbox = adventure.isSandbox,
                        run = run,
                        onBackHome = onBackHome,
                        onOpenDeck = { showDeck = true },
                        onOpenSandboxLab = onOpenSandboxLab,
                        onAbandonRun = onAbandonRun
                    )

                    if (run.activePowerIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SurfaceBase.copy(alpha = 0.72f))
                                .padding(horizontal = GameSpacing.md, vertical = GameSpacing.xs)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sức mạnh:",
                                style = uiBodyStyle(10.5.sp, TextSecondary)
                            )
                            run.activePowerIds.forEach { powerId ->
                                PowerChip(power = CardCatalog.getPower(powerId))
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                    }

                    HorizontalLandscapeMapCanvas(
                        nodes = adventure.mapNodes,
                        maxRow = maxRow,
                        run = run,
                        isNodeAvailable = isNodeAvailable,
                        onSelectNode = onSelectNode,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            } else {
                // Fallback for narrow portrait screens
                val rowHeightDp = 104.dp
                val totalHeight = rowHeightDp * (maxRow + 1) + 40.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                ) {
                    LorCarvedTopBar(
                        title = adventure.name,
                        subtitle = "${adventure.difficultyLabel} • Đi theo tuyến đường đồng thau",
                        onBack = onBackHome,
                        backTestTag = "map_back_home_button",
                        backDescription = "Lưu & Về sảnh"
                    )

                    RunResourceHud(
                        run = run,
                        onOpenDeck = { showDeck = true },
                        onAbandon = onAbandonRun,
                        modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm)
                    )

                    if (adventure.isSandbox && onOpenSandboxLab != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = GameSpacing.md)
                                .minimumInteractiveComponentSize()
                                .testTag("open_sandbox_lab_button")
                                .clickable(onClick = onOpenSandboxLab),
                            shape = RoundedCornerShape(GameRadius.control),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, AccentGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "Mở Xưởng Item",
                                    tint = AccentGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(GameSpacing.xs))
                                Text(
                                    text = "Mở Xưởng Gắn Item & Test Bài",
                                    style = statNumericStyle(12.sp, AccentGold)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(totalHeight)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (size.width <= 1f || size.height <= 1f) return@Canvas
                                val rowSpacing = size.height / (maxRow + 1).toFloat()
                                fun nodeCenter(node: MapNode): Offset {
                                    val x = when (node.column) {
                                        0 -> size.width * 0.22f
                                        2 -> size.width * 0.78f
                                        else -> size.width * 0.50f
                                    }
                                    val y = rowSpacing * node.row + rowSpacing * 0.5f
                                    return Offset(x, y)
                                }

                                adventure.mapNodes.forEach { fromNode ->
                                    val start = nodeCenter(fromNode)
                                    fromNode.nextNodeIds.forEach { targetId ->
                                        val toNode = adventure.mapNodes.find { it.id == targetId }
                                        if (toNode != null) {
                                            val end = nodeCenter(toNode)
                                            val isPathActive = run.currentNodeId == fromNode.id &&
                                                isNodeAvailable(run, toNode)
                                            val isPathCompleted = run.completedNodeIds.contains(fromNode.id) &&
                                                run.completedNodeIds.contains(toNode.id)

                                            val path = Path().apply {
                                                moveTo(start.x, start.y)
                                                val midY = (start.y + end.y) / 2f
                                                cubicTo(start.x, midY, end.x, midY, end.x, end.y)
                                            }
                                            drawPath(
                                                path = path,
                                                color = when {
                                                    isPathActive -> AccentGold
                                                    isPathCompleted -> SemanticHeal.copy(alpha = 0.75f)
                                                    else -> BorderSubtle
                                                },
                                                style = Stroke(
                                                    width = if (isPathActive) 2.5.dp.toPx() else 1.5.dp.toPx(),
                                                    cap = StrokeCap.Round
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                for (rowIndex in 0..maxRow) {
                                    val nodesInRow = adventure.mapNodes.filter { it.row == rowIndex }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeightDp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(0, 1, 2).forEach { col ->
                                            val node = nodesInRow.find { it.column == col }
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (node != null) {
                                                    MapNodeChip(
                                                        node = node,
                                                        completed = run.completedNodeIds.contains(node.id),
                                                        available = isNodeAvailable(run, node),
                                                        isCurrent = run.currentNodeId == node.id,
                                                        onClick = { onSelectNode(node.id) }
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
            }
        }
    }

    if (showDeck) {
        RunDeckDialog(
            runDeck = run.runDeck,
            onDismiss = { showDeck = false }
        )
    }
}

@Composable
private fun CompactMapTopHud(
    adventureName: String,
    difficultyLabel: String,
    isSandbox: Boolean,
    run: RunState,
    onBackHome: () -> Unit,
    onOpenDeck: () -> Unit,
    onOpenSandboxLab: (() -> Unit)?,
    onAbandonRun: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceBase)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .testTag("map_back_home_button")
                    .clickable(onClick = onBackHome),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, BorderGoldMuted)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Lưu & Về sảnh",
                            tint = AccentGold,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = adventureName,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = AccentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$difficultyLabel • Chọn chặng khả dụng tiếp theo",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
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
                    label = "${run.gold}",
                    tint = AccentGold
                )
                CurrencyPill(
                    icon = Icons.Outlined.Casino,
                    label = "${run.rerollsRemaining}",
                    tint = AccentIce
                )
                CurrencyPill(
                    icon = Icons.Outlined.Refresh,
                    label = "${run.revivesRemaining}",
                    tint = SemanticHeal
                )
            }

            if (isSandbox && onOpenSandboxLab != null) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_sandbox_lab_button")
                        .clickable(onClick = onOpenSandboxLab),
                    shape = RoundedCornerShape(GameRadius.control),
                    color = AccentGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AccentGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Mở Xưởng Item",
                            tint = AccentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Xưởng Item",
                            style = statNumericStyle(11.sp, AccentGold)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("run_deck_button")
                    .clickable(onClick = onOpenDeck),
                shape = RoundedCornerShape(GameRadius.control),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderGoldMuted)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Style,
                        contentDescription = "Xem bộ bài",
                        tint = AccentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${run.runDeck.sumOf { it.copies }}",
                        style = statNumericStyle(11.sp, TextPrimary)
                    )
                }
            }

            IconButton(
                onClick = onAbandonRun,
                modifier = Modifier.testTag("abandon_run_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Từ bỏ hành trình",
                    tint = TextSecondary
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
    }
}

@Composable
private fun HorizontalLandscapeMapCanvas(
    nodes: List<MapNode>,
    maxRow: Int,
    run: RunState,
    isNodeAvailable: (RunState, MapNode) -> Boolean,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val stageSpacingDp = 160.dp
    val horizontalPadDp = 24.dp
    val nodeWidthDp = 136.dp
    val nodeHeightDp = 68.dp
    val totalMapWidth = stageSpacingDp * (maxRow + 1) + horizontalPadDp * 2

    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val currentNodeRow = nodes.find { it.id == run.currentNodeId }?.row ?: 0
    LaunchedEffect(run.currentNodeId) {
        if (currentNodeRow > 1) {
            val targetPx = with(density) {
                (stageSpacingDp * (currentNodeRow - 1)).toPx().roundToInt()
            }
            scrollState.animateScrollTo(targetPx.coerceIn(0, scrollState.maxValue))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .horizontalScroll(scrollState)
            .padding(vertical = GameSpacing.sm)
    ) {
        val canvasHeight = maxHeight
        val canvasHeightPx = with(density) { canvasHeight.toPx() }
        val stageSpacingPx = with(density) { stageSpacingDp.toPx() }
        val hPadPx = with(density) { horizontalPadDp.toPx() }
        val nodeW = with(density) { nodeWidthDp.toPx() }
        val nodeH = with(density) { nodeHeightDp.toPx() }

        fun nodeCenterOffset(node: MapNode): Offset {
            val x = hPadPx + stageSpacingPx * node.row + stageSpacingPx * 0.5f
            val yRatio = when (node.column) {
                0 -> 0.21f
                2 -> 0.79f
                else -> 0.50f
            }
            val y = (canvasHeightPx * yRatio).coerceIn(nodeH * 0.5f + 4f, canvasHeightPx - nodeH * 0.5f - 4f)
            return Offset(x, y)
        }

        val act2StartRow = nodes.filter { it.act == 2 }.minOfOrNull { it.row }

        Box(
            modifier = Modifier
                .width(totalMapWidth)
                .fillMaxHeight()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas

                // Subtle horizontal baseline & Act I / Act II cartographic divider
                drawLine(
                    color = BorderSubtle,
                    start = Offset(hPadPx, size.height * 0.5f),
                    end = Offset(size.width - hPadPx, size.height * 0.5f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                )
                if (act2StartRow != null && act2StartRow > 0) {
                    val actDividerX = hPadPx + stageSpacingPx * act2StartRow
                    drawLine(
                        color = BorderGoldMuted,
                        start = Offset(actDividerX, 12.dp.toPx()),
                        end = Offset(actDividerX, size.height - 12.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                }

                // Draw horizontal cubic bezier paths from left (row 0) to right (boss)
                nodes.forEach { fromNode ->
                    val start = nodeCenterOffset(fromNode)
                    fromNode.nextNodeIds.forEach { targetId ->
                        val toNode = nodes.find { it.id == targetId }
                        if (toNode != null) {
                            val end = nodeCenterOffset(toNode)
                            val isPathActive = run.currentNodeId == fromNode.id &&
                                isNodeAvailable(run, toNode)
                            val isPathCompleted = run.completedNodeIds.contains(fromNode.id) &&
                                run.completedNodeIds.contains(toNode.id)

                            val path = Path().apply {
                                moveTo(start.x, start.y)
                                val midX = (start.x + end.x) / 2f
                                cubicTo(midX, start.y, midX, end.y, end.x, end.y)
                            }
                            drawPath(
                                path = path,
                                color = when {
                                    isPathActive -> AccentGold
                                    isPathCompleted -> SemanticHeal.copy(alpha = 0.8f)
                                    else -> BorderSubtle
                                },
                                style = Stroke(
                                    width = if (isPathActive) 2.5.dp.toPx() else 1.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            )
                        }
                    }
                }
            }

            // Place node cards precisely at their horizontal stage & vertical lane coordinates
            nodes.forEach { node ->
                val center = nodeCenterOffset(node)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (center.x - nodeW / 2f).roundToInt(),
                                y = (center.y - nodeH / 2f).roundToInt()
                            )
                        }
                ) {
                    MapNodeChip(
                        node = node,
                        completed = run.completedNodeIds.contains(node.id),
                        available = isNodeAvailable(run, node),
                        isCurrent = run.currentNodeId == node.id,
                        onClick = { onSelectNode(node.id) },
                        modifier = Modifier.size(width = nodeWidthDp, height = nodeHeightDp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapNodeChip(
    node: MapNode,
    completed: Boolean,
    available: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(128.dp)
) {
    val accent = nodeAccent(node.type)
    val targetBorder = when {
        available -> AccentGold
        completed -> SemanticHeal
        isCurrent -> AccentIce
        else -> BorderSubtle
    }
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = tween(durationMillis = 150),
        label = "map_node_border"
    )

    LorMetallicPanel(
        modifier = modifier.testTag("map_node_${node.id}"),
        tone = if (available) LorMetalTone.GOLD else LorMetalTone.CUSTOM,
        customBorderColor = animatedBorder,
        cornerRadius = GameRadius.card,
        borderWidth = if (available) 1.5.dp else 1.dp,
        onClick = if (available) onClick else null,
        contentPadding = PaddingValues(horizontal = GameSpacing.sm, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, if (completed) SemanticHeal else accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (completed) Icons.Outlined.CheckCircle else nodeIcon(node.type),
                        contentDescription = node.type.displayName,
                        tint = if (completed) SemanticHeal else accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = if (isCurrent) "Hiện tại" else node.type.shortCode,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = if (available) AccentGold else accent,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = node.title,
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (available || completed) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (node.type == NodeType.COMBAT || node.type == NodeType.ELITE_COMBAT ||
                node.type == NodeType.MID_BOSS || node.type == NodeType.FINAL_BOSS
            ) {
                Text(
                    text = "${node.enemyMaxHp} Máu • +${node.goldReward}V",
                    style = statNumericStyle(9.5.sp, if (available) AccentGold else TextSecondary),
                    maxLines = 1
                )
            } else {
                Text(
                    text = node.subtitle,
                    style = uiBodyStyle(9.5.sp, TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun nodeIcon(type: NodeType): ImageVector = when (type) {
    NodeType.START -> Icons.Outlined.Flag
    NodeType.COMBAT -> Icons.Outlined.SportsKabaddi
    NodeType.ELITE_COMBAT -> Icons.Outlined.LocalFireDepartment
    NodeType.MID_BOSS, NodeType.FINAL_BOSS -> Icons.Outlined.LocalFireDepartment
    NodeType.POWER_NODE -> Icons.Outlined.Bolt
    NodeType.HEALER_NODE -> Icons.Outlined.FavoriteBorder
    NodeType.SHOP_NODE -> Icons.Outlined.ShoppingBag
    NodeType.REINFORCEMENT_NODE -> Icons.Outlined.GroupAdd
    NodeType.ITEM_CHEST -> Icons.Outlined.Inventory2
    NodeType.NARRATIVE_EVENT -> Icons.AutoMirrored.Outlined.HelpOutline
}

private fun nodeAccent(type: NodeType): Color = when (type) {
    NodeType.START -> AccentIce
    NodeType.COMBAT -> SemanticAttack
    NodeType.ELITE_COMBAT, NodeType.MID_BOSS, NodeType.FINAL_BOSS -> SemanticDanger
    NodeType.POWER_NODE -> AccentSpellMana
    NodeType.HEALER_NODE -> SemanticHeal
    NodeType.SHOP_NODE -> AccentGold
    NodeType.REINFORCEMENT_NODE -> AccentIce
    NodeType.ITEM_CHEST -> AccentSpellMana
    NodeType.NARRATIVE_EVENT -> AccentGold
}
