package com.example.engine

import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.isBaronNashorCardId

/**
 * Kết quả mô phỏng một cặp giao tranh (hoặc đòn đánh không bị chặn)
 * có tính trước sát thương từ hàng chờ phép (spellStack), thứ tự đánh (Quick Attack / Double Attack),
 * Giáp (Tough / Barrier), Đóng Băng (Frostbite) và Áp Đảo (Overwhelm).
 */
data class PairSimulationResult(
    val attackerDies: Boolean,
    val blockerDies: Boolean,
    val blockerDiedOnStack: Boolean,
    val attackerDiedOnStack: Boolean,
    val damageToDefenderNexus: Int,
    val damageToAttackerNexusHeal: Int,
    val blockerDamageTaken: Int,
    val attackerDamageTaken: Int
)

/**
 * Bộ định giá ThreatScore & mô phỏng giao tranh tổng quát theo Quy-tắc-AI.pdf (Phần 2.1 & 2.2).
 */
object CombatSimulator {

    /**
     * ThreatScore = (CurrentAttack * 1.5) + CurrentHealth + KeywordBonus + RoleBonus
     */
    fun threatScore(unit: UnitOnBoard, state: CombatState? = null): Double {
        if (unit.template.type == CardType.LANDMARK) {
            return 3.0 + unit.template.cost * 0.6
        }
        val baseStats = (unit.effectivePower * 1.5) + unit.health.toDouble()
        val kwBonus = if (unit.isSilenced) 0.0 else keywordBonus(unit)
        val roleBonus = roleBonus(unit, state)
        val barrierBonus = if (unit.hasBarrier) 1.5 else 0.0
        val spellShieldBonus = if (unit.hasSpellShield) 1.2 else 0.0
        val deathlessBonus = if (unit.hasDeathless) 2.2 else 0.0
        return baseStats + kwBonus + roleBonus + barrierBonus + spellShieldBonus + deathlessBonus
    }

    private fun keywordBonus(unit: UnitOnBoard): Double {
        var bonus = 0.0
        val kws = unit.keywords
        if (kws.contains(Keyword.DOUBLE_ATTACK)) bonus += 4.5
        if (kws.contains(Keyword.OVERWHELM)) bonus += 3.0
        if (kws.contains(Keyword.ELUSIVE)) bonus += 2.8
        if (kws.contains(Keyword.QUICK_ATTACK)) bonus += 2.5
        if (kws.contains(Keyword.LIFESTEAL)) bonus += 2.5
        if (kws.contains(Keyword.REGENERATION)) bonus += 2.0
        if (kws.contains(Keyword.CHALLENGER)) bonus += 1.8
        if (kws.contains(Keyword.FEARSOME)) bonus += 1.5
        if (kws.contains(Keyword.TOUGH)) bonus += 1.5
        if (kws.contains(Keyword.FATED)) bonus += 1.2
        if (kws.contains(Keyword.AUGMENT)) bonus += 1.2
        if (kws.contains(Keyword.BRASH)) bonus += 1.0
        if (kws.contains(Keyword.FORMIDABLE)) bonus += 1.5
        if (kws.contains(Keyword.IMPACT)) bonus += 1.0 * maxOf(1, unit.impactStacks)
        if (kws.contains(Keyword.EPHEMERAL)) bonus -= 1.5
        if (kws.contains(Keyword.IMMOBILE) || kws.contains(Keyword.CANT_BLOCK)) bonus -= 1.0
        return bonus
    }

    private fun roleBonus(unit: UnitOnBoard, state: CombatState?): Double {
        if (unit.isSilenced) return 0.0
        var bonus = 0.0
        if (unit.template.isChampion) {
            bonus += 4.0
            if (unit.template.id == "card_fiora") {
                bonus += when {
                    unit.killCount >= 3 -> 24.0
                    unit.killCount == 2 -> 10.0
                    unit.killCount == 1 -> 4.0
                    else -> 1.5
                }
            }
            if (unit.template.id == "card_tahm_kench" && unit.capturedUnits.isNotEmpty()) {
                bonus += unit.capturedUnits.size * 2.5
            }
            if (!unit.isLeveledUp) {
                val nearLevel = unit.levelProgress > 0 ||
                    (unit.template.id == "card_anivia" && ((state?.playerMaxMana ?: 0) >= 8 || state?.isEnlightened == true)) ||
                    (unit.template.id == "card_lux" && unit.levelProgress >= 3) ||
                    (unit.template.id == "card_yasuo" && (state?.enemiesStunnedCount ?: 0) >= 2) ||
                    (unit.template.id == "card_ashe" && (state?.enemiesFrostbittenCount ?: 0) >= 2) ||
                    (unit.template.id == "card_nasus" && unit.effectivePower >= 8) ||
                    (unit.template.id == "card_zed" && unit.levelProgress >= 1)
                if (nearLevel) bonus += 2.5
                if ((unit.template.id == "card_lux" && unit.levelProgress >= 4) ||
                    (unit.template.id == "card_viego" && unit.levelProgress >= 12)
                ) {
                    bonus += 3.0
                }
            }
        } else if (unit.capturedUnits.isNotEmpty()) {
            bonus += unit.capturedUnits.size * 2.0
        }
        // Đơn vị dạng Trứng hồi sinh / hiệu ứng đầu vòng / tạo bài liên tục
        if (unit.template.id == "card_eggnivia") {
            bonus += 5.5
        } else if (unit.template.id in continuousEffectUnitIds) {
            bonus += 2.5
        }
        return bonus
    }

