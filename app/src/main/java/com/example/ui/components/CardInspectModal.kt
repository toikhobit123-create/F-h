package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.KeywordCategory
import com.example.model.LocalizationRepository
import com.example.model.RelicTemplate
import com.example.model.SpellSpeed
import com.example.ui.screens.HexRelicArtFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentIce
import com.example.ui.theme.AccentSpellMana
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BorderGoldMuted
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CurseMagenta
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

@Composable
fun LoRCardInspectOverlay(
    model: CardInspectionModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    zIndexValue: Float = 65f,
    cardBorderColor: Color? = null,
    footerContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (!LocalizationRepository.isLoaded) {
            withContext(Dispatchers.IO) {
                CardCatalog.ensureLocalized(context.applicationContext ?: context)
            }
        }
    }

    var inspectedKeyword by remember(model.template.id) { mutableStateOf<Keyword?>(null) }
    var inspectedSpellSpeed by remember(model.template.id) { mutableStateOf<SpellSpeed?>(null) }

    val currentOnDismiss by rememberUpdatedState(onDismiss)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(zIndexValue)
            .testTag("card_inspect_overlay")
    ) {
        val availWidth = maxWidth
        val availHeight = maxHeight
        val isCompactHeight = availHeight < 460.dp
        val hasModifiers = model.modifiers.isNotEmpty()
        val hasGear = model.equippedRelics.isNotEmpty() || model.attachedItems.isNotEmpty() || model.equippedGear != null
        val stackModifiersBelow = hasModifiers && hasGear && availWidth < 540.dp
        val cardWidth = when {
            availWidth < 420.dp -> (availWidth * if (hasGear) 0.48f else if (hasModifiers) 0.56f else 0.78f).coerceIn(160.dp, 265.dp)
            hasModifiers && hasGear && !stackModifiersBelow -> (availWidth * 0.30f).coerceIn(190.dp, 260.dp)
            hasGear -> (availWidth * 0.35f).coerceIn(210.dp, 285.dp)
            hasModifiers -> (availWidth * 0.34f).coerceIn(220.dp, 280.dp)
            else -> (availWidth * 0.38f).coerceIn(230.dp, 300.dp)
        }
        val sideAvail = (availWidth - cardWidth - 48.dp).coerceAtLeast(150.dp)
        val leftPanelWidth = when {
            hasModifiers && hasGear && !stackModifiersBelow -> (sideAvail * 0.44f).coerceIn(135.dp, 220.dp)
            else -> (availWidth - cardWidth - 44.dp).coerceIn(145.dp, 250.dp)
        }
        val rightPanelWidth = when {
            hasModifiers && hasGear && !stackModifiersBelow -> (sideAvail * 0.56f).coerceIn(165.dp, 270.dp)
            else -> (availWidth - cardWidth - 44.dp).coerceIn(155.dp, 280.dp)
        }
        val maxContentHeight = (availHeight - 24.dp).coerceAtLeast(240.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA8050912))
                .pointerInput(Unit) {
                    detectTapGestures { currentOnDismiss() }
                }
        )

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .heightIn(max = maxContentHeight)
                .pointerInput(Unit) { detectTapGestures {} },
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT SIDE: Combat/stat/status modifications compared to base card
            if (hasModifiers && !stackModifiersBelow) {
                InspectModifiersPanel(
                    modifiers = model.modifiers,
                    maxWidth = leftPanelWidth,
                    maxHeight = maxContentHeight
                )
            }

            // CENTER: Clean Card View (Cost, Name & Art, Effect, Clickable Keyword Icons, ATK/HP)
            Column(
                modifier = Modifier
                    .width(cardWidth)
                    .heightIn(max = maxContentHeight),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    CleanInspectCardFace(
                        model = model,
                        isCompactHeight = isCompactHeight,
                        borderOverride = cardBorderColor,
                        onKeywordClick = { inspectedKeyword = it },
                        onSpellSpeedClick = { inspectedSpellSpeed = it },
                        onCloseClick = onDismiss
                    )

                    if (hasModifiers && stackModifiersBelow) {
                        InspectModifiersPanel(
                            modifiers = model.modifiers,
                            maxWidth = cardWidth,
                            maxHeight = 220.dp
                        )
                    }
                }

                if (footerContent != null) {
                    footerContent()
                }
            }

            // RIGHT SIDE: Items, Relics & Equipped Gear carried by this card
            if (hasGear) {
                InspectGearAndRelicsPanel(
                    model = model,
                    maxWidth = rightPanelWidth,
                    maxHeight = maxContentHeight
                )
            }
        }
    }

    inspectedKeyword?.let { kw ->
        KeywordTooltipDialog(
            title = kw.displayName + if (kw.isStackable) " (Cộng dồn)" else "",
            subtitle = kw.nameRef,
            description = kw.description,
            keyword = kw,
            accentColor = when (kw.category) {
                KeywordCategory.COMBAT_POSITIVE -> AccentIce
                KeywordCategory.NEGATIVE_STATUS -> SemanticDanger
                KeywordCategory.CARD_PROPERTY -> AccentGold
            },
            onDismiss = { inspectedKeyword = null }
        )
    }

    inspectedSpellSpeed?.let { speed ->
        KeywordTooltipDialog(
            title = speed.displayName,
            subtitle = speed.nameRef,
            description = speed.description,
            accentColor = AccentIce,
            onDismiss = { inspectedSpellSpeed = null }
        )
    }
}

