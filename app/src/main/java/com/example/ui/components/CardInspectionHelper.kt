package com.example.ui.components

import androidx.compose.runtime.Immutable
import com.example.engine.CombatState
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.DeckCardEntry
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.RelicTemplate
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.isLurker

enum class InspectModifierTone {
    ITEM,
    DISCOUNT,
    BUFF,
    DEBUFF,
    STATUS
}

@Immutable
data class InspectModifierRow(
    val title: String,
    val detail: String,
    val tone: InspectModifierTone,
    val testTag: String? = null
)

@Immutable
data class CardInspectItemEntry(
    val item: ItemTemplate,
    val count: Int = 1,
    val isNewInRun: Boolean = false
)

@Immutable
data class CardInspectGearEntry(
    val card: CardTemplate,
    val forgeBonus: Int = 0
)

@Immutable
data class CardInspectionModel(
    val template: CardTemplate,
    val effectiveCost: Int,
    val baseCost: Int,
    val effectivePower: Int,
    val basePower: Int,
    val effectiveHealth: Int,
    val maxHealth: Int,
    val baseHealth: Int,
    val hasUnitStats: Boolean,
    val spellSpeed: SpellSpeed,
    val keywords: List<Keyword>,
    val description: String,
    val isLeveledUp: Boolean,
    val isLevel3: Boolean = false,
    val modifiers: List<InspectModifierRow>,
    val equippedRelics: List<RelicTemplate> = emptyList(),
    val attachedItems: List<CardInspectItemEntry> = emptyList(),
    val equippedGear: CardInspectGearEntry? = null
)

private fun formatSignedStat(powerDelta: Int, healthDelta: Int): String {
    val pStr = if (powerDelta >= 0) "+$powerDelta" else "$powerDelta"
    val hStr = if (healthDelta >= 0) "+$healthDelta" else "$healthDelta"
    return "$pStr|$hStr"
}

private fun formatCostDelta(delta: Int): String =
    if (delta < 0) "$delta Tiêu hao" else "+$delta Tiêu hao"

internal fun itemInspectSummary(item: ItemTemplate, copies: Int): String {
    val base = item.description.trim()
    if (copies <= 1) return base
    val parts = buildList {
        val totalPow = item.bonusPower * copies
        val totalHp = item.bonusHealth * copies
        if (totalPow != 0 || totalHp != 0) add(formatSignedStat(totalPow, totalHp))
        val totalCostRed = item.costReduction * copies
        if (totalCostRed > 0) add("-$totalCostRed Tiêu hao")
        if (item.allGrantedKeywords.isNotEmpty()) {
            add(item.allGrantedKeywords.joinToString(", ") { it.displayName })
        }
    }
    return if (parts.isNotEmpty()) parts.joinToString(" • ") else "$base (x$copies)"
}

private fun groupAttachedItems(
    attachedItems: List<ItemTemplate>,
    baseItemIds: List<String>?
): List<CardInspectItemEntry> {
    if (attachedItems.isEmpty()) return emptyList()
    val baseRemaining = baseItemIds?.toMutableList()
    val grouped = linkedMapOf<String, Pair<ItemTemplate, Int>>()
    val addedFromRunCount = linkedMapOf<String, Int>()
    attachedItems.forEach { item ->
        val prev = grouped[item.id]
        grouped[item.id] = item to ((prev?.second ?: 0) + 1)
        if (baseRemaining != null) {
            val removed = baseRemaining.remove(item.id)
            if (!removed) {
                addedFromRunCount[item.id] = (addedFromRunCount[item.id] ?: 0) + 1
            }
        }
    }
    return grouped.values.map { (item, count) ->
        val newCount = addedFromRunCount[item.id] ?: 0
        CardInspectItemEntry(
            item = item,
            count = count,
            isNewInRun = baseRemaining != null && newCount > 0 && baseItemIds.isNotEmpty()
        )
    }
}

private fun appendAggregatedNotes(
    notes: List<com.example.model.CardModifierEntry>,
    out: MutableList<InspectModifierRow>
): Triple<Int, Int, Int> {
    if (notes.isEmpty()) return Triple(0, 0, 0)
    var totalCost = 0
    var totalPow = 0
    var totalHp = 0
    val bySource = linkedMapOf<String, Triple<Int, Int, Int>>()
    notes.forEach { entry ->
        totalCost += entry.costDelta
        totalPow += entry.powerDelta
        totalHp += entry.healthDelta
        val prev = bySource[entry.source] ?: Triple(0, 0, 0)
        bySource[entry.source] = Triple(
            prev.first + entry.costDelta,
            prev.second + entry.powerDelta,
            prev.third + entry.healthDelta
        )
    }
    bySource.forEach { (source, deltas) ->
        val (c, p, h) = deltas
        val parts = buildList {
            if (c != 0) add(formatCostDelta(c))
            if (p != 0 || h != 0) add(formatSignedStat(p, h))
        }
        if (parts.isNotEmpty()) {
            val tone = when {
                c < 0 && p >= 0 && h >= 0 -> InspectModifierTone.DISCOUNT
                c > 0 || p < 0 || h < 0 -> InspectModifierTone.DEBUFF
                else -> InspectModifierTone.BUFF
            }
            out.add(InspectModifierRow(title = source, detail = parts.joinToString(", "), tone = tone))
        }
    }
    return Triple(totalCost, totalPow, totalHp)
}

