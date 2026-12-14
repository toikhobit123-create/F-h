package com.example.engine

import com.example.model.AdventureCatalog
import com.example.model.AdventureConfig
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.ChampionLoadout
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.MapNode
import com.example.model.RunState
import com.example.model.UnitOnBoard
import java.util.UUID
import kotlin.random.Random

/**
 * Facade for combat game logic, delegating by domain to:
 * - [RoundEngine]: encounter initialization, priority passing, round start/end, card draw, mana/keywords.
 * - [CombatResolutionEngine]: attack/block declaration, combat strike resolution, damage/removal/status effects.
 * - [SpellResolver]: card playability, targeting, card/unit summoning, spell stack & effect resolution.
 * - [ChampionLevelUpEngine]: champion level-ups, board/hand/deck Lv2 propagation, follower transformations.
 */
object CombatEngine {

    internal const val EMPTY_DECK_FATIGUE_DAMAGE = RoundEngine.EMPTY_DECK_FATIGUE_DAMAGE

    private fun nextId(): String = UUID.randomUUID().toString().take(8)

    internal fun generateId(): String = nextId()

    internal fun resolveRng(state: CombatState?, explicitRng: Random): Random {
        if (explicitRng !== Random.Default) return explicitRng
        val seed = state?.rngSeed ?: return Random.Default
        return Random(seed * 6364136223846793005L + state.rngCounter.toLong() + 1L)
    }

    internal fun advanceRngStep(state: CombatState, explicitRng: Random): CombatState {
        if (explicitRng !== Random.Default || state.rngSeed == null) return state
        return state.copy(rngCounter = state.rngCounter + 1)
    }

    enum class ConstellationEffectPolarity {
        BUFF,   // Tăng chỉ số, hồi máu, tạo lá chắn, triệu hồi...
        DEBUFF  // Đóng băng, choáng, gây sát thương, giảm chỉ số, triệu hồi về tay...
    }

    // --- ROUND & PRIORITY ---

    fun computeTurnRegularMana(
        turn: Int,
        hasPower2: Boolean,
        hasPower5: Boolean,
        bonusManaGems: Int = 0
    ): Int = RoundEngine.computeTurnRegularMana(turn, hasPower2, hasPower5, bonusManaGems)

    internal fun canonicalEnemyPowerKey(title: String): String = RoundEngine.canonicalEnemyPowerKey(title)

    fun startCombat(
        runState: RunState,
        node: MapNode,
        rng: Random = Random.Default,
        rngSeed: Long? = null
    ): CombatState {
        val adventure = AdventureCatalog.getAdventure(runState.adventureId)
        val loadout = ChampionLoadout(championId = runState.championId)
        return createEncounter(
            runState = runState,
            loadout = loadout,
            adventure = adventure,
            node = node,
            rng = rng,
            rngSeed = rngSeed
        )
    }

    fun createEncounter(
        runState: RunState,
        loadout: ChampionLoadout,
        adventure: AdventureConfig,
        node: MapNode,
        rng: Random = Random.Default,
        rngSeed: Long? = null
    ): CombatState = RoundEngine.createEncounter(runState, loadout, adventure, node, rng, rngSeed)

    internal fun applyRoundStartHooks(
        state: CombatState,
        isGameStart: Boolean,
        rng: Random = Random.Default
    ): CombatState = RoundEngine.applyRoundStartHooks(state, isGameStart, rng)

    internal fun syncChampionSpellsInHand(state: CombatState): CombatState =
        RoundEngine.syncChampionSpellsInHand(state)

    internal fun createHandInstance(
        template: CardTemplate,
        isFleeting: Boolean = false,
        isCreated: Boolean = true
    ): HandCardInstance = RoundEngine.createHandInstance(template, isFleeting, isCreated)

    fun drawPlayerCard(state: CombatState, rng: Random = Random.Default): CombatState =
        RoundEngine.drawPlayerCard(state, rng)

    internal fun grantStatsToDeckUnits(
        state: CombatState,
        count: Int?,
        powerGain: Int,
        healthGain: Int,
        logs: MutableList<String>,
        sourceLabel: String
    ): CombatState = RoundEngine.grantStatsToDeckUnits(state, count, powerGain, healthGain, logs, sourceLabel)

    internal fun applyPluckyPoroEmpowerment(unit: UnitOnBoard): UnitOnBoard =
        RoundEngine.applyPluckyPoroEmpowerment(unit)

