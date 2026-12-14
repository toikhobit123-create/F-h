package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardCatalog
import com.example.model.PowerTemplate
import com.example.model.RunState
import com.example.model.effectiveStats
import com.example.ui.components.CardTile
import com.example.ui.components.ChampionAvatarBadge
import com.example.ui.components.LorBrassButton
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.LorSecondaryMetalButton
import com.example.ui.components.rarityColor
import com.example.ui.components.regionAccentColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GameRadius
import com.example.ui.theme.GameSpacing
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle
import com.example.ui.theme.titleHeadingStyle
import com.example.ui.theme.uiBodyStyle
import com.example.viewmodel.CardRewardOffer
import com.example.viewmodel.NarrativeEventData
import com.example.viewmodel.RunRewardsSummary

@Composable
fun CardDraftScreen(
    run: RunState,
    offers: List<CardRewardOffer>,
    onPick: (CardRewardOffer) -> Unit,
    onReroll: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onSkip)

    EncounterFrame(
        title = "Chọn bài tiếp viện",
        subtitle = if (offers.any { it.attachedItem != null }) {
            "Mỗi lá bài đều được trang bị sẵn 1 vật phẩm cộng dồn"
        } else {
            "Chọn 1 lá bài thêm vào bộ bài hành trình"
        },
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    offers.forEachIndexed { idx, offer ->
                        val attached = listOfNotNull(offer.attachedItem)
                        val stats = offer.card.effectiveStats(attached)
                        LandscapeCompactCardTile(
                            template = offer.card,
                            effectiveCost = stats.effectiveCost,
                            bonusPower = stats.bonusPower,
                            bonusHealth = stats.bonusHealth,
                            attachedItems = attached,
                            testTag = "draft_card_option_$idx",
                            onClick = { onPick(offer) },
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
                    itemsIndexed(offers) { idx, offer ->
                        val attached = listOfNotNull(offer.attachedItem)
                        val stats = offer.card.effectiveStats(attached)
                        CardTile(
                            template = offer.card,
                            effectiveCost = stats.effectiveCost,
                            bonusPower = stats.bonusPower,
                            bonusHealth = stats.bonusHealth,
                            attachedItems = attached,
                            testTag = "draft_card_option_$idx",
                            onClick = { onPick(offer) }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(GameSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LorSecondaryMetalButton(
                text = "Đổi lại (${run.rerollsRemaining})",
                onClick = onReroll,
                enabled = run.rerollsRemaining > 0,
                modifier = Modifier
                    .weight(1f)
                    .testTag("reroll_card_draft_button"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Casino,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "Bỏ qua",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun PowerDraftScreen(
    run: RunState,
    powers: List<PowerTemplate>,
    onPick: (PowerTemplate) -> Unit,
    onReroll: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { /* Must choose a Power to proceed on Power Shrine */ }

    EncounterFrame(
        title = "Đền sức mạnh",
        subtitle = "Chọn 1 sức mạnh nội tại cho phần còn lại của hành trình",
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    powers.forEach { power ->
                        val accent = rarityColor(power.rarity)
                        LorMetallicPanel(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("draft_power_${power.id}"),
                            tone = LorMetalTone.CUSTOM,
                            customBorderColor = accent,
                            cornerRadius = GameRadius.card,
                            borderWidth = 1.5.dp,
                            onClick = { onPick(power) },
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
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceElevated)
                                            .border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = power.name,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = power.rarity.displayName,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = power.name,
                                    style = titleHeadingStyle(15.sp, accent)
                                )
                                Text(
                                    text = power.description,
                                    style = uiBodyStyle(12.5.sp, TextPrimary)
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    items(powers, key = { it.id }) { power ->
                        val accent = rarityColor(power.rarity)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("draft_power_${power.id}")
                                .clickable { onPick(power) },
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceBase,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(GameSpacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = power.name,
                                    tint = accent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                                ) {
                                    Text(
                                        text = "${power.name} (${power.rarity.displayName})",
                                        style = titleHeadingStyle(15.sp, accent)
                                    )
                                    Text(
                                        text = power.description,
                                        style = uiBodyStyle(12.5.sp, TextPrimary)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(GameSpacing.sm))
        LorSecondaryMetalButton(
            text = "Đổi lại sức mạnh (${run.rerollsRemaining})",
            onClick = onReroll,
            enabled = run.rerollsRemaining > 0,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("reroll_power_draft_button"),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Casino,
                    contentDescription = null,
                    tint = AccentGold,
                    modifier = Modifier.size(18.dp)
                )
            }
        )
    }
}

@Composable
fun ReinforcementScreen(
    run: RunState,
    packages: List<CardCatalog.ReinforcementPackage>,
    onPick: (CardCatalog.ReinforcementPackage) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { packages.firstOrNull()?.let(onPick) }

    EncounterFrame(
        title = "Tướng hỗ trợ tiếp viện",
        subtitle = "Chiêu mộ 1 gói Tướng phụ vào bộ bài của bạn",
        run = run,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    packages.forEach { pkg ->
                        ReinforcementCard(
                            pkg = pkg,
                            onClick = { onPick(pkg) },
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
                    items(packages, key = { it.championId }) { pkg ->
                        ReinforcementCard(
                            pkg = pkg,
                            onClick = { onPick(pkg) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReinforcementCard(
    pkg: CardCatalog.ReinforcementPackage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val champ = CardCatalog.findChampionOrNull(pkg.championId)
    val accent = champ?.let { regionAccentColor(it.region) } ?: AccentIce

    LorMetallicPanel(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("reinf_pkg_${pkg.championId}"),
        tone = LorMetalTone.CUSTOM,
        customBorderColor = accent,
        cornerRadius = GameRadius.card,
        borderWidth = 1.dp,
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
                if (champ != null) {
                    ChampionAvatarBadge(
                        championId = champ.id,
                        name = champ.name,
                        region = champ.region,
                        size = 38.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.GroupAdd,
                        contentDescription = null,
                        tint = AccentIce,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pkg.title,
                        style = titleHeadingStyle(14.5.sp, AccentGold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pkg.subtitle,
                        style = uiBodyStyle(11.sp, TextSecondary),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
            Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                pkg.cardIds.distinct().forEach { cardId ->
                    val card = CardCatalog.getCard(cardId)
                    val count = pkg.cardIds.count { it == cardId }
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = GameSpacing.sm, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${count}x ${card.name}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (card.isChampion) AccentGold else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${card.cost} NL",
                                style = statNumericStyle(10.sp, AccentIce)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NarrativeEventScreen(
    run: RunState,
    event: NarrativeEventData,
    onChooseOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { /* Mandatory encounter choice: player must explicitly select an option */ }

    EncounterFrame(
        title = event.title,
        subtitle = "Sự kiện hành trình • Chọn 1 hướng giải quyết",
        run = run,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(GameRadius.card),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Text(
                text = event.flavor,
                style = uiBodyStyle(12.5.sp, TextPrimary),
                modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm)
            )
        }
        Spacer(modifier = Modifier.height(GameSpacing.sm))
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            if (maxWidth >= 560.dp) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    event.options.forEach { opt ->
                        LorMetallicPanel(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .testTag("event_opt_${opt.id}"),
                            tone = LorMetalTone.GOLD,
                            cornerRadius = GameRadius.card,
                            borderWidth = 1.dp,
                            onClick = { onChooseOption(opt.id) },
                            contentPadding = PaddingValues(GameSpacing.md)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(opt.title, style = titleHeadingStyle(15.sp, AccentGold))
                                Spacer(modifier = Modifier.height(GameSpacing.xs))
                                Text(opt.description, style = uiBodyStyle(12.5.sp, TextPrimary))
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                ) {
                    event.options.forEach { opt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("event_opt_${opt.id}")
                                .clickable { onChooseOption(opt.id) },
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceBase,
                            border = BorderStroke(1.dp, BorderGoldMuted),
                            shadowElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(GameSpacing.lg),
                                verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                            ) {
                                Text(opt.title, style = titleHeadingStyle(15.sp, AccentGold))
                                Text(opt.description, style = uiBodyStyle(12.5.sp, TextPrimary))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RunSummaryScreen(
    summary: RunRewardsSummary,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDone)

    LorScreenBackdrop(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(GameSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            if (maxWidth >= 560.dp) {
                LorMetallicPanel(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxWidth(),
                    tone = if (summary.isVictory) LorMetalTone.GOLD else LorMetalTone.CUSTOM,
                    customBorderColor = SemanticDanger,
                    cornerRadius = GameRadius.panel,
                    borderWidth = 1.dp,
                    contentPadding = PaddingValues(GameSpacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(0.45f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = "Hoàn thành hành trình",
                                tint = if (summary.isVictory) AccentGold else SemanticDanger,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (summary.isVictory) "Chinh phục thành công" else "Kết thúc hành trình",
                                style = titleHeadingStyle(18.sp, if (summary.isVictory) AccentGold else SemanticDanger)
                            )
                            Text(
                                text = "${summary.championName} • ${summary.adventureName}",
                                style = uiBodyStyle(13.sp, TextPrimary)
                            )
                            Spacer(modifier = Modifier.height(GameSpacing.xs))
                            LorBrassButton(
                                text = "Quay về sảnh",
                                onClick = onDone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("run_summary_done_button")
                            )
                        }

                        Surface(
                            modifier = Modifier.weight(0.55f),
                            shape = RoundedCornerShape(GameRadius.card),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle),
                            shadowElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(GameSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                            ) {
                                Text(
                                    text = "Tổng kết phần thưởng",
                                    style = titleHeadingStyle(13.sp, AccentGold)
                                )
                                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
                                SummaryRow("Trận thắng", "${summary.battlesWon}")
                                SummaryRow("XP tướng nhận được", "+${summary.xpGained} XP")
                                if (summary.leveledUpTo != null) {
                                    SummaryRow("Tăng cấp tướng", "Cấp ${summary.leveledUpTo}")
                                }
                                SummaryRow("Mảnh tướng", "+${summary.fragmentsGained}")
                                SummaryRow("Mảnh vạn năng", "+${summary.wildFragmentsGained}")
                                SummaryRow("Điểm Huyền thoại", "+${summary.legendPointsGained}")
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    LorMetallicPanel(
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxWidth(),
                        tone = if (summary.isVictory) LorMetalTone.GOLD else LorMetalTone.CUSTOM,
                        customBorderColor = SemanticDanger,
                        cornerRadius = GameRadius.panel,
                        borderWidth = 1.dp,
                        contentPadding = PaddingValues(GameSpacing.lg)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = "Hoàn thành hành trình",
                                tint = if (summary.isVictory) AccentGold else SemanticDanger,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (summary.isVictory) "Chinh phục thành công" else "Kết thúc hành trình",
                                style = titleHeadingStyle(20.sp, if (summary.isVictory) AccentGold else SemanticDanger)
                            )
                            Text(
                                text = "${summary.championName} • ${summary.adventureName}",
                                style = uiBodyStyle(14.sp, TextPrimary)
                            )

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(GameRadius.card),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, BorderSubtle),
                                shadowElevation = 0.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(GameSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                                ) {
                                    SummaryRow("Trận thắng", "${summary.battlesWon}")
                                    SummaryRow("XP tướng nhận được", "+${summary.xpGained} XP")
                                    if (summary.leveledUpTo != null) {
                                        SummaryRow("Tăng cấp tướng", "Cấp ${summary.leveledUpTo}")
                                    }
                                    SummaryRow("Mảnh tướng", "+${summary.fragmentsGained}")
                                    SummaryRow("Mảnh vạn năng", "+${summary.wildFragmentsGained}")
                                    SummaryRow("Điểm Huyền thoại", "+${summary.legendPointsGained}")
                                }
                            }

                            LorBrassButton(
                                text = "Quay về sảnh",
                                onClick = onDone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("run_summary_done_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = uiBodyStyle(12.5.sp, TextSecondary))
        Text(value, style = statNumericStyle(12.5.sp, AccentIce))
    }
}
