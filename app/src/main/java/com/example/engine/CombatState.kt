package com.example.engine

import androidx.compose.runtime.Immutable
import com.example.model.AdventureConfig
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.GlobalMutator
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.MapNode
import com.example.model.PowerTemplate
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.RelicTemplate
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.effectiveStats
import com.example.model.isBaronNashorCardId
import com.example.model.isLurker
import com.example.model.isTitanic

enum class PriorityHolder {
    PLAYER,
    ENEMY;

    fun opponent(): PriorityHolder = if (this == PLAYER) ENEMY else PLAYER
}

enum class CombatPhase {
    MAIN_ACTION_PHASE,
    SPELL_STACK_PHASE,
    COMBAT_DECLARE_ATTACK_PHASE,
    COMBAT_DECLARE_BLOCK_PHASE,
    COMBAT_RESOLUTION_PHASE,
    GAME_OVER
}

@Immutable
data class SpellStackEntry(
    val id: String,
    val sourceIsPlayer: Boolean,
    val card: CardTemplate,
    val targetUnitId: String? = null,
    val damageBonus: Int = 0,
    val attachedItems: List<ItemTemplate> = emptyList()
)

@Immutable
data class PendingFollowerTransform(
    val targetUnitInstanceId: String,
    val optionCardIds: List<String>
)

enum class HandShuffleMode {
    CALL_TO_ARMS_SHUFFLE_AND_SUMMON,
    PUT_ON_TOP_CALL_THE_PACK
}

@Immutable
data class PendingHandShuffleChoice(
    val sourceSpellName: String,
    val candidateInstanceIds: List<String>,
    val mode: HandShuffleMode = HandShuffleMode.CALL_TO_ARMS_SHUFFLE_AND_SUMMON
)

@Immutable
data class PendingPredictChoice(
    val sourceName: String,
    val candidateInstanceIds: List<String>,
    val resumePriority: PriorityHolder = PriorityHolder.PLAYER
)

@Immutable
data class PendingHandBuffChoice(
    val sourceName: String,
    val powerGain: Int,
    val healthGain: Int,
    val candidateInstanceIds: List<String>,
    val resumePriority: PriorityHolder = PriorityHolder.ENEMY
)

@Immutable
data class DisabledPositiveTraitsSnapshot(
    val keywords: Set<Keyword> = emptySet(),
    val impactStacks: Int = 0,
    val hasDeathless: Boolean = false
)

@Immutable
data class TahmFeastEventRecord(
    val eventId: String,
    val tahmInstanceId: String,
    val isLevelUp: Boolean,
    val obliteratedEnemies: List<UnitOnBoard> = emptyList(),
    val releasedAllies: List<UnitOnBoard> = emptyList()
)

@Immutable
data class PredictSummonEventRecord(
    val eventId: String,
    val unitInstanceId: String,
    val cardId: String = "card_xersai_moi_no",
    val power: Int = 1,
    val health: Int = 1,
    val isEvolvedStrike: Boolean = false
)

@Immutable
enum class CombatStrikeType {
    CLASH_EXCHANGE,
    UNBLOCKED_NEXUS,
    OVERWHELM_NEXUS,
    NON_COMBAT_STRIKE
}

@Immutable
data class CombatStrikeEntry(
    val strikeId: String,
    val laneIndex: Int = 0,
    val strikeType: CombatStrikeType,
    val attackerId: String,
    val attackerName: String,
    val attackerIsPlayer: Boolean,
    val targetId: String,
    val targetName: String,
    val attackerDamage: Int,
    val blockerDamage: Int = 0,
    val nexusOverflowDamage: Int = 0,
    val impactDamage: Int = 0,
    val isFirstStrike: Boolean = false,
    val isDoubleAttack: Boolean = false,
    val isOverwhelm: Boolean = false,
    val isLifesteal: Boolean = false,
    val attackerKilledTarget: Boolean = false,
    val blockerKilledAttacker: Boolean = false,
    val blockerHitBarrier: Boolean = false,
    val attackerHitBarrier: Boolean = false
)

@Immutable
data class CombatStrikeBatchRecord(
    val batchId: String,
    val strikes: List<CombatStrikeEntry> = emptyList()
)

