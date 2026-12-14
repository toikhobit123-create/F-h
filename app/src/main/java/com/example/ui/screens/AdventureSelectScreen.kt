package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdventureCatalog
import com.example.model.AdventureConfig
import com.example.model.CardCatalog
import com.example.ui.components.ChampionAvatarBadge
import com.example.ui.components.LorBrassButton
import com.example.ui.components.LorCarvedTopBar
import com.example.ui.components.LorMetalTone
import com.example.ui.components.LorMetallicPanel
import com.example.ui.components.LorScreenBackdrop
import com.example.ui.components.regionAccentColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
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

@Composable
fun AdventureSelectScreen(
    selectedChampionId: String,
    completedAdventureIds: List<String>,
    onStartAdventure: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val champ = CardCatalog.getChampion(selectedChampionId)
    val adventures = AdventureCatalog.adventures
    val normalAdventures = adventures.filterNot { it.isSandbox }
    val completedNormalCount = normalAdventures.count { completedAdventureIds.contains(it.id) }
    var selectedAdventureId by remember {
        mutableStateOf(adventures.firstOrNull()?.id.orEmpty())
    }
    val selectedAdventure = adventures.find { it.id == selectedAdventureId } ?: adventures.first()

    LorScreenBackdrop(
        modifier = modifier,
        accentGlow = regionAccentColor(champ.region)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscapeWide = maxWidth >= 560.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1080.dp)
            ) {
                LorCarvedTopBar(
                    title = "Phiêu lưu thế giới",
                    subtitle = "Xuất quân cùng ${champ.name} • ${normalAdventures.size} chặng thế giới + 1 Phòng tập Custom",
                    onBack = onBack,
                    backTestTag = "adv_select_back_button",
                    leadingSlot = {
                        ChampionAvatarBadge(
                            championId = champ.id,
                            name = champ.name,
                            region = champ.region,
                            size = 36.dp
                        )
                    },
                    trailingSlot = {
                        Surface(
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderGoldMuted)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Tiến độ hoàn thành",
                                    tint = SemanticHeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$completedNormalCount/${normalAdventures.size} Ải",
                                    style = statNumericStyle(11.sp, TextPrimary)
                                )
                            }
                        }
                    }
                )

                if (isLandscapeWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        // Left Master Column: Compact selectable adventure rows
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.42f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                            contentPadding = PaddingValues(bottom = GameSpacing.sm)
                        ) {
                            items(adventures, key = { it.id }) { adv ->
                                val isSelected = adv.id == selectedAdventure.id
                                val completed = completedAdventureIds.contains(adv.id)
                                val accent = regionAccentColor(adv.region)

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("adv_select_item_${adv.id}")
                                        .clickable { selectedAdventureId = adv.id },
                                    shape = RoundedCornerShape(GameRadius.card),
                                    color = if (isSelected) SurfaceElevated else SurfaceBase,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = when {
                                            isSelected -> AccentGold
                                            completed -> SemanticHeal.copy(alpha = 0.5f)
                                            else -> BorderSubtle
                                        }
                                    ),
                                    shadowElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = GameSpacing.sm, vertical = GameSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(40.dp)
                                                .clip(RoundedCornerShape(GameRadius.badge))
                                                .background(accent)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                                            ) {
                                                Text(
                                                    text = adv.difficultyLabel,
                                                    style = statNumericStyle(10.5.sp, accent)
                                                )
                                                Text(
                                                    text = "• ${adv.region.displayName}",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 10.5.sp,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = adv.name,
                                                fontFamily = CinzelFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = if (isSelected) AccentGold else TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (completed) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = "Đã vượt ải",
                                                tint = SemanticHeal,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Right Detail Column: Selected Adventure Brief + Launch CTA
                        AdventureDetailPane(
                            adventure = selectedAdventure,
                            completed = completedAdventureIds.contains(selectedAdventure.id),
                            onStartAdventure = { onStartAdventure(selectedAdventure.id) },
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(GameSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.md)
                    ) {
                        items(adventures, key = { it.id }) { adv ->
                            AdventureDetailPane(
                                adventure = adv,
                                completed = completedAdventureIds.contains(adv.id),
                                onStartAdventure = { onStartAdventure(adv.id) },
                                scrollableBody = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdventureDetailPane(
    adventure: AdventureConfig,
    completed: Boolean,
    onStartAdventure: () -> Unit,
    modifier: Modifier = Modifier,
    scrollableBody: Boolean = true
) {
    val accent = regionAccentColor(adventure.region)

    LorMetallicPanel(
        modifier = modifier,
        tone = LorMetalTone.CUSTOM,
        customBorderColor = if (completed) SemanticHeal else accent,
        cornerRadius = GameRadius.panel,
        borderWidth = 1.dp,
        contentPadding = PaddingValues(GameSpacing.md)
    ) {
        Column(
            modifier = if (scrollableBody) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(GameRadius.badge),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "${adventure.difficultyLabel} • ${adventure.region.displayName}",
                        style = statNumericStyle(11.sp, accent),
                        modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs)
                    )
                }
                if (completed) {
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SemanticHeal.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SemanticHeal.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Đã hoàn thành",
                                tint = SemanticHeal,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Đã vượt ải",
                                style = uiBodyStyle(11.sp, SemanticHeal)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = if (scrollableBody) {
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                } else Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Text(
                    text = adventure.name,
                    style = titleHeadingStyle(18.sp, AccentGold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = adventure.description,
                    style = uiBodyStyle(12.5.sp, TextSecondary)
                )

                HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

                // Boss & Rewards compact row
                if (adventure.isSandbox) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoBadge(
                            icon = Icons.Outlined.AutoAwesome,
                            text = "Gắn mọi Item tự do",
                            tint = AccentGold,
                            modifier = Modifier.weight(1f)
                        )
                        InfoBadge(
                            icon = Icons.Outlined.StarOutline,
                            text = "10 NL khởi điểm",
                            tint = AccentIce
                        )
                        InfoBadge(
                            icon = Icons.Outlined.Shield,
                            text = "Đấu thử vô hạn",
                            tint = SemanticHeal
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoBadge(
                            icon = Icons.Outlined.Shield,
                            text = "Trùm: ${adventure.bossName}",
                            tint = SemanticAttack,
                            modifier = Modifier.weight(1f)
                        )
                        InfoBadge(
                            icon = Icons.Outlined.StarOutline,
                            text = "+${adventure.rewardXp} XP",
                            tint = AccentIce
                        )
                        InfoBadge(
                            icon = Icons.Outlined.AutoAwesome,
                            text = "+${adventure.rewardFragments} Mảnh",
                            tint = AccentGold
                        )
                    }
                }

                if (adventure.mutators.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                        adventure.mutators.forEach { mut ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(GameRadius.control),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, SemanticDanger.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Warning,
                                        contentDescription = "Hiệu ứng biến đổi",
                                        tint = SemanticDanger,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${mut.name}: ${mut.description}",
                                        style = uiBodyStyle(11.5.sp, TextPrimary)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(GameRadius.control),
                        color = BgDeep,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = if (adventure.isSandbox) {
                                "Chế độ tự do: Mọi chặng trên bản đồ đều mở sẵn và có thể chơi lại vô hạn để test vật phẩm."
                            } else {
                                "Chặng cơ bản: không có hiệu ứng biến đổi bất lợi."
                            },
                            style = uiBodyStyle(11.5.sp, TextSecondary),
                            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs)
                        )
                    }
                }
            }

            LorBrassButton(
                text = if (adventure.isSandbox) {
                    "Vào phòng tập Custom (${adventure.mapNodes.size} chặng)"
                } else {
                    "Bắt đầu phiêu lưu (${adventure.mapNodes.size} chặng)"
                },
                onClick = onStartAdventure,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_adv_${adventure.id}"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = BgDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun InfoBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(GameRadius.control),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = GameSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = statNumericStyle(11.sp, TextPrimary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