    private val continuousEffectUnitIds = setOf(
        "card_anivia",
        "card_mortal_prophet",
        "card_braum",
        "card_garen",
        "card_jinx",
        "card_karma",
        "card_viktor",
        "card_lux",
        "card_viego",
        "card_dawnspeakers",
        "card_invasive_hydravine",
        "card_fleetfeather_tracker",
        "card_vladimir",
        "card_huyet_do",
        "card_huyet_giam"
    )

    /**
     * PlayValue = (ThreatScore + PlayEffectValue) / (ManaCost + 1)
     */
    fun playValue(card: CardTemplate, state: CombatState): Double {
        val simulatedUnit = UnitOnBoard(
            instanceId = "sim_${card.id}",
            template = card,
            ownerIsPlayer = false,
            power = card.basePower,
            health = card.baseHealth,
            maxHealth = card.baseHealth,
            keywords = card.keywords,
            impactStacks = card.impactStacks,
            hasBarrier = card.keywords.contains(Keyword.BARRIER),
            hasSpellShield = card.keywords.contains(Keyword.SPELLSHIELD),
            hasDeathless = card.keywords.contains(Keyword.DEATHLESS)
        )
        var effectValue = 0.0
        if (card.keywords.contains(Keyword.CHALLENGER)) {
            val highThreatKillable = state.playerBoard
                .filter { it.template.type != CardType.LANDMARK && card.basePower >= it.health }
                .maxOfOrNull { threatScore(it, state) } ?: 0.0
            if (highThreatKillable >= 6.0) {
                effectValue += 4.0 + (highThreatKillable * 0.25)
            }
        }
        when (card.effectType) {
            CardEffectType.FROSTBITE_TARGET,
            CardEffectType.SUCCUMB_TO_THE_COLD -> {
                val maxPlayerAtk = state.playerBoard.maxOfOrNull { it.effectivePower } ?: 0
                if (maxPlayerAtk > 0) effectValue += maxPlayerAtk * 1.1 + 1.5
            }
            CardEffectType.DEAL_DAMAGE_ANY,
            CardEffectType.FINAL_SPARK_DAMAGE,
            CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS,
            CardEffectType.ICE_SHARD_DAMAGE -> {
                val lowHpCount = state.playerBoard.count { it.template.type != CardType.LANDMARK && it.health <= card.effectValue.coerceAtLeast(1) }
                effectValue += lowHpCount * 2.5 + 1.5
            }
            CardEffectType.ENTOMB_UNIT,
            CardEffectType.VENGEANCE_KILL -> {
                val bestThreat = state.playerBoard
                    .filter {
                        it.template.type != CardType.LANDMARK &&
                            !isBaronNashorCardId(it.template.id) &&
                            !it.hasSpellShield &&
                            !isAttackingXinZhao6StarSpellImmune(state, it)
                    }
                    .maxOfOrNull { threatScore(it, state) } ?: 0.0
                effectValue += bestThreat
            }
            CardEffectType.BURIED_IN_ICE -> {
                val totalThreat = state.playerBoard
                    .filter { it.template.type != CardType.LANDMARK && !it.hasSpellShield && !isAttackingXinZhao6StarSpellImmune(state, it) }
                    .sumOf { threatScore(it, state) }
                effectValue += totalThreat
            }
            CardEffectType.STUN_TARGET -> {
                if (state.playerBoard.isNotEmpty()) effectValue += 3.0
            }
            CardEffectType.KIET_SUC -> {
                val bestAtk = state.playerBoard.filter { it.template.type != CardType.LANDMARK }.maxOfOrNull { it.effectivePower } ?: 0
                if (bestAtk > 0) effectValue += minOf(2, bestAtk) * 1.1 + 1.5
            }
            CardEffectType.CAT_LUN -> {
                val eligible = state.playerBoard.filter { it.template.type != CardType.LANDMARK }
                if (eligible.isNotEmpty()) effectValue += eligible.size.coerceAtMost(2) * 2.2 + 1.5
            }
            CardEffectType.MAU_TRONG_NUOC -> {
                val killable = state.playerBoard.count { it.template.type != CardType.LANDMARK && !it.hasBarrier && it.health <= 1 }
                effectValue += killable * 2.0 + if (!state.enemyHasAttackToken && state.enemyBoard.isNotEmpty()) 4.0 else 0.5
            }
            else -> {}
        }
        val isViegoAggro = CombatEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) == "VIEGO_DOMINION" ||
            state.enemyBoard.any { it.template.id == "card_viego" && !it.isSilenced }
        if (isViegoAggro) {
            if (card.keywords.contains(Keyword.OVERWHELM)) effectValue += 2.2
            if (card.keywords.contains(Keyword.FEARSOME)) effectValue += 1.2
        }