@Immutable
data class CombatState(
    val encounterNode: MapNode,
    val adventure: AdventureConfig,
    val championId: String,
    val starLevel: Int,
    val equippedRelics: List<RelicTemplate>,
    val activePowers: List<PowerTemplate>,
    val mutators: List<GlobalMutator>,
    val unlockedConstellationNodes: Set<String> = emptySet(),

    val round: Int = 1,
    val playerNexusHp: Int,
    val playerMaxHp: Int,
    val enemyNexusHp: Int,
    val enemyMaxHp: Int,

    val playerMana: Int = 1,
    val playerMaxMana: Int = 1,
    val playerSpellMana: Int = 0,
    val enemyMana: Int = 1,
    val enemyMaxMana: Int = 1,
    val enemySpellMana: Int = 0,

    val playerHasAttackToken: Boolean = true,
    val enemyHasAttackToken: Boolean = false,
    val scoutUsedThisRound: Boolean = false,
    val pendingScoutRally: Boolean = false,
    val playerInitiatedCombat: Boolean = true,
    val blockCommitted: Boolean = false,
    val playerCastSpellInBlock: Boolean = false,
    val enemyCastBurstInBlock: Boolean = false,

    val phase: CombatPhase = CombatPhase.MAIN_ACTION_PHASE,
    val priorityHolder: PriorityHolder = PriorityHolder.PLAYER,
    val consecutivePasses: Int = 0,
    val consecutiveAiActionsInRound: Int = 0,
    val lastStackCaster: PriorityHolder? = null,

    val playerHand: List<HandCardInstance> = emptyList(),
    val playerDrawPile: List<HandCardInstance> = emptyList(),
    val playerGraveyard: List<CardTemplate> = emptyList(),
    val enemyHand: List<CardTemplate> = emptyList(),
    val enemyDrawPool: List<CardTemplate> = emptyList(),
    val enemyDrawPile: List<CardTemplate> = emptyList(),
    val hasFiniteEnemyDeck: Boolean = false,
    val enemyGraveyard: List<CardTemplate> = emptyList(),

    val playerBoard: List<UnitOnBoard> = emptyList(),
    val enemyBoard: List<UnitOnBoard> = emptyList(),
    val attackingUnitIds: List<String> = emptyList(),
    val blockPairings: Map<String, String> = emptyMap(), // attackerId -> blockerId
    val confirmedBlockedAttackerIds: Set<String> = emptySet(),
    val challengedPairings: Map<String, String> = emptyMap(), // attackerId -> forcedEnemyBlockerId
    val lockedBlockAttackerIds: Set<String> = emptySet(),
    val playerFastSpellUsedInCombat: Boolean = false,
    val enemyFastSpellUsedInCombat: Boolean = false,
    val spellStack: List<SpellStackEntry> = emptyList(),

    val selectedAttackerForChallenger: String? = null,
    val selectedEnemyAttackerForBlock: String? = null,

    val playerLurkTriggeredThisRound: Boolean = false,
    val enemyLurkTriggeredThisRound: Boolean = false,
    val playerLurkBonus: Int = 0,
    val enemyLurkBonus: Int = 0,
    val playerTopDeckPinnedInstanceId: String? = null,
    val roundSupportPowerBuffs: Map<String, Int> = emptyMap(),
    val roundSupportHealthBuffs: Map<String, Int> = emptyMap(),
    val roundSupportKeywords: Map<String, Set<Keyword>> = emptyMap(),
    val playerUniqueKeywordsSeen: Set<Keyword> = emptySet(),
    val enemyUniqueKeywordsSeen: Set<Keyword> = emptySet(),
    val playerSpellsManaSpent: Int = 0,
    val totalSpellManaSpent: Int = 0,
    val spellCounter2Star: Int = 0,
    val firstSpellRefilledThisRound: Boolean = false,
    val playerCardsPlayedThisRound: Int = 0,
    val playerSpellsPlayedThisRound: Int = 0,
    val playerPlunderActive: Boolean = false,
    val enemyNexusDamagedLastRound: Boolean = false,
    val playerAlliesSummonedThisRound: Int = 0,
    val enemiesStunnedCount: Int = 0,
    val enemiesFrostbittenCount: Int = 0,
    val enemySuppressionCount: Int = 0,
    val enemyTerrorCount: Int = 0,
    val playerElementalAndSkillsPlayed: Int = 0,
    val playerEightPlusSummonedCount: Int = 0,
    val playerOneTwoCostSummonedCount: Int = 0,
    val playerAlliesSurvivedDamageCount: Int = 0,
    val pendingEmptyManaGems: Int = 0,
    val playerTempManaFromEmptyGems: Int = 0,
    val isEnlightened: Boolean = false,

    val isFreeAttack: Boolean = false,
    val playerTotalStrikes: Int = 0,
    val enemyTotalStrikes: Int = 0,
    val playerNexusStrikesCount: Int = 0,
    val enemyNexusStrikesCount: Int = 0,
    val playerReputationStrikes: Int = 0,

    val enemyCardsPlayedThisRound: Int = 0,
    val playerDeadSharkChariots: Int = 0,
    val enemyDeadSharkChariots: Int = 0,
    val enemyUnitsDiedThisRound: List<CardTemplate> = emptyList(),
    val enemyUnitDeathsThisRound: List<UnitOnBoard> = emptyList(),
    val enemyStrongestUnitDiedLastRound: UnitOnBoard? = null,
    val enemyMistStatBonus: Int = 0,
    val enemyViegoStatBonus: Int = 0,
    val playerMistStatBonus: Int = 0,
    val playerViegoStatBonus: Int = 0,
    val playerLivingShadowStatBonus: Int = 0,
    val livingShadowRandomKeywordGrantedThisRound: Boolean = false,
    val enemyAllyDiedThisRound: Boolean = false,
    val playerAllyDiedThisRound: Boolean = false,
    val playerAlliesDiedCountThisRound: Int = 0,
    val playerCast6PlusCostSpell: Boolean = false,
    val enemyOtherAllyDiedForViegoThisRound: Boolean = false,
    val playerOtherAllyDiedForViegoThisRound: Boolean = false,
    val playerFollowersDiedThisRound: List<UnitOnBoard> = emptyList(),
    val playerStrongestFollowerDiedLastRound: UnitOnBoard? = null,
    val roundTempPowerBuffs: Map<String, Int> = emptyMap(),
    val roundTempHealthBuffs: Map<String, Int> = emptyMap(),
    val roundTempKeywords: Map<String, Set<Keyword>> = emptyMap(),
    val roundDisabledPositiveTraits: Map<String, DisabledPositiveTraitsSnapshot> = emptyMap(),
    val roundDamageRedirectToUnitId: Map<String, String> = emptyMap(),
    val tempPossessedReturns: Map<String, Boolean> = emptyMap(),

    val startingDeckSize: Int = 18,
    val deckRegions: Set<Region> = emptySet(),
    val followersPlayedThisRound: Int = 0,
    val renewingPowerUsedThisRound: Boolean = false,
    val stoleEnemyCreatedCardThisRound: Boolean = false,
    val enemySummonedThisRound: Boolean = false,
    val playerChampionCostReductionEverywhere: Int = 0,
    val enemyDeckTrapsCount: Int = 0,
    val enemyTopDeckFlashbombs: List<Int> = emptyList(),
    val playerSlainCount: Int = 0,
    val playerHallowedDeadCount: Int = 0,
    val enemyHallowedDeadCount: Int = 0,
    val playerReforgeFragments: Set<Int> = emptySet(),
    val enemyReforgeFragments: Set<Int> = emptySet(),
    val playerReforgeFragmentsUsed: Set<Int> = emptySet(),
    val enemyReforgeFragmentsUsed: Set<Int> = emptySet(),
    val playerImprovisePool: List<String> = CardCatalog.improvisedWeaponIds,
    val enemyImprovisePool: List<String> = CardCatalog.improvisedWeaponIds,
    val enemyUsedEquipmentIdsThisRound: Set<String> = emptySet(),
    val playerSpellsAndSkillsLastRound: Int = 0,
    val playerSpellsAndSkillsThisRound: Int = 0,
    val playedCardIdsThisGame: Set<String> = emptySet(),
    val playedRegionsThisGame: Set<Region> = emptySet(),
    val leveledUpPlayerChampionIds: Set<String> = emptySet(),
    val leveledUpEnemyChampionIds: Set<String> = emptySet(),
    val pendingTransformChoice: PendingFollowerTransform? = null,
    val pendingHandShuffleChoice: PendingHandShuffleChoice? = null,
    val pendingPredictChoice: PendingPredictChoice? = null,
    val pendingHandBuffChoice: PendingHandBuffChoice? = null,
    val lastTahmFeastEvent: TahmFeastEventRecord? = null,
    val lastCombatStrikeBatch: CombatStrikeBatchRecord? = null,
    val combatStrikeSeq: Int = 0,
    val xinZhaoChallengedTargets: Map<String, String> = emptyMap(),
    val xinZhaoSpearCreated: Boolean = false,
    val playerPredictTriggeredThisRound: Boolean = false,
    val reksai3StarPendingUnitIds: Set<String> = emptySet(),
    val playerXersaiDeathHealthBonuses: Map<String, Int> = emptyMap(),
    val lastPredictSummonEvent: PredictSummonEventRecord? = null,
    val mordekaiserSoulsCollected: Int = 0,
    val mordekaiserLv3Unlocked: Boolean = false,
    val mordekaiserAllyDeathsProgress: Int = 0,
    val mordekaiserAttackDrainActive: Boolean = false,
    val playerNexusImmuneRounds: Int = 0,
    val playerAlliesDiedThisRound: List<UnitOnBoard> = emptyList(),
    val enemyAlliesDiedThisRound: List<UnitOnBoard> = emptyList(),
    val pendingPlayerShackledGeistReviveCopies: Int = 0,
    val pendingPlayerMinionsNextRound: Int = 0,
    val pendingEnemyMinionsNextRound: Int = 0,
    val enemyVoidlingRoundKeyword: Keyword? = null,

    val playerWon: Boolean? = null,
    val combatLog: List<String> = emptyList(),
    val rngSeed: Long? = null,
    val rngCounter: Int = 0
) {
    val isFlowActive: Boolean
        get() = playerSpellsAndSkillsLastRound >= 2

    fun isNewCard(cardId: String): Boolean = cardId !in playedCardIdsThisGame

    val enemyHandCount: Int
        get() = enemyHand.size

    val elementalCardsPlayedCount: Int
        get() = playerElementalAndSkillsPlayed

    val totalPlayerManaAvailable: Int
        get() = playerMana.coerceIn(0, 10) + playerSpellMana.coerceIn(0, 3)

    val totalEnemyManaAvailable: Int
        get() = enemyMana.coerceIn(0, 10) + enemySpellMana.coerceIn(0, 3)

    /**
     * Champion Power milestone regular mana bonus applied every turn:
     * +1 at 2★ (Power 2) and +1 at 5★ (Power 5), stacking up to +2.
     */
    val championMilestoneManaBonus: Int
        get() = (if (starLevel >= 2) 1 else 0) + (if (starLevel >= 5) 1 else 0)

    val bonusSpellDamage: Int
        get() = if (championId == "champ_lux" && starLevel >= 6) totalSpellManaSpent / 6 else 0

    /**
     * Regular mana gem capacity shown in UI: strictly capped at 10
     * (including both Base Mana and Champion Power milestone bonuses).
     */
    val displayRegularManaSlots: Int
        get() = 10

    val displayEnemyManaSlots: Int
        get() = 10

    fun canPlayCard(card: HandCardInstance): Boolean = CombatEngine.canPlayCard(this, card)

    fun hasEncounterModifier(modifierId: String): Boolean =
        mutators.any { it.id == modifierId } || encounterNode.enemyModifiers.any { it.id == modifierId }

    fun effectiveIsFleeting(card: HandCardInstance): Boolean =
        card.isFleeting || (card.template.type == CardType.SPELL && activePowers.any { it.id == "P0047" })

    private fun effectivePlayCostBeforeSigil(card: HandCardInstance): Int {
        var cost = card.effectiveCost - card.roundTempCostReduction
        val isSpell = card.template.type == CardType.SPELL
        val isUnit = card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION
        if (isSpell && activePowers.any { it.id == "pow_spellslinger" }) {
            cost -= 1
        }
        if (card.isCreated && activePowers.any { it.id == "pow_wild_inspiration" }) {
            cost -= 1
        }
        // P0048: Spells cost 2 less; units cost 1 more
        val p0048Count = activePowers.count { it.id == "P0048" }
        if (p0048Count > 0) {
            if (isSpell) cost -= 2 * p0048Count
            if (isUnit) cost += 1 * p0048Count
        }
        // P0680: Epic cards cost 2 less
        if (card.template.rarity == Rarity.EPIC) {
            val p0680Count = activePowers.count { it.id == "P0680" }
            if (p0680Count > 0) cost -= 2 * p0680Count
        }
        // P0222: First card played each round costs 1 less for every 20 cards in starting deck
        if (playerCardsPlayedThisRound == 0) {
            val p0222Count = activePowers.count { it.id == "P0222" }
            if (p0222Count > 0) {
                cost -= (startingDeckSize / 20) * p0222Count
            }
        }
        if (isSpell && equippedRelics.any { it.id == "R0061" }) {
            val champSpellId = CardCatalog.championSpellIdFor(CardCatalog.championCardIdFor(championId))
            if (champSpellId != null && card.template.id == champSpellId) {
                cost -= equippedRelics.count { it.id == "R0061" }
            }
        }
        if (card.template.isChampion) {
            cost -= playerChampionCostReductionEverywhere
            val starGemCount = activeStarGemStacks()
            if (starGemCount > 0) cost -= 2 * starGemCount
            val discipleCount = equippedRelics.count { it.id == "R0060" }
            if (discipleCount > 0) {
                val allyUnitsOnBoard = playerBoard.count { it.template.type != CardType.LANDMARK }
                cost -= allyUnitsOnBoard * discipleCount
            }
            if (playerPlunderActive) {
                val plunderCount = equippedRelics.count { it.id == "R0012" || it.id == "R0065" }
                if (plunderCount > 0) cost -= 2 * plunderCount
            }
        }
        if (isSpell && playerHand.any { it.template.id == "card_curse_suppression" }) {
            cost += 1
        }
        if (card.template.id == "card_clash_of_giants") {
            cost -= minOf(10, playerElementalAndSkillsPlayed)
        }
        if (card.template.id == "card_remembrance") {
            cost -= playerAlliesDiedCountThisRound
        }
        if (card.template.id == "card_than_ve_diet_vong" && playerEightPlusSummonedCount >= 5) {
            cost = 0
        }
        return cost
    }

    fun activeStarGemStacks(): Int {
        val copies = equippedRelics.count { it.id == "R0043" }
        if (copies == 0) return 0
        val mainChampCardId = CardCatalog.championCardIdFor(championId)
        val mainChampsOnBoard = playerBoard.count { it.template.id == mainChampCardId && !it.isSilenced }
        return copies * mainChampsOnBoard
    }

    fun isTitanicInHand(card: HandCardInstance, preSigilCost: Int? = null): Boolean {
        if (card.template.type != CardType.UNIT && card.template.type != CardType.CHAMPION) return false
        if (card.isTitanic()) return true
        val resolvedPreSigil = preSigilCost ?: effectivePlayCostBeforeSigil(card)
        if (resolvedPreSigil >= 8) return true
        val tmpl = card.template
        val stats = tmpl.effectiveStats(card.attachedItems)
        val fiveCostScalingBonus = if (tmpl.cost >= 5) {
            playerOneTwoCostSummonedCount * activePowers.count { it.id == "pow_bn_five_cost_scaling" }
        } else 0
        val extraPow = (if (tmpl.id == "card_encroaching_mist") playerMistStatBonus else 0) +
            (if (tmpl.id == "card_viego") playerViegoStatBonus else 0) +
            (if (tmpl.id == "card_living_shadow") playerLivingShadowStatBonus else 0) +
            (if (card.isLurker()) playerLurkBonus else 0) +
            (if (tmpl.isChampion && leveledUpPlayerChampionIds.contains(tmpl.id)) tmpl.levelUpPowerBonus else 0) +
            tmpl.spiritStacks +
            fiveCostScalingBonus
        val extraHp = (if (tmpl.id == "card_encroaching_mist") playerMistStatBonus else 0) +
            (if (tmpl.id == "card_viego") playerViegoStatBonus else 0) +
            (if (tmpl.id == "card_living_shadow") playerLivingShadowStatBonus else 0) +
            (playerXersaiDeathHealthBonuses[tmpl.id] ?: 0) +
            (if (tmpl.isChampion && leveledUpPlayerChampionIds.contains(tmpl.id)) tmpl.levelUpHealthBonus else 0) +
            tmpl.spiritStacks +
            fiveCostScalingBonus
        val totalPow = stats.effectivePower + card.bonusPower + extraPow
        val totalHp = stats.effectiveHealth + card.bonusHealth + extraHp
        return totalPow >= 8 || totalHp >= 8
    }

    fun effectivePlayCost(card: HandCardInstance): Int {
        var cost = effectivePlayCostBeforeSigil(card)
        if (isTitanicInHand(card, preSigilCost = cost)) {
            val sigilDiscount = playerBoard
                .filter { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
                .sumOf { maxOf(1, it.sigilStacks) }
            cost -= sigilDiscount
        }
        if (card.template.id == "card_than_ve_diet_vong" && playerEightPlusSummonedCount >= 5) {
            cost = 0
        }
        return maxOf(0, cost)
    }

    fun enemyEffectivePlayCost(card: CardTemplate): Int {
        var cost = card.cost
        if (card.isTitanic()) {
            val sigilDiscount = enemyBoard
                .filter { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
                .sumOf { maxOf(1, it.sigilStacks) }
            cost -= sigilDiscount
        }
        return maxOf(0, cost)
    }

    /**
     * Chứng Kiến (Behold): Trả về true nếu có ít nhất 1 lá bài thỏa điều kiện trên tay hoặc trên sân.
     * Địa Danh (LANDMARK) và Lời Nguyền (CURSE) không được tính vào.
     */
    fun playerBeholds(
        handPredicate: (HandCardInstance) -> Boolean,
        boardPredicate: (UnitOnBoard) -> Boolean
    ): Boolean {
        val inHand = playerHand.any { card ->
            card.template.type != CardType.LANDMARK &&
                card.template.type != CardType.CURSE &&
                handPredicate(card)
        }
        if (inHand) return true
        return playerBoard.any { unit ->
            unit.template.type != CardType.LANDMARK &&
                unit.template.type != CardType.CURSE &&
                boardPredicate(unit)
        }
    }

    fun enemyBeholds(
        handPredicate: (CardTemplate) -> Boolean,
        boardPredicate: (UnitOnBoard) -> Boolean
    ): Boolean {
        val inHand = enemyHand.any { card ->
            card.type != CardType.LANDMARK &&
                card.type != CardType.CURSE &&
                handPredicate(card)
        }
        if (inHand) return true
        return enemyBoard.any { unit ->
            unit.template.type != CardType.LANDMARK &&
                unit.template.type != CardType.CURSE &&
                boardPredicate(unit)
        }
    }

    fun playerBeholdsCostAtLeast(minCost: Int): Boolean = playerBeholds(
        handPredicate = { effectivePlayCost(it) >= minCost },
        boardPredicate = { it.template.cost >= minCost }
    )

    fun enemyBeholdsCostAtLeast(minCost: Int): Boolean = enemyBeholds(
        handPredicate = { enemyEffectivePlayCost(it) >= minCost },
        boardPredicate = { it.template.cost >= minCost }
    )

    fun playerBeholdsCardId(cardId: String): Boolean = playerBeholds(
        handPredicate = { it.template.id == cardId },
        boardPredicate = { it.template.id == cardId }
    )

    fun enemyBeholdsCardId(cardId: String): Boolean = enemyBeholds(
        handPredicate = { it.id == cardId },
        boardPredicate = { it.template.id == cardId }
    )

    fun playerBeholdsSubtype(subtype: String): Boolean = playerBeholds(
        handPredicate = { it.template.resolvedSubtype.equals(subtype, ignoreCase = true) },
        boardPredicate = { it.template.resolvedSubtype.equals(subtype, ignoreCase = true) }
    )

    fun enemyBeholdsSubtype(subtype: String): Boolean = enemyBeholds(
        handPredicate = { it.resolvedSubtype.equals(subtype, ignoreCase = true) },
        boardPredicate = { it.template.resolvedSubtype.equals(subtype, ignoreCase = true) }
    )

    fun effectiveSpellSpeed(card: CardTemplate): SpellSpeed = when {
        card.id == "card_acquired_taste" && championId == "champ_tahm_kench" && starLevel >= 6 -> SpellSpeed.FAST
        card.id == "card_final_spark" &&
            championId == "champ_lux" &&
            unlockedConstellationNodes.contains("lux_star_of_blessings") -> SpellSpeed.BURST
        else -> card.spellSpeed
    }

    fun previewManaPayment(card: HandCardInstance): ManaPaymentPreview {
        val cost = effectivePlayCost(card)
        val isSpellLike = card.template.type == CardType.SPELL || card.template.type == CardType.CURSE
        val spellAvail = playerSpellMana.coerceIn(0, 3)
        val regularAvail = playerMana.coerceIn(0, 10)
        val payWithHealth = playerCardsPlayedThisRound == 0 && activePowers.any { it.id == "P0752" }

        val spellUsed = if (!payWithHealth && isSpellLike) minOf(spellAvail, cost) else 0
        val remainingCost = if (payWithHealth) 0 else (cost - spellUsed).coerceAtLeast(0)
        val regularUsed = if (payWithHealth) 0 else minOf(regularAvail, remainingCost)
        val shortfall = if (payWithHealth) {
            if (playerNexusHp > cost || cost == 0) 0 else (cost - playerNexusHp + 1)
        } else {
            (remainingCost - regularUsed).coerceAtLeast(0)
        }
        val hasEnoughMana = if (payWithHealth) (cost == 0 || playerNexusHp > cost) else shortfall == 0
        val canPlay = CombatEngine.canPlayCard(this, card)
        val isInCombat = phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE

        val blockReason = when {
            pendingTransformChoice != null -> "Hãy chọn bài quân biến đổi trước"
            pendingHandShuffleChoice != null -> if (pendingHandShuffleChoice.mode == HandShuffleMode.PUT_ON_TOP_CALL_THE_PACK) {
                "Hãy chọn 1 lá bài trên tay để đặt lên đỉnh bộ bài trước"
            } else {
                "Hãy chọn 1 lá bài trên tay để Thổi Bay (tráo vào bộ bài) trước"
            }
            pendingPredictChoice != null -> "Hãy chọn 1 lá bài Tiên Đoán trước"
            pendingHandBuffChoice != null -> "Hãy chọn 1 đồng minh trên tay trước"
            (card.template.effectType == CardEffectType.CALL_TO_ARMS_EFFECT ||
                card.template.effectType == CardEffectType.REKSAI_CHAMPION_SPELL) && playerHand.size <= 1 ->
                "Cần ít nhất 1 lá bài khác trên tay"
            !hasEnoughMana -> if (payWithHealth) {
                "Không đủ Máu Nhà Chính (cần > $cost Máu)"
            } else if (isSpellLike) {
                "Không đủ Năng Lượng (thiếu $shortfall NL)"
            } else {
                "Không đủ NL Thường (thiếu $shortfall NL)"
            }
            canPlay -> null
            priorityHolder != PriorityHolder.PLAYER -> "Chờ lượt của đối thủ"
            card.template.requiresAllySacrificeOnPlay && playerBoard.none { it.template.type != CardType.LANDMARK } ->
                "Cần hy sinh 1 đồng minh trên bàn"
            (card.template.effectType == CardEffectType.SACRIFICE_DAMAGE ||
                card.template.effectType == CardEffectType.MORDEKAISER_DEATH_REALM) &&
                (playerBoard.none { it.template.type != CardType.LANDMARK } || enemyBoard.none { it.template.type != CardType.LANDMARK }) ->
                "Cần ít nhất 1 đồng minh và 1 kẻ địch"
            card.template.effectType == CardEffectType.ACQUIRED_TASTE_CAPTURE &&
                (playerBoard.none { it.template.id == "card_tahm_kench" } || enemyBoard.none { it.template.type != CardType.LANDMARK }) ->
                if (playerBoard.none { it.template.id == "card_tahm_kench" }) {
                    "Cần có Tahm Kench trên bàn"
                } else {
                    "Không có kẻ địch để Bắt Giữ"
                }
            (card.template.effectType == CardEffectType.BAYOU_BRUNCH_CAPTURE ||
                card.template.effectType == CardEffectType.VLADIMIR_CHAMPION_SPELL) &&
                playerBoard.count { it.template.type != CardType.LANDMARK } < 2 ->
                "Cần ít nhất 2 đồng minh trên bàn"
            card.template.effectType == CardEffectType.POSSESS_UNIT &&
                (enemyBoard.none { it.template.type != CardType.LANDMARK } || playerBoard.size >= 6) ->
                if (playerBoard.size >= 6) "Hàng chờ đã đầy (6/6)" else "Không có kẻ địch để Chiếm Hữu"
            card.template.effectType == CardEffectType.NO_MAU_TRA_MAU &&
                playerBoard.none { it.template.type == CardType.UNIT } ->
                "Cần có tùy tùng đồng minh trên bàn"
            card.template.effectType == CardEffectType.DENY_SPELL_OR_SKILL &&
                spellStack.none { CombatEngine.isDeniableStackEntry(this, it) } ->
                "Không có bài phép Nhanh, Chậm hoặc Kỹ Năng trên hàng chờ"
            card.template.effectType == CardEffectType.EXACT_COPY_ALLY &&
                (playerBoard.none { it.template.type != CardType.LANDMARK } || playerBoard.size >= 6) ->
                if (playerBoard.size >= 6) "Hàng chờ đã đầy (6/6)" else "Cần có đồng minh trên bàn"
            (card.template.effectType == CardEffectType.RIPOSTE_BUFF ||
                card.template.effectType == CardEffectType.GIVE_ALLY_ROUND_STATS ||
                card.template.effectType == CardEffectType.SUMMON_EPHEMERAL_COPY_1_1 ||
                card.template.effectType == CardEffectType.VIEGO_DESPAIR ||
                card.template.effectType == CardEffectType.KE_DU_CUOC_VUI ||
                card.template.effectType == CardEffectType.GRANT_DEATHLESS_ALLY) &&
                playerBoard.none { it.template.type != CardType.LANDMARK } ->
                "Cần có đồng minh trên bàn"
            (card.template.effectType == CardEffectType.ENTOMB_UNIT ||
                card.template.effectType == CardEffectType.VILE_FEAST ||
                card.template.effectType == CardEffectType.VENGEANCE_KILL) &&
                playerBoard.none { it.template.type != CardType.LANDMARK } &&
                enemyBoard.none { it.template.type != CardType.LANDMARK } ->
                "Cần ít nhất 1 bài quân trên bàn"
            (card.template.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_1 ||
                card.template.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_2 ||
                card.template.effectType == CardEffectType.XIN_ZHAO_SPELL_STAGE_3 ||
                card.template.effectType == CardEffectType.TOC_HANH_HU_KHONG ||
                card.template.effectType == CardEffectType.KIET_SUC ||
                card.template.effectType == CardEffectType.CAT_LUN) &&
                enemyBoard.none { it.template.type != CardType.LANDMARK } ->
                "Không có kẻ địch mục tiêu trên bàn"
            card.template.type == CardType.EQUIPMENT && card.usedThisRound -> "Mỗi trang bị chỉ dùng 1 lần mỗi vòng đấu"
            card.template.type == CardType.EQUIPMENT && playerBoard.none { it.template.type != CardType.LANDMARK } -> "Cần có đồng minh trên bàn"
            effectiveSpellSpeed(card.template) == SpellSpeed.FAST && isInCombat && playerFastSpellUsedInCombat ->
                "Mỗi đợt giao tranh chỉ dùng 1 Phép Nhanh"
            effectiveSpellSpeed(card.template) == SpellSpeed.FOCUS && (isInCombat || spellStack.isNotEmpty()) ->
                "Phép Tập Trung chỉ dùng ngoài giao tranh"
            effectiveSpellSpeed(card.template) == SpellSpeed.SLOW && (isInCombat || spellStack.isNotEmpty()) ->
                "Phép Chậm chỉ dùng ngoài giao tranh"
            else -> "Không thể ra bài lúc này"
        }

        return ManaPaymentPreview(
            cardCost = cost,
            isSpellLike = isSpellLike,
            spellManaUsed = spellUsed,
            regularManaUsed = regularUsed,
            spellManaRemaining = (spellAvail - spellUsed).coerceIn(0, 3),
            regularManaRemaining = (regularAvail - regularUsed).coerceIn(0, 10),
            regularShortfall = shortfall,
            hasEnoughMana = hasEnoughMana,
            canPlay = canPlay,
            blockReason = blockReason,
            requiresBoardReplacement = canPlay && requiresBoardReplacement(card)
        )
    }

    fun requiresBoardReplacement(card: HandCardInstance): Boolean {
        val type = card.template.type
        if (type != CardType.UNIT && type != CardType.CHAMPION && type != CardType.LANDMARK) return false
        if (playerBoard.size < 6) return false
        val hasActiveSigil = playerBoard.any { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
        if (hasActiveSigil && (card.template.id == "card_bieu_tuong_bao_to" || isTitanicInHand(card))) {
            return false
        }
        if (card.template.requiresAllySacrificeOnPlay &&
            playerBoard.any {
                it.template.type != CardType.LANDMARK &&
                    !isBaronNashorCardId(it.template.id) &&
                    (it.isSilenced || it.attachedItems.none { item -> item.cannotTakeDamageOrDie })
            }
        ) {
            return false
        }
        if ((type == CardType.UNIT || type == CardType.CHAMPION) &&
            playerBoard.any {
                it.template.resolvedSubtype == "HUSK" &&
                    !it.isSilenced &&
                    it.attachedItems.none { item -> item.cannotTakeDamageOrDie }
            }
        ) {
            return false
        }
        return true
    }
}

@Immutable
data class ManaPaymentPreview(
    val cardCost: Int,
    val isSpellLike: Boolean,
    val spellManaUsed: Int,
    val regularManaUsed: Int,
    val spellManaRemaining: Int,
    val regularManaRemaining: Int,
    val regularShortfall: Int,
    val hasEnoughMana: Boolean,
    val canPlay: Boolean,
    val blockReason: String?,
    val requiresBoardReplacement: Boolean = false
)