object CardInspectionHelper {

    fun fromHandCard(
        card: HandCardInstance,
        combat: CombatState?,
        baseDeck: List<DeckCardEntry>? = null,
        isFleetingOverride: Boolean? = null,
        isLeveledUpOverride: Boolean? = null,
        isLevel3Override: Boolean? = null,
        spellSpeedOverride: SpellSpeed? = null,
        equippedRelicsOverride: List<RelicTemplate>? = null
    ): CardInspectionModel {
        val tmpl = card.template
        val isLeveledUp = isLeveledUpOverride
            ?: (tmpl.isChampion && combat?.leveledUpPlayerChampionIds?.contains(tmpl.id) == true)
        val isLevel3 = isLevel3Override
            ?: (tmpl.id == "card_mordekaiser" && combat?.mordekaiserLv3Unlocked == true)
        val isFleeting = isFleetingOverride
            ?: (combat?.effectiveIsFleeting(card) ?: card.isFleeting)
        val spellSpeed = spellSpeedOverride
            ?: (combat?.effectiveSpellSpeed(tmpl) ?: tmpl.spellSpeed)

        val lv2PowBonus = if (isLeveledUp && tmpl.isChampion) tmpl.levelUpPowerBonus else 0
        val lv2HpBonus = if (isLeveledUp && tmpl.isChampion) tmpl.levelUpHealthBonus else 0
        val lv3PowBonus = if (isLevel3 && tmpl.id == "card_mordekaiser") 1 else 0
        val lv3HpBonus = if (isLevel3 && tmpl.id == "card_mordekaiser") 1 else 0
        val lvPowBonus = lv2PowBonus + lv3PowBonus
        val lvHpBonus = lv2HpBonus + lv3HpBonus
        val lvExtraKeywords = if (isLeveledUp && tmpl.isChampion) {
            when (tmpl.id) {
                "card_tryndamere" -> setOf(Keyword.OVERWHELM, Keyword.TOUGH, Keyword.FEARSOME)
                "card_nasus" -> setOf(Keyword.SPELLSHIELD)
                "card_vladimir" -> setOf(Keyword.REGENERATION)
                "card_xin_zhao" -> setOf(Keyword.OVERWHELM, Keyword.CHALLENGER, Keyword.QUICK_ATTACK)
                "card_reksai" -> setOf(Keyword.OVERWHELM)
                else -> emptySet()
            }
        } else emptySet()

        val hasUnitStats = tmpl.type == CardType.UNIT ||
            tmpl.type == CardType.CHAMPION ||
            tmpl.type == CardType.EQUIPMENT

        val baseItemPow = if (card.attachedItems.any { it.setStatsToOneOne }) 1 else tmpl.basePower
        val baseItemHp = if (card.attachedItems.any { it.setStatsToOneOne }) 1 else tmpl.baseHealth
        val mistBonus = if (tmpl.id == "card_encroaching_mist") (combat?.playerMistStatBonus ?: 0) else 0
        val viegoBonus = if (tmpl.id == "card_viego") (combat?.playerViegoStatBonus ?: 0) else 0
        val livingShadowBonus = if (tmpl.id == "card_living_shadow") (combat?.playerLivingShadowStatBonus ?: 0) else 0
        val lurkBonus = if (card.isLurker()) {
            combat?.playerLurkBonus ?: 0
        } else 0
        val xersaiDeathHpBonus = combat?.playerXersaiDeathHealthBonuses?.get(tmpl.id) ?: 0
        val spiritBonus = tmpl.spiritStacks + card.attachedItems.sumOf { it.spiritStacks }
        val effectivePow = baseItemPow + card.bonusPower + lvPowBonus + mistBonus + viegoBonus + livingShadowBonus + lurkBonus
        val effectiveHp = baseItemHp + card.bonusHealth + lvHpBonus + mistBonus + viegoBonus + livingShadowBonus + xersaiDeathHpBonus
        val effectiveCost = combat?.effectivePlayCost(card) ?: maxOf(0, card.effectiveCost - card.roundTempCostReduction)

        val modifiers = mutableListOf<InspectModifierRow>()
        val baseDeckItems = baseDeck?.firstOrNull { it.cardId == tmpl.id }?.attachedItemIds
        val itemEntries = groupAttachedItems(card.attachedItems, baseDeckItems)
        val resolvedRelics = equippedRelicsOverride ?: if (combat != null && tmpl.isChampion) combat.equippedRelics else emptyList()

        // Tracked combat/hand modifier notes
        val (notedCostDelta, notedPowDelta, notedHpDelta) = appendAggregatedNotes(card.modifierNotes, modifiers)

        // Dynamic CombatState cost modifiers (not baked into card.effectiveCost)
        var dynamicCostDelta = 0
        if (combat != null) {
            val isSpell = tmpl.type == CardType.SPELL
            val isUnit = tmpl.type == CardType.UNIT || tmpl.type == CardType.CHAMPION
            if (isSpell && combat.activePowers.any { it.id == "pow_spellslinger" }) {
                dynamicCostDelta -= 1
                modifiers.add(InspectModifierRow("Xạ Thủ Phép Thuật", "-1 Tiêu hao", InspectModifierTone.DISCOUNT))
            }
            if (card.isCreated && combat.activePowers.any { it.id == "pow_wild_inspiration" }) {
                dynamicCostDelta -= 1
                modifiers.add(InspectModifierRow("Cảm Hứng Hoang Dã", "-1 Tiêu hao", InspectModifierTone.DISCOUNT))
            }
            val p0048Count = combat.activePowers.count { it.id == "P0048" }
            if (p0048Count > 0) {
                if (isSpell) {
                    val d = -2 * p0048Count
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Cái Giá Của Tiến Bộ", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
                if (isUnit) {
                    val d = p0048Count
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Cái Giá Của Tiến Bộ", formatCostDelta(d), InspectModifierTone.DEBUFF))
                }
            }
            if (tmpl.rarity == Rarity.EPIC) {
                val p0680Count = combat.activePowers.count { it.id == "P0680" }
                if (p0680Count > 0) {
                    val d = -2 * p0680Count
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Cuộc Phiêu Lưu Sử Thi", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
            }
            if (combat.playerCardsPlayedThisRound == 0) {
                val p0222Count = combat.activePowers.count { it.id == "P0222" }
                val d = -(combat.startingDeckSize / 20) * p0222Count
                if (d < 0) {
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Áp Đảo Quân Số", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
            }
            if (isSpell) {
                val r0061Count = combat.equippedRelics.count { it.id == "R0061" }
                val champSpellId = CardCatalog.championSpellIdFor(CardCatalog.championCardIdFor(combat.championId))
                if (r0061Count > 0 && champSpellId != null && tmpl.id == champSpellId) {
                    val d = -r0061Count
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Echoing Spirit", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
            }
            if (tmpl.isChampion) {
                if (combat.playerChampionCostReductionEverywhere > 0) {
                    val d = -combat.playerChampionCostReductionEverywhere
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Giảm tiêu hao Tướng", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
                val starGemCount = combat.activeStarGemStacks()
                if (starGemCount > 0) {
                    val d = -2 * starGemCount
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Ngọc Tinh Tú", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
                val discipleCount = combat.equippedRelics.count { it.id == "R0060" }
                val allyUnitsOnBoard = combat.playerBoard.count { it.template.type != CardType.LANDMARK }
                if (discipleCount > 0 && allyUnitsOnBoard > 0) {
                    val d = -allyUnitsOnBoard * discipleCount
                    dynamicCostDelta += d
                    modifiers.add(InspectModifierRow("Đệ Tử Bóng Đêm", formatCostDelta(d), InspectModifierTone.DISCOUNT))
                }
                if (combat.playerPlunderActive) {
                    val plunderRelics = combat.equippedRelics.filter { it.id == "R0012" || it.id == "R0065" }
                    if (plunderRelics.isNotEmpty()) {
                        val d = -2 * plunderRelics.size
                        dynamicCostDelta += d
                        modifiers.add(
                            InspectModifierRow(
                                plunderRelics.first().name,
                                formatCostDelta(d),
                                InspectModifierTone.DISCOUNT
                            )
                        )
                    }
                }
            }
            if (isSpell && combat.playerHand.any { it.template.id == "card_curse_suppression" }) {
                dynamicCostDelta += 1
                modifiers.add(InspectModifierRow("Lời Nguyền Áp Chế", "+1 Tiêu hao", InspectModifierTone.DEBUFF))
            }
            if (tmpl.id == "card_clash_of_giants" && combat.playerElementalAndSkillsPlayed > 0) {
                val d = -minOf(10, combat.playerElementalAndSkillsPlayed)
                dynamicCostDelta += d
                modifiers.add(InspectModifierRow("Nguyên Tố & Kỹ Năng", formatCostDelta(d), InspectModifierTone.DISCOUNT))
            }
            if (tmpl.id == "card_remembrance" && combat.playerAlliesDiedCountThisRound > 0) {
                val d = -combat.playerAlliesDiedCountThisRound
                dynamicCostDelta += d
                modifiers.add(InspectModifierRow("Đồng minh đã hy sinh", formatCostDelta(d), InspectModifierTone.DISCOUNT))
            }
            if (tmpl.id == "card_than_ve_diet_vong" && combat.playerEightPlusSummonedCount >= 5) {
                modifiers.add(InspectModifierRow("Triệu hồi 5+ quân 8+ NL", "Tiêu hao → 0", InspectModifierTone.DISCOUNT))
            }
            if (combat.isTitanicInHand(card)) {
                val sigilDiscount = combat.playerBoard
                    .filter { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
                    .sumOf { maxOf(1, it.sigilStacks) }
                if (sigilDiscount > 0) {
                    dynamicCostDelta -= sigilDiscount
                    modifiers.add(InspectModifierRow("Biểu Tượng Bão Tố", "-$sigilDiscount Tiêu hao", InspectModifierTone.DISCOUNT))
                }
            }
        }

        // Residual untracked cost difference (e.g., direct test setup or untracked cost mutators)
        val itemCostFloor = if (card.attachedItems.any { it.overrideCostToOne }) 1 else tmpl.cost
        val expectedRawCost = maxOf(0, itemCostFloor - card.attachedItems.sumOf { it.costReduction } + notedCostDelta + dynamicCostDelta)
        val residualCostDiff = effectiveCost - expectedRawCost
        if (residualCostDiff != 0) {
            if (card.zed1StarDiscountedThisRound && notedCostDelta == 0 && residualCostDiff < 0) {
                modifiers.add(
                    InspectModifierRow(
                        "Pow 1★ Zed (Thu Hoạch Bóng Đêm)",
                        formatCostDelta(residualCostDiff),
                        InspectModifierTone.DISCOUNT
                    )
                )
            } else if (card.roundTempCostReduction > 0 && notedCostDelta == 0 && residualCostDiff < 0) {
                modifiers.add(
                    InspectModifierRow(
                        "Giảm tiêu hao vòng này",
                        formatCostDelta(residualCostDiff),
                        InspectModifierTone.DISCOUNT
                    )
                )
            } else {
                modifiers.add(
                    InspectModifierRow(
                        "Thay đổi tiêu hao",
                        formatCostDelta(residualCostDiff),
                        if (residualCostDiff < 0) InspectModifierTone.DISCOUNT else InspectModifierTone.DEBUFF
                    )
                )
            }
        }

        // Dynamic global hand stat bonuses
        if (mistBonus > 0) {
            modifiers.add(InspectModifierRow("Sương Đen", "+$mistBonus|+$mistBonus", InspectModifierTone.BUFF))
        }
        if (viegoBonus > 0) {
            modifiers.add(InspectModifierRow("Hào quang Viego", "+$viegoBonus|+$viegoBonus", InspectModifierTone.BUFF))
        }
        if (livingShadowBonus > 0) {
            modifiers.add(InspectModifierRow("Song Trảo Bóng Tối", "+$livingShadowBonus|+$livingShadowBonus", InspectModifierTone.BUFF))
        }
        if (lurkBonus > 0) {
            modifiers.add(InspectModifierRow("Rình Rập", "+$lurkBonus|+0", InspectModifierTone.BUFF))
        }
        if (xersaiDeathHpBonus > 0) {
            modifiers.add(InspectModifierRow("Di Truyền Hư Không (2★)", "+0|+$xersaiDeathHpBonus", InspectModifierTone.BUFF))
        }
        if (isLeveledUp && tmpl.isChampion) {
            modifiers.add(
                InspectModifierRow(
                    "Thăng Cấp 2",
                    formatSignedStat(lv2PowBonus, lv2HpBonus),
                    InspectModifierTone.BUFF
                )
            )
        }
        if (isLevel3 && tmpl.id == "card_mordekaiser") {
            modifiers.add(
                InspectModifierRow(
                    "Thăng Cấp 3 (6★)",
                    formatSignedStat(lv3PowBonus, lv3HpBonus),
                    InspectModifierTone.BUFF
                )
            )
        }

        // Residual stat difference beyond attached items + tracked notes
        if (hasUnitStats) {
            val itemPowSum = card.attachedItems.sumOf { it.bonusPower }
            val itemHpSum = card.attachedItems.sumOf { it.bonusHealth }
            val expectedPow = baseItemPow + itemPowSum + notedPowDelta + lvPowBonus + mistBonus + viegoBonus + livingShadowBonus + lurkBonus
            val expectedHp = baseItemHp + itemHpSum + notedHpDelta + lvHpBonus + mistBonus + viegoBonus + livingShadowBonus + xersaiDeathHpBonus
            val resPow = effectivePow - expectedPow
            val resHp = effectiveHp - expectedHp
            if (resPow != 0 || resHp != 0) {
                val tone = if (resPow < 0 || resHp < 0) InspectModifierTone.DEBUFF else InspectModifierTone.BUFF
                modifiers.add(InspectModifierRow("Hiệu ứng trong trận", formatSignedStat(resPow, resHp), tone))
            }
        }

        // Extra keywords beyond base template + item-granted keywords
        val itemKeywords = card.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
        val addedKeywords = (card.extraKeywords + listOfNotNull(card.voidlingRoundKeyword) + lvExtraKeywords) - tmpl.keywords - itemKeywords
        if (addedKeywords.isNotEmpty()) {
            modifiers.add(
                InspectModifierRow(
                    "Từ khóa thêm",
                    addedKeywords.joinToString(", ") { it.displayName },
                    InspectModifierTone.BUFF
                )
            )
        }

        if (isFleeting && !tmpl.keywords.contains(Keyword.FLEETING)) {
            modifiers.add(InspectModifierRow("Phù Du", "Hủy cuối vòng", InspectModifierTone.STATUS))
        }
        if (card.isCreated) {
            modifiers.add(InspectModifierRow("Được tạo ra", "Không thuộc deck gốc", InspectModifierTone.STATUS))
        }
        if (spiritBonus > tmpl.spiritStacks) {
            modifiers.add(
                InspectModifierRow(
                    "Tinh Linh",
                    "+${spiritBonus - tmpl.spiritStacks}|+${spiritBonus - tmpl.spiritStacks}",
                    InspectModifierTone.BUFF
                )
            )
        }
        if (tmpl.id == "card_mordekaiser" && !isLeveledUp && combat != null) {
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp 2",
                    detail = "${combat.mordekaiserAllyDeathsProgress}/15 đồng minh",
                    tone = InspectModifierTone.STATUS,
                    testTag = "hand_inspect_mordekaiser_progress"
                )
            )
        }
        if (tmpl.id == "card_mordekaiser" &&
            combat != null &&
            combat.championId == "champ_mordekaiser" &&
            combat.starLevel >= 6 &&
            !isLevel3
        ) {
            val soulDetail = if (isLeveledUp) {
                "${combat.mordekaiserSoulsCollected}/13 Linh Hồn"
            } else {
                "Cần đạt Cấp 2 (${combat.mordekaiserSoulsCollected}/13)"
            }
            modifiers.add(
                InspectModifierRow(
                    title = "Vương Quốc Linh Hồn (Lv3)",
                    detail = soulDetail,
                    tone = InspectModifierTone.STATUS,
                    testTag = "hand_inspect_mordekaiser_souls"
                )
            )
        }

        val allKeywords = (tmpl.keywords + card.extraKeywords + listOfNotNull(card.voidlingRoundKeyword) + itemKeywords + lvExtraKeywords)
            .distinct()
            .toList()

        return CardInspectionModel(
            template = tmpl,
            effectiveCost = effectiveCost,
            baseCost = tmpl.cost,
            effectivePower = effectivePow,
            basePower = tmpl.basePower,
            effectiveHealth = effectiveHp,
            maxHealth = effectiveHp,
            baseHealth = tmpl.baseHealth,
            hasUnitStats = hasUnitStats,
            spellSpeed = spellSpeed,
            keywords = allKeywords,
            description = tmpl.description,
            isLeveledUp = isLeveledUp,
            isLevel3 = isLevel3,
            modifiers = modifiers,
            equippedRelics = resolvedRelics,
            attachedItems = itemEntries
        )
    }

    fun fromBoardUnit(
        unit: UnitOnBoard,
        combat: CombatState?,
        baseDeck: List<DeckCardEntry>? = null
    ): CardInspectionModel {
        val tmpl = unit.template
        val modifiers = mutableListOf<InspectModifierRow>()

        val baseDeckItems = if (unit.ownerIsPlayer) baseDeck?.firstOrNull { it.cardId == tmpl.id }?.attachedItemIds else null
        val itemEntries = groupAttachedItems(unit.attachedItems, baseDeckItems)
        val resolvedRelics = if (unit.ownerIsPlayer && combat != null && tmpl.isChampion) combat.equippedRelics else emptyList()

        val gear = unit.equippedGear
        val gearPow = if (gear != null) gear.basePower + unit.equippedGearForgeBonus else 0
        val gearHp = if (gear != null) gear.baseHealth + unit.equippedGearForgeBonus else 0
        val gearEntry = gear?.let { CardInspectGearEntry(card = it, forgeBonus = unit.equippedGearForgeBonus) }

        val (_, notedPowDelta, notedHpDelta) = appendAggregatedNotes(unit.modifierNotes, modifiers)

        val lv2PowBonus = if (unit.isLeveledUp && tmpl.isChampion) tmpl.levelUpPowerBonus else 0
        val lv2HpBonus = if (unit.isLeveledUp && tmpl.isChampion) tmpl.levelUpHealthBonus else 0
        val lv3PowBonus = if (unit.isLevel3 && tmpl.id == "card_mordekaiser") 1 else 0
        val lv3HpBonus = if (unit.isLevel3 && tmpl.id == "card_mordekaiser") 1 else 0
        val lvPowBonus = lv2PowBonus + lv3PowBonus
        val lvHpBonus = lv2HpBonus + lv3HpBonus
        if (unit.isLeveledUp && tmpl.isChampion) {
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp 2",
                    detail = formatSignedStat(lv2PowBonus, lv2HpBonus),
                    tone = InspectModifierTone.BUFF,
                    testTag = if (tmpl.id == "card_zed") "unit_inspect_zed_lv2" else null
                )
            )
        }
        if (unit.isLevel3 && tmpl.id == "card_mordekaiser") {
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp 3 (6★)",
                    detail = formatSignedStat(lv3PowBonus, lv3HpBonus),
                    tone = InspectModifierTone.BUFF,
                    testTag = "unit_inspect_mordekaiser_lv3"
                )
            )
        }

        val tempPow = combat?.roundTempPowerBuffs?.get(unit.instanceId) ?: 0
        val tempHp = combat?.roundTempHealthBuffs?.get(unit.instanceId) ?: 0
        if (tempPow != 0 || tempHp != 0) {
            modifiers.add(
                InspectModifierRow(
                    title = "Buff tạm vòng này",
                    detail = formatSignedStat(tempPow, tempHp),
                    tone = if (tempPow < 0 || tempHp < 0) InspectModifierTone.DEBUFF else InspectModifierTone.BUFF
                )
            )
        }

        val supPow = combat?.roundSupportPowerBuffs?.get(unit.instanceId) ?: 0
        val supHp = combat?.roundSupportHealthBuffs?.get(unit.instanceId) ?: 0
        if (supPow != 0 || supHp != 0) {
            modifiers.add(
                InspectModifierRow(
                    title = "Hỗ Trợ vòng này",
                    detail = formatSignedStat(supPow, supHp),
                    tone = InspectModifierTone.BUFF
                )
            )
        }

        val spiritGain = unit.spiritStacks - tmpl.spiritStacks
        if (spiritGain > 0) {
            modifiers.add(InspectModifierRow("Tinh Linh", "+$spiritGain|+$spiritGain", InspectModifierTone.BUFF))
        }
        if (unit.impactStacks > tmpl.impactStacks) {
            modifiers.add(InspectModifierRow("Va Chạm", "x${unit.impactStacks}", InspectModifierTone.BUFF))
        }

        // Residual stat difference (auras, combat buffs, damage taken, frostbite, gloom)
        val hasUnitStats = tmpl.type != CardType.LANDMARK
        if (hasUnitStats) {
            val basePow = if (unit.attachedItems.any { it.setStatsToOneOne }) 1 else tmpl.basePower
            val baseHp = if (unit.attachedItems.any { it.setStatsToOneOne }) 1 else tmpl.baseHealth
            val itemPow = unit.attachedItems.sumOf { it.bonusPower }
            val itemHp = unit.attachedItems.sumOf { it.bonusHealth }
            val expectedRawPow = basePow + itemPow + gearPow + notedPowDelta + lvPowBonus + tempPow + supPow
            val expectedMaxHp = baseHp + itemHp + gearHp + notedHpDelta + lvHpBonus + tempHp + supHp
            val otherPowDelta = unit.power - expectedRawPow
            val otherHpDelta = unit.maxHealth - expectedMaxHp
            if (otherPowDelta != 0 || otherHpDelta != 0) {
                val tone = if (otherPowDelta < 0 || otherHpDelta < 0) InspectModifierTone.DEBUFF else InspectModifierTone.BUFF
                modifiers.add(InspectModifierRow("Thay đổi chỉ số", formatSignedStat(otherPowDelta, otherHpDelta), tone))
            }
            if (unit.isFrostbitten || unit.frostbiteReduction != null) {
                modifiers.add(
                    InspectModifierRow(
                        title = "Đóng Băng",
                        detail = "Công → ${unit.effectivePower}",
                        tone = InspectModifierTone.DEBUFF
                    )
                )
            }
            if (unit.roundPowerDebuff > 0) {
                modifiers.add(
                    InspectModifierRow(
                        title = "Giảm Sức Mạnh vòng này",
                        detail = "-${unit.roundPowerDebuff}|-0",
                        tone = InspectModifierTone.DEBUFF
                    )
                )
            }
            if (unit.gloomStacks > 0) {
                modifiers.add(
                    InspectModifierRow(
                        title = "U Ám",
                        detail = "-${unit.gloomStacks}|-${unit.gloomStacks}",
                        tone = InspectModifierTone.DEBUFF
                    )
                )
            }
            val disabledTraits = combat?.roundDisabledPositiveTraits?.get(unit.instanceId)
            if (disabledTraits != null) {
                val traitNames = buildList {
                    disabledTraits.keywords.forEach { add(it.displayName) }
                    if (disabledTraits.impactStacks > 0 && Keyword.IMPACT !in disabledTraits.keywords) {
                        add("${Keyword.IMPACT.displayName} x${disabledTraits.impactStacks}")
                    }
                    if (disabledTraits.hasDeathless && Keyword.DEATHLESS !in disabledTraits.keywords) {
                        add(Keyword.DEATHLESS.displayName)
                    }
                }
                modifiers.add(
                    InspectModifierRow(
                        title = "Vô hiệu hóa đặc điểm có lợi (Vòng này)",
                        detail = if (traitNames.isNotEmpty()) traitNames.joinToString(", ") else "Đang bị vô hiệu hóa",
                        tone = InspectModifierTone.DEBUFF
                    )
                )
            }
        }

        val itemKws = unit.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
        val gearKws = gear?.keywords.orEmpty()
        val displayKws = resolveUnitDisplayKeywords(unit)
        val extraKws = displayKws.filterNot { it in tmpl.keywords || it in itemKws || it in gearKws }
        if (extraKws.isNotEmpty()) {
            modifiers.add(
                InspectModifierRow(
                    title = "Từ khóa thêm",
                    detail = extraKws.joinToString(", ") { it.displayName },
                    tone = InspectModifierTone.BUFF
                )
            )
        }

        // Concise active statuses & counters
        if (unit.hasDeathMark) {
            modifiers.add(InspectModifierRow("Tử Ấn", "Chịu thêm sát thương", InspectModifierTone.DEBUFF))
        }
        val activeStatusNames = buildList {
            if (unit.hasBarrier) add(Keyword.BARRIER.displayName)
            if (unit.hasSpellShield) add(Keyword.SPELLSHIELD.displayName)
            if (unit.isStunned) add(Keyword.STUN.displayName)
            if (unit.isSilenced) add(Keyword.SILENCE.displayName)
            if (unit.isShackled) add(Keyword.SHACKLED.displayName)
            if (unit.hasDeathless) add(Keyword.DEATHLESS.displayName)
        }
        if (activeStatusNames.isNotEmpty()) {
            modifiers.add(
                InspectModifierRow(
                    title = "Trạng thái",
                    detail = activeStatusNames.joinToString(", "),
                    tone = InspectModifierTone.STATUS
                )
            )
        }
        if (tmpl.id == "card_bieu_tuong_bao_to" && !unit.isSilenced) {
            val stacks = maxOf(1, unit.sigilStacks)
            modifiers.add(
                InspectModifierRow(
                    title = "Cộng dồn x$stacks",
                    detail = "-$stacks Tiêu hao (Khổng Lồ)",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_sigil_stacks"
                )
            )
        }
        if (tmpl.id == "card_fiora" && !unit.isSilenced) {
            modifiers.add(
                InspectModifierRow(
                    title = "Hạ gục",
                    detail = "${unit.killCount}/4",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_fiora_kills"
                )
            )
        }
        if (tmpl.id == "card_viego" && !unit.isLeveledUp && !unit.isSilenced) {
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp",
                    detail = "${unit.levelProgress}/20",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_viego_progress"
                )
            )
        }
        if (tmpl.id == "card_tahm_kench" && !unit.isLeveledUp && !unit.isSilenced) {
            modifiers.add(
                InspectModifierRow(
                    title = "Bắt Giữ",
                    detail = "${unit.levelProgress}/3",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_tahm_progress"
                )
            )
        }
        if (tmpl.id == "card_zed" && !unit.isLeveledUp && !unit.isSilenced) {
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp",
                    detail = "${unit.levelProgress}/2",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_zed_progress"
                )
            )
        }
        if (tmpl.id == "card_mordekaiser" && !unit.isLeveledUp && !unit.isSilenced) {
            val progress = combat?.mordekaiserAllyDeathsProgress ?: unit.levelProgress
            modifiers.add(
                InspectModifierRow(
                    title = "Thăng Cấp 2",
                    detail = "$progress/15 đồng minh",
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_mordekaiser_progress"
                )
            )
        }
        if (tmpl.id == "card_mordekaiser" &&
            combat != null &&
            combat.championId == "champ_mordekaiser" &&
            combat.starLevel >= 6 &&
            !unit.isLevel3
        ) {
            val isLv2Ready = (unit.isLeveledUp && !unit.isSilenced) ||
                combat.leveledUpPlayerChampionIds.contains("card_mordekaiser")
            val soulDetail = if (isLv2Ready) {
                "${combat.mordekaiserSoulsCollected}/13 Linh Hồn"
            } else {
                "Cần đạt Cấp 2 (${combat.mordekaiserSoulsCollected}/13)"
            }
            modifiers.add(
                InspectModifierRow(
                    title = "Vương Quốc Linh Hồn (Lv3)",
                    detail = soulDetail,
                    tone = InspectModifierTone.STATUS,
                    testTag = "unit_inspect_mordekaiser_souls"
                )
            )
        }
        if (tmpl.type == CardType.LANDMARK && unit.countdownRemaining > 0) {
            modifiers.add(
                InspectModifierRow(
                    title = "Đếm ngược",
                    detail = "${unit.countdownRemaining} vòng",
                    tone = InspectModifierTone.STATUS
                )
            )
        }
        if (unit.capturedUnits.isNotEmpty()) {
            modifiers.add(
                InspectModifierRow(
                    title = "Đang giữ (${unit.capturedUnits.size})",
                    detail = unit.capturedUnits.joinToString(", ") { "${it.template.name} ${it.effectivePower}|${it.health}" },
                    tone = InspectModifierTone.STATUS
                )
            )
        }

        return CardInspectionModel(
            template = tmpl,
            effectiveCost = tmpl.cost,
            baseCost = tmpl.cost,
            effectivePower = unit.strikePower,
            basePower = tmpl.basePower,
            effectiveHealth = unit.health,
            maxHealth = unit.maxHealth,
            baseHealth = tmpl.baseHealth,
            hasUnitStats = hasUnitStats,
            spellSpeed = tmpl.spellSpeed,
            keywords = displayKws,
            description = tmpl.description,
            isLeveledUp = unit.isLeveledUp,
            isLevel3 = unit.isLevel3,
            modifiers = modifiers,
            equippedRelics = resolvedRelics,
            attachedItems = itemEntries,
            equippedGear = gearEntry
        )
    }

    fun fromSpellStackEntry(entry: SpellStackEntry): CardInspectionModel {
        val tmpl = entry.card
        val modifiers = mutableListOf<InspectModifierRow>()
        val itemEntries = groupAttachedItems(entry.attachedItems, null)
        if (entry.damageBonus > 0) {
            modifiers.add(
                InspectModifierRow(
                    title = "Sát thương cộng thêm",
                    detail = "+${entry.damageBonus}",
                    tone = InspectModifierTone.BUFF
                )
            )
        }
        val itemCostFloor = if (entry.attachedItems.any { it.overrideCostToOne }) 1 else tmpl.cost
        val effCost = maxOf(0, itemCostFloor - entry.attachedItems.sumOf { it.costReduction })
        val itemKws = entry.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
        return CardInspectionModel(
            template = tmpl,
            effectiveCost = effCost,
            baseCost = tmpl.cost,
            effectivePower = tmpl.basePower,
            basePower = tmpl.basePower,
            effectiveHealth = tmpl.baseHealth,
            maxHealth = tmpl.baseHealth,
            baseHealth = tmpl.baseHealth,
            hasUnitStats = false,
            spellSpeed = tmpl.spellSpeed,
            keywords = (tmpl.keywords + itemKws).distinct(),
            description = tmpl.description,
            isLeveledUp = false,
            modifiers = modifiers,
            attachedItems = itemEntries
        )
    }

    fun fromDeckEntry(
        card: CardTemplate,
        attachedItems: List<ItemTemplate>,
        baseDeck: List<DeckCardEntry>? = null,
        equippedRelics: List<RelicTemplate> = emptyList()
    ): CardInspectionModel {
        val fakeHand = HandCardInstance(
            instanceId = "preview_${card.id}",
            template = card,
            attachedItems = attachedItems,
            effectiveCost = maxOf(
                0,
                (if (attachedItems.any { it.overrideCostToOne }) 1 else card.cost) - attachedItems.sumOf { it.costReduction }
            ),
            bonusPower = attachedItems.sumOf { it.bonusPower },
            bonusHealth = attachedItems.sumOf { it.bonusHealth },
            extraKeywords = attachedItems.flatMap { it.allGrantedKeywords }.toSet()
        )
        return fromHandCard(
            card = fakeHand,
            combat = null,
            baseDeck = baseDeck,
            equippedRelicsOverride = equippedRelics
        )
    }
}