@Composable
private fun InspectModifiersPanel(
    modifiers: List<InspectModifierRow>,
    maxWidth: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp
) {
    Surface(
        modifier = Modifier
            .widthIn(min = 135.dp, max = maxWidth)
            .heightIn(max = maxHeight)
            .testTag("card_inspect_modifiers_panel"),
        shape = RoundedCornerShape(GameRadius.panel),
        color = SurfaceOverlay.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, BorderGoldMuted)
    ) {
        Column(
            modifier = Modifier
                .padding(GameSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Thay đổi so với gốc",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = AccentGold
            )
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)
            modifiers.forEach { mod ->
                InspectModifierChipRow(row = mod)
            }
        }
    }
}

@Composable
private fun InspectGearAndRelicsPanel(
    model: CardInspectionModel,
    maxWidth: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp
) {
    val hasRelics = model.equippedRelics.isNotEmpty()
    val hasItems = model.attachedItems.isNotEmpty()
    val hasGear = model.equippedGear != null
    val panelTitle = when {
        hasRelics && (hasItems || hasGear) -> "Cổ vật & Vật phẩm"
        hasRelics -> "Cổ vật đang mang"
        else -> "Vật phẩm đang mang"
    }

    Surface(
        modifier = Modifier
            .widthIn(min = 150.dp, max = maxWidth)
            .heightIn(max = maxHeight)
            .testTag("card_inspect_gear_panel"),
        shape = RoundedCornerShape(GameRadius.panel),
        color = SurfaceOverlay.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .padding(GameSpacing.sm)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = panelTitle,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = AccentGold
            )
            HorizontalDivider(thickness = 1.dp, color = BorderSubtle)

            if (hasRelics) {
                if (hasItems || hasGear) {
                    Text(
                        text = "CỔ VẬT",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = AccentIce
                    )
                }
                model.equippedRelics.forEach { relic ->
                    InspectRelicCardRow(relic = relic)
                }
            }

            if (hasItems) {
                if (hasRelics) {
                    Text(
                        text = "VẬT PHẨM",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = AccentGold
                    )
                }
                model.attachedItems.forEach { entry ->
                    InspectItemCardRow(entry = entry)
                }
            }

            model.equippedGear?.let { gear ->
                InspectEquipmentCardRow(gear = gear)
            }
        }
    }
}