    internal fun refreshPluckyPoroEmpowerment(state: CombatState): CombatState =
        RoundEngine.refreshPluckyPoroEmpowerment(state)

    internal fun drawSpecificUnitFromDeck(
        state: CombatState,
        logs: MutableList<String>,
        predicate: (HandCardInstance) -> Boolean,
        rng: Random = Random.Default
    ): Pair<CombatState, HandCardInstance?> = RoundEngine.drawSpecificUnitFromDeck(state, logs, predicate, rng)

    fun passPriority(state: CombatState, rng: Random = Random.Default): CombatState =
        RoundEngine.passPriority(state, rng)

    internal fun drawEnemyCard(state: CombatState, rng: Random = Random.Default): CombatState =
        RoundEngine.drawEnemyCard(state, rng)

    internal fun advanceToNextRound(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = RoundEngine.advanceToNextRound(state, logs, rng)

    internal fun gainPlayerManaGem(
        state: CombatState,
        empty: Boolean,
        logs: MutableList<String>,
        sourceLabel: String = "Tăng Ngọc Năng Lượng"
    ): CombatState = RoundEngine.gainPlayerManaGem(state, empty, logs, sourceLabel)

    internal fun applyDeepBoardBuffs(state: CombatState, logs: MutableList<String>): CombatState =
        RoundEngine.applyDeepBoardBuffs(state, logs)

    internal fun refreshEvolveAndSeenKeywords(state: CombatState, logs: MutableList<String>): CombatState =
        RoundEngine.refreshEvolveAndSeenKeywords(state, logs)

    internal fun attachItemToHandCard(card: HandCardInstance, item: ItemTemplate): HandCardInstance =
        RoundEngine.attachItemToHandCard(card, item)

    internal fun grantPlayerAttackToken(
        state: CombatState,
        logs: MutableList<String>,
        reason: String? = null
    ): CombatState = RoundEngine.grantPlayerAttackToken(state, logs, reason)

    internal fun addEnemyCreatedCardToHand(
        state: CombatState,
        template: CardTemplate,
        logs: MutableList<String>
    ): CombatState = RoundEngine.addEnemyCreatedCardToHand(state, template, logs)

    internal fun triggerPlayerTrapOnEnemyDraw(
        state: CombatState,
        drawn: CardTemplate,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = RoundEngine.triggerPlayerTrapOnEnemyDraw(state, drawn, logs, rng)

    // --- SPELL & CARD PLAY ---

    fun canPlayCard(state: CombatState, card: HandCardInstance): Boolean =
        SpellResolver.canPlayCard(state, card)

    fun canPlayCard(
        state: CombatState,
        card: CardTemplate,
        isPlayer: Boolean,
        effectiveCost: Int = card.cost
    ): Boolean = SpellResolver.canPlayCard(state, card, isPlayer, effectiveCost)

    fun isBurstDirectNexusDamageSpell(card: CardTemplate): Boolean =
        SpellResolver.isBurstDirectNexusDamageSpell(card)

    fun requiresPlayerTarget(card: CardTemplate): Boolean =
        SpellResolver.requiresPlayerTarget(card)

    fun requiredPlayerTargetCount(card: CardTemplate): Int =
        SpellResolver.requiredPlayerTargetCount(card)

    fun getValidSpellTargetIds(state: CombatState, card: HandCardInstance): Pair<Set<String>, Set<String>> =
        SpellResolver.getValidSpellTargetIds(state, card)

    fun getValidSpellTargetIds(state: CombatState, card: CardTemplate): Pair<Set<String>, Set<String>> =
        SpellResolver.getValidSpellTargetIds(state, card)

    fun isAllyOnlySpell(state: CombatState, card: CardTemplate): Boolean =
        SpellResolver.isAllyOnlySpell(state, card)

    fun isDeniableStackEntry(state: CombatState, entry: SpellStackEntry): Boolean =
        com.example.engine.isDeniableStackEntry(state, entry)

    fun calculateFinalDamage(
        baseDamage: Int,
        card: CardTemplate? = null,
        state: CombatState,
        sourceIsPlayer: Boolean = true,
        extraBonus: Int = 0
    ): Int = SpellResolver.calculateFinalDamage(baseDamage, card, state, sourceIsPlayer, extraBonus)

    fun playCardFromHand(
        state: CombatState,
        handCardId: String,
        targetUnitId: String? = null,
        rng: Random = Random.Default,
        replaceUnitId: String? = null
    ): CombatState = SpellResolver.playCardFromHand(state, handCardId, targetUnitId, rng, replaceUnitId)

    internal fun summonPlayerUnit(
        state: CombatState,
        card: HandCardInstance,
        logs: MutableList<String>,
        forceEphemeral: Boolean = false,
        targetUnitId: String? = null,
        suppressSkill: Boolean = false,
        rng: Random = Random.Default
    ): Pair<CombatState, String?> =
        SpellResolver.summonPlayerUnit(state, card, logs, forceEphemeral, targetUnitId, suppressSkill, rng)

    internal fun summonEnemyUnitFromPool(
        state: CombatState,
        chosen: CardTemplate,
        spendMana: Int,
        logs: MutableList<String>,
        forceEphemeral: Boolean = false,
        sacrificeTargetId: String? = null,
        suppressSkill: Boolean = false,
        removeFromHand: Boolean = false,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.summonEnemyUnitFromPool(state, chosen, spendMana, logs, forceEphemeral, sacrificeTargetId, suppressSkill, removeFromHand, rng)

    internal fun grantEnemyRoyalStrengthIfEligible(
        state: CombatState,
        unitId: String,
        logs: MutableList<String>
    ): CombatState = com.example.engine.grantEnemyRoyalStrengthIfEligible(state, unitId, logs)

    internal fun applyEncroachingMistSummonBuff(
        state: CombatState,
        forPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState = SpellResolver.applyEncroachingMistSummonBuff(state, forPlayer, logs)

    internal fun removeFirstTemplate(hand: List<CardTemplate>, cardId: String): List<CardTemplate> =
        SpellResolver.removeFirstTemplate(hand, cardId)

    fun resolveSpellStack(state: CombatState, rng: Random = Random.Default): CombatState =
        SpellResolver.resolveSpellStack(state, rng)

    internal fun resolveSingleSpellEffect(
        state: CombatState,
        card: CardTemplate,
        sourceIsPlayer: Boolean,
        bonusDmg: Int = 0,
        logs: MutableList<String>,
        targetUnitId: String? = null,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.resolveSingleSpellEffect(state, card, sourceIsPlayer, bonusDmg, logs, targetUnitId, rng)

    fun queueSkillToStack(
        state: CombatState,
        skillCard: CardTemplate,
        sourceIsPlayer: Boolean,
        targetUnitId: String? = null,
        bonusDmg: Int = 0,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = SpellResolver.queueSkillToStack(state, skillCard, sourceIsPlayer, targetUnitId, bonusDmg, logs)

    internal fun completeCountdownLandmark(
        state: CombatState,
        landmark: UnitOnBoard,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.completeCountdownLandmark(state, landmark, logs, rng)

    fun resolveHandShuffleChoice(
        state: CombatState,
        chosenHandInstanceId: String,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.resolveHandShuffleChoice(state, chosenHandInstanceId, rng)

    fun resolvePredictChoice(
        state: CombatState,
        chosenInstanceId: String,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.resolvePredictChoice(state, chosenInstanceId, rng)

    fun resolveHandBuffChoice(
        state: CombatState,
        chosenHandInstanceId: String,
        rng: Random = Random.Default
    ): CombatState = SpellResolver.resolveHandBuffChoice(state, chosenHandInstanceId, rng)

    // --- CHAMPION LEVEL-UPS & TRANSFORMS ---

    internal fun checkChampionLevelUps(state: CombatState, logs: MutableList<String>): CombatState =
        ChampionLevelUpEngine.checkChampionLevelUps(state, logs)

    internal fun onPlayerSkillOrElementalPlayed(
        state: CombatState,
        logs: MutableList<String>,
        sourceLabel: String
    ): CombatState = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(state, logs, sourceLabel)

    internal fun levelUpSpecificChampion(
        state: CombatState,
        unitInstanceId: String,
        logs: MutableList<String>
    ): CombatState = ChampionLevelUpEngine.levelUpSpecificChampion(state, unitInstanceId, logs)

    internal fun pickThreeFollowerTransformOptions(
        targetCost: Int,
        rng: Random = Random.Default
    ): List<String> = ChampionLevelUpEngine.pickThreeFollowerTransformOptions(targetCost, rng)

    internal fun findRandomFollowerWithDelta(
        targetCost: Int,
        rng: Random = Random.Default
    ): CardTemplate = ChampionLevelUpEngine.findRandomFollowerWithDelta(targetCost, rng)

    internal fun transformPlayerUnitToTemplate(
        state: CombatState,
        unitInstanceId: String,
        newTemplate: CardTemplate,
        logs: MutableList<String>
    ): CombatState = ChampionLevelUpEngine.transformPlayerUnitToTemplate(state, unitInstanceId, newTemplate, logs)

    fun resolveFollowerTransformChoice(state: CombatState, chosenCardId: String): CombatState =
        ChampionLevelUpEngine.resolveFollowerTransformChoice(state, chosenCardId)

    // --- COMBAT RESOLUTION & UNIT EFFECTS ---

    internal fun getConstellationTargets(
        state: CombatState,
        polarity: ConstellationEffectPolarity,
        restrictToIds: Set<String>? = null
    ): List<UnitOnBoard> = CombatResolutionEngine.getConstellationTargets(state, polarity, restrictToIds)

    internal fun applyEnemyAttackConstellationPowers(
        state: CombatState,
        enemyAttackerIds: List<String>,
        logs: MutableList<String>
    ): CombatState = CombatResolutionEngine.applyEnemyAttackConstellationPowers(state, enemyAttackerIds, logs)

    fun enterAttackDeclaration(state: CombatState): CombatState =
        CombatResolutionEngine.enterAttackDeclaration(state)

    fun cancelAttackDeclaration(state: CombatState): CombatState =
        CombatResolutionEngine.cancelAttackDeclaration(state)

    fun toggleUnitAttack(state: CombatState, unitId: String): CombatState =
        CombatResolutionEngine.toggleUnitAttack(state, unitId)

    fun selectChallengerAttacker(state: CombatState, attackerId: String?): CombatState =
        CombatResolutionEngine.selectChallengerAttacker(state, attackerId)

    fun assignChallengerTarget(state: CombatState, attackerId: String, enemyId: String): CombatState =
        CombatResolutionEngine.assignChallengerTarget(state, attackerId, enemyId)

    fun clearChallengerTarget(state: CombatState, attackerId: String): CombatState =
        CombatResolutionEngine.clearChallengerTarget(state, attackerId)

    fun commitPlayerAttack(state: CombatState, rng: Random = Random.Default): CombatState =
        CombatResolutionEngine.commitPlayerAttack(state, rng)

    fun assignPlayerBlocker(state: CombatState, attackerId: String, blockerId: String): CombatState =
        CombatResolutionEngine.assignPlayerBlocker(state, attackerId, blockerId)

    fun removePlayerBlocker(state: CombatState, attackerId: String): CombatState =
        CombatResolutionEngine.removePlayerBlocker(state, attackerId)

    fun commitPlayerBlock(state: CombatState, rng: Random = Random.Default): CombatState =
        CombatResolutionEngine.commitPlayerBlock(state, rng)

    internal fun finishPlayerAttackCombat(state: CombatState, rng: Random = Random.Default): CombatState =
        CombatResolutionEngine.finishPlayerAttackCombat(state, rng)

    internal fun finishEnemyAttackCombat(state: CombatState, rng: Random = Random.Default): CombatState =
        CombatResolutionEngine.finishEnemyAttackCombat(state, rng)

    internal fun resolveCombatResolution(
        state: CombatState,
        playerIsAttacking: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = CombatResolutionEngine.resolveCombatResolution(state, playerIsAttacking, logs, rng)

    internal fun performNonCombatStrike(
        state: CombatState,
        strikerId: String,
        strikerIsPlayer: Boolean,
        targetId: String,
        targetIsEnemy: Boolean,
        overrideDamage: Int? = null,
        strikerSnapshot: UnitOnBoard? = null,
        deferStrikeHook: Boolean = false,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = CombatResolutionEngine.performNonCombatStrike(
        state, strikerId, strikerIsPlayer, targetId, targetIsEnemy,
        overrideDamage, strikerSnapshot, deferStrikeHook, logs, rng
    )

    internal fun damageUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        damage: Int,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = CombatResolutionEngine.damageUnit(state, unitId, isEnemy, damage, isSpell, fromAllyEffect, logs, rng)

    internal fun releaseCapturedUnits(
        state: CombatState,
        captor: UnitOnBoard,
        logs: MutableList<String>
    ): CombatState = CombatResolutionEngine.releaseCapturedUnits(state, captor, logs)

    internal fun removeUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default,
        countsAsSlay: Boolean = true,
        slainByPlayer: Boolean = (isEnemy && countsAsSlay),
        fromDamage: Boolean = false
    ): CombatState = CombatResolutionEngine.removeUnit(state, unitId, isEnemy, logs, rng, countsAsSlay, slainByPlayer, fromDamage)

    fun recallUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf(),
        causedByPlayer: Boolean = !isEnemy
    ): CombatState = CombatResolutionEngine.recallUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs, causedByPlayer)

    fun obliterateUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf(),
        allowLandmark: Boolean = false
    ): CombatState = CombatResolutionEngine.obliterateUnit(
        state, unitId, isEnemy, isSpell, fromAllyEffect, logs, allowLandmark = allowLandmark
    )

    fun captureUnit(
        state: CombatState,
        captorId: String,
        captorIsPlayer: Boolean,
        targetId: String,
        targetIsEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.captureUnit(
        state, captorId, captorIsPlayer, targetId, targetIsEnemy, isSpell, fromAllyEffect, logs
    )

    fun silenceUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.silenceUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    fun applySpirit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        stacks: Int = 1,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.applySpirit(state, unitId, isEnemy, stacks, logs)

    fun applyGloom(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        stacks: Int = 1,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.applyGloom(state, unitId, isEnemy, stacks, isSpell, fromAllyEffect, logs)

    internal fun frostbiteUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.frostbiteUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    internal fun stunUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = CombatResolutionEngine.stunUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    internal fun stunEnemyUnit(state: CombatState, unitId: String, logs: MutableList<String>): CombatState =
        CombatResolutionEngine.stunEnemyUnit(state, unitId, logs)

    internal fun dealDamageToEnemyNexus(state: CombatState, dmg: Int, logs: MutableList<String>): CombatState =
        CombatResolutionEngine.dealDamageToEnemyNexus(state, dmg, logs)

    internal fun dealDamageToPlayerNexus(
        state: CombatState,
        dmg: Int,
        logs: MutableList<String>,
        fromPlayerSource: Boolean = false
    ): CombatState = CombatResolutionEngine.dealDamageToPlayerNexus(state, dmg, logs, fromPlayerSource)

    internal fun grantEnemyChallengerShowdownBuff(
        state: CombatState,
        attackerId: String,
        logs: MutableList<String>
    ): CombatState = CombatResolutionEngine.grantEnemyChallengerShowdownBuff(state, attackerId, logs)

    internal fun applyAttackSupportBuffs(
        state: CombatState,
        orderedAttackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String>
    ): CombatState = CombatResolutionEngine.applyAttackSupportBuffs(state, orderedAttackerIds, playerIsAttacking, logs)

    fun startFreeAttack(
        state: CombatState,
        attackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String> = mutableListOf(),
        rng: Random = Random.Default
    ): CombatState = CombatResolutionEngine.startFreeAttack(state, attackerIds, playerIsAttacking, logs, rng)

    internal fun checkGameOver(state: CombatState): CombatState =
        CombatResolutionEngine.checkGameOver(state)

    fun tossCards(
        state: CombatState,
        count: Int,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = RoundEngine.tossCards(state, count, isPlayer, logs)

    fun forgeUnit(
        state: CombatState,
        unitId: String,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.forgeUnit(state, unitId, isPlayer, logs)

    fun improviseUnit(
        state: CombatState,
        unitId: String,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf(),
        rng: Random = Random.Default
    ): CombatState = com.example.engine.improviseUnit(state, unitId, isPlayer, logs, rng)

    fun triggerReforge(
        state: CombatState,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf(),
        rng: Random = Random.Default
    ): CombatState = com.example.engine.triggerReforge(state, isPlayer, logs, rng)

    fun attachCardToUnit(
        state: CombatState,
        attachTemplate: CardTemplate,
        hostId: String,
        hostIsPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.attachCardToUnit(state, attachTemplate, hostId, hostIsPlayer, logs)

    fun summonAmbushUnit(
        state: CombatState,
        card: HandCardInstance,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf(),
        rng: Random = Random.Default
    ): Pair<CombatState, String?> = com.example.engine.summonAmbushUnit(state, card, isPlayer, logs, rng)

    fun revealAmbushUnit(
        state: CombatState,
        unitId: String,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.revealAmbushUnit(state, unitId, isPlayer, logs)

    fun applyDisguise(
        state: CombatState,
        unitId: String,
        disguiseTemplate: CardTemplate,
        isPlayer: Boolean = true,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.applyDisguise(state, unitId, disguiseTemplate, isPlayer, logs)
}
