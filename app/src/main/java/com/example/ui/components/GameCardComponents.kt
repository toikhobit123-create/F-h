package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsKabaddi
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.engine.OracleUnitOutcome
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.DeckCardEntry
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.KeywordCategory
import com.example.model.LocalizationRepository
import com.example.model.SpellSpeed
import com.example.model.StateCondition
import com.example.model.UnitOnBoard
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.statNumericStyle

private fun cardBorderSpec(
    template: CardTemplate,
    focused: Boolean = false,
    isLeveledUp: Boolean = false
): BorderStroke = when {
    isLeveledUp -> BorderStroke(1.5.dp, AccentIce)
    focused -> BorderStroke(1.5.dp, AccentGold)
    template.isChampion -> BorderStroke(1.5.dp, AccentGold)
    template.type == CardType.CURSE -> BorderStroke(1.dp, CurseMagenta.copy(alpha = 0.7f))
    else -> BorderStroke(1.dp, BorderSubtle)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardTile(
    template: CardTemplate,
    effectiveCost: Int = template.cost,
    bonusPower: Int = 0,
    bonusHealth: Int = 0,
    attachedItems: List<ItemTemplate> = emptyList(),
    extraKeywords: Set<Keyword> = emptySet(),
    isFleeting: Boolean = false,
    playable: Boolean = true,
    highlighted: Boolean = false,
    isLeveledUp: Boolean = false,
    compact: Boolean = false,
    spellSpeedOverride: SpellSpeed = template.spellSpeed,
    testTag: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (!LocalizationRepository.isLoaded) {
            withContext(Dispatchers.IO) {
                CardCatalog.ensureLocalized(context.applicationContext ?: context)
            }
        }
    }

    var inspectedKeyword by remember { mutableStateOf<Keyword?>(null) }
    var inspectedSpellSpeed by remember { mutableStateOf<SpellSpeed?>(null) }

    val regionColor = regionAccentColor(template.region)
    val borderStroke = cardBorderSpec(template, focused = highlighted, isLeveledUp = isLeveledUp)
    val accentColor = when {
        isLeveledUp -> AccentIce
        highlighted -> AccentGold
        template.type == CardType.CURSE -> CurseMagenta
        template.isChampion -> AccentGold
        template.type == CardType.SPELL -> AccentIce
        else -> TextSecondary
    }

    val allKeywords = (template.keywords + extraKeywords + attachedItems.flatMap { it.allGrantedKeywords }).toList()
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
        border = borderStroke,
        shadowElevation = 0.dp
    ) {
        val tileArtRes = championPortraitRes(template.id, isLeveledUp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) GameSpacing.sm else GameSpacing.md),
            verticalArrangement = Arrangement.spacedBy(if (compact) GameSpacing.xs else GameSpacing.sm)
        ) {
            // Header Row: Mana badge + Cinzel Name + Item badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .border(1.dp, AccentIce, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$effectiveCost",
                        style = statNumericStyle(13.sp, TextPrimary)
                    )
                }

                Spacer(modifier = Modifier.width(GameSpacing.sm))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 14.sp,
                        color = if (template.isChampion) AccentGold else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        Text(
                            text = template.allRegions.joinToString(" • ") { it.displayName },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = regionColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "•",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                        if (spellSpeedOverride != SpellSpeed.NONE) {
                            Surface(
                                modifier = Modifier
                                    .testTag("spell_speed_badge_${spellSpeedOverride.nameRef}")
                                    .clickable { inspectedSpellSpeed = spellSpeedOverride },
                                shape = RoundedCornerShape(GameRadius.badge),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, AccentIce.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = spellSpeedOverride.displayName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentIce,
                                    modifier = Modifier.padding(horizontal = GameSpacing.xs, vertical = 1.dp)
                                )
                            }
                        } else {
                            Text(
                                text = template.type.displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!compact && template.isCollectibleReward && !template.isChampion) {
                            Text(
                                text = "• ${template.rarity.displayName}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = rarityColor(template.rarity),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isLeveledUp) {
                            Text(
                                text = "• Cấp 2",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentIce,
                                maxLines = 1
                            )
                        }
                        if (isFleeting) {
                            Text(
                                text = "• ${Keyword.FLEETING.displayName}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = AccentSpellMana,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (attachedItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, AccentSpellMana.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = GameSpacing.xs, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Vật phẩm",
                                tint = AccentSpellMana,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${attachedItems.size}",
                                style = statNumericStyle(10.sp, TextPrimary)
                            )
                        }
                    }
                }
            }

            // Artwork Window
            if (tileArtRes != null && !compact) {
                val isSpellCard = template.type == CardType.SPELL
                val artShape = if (isSpellCard) RoundedCornerShape(GameRadius.panel) else RoundedCornerShape(GameRadius.control)
                if (isFullFrameCardArt(template.id)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 210.dp, max = 270.dp)
                            .clip(artShape)
                            .background(BgDeep)
                            .border(
                                width = 1.dp,
                                color = if (isSpellCard) AccentIce.copy(alpha = 0.55f) else BorderSubtle,
                                shape = artShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncDrawableImage(
                            resId = tileArtRes,
                            contentDescription = template.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp, max = 270.dp)
                                .padding(GameSpacing.xs)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .padding(horizontal = if (isSpellCard) GameSpacing.md else 0.dp)
                            .clip(artShape)
                            .background(BgDeep)
                            .border(
                                width = 1.dp,
                                color = if (isSpellCard) AccentIce.copy(alpha = 0.55f) else BorderSubtle,
                                shape = artShape
                            )
                    ) {
                        AsyncDrawableImage(
                            resId = tileArtRes,
                            contentDescription = template.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Description & Max 2 Keywords Box
            if (!compact || allKeywords.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(GameRadius.control),
                    color = BgDeep,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(GameSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                    ) {
                        if (allKeywords.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                            ) {
                                allKeywords.take(3).forEach { kw ->
                                    val kwColor = when (kw.category) {
                                        KeywordCategory.COMBAT_POSITIVE -> AccentIce
                                        KeywordCategory.NEGATIVE_STATUS -> SemanticDanger
                                        KeywordCategory.CARD_PROPERTY -> AccentGold
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .testTag("keyword_badge_${kw.nameRef}")
                                            .clickable { inspectedKeyword = kw },
                                        shape = RoundedCornerShape(GameRadius.badge),
                                        color = SurfaceElevated,
                                        border = BorderStroke(1.dp, kwColor.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = GameSpacing.xs, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            KeywordIcon(
                                                keyword = kw,
                                                size = 13.dp,
                                                contentDescription = null
                                            )
                                            Text(
                                                text = kw.displayName,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = kwColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!compact && allKeywords.isNotEmpty() && template.description.isNotBlank()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = BorderSubtle
                            )
                        }

                        if (!compact) {
                            Text(
                                text = template.description,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (attachedItems.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)
                ) {
                    attachedItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(GameRadius.badge),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, rarityColor(item.rarity).copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${item.name} (${item.description})",
                                fontFamily = InterFontFamily,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = GameSpacing.xs, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Bottom-Right Attack & Health Badges
            if (hasUnitStats) {
                val basePow = if (attachedItems.any { it.setStatsToOneOne }) 1 else template.basePower
                val baseHp = if (attachedItems.any { it.setStatsToOneOne }) 1 else template.baseHealth
                val totalPow = basePow + bonusPower
                val totalHp = baseHp + bonusHealth
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (template.isChampion) {
                        Icon(
                            imageVector = Icons.Outlined.StarOutline,
                            contentDescription = "Tướng",
                            tint = AccentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    StatBadge(value = totalPow, label = "Công", color = SemanticAttack)
                    Spacer(modifier = Modifier.width(GameSpacing.sm))
                    StatBadge(value = totalHp, label = "Máu", color = SemanticDanger)
                }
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
fun KeywordTooltipDialog(
    title: String,
    subtitle: String,
    description: String,
    keyword: Keyword? = null,
    accentColor: Color = AccentGold,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("keyword_tooltip_dialog"),
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                if (keyword != null) {
                    KeywordIcon(
                        keyword = keyword,
                        size = 28.dp,
                        contentDescription = title
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                    Text(
                        text = title,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = accentColor
                    )
                    Text(
                        text = subtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(GameRadius.control),
                color = BgDeep,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = description,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = TextPrimary,
                    modifier = Modifier.padding(GameSpacing.md)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_keyword_tooltip_button")
            ) {
                Text("Đóng", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, color = AccentGold)
            }
        }
    )
}

@Composable
fun StatBadge(
    value: Int,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(GameRadius.badge),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GameSpacing.xs)
        ) {
            Text(
                text = "$value",
                style = statNumericStyle(12.sp, TextPrimary)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

private val FULL_FRAME_CARD_IDS = setOf(
    "card_tryndamere",
    "card_tryndamere_battle_fury",
    "card_elixir_of_iron",
    "card_plucky_poro",
    "card_phong_han",
    "card_yadulsk_snowdog",
    "card_ruthless_boar",
    "card_mighty_poro",
    "card_avarosan_hearthguard",
    "card_glacial_saurian",
    "card_tahm_kench",
    "card_acquired_taste",
    "card_crusty_codger",
    "card_health_potion",
    "card_boxtopus",
    "card_bayou_brunch",
    "card_tahm_kench_bayou_brunch",
    "card_wandering_water_spirit",
    "card_lounging_lizard",
    "card_razorscale_hunter",
    "card_citrus_courier",
    "card_lux",
    "card_final_spark",
    "card_lux_prismatic_barrier",
    "card_lux_brightsteel_protector",
    "card_mageseeker_persuader",
    "card_vanguard_sergeant",
    "card_lux_laurent_protege",
    "card_succession",
    "card_remembrance",
    "card_linh_moi_tot_bung",
    "card_rong_dat",
    "card_rong_thinh_no",
    "card_sung_khung_dong_hanh",
    "card_tam_phap_ky_di",
    "card_tham_minh_ho_ve",
    "card_redoubled_valor",
    "card_dong_bang_sieu_toc",
    "card_troll_an_xac",
    "card_co_dien",
    "card_dau_hang_truoc_gia_lanh",
    "card_chon_vui_duoi_bang",
    "card_con_thinh_no_cua_freljord",
    "card_loi_khan_cau_sam_set",
    "card_boadir_hac_bang",
    "card_yeti_vuc_tham",
    "card_lissandra",
    "card_tuy_tung_dong_bang",
    "card_bang_ve_tuy_tung",
    "card_than_ve_diet_vong",
    "card_lissandra_entomb",
    "card_manh_bang",
    "card_bieu_tuong_bao_to",
    "card_vladimir",
    "card_huyet_hau",
    "card_nhen_cung",
    "card_huyet_do",
    "card_huyet_minh",
    "card_huyet_giam",
    "card_no_mau_tra_mau",
    "card_ke_du_cuoc_vui",
    "card_quan_doan_thiet_giap",
    "skill_vladimir_play",
    "skill_vladimir_attack",
    "skill_quan_doan_thiet_giap",
    "card_huyet_thuat",
    "card_thuong_vu_huyet_sac",
    "card_ho_mau",
    "card_thuy_trieu_mau",
    "card_vladimir_truyen_mau",
    "card_zed",
    "card_living_shadow",
    "card_zed_ao_anh_bong_dem",
    "card_qua_khu_den_toi",
    "card_dau_an_tu_than",
    "card_ren_hac_dao",
    "card_quy_du_bong_toi",
    "card_ao_ma",
    "card_binh_minh_va_hoang_hon",
    "card_linh_canh_greenglade",
    "card_nghe_nhan",
    "card_dau_hieu_xuan_sang",
    "card_hau_dai_vien",
    "skill_hau_dai_vien",
    "card_warning_shot",
    "card_falling_comet",
    "card_xin_zhao",
    "card_xin_zhao_spell_1",
    "card_xin_zhao_spell_2",
    "card_xin_zhao_spell_3",
    "card_truong_thuong_dung_cam",
    "skill_xin_zhao_4star",
    "card_xin_laurent_bladekeeper",
    "card_cithria_can_truong",
    "card_su_phu_nhiet_huyet",
    "card_tu_choi",
    "card_pix",
    "card_lanh_chua_dang_kinh",
    "card_huou_khang_ma_thach",
    "card_hay_vung_vang",
    "card_reksai",
    "card_ban_nang_tien_doan",
    "card_reksai_goi_bay",
    "card_toc_hanh_hu_khong",
    "card_xersai_moi_no",
    "card_kiet_suc",
    "card_xersai_bao_hieu",
    "card_cat_lun",
    "card_xerxareth",
    "card_mau_trong_nuoc",
    "card_xersai_pha_da",
    "card_bay_dan_quai_sung",
    "card_mordekaiser",
    "card_giap_bat_diet",
    "card_vuong_quoc_tu_vong",
    "card_mordekaiser_vuong_quoc_tu_vong",
    "card_ac_linh_xieng_xich",
    "card_quan_doan_boc_pha",
    "card_bua_tiec_ghe_tom",
    "card_ac_quy_dam_kiem",
    "card_tieng_goi_man_suong",
    "card_ban_tay_chet_choc",
    "card_bong_ma_co_ngu",
    "card_chua_te_mallat",
    "card_may_sao_chep",
    "card_baron_nashor",
    "card_champ_baron_nashor",
    "card_baron_phuc_han",
    "card_phuc_han",
    "card_linh_xu",
    "card_bo_hu_khong",
    "card_co_nhan_belveth",
    "card_dai_bac_hu_khong",
    "card_quai_vat_hu_khong",
    "card_su_gia_bay_dan",
    "card_noi_kinh_hoang_an_minh",
    "skill_noi_kinh_hoang_an_minh"
)

fun isFullFrameCardArt(cardId: String): Boolean = cardId in FULL_FRAME_CARD_IDS

@DrawableRes
fun cardPortraitRes(cardId: String): Int? = when (cardId) {
    "card_jinx", "card_super_mega_rocket" -> R.drawable.img_champ_jinx
    "card_lux" -> R.drawable.img_lux_lv1
    "card_final_spark" -> R.drawable.img_lux_star_spell
    "card_lux_prismatic_barrier" -> R.drawable.img_lux_champ_spell
    "card_mageseeker_conservator" -> R.drawable.img_mageseeker_conservator
    "card_lux_brightsteel_protector" -> R.drawable.img_lux_01de009
    "card_mageseeker_persuader" -> R.drawable.img_lux_01de040
    "card_vanguard_sergeant" -> R.drawable.img_lux_01de006
    "card_lux_laurent_protege" -> R.drawable.img_lux_01de011
    "card_succession" -> R.drawable.img_lux_01de047
    "card_mageseeker_investigator" -> R.drawable.img_mageseeker_investigator
    "card_remembrance" -> R.drawable.img_lux_01de033
    "card_linh_moi_tot_bung" -> R.drawable.img_demacia_linh_moi_tot_bung
    "card_rong_dat" -> R.drawable.img_demacia_rong_dat
    "card_rong_thinh_no" -> R.drawable.img_demacia_rong_thinh_no
    "card_sung_khung_dong_hanh" -> R.drawable.img_demacia_sung_khung_dong_hanh
    "card_tam_phap_ky_di" -> R.drawable.img_demacia_tam_phap_ky_di
    "card_tham_minh_ho_ve" -> R.drawable.img_demacia_tham_minh_ho_ve
    "card_dong_bang_sieu_toc" -> R.drawable.img_liss_01fr001
    "card_troll_an_xac" -> R.drawable.img_liss_03fr007
    "card_co_dien" -> R.drawable.img_liss_03fr010
    "card_dau_hang_truoc_gia_lanh" -> R.drawable.img_liss_04fr011
    "card_chon_vui_duoi_bang" -> R.drawable.img_liss_04fr012
    "card_con_thinh_no_cua_freljord" -> R.drawable.img_liss_05fr014
    "card_loi_khan_cau_sam_set" -> R.drawable.img_liss_08fr012
    "card_boadir_hac_bang" -> R.drawable.img_liss_08fr030
    "card_yeti_vuc_tham" -> R.drawable.img_liss_98fr018
    "card_lissandra" -> R.drawable.img_lissandra_lv1
    "card_tuy_tung_dong_bang" -> R.drawable.img_liss_04fr001
    "card_bang_ve_tuy_tung" -> R.drawable.img_liss_04fr001t1
    "card_than_ve_diet_vong" -> R.drawable.img_liss_watcher
    "card_lissandra_entomb" -> R.drawable.img_liss_champ_spell
    "card_manh_bang" -> R.drawable.img_liss_ice_shard
    "card_bieu_tuong_bao_to" -> R.drawable.img_liss_sigil_of_the_storm
    "card_vladimir", "skill_vladimir_play" -> R.drawable.img_vladimir_lv1
    "skill_vladimir_attack" -> R.drawable.img_vladimir_lv2
    "card_huyet_hau" -> R.drawable.img_vlad_01nx005
    "card_nhen_cung" -> R.drawable.img_vlad_01nx015
    "card_huyet_do" -> R.drawable.img_vlad_01nx030
    "card_huyet_minh" -> R.drawable.img_vlad_01nx032
    "card_huyet_giam" -> R.drawable.img_vlad_01nx048
    "card_no_mau_tra_mau" -> R.drawable.img_vlad_01nx052
    "card_ke_du_cuoc_vui" -> R.drawable.img_vlad_06nx039
    "card_quan_doan_thiet_giap", "skill_quan_doan_thiet_giap" -> R.drawable.img_vlad_08nx024
    "card_huyet_thuat" -> R.drawable.img_vlad_huyet_thuat
    "card_thuong_vu_huyet_sac" -> R.drawable.img_vlad_thuong_vu_huyet_sac
    "card_ho_mau" -> R.drawable.img_vlad_ho_mau
    "card_thuy_trieu_mau" -> R.drawable.img_vlad_thuy_trieu_mau
    "card_vladimir_truyen_mau" -> R.drawable.img_vlad_truyen_mau
    "card_for_demacia" -> R.drawable.img_tiana_crownguard
    "card_redoubled_valor" -> R.drawable.img_redoubled_valor
    "card_dauntless_vanguard" -> R.drawable.img_vanguard_defender
    "card_yasuo", "card_steel_tempest" -> R.drawable.img_champ_yasuo
    "card_anivia" -> R.drawable.img_champ_anivia
    "card_eggnivia" -> R.drawable.img_anivia_egg
    "card_tryndamere", "card_tryndamere_battle_fury" -> R.drawable.img_champ_tryndamere
    "card_elixir_of_iron" -> R.drawable.img_elixir_of_iron
    "card_plucky_poro" -> R.drawable.img_plucky_poro
    "card_phong_han" -> R.drawable.img_phong_han
    "card_yadulsk_snowdog" -> R.drawable.img_yadulsk_snowdog
    "card_ruthless_boar" -> R.drawable.img_ruthless_boar
    "card_mighty_poro" -> R.drawable.img_mighty_poro
    "card_avarosan_hearthguard" -> R.drawable.img_avarosan_hearthguard
    "card_glacial_saurian" -> R.drawable.img_glacial_saurian
    "card_tahm_kench" -> R.drawable.img_champ_tahm_kench
    "card_acquired_taste" -> R.drawable.img_acquired_taste
    "card_crusty_codger" -> R.drawable.img_crusty_codger
    "card_health_potion" -> R.drawable.img_health_potion
    "card_boxtopus" -> R.drawable.img_boxtopus
    "card_bayou_brunch" -> R.drawable.img_bayou_brunch
    "card_tahm_kench_bayou_brunch" -> R.drawable.img_tahm_kench_bayou_brunch
    "card_wandering_water_spirit" -> R.drawable.img_wandering_water_spirit
    "card_lounging_lizard" -> R.drawable.img_lounging_lizard
    "card_razorscale_hunter" -> R.drawable.img_razorscale_hunter
    "card_citrus_courier" -> R.drawable.img_citrus_courier
    "card_wild_mystics" -> R.drawable.img_wild_mystics
    "card_mortal_prophet" -> R.drawable.img_mortal_prophet
    "card_guardian_follower" -> R.drawable.img_guardian_follower
    "card_flame_eyed_caprine" -> R.drawable.img_flame_eyed_caprine
    "card_crystal_stormbird" -> R.drawable.img_crystal_stormbird
    "card_harsh_winds", "card_anivia_harsh_winds", "card_frozen_arrow", "card_flash_freeze" -> R.drawable.img_harsh_winds
    "card_wings_of_cryophoenix", "skill_glacial_storm" -> R.drawable.img_wings_of_cryophoenix
    "card_clash_of_giants", "card_freljord_titan", "card_glacial_colossus", "card_ancient_yeti",
    "card_uzgar", "card_rhasa", "card_rumul", "card_lost_soul", "card_twinblade_revenant",
    "card_call_to_arms" -> R.drawable.img_clash_of_giants
    "card_fiora" -> R.drawable.img_fiora
    "card_laurent_bladekeeper" -> R.drawable.img_laurent_bladekeeper
    "card_badgerbear" -> R.drawable.img_badgerbear
    "card_tiana_crownguard" -> R.drawable.img_tiana_crownguard
    "card_tough_poro" -> R.drawable.img_tough_poro
    "card_dawnspeakers" -> R.drawable.img_dawnspeakers
    "card_fleetfeather_tracker" -> R.drawable.img_fleetfeather_tracker
    "card_viego" -> R.drawable.img_viego
    "card_encroaching_mist" -> R.drawable.img_encroaching_mist
    "card_spiderling" -> R.drawable.img_spiderling
    "card_hapless_aristocrat" -> R.drawable.img_hapless_aristocrat
    "card_fading_icon" -> R.drawable.img_fading_icon
    "card_camavoran_soldier" -> R.drawable.img_camavoran_soldier
    "card_black_spear_custom" -> R.drawable.img_black_spear
    "card_camavoran_dragon" -> R.drawable.img_camavoran_dragon
    "card_possession" -> R.drawable.img_possession
    "card_invasive_hydravine" -> R.drawable.img_invasive_hydravine
    "card_taarosh", "card_forged_blade" -> R.drawable.img_laurent_bladekeeper
    "card_hextech_observatory", "card_hex_core_upgrade", "card_animated_spell" -> R.drawable.img_champ_lux
    "card_buried_sun_disc", "card_ancient_preparations", "card_azir", "card_sand_soldier",
    "card_renekton", "card_nasus" -> R.drawable.img_dawnspeakers
    "card_hibernating_rockbear", "card_grumpy_rockbear", "card_scarmother_vrynna" -> R.drawable.img_badgerbear
    "card_galio", "card_cythria_the_bold" -> R.drawable.img_tiana_crownguard
    "card_sapling", "card_windfarer_hatchling" -> R.drawable.img_fleetfeather_tracker
    "card_caustic_cask", "card_breakout", "card_astral_diffusion", "card_stance_swap" -> R.drawable.img_black_spear
    "card_lonely_poro", "card_nimble_poro" -> R.drawable.img_tough_poro
    "card_riposte" -> R.drawable.img_riposte
    "card_rangers_resolve" -> R.drawable.img_rangers_resolve
    "card_battle_chef" -> R.drawable.img_battle_chef
    "card_vanguard_defender" -> R.drawable.img_vanguard_defender
    "card_antler_hound" -> R.drawable.img_antler_hound
    "card_frenzied_skitterer" -> R.drawable.img_frenzied_skitterer
    "card_arachnoid_horror" -> R.drawable.img_arachnoid_horror
    "card_crawling_sensation" -> R.drawable.img_crawling_sensation
    "card_skittering_recluse", "skill_skittering_recluse" -> R.drawable.img_skittering_recluse
    "card_evershade_stalker" -> R.drawable.img_evershade_stalker
    "card_stygian_onlooker" -> R.drawable.img_stygian_onlooker
    "card_pesky_specter" -> R.drawable.img_pesky_specter
    "card_stirred_spirits" -> R.drawable.img_stirred_spirits
    "card_ephemeral_copy_spell" -> R.drawable.img_ephemeral_copy_spell
    "card_old_timer" -> R.drawable.img_old_timer
    "card_abyssal_horror" -> R.drawable.img_abyssal_horror
    "card_soul_shepherd" -> R.drawable.img_soul_shepherd
    "card_shark_chariot" -> R.drawable.img_shark_chariot
    "card_despair" -> R.drawable.img_despair
    "card_zed" -> R.drawable.img_zed_lv1
    "card_living_shadow" -> R.drawable.img_zed_living_shadow
    "card_zed_ao_anh_bong_dem" -> R.drawable.img_zed_champ_spell
    "card_qua_khu_den_toi" -> R.drawable.img_zed_qua_khu_den_toi
    "card_dau_an_tu_than" -> R.drawable.img_zed_dau_an_tu_than
    "card_ren_hac_dao" -> R.drawable.img_zed_ren_hac_dao
    "card_quy_du_bong_toi" -> R.drawable.img_zed_quy_du_bong_toi
    "card_ao_ma" -> R.drawable.img_zed_ao_ma
    "card_binh_minh_va_hoang_hon" -> R.drawable.img_zed_binh_minh_va_hoang_hon
    "card_linh_canh_greenglade" -> R.drawable.img_zed_linh_canh_greenglade
    "card_nghe_nhan" -> R.drawable.img_zed_nghe_nhan
    "card_dau_hieu_xuan_sang" -> R.drawable.img_zed_dau_hieu_xuan_sang
    "card_hau_dai_vien", "skill_hau_dai_vien" -> R.drawable.img_zed_hau_dai_vien
    "card_warning_shot" -> R.drawable.img_warning_shot
    "card_falling_comet" -> R.drawable.img_falling_comet
    "skill_cannon_barrage" -> R.drawable.img_cannon_barrage
    "card_xin_zhao" -> R.drawable.img_xin_zhao_lv1
    "card_xin_zhao_spell_1", "card_xin_zhao_spell_2", "card_xin_zhao_spell_3" -> R.drawable.img_xin_zhao_champ_spell
    "card_truong_thuong_dung_cam" -> R.drawable.img_truong_thuong_dung_cam
    "skill_xin_zhao_4star" -> R.drawable.img_xin_zhao_skill_4star
    "card_xin_laurent_bladekeeper" -> R.drawable.img_xin_01de003
    "card_cithria_can_truong" -> R.drawable.img_xin_01de051
    "card_su_phu_nhiet_huyet" -> R.drawable.img_xin_01io026
    "card_tu_choi" -> R.drawable.img_xin_01io049
    "card_pix" -> R.drawable.img_xin_03io017
    "card_lanh_chua_dang_kinh" -> R.drawable.img_xin_04de001
    "card_huou_khang_ma_thach" -> R.drawable.img_xin_05de013
    "card_hay_vung_vang" -> R.drawable.img_xin_07de005
    "card_reksai" -> R.drawable.img_reksai_lv1
    "card_ban_nang_tien_doan" -> R.drawable.img_ban_nang_tien_doan
    "card_reksai_goi_bay" -> R.drawable.img_reksai_champ_spell
    "card_toc_hanh_hu_khong" -> R.drawable.img_toc_hanh_hu_khong
    "card_xersai_moi_no" -> R.drawable.img_xersai_moi_no
    "card_kiet_suc" -> R.drawable.img_kiet_suc
    "card_xersai_bao_hieu" -> R.drawable.img_xersai_bao_hieu
    "card_cat_lun" -> R.drawable.img_cat_lun
    "card_xerxareth" -> R.drawable.img_xerxareth
    "card_mau_trong_nuoc" -> R.drawable.img_mau_trong_nuoc
    "card_xersai_pha_da" -> R.drawable.img_xersai_pha_da
    "card_bay_dan_quai_sung" -> R.drawable.img_bay_dan_quai_sung
    "card_mordekaiser" -> R.drawable.img_mordekaiser_lv1
    "card_giap_bat_diet" -> R.drawable.img_giap_bat_diet
    "card_vuong_quoc_tu_vong", "card_mordekaiser_vuong_quoc_tu_vong" -> R.drawable.img_vuong_quoc_tu_vong
    "card_ac_linh_xieng_xich" -> R.drawable.img_mord_08si003
    "card_quan_doan_boc_pha" -> R.drawable.img_mord_01nx037
    "card_bua_tiec_ghe_tom" -> R.drawable.img_mord_01si040
    "card_ac_quy_dam_kiem" -> R.drawable.img_mord_08nx025
    "card_tieng_goi_man_suong" -> R.drawable.img_mord_01si046
    "card_ban_tay_chet_choc" -> R.drawable.img_mord_08si041
    "card_bong_ma_co_ngu" -> R.drawable.img_mord_01si032
    "card_chua_te_mallat" -> R.drawable.img_mord_08nx009
    "card_may_sao_chep" -> R.drawable.may_sao_chep_1797234412614
    "card_baron_nashor", "card_champ_baron_nashor" -> R.drawable.img_baron_nashor
    "card_phuc_han", "card_baron_phuc_han" -> R.drawable.img_bn_01si001
    "card_linh_xu" -> R.drawable.img_bn_05bc119
    "card_bo_hu_khong" -> R.drawable.img_bn_06sh007
    "card_co_nhan_belveth" -> R.drawable.img_bn_06sh008
    "card_dai_bac_hu_khong" -> R.drawable.img_bn_06sh010
    "card_quai_vat_hu_khong" -> R.drawable.img_bn_06sh014
    "card_su_gia_bay_dan" -> R.drawable.img_bn_06sh016
    "card_noi_kinh_hoang_an_minh", "skill_noi_kinh_hoang_an_minh" -> R.drawable.img_bn_06sh021
    else -> null
}

@DrawableRes
fun championPortraitRes(cardId: String, isLeveledUp: Boolean, isLevel3: Boolean = false): Int? = when {
    isLevel3 && cardId == "card_mordekaiser" -> R.drawable.img_mordekaiser_lv3
    isLeveledUp && cardId == "card_mordekaiser" -> R.drawable.img_mordekaiser_lv2
    isLeveledUp && cardId == "card_lux" -> R.drawable.img_lux_lv2
    isLeveledUp && cardId == "card_anivia" -> R.drawable.img_wings_of_cryophoenix
    isLeveledUp && cardId == "card_tahm_kench" -> R.drawable.img_tahm_kench_lv2
    isLeveledUp && cardId == "card_lissandra" -> R.drawable.img_lissandra_lv2
    isLeveledUp && cardId == "card_vladimir" -> R.drawable.img_vladimir_lv2
    isLeveledUp && cardId == "card_zed" -> R.drawable.img_zed_lv2
    isLeveledUp && cardId == "card_xin_zhao" -> R.drawable.img_xin_zhao_lv2
    isLeveledUp && cardId == "card_reksai" -> R.drawable.img_reksai_lv2
    else -> cardPortraitRes(cardId)
}

@DrawableRes
fun unitPortraitRes(unit: UnitOnBoard): Int? =
    championPortraitRes(unit.template.id, unit.isLeveledUp, unit.isLevel3)

@Composable
private fun AutoShrinkText(
    text: String,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    color: Color,
    fontFamily: FontFamily? = null,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    val startSize = maxOf(maxFontSize.value, minFontSize.value).sp
    var currentFontSize by remember(text, startSize, minFontSize, maxLines) { mutableStateOf(startSize) }

    Text(
        text = text,
        fontFamily = fontFamily,
        fontSize = currentFontSize,
        lineHeight = currentFontSize * 1.16f,
        color = color,
        maxLines = maxLines,
        overflow = if (currentFontSize.value <= minFontSize.value) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = { textLayoutResult ->
            if (textLayoutResult.hasVisualOverflow && currentFontSize.value > minFontSize.value) {
                val nextSize = (currentFontSize.value - 0.5f).coerceAtLeast(minFontSize.value)
                if (nextSize < currentFontSize.value) {
                    currentFontSize = nextSize.sp
                }
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HandCardView(
    handCard: HandCardInstance,
    effectiveCost: Int,
    playable: Boolean,
    isFocused: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    descFontSize: TextUnit,
    statFontSize: TextUnit,
    fanAngle: Float = 0f,
    fanLiftY: Dp = 0.dp,
    isDragging: Boolean = false,
    isShowcasePreview: Boolean = false,
    enablePressElevation: Boolean = true,
    showDetails: Boolean = true,
    isFleeting: Boolean = handCard.isFleeting,
    isLeveledUp: Boolean = false,
    isLevel3: Boolean = false,
    extraPowerBonus: Int = 0,
    extraHealthBonus: Int = 0,
    spellSpeedOverride: SpellSpeed = handCard.template.spellSpeed,
    interactive: Boolean = true,
    testTag: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val template = handCard.template
    val regionColor = regionAccentColor(template.region)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val elevated = enablePressElevation && !isShowcasePreview && (isPressed || isFocused) && !isDragging

    val scale by animateFloatAsState(
        targetValue = if (elevated) 1.38f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "hand_card_scale"
    )
    val liftY by animateDpAsState(
        targetValue = if (elevated) -cardHeight * 0.40f else fanLiftY,
        animationSpec = tween(durationMillis = 150),
        label = "hand_card_lift"
    )
    val rotation by animateFloatAsState(
        targetValue = if (elevated || isDragging) 0f else fanAngle,
        animationSpec = tween(durationMillis = 150),
        label = "hand_card_rotation"
    )

    val borderStroke = when {
        isFocused || elevated -> BorderStroke(1.5.dp, AccentIce)
        isLeveledUp || isLevel3 -> BorderStroke(1.5.dp, AccentIce)
        template.isChampion -> BorderStroke(1.5.dp, AccentGold)
        template.type == CardType.CURSE -> BorderStroke(1.dp, CurseMagenta.copy(alpha = 0.7f))
        else -> BorderStroke(1.dp, BorderSubtle)
    }

    val lvPowBonus = (if (isLeveledUp && template.isChampion) template.levelUpPowerBonus else 0) +
        (if (isLevel3 && template.id == "card_mordekaiser") 1 else 0)
    val lvHpBonus = (if (isLeveledUp && template.isChampion) template.levelUpHealthBonus else 0) +
        (if (isLevel3 && template.id == "card_mordekaiser") 1 else 0)
    val lvExtraKeywords = if (isLeveledUp && template.isChampion) {
        when (template.id) {
            "card_tryndamere" -> setOf(Keyword.OVERWHELM, Keyword.TOUGH, Keyword.FEARSOME)
            "card_nasus" -> setOf(Keyword.SPELLSHIELD)
            "card_vladimir" -> setOf(Keyword.REGENERATION)
            "card_xin_zhao" -> setOf(Keyword.OVERWHELM, Keyword.CHALLENGER, Keyword.QUICK_ATTACK)
            "card_reksai" -> setOf(Keyword.OVERWHELM)
            else -> emptySet()
        }
    } else emptySet()

    val portraitRes = championPortraitRes(template.id, isLeveledUp, isLevel3) ?: cardPortraitRes(template.id)
    val artHeight = cardHeight * 0.44f
    val nameFontSize = (cardWidth.value * 0.095f).coerceIn(8.5f, 11.5f).sp
    val infoFontSize = (cardWidth.value * 0.080f).coerceIn(7.4f, 9.8f).sp
    val infoLineHeight = (cardWidth.value * 0.094f).coerceIn(8.8f, 11.4f).sp
    val tinyStatSize = maxOf((statFontSize.value * 0.82f), (cardWidth.value * 0.110f)).coerceIn(9.5f, 13.5f).sp
    val hasUnitStats = template.type == CardType.UNIT ||
        template.type == CardType.CHAMPION ||
        template.type == CardType.EQUIPMENT
    val isCostReducedAlly = (template.type == CardType.UNIT || template.type == CardType.CHAMPION) &&
        effectiveCost < template.cost &&
        !isShowcasePreview

    Surface(
        modifier = modifier
            .zIndex(if (elevated) 50f else 1f)
            .alpha(if (isDragging) 0.25f else 1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
                translationY = liftY.toPx()
            }
            .size(width = cardWidth, height = cardHeight)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (interactive) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(GameRadius.card),
        color = if (playable) SurfaceBase else BgDeep,
        border = borderStroke,
        shadowElevation = 0.dp
    ) {
        if (isFullFrameCardArt(template.id) && portraitRes != null) {
            val baseCost = if (handCard.attachedItems.any { it.overrideCostToOne }) 1 else template.cost
            val itemBaseCost = maxOf(0, baseCost - handCard.attachedItems.sumOf { it.costReduction })
            val itemBasePow = handCard.attachedItems.sumOf { it.bonusPower }
            val itemBaseHp = handCard.attachedItems.sumOf { it.bonusHealth }
            val hasModifiedCost = effectiveCost != template.cost ||
                effectiveCost != itemBaseCost ||
                handCard.attachedItems.any { it.overrideCostToOne }
            val hasModifiedStats = hasUnitStats &&
                (handCard.attachedItems.any { it.setStatsToOneOne } ||
                    handCard.bonusPower + lvPowBonus + extraPowerBonus != itemBasePow ||
                    handCard.bonusHealth + lvHpBonus + extraHealthBonus != itemBaseHp)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDeep),
                contentAlignment = Alignment.Center
            ) {
                AsyncDrawableImage(
                    resId = portraitRes,
                    contentDescription = template.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                )

                if (hasModifiedCost) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.dp)
                            .size(cardWidth * 0.25f)
                            .zIndex(5f)
                            .clip(CircleShape)
                            .background(Color(0xEE0E1A2E))
                            .border(
                                width = 1.2.dp,
                                color = if (playable) AccentIce else BorderSubtle,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$effectiveCost",
                            style = statNumericStyle(tinyStatSize, if (playable) AccentIce else TextSecondary)
                        )
                    }
                }

                if (isFleeting || ((isLeveledUp || isLevel3) && showDetails) || isCostReducedAlly) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .zIndex(6f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if ((isLeveledUp || isLevel3) && showDetails) {
                            Surface(
                                shape = RoundedCornerShape(GameRadius.badge),
                                color = Color(0xEE0E1A2E),
                                border = BorderStroke(1.dp, AccentIce)
                            ) {
                                Text(
                                    text = if (isLevel3) "Lv3" else "Lv2",
                                    style = statNumericStyle((tinyStatSize.value * 0.78f).coerceAtLeast(8f).sp, AccentIce),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isCostReducedAlly) {
                            Surface(
                                modifier = Modifier.testTag("hand_card_discount_moon_${handCard.instanceId}"),
                                shape = CircleShape,
                                color = Color(0xEE0E1A2E),
                                border = BorderStroke(1.dp, AccentIce)
                            ) {
                                Text(
                                    text = "🌚",
                                    fontSize = (tinyStatSize.value * 0.90f).coerceIn(8.5f, 12f).sp,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isFleeting) {
                            KeywordIcon(
                                keyword = Keyword.FLEETING,
                                size = cardWidth * 0.16f,
                                contentDescription = Keyword.FLEETING.displayName
                            )
                        }
                    }
                }

                if (showDetails && hasModifiedStats) {
                    val basePow = if (handCard.attachedItems.any { it.setStatsToOneOne }) 1 else template.basePower
                    val baseHp = if (handCard.attachedItems.any { it.setStatsToOneOne }) 1 else template.baseHealth
                    val totalPow = basePow + handCard.bonusPower + lvPowBonus + extraPowerBonus
                    val totalHp = baseHp + handCard.bonusHealth + lvHpBonus + extraHealthBonus
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .zIndex(5f),
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = Color(0xEC0E1A2E),
                        border = BorderStroke(1.dp, if (isLeveledUp || isLevel3) AccentIce else AccentGold)
                    ) {
                        Text(
                            text = "$totalPow|$totalHp",
                            style = statNumericStyle(tinyStatSize, if (isLeveledUp || isLevel3) AccentIce else AccentGold),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Artwork Window with embedded Mana Gem & bottom-edge Nameplate Scrim
                    val isSpellCard = template.type == CardType.SPELL
                    val artShape = if (isSpellCard) RoundedCornerShape(GameRadius.card) else RoundedCornerShape(topStart = GameRadius.card, topEnd = GameRadius.card)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(artHeight)
                            .padding(
                                start = if (isSpellCard) GameSpacing.xs else 0.dp,
                                end = if (isSpellCard) GameSpacing.xs else 0.dp,
                                top = if (isSpellCard) GameSpacing.xs else 0.dp
                            )
                            .clip(artShape)
                            .background(SurfaceElevated)
                            .then(
                                if (isSpellCard) {
                                    Modifier.border(1.dp, AccentIce.copy(alpha = 0.55f), artShape)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (portraitRes != null) {
                            AsyncDrawableImage(
                                resId = portraitRes,
                                contentDescription = template.name,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = when (template.type) {
                                    CardType.SPELL -> Icons.Outlined.AutoFixHigh
                                    CardType.CHAMPION -> Icons.Outlined.StarOutline
                                    CardType.EQUIPMENT -> Icons.Outlined.Gavel
                                    CardType.LANDMARK -> Icons.Outlined.HourglassBottom
                                    CardType.CURSE -> Icons.Outlined.Bolt
                                    CardType.UNIT -> Icons.Outlined.SportsKabaddi
                                },
                                contentDescription = template.name,
                                tint = if (template.isChampion) AccentGold else regionColor,
                                modifier = Modifier.size(cardWidth * 0.34f)
                            )
                        }

                        if (showDetails) {
                            // Bottom gradient scrim on artwork so card name stays razor-sharp
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(artHeight * 0.44f)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color(0xE6080E1A))
                                        )
                                    )
                            )

                            Text(
                                text = template.name,
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = nameFontSize,
                                color = if (template.isChampion) AccentGold else TextPrimary,
                                lineHeight = nameFontSize * 1.08f,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = if (template.isChampion) BorderGoldMuted else BorderSubtle
                    )

                    // Lower Card Info Panel: Keywords / Spell Speed + Readable Effect Text + ATK/HP Stats
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(BgDeep)
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (showDetails) {
                            val mergedKeywords = remember(template.keywords, handCard.extraKeywords, handCard.voidlingRoundKeyword, lvExtraKeywords) {
                                (template.keywords + handCard.extraKeywords + listOfNotNull(handCard.voidlingRoundKeyword) + lvExtraKeywords).toList()
                            }
                            val kwHeader = if (mergedKeywords.isNotEmpty()) {
                                mergedKeywords.take(2).joinToString(" • ") { it.displayName }
                            } else if (spellSpeedOverride != SpellSpeed.NONE) {
                                spellSpeedOverride.displayName
                            } else null

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (kwHeader != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        mergedKeywords.take(2).forEach { kw ->
                                            KeywordIcon(
                                                keyword = kw,
                                                size = 11.dp,
                                                contentDescription = null
                                            )
                                        }
                                        Text(
                                            text = kwHeader,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = (infoFontSize.value * 0.94f).coerceAtLeast(7.2f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (spellSpeedOverride != SpellSpeed.NONE && mergedKeywords.isEmpty()) AccentIce else AccentGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HorizontalDivider(thickness = 0.6.dp, color = BorderSubtle.copy(alpha = 0.7f))
                                }
                                AutoShrinkText(
                                    text = template.description,
                                    fontFamily = InterFontFamily,
                                    maxFontSize = infoFontSize,
                                    minFontSize = 6.5.sp,
                                    color = TextPrimary.copy(alpha = 0.90f),
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (handCard.attachedItems.isNotEmpty() && (hasUnitStats || isShowcasePreview)) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = "Vật phẩm",
                                        tint = AccentSpellMana,
                                        modifier = Modifier.size(cardWidth * 0.14f)
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                if (hasUnitStats) {
                                    val basePow = if (handCard.attachedItems.any { it.setStatsToOneOne }) 1 else template.basePower
                                    val baseHp = if (handCard.attachedItems.any { it.setStatsToOneOne }) 1 else template.baseHealth
                                    val totalPow = basePow + handCard.bonusPower + lvPowBonus + extraPowerBonus
                                    val totalHp = baseHp + handCard.bonusHealth + lvHpBonus + extraHealthBonus
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(GameRadius.badge))
                                            .background(SurfaceElevated)
                                            .border(1.dp, SemanticAttack.copy(alpha = 0.8f), RoundedCornerShape(GameRadius.badge))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$totalPow",
                                            style = statNumericStyle(tinyStatSize, TextPrimary)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(GameSpacing.xs))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(GameRadius.badge))
                                            .background(SurfaceElevated)
                                            .border(1.dp, SemanticDanger.copy(alpha = 0.8f), RoundedCornerShape(GameRadius.badge))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$totalHp",
                                            style = statNumericStyle(tinyStatSize, TextPrimary)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(GameRadius.badge))
                                            .background(SurfaceElevated)
                                            .border(1.dp, AccentIce.copy(alpha = 0.65f), RoundedCornerShape(GameRadius.badge))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = spellSpeedOverride.displayName,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = (infoFontSize.value * 0.90f).coerceAtLeast(7f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentIce,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top-Left Tabular Mana Gem
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(cardWidth * 0.25f)
                        .zIndex(5f)
                        .clip(CircleShape)
                        .background(Color(0xEE0E1A2E))
                        .border(
                            width = 1.2.dp,
                            color = if (playable) AccentIce else BorderSubtle,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$effectiveCost",
                        style = statNumericStyle(tinyStatSize, if (playable) AccentIce else TextSecondary)
                    )
                }

                if (isFleeting || isLeveledUp || isCostReducedAlly) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .zIndex(6f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLeveledUp) {
                            Surface(
                                shape = RoundedCornerShape(GameRadius.badge),
                                color = Color(0xEE0E1A2E),
                                border = BorderStroke(1.dp, AccentIce)
                            ) {
                                Text(
                                    text = "Lv2",
                                    style = statNumericStyle((tinyStatSize.value * 0.78f).coerceAtLeast(8f).sp, AccentIce),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isCostReducedAlly) {
                            Surface(
                                modifier = Modifier.testTag("hand_card_discount_moon_${handCard.instanceId}"),
                                shape = CircleShape,
                                color = Color(0xEE0E1A2E),
                                border = BorderStroke(1.dp, AccentIce)
                            ) {
                                Text(
                                    text = "🌚",
                                    fontSize = (tinyStatSize.value * 0.90f).coerceIn(8.5f, 12f).sp,
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isFleeting) {
                            KeywordIcon(
                                keyword = Keyword.FLEETING,
                                size = cardWidth * 0.16f,
                                contentDescription = Keyword.FLEETING.displayName
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnitToken(
    unit: UnitOnBoard,
    isAttacking: Boolean = false,
    isBlockingLabel: String? = null,
    isSelected: Boolean = false,
    isTargetLocked: Boolean = false,
    isValidBlockCandidate: Boolean = false,
    isDragging: Boolean = false,
    isCombatExpanded: Boolean = false,
    oracleOutcome: OracleUnitOutcome? = null,
    skillDrainDamage: Int? = null,
    tileWidth: Dp = 102.dp,
    tileHeight: Dp = 126.dp,
    statFontSize: TextUnit = 14.sp,
    testTag: String? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spawnScale = remember(unit.instanceId) { Animatable(0.88f) }
    LaunchedEffect(unit.instanceId) {
        spawnScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 210)
        )
    }

    var prevLeveled by remember(unit.instanceId) { mutableStateOf(unit.isLeveledUp) }
    val levelUpScale = remember(unit.instanceId) { Animatable(1f) }
    LaunchedEffect(unit.isLeveledUp) {
        if (!prevLeveled && unit.isLeveledUp) {
            prevLeveled = true
            levelUpScale.snapTo(1.16f)
            levelUpScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            prevLeveled = unit.isLeveledUp
        }
    }

    var prevHealth by remember(unit.instanceId) { mutableIntStateOf(unit.health) }
    var damageDelta by remember(unit.instanceId) { mutableIntStateOf(0) }
    var healDelta by remember(unit.instanceId) { mutableIntStateOf(0) }
    val hitShakeOffset = remember(unit.instanceId) { Animatable(0f) }
    LaunchedEffect(unit.health) {
        when {
            unit.health < prevHealth -> {
                damageDelta = prevHealth - unit.health
                healDelta = 0
                prevHealth = unit.health
                hitShakeOffset.snapTo(8f)
                hitShakeOffset.animateTo(-6f, tween(55))
                hitShakeOffset.animateTo(4f, tween(55))
                hitShakeOffset.animateTo(0f, tween(70))
                kotlinx.coroutines.delay(580)
                damageDelta = 0
            }
            unit.health > prevHealth -> {
                healDelta = unit.health - prevHealth
                damageDelta = 0
                prevHealth = unit.health
                kotlinx.coroutines.delay(740)
                healDelta = 0
            }
            else -> prevHealth = unit.health
        }
    }

    val isChampion = unit.template.isChampion
    val isLeveledChampion = isChampion && unit.isLeveledUp
    val targetBorderColor = when {
        damageDelta > 0 -> SemanticDanger
        healDelta > 0 -> SemanticHeal
        isTargetLocked -> AccentGold
        skillDrainDamage != null && skillDrainDamage > 0 -> Color(0xFFEF4444)
        isSelected -> AccentIce
        isAttacking -> SemanticAttack
        isBlockingLabel != null -> SemanticHeal
        isValidBlockCandidate -> AccentIce
        isLeveledChampion -> AccentIce
        isChampion -> AccentGold
        else -> Color(0xFF7D8B9E)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 150),
        label = "unit_border_color"
    )
    val borderWidth = when {
        isTargetLocked || (skillDrainDamage != null && skillDrainDamage > 0) -> 2.dp
        isCombatExpanded && (isAttacking || isSelected) -> 2.dp
        isChampion || isSelected || isAttacking || isBlockingLabel != null || isValidBlockCandidate -> 1.6.dp
        else -> 1.2.dp
    }

    val regionColor = regionAccentColor(unit.template.region)
    val portraitRes = unitPortraitRes(unit)
    val cardRadius = if (isCombatExpanded) 9.dp else 7.dp

    val activeKeywords = remember(unit) {
        resolveUnitDisplayKeywords(unit)
    }
    val hasBottomBar = unit.template.type != CardType.LANDMARK && (activeKeywords.isNotEmpty() || isChampion)
    val maxStatDigits = maxOf("${unit.strikePower}".length, "${unit.health}".length)
    val baseBadgeFont = maxOf(statFontSize.value * if (isCombatExpanded) 0.96f else 0.92f, tileHeight.value * 0.175f)
        .coerceIn(10.5f, 15.5f)
    val statTextSize = when {
        maxStatDigits >= 3 -> (baseBadgeFont * 0.72f).coerceAtLeast(8.5f).sp
        maxStatDigits == 2 && tileWidth < 58.dp -> (baseBadgeFont * 0.88f).coerceAtLeast(10f).sp
        else -> baseBadgeFont.sp
    }

    Box(
        modifier = modifier
            .alpha(if (isDragging) 0.25f else 1f)
            .graphicsLayer {
                val combinedScale = spawnScale.value * levelUpScale.value
                scaleX = combinedScale
                scaleY = combinedScale
                translationX = hitShakeOffset.value
            }
            .size(width = tileWidth, height = tileHeight)
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = if (hasBottomBar) 5.dp else 2.dp, start = 1.dp, end = 1.dp),
            shape = RoundedCornerShape(cardRadius),
            color = if (unit.isFrostbitten) Color(0xFF172738) else SurfaceBase,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = if (isCombatExpanded) 6.dp else 2.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(
                        targetState = portraitRes,
                        animationSpec = tween(250),
                        label = "unit_portrait_morph"
                    ) { resId ->
                        if (resId != null) {
                            val isFullFrame = isFullFrameCardArt(unit.template.id)
                            AsyncDrawableImage(
                                resId = resId,
                                contentDescription = unit.template.name,
                                contentScale = ContentScale.Crop,
                                alignment = when {
                                    isFullFrame && isCombatExpanded -> androidx.compose.ui.BiasAlignment(0f, -0.35f)
                                    isFullFrame -> Alignment.TopCenter
                                    else -> androidx.compose.ui.BiasAlignment(0f, if (isCombatExpanded) -0.25f else -0.55f)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (isFullFrame) {
                                            Modifier.graphicsLayer {
                                                if (isCombatExpanded) {
                                                    transformOrigin = TransformOrigin(0.44f, 0.36f)
                                                    scaleX = 1.38f
                                                    scaleY = 1.38f
                                                } else {
                                                    transformOrigin = TransformOrigin(0.45f, 0.10f)
                                                    scaleX = 1.76f
                                                    scaleY = 1.76f
                                                }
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
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                regionColor.copy(alpha = 0.34f),
                                                SurfaceElevated,
                                                BgDeep
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(minOf(tileWidth, tileHeight) * 0.44f)
                                        .clip(CircleShape)
                                        .background(regionColor.copy(alpha = 0.18f))
                                        .border(
                                            width = 1.2.dp,
                                            color = (if (isChampion) AccentGold else regionColor).copy(alpha = 0.72f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            unit.template.type == CardType.LANDMARK -> Icons.Outlined.HourglassBottom
                                            isChampion -> Icons.Outlined.StarOutline
                                            else -> Icons.Outlined.SportsKabaddi
                                        },
                                        contentDescription = unit.template.name,
                                        tint = if (isChampion) AccentGold else regionColor,
                                        modifier = Modifier.size(minOf(tileWidth, tileHeight) * 0.27f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Subtle bottom edge scrim so bottom keyword bar pops cleanly without dimming the portrait
                if (hasBottomBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(tileHeight * 0.16f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0x88080D16))
                                )
                            )
                    )
                }

                val isTahmBoardUnit = unit.template.id == "card_tahm_kench" && !unit.isSilenced
                val hasCapturedInside = unit.capturedUnits.isNotEmpty()
                val counterBottomOffset = if (hasBottomBar) 13.dp else 4.dp

                if (unit.template.id == "card_fiora" && !unit.isSilenced) {
                    val killAccent = if (unit.killCount >= 3) SemanticDanger else AccentGold
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = counterBottomOffset)
                            .semantics(mergeDescendants = true) {}
                            .testTag("fiora_kill_counter_${unit.instanceId}"),
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = BgDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, killAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SportsKabaddi,
                                contentDescription = "Số quân Fiora đã hạ gục",
                                tint = killAccent,
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = "${unit.killCount}/4",
                                maxLines = 1,
                                softWrap = false,
                                style = statNumericStyle(
                                    fontSize = 8.5.sp,
                                    color = killAccent
                                )
                            )
                        }
                    }
                }

                if ((isTahmBoardUnit && !unit.isLeveledUp) || hasCapturedInside) {
                    val capturedAlliesCount = unit.capturedUnits.count { it.ownerIsPlayer }
                    val capturedEnemiesCount = unit.capturedUnits.count { !it.ownerIsPlayer }
                    val badgeAccent = when {
                        isTahmBoardUnit && !unit.isLeveledUp && unit.levelProgress >= 2 -> AccentIce
                        hasCapturedInside && capturedAlliesCount > 0 && capturedEnemiesCount > 0 -> AccentGold
                        hasCapturedInside && capturedEnemiesCount > 0 -> SemanticDanger
                        hasCapturedInside && capturedAlliesCount > 0 -> SemanticHeal
                        else -> AccentGold
                    }
                    val counterLabel = if (isTahmBoardUnit && !unit.isLeveledUp) {
                        "${unit.levelProgress.coerceAtMost(3)}/3"
                    } else {
                        "Giam ${unit.capturedUnits.size}"
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = counterBottomOffset)
                            .semantics(mergeDescendants = true) {}
                            .testTag("tahm_capture_counter_${unit.instanceId}"),
                        shape = RoundedCornerShape(GameRadius.badge),
                        color = BgDeep.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, badgeAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = counterLabel,
                                maxLines = 1,
                                softWrap = false,
                                style = statNumericStyle(
                                    fontSize = 8.5.sp,
                                    color = badgeAccent
                                )
                            )
                            unit.capturedUnits.take(3).forEach { cap ->
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (cap.ownerIsPlayer) SemanticHeal else SemanticDanger)
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOP-EDGE: Authentic LoR Amber Attack (left) & Crimson Health (right) Stat Plates
        if (unit.template.type == CardType.LANDMARK) {
            val badgeText = if (unit.template.id == "card_bieu_tuong_bao_to") {
                "x${maxOf(1, unit.sigilStacks)}"
            } else {
                "${unit.countdownRemaining}"
            }
            Surface(
                modifier = Modifier.align(Alignment.TopCenter),
                shape = RoundedCornerShape(GameRadius.badge),
                color = SurfaceBase.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, AccentGold)
            ) {
                Text(
                    text = badgeText,
                    maxLines = 1,
                    softWrap = false,
                    style = statNumericStyle(statTextSize, TextPrimary),
                    modifier = Modifier.padding(horizontal = GameSpacing.sm, vertical = 1.dp)
                )
            }
        } else {
            val badgeHeight = (tileHeight * 0.24f).coerceIn(15.dp, 22.dp)
            val statRowModifier = if (isCombatExpanded) {
                Modifier
                    .align(Alignment.TopCenter)
                    .width((tileWidth * 0.74f).coerceIn(52.dp, 92.dp))
            } else {
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp)
            }
            val atkShape = RoundedCornerShape(topStart = 4.dp, topEnd = 2.dp, bottomStart = 2.dp, bottomEnd = 4.dp)
            val hpShape = RoundedCornerShape(topStart = 2.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 2.dp)
            val atkBorder = if (unit.isFrostbitten) AccentIce else Color(0xFFF0C674)
            val isDamaged = unit.health < unit.maxHealth
            val hpBorder = if (isDamaged) SemanticDanger else Color(0xFFF0C674)

            Row(
                modifier = statRowModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(badgeHeight)
                        .clip(atkShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (unit.isFrostbitten) {
                                    listOf(Color(0xFF285C8A), Color(0xFF143554))
                                } else {
                                    listOf(Color(0xFFE3821B), Color(0xFFA84706))
                                }
                            )
                        )
                        .border(1.1.dp, atkBorder, atkShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${unit.strikePower}",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        style = statNumericStyle(
                            fontSize = statTextSize,
                            color = if (unit.isFrostbitten) AccentIce else Color.White
                        )
                    )
                }

                if (isAttacking || isBlockingLabel != null) {
                    Icon(
                        imageVector = if (isAttacking) Icons.Outlined.SportsKabaddi else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (isAttacking) AccentGold else SemanticHeal,
                        modifier = Modifier.size((badgeHeight * 0.68f).coerceIn(10.dp, 14.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(badgeHeight)
                        .clip(hpShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDamaged) {
                                    listOf(Color(0xFF991B1B), Color(0xFF4C080D))
                                } else {
                                    listOf(Color(0xFFCC282F), Color(0xFF8B1116))
                                }
                            )
                        )
                        .border(1.1.dp, hpBorder, hpShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${unit.health}",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        style = statNumericStyle(
                            fontSize = statTextSize,
                            color = if (isDamaged) Color(0xFFFCA5A5) else Color.White
                        )
                    )
                }
            }
        }

        // BOTTOM-CENTER: Sleek LoR-style Keyword Icon Capsule & Champion Crest (no text clutter)
        if (hasBottomBar) {
            val iconSize = (minOf(tileWidth, tileHeight) * 0.20f).coerceIn(10.dp, 14.dp)
            val maxKeywordsShown = if (isCombatExpanded) 4 else 3
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xEB0E1522))
                    .border(
                        width = 1.dp,
                        color = when {
                            isLeveledChampion -> AccentIce
                            isChampion -> AccentGold
                            else -> Color(0xFF7B8798)
                        },
                        shape = RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 4.dp, vertical = 1.5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isChampion) {
                    Icon(
                        imageVector = if (unit.isLeveledUp) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = if (unit.isLeveledUp) "Tướng đã thăng cấp" else "Tướng",
                        tint = if (unit.isLeveledUp) AccentIce else AccentGold,
                        modifier = Modifier.size(iconSize)
                    )
                }
                activeKeywords.take(maxKeywordsShown).forEach { kw ->
                    KeywordIcon(
                        keyword = kw,
                        size = iconSize,
                        contentDescription = kw.displayName
                    )
                }
            }
        }

        if (skillDrainDamage != null && skillDrainDamage > 0) {
            val topOffset = if (unit.template.type == CardType.LANDMARK) {
                20.dp
            } else {
                (tileHeight * 0.24f).coerceIn(15.dp, 22.dp) + 3.dp
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topOffset)
                    .testTag("vlad_drain_target_${unit.instanceId}"),
                shape = RoundedCornerShape(6.dp),
                color = Color(0xEB7F1D1D),
                border = BorderStroke(1.1.dp, Color(0xFFFCA5A5)),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = "Mục tiêu hút máu của Vladimir",
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = "HÚT -$skillDrainDamage",
                        maxLines = 1,
                        softWrap = false,
                        style = statNumericStyle(
                            fontSize = 8.sp,
                            color = Color(0xFFFEE2E2)
                        )
                    )
                }
            }
        }

        if (unit.hasDeathMark) {
            val markTopOffset = when {
                skillDrainDamage != null && skillDrainDamage > 0 -> {
                    (if (unit.template.type == CardType.LANDMARK) 20.dp else (tileHeight * 0.24f).coerceIn(15.dp, 22.dp) + 3.dp) + 18.dp
                }
                unit.template.type == CardType.LANDMARK -> 20.dp
                else -> (tileHeight * 0.24f).coerceIn(15.dp, 22.dp) + 3.dp
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = markTopOffset)
                    .testTag("death_mark_badge_${unit.instanceId}"),
                shape = RoundedCornerShape(6.dp),
                color = Color(0xEB2A0A12),
                border = BorderStroke(1.1.dp, Color(0xFFFB7185)),
                shadowElevation = 3.dp
            ) {
                Text(
                    text = "TỬ ẤN",
                    maxLines = 1,
                    softWrap = false,
                    style = statNumericStyle(
                        fontSize = 8.sp,
                        color = Color(0xFFFDA4AF)
                    ),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        if (unit.template.type != CardType.LANDMARK && unit.health < unit.maxHealth) {
            val dmgTaken = unit.maxHealth - unit.health
            val dmgTopOffset = (tileHeight * 0.24f).coerceIn(15.dp, 22.dp) + if (isTargetLocked) 18.dp else 2.dp
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = dmgTopOffset, end = 2.dp)
                    .testTag("unit_damage_taken_badge_${unit.instanceId}"),
                shape = RoundedCornerShape(4.dp),
                color = Color(0xEB450A0A),
                border = BorderStroke(1.dp, SemanticDanger),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "-$dmgTaken",
                    maxLines = 1,
                    softWrap = false,
                    style = statNumericStyle(
                        fontSize = (statFontSize.value * 0.66f).coerceIn(8f, 10.5f).sp,
                        color = Color(0xFFFCA5A5)
                    ),
                    modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                )
            }
        }

        if (isTargetLocked) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .testTag("locked_target_badge_${unit.instanceId}"),
                shape = CircleShape,
                color = AccentGold,
                border = BorderStroke(1.dp, TextPrimary)
            ) {
                Text(
                    text = "1",
                    maxLines = 1,
                    softWrap = false,
                    style = statNumericStyle((statFontSize.value * 0.78f).coerceAtLeast(9f).sp, BgDeep),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        if (oracleOutcome != null && (oracleOutcome.willDie || oracleOutcome.healthDelta != 0)) {
            if (oracleOutcome.willDie) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 6.dp, bottom = if (hasBottomBar) 5.dp else 2.dp, start = 1.dp, end = 1.dp)
                        .clip(RoundedCornerShape(cardRadius))
                        .background(Color(0x66450A0A))
                )
            }
            val isHeal = !oracleOutcome.willDie && oracleOutcome.healthDelta > 0
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag(
                        if (oracleOutcome.willDie) {
                            "oracle_unit_die_${unit.instanceId}"
                        } else {
                            "oracle_unit_hp_${unit.instanceId}"
                        }
                    ),
                shape = RoundedCornerShape(6.dp),
                color = when {
                    oracleOutcome.willDie -> Color(0xEB991B1B)
                    isHeal -> Color(0xEB065F46)
                    else -> Color(0xEB78350F)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        oracleOutcome.willDie -> Color(0xFFFCA5A5)
                        isHeal -> Color(0xFF6EE7B7)
                        else -> AccentGold
                    }
                ),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = if (oracleOutcome.willDie) "CHẾT" else "→ ${oracleOutcome.projectedHealth}",
                    maxLines = 1,
                    softWrap = false,
                    style = statNumericStyle(
                        fontSize = (statFontSize.value * 0.72f).coerceIn(8.5f, 11.5f).sp,
                        color = Color.White
                    ),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                )
            }
        }

        // Floating Damage & Heal Delta Pills
        AnimatedVisibility(
            visible = damageDelta > 0 || healDelta > 0,
            enter = fadeIn(tween(130)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val isDamage = damageDelta > 0
            Surface(
                shape = RoundedCornerShape(GameRadius.badge),
                color = if (isDamage) SemanticDanger else SemanticHeal,
                border = BorderStroke(1.2.dp, TextPrimary),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = if (isDamage) "-$damageDelta" else "+$healDelta",
                    style = statNumericStyle((statFontSize.value * 0.96f).coerceAtLeast(10.5f).sp, TextPrimary),
                    modifier = Modifier.padding(horizontal = GameSpacing.xs + 2.dp, vertical = 1.5.dp)
                )
            }
        }
    }
}

@Composable
fun RunDeckDialog(
    runDeck: List<DeckCardEntry>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bộ bài hiện tại (${runDeck.sumOf { it.copies }} lá)",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = AccentGold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Đóng bộ bài", tint = TextSecondary)
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)
            ) {
                items(runDeck, key = { it.cardId }) { entry ->
                    val card = CardCatalog.getCard(entry.cardId)
                    val items = entry.attachedItemIds.map { CardCatalog.getItem(it) }
                    Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                        Text(
                            text = "${entry.copies}x ${card.name}",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        val previewCost = if (items.any { it.overrideCostToOne }) 1 else card.cost
                        CardTile(
                            template = card,
                            effectiveCost = maxOf(0, previewCost - items.sumOf { it.costReduction }),
                            bonusPower = items.sumOf { it.bonusPower },
                            bonusHealth = items.sumOf { it.bonusHealth },
                            attachedItems = items,
                            compact = false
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
fun KeywordGlossaryDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        if (!LocalizationRepository.isLoaded) {
            withContext(Dispatchers.IO) {
                CardCatalog.ensureLocalized(context.applicationContext ?: context)
            }
        }
    }

    var selectedCategory by remember { mutableStateOf<KeywordCategory?>(null) }
    val filteredKeywords = remember(selectedCategory) {
        if (selectedCategory == null) Keyword.entries
        else Keyword.entries.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceBase,
        shape = RoundedCornerShape(GameRadius.panel),
        title = {
            Text(
                text = "Sổ tay từ khóa & luật chơi",
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AccentGold
            )
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 450.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                ) {
                    FilterTag("Tất cả", selectedCategory == null) { selectedCategory = null }
                    FilterTag("Tích cực", selectedCategory == KeywordCategory.COMBAT_POSITIVE) {
                        selectedCategory = KeywordCategory.COMBAT_POSITIVE
                    }
                    FilterTag("Trạng thái", selectedCategory == KeywordCategory.NEGATIVE_STATUS) {
                        selectedCategory = KeywordCategory.NEGATIVE_STATUS
                    }
                }
                Spacer(modifier = Modifier.height(GameSpacing.sm))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(GameSpacing.sm)) {
                    items(filteredKeywords, key = { it.name }) { kw ->
                        Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GameSpacing.sm)
                            ) {
                                KeywordIcon(
                                    keyword = kw,
                                    size = 20.dp,
                                    contentDescription = kw.displayName
                                )
                                Text(
                                    text = kw.displayName + if (kw.isStackable) " (Cộng dồn)" else "",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = when (kw.category) {
                                        KeywordCategory.COMBAT_POSITIVE -> AccentIce
                                        KeywordCategory.NEGATIVE_STATUS -> SemanticDanger
                                        KeywordCategory.CARD_PROPERTY -> AccentGold
                                    }
                                )
                            }
                            Text(
                                text = kw.description,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            HorizontalDivider(color = BorderSubtle)
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(GameSpacing.sm))
                        Text(
                            text = "Điều kiện trạng thái",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AccentGold
                        )
                    }
                    items(StateCondition.entries, key = { it.name }) { sc ->
                        Column(verticalArrangement = Arrangement.spacedBy(GameSpacing.xs)) {
                            Text(
                                text = sc.displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = SemanticHeal
                            )
                            Text(
                                text = sc.description,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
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
private fun FilterTag(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(GameRadius.control),
        color = if (selected) SurfaceElevated else BgDeep,
        border = BorderStroke(1.dp, if (selected) BorderGoldMuted else BorderSubtle)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = if (selected) AccentGold else TextSecondary,
            modifier = Modifier.padding(horizontal = GameSpacing.md, vertical = GameSpacing.sm)
        )
    }
}
