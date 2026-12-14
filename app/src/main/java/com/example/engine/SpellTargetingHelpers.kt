package com.example.engine

import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.EffectScope
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.effectiveStats
import com.example.model.isLurker
import com.example.model.isTitanic

internal fun canPlayCard(state: CombatState, card: HandCardInstance): Boolean =
    canPlayCard(
        state = state,
        card = card.template,
        isPlayer = true,
        effectiveCost = state.effectivePlayCost(card),
        hasBurstSpeedItem = card.attachedItems.any { it.playAtBurstSpeed },
        usedThisRound = card.usedThisRound,
        isTitanic = state.isTitanicInHand(card)
    )

internal fun canPlayCard(
    state: CombatState,
    card: CardTemplate,
    isPlayer: Boolean,
    effectiveCost: Int = card.cost,
    hasBurstSpeedItem: Boolean = false,
    usedThisRound: Boolean = false,
    isTitanic: Boolean = card.isTitanic()
): Boolean {
    val expectedPriority = if (isPlayer) PriorityHolder.PLAYER else PriorityHolder.ENEMY
    if (state.priorityHolder != expectedPriority) return false
    if (isPlayer && (state.pendingTransformChoice != null || state.pendingHandShuffleChoice != null || state.pendingPredictChoice != null || state.pendingHandBuffChoice != null)) return false
    if (state.phase == CombatPhase.GAME_OVER || state.phase == CombatPhase.COMBAT_RESOLUTION_PHASE) return false

    val type = card.type
    val speed = if (hasBurstSpeedItem) {
        SpellSpeed.BURST
    } else if (isPlayer) {
        state.effectiveSpellSpeed(card)
    } else {
        card.spellSpeed
    }

    val clampedCost = maxOf(0, effectiveCost)
    val isSpellLike = type == CardType.SPELL || type == CardType.CURSE
    val payWithHealth = isPlayer && PowerResolver.shouldPayFirstCardWithHealth(state)
    if (payWithHealth) {
        if (clampedCost > 0 && state.playerNexusHp <= clampedCost) return false
    } else {
        val available = if (isPlayer) {
            val regular = state.playerMana.coerceIn(0, 10)
            val spell = state.playerSpellMana.coerceIn(0, 3)
            if (isSpellLike) regular + spell else regular
        } else {
            val regular = state.enemyMana.coerceIn(0, 10)
            val spell = state.enemySpellMana.coerceIn(0, 3)
            if (isSpellLike) regular + spell else regular
        }
        if (available < clampedCost) return false
    }

    val board = if (isPlayer) state.playerBoard else state.enemyBoard
    val oppBoard = if (isPlayer) state.enemyBoard else state.playerBoard
    val hasActiveSigil = board.any { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
    val bypassesFullBoardForSigil = (card.id == "card_bieu_tuong_bao_to" && hasActiveSigil) ||
        (isTitanic && hasActiveSigil)
    if ((type == CardType.UNIT || type == CardType.CHAMPION || type == CardType.LANDMARK) &&
        board.size >= 6 && !bypassesFullBoardForSigil && !isPlayer
    ) return false
    if (card.requiresAllySacrificeOnPlay && board.none { it.template.type != CardType.LANDMARK }) {
        return false
    }
    if ((card.effectType == CardEffectType.SACRIFICE_DAMAGE ||
            card.effectType == CardEffectType.MORDEKAISER_DEATH_REALM) &&
        (board.none { it.template.type != CardType.LANDMARK } || oppBoard.none { it.template.type != CardType.LANDMARK })
    ) {
        return false
    }
    if (card.effectType == CardEffectType.ACQUIRED_TASTE_CAPTURE &&
        (board.none { it.template.id == "card_tahm_kench" } || oppBoard.none { it.template.type != CardType.LANDMARK })
    ) {
        return false
    }
    if ((card.effectType == CardEffectType.BAYOU_BRUNCH_CAPTURE ||
            card.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL) &&
        board.count { it.template.type != CardType.LANDMARK } < 2
    ) {
        return false
    }
    if ((card.effectType == CardEffectType.CALL_TO_ARMS_EFFECT ||
            card.effectType == CardEffectType.REKSAI_CHAMPION_SPELL) &&
        isPlayer && state.playerHand.size <= 1
    ) {
        return false
    }
    if (card.effectType == CardEffectType.POSSESS_UNIT &&
        (oppBoard.none { it.template.type != CardType.LANDMARK } || board.size >= 6)
    ) {
        return false
    }
    if (card.effectType == CardEffectType.NO_MAU_TRA_MAU &&
        board.none { it.template.type == CardType.UNIT }
    ) {
        return false
    }
    if (card.effectType == CardEffectType.EXACT_COPY_ALLY &&
        (board.none { it.template.type != CardType.LANDMARK } || board.size >= 6)
    ) {
        return false
    }
    if ((card.effectType == CardEffectType.RIPOSTE_BUFF ||
            card.effectType == CardEffectType.GIVE_ALLY_ROUND_STATS ||
            card.effectType == CardEffectType.SUMMON_EPHEMERAL_COPY_1_1 ||
            card.effectType == CardEffectType.VIEGO_DESPAIR ||
            card.effectType == CardEffectType.KE_DU_CUOC_VUI ||
            card.effectType == CardEffectType.HO_MAU ||
            card.effectType == CardEffectType.ZED_SHADOWSHIFT ||
            card.effectType == CardEffectType.GHOST_ELUSIVE ||
            card.effectType == CardEffectType.DAWN_AND_DUSK ||
            card.effectType == CardEffectType.REDOUBLED_VALOR ||
            card.effectType == CardEffectType.GRANT_DEATHLESS_ALLY) &&
        board.none { it.template.type != CardType.LANDMARK }
    ) {
        return false
    }
    if (card.effectType == CardEffectType.DENY_SPELL_OR_SKILL &&
        state.spellStack.none { isDeniableStackEntry(state, it) }
    ) {
        return false
    }
    if (card.effectType == CardEffectType.DEATH_MARK_TRANSFER &&
        (board.none { it.template.type != CardType.LANDMARK && it.keywords.contains(Keyword.EPHEMERAL) } ||
            oppBoard.none { it.template.type != CardType.LANDMARK })
    ) {
        return false
    }
    if (card.effectType == CardEffectType.ENTOMB_UNIT &&
        board.none { it.template.type != CardType.LANDMARK } &&
        oppBoard.none { it.template.type != CardType.LANDMARK }
    ) {
        return false
    }
    if (card.effectType == CardEffectType.FALLING_COMET_OBLITERATE &&
        board.isEmpty() && oppBoard.isEmpty()
    ) {
        return false
    }
    if ((card.effectType == CardEffectType.VILE_FEAST ||
            card.effectType == CardEffectType.VENGEANCE_KILL) &&
        board.none { it.template.type != CardType.LANDMARK } &&
        oppBoard.none { it.template.type != CardType.LANDMARK }
    ) {
        return false
    }
    if ((card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_1 ||
            card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_2 ||
            card.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_3 ||
            card.effectType == CardEffectType.TOC_HANH_HU_KHONG ||
            card.effectType == CardEffectType.KIET_SUC ||
            card.effectType == CardEffectType.CAT_LUN) &&
        oppBoard.none { it.template.type != CardType.LANDMARK }
    ) {
        return false
    }

    val enemyEquipUsed = !isPlayer && type == CardType.EQUIPMENT && card.id in state.enemyUsedEquipmentIdsThisRound
    val hasEquipmentHost = board.any { it.template.type != CardType.LANDMARK }
    if (type == CardType.EQUIPMENT && (!hasEquipmentHost || usedThisRound || enemyEquipUsed)) return false

    val fastUsedInCombat = if (isPlayer) state.playerFastSpellUsedInCombat else state.enemyFastSpellUsedInCombat
    return when (state.phase) {
        CombatPhase.MAIN_ACTION_PHASE -> when (speed) {
            SpellSpeed.BURST -> true
            SpellSpeed.FAST -> true
            SpellSpeed.FOCUS, SpellSpeed.SLOW, SpellSpeed.NONE, SpellSpeed.SKILL -> state.spellStack.isEmpty()
        }
        CombatPhase.SPELL_STACK_PHASE -> {
            speed == SpellSpeed.BURST || speed == SpellSpeed.FAST
        }
        CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
        CombatPhase.COMBAT_DECLARE_BLOCK_PHASE -> when (speed) {
            SpellSpeed.BURST -> true
            SpellSpeed.FAST -> !fastUsedInCombat
            else -> false
        }
        CombatPhase.COMBAT_RESOLUTION_PHASE,
        CombatPhase.GAME_OVER -> false
    }
}

internal fun isBurstDirectNexusDamageSpell(card: CardTemplate): Boolean =
    card.type == CardType.SPELL &&
        card.spellSpeed == SpellSpeed.BURST &&
        card.targeting.targetType == TargetType.NEXUS &&
        card.targeting.scope == EffectScope.ENEMY_NEXUS

internal fun requiresPlayerTarget(card: CardTemplate): Boolean {
    if (isBurstDirectNexusDamageSpell(card)) return false
    return card.targeting.requiresManualTarget
}

internal fun requiredPlayerTargetCount(card: CardTemplate): Int =
    if (requiresPlayerTarget(card)) card.targeting.targetCount else 0

internal fun handCardEffectivePower(state: CombatState, card: HandCardInstance): Int {
    val tmpl = card.template
    val hasPoroFluft = card.attachedItems.any { it.setStatsToOneOne }
    val hasTitanicGrowth = card.attachedItems.any { it.setBaseStatsToEightOnSummon }
    val basePow = when {
        hasPoroFluft -> 1
        hasTitanicGrowth -> maxOf(8, tmpl.basePower)
        else -> tmpl.basePower
    }
    var pow = basePow + card.bonusPower + card.attachedItems.sumOf { it.bonusPower }
    if (tmpl.id == "card_encroaching_mist") pow += state.playerMistStatBonus
    if (tmpl.id == "card_viego") pow += state.playerViegoStatBonus
    if (tmpl.id == "card_living_shadow") pow += state.playerLivingShadowStatBonus
    if (tmpl.isChampion) {
        pow = maxOf(0, pow + state.equippedRelics.sumOf { it.bonusPower })
    } else if (tmpl.isDragon && state.equippedRelics.any { it.id == "R0080" }) {
        pow += 1
    }
    if (state.championId == "champ_garen" && state.starLevel >= 2) pow += 1
    if (state.championId == "champ_yasuo" && state.starLevel >= 4) pow += 1
    val kws = tmpl.keywords + card.extraKeywords + listOfNotNull(card.voidlingRoundKeyword)
    if (state.championId == "champ_yasuo" && state.starLevel >= 2 && kws.contains(Keyword.QUICK_ATTACK)) pow += 1
    if (kws.contains(Keyword.DAYBREAK) && state.playerCardsPlayedThisRound == 0) pow += 1
    val voidlingSpirit = if (tmpl.id == "card_bo_hu_khong" && card.voidlingRoundKeyword == Keyword.SPIRIT && !tmpl.keywords.contains(Keyword.SPIRIT)) 1 else 0
    pow += tmpl.spiritStacks + card.attachedItems.sumOf { it.spiritStacks } + voidlingSpirit
    if (card.isLurker()) pow += state.playerLurkBonus
    if (kws.contains(Keyword.DEEP) && state.playerDrawPile.size <= 15) pow += 3
    if (tmpl.isChampion && state.leveledUpPlayerChampionIds.contains(tmpl.id)) pow += tmpl.levelUpPowerBonus
    if (tmpl.id == "card_mordekaiser" && state.mordekaiserLv3Unlocked) pow += 1
    if (tmpl.type == CardType.UNIT || tmpl.type == CardType.CHAMPION) {
        if (tmpl.cost == 1) pow += 2 * state.activePowers.count { it.id == "P0068" }
        if (card.isCreated) {
            pow += 2 * state.activePowers.count { it.id == "P0375" }
            pow += 3 * state.activePowers.count { it.id == "P0350" }
        }
        pow += minOf(3, card.attachedItems.size) * state.activePowers.count { it.id == "P0914" }
        if (tmpl.cost >= 5 && state.playerOneTwoCostSummonedCount > 0) {
            pow += state.playerOneTwoCostSummonedCount * state.activePowers.count { it.id == "pow_bn_five_cost_scaling" }
        }
        pow += 2 * state.activePowers.count { it.id == "P0451" }
        pow += 3 * state.activePowers.count { it.id == "P0038" }
        pow += 2 * state.activePowers.count { it.id == "P0035" }
    }
    return maxOf(0, pow)
}

internal fun getValidSpellTargetIds(state: CombatState, card: HandCardInstance): Pair<Set<String>, Set<String>> {
    val powerOverride = if (card.template.id == "card_nghe_nhan") {
        handCardEffectivePower(state, card)
    } else {
        null
    }
    return getValidSpellTargetIdsImpl(state, card.template, powerOverride)
}

internal fun getValidSpellTargetIds(state: CombatState, card: CardTemplate): Pair<Set<String>, Set<String>> =
    getValidSpellTargetIdsImpl(state, card, null)

private fun getValidSpellTargetIdsImpl(
    state: CombatState,
    card: CardTemplate,
    artisanPowerOverride: Int?
): Pair<Set<String>, Set<String>> {
    val spec = card.targeting
    if (!spec.requiresManualTarget) return emptySet<String>() to emptySet()
    val enemyIds = state.enemyBoard
        .filter { enemy ->
            val typeAllowed = card.effectType == CardEffectType.FALLING_COMET_OBLITERATE ||
                enemy.template.type != CardType.LANDMARK
            val powerAllowed = if (card.id == "card_nghe_nhan") {
                enemy.effectivePower < (artisanPowerOverride ?: card.basePower)
            } else {
                true
            }
            typeAllowed && powerAllowed
        }
        .map { it.instanceId }
        .toSet()
    val allowFreeAttack = card.effectType == CardEffectType.FREE_ATTACK
    val allyIds = state.playerBoard
        .filter {
            val isEligibleType = when (card.effectType) {
                CardEffectType.NO_MAU_TRA_MAU -> it.template.type == CardType.UNIT
                CardEffectType.DEATH_MARK_TRANSFER ->
                    it.template.type != CardType.LANDMARK && it.keywords.contains(Keyword.EPHEMERAL)
                CardEffectType.FALLING_COMET_OBLITERATE -> true
                else -> it.template.type != CardType.LANDMARK
            }
            isEligibleType &&
                (!spec.requireCanAttack || if (allowFreeAttack) it.canFreeAttack else it.canAttack)
        }
        .map { it.instanceId }
        .toSet()
    return when (spec.targetSide) {
        TargetSide.ENEMY -> enemyIds to emptySet()
        TargetSide.ALLY -> emptySet<String>() to allyIds
        TargetSide.ANY, TargetSide.ALLY_AND_ENEMY -> enemyIds to allyIds
        TargetSide.NONE -> emptySet<String>() to emptySet()
    }
}

internal fun isDeniableStackEntry(state: CombatState, entry: SpellStackEntry): Boolean {
    val speed = if (entry.sourceIsPlayer) state.effectiveSpellSpeed(entry.card) else entry.card.spellSpeed
    return speed == SpellSpeed.FAST || speed == SpellSpeed.SLOW || speed == SpellSpeed.SKILL
}

internal fun isAllyOnlySpell(state: CombatState, card: CardTemplate): Boolean {
    val (enemies, allies) = getValidSpellTargetIds(state, card)
    return (enemies.isEmpty() && allies.isNotEmpty()) ||
        card.targeting.targetSide == TargetSide.ALLY ||
        card.effectType == CardEffectType.FREE_ATTACK ||
        card.effectType == CardEffectType.BUFF_ALLY_STATS ||
        card.effectType == CardEffectType.GIVE_ALLY_ROUND_STATS
}

internal fun calculateFinalDamage(
    baseDamage: Int,
    card: CardTemplate? = null,
    state: CombatState,
    sourceIsPlayer: Boolean = true,
    extraBonus: Int = 0
): Int {
    if (baseDamage <= 0) return 0
    val relicBonus = if (sourceIsPlayer) {
        val baseRelic = state.equippedRelics.sumOf { it.spellSkillDamageBonus }
        val elementalRelic = if (card?.keywords?.contains(Keyword.ELEMENTAL) == true) {
            state.equippedRelics.sumOf { it.elementalSpellSkillDamageBonus }
        } else 0
        val whisperBonus = if (card?.spellSpeed == SpellSpeed.SKILL && state.equippedRelics.any { it.id == "R0137" }) {
            state.enemyBoard.count { it.isStunned }
        } else 0
        baseRelic + elementalRelic + whisperBonus
    } else 0
    val powerBonus = if (sourceIsPlayer) state.activePowers.sumOf { it.spellSkillDamageBonus } else 0
    val luxBonus = if (sourceIsPlayer) state.bonusSpellDamage else 0
    val mult = if (sourceIsPlayer && state.championId == "champ_jinx" && state.starLevel >= 6) 2 else 1
    val deadlyMult = if (!sourceIsPlayer && state.hasEncounterModifier("mut_deadly")) 2 else 1
    return maxOf(0, (baseDamage + relicBonus + powerBonus + luxBonus + extraBonus) * mult * deadlyMult)
}