        if (card.id == "card_crystal_stormbird" || card.id == "card_flame_eyed_caprine") {
            val lowHpPlayers = state.playerBoard.count { it.health <= 2 }
            effectValue += lowHpPlayers * 2.2 + 1.5
        } else if (card.id == "card_rhasa") {
            effectValue += minOf(2, state.playerBoard.size) * 4.0
        } else if (card.id == "card_brightsteel_protector" && state.enemyBoard.isNotEmpty()) {
            effectValue += 2.5
        } else if ((card.id == "card_laurent_bladekeeper" || card.id == "card_xin_laurent_bladekeeper") && state.enemyBoard.isNotEmpty()) {
            effectValue += 4.0
        } else if (card.id == "card_cithria_can_truong" && state.enemyBoard.isNotEmpty()) {
            effectValue += state.enemyBoard.size * 1.2
        } else if (card.id == "card_tiana_crownguard" && state.enemyBoard.isNotEmpty()) {
            effectValue += state.enemyBoard.size * 1.5
        } else if (card.id == "card_camavoran_soldier" || card.id == "card_invasive_hydravine") {
            effectValue += 3.5 + state.enemyMistStatBonus * 1.5
        } else if (card.id == "card_camavoran_dragon") {
            effectValue += 2.5
        } else if (card.id == "card_fading_icon") {
            effectValue += 2.2
        } else if (card.id == "card_hau_dai_vien" && state.playerBoard.any { it.template.type != CardType.LANDMARK && !it.isStunned }) {
            effectValue += 3.0
        } else if (card.id == "card_nghe_nhan") {
            val bestRecall = state.playerBoard
                .filter { it.template.type != CardType.LANDMARK && it.effectivePower < simulatedUnit.effectivePower }
                .maxByOrNull { threatScore(it, state) }
            if (bestRecall != null) {
                effectValue += threatScore(bestRecall, state) * 0.8 + 1.5
            }
        } else if (card.id == "card_xersai_bao_hieu") {
            effectValue += 1.5
        } else if (card.id == "card_bay_dan_quai_sung") {
            val targets = state.playerBoard.count { it.template.type != CardType.LANDMARK }.coerceAtMost(2)
            effectValue += targets * 2.5
        } else if (card.id == "card_quai_vat_hu_khong") {
            effectValue += state.enemyUniqueKeywordsSeen.size * 1.4
        } else if (card.id == "card_su_gia_bay_dan" && state.enemyBoard.any { it.template.type != CardType.LANDMARK && !it.isSilenced }) {
            effectValue += 3.5
        } else if (card.id == "card_noi_kinh_hoang_an_minh" && state.playerBoard.any { it.template.type != CardType.LANDMARK && !it.hasSpellShield }) {
            effectValue += 4.0
        } else if (card.id == "card_bo_hu_khong") {
            effectValue += 1.5
        }

        if (card.requiresAllySacrificeOnPlay) {
            val expendable = state.enemyBoard
                .filter { it.template.type != CardType.LANDMARK && !it.template.isChampion }
                .minByOrNull { threatScore(it, state) }
            if (expendable == null) {
                return -10.0
            }
            effectValue -= threatScore(expendable, state) * 0.7
        }