@Composable
private fun InspectRelicCardRow(relic: RelicTemplate) {
    val accent = rarityColor(relic.rarity)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_inspect_relic_${relic.id}"),
        shape = RoundedCornerShape(GameRadius.control),
        color = BgDeep.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HexRelicArtFrame(
                relic = relic,
                rarity = relic.rarity,
                unlocked = true,
                isSelected = false,
                isCosmicForged = false,
                width = 38.dp,
                height = 42.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = relic.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Cổ vật • ${relic.rarity.displayName}",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    color = TextSecondary
                )
                if (relic.description.isNotBlank()) {
                    Text(
                        text = relic.description,
                        fontFamily = InterFontFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectItemCardRow(entry: CardInspectItemEntry) {
    val item = entry.item
    val accent = rarityColor(item.rarity)
    val summary = itemInspectSummary(item, entry.count)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_inspect_item_${item.id}"),
        shape = RoundedCornerShape(GameRadius.control),
        color = BgDeep.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.60f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.2.dp, accent.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = item.name,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = item.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (entry.count > 1) {
                        Surface(
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = accent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "x${entry.count}",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (entry.isNewInRun) {
                        Surface(
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = SemanticHeal.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SemanticHeal.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "Mới",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = SemanticHeal,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Vật phẩm • ${item.rarity.displayName}",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    color = accent
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        fontFamily = InterFontFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectEquipmentCardRow(gear: CardInspectGearEntry) {
    val gearCard = gear.card
    val totalPow = gearCard.basePower + gear.forgeBonus
    val totalHp = gearCard.baseHealth + gear.forgeBonus
    val statSignPow = if (totalPow >= 0) "+$totalPow" else "$totalPow"
    val statSignHp = if (totalHp >= 0) "+$totalHp" else "$totalHp"
    val gearArt = cardPortraitRes(gearCard.id)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_inspect_gear_${gearCard.id}"),
        shape = RoundedCornerShape(GameRadius.control),
        color = BgDeep.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, AccentGold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (gearArt != null) {
                AsyncDrawableImage(
                    resId = gearArt,
                    contentDescription = gearCard.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(GameRadius.badge))
                        .border(1.dp, AccentGold.copy(alpha = 0.7f), RoundedCornerShape(GameRadius.badge))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(AccentGold.copy(alpha = 0.14f))
                        .border(1.2.dp, AccentGold.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = gearCard.name,
                        tint = AccentGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Trang bị: ${gearCard.name}",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = AccentGold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (gear.forgeBonus > 0) "$statSignPow|$statSignHp • Rèn +${gear.forgeBonus}" else "$statSignPow|$statSignHp",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = AccentIce
                )
                if (gearCard.description.isNotBlank()) {
                    Text(
                        text = gearCard.description,
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        lineHeight = 13.5.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectModifierChipRow(row: InspectModifierRow) {
    val accent = when (row.tone) {
        InspectModifierTone.ITEM -> AccentGold
        InspectModifierTone.DISCOUNT -> AccentIce
        InspectModifierTone.BUFF -> SemanticHeal
        InspectModifierTone.DEBUFF -> SemanticDanger
        InspectModifierTone.STATUS -> AccentSpellMana
    }
    val icon = when (row.tone) {
        InspectModifierTone.ITEM -> Icons.Outlined.AutoAwesome
        InspectModifierTone.DISCOUNT -> Icons.AutoMirrored.Outlined.TrendingDown
        InspectModifierTone.BUFF -> Icons.AutoMirrored.Outlined.TrendingUp
        InspectModifierTone.DEBUFF -> Icons.Outlined.WarningAmber
        InspectModifierTone.STATUS -> Icons.Outlined.Info
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (row.testTag != null) Modifier.testTag(row.testTag) else Modifier),
        shape = RoundedCornerShape(GameRadius.control),
        color = BgDeep.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = row.title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (row.detail.isNotBlank()) {
                    Text(
                        text = row.detail,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = accent,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CleanInspectCardFace(
    model: CardInspectionModel,
    isCompactHeight: Boolean,
    borderOverride: Color?,
    onKeywordClick: (Keyword) -> Unit,
    onSpellSpeedClick: (SpellSpeed) -> Unit,
    onCloseClick: () -> Unit
) {
    val tmpl = model.template
    val resolvedBorder = borderOverride ?: when {
        model.isLeveledUp -> AccentIce
        tmpl.isChampion -> AccentGold
        tmpl.type == CardType.CURSE -> CurseMagenta.copy(alpha = 0.8f)
        else -> BorderGoldMuted
    }
    val costColor = when {
        model.effectiveCost < model.baseCost -> SemanticHeal
        model.effectiveCost > model.baseCost -> SemanticDanger
        else -> TextPrimary
    }
    val costBorder = when {
        model.effectiveCost < model.baseCost -> SemanticHeal
        model.effectiveCost > model.baseCost -> SemanticDanger
        else -> AccentIce
    }
    val artRes = championPortraitRes(tmpl.id, model.isLeveledUp, model.isLevel3) ?: cardPortraitRes(tmpl.id)
    val isFullFrame = isFullFrameCardArt(tmpl.id)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_inspect_main_card"),
        shape = RoundedCornerShape(GameRadius.card),
        color = SurfaceBase,
        border = BorderStroke(1.5.dp, resolvedBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(GameSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
        ) {
            // Top bar: Mana Gem + Card Name + Subtle Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.4.dp, costBorder, CircleShape)
                        .testTag("card_inspect_cost_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${model.effectiveCost}",
                        style = statNumericStyle(14.sp, costColor)
                    )
                }

                Text(
                    text = tmpl.name,
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (tmpl.isChampion) AccentGold else TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onCloseClick,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("close_card_inspect_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Đóng",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Artwork Window
            if (artRes != null) {
                val isSpellCard = tmpl.type == CardType.SPELL
                val artShape = RoundedCornerShape(if (isSpellCard) GameRadius.panel else GameRadius.control)
                val fullFrameMin = if (isCompactHeight) 110.dp else 130.dp
                val fullFrameMax = if (isCompactHeight) 142.dp else 185.dp
                val cropHeight = if (isCompactHeight) 88.dp else 106.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = if (isFullFrame) fullFrameMin else 80.dp,
                            max = if (isFullFrame) fullFrameMax else 116.dp
                        )
                        .clip(artShape)
                        .background(BgDeep)
                        .border(
                            width = 1.dp,
                            color = if (isSpellCard) AccentIce.copy(alpha = 0.5f) else BorderSubtle,
                            shape = artShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncDrawableImage(
                        resId = artRes,
                        contentDescription = tmpl.name,
                        contentScale = if (isFullFrame) ContentScale.Fit else ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isFullFrame) {
                                    Modifier.heightIn(min = fullFrameMin, max = fullFrameMax).padding(2.dp)
                                } else {
                                    Modifier.height(cropHeight)
                                }
                            )
                    )
                }
            }

            // Tappable Icon-only Keyword Badges + Spell Speed Icon Badge (tap icon -> opens effect popup)
            if (model.keywords.isNotEmpty() || model.spellSpeed != SpellSpeed.NONE) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (model.spellSpeed != SpellSpeed.NONE) {
                        val speedIcon = when (model.spellSpeed) {
                            SpellSpeed.BURST -> Icons.Outlined.Bolt
                            SpellSpeed.FAST -> Icons.Outlined.AutoAwesome
                            SpellSpeed.SLOW -> Icons.Outlined.Gavel
                            SpellSpeed.FOCUS -> Icons.Outlined.Shield
                            SpellSpeed.SKILL -> Icons.Outlined.Bolt
                            SpellSpeed.NONE -> Icons.Outlined.Info
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("spell_speed_badge_${model.spellSpeed.nameRef}")
                                .clickable { onSpellSpeedClick(model.spellSpeed) },
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, AccentIce.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = speedIcon,
                                    contentDescription = model.spellSpeed.displayName,
                                    tint = AccentIce,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = model.spellSpeed.displayName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentIce
                                )
                            }
                        }
                    }

                    model.keywords.forEach { kw ->
                        val kwColor = when (kw.category) {
                            KeywordCategory.COMBAT_POSITIVE -> AccentIce
                            KeywordCategory.NEGATIVE_STATUS -> SemanticDanger
                            KeywordCategory.CARD_PROPERTY -> AccentGold
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(RoundedCornerShape(GameRadius.control))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(SurfaceElevated, BgDeep)
                                    )
                                )
                                .border(1.dp, kwColor.copy(alpha = 0.7f), RoundedCornerShape(GameRadius.control))
                                .testTag("keyword_badge_${kw.nameRef}")
                                .clickable { onKeywordClick(kw) },
                            contentAlignment = Alignment.Center
                        ) {
                            KeywordIcon(
                                keyword = kw,
                                size = 22.dp,
                                contentDescription = kw.displayName
                            )
                        }
                    }
                }
            }

            // Card Effect Text ONLY
            if (model.description.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_inspect_effect_box"),
                    shape = RoundedCornerShape(GameRadius.control),
                    color = BgDeep,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text(
                        text = model.description,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp,
                        color = TextPrimary,
                        modifier = Modifier.padding(GameSpacing.sm)
                    )
                }
            }

            // Bottom ATK / HP Badges (for units / champions / equipment)
            if (model.hasUnitStats) {
                val atkColor = when {
                    model.effectivePower > model.basePower -> SemanticHeal
                    model.effectivePower < model.basePower -> SemanticDanger
                    else -> TextPrimary
                }
                val hpColor = when {
                    model.effectiveHealth < model.maxHealth -> SemanticDanger
                    model.effectiveHealth > model.baseHealth -> SemanticHeal
                    model.effectiveHealth < model.baseHealth -> SemanticDanger
                    else -> TextPrimary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactInspectStatBadge(
                        value = model.effectivePower,
                        label = "Công",
                        valueColor = atkColor,
                        borderColor = SemanticAttack,
                        testTag = "card_inspect_power_badge"
                    )
                    Spacer(modifier = Modifier.width(GameSpacing.sm))
                    CompactInspectStatBadge(
                        value = model.effectiveHealth,
                        label = "Máu",
                        valueColor = hpColor,
                        borderColor = SemanticDanger,
                        testTag = "card_inspect_health_badge"
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactInspectStatBadge(
    value: Int,
    label: String,
    valueColor: Color,
    borderColor: Color,
    testTag: String
) {
    Surface(
        modifier = Modifier.testTag(testTag),
        shape = RoundedCornerShape(GameRadius.control),
        color = SurfaceElevated,
        border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
            Text(
                text = "$value",
                style = statNumericStyle(15.sp, valueColor)
            )
        }
    }
}