        val baseScore = threatScore(simulatedUnit, state) + effectValue
        return baseScore / (card.cost + 1.0)
    }

    /**
     * Tính trước hiệu ứng của hàng chờ phép (spellStack) lên một đơn vị cụ thể trên sân.
     * Trả về: Triple(remainingHp, isNeutralizedByStunOrRecall, isFrostbittenByStack)
     */
    private fun simulatePendingStackOnUnit(
        unit: UnitOnBoard,
        pendingStack: List<SpellStackEntry>,
        state: CombatState?
    ): Triple<Int, Boolean, Boolean> {
        if (pendingStack.isEmpty()) return Triple(unit.health, false, unit.isFrostbitten)

        var hp = unit.health
        var hasBarrier = unit.hasBarrier
        var hasSpellShield = unit.hasSpellShield
        val isTough = !unit.isSilenced && unit.keywords.contains(Keyword.TOUGH)
        var neutralized = unit.isStunned || unit.isShackled
        var frostbitten = unit.isFrostbitten

        // Stack resolves LIFO
        val cancelledIds = computeCancelledStackIds(pendingStack)
        for (entry in pendingStack.reversed()) {
            if (entry.id in cancelledIds) continue
            val isHostileToUnit = entry.sourceIsPlayer != unit.ownerIsPlayer
            val card = entry.card
            val hitsUnit = when (card.effectType) {
                CardEffectType.GLACIAL_STORM_SKILL,
                CardEffectType.SKITTERING_RECLUSE_SKILL -> isHostileToUnit
                CardEffectType.ICE_SHARD_DAMAGE ->
                    unit.template.type != CardType.LANDMARK
                CardEffectType.BURIED_IN_ICE ->
                    isHostileToUnit && unit.template.type != CardType.LANDMARK
                CardEffectType.WINGS_OF_CRYOPHOENIX ->
                    !unit.template.isChampion && unit.template.id != "card_wild_mystics"
                CardEffectType.STUN_TARGET,
                CardEffectType.RECALL_OR_STUN,
                CardEffectType.FROSTBITE_TARGET,
                CardEffectType.SUCCUMB_TO_THE_COLD,
                CardEffectType.FROSTBITE_TWO,
                CardEffectType.ANIVIA_CHAMPION_SPELL,
                CardEffectType.DEAL_DAMAGE_ANY,
                CardEffectType.FINAL_SPARK_DAMAGE,
                CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS,
                CardEffectType.DRAIN,
                CardEffectType.VILE_FEAST,
                CardEffectType.CANNON_BARRAGE_SKILL,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_1,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_2,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_3,
                CardEffectType.KIET_SUC,
                CardEffectType.CAT_LUN,
                CardEffectType.MAU_TRONG_NUOC,
                CardEffectType.VENGEANCE_KILL,
                CardEffectType.ENTOMB_UNIT -> entry.targetUnitId
                    ?.split("|")
                    ?.any { it.trim() == unit.instanceId } == true
                CardEffectType.VOID_HORROR_STRIKE -> {
                    val parts = entry.targetUnitId?.split("|") ?: emptyList()
                    val oppId = (if (parts.size >= 2) parts[1] else parts.firstOrNull())?.trim()
                    isHostileToUnit && oppId == unit.instanceId
                }
                CardEffectType.SACRIFICE_DAMAGE -> {
                    val parts = entry.targetUnitId?.split("|")
                    val sacId = parts?.getOrNull(0)?.trim()
                    val dmgId = parts?.getOrNull(1)?.trim()
                    (sacId == unit.instanceId && !isHostileToUnit) || (dmgId == unit.instanceId && isHostileToUnit)
                }
                CardEffectType.POSSESS_UNIT ->
                    isHostileToUnit && entry.targetUnitId?.trim() == unit.instanceId
                CardEffectType.VLADIMIR_CRIMSON_PACT -> {
                    val parts = entry.targetUnitId?.split("|") ?: emptyList()
                    val allyHit = parts.getOrNull(0)?.split(",")?.any { it.trim() == unit.instanceId } == true && !isHostileToUnit
                    val enemyHit = (parts.getOrNull(1) ?: parts.getOrNull(0))?.trim() == unit.instanceId && isHostileToUnit
                    allyHit || enemyHit
                }
                CardEffectType.VLADIMIR_ATTACK_SKILL ->
                    !isHostileToUnit && entry.targetUnitId?.split(",")?.any { it.trim() == unit.instanceId } == true
                CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL -> {
                    val parts = entry.targetUnitId?.split("|") ?: emptyList()
                    val allyHit = parts.getOrNull(0)?.trim() == unit.instanceId && !isHostileToUnit
                    val enemyHit = parts.getOrNull(1)?.trim() == unit.instanceId && isHostileToUnit
                    allyHit || enemyHit
                }
                CardEffectType.HO_MAU ->
                    !isHostileToUnit && entry.targetUnitId?.trim() == unit.instanceId
                CardEffectType.THUY_TRIEU_MAU -> {
                    val parts = entry.targetUnitId?.split("|") ?: emptyList()
                    if (parts.size >= 2) {
                        val allyHit = !isHostileToUnit && parts[0].split(",").any { it.trim() == unit.instanceId }
                        val finalHit = parts[1].trim() == unit.instanceId
                        allyHit || finalHit
                    } else {
                        entry.targetUnitId?.trim() == unit.instanceId
                    }
                }
                else -> false
            }
            if (!hitsUnit) continue

            if (isHostileToUnit) {
                if (state != null && isAttackingXinZhao6StarSpellImmune(state, unit)) {
                    continue
                }
                if (hasSpellShield) {
                    hasSpellShield = false
                    continue
                }
            }

            when (card.effectType) {
                CardEffectType.STUN_TARGET, CardEffectType.RECALL_OR_STUN, CardEffectType.POSSESS_UNIT,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_3 -> {
                    neutralized = true
                }
                CardEffectType.HO_MAU -> {
                    hasSpellShield = true
                    neutralized = true
                }
                CardEffectType.ENTOMB_UNIT, CardEffectType.VENGEANCE_KILL, CardEffectType.BURIED_IN_ICE -> {
                    if (!isBaronNashorCardId(unit.template.id)) {
                        hp = 0
                        neutralized = true
                    }
                }
                CardEffectType.VOID_HORROR_STRIKE -> {
                    val parts = entry.targetUnitId?.split("|") ?: emptyList()
                    val strikerId = parts.getOrNull(0)?.trim().orEmpty()
                    val strikerBoard = if (entry.sourceIsPlayer) state?.playerBoard else state?.enemyBoard
                    val striker = strikerBoard?.find { it.instanceId == strikerId }
                        ?: strikerBoard?.find { it.template.id == "card_noi_kinh_hoang_an_minh" }
                    val rawDmg = striker?.strikePower ?: 5
                    if (rawDmg > 0) {
                        if (hasBarrier) {
                            hasBarrier = false
                        } else {
                            val afterTough = if (isTough) maxOf(0, rawDmg - 1) else rawDmg
                            hp -= afterTough
                        }
                    }
                }
                CardEffectType.FROSTBITE_TARGET,
                CardEffectType.SUCCUMB_TO_THE_COLD,
                CardEffectType.FROSTBITE_TWO,
                CardEffectType.ANIVIA_CHAMPION_SPELL -> {
                    frostbitten = true
                }
                CardEffectType.GLACIAL_STORM_SKILL,
                CardEffectType.SKITTERING_RECLUSE_SKILL,
                CardEffectType.ICE_SHARD_DAMAGE,
                CardEffectType.WINGS_OF_CRYOPHOENIX,
                CardEffectType.DEAL_DAMAGE_ANY,
                CardEffectType.FINAL_SPARK_DAMAGE,
                CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS,
                CardEffectType.DRAIN,
                CardEffectType.VILE_FEAST,
                CardEffectType.CANNON_BARRAGE_SKILL,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_1,
                CardEffectType.XIN_ZHAO_SPELL_STAGE_2,
                CardEffectType.MAU_TRONG_NUOC,
                CardEffectType.SACRIFICE_DAMAGE,
                CardEffectType.VLADIMIR_CRIMSON_PACT,
                CardEffectType.VLADIMIR_ATTACK_SKILL,
                CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL,
                CardEffectType.THUY_TRIEU_MAU -> {
                    if (card.effectType == CardEffectType.SACRIFICE_DAMAGE && !isHostileToUnit) {
                        hp = 0
                    } else if (card.effectType == CardEffectType.VLADIMIR_CRIMSON_PACT ||
                        card.effectType == CardEffectType.THUY_TRIEU_MAU
                    ) {
                        val perAllyDmg = if (state != null) {
                            CombatEngine.calculateFinalDamage(
                                baseDamage = maxOf(1, card.effectValue),
                                card = card,
                                state = state,
                                sourceIsPlayer = entry.sourceIsPlayer,
                                extraBonus = entry.damageBonus
                            )
                        } else {
                            maxOf(1, card.effectValue) + entry.damageBonus
                        }
                        val parts = entry.targetUnitId?.split("|") ?: emptyList()
                        val selectedAllies = if (parts.size >= 2) {
                            parts[0].split(",").map { it.trim() }.filter { it.isNotBlank() }
                        } else emptyList()
                        val finalTarget = if (parts.size >= 2) parts[1].trim() else entry.targetUnitId?.trim()
                        val rawDmg = if (card.effectType == CardEffectType.THUY_TRIEU_MAU) {
                            (if (!isHostileToUnit && unit.instanceId in selectedAllies) perAllyDmg else 0) +
                                (if (finalTarget == unit.instanceId) selectedAllies.size * perAllyDmg else 0)
                        } else if (!isHostileToUnit) {
                            perAllyDmg
                        } else {
                            selectedAllies.size * perAllyDmg
                        }
                        if (rawDmg > 0) {
                            if (hasBarrier) {
                                hasBarrier = false
                            } else {
                                val afterTough = if (isTough) maxOf(0, rawDmg - 1) else rawDmg
                                hp -= afterTough
                            }
                        }
                    } else {
                        val baseDmg = when (card.effectType) {
                            CardEffectType.VLADIMIR_ATTACK_SKILL -> maxOf(1, card.effectValue)
                            CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL -> maxOf(1, card.effectValue)
                            else -> card.effectValue
                        }
                        val rawDmg = if (!isHostileToUnit && card.effectType == CardEffectType.QUAN_DOAN_THIET_GIAP_SKILL) {
                            baseDmg
                        } else if (state != null) {
                            CombatEngine.calculateFinalDamage(
                                baseDamage = baseDmg,
                                card = card,
                                state = state,
                                sourceIsPlayer = entry.sourceIsPlayer,
                                extraBonus = entry.damageBonus
                            )
                        } else {
                            baseDmg + entry.damageBonus
                        }
                        if (rawDmg > 0) {
                            if (hasBarrier) {
                                hasBarrier = false
                            } else {
                                val afterTough = if (isTough) maxOf(0, rawDmg - 1) else rawDmg
                                hp -= afterTough
                            }
                        }
                    }
                }
                else -> {}
            }
        }
        return Triple(hp, neutralized, frostbitten)
    }

    /**
     * Mô phỏng một cặp giao tranh attacker vs blocker có xét spellStack, Tough, Barrier,
     * Frostbite, Quick Attack, Double Attack và Overwhelm.
     */
    fun simulatePair(
        attacker: UnitOnBoard,
        blocker: UnitOnBoard?,
        pendingStack: List<SpellStackEntry> = emptyList(),
        state: CombatState? = null
    ): PairSimulationResult {
        val (atkHpAfterStack, atkNeutralized, atkFrost) = simulatePendingStackOnUnit(attacker, pendingStack, state)
        val attackerDiedOnStack = atkHpAfterStack <= 0 && !attacker.hasDeathless
        if (attackerDiedOnStack || atkNeutralized) {
            val blkDiedOnStack = if (blocker != null) {
                val (blkHp, _, _) = simulatePendingStackOnUnit(blocker, pendingStack, state)
                blkHp <= 0 && !blocker.hasDeathless
            } else false
            return PairSimulationResult(
                attackerDies = attackerDiedOnStack,
                blockerDies = blkDiedOnStack,
                blockerDiedOnStack = blkDiedOnStack,
                attackerDiedOnStack = attackerDiedOnStack,
                damageToDefenderNexus = 0,
                damageToAttackerNexusHeal = 0,
                blockerDamageTaken = if (blocker != null) maxOf(0, blocker.health - simulatePendingStackOnUnit(blocker, pendingStack, state).first) else 0,
                attackerDamageTaken = maxOf(0, attacker.health - atkHpAfterStack)
            )
        }

        val atkIsFormidable = !attacker.isSilenced && attacker.keywords.contains(Keyword.FORMIDABLE)
        val rawAtkPower = when {
            atkIsFormidable -> atkHpAfterStack
            atkFrost -> 0
            else -> attacker.strikePower
        }.coerceAtLeast(0)
        val atkHasOverwhelm = !attacker.isSilenced && attacker.keywords.contains(Keyword.OVERWHELM)
        val atkHasQuick = !attacker.isSilenced &&
            (attacker.keywords.contains(Keyword.QUICK_ATTACK) || attacker.keywords.contains(Keyword.DOUBLE_ATTACK))
        val atkHasDouble = !attacker.isSilenced && attacker.keywords.contains(Keyword.DOUBLE_ATTACK)
        val atkHasLifesteal = !attacker.isSilenced && attacker.keywords.contains(Keyword.LIFESTEAL)
        val atkTough = !attacker.isSilenced && attacker.keywords.contains(Keyword.TOUGH)
        val atkImpact = if (!attacker.isSilenced) attacker.impactStacks else 0

        if (blocker == null) {
            val strikes = if (atkHasDouble) 2 else 1
            val nexusDmg = (rawAtkPower * strikes) + atkImpact
            val lifestealHeal = if (atkHasLifesteal) rawAtkPower * strikes else 0
            return PairSimulationResult(
                attackerDies = false,
                blockerDies = false,
                blockerDiedOnStack = false,
                attackerDiedOnStack = false,
                damageToDefenderNexus = nexusDmg,
                damageToAttackerNexusHeal = lifestealHeal,
                blockerDamageTaken = 0,
                attackerDamageTaken = maxOf(0, attacker.health - atkHpAfterStack)
            )
        }

        val (blkHpAfterStack, _, blkFrost) = simulatePendingStackOnUnit(blocker, pendingStack, state)
        val blockerDiedOnStack = blkHpAfterStack <= 0 && !blocker.hasDeathless
        if (blockerDiedOnStack) {
            val strikes = if (atkHasDouble) 2 else 1
            val nexusDmg = if (atkHasOverwhelm) {
                (rawAtkPower * strikes) + atkImpact
            } else {
                // Ô chặn trống nhưng nếu đã khóa chặn không Overwhelm vẫn tính Impact;
                // nếu chưa khóa chặn (AI đang cân nhắc đặt blocker), không có lý do tự sát nếu không cứu được gì.
                atkImpact
            }
            val lifestealHeal = if (atkHasLifesteal && atkHasOverwhelm) rawAtkPower * strikes else 0
            return PairSimulationResult(
                attackerDies = false,
                blockerDies = true,
                blockerDiedOnStack = true,
                attackerDiedOnStack = false,
                damageToDefenderNexus = nexusDmg,
                damageToAttackerNexusHeal = lifestealHeal,
                blockerDamageTaken = blocker.health,
                attackerDamageTaken = maxOf(0, attacker.health - atkHpAfterStack)
            )
        }

        val blkIsFormidable = !blocker.isSilenced && blocker.keywords.contains(Keyword.FORMIDABLE)
        val rawBlkPower = when {
            blkIsFormidable -> blkHpAfterStack
            blkFrost -> 0
            else -> blocker.strikePower
        }.coerceAtLeast(0)
        val blkTough = !blocker.isSilenced && blocker.keywords.contains(Keyword.TOUGH)
        var blkBarrier = blocker.hasBarrier
        var atkBarrier = attacker.hasBarrier

        var curAtkHp = atkHpAfterStack
        var curBlkHp = blkHpAfterStack
        var totalNexusDmg = atkImpact
        var totalAtkDealt = 0

        fun applyStrikeToBlocker(power: Int): Int {
            if (power <= 0) return 0
            if (atkHasOverwhelm) {
                val absorbed = minOf(power, maxOf(0, curBlkHp))
                val bleed = maxOf(0, power - maxOf(0, curBlkHp))
                totalNexusDmg += bleed
                if (blkBarrier) {
                    blkBarrier = false
                    totalAtkDealt += bleed
                    return bleed
                } else {
                    val unitDmg = if (blkTough) maxOf(0, absorbed - 1) else absorbed
                    curBlkHp -= unitDmg
                    totalAtkDealt += unitDmg + bleed
                    return unitDmg + bleed
                }
            } else {
                if (blkBarrier) {
                    blkBarrier = false
                    return 0
                }
                val unitDmg = if (blkTough) maxOf(0, power - 1) else power
                curBlkHp -= unitDmg
                totalAtkDealt += unitDmg
                return unitDmg
            }
        }

        fun applyStrikeToAttacker(power: Int) {
            if (power <= 0) return
            if (atkBarrier) {
                atkBarrier = false
                return
            }
            val unitDmg = if (atkTough) maxOf(0, power - 1) else power
            curAtkHp -= unitDmg
        }

        if (atkHasQuick) {
            applyStrikeToBlocker(rawAtkPower)
            val blockerKilledFirst = curBlkHp <= 0 && !blocker.hasDeathless
            if (!blockerKilledFirst) {
                applyStrikeToAttacker(rawBlkPower)
            }
            if (atkHasDouble && (curAtkHp > 0 || attacker.hasDeathless)) {
                if (blockerKilledFirst) {
                    if (atkHasOverwhelm) {
                        totalNexusDmg += rawAtkPower
                        totalAtkDealt += rawAtkPower
                    }
                } else {
                    applyStrikeToBlocker(rawAtkPower)
                }
            }
        } else {
            applyStrikeToBlocker(rawAtkPower)
            applyStrikeToAttacker(rawBlkPower)
        }

        val atkDies = curAtkHp <= 0 && !attacker.hasDeathless
        val blkDies = curBlkHp <= 0 && !blocker.hasDeathless
        val lifestealHeal = if (atkHasLifesteal) totalAtkDealt else 0

        return PairSimulationResult(
            attackerDies = atkDies,
            blockerDies = blkDies,
            blockerDiedOnStack = false,
            attackerDiedOnStack = false,
            damageToDefenderNexus = totalNexusDmg,
            damageToAttackerNexusHeal = lifestealHeal,
            blockerDamageTaken = maxOf(0, blocker.health - curBlkHp),
            attackerDamageTaken = maxOf(0, attacker.health - curAtkHp)
        )
    }

    /**
     * Mô phỏng tổng sát thương lọt vào Nhà Chính đối phương nếu toàn bộ [attackers] tấn công ngay lập tức
     * và đối phương xếp đội hình chặn tối ưu nhất (giảm tối đa sát thương vào Nhà Chính).
     */
    fun simulateOptimalDefenseTotalDamage(
        attackers: List<UnitOnBoard>,
        defenders: List<UnitOnBoard>,
        pendingStack: List<SpellStackEntry>,
        state: CombatState?
    ): Int {
        if (attackers.isEmpty()) return 0
        val availableDefenders = defenders.filter { it.canBlock }.toMutableList()
        var totalNexusDmg = 0

        // Sắp xếp kẻ tấn công nguy hiểm nhất (sát thương không bị chặn cao nhất) trước để hậu vệ chặn tối ưu
        val sortedAttackers = attackers.sortedByDescending {
            simulatePair(it, null, pendingStack, state).damageToDefenderNexus
        }
        for (atk in sortedAttackers) {
            val unblockedDmg = simulatePair(atk, null, pendingStack, state).damageToDefenderNexus
            val eligible = availableDefenders.filter { it.canBlockAttacker(atk) }
            if (eligible.isEmpty()) {
                totalNexusDmg += unblockedDmg
                continue
            }
            // Bên phòng thủ chọn blocker giảm được nhiều sát thương Nexus nhất (ưu tiên blocker sống sót)
            val bestDef = eligible.minWithOrNull(
                compareBy<UnitOnBoard> { simulatePair(atk, it, pendingStack, state).damageToDefenderNexus }
                    .thenBy { if (simulatePair(atk, it, pendingStack, state).blockerDies) 1 else 0 }
                    .thenBy { threatScore(it, state) }
            )
            if (bestDef != null) {
                val sim = simulatePair(atk, bestDef, pendingStack, state)
                if (sim.damageToDefenderNexus < unblockedDmg) {
                    availableDefenders.remove(bestDef)
                    totalNexusDmg += sim.damageToDefenderNexus
                } else {
                    totalNexusDmg += unblockedDmg
                }
            } else {
                totalNexusDmg += unblockedDmg
            }
        }
        return totalNexusDmg
    }

    /**
     * Tính tổng sát thương đang đe dọa Nhà Chính dựa trên các cặp chặn hiện tại + quân chưa chặn + stack burn.
     */
    fun estimateIncomingNexusDamage(
        attackers: List<UnitOnBoard>,
        blockPairings: Map<String, String>,
        defenderBoard: List<UnitOnBoard>,
        pendingStack: List<SpellStackEntry>,
        attackerIsPlayer: Boolean,
        state: CombatState
    ): Int {
        var total = 0
        for (atk in attackers) {
            val blkId = blockPairings[atk.instanceId]
            val blk = blkId?.let { id -> defenderBoard.find { it.instanceId == id } }
            total += simulatePair(atk, blk, pendingStack, state).damageToDefenderNexus
        }
        val cancelledIds = computeCancelledStackIds(pendingStack)
        for (entry in pendingStack) {
            if (entry.id in cancelledIds || entry.sourceIsPlayer != attackerIsPlayer) continue
            if (entry.card.effectType == CardEffectType.VLADIMIR_ATTACK_SKILL) {
                val allyBoard = if (entry.sourceIsPlayer) state.playerBoard else state.enemyBoard
                val rightCount = entry.targetUnitId
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.count { id ->
                        id.isNotBlank() && allyBoard.any { it.instanceId == id && it.template.type != CardType.LANDMARK }
                    } ?: 0
                if (rightCount > 0) {
                    total += rightCount * CombatEngine.calculateFinalDamage(
                        maxOf(1, entry.card.effectValue),
                        entry.card,
                        state,
                        entry.sourceIsPlayer,
                        entry.damageBonus
                    )
                }
                continue
            }
            if (entry.card.effectType == CardEffectType.CANNON_BARRAGE_SKILL) {
                val targetId = entry.targetUnitId?.trim()
                val oppBoard = if (entry.sourceIsPlayer) state.enemyBoard else state.playerBoard
                val targetStillAlive = targetId != null &&
                    targetId != "ENEMY_NEXUS" &&
                    targetId != "PLAYER_NEXUS" &&
                    targetId != "NEXUS" &&
                    oppBoard.any { it.instanceId == targetId && it.template.type != CardType.LANDMARK }
                if (!targetStillAlive) {
                    total += CombatEngine.calculateFinalDamage(
                        1,
                        entry.card,
                        state,
                        entry.sourceIsPlayer,
                        entry.damageBonus
                    )
                }
                continue
            }
            val isNexusTarget = entry.targetUnitId == "ENEMY_NEXUS" ||
                entry.targetUnitId == "PLAYER_NEXUS" ||
                entry.targetUnitId == "NEXUS" ||
                entry.card.effectType == CardEffectType.DEAL_DAMAGE_NEXUS ||
                entry.card.effectType == CardEffectType.FINAL_SPARK_DAMAGE ||
                entry.card.effectType == CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS ||
                entry.card.effectType == CardEffectType.GLACIAL_STORM_SKILL ||
                entry.card.effectType == CardEffectType.SKITTERING_RECLUSE_SKILL ||
                entry.card.effectType == CardEffectType.ICE_SHARD_DAMAGE
            if (isNexusTarget) {
                total += CombatEngine.calculateFinalDamage(
                    entry.card.effectValue,
                    entry.card,
                    state,
                    entry.sourceIsPlayer,
                    entry.damageBonus
                )
            }
        }
        return total
    }

    private fun computeCancelledStackIds(pendingStack: List<SpellStackEntry>): Set<String> {
        if (pendingStack.none { it.card.effectType == CardEffectType.DENY_SPELL_OR_SKILL }) {
            return emptySet()
        }
        val cancelledIds = mutableSetOf<String>()
        for (entry in pendingStack.reversed()) {
            if (entry.id in cancelledIds) continue
            if (entry.card.effectType == CardEffectType.DENY_SPELL_OR_SKILL) {
                val target = entry.targetUnitId?.trim()?.let { tid -> pendingStack.find { it.id == tid } }
                    ?: pendingStack.filter {
                        it.id != entry.id &&
                            it.id !in cancelledIds &&
                            (it.card.spellSpeed == SpellSpeed.SKILL ||
                                (it.card.type == CardType.SPELL && it.card.spellSpeed in setOf(SpellSpeed.FAST, SpellSpeed.SLOW)))
                    }.lastOrNull()
                if (target != null &&
                    target.id != entry.id &&
                    target.id !in cancelledIds &&
                    (target.card.spellSpeed == SpellSpeed.SKILL ||
                        (target.card.type == CardType.SPELL && target.card.spellSpeed in setOf(SpellSpeed.FAST, SpellSpeed.SLOW)))
                ) {
                    cancelledIds.add(target.id)
                }
            }
        }
        return cancelledIds
    }
}
