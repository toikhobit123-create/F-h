package com.example.engine

import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.isBaronNashorCardId
import com.example.model.isTitanic
import com.example.util.AppLogger
import kotlinx.coroutines.CancellationException

/**
 * Hệ thống Trí Tuệ Nhân Tạo Tổng Quát Đa Tình Huống (Generalized AI) theo Quy-tắc-AI.pdf (Phần 2):
 * - 2.1: Định giá thực thể bằng CombatSimulator.threatScore & playValue
 * - 2.2: Mô phỏng giao tranh bằng CombatSimulator.simulatePair (tính trước spellStack, Quick Attack, Tough/Barrier, Overwhelm)
 * - 2.3: Ma trận quyết định 4 bước IDLE_ACTION (Lethal Open Attack -> Board Dev -> Attack -> Proactive Spell),
 *        3 tầng DECLARING_BLOCK (Favorable -> Value -> Chump Block <= 4 HP),
 *        và phản hồi RESOLVING_STACK (Defensive Trick ThreatScore >= 8.0, Disruption, Pass đúng lúc)
 * - 2.4: Failsafe bắt buộc tránh vòng lặp vô hạn hoặc treo priority ở ENEMY.
 */
object EnemyAIController {

    private const val DEFENSIVE_TRICK_THREAT_THRESHOLD = 8.0
    private const val MAX_AI_ACTIONS_PER_ROUND = 24

    private fun isViegoNexusAggro(state: CombatState): Boolean =
        CombatEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) == "VIEGO_DOMINION" ||
            state.enemyBoard.any { it.template.id == "card_viego" && !it.isSilenced }

    /**
     * Ưu tiên chọn mục tiêu của người chơi theo ATK cao nhất -> HP cao nhất -> Tướng -> ThreatScore.
     */
    private fun playerTargetComparator(state: CombatState): Comparator<UnitOnBoard> =
        compareBy<UnitOnBoard> { it.effectivePower }
            .thenBy { it.health }
            .thenBy { if (it.template.isChampion) 1 else 0 }
            .thenBy { CombatSimulator.threatScore(it, state) }

    private fun pickTopPriorityPlayerTarget(
        candidates: Iterable<UnitOnBoard>,
        state: CombatState
    ): UnitOnBoard? = candidates.maxWithOrNull(playerTargetComparator(state))

    private fun sortPlayerTargetsByPriority(
        candidates: Iterable<UnitOnBoard>,
        state: CombatState
    ): List<UnitOnBoard> = candidates.sortedWith(playerTargetComparator(state).reversed())

    private fun hasAiChampionOnBoard(state: CombatState): Boolean =
        state.enemyBoard.any { it.template.isChampion && !it.isSilenced }

    private fun isProtectiveSpellEffect(effectType: CardEffectType): Boolean =
        effectType == CardEffectType.GIVE_BARRIER_AND_DRAW ||
            effectType == CardEffectType.RALLY_AND_SHIELD ||
            effectType == CardEffectType.RIPOSTE_BUFF ||
            effectType == CardEffectType.GIVE_ALLY_ROUND_STATS ||
            effectType == CardEffectType.RANGERS_RESOLVE_BUFF

    private fun isChampionSafeToAttack(
        champ: UnitOnBoard,
        state: CombatState
    ): Boolean {
        if (!champ.canAttack) return false

        // Tryndamere Lv1 khi sắp chết sẽ thăng cấp thành 9|9 Áp Đảo + Kiên Cường + Đáng Sợ
        if (champ.template.id == "card_tryndamere" && !champ.isLeveledUp && !champ.isSilenced) {
            return true
        }

        val simChampBase = if (!champ.isSilenced &&
            champ.keywords.contains(Keyword.CHALLENGER) &&
            CombatEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) == "FIORA_SHOWDOWN"
        ) {
            champ.copy(
                power = champ.power + 2,
                health = champ.health + 2,
                maxHealth = champ.maxHealth + 2,
                keywords = champ.keywords + Keyword.TOUGH
            )
        } else champ

        val eligibleBlockers = state.playerBoard.filter { it.canBlockAttacker(simChampBase) }
        if (eligibleBlockers.isEmpty()) {
            return simChampBase.strikePower > 0 || simChampBase.impactStacks > 0
        }

        // Tướng có Thách Đấu chỉ bị chặn bởi mục tiêu mình kéo -> an toàn nếu có mục tiêu kéo mà Tướng sống (hoặc Fiora thắng ngay)
        if (!simChampBase.isSilenced && simChampBase.keywords.contains(Keyword.CHALLENGER)) {
            val challengeTargets = state.playerBoard.filter { it.canBeChallenged }
            if (simChampBase.template.id == "card_fiora") {
                val fioraTarget = pickFioraChallengeTarget(champ, simChampBase, challengeTargets, state)
                if (fioraTarget != null) {
                    val sim = CombatSimulator.simulatePair(simChampBase, fioraTarget, state.spellStack, state)
                    return !sim.attackerDies || (champ.killCount >= 3 && sim.blockerDies)
                }
            }
            return challengeTargets.any { target ->
                !CombatSimulator.simulatePair(simChampBase, target, state.spellStack, state).attackerDies
            }
        }

        // Ashe tấn công sẽ Đóng Băng kẻ địch mạnh nhất của người chơi về 0 ATK trước khi chặn
        val effectiveBlockers = if (simChampBase.template.id == "card_ashe" && !simChampBase.isSilenced) {
            val frostTargetId = state.playerBoard
                .filter { it.template.type != CardType.LANDMARK && !it.isFrostbitten }
                .maxByOrNull { it.effectivePower }
                ?.instanceId
            eligibleBlockers.map { blk ->
                if (blk.instanceId == frostTargetId) blk.copy(isFrostbitten = true, frostbiteReduction = blk.power) else blk
            }
        } else {
            eligibleBlockers
        }

        return effectiveBlockers.all { blk ->
            !CombatSimulator.simulatePair(simChampBase, blk, state.spellStack, state).attackerDies
        }
    }

    private fun findThreatenedAiChampion(state: CombatState): UnitOnBoard? {
        val champs = state.enemyBoard
            .filter { it.template.isChampion && !it.isSilenced }
            .sortedWith(
                compareByDescending<UnitOnBoard> { if (it.isLeveledUp) 1 else 0 }
                    .thenByDescending { CombatSimulator.threatScore(it, state) }
            )
        if (champs.isEmpty()) return null

        for (champ in champs) {
            val simNoCombat = CombatSimulator.simulatePair(
                attacker = champ,
                blocker = null,
                pendingStack = state.spellStack,
                state = state
            )
            if (simNoCombat.attackerDiedOnStack) return champ
        }

        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
            for ((atkId, blkId) in state.blockPairings) {
                if (state.playerInitiatedCombat) {
                    val playerAtk = state.playerBoard.find { it.instanceId == atkId }
                    val aiChamp = champs.find { it.instanceId == blkId }
                    if (playerAtk != null && aiChamp != null &&
                        CombatSimulator.simulatePair(playerAtk, aiChamp, state.spellStack, state).blockerDies
                    ) {
                        return aiChamp
                    }
                } else {
                    val aiChamp = champs.find { it.instanceId == atkId }
                    val playerBlk = state.playerBoard.find { it.instanceId == blkId }
                    if (aiChamp != null &&
                        CombatSimulator.simulatePair(aiChamp, playerBlk, state.spellStack, state).attackerDies
                    ) {
                        return aiChamp
                    }
                }
            }
        }
        return null
    }

    private fun pickFioraChallengeTarget(
        fiora: UnitOnBoard,
        simFiora: UnitOnBoard,
        availableTargets: List<UnitOnBoard>,
        state: CombatState
    ): UnitOnBoard? {
        if (availableTargets.isEmpty()) return null
        val champions = availableTargets.filter { it.template.isChampion }
        val followers = availableTargets.filter { !it.template.isChampion }

        // 1. Ưu tiên thách đấu quân Anh Hùng nếu tiêu diệt được và Fiora sống sót
        val killableChampions = champions.mapNotNull { champ ->
            val sim = CombatSimulator.simulatePair(simFiora, champ, state.spellStack, state)
            if (sim.blockerDies) champ to sim else null
        }
        val survivingKillableChamp = killableChampions
            .filter { (_, sim) -> !sim.attackerDies }
            .map { (champ, _) -> champ }
            .let { pickTopPriorityPlayerTarget(it, state) }
        if (survivingKillableChamp != null) return survivingKillableChamp

        // Nếu Fiora đã có 3/4 kill (kill tiếp theo thắng ngay) -> thách đấu Anh Hùng tiêu diệt được ngay cả khi đổi mạng
        if (fiora.killCount >= 3 && killableChampions.isNotEmpty()) {
            return pickTopPriorityPlayerTarget(killableChampions.map { it.first }, state)
        }

        // 2. Sau đó tới các tùy tùng yếu nhất mà Fiora sống sót (giữ Fiora sống để lên cấp & thắng)
        val killableFollowers = followers.mapNotNull { follower ->
            val sim = CombatSimulator.simulatePair(simFiora, follower, state.spellStack, state)
            if (sim.blockerDies) follower to sim else null
        }
        val weakestSurvivingFollower = killableFollowers
            .filter { (_, sim) -> !sim.attackerDies }
            .minWithOrNull(
                compareBy<Pair<UnitOnBoard, PairSimulationResult>> { (f, _) -> f.effectivePower + f.health }
                    .thenBy { (f, _) -> CombatSimulator.threatScore(f, state) }
            )
            ?.first
        if (weakestSurvivingFollower != null) return weakestSurvivingFollower

        if (fiora.killCount >= 3 && killableFollowers.isNotEmpty()) {
            return killableFollowers
                .minWithOrNull(
                    compareBy<Pair<UnitOnBoard, PairSimulationResult>> { (f, _) -> f.effectivePower + f.health }
                        .thenBy { (f, _) -> CombatSimulator.threatScore(f, state) }
                )
                ?.first
        }

        // Nếu chưa giết được nhưng Fiora vẫn sống sót -> kéo kẻ địch Fiora sống qua
        val safestSurvivableTarget = availableTargets
            .filter { !CombatSimulator.simulatePair(simFiora, it, state.spellStack, state).attackerDies }
            .minWithOrNull(
                compareBy<UnitOnBoard> { it.effectivePower + it.health }
                    .thenBy { CombatSimulator.threatScore(it, state) }
            )
        if (safestSurvivableTarget != null) return safestSurvivableTarget

        return null
    }

    fun executeTurn(
        state: CombatState,
        onAiError: (Throwable) -> Unit = { throw it }
    ): CombatState {
        if (state.phase == CombatPhase.GAME_OVER || state.priorityHolder != PriorityHolder.ENEMY) {
            return state
        }

        val logs = state.combatLog.toMutableList()
        return try {
            if (state.consecutiveAiActionsInRound >= MAX_AI_ACTIONS_PER_ROUND) {
                logs.add("AI đạt ngưỡng an toàn hành động — nhường lượt tránh lặp vô hạn.")
                return safeFailsafePass(state, logs)
            }

            val result = executeTurnInternal(state, logs)
            if (result == state) {
                safeFailsafePass(state, logs)
            } else if (result.round != state.round || result.priorityHolder != PriorityHolder.ENEMY) {
                result.copy(consecutiveAiActionsInRound = 0)
            } else {
                result.copy(consecutiveAiActionsInRound = state.consecutiveAiActionsInRound + 1)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.e("EnemyAI", "AI decision failed", e)
            onAiError(e)
            safeFailsafePass(state, logs)
        }
    }

    private fun executeTurnInternal(state: CombatState, logs: MutableList<String>): CombatState {
        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && state.playerInitiatedCombat && !state.blockCommitted) {
            return handleBlockDeclaration(state, logs)
        }

        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
            state.playerInitiatedCombat &&
            state.blockCommitted &&
            !state.playerCastSpellInBlock &&
            state.spellStack.any { it.card.id == "skill_glacial_storm" }
        ) {
            logs.add("Địch không có hành động — Bão Băng Giá tự động áp dụng!")
            return CombatEngine.resolveSpellStack(state.copy(combatLog = logs.takeLast(16)))
        }

        if (state.spellStack.isNotEmpty()) {
            return handleSpellStackResponse(state, logs)
        }

        return when (state.phase) {
            CombatPhase.SPELL_STACK_PHASE -> handleSpellStackResponse(state, logs)
            CombatPhase.MAIN_ACTION_PHASE -> handleMainActionPhase(state, logs)
            CombatPhase.COMBAT_DECLARE_BLOCK_PHASE -> {
                if (state.playerInitiatedCombat) {
                    if (state.blockCommitted) {
                        CombatEngine.finishPlayerAttackCombat(state)
                    } else {
                        handleBlockDeclaration(state, logs)
                    }
                } else if (state.blockCommitted) {
                    val reactiveSpell = pickReactiveCombatSpell(state, playerIsAttacking = false)
                    if (reactiveSpell != null) {
                        castEnemySpell(state, reactiveSpell.first, logs, targetUnitId = reactiveSpell.second)
                    } else if (state.enemyCastBurstInBlock) {
                        logs.add("Địch chuyển quyền phản hồi sau phép Siêu Tốc.")
                        state.copy(
                            enemyCastBurstInBlock = false,
                            priorityHolder = PriorityHolder.PLAYER,
                            consecutivePasses = 0,
                            combatLog = logs.takeLast(16)
                        )
                    } else {
                        CombatEngine.finishEnemyAttackCombat(state)
                    }
                } else {
                    state.copy(priorityHolder = PriorityHolder.PLAYER)
                }
            }
            CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            CombatPhase.COMBAT_RESOLUTION_PHASE,
            CombatPhase.GAME_OVER -> state
        }
    }

    /**
     * Failsafe bắt buộc (Mục 2.4): Bất kỳ khi nào gặp ngoại lệ, kẹt trạng thái hoặc đạt giới hạn hành động,
     * ép chuyển quyền ưu tiên / giải quyết Stack / kết thúc giao tranh an toàn.
     */
    internal fun safeFailsafePass(state: CombatState, logs: MutableList<String>): CombatState {
        val cleanState = state.copy(consecutiveAiActionsInRound = 0)
        if (cleanState.phase == CombatPhase.GAME_OVER) return cleanState
        if (cleanState.spellStack.isNotEmpty()) {
            return CombatEngine.resolveSpellStack(cleanState.copy(combatLog = logs.takeLast(16)))
        }
        return when (cleanState.phase) {
            CombatPhase.COMBAT_DECLARE_BLOCK_PHASE -> {
                if (cleanState.playerInitiatedCombat) {
                    if (!cleanState.blockCommitted) {
                        cleanState.copy(
                            blockCommitted = true,
                            priorityHolder = PriorityHolder.PLAYER,
                            consecutivePasses = 0,
                            combatLog = logs.takeLast(16)
                        )
                    } else {
                        CombatEngine.finishPlayerAttackCombat(cleanState)
                    }
                } else {
                    CombatEngine.finishEnemyAttackCombat(cleanState)
                }
            }
            else -> {
                val nextPasses = cleanState.consecutivePasses + 1
                if (nextPasses >= 2) {
                    logs.add("Địch bỏ qua. Kết thúc Vòng ${cleanState.round}.")
                    CombatEngine.advanceToNextRound(cleanState, logs)
                } else {
                    logs.add("Địch đã chuyển lượt.")
                    cleanState.copy(
                        consecutivePasses = nextPasses,
                        priorityHolder = PriorityHolder.PLAYER,
                        combatLog = logs.takeLast(16)
                    )
                }
            }
        }
    }

    // Case A: Phản hồi Chuỗi Phép (RESOLVING_STACK) - Mục 2.3.C
    private fun handleSpellStackResponse(state: CombatState, logs: MutableList<String>): CombatState {
        val isInCombat = state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        val responseSpells = state.enemyHand.filter {
            it.type == CardType.SPELL &&
                CombatEngine.canPlayCard(state, it, isPlayer = false)
        }

        // 1. Phản hồi cứu Tướng trước tiên, sau đó tới đơn vị AI giá trị cao (ThreatScore >= 8.0)
        val threatenedChamp = findThreatenedAiChampion(state)
        val threatenedHighValueUnit = threatenedChamp ?: findThreatenedAiUnit(state, DEFENSIVE_TRICK_THREAT_THRESHOLD)
        val aiHasChampOnBoard = hasAiChampionOnBoard(state)

        // 2. Phản hồi ngắt nhịp (Disruption): kiểm tra xem người chơi có đang tung đòn kết liễu Nhà Chính AI hay không
        val playerAttackers = if (!state.playerInitiatedCombat && state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
            emptyList()
        } else {
            state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
        }
        val incomingToAiNexus = CombatSimulator.estimateIncomingNexusDamage(
            attackers = playerAttackers,
            blockPairings = state.blockPairings,
            defenderBoard = state.enemyBoard,
            pendingStack = state.spellStack,
            attackerIsPlayer = true,
            state = state
        )
        val isPlayerThreateningLethal = incomingToAiNexus >= state.enemyNexusHp

        var chosenTargetId: String? = null
        val reactiveSpell = responseSpells.firstOrNull { spell ->
            when (spell.effectType) {
                CardEffectType.GIVE_BARRIER_AND_DRAW -> {
                    val barrierTarget = threatenedChamp
                        ?: if (!aiHasChampOnBoard) {
                            threatenedHighValueUnit ?: findThreatenedAiUnit(state, maxOf(4.5, spell.cost * 1.5))
                        } else null
                    val target = barrierTarget?.takeIf {
                        it.template.type != CardType.LANDMARK &&
                            !it.hasBarrier &&
                            (it.template.isChampion || spell.cost <= CombatSimulator.threatScore(it, state) * 0.8) &&
                            doesBarrierSaveAiUnit(it, state)
                    }
                    if (target != null) {
                        chosenTargetId = target.instanceId
                        true
                    } else false
                }
                CardEffectType.RALLY_AND_SHIELD -> {
                    val barrierTarget = threatenedChamp
                        ?: if (!aiHasChampOnBoard) threatenedHighValueUnit else null
                    val target = barrierTarget?.takeIf {
                        !it.hasBarrier &&
                            (it.template.isChampion || spell.cost <= CombatSimulator.threatScore(it, state) * 0.8) &&
                            doesBarrierSaveAiUnit(it, state)
                    }
                    if (target != null) {
                        chosenTargetId = target.instanceId
                        true
                    } else false
                }
                CardEffectType.STUN_TARGET,
                CardEffectType.FROSTBITE_TARGET,
                CardEffectType.SUCCUMB_TO_THE_COLD,
                CardEffectType.FROSTBITE_TWO,
                CardEffectType.ANIVIA_CHAMPION_SPELL -> {
                    val isStun = spell.effectType == CardEffectType.STUN_TARGET
                    val isTwoTarget = spell.effectType == CardEffectType.FROSTBITE_TWO ||
                        spell.effectType == CardEffectType.ANIVIA_CHAMPION_SPELL
                    val lethalAttackers = playerAttackers.filter {
                        it.template.type != CardType.LANDMARK &&
                            !it.isStunned &&
                            !isAttackingXinZhao6StarSpellImmune(state, it) &&
                            !isUnitAlreadyDyingOnStack(it, state) &&
                            (isStun || (!it.isFrostbitten && !it.keywords.contains(Keyword.FORMIDABLE) && it.effectivePower > 0))
                    }
                    val threatCombatOpponent = threatenedHighValueUnit?.let { protectedUnit ->
                        val combatAttackerId = state.blockPairings.entries
                            .firstOrNull { it.value == protectedUnit.instanceId || it.key == protectedUnit.instanceId }
                            ?.let { if (it.value == protectedUnit.instanceId) it.key else it.value }
                        state.playerBoard.find { it.instanceId == combatAttackerId && it.template.type != CardType.LANDMARK }
                            ?.takeIf {
                                !it.isStunned &&
                                    !isAttackingXinZhao6StarSpellImmune(state, it) &&
                                    !isUnitAlreadyDyingOnStack(it, state) &&
                                    (isStun || (!it.isFrostbitten && !it.keywords.contains(Keyword.FORMIDABLE) && it.effectivePower > 0))
                            }
                    }
                    val candidate = if (isPlayerThreateningLethal && lethalAttackers.isNotEmpty()) {
                        lethalAttackers.maxWithOrNull(
                            compareBy<UnitOnBoard> { CombatSimulator.simulatePair(it, null, state.spellStack, state).damageToDefenderNexus }
                                .then(playerTargetComparator(state))
                        )
                    } else if (threatCombatOpponent != null) {
                        threatCombatOpponent
                    } else if (lethalAttackers.isNotEmpty()) {
                        pickTopPriorityPlayerTarget(lethalAttackers, state)
                    } else if (isInCombat && !state.playerInitiatedCombat) {
                        val blockerTargets = state.blockPairings.values
                            .mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                        val pool = (blockerTargets.ifEmpty { state.playerBoard }).filter {
                            it.template.type != CardType.LANDMARK &&
                                !it.isStunned &&
                                !isAttackingXinZhao6StarSpellImmune(state, it) &&
                                !isUnitAlreadyDyingOnStack(it, state) &&
                                (isStun || (!it.isFrostbitten && !it.keywords.contains(Keyword.FORMIDABLE) && it.effectivePower > 0))
                        }
                        pickTopPriorityPlayerTarget(pool, state)
                    } else null

                    if (candidate != null) {
                        chosenTargetId = if (isTwoTarget) {
                            val secondPool = sortPlayerTargetsByPriority(
                                (lethalAttackers + state.playerBoard)
                                    .distinctBy { it.instanceId }
                                    .filter {
                                        it.template.type != CardType.LANDMARK &&
                                            it.instanceId != candidate.instanceId &&
                                            !it.isStunned &&
                                            !it.isFrostbitten &&
                                            !isAttackingXinZhao6StarSpellImmune(state, it) &&
                                            !isUnitAlreadyDyingOnStack(it, state)
                                    },
                                state
                            ).firstOrNull()
                            listOfNotNull(candidate.instanceId, secondPool?.instanceId).joinToString("|")
                        } else {
                            candidate.instanceId
                        }
                        true
                    } else false
                }
                CardEffectType.KIET_SUC -> {
                    val pool = (playerAttackers + state.playerBoard)
                        .distinctBy { it.instanceId }
                        .filter {
                            it.template.type != CardType.LANDMARK &&
                                !isHostileSpellImmune(state, it) &&
                                !isUnitAlreadyDyingOnStack(it, state) &&
                                (it.effectivePower > 0 || !it.keywords.contains(Keyword.AGITATED))
                        }
                    val chosen = pickTopPriorityPlayerTarget(pool, state)
                    if (chosen != null && (isPlayerThreateningLethal || threatenedHighValueUnit != null || isInCombat)) {
                        chosenTargetId = chosen.instanceId
                        true
                    } else false
                }
                CardEffectType.CAT_LUN -> {
                    val pool = sortPlayerTargetsByPriority(
                        (playerAttackers + state.playerBoard)
                            .distinctBy { it.instanceId }
                            .filter {
                                it.template.type != CardType.LANDMARK &&
                                    !isHostileSpellImmune(state, it) &&
                                    !isUnitAlreadyDyingOnStack(it, state)
                            },
                        state
                    )
                    val primary = pool.firstOrNull()
                    if (primary != null && (isPlayerThreateningLethal || threatenedHighValueUnit != null || isInCombat)) {
                        val useTwoTargets = pool.size >= 2 &&
                            pool[0].effectivePower < 5 &&
                            pool.count { it.keywords.any { kw -> kw.category == com.example.model.KeywordCategory.COMBAT_POSITIVE } } >= 2
                        chosenTargetId = if (useTwoTargets) {
                            pool.take(2).joinToString("|") { it.instanceId }
                        } else {
                            primary.instanceId
                        }
                        true
                    } else false
                }
                CardEffectType.DEAL_DAMAGE_ANY,
                CardEffectType.DRAIN -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val killableAttacker = pickTopPriorityPlayerTarget(
                        playerAttackers.filter {
                            it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) &&
                                it.health <= effDmg && !isUnitAlreadyDyingOnStack(it, state)
                        },
                        state
                    )
                    val highValueKill = pickTopPriorityPlayerTarget(
                        state.playerBoard.filter {
                            it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) &&
                                it.health <= effDmg && !isUnitAlreadyDyingOnStack(it, state) &&
                                (CombatSimulator.threatScore(it, state) >= spell.cost * 1.2 || isPlayerThreateningLethal || threatenedChamp != null)
                        },
                        state
                    )

                    val chosen = killableAttacker ?: highValueKill
                    if (chosen != null) {
                        chosenTargetId = chosen.instanceId
                        true
                    } else if (state.playerNexusHp <= effDmg) {
                        chosenTargetId = "PLAYER_NEXUS"
                        true
                    } else false
                }
                CardEffectType.SACRIFICE_DAMAGE -> {
                    val sacrificeAlly = pickExpendableAiSacrifice(state)
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val targetEnemy = pickTopPriorityPlayerTarget(
                        (playerAttackers + state.playerBoard)
                            .distinctBy { it.instanceId }
                            .filter {
                                it.template.type != CardType.LANDMARK &&
                                    !isHostileSpellImmune(state, it) &&
                                    !isUnitAlreadyDyingOnStack(it, state) &&
                                    (it.health <= effDmg || isPlayerThreateningLethal)
                            },
                        state
                    )
                    if (sacrificeAlly != null && targetEnemy != null &&
                        (CombatSimulator.threatScore(targetEnemy, state) > CombatSimulator.threatScore(sacrificeAlly, state) || isPlayerThreateningLethal)
                    ) {
                        chosenTargetId = "${sacrificeAlly.instanceId}|${targetEnemy.instanceId}"
                        true
                    } else false
                }
                CardEffectType.SINGLE_COMBAT_STRIKE -> {
                    val nonChampAllies = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && !it.template.isChampion }
                    val safeChamps = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.template.isChampion }
                    val orderedAllies = nonChampAllies + safeChamps
                    val killableEnemies = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { p ->
                            val pThreat = CombatSimulator.threatScore(p, state)
                            p.template.type != CardType.LANDMARK &&
                                !isHostileSpellImmune(state, p) &&
                                !isUnitAlreadyDyingOnStack(p, state) &&
                                (isPlayerThreateningLethal || pThreat >= spell.cost * 1.2)
                        },
                        state
                    )
                    val pair = killableEnemies.firstNotNullOfOrNull { p ->
                        orderedAllies.firstOrNull { e ->
                            e.strikePower >= p.health && e.health > p.strikePower
                        }?.let { e -> e to p }
                    }
                    if (pair != null) {
                        chosenTargetId = "${pair.first.instanceId}|${pair.second.instanceId}"
                        true
                    } else false
                }
                CardEffectType.RIPOSTE_BUFF -> {
                    val target = (threatenedChamp ?: if (!aiHasChampOnBoard) {
                        threatenedHighValueUnit ?: findThreatenedAiUnit(state, maxOf(3.5, spell.cost * 1.1))
                    } else null)?.takeIf {
                        it.template.type != CardType.LANDMARK &&
                            !it.hasBarrier &&
                            doesBarrierSaveAiUnit(it, state)
                    }
                    if (target != null) {
                        chosenTargetId = target.instanceId
                        true
                    } else false
                }
                CardEffectType.GIVE_ALLY_ROUND_STATS -> {
                    val target = (threatenedChamp ?: if (!aiHasChampOnBoard) {
                        threatenedHighValueUnit ?: findThreatenedAiUnit(state, maxOf(3.0, spell.cost * 1.1))
                    } else null)?.takeIf { it.template.type != CardType.LANDMARK }
                    if (target != null) {
                        chosenTargetId = target.instanceId
                        true
                    } else false
                }
                CardEffectType.DENY_SPELL_OR_SKILL -> {
                    val targetEntry = state.spellStack.reversed().firstOrNull { entry ->
                        entry.sourceIsPlayer &&
                            CombatEngine.isDeniableStackEntry(state, entry) &&
                            (isPlayerThreateningLethal || threatenedChamp != null || threatenedHighValueUnit != null || entry.card.cost >= 3)
                    }
                    if (targetEntry != null) {
                        chosenTargetId = targetEntry.id
                        true
                    } else false
                }
                CardEffectType.RANGERS_RESOLVE_BUFF -> {
                    val nonLandmarks = state.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                    nonLandmarks.any { !it.keywords.contains(Keyword.TOUGH) } &&
                        (threatenedChamp != null || (!aiHasChampOnBoard && (threatenedHighValueUnit != null || isInCombat || nonLandmarks.size >= 2)))
                }
                CardEffectType.ENTOMB_UNIT,
                CardEffectType.VENGEANCE_KILL -> {
                    val target = pickTopPriorityPlayerTarget(
                        (playerAttackers + state.playerBoard)
                            .distinctBy { it.instanceId }
                            .filter {
                                it.template.type != CardType.LANDMARK &&
                                    !isBaronNashorCardId(it.template.id) &&
                                    !isHostileSpellImmune(state, it) &&
                                    !isUnitAlreadyDyingOnStack(it, state) &&
                                    (isPlayerThreateningLethal || threatenedChamp != null || CombatSimulator.threatScore(it, state) >= spell.cost * 1.2)
                            },
                        state
                    )
                    if (target != null) {
                        chosenTargetId = target.instanceId
                        true
                    } else false
                }
                CardEffectType.ICE_SHARD_DAMAGE -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val safeForOwnNexus = state.enemyNexusHp > effDmg || state.playerNexusHp <= effDmg
                    val killsAttacker = playerAttackers.any {
                        it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) && it.health <= effDmg && !isUnitAlreadyDyingOnStack(it, state)
                    }
                    safeForOwnNexus && (state.playerNexusHp <= effDmg || killsAttacker)
                }
                else -> false
            }
        }

        if (reactiveSpell != null) {
            return castEnemySpell(state, reactiveSpell, logs, targetUnitId = chosenTargetId)
        }

        // Bỏ qua đúng lúc -> giải quyết Stack LIFO
        logs.add("Địch bỏ qua — đang thực thi hàng chờ phép.")
        return CombatEngine.resolveSpellStack(state.copy(combatLog = logs.takeLast(16)))
    }

    private fun findThreatenedAiUnit(
        state: CombatState,
        minThreatScore: Double = DEFENSIVE_TRICK_THREAT_THRESHOLD
    ): UnitOnBoard? {
        val candidateUnits = state.enemyBoard
            .filter { CombatSimulator.threatScore(it, state) >= minThreatScore }
            .sortedWith(
                compareByDescending<UnitOnBoard> { if (it.template.isChampion) 1 else 0 }
                    .thenByDescending { CombatSimulator.threatScore(it, state) }
            )
        if (candidateUnits.isEmpty()) return null

        // Kiểm tra chết do spellStack
        for (unit in candidateUnits) {
            val simNoCombat = CombatSimulator.simulatePair(
                attacker = unit,
                blocker = null,
                pendingStack = state.spellStack,
                state = state
            )
            if (simNoCombat.attackerDiedOnStack) return unit
        }

        // Kiểm tra chết trong cặp giao tranh đang chờ
        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
            for ((atkId, blkId) in state.blockPairings) {
                val playerAtk = state.playerBoard.find { it.instanceId == atkId }
                val aiBlk = candidateUnits.find { it.instanceId == blkId }
                if (playerAtk != null && aiBlk != null) {
                    if (CombatSimulator.simulatePair(playerAtk, aiBlk, state.spellStack, state).blockerDies) {
                        return aiBlk
                    }
                }
            }
        }
        return null
    }

    // Case B: Pha Hành động tự do (IDLE_ACTION / MAIN_ACTION_PHASE)
    private fun handleMainActionPhase(state: CombatState, logs: MutableList<String>): CombatState {
        // Bước 1 – Kiểm tra Đòn Kết Liễu (Lethal Open Attack)
        if (state.enemyHasAttackToken) {
            val allAttackers = state.enemyBoard.filter { it.canAttack }.take(6)
            if (allAttackers.isNotEmpty()) {
                val optimalDmg = CombatSimulator.simulateOptimalDefenseTotalDamage(
                    attackers = allAttackers,
                    defenders = state.playerBoard,
                    pendingStack = state.spellStack,
                    state = state
                )
                if (optimalDmg >= state.playerNexusHp) {
                    logs.add("AI phát hiện đòn kết liễu ($optimalDmg sát thương) — Tấn công phủ đầu ngay!")
                    return launchEnemyAttack(state, allAttackers.map { it.instanceId }, logs)
                }
            }
        }

        // Bước 2 – Nếu người chơi vừa Skip 1 lần (consecutivePasses >= 1) khi bot giữ Kiếm Tấn Công -> phát động tấn công ngay
        if (state.enemyHasAttackToken && state.consecutivePasses >= 1) {
            val eligibleAttackers = state.enemyBoard.filter { it.canAttack }
            if (eligibleAttackers.isNotEmpty()) {
                val chosenAttackers = selectProfitableAttackers(eligibleAttackers, state)
                if (chosenAttackers.isNotEmpty()) {
                    logs.add("Người chơi đã bỏ lượt — AI phát động tấn công!")
                    return launchEnemyAttack(state, chosenAttackers.map { it.instanceId }, logs)
                }
            }
        }

        // Bước 3 – Phát triển Bàn đấu (tiêu dùng mana ra quân / Tướng / Địa danh trước khi công)
        val hasEnemySigil = state.enemyBoard.any { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }
        if (state.enemyBoard.size < 6 || hasEnemySigil) {
            val enemyRegularAvail = state.enemyMana.coerceIn(0, 10)
            val playableUnits = state.enemyHand.filter {
                val effCost = state.enemyEffectivePlayCost(it)
                (it.type == CardType.UNIT || it.type == CardType.CHAMPION || it.type == CardType.LANDMARK) &&
                    effCost <= enemyRegularAvail &&
                    CombatEngine.canPlayCard(state, it, isPlayer = false, effectiveCost = effCost) &&
                    (!it.requiresAllySacrificeOnPlay || pickExpendableAiSacrifice(state) != null)
            }
            val bestUnit = playableUnits.maxByOrNull { card ->
                CombatSimulator.playValue(card, state)
            }
            if (bestUnit != null && CombatSimulator.playValue(bestUnit, state) > 0.0) {
                val sacId = if (bestUnit.requiresAllySacrificeOnPlay) pickExpendableAiSacrifice(state)?.instanceId else null
                val spendCost = state.enemyEffectivePlayCost(bestUnit)
                val summoned = CombatEngine.summonEnemyUnitFromPool(
                    state = state.copy(enemyCardsPlayedThisRound = state.enemyCardsPlayedThisRound + 1),
                    chosen = bestUnit,
                    spendMana = spendCost,
                    logs = logs,
                    sacrificeTargetId = sacId,
                    removeFromHand = true
                )
                return CombatEngine.checkGameOver(
                    summoned.copy(
                        consecutivePasses = 0,
                        priorityHolder = if (summoned.spellStack.isNotEmpty()) summoned.priorityHolder else PriorityHolder.PLAYER,
                        combatLog = logs.takeLast(16)
                    )
                )
            }
        }

        // Bước 4 – Sử dụng Phép Chậm / Phép chủ động (giữ phép bảo kê cho Tướng)
        val totalMana = state.enemyMana.coerceIn(0, 10) + state.enemySpellMana.coerceIn(0, 3)
        val proactiveChoice = pickProactiveSpell(state, totalMana)
        if (proactiveChoice != null) {
            return castEnemySpell(state, proactiveChoice.first, logs, targetUnitId = proactiveChoice.second)
        }

        // Bước 5 – Đã dùng hết mana khả dụng -> Tuyên bố Tấn công nếu đang giữ Kiếm Tấn Công
        if (state.enemyHasAttackToken) {
            val eligibleAttackers = state.enemyBoard.filter { it.canAttack }
            if (eligibleAttackers.isNotEmpty()) {
                val chosenAttackers = selectProfitableAttackers(eligibleAttackers, state)
                if (chosenAttackers.isNotEmpty()) {
                    return launchEnemyAttack(state, chosenAttackers.map { it.instanceId }, logs)
                }
            }
        }

        // Không còn hành động có lợi -> Pass Priority
        val nextPasses = state.consecutivePasses + 1
        if (nextPasses >= 2) {
            logs.add("Địch bỏ qua. Kết thúc Vòng ${state.round}.")
            return CombatEngine.advanceToNextRound(state, logs)
        }
        logs.add("Địch đã chuyển lượt.")
        return state.copy(
            consecutivePasses = nextPasses,
            priorityHolder = PriorityHolder.PLAYER,
            combatLog = logs.takeLast(16)
        )
    }

    private fun selectProfitableAttackers(
        eligibleAttackers: List<UnitOnBoard>,
        state: CombatState
    ): List<UnitOnBoard> {
        val viegoAggro = isViegoNexusAggro(state)
        val potentialAllDmg = CombatSimulator.simulateOptimalDefenseTotalDamage(
            attackers = eligibleAttackers.take(6),
            defenders = state.playerBoard,
            pendingStack = state.spellStack,
            state = state
        )
        val forcesMajorPressure = if (viegoAggro) {
            potentialAllDmg >= 2 || potentialAllDmg >= (state.playerNexusHp * 0.15)
        } else {
            potentialAllDmg >= 4 || potentialAllDmg >= (state.playerNexusHp * 0.25)
        }

        return eligibleAttackers.filter { atk ->
            // Tướng chỉ tấn công khi an toàn hoặc kích hoạt thăng cấp an toàn / kết liễu
            if (atk.template.isChampion) {
                return@filter isChampionSafeToAttack(atk, state)
            }

            val atkScore = CombatSimulator.threatScore(atk, state)
            val eligibleBlockers = state.playerBoard.filter { it.canBlockAttacker(atk) }
            if (eligibleBlockers.isEmpty()) {
                return@filter atk.strikePower > 0 || atk.impactStacks > 0
            }

            // Nếu có Thách Đấu, ưu tiên kéo mục tiêu ATK cao nhất mà lính thường hạ được
            if (!atk.isSilenced && atk.keywords.contains(Keyword.CHALLENGER)) {
                val challengeTargets = state.playerBoard.filter { it.canBeChallenged }
                val simAtk = if (CombatEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) == "FIORA_SHOWDOWN") {
                    atk.copy(
                        power = atk.power + 2,
                        health = atk.health + 2,
                        maxHealth = atk.maxHealth + 2,
                        keywords = atk.keywords + Keyword.TOUGH
                    )
                } else atk
                val goodPull = challengeTargets.any { target ->
                    val sim = CombatSimulator.simulatePair(simAtk, target, state.spellStack, state)
                    !sim.attackerDies || (sim.blockerDies && (target.effectivePower >= atk.effectivePower || CombatSimulator.threatScore(target, state) >= atkScore))
                }
                if (goodPull) return@filter true
            }

            // 1. Sống sót sau mọi phương án chặn của đối phương
            val worstSim = eligibleBlockers
                .map { blk -> blk to CombatSimulator.simulatePair(atk, blk, state.spellStack, state) }
                .minByOrNull { (_, sim) -> sim.damageToDefenderNexus - if (sim.blockerDies) 10 else 0 }

            val survivesAllBlocks = eligibleBlockers.all { blk ->
                !CombatSimulator.simulatePair(atk, blk, state.spellStack, state).attackerDies
            }
            if (survivesAllBlocks) return@filter true

            // 2. Đổi mạng có lợi (giết quân địch ATK cao hoặc ThreatScore cao hơn giá trị của chính mình)
            val favorableTrade = worstSim != null &&
                worstSim.second.blockerDies &&
                (worstSim.first.effectivePower >= atk.effectivePower || CombatSimulator.threatScore(worstSim.first, state) >= atkScore)
            if (favorableTrade) return@filter true

            if (atk.keywords.contains(Keyword.EPHEMERAL) && atk.effectivePower > 0) return@filter true

            // 2.5. Viego Aggro: đẩy lính thường gây sát thương Nhà Chính
            if (viegoAggro) {
                if (worstSim != null && worstSim.second.damageToDefenderNexus > 0) {
                    return@filter true
                }
                if (forcesMajorPressure && atk.effectivePower >= 2) {
                    return@filter true
                }
            }

            // 3. Ép đối phương mất lượng lớn máu Nhà Chính bằng lính thường
            forcesMajorPressure && (atk.effectivePower >= 3 || atk.keywords.contains(Keyword.OVERWHELM))
        }.take(6)
    }

    private fun launchEnemyAttack(
        state: CombatState,
        chosenIds: List<String>,
        logs: MutableList<String>
    ): CombatState {
        var s = state

        // 1. AI Lurk
        val topEnemyCard = s.enemyDrawPile.firstOrNull() ?: s.enemyDrawPool.firstOrNull()
        val topEnemyIsLurk = topEnemyCard?.keywords?.contains(Keyword.LURK) == true
        if (!s.enemyLurkTriggeredThisRound && chosenIds.isNotEmpty() && topEnemyIsLurk) {
            val rekSaiBonus = if (topEnemyCard?.id == "card_reksai") 1 else 0
            s = CombatResolutionEngine.grantLurkEverywhereBuff(
                s.copy(enemyLurkTriggeredThisRound = true),
                forPlayer = false,
                amount = 1 + rekSaiBonus
            )
            logs.add("Rình Rập của địch kích hoạt! Kẻ Rình Rập nhận +${1 + rekSaiBonus}|+0.")
        }

        val chosenSet = chosenIds.toSet()
        if (s.enemyBoard.any { it.instanceId in chosenSet && it.disguisedAs != null }) {
            s = s.copy(enemyBoard = s.enemyBoard.map {
                if (it.instanceId in chosenSet && it.disguisedAs != null) it.copy(disguisedAs = null) else it
            })
        }

        // 2. Hallowed leftmost attacker buff
        s = CombatResolutionEngine.applyHallowedAttackBuff(s, chosenIds, playerIsAttacking = false, logs = logs)

        // 3. Support left-to-right
        s = CombatEngine.applyAttackSupportBuffs(s, chosenIds, playerIsAttacking = false, logs = logs)

        if (CombatEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "READY_RANKS") {
            s = s.copy(enemyBoard = s.enemyBoard.map {
                if (chosenIds.contains(it.instanceId)) it.copy(power = it.power + 1) else it
            })
            logs.add("Sẵn Sàng Đội Hình ban cho quân tấn công của địch +1|+0!")
        }

        val orderedChosenIds = chosenIds.toMutableList()
        chosenIds.forEach { atkId ->
            val atk = s.enemyBoard.find { it.instanceId == atkId }
            if (atk != null && !atk.isSilenced && atk.equippedGear?.id == "card_imp_fishing_rod") {
                s = s.copy(enemySpellMana = minOf(3, s.enemySpellMana + 1))
                logs.add("${atk.equippedGear.name} của địch hồi 1 năng lượng bài phép khi tấn công!")
            }
            if (atk != null && !atk.isSilenced && atk.template.id == "card_reksai") {
                s = CombatResolutionEngine.grantLurkEverywhereBuff(s, forPlayer = false, amount = 1)
                logs.add("Rek'Sai của địch Tấn Công: Kẻ Rình Rập của địch nhận +1|+0!")
            }
            if (atk != null && !atk.isSilenced && atk.template.id == "card_xerxareth") {
                s = CombatResolutionEngine.applyXerxarethAttackTrigger(s, atk.instanceId, isPlayer = false, logs = logs)
            }
            if (atk != null && !atk.isSilenced && atk.template.id == "card_than_ve_diet_vong") {
                s = CombatResolutionEngine.triggerWatcherObliterateDeck(s, attackerIsPlayer = false, logs = logs)
            }
            if (atk != null && !atk.isSilenced && atk.template.id == "card_zed") {
                val (afterShadow, nextOrder) = CombatResolutionEngine.summonZedLivingShadowOnAttack(
                    state = s,
                    zedId = atk.instanceId,
                    currentAttackerIds = orderedChosenIds,
                    playerIsAttacking = false,
                    logs = logs,
                    rng = CombatEngine.resolveRng(s, kotlin.random.Random.Default)
                )
                s = afterShadow
                orderedChosenIds.clear()
                orderedChosenIds.addAll(nextOrder)
            }
            if (atk != null && !atk.isSilenced && atk.template.id == "card_cithria_can_truong") {
                val atkSet = orderedChosenIds.toSet()
                val nextPow = s.roundTempPowerBuffs.toMutableMap()
                val nextHp = s.roundTempHealthBuffs.toMutableMap()
                val nextKws = s.roundTempKeywords.toMutableMap()
                s = s.copy(
                    enemyBoard = s.enemyBoard.map { u ->
                        if (u.instanceId != atk.instanceId && u.instanceId in atkSet && u.template.type != CardType.LANDMARK) {
                            nextPow[u.instanceId] = (nextPow[u.instanceId] ?: 0) + 1
                            nextHp[u.instanceId] = (nextHp[u.instanceId] ?: 0) + 1
                            if (!u.keywords.contains(Keyword.FEARSOME)) {
                                nextKws[u.instanceId] = (nextKws[u.instanceId] ?: emptySet()) + Keyword.FEARSOME
                            }
                            u.copy(
                                power = u.power + 1,
                                health = u.health + 1,
                                maxHealth = u.maxHealth + 1,
                                keywords = u.keywords + Keyword.FEARSOME
                            )
                        } else u
                    },
                    roundTempPowerBuffs = nextPow,
                    roundTempHealthBuffs = nextHp,
                    roundTempKeywords = nextKws
                )
                logs.add("Cithria Can Trường của địch trao +1|+1 và Đáng Sợ cho các đồng minh đang tấn công khác!")
            }
        }
        s = CombatResolutionEngine.checkRekSaiAttackLevelUp(s, orderedChosenIds, playerIsAttacking = false, logs = logs)

        // 4. Phân bổ mục tiêu Thách Đấu (Challenger) & Dễ Bị Tổn Thương (Vulnerable): ưu tiên ATK cao nhất -> HP cao nhất
        val aiChallenges = mutableMapOf<String, String>()
        val availablePlayerTargets = s.playerBoard
            .filter { it.canBeChallenged }
            .toMutableList()

        val isFioraShowdown = CombatEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "FIORA_SHOWDOWN"
        val challengeOrderIds = chosenIds.sortedBy { id ->
            val u = s.enemyBoard.find { it.instanceId == id }
            if (u?.template?.id == "card_fiora") 0 else 1
        }
        for (atkId in challengeOrderIds) {
            val atk = s.enemyBoard.find { it.instanceId == atkId } ?: continue
            val atkScore = CombatSimulator.threatScore(atk, s)
            val isChallenger = !atk.isSilenced && atk.keywords.contains(Keyword.CHALLENGER)
            val simAtk = if (isChallenger && isFioraShowdown) {
                atk.copy(
                    power = atk.power + 2,
                    health = atk.health + 2,
                    maxHealth = atk.maxHealth + 2,
                    keywords = atk.keywords + Keyword.TOUGH
                )
            } else atk
            val target = if (isChallenger) {
                if (atk.template.id == "card_fiora") {
                    pickFioraChallengeTarget(atk, simAtk, availablePlayerTargets, s)
                } else {
                    val survivingKillable = availablePlayerTargets.filter { p ->
                        val sim = CombatSimulator.simulatePair(simAtk, p, s.spellStack, s)
                        sim.blockerDies && !sim.attackerDies
                    }
                    val tradingKillable = if (!atk.template.isChampion) {
                        availablePlayerTargets.filter { p ->
                            val sim = CombatSimulator.simulatePair(simAtk, p, s.spellStack, s)
                            sim.blockerDies && (p.effectivePower >= atk.effectivePower || p.template.isChampion || CombatSimulator.threatScore(p, s) >= atkScore)
                        }
                    } else emptyList()

                    val survivingNonKillable = availablePlayerTargets.filter { p ->
                        !CombatSimulator.simulatePair(simAtk, p, s.spellStack, s).attackerDies
                    }

                    pickTopPriorityPlayerTarget(survivingKillable, s)
                        ?: pickTopPriorityPlayerTarget(tradingKillable, s)
                        ?: pickTopPriorityPlayerTarget(survivingNonKillable, s)
                }
            } else {
                val vulnerableKillable = availablePlayerTargets.filter { p ->
                    (p.keywords.contains(Keyword.VULNERABLE) || p.keywords.contains(Keyword.AGITATED)) &&
                        CombatSimulator.simulatePair(atk, p, s.spellStack, s).let { sim ->
                            sim.blockerDies && (!atk.template.isChampion || !sim.attackerDies)
                        }
                }
                pickTopPriorityPlayerTarget(vulnerableKillable, s)
            }

            if (target != null) {
                aiChallenges[atkId] = target.instanceId
                availablePlayerTargets.remove(target)
                logs.add("${atk.template.name} kéo ${target.template.name} vào chặn!")
                if (atk.template.id == "card_lanh_chua_dang_kinh" && !atk.isSilenced && !atk.firstChallengeUsed) {
                    s = s.copy(
                        enemyBoard = s.enemyBoard.map { u ->
                            if (u.instanceId == atkId) u.copy(firstChallengeUsed = true, hasBarrier = true) else u
                        }
                    )
                    logs.add("Lãnh Chúa Đáng Kính của địch nhận Lá Chắn trong vòng này!")
                }
            }
            if (isChallenger && isFioraShowdown) {
                s = CombatEngine.grantEnemyChallengerShowdownBuff(s, atkId, logs)
            }
        }

        // Hồi sinh Cá Mập Chiến Xa của địch nếu có quân Cảm Tử tấn công
        var effectiveChosenIds = orderedChosenIds.toList()
        if (s.enemyDeadSharkChariots > 0 &&
            orderedChosenIds.any { id ->
                val u = s.enemyBoard.find { it.instanceId == id }
                u != null && !u.isSilenced && u.keywords.contains(Keyword.EPHEMERAL)
            } &&
            s.enemyBoard.size < 6
        ) {
            val reviveCount = minOf(s.enemyDeadSharkChariots, 6 - s.enemyBoard.size)
            val sharkTmpl = CardCatalog.getCard("card_shark_chariot")
            val revivedIds = mutableListOf<String>()
            repeat(reviveCount) {
                val beforeIds = s.enemyBoard.map { it.instanceId }.toSet()
                s = CombatEngine.summonEnemyUnitFromPool(s, sharkTmpl, spendMana = 0, logs = logs)
                val addedId = s.enemyBoard.firstOrNull { it.instanceId !in beforeIds }?.instanceId
                if (addedId != null) {
                    revivedIds += addedId
                }
            }
            if (revivedIds.isNotEmpty()) {
                s = s.copy(enemyDeadSharkChariots = maxOf(0, s.enemyDeadSharkChariots - revivedIds.size))
                effectiveChosenIds = (orderedChosenIds + revivedIds).distinct().take(6)
                logs.add("Cá Mập Chiến Xa (${revivedIds.size}) của địch hồi sinh từ nghĩa địa tham gia tấn công!")
            }
        }

        // Kích hoạt Sức Mạnh Chòm Sao (vd: Anivia 6★ Tường Băng) SAU pow tấn công/Thách Đấu của bot
        // để đảm bảo khi xác nhận thủ, kẻ địch mạnh nhất (như Fiora) bị Đóng Băng về 0 sát thương.
        s = CombatEngine.applyEnemyAttackConstellationPowers(s, effectiveChosenIds, logs)

        logs.add("Địch tấn công với ${effectiveChosenIds.size} quân! Hãy chọn quân chặn.")
        var attackState = s.copy(
            enemyHasAttackToken = false,
            playerInitiatedCombat = false,
            blockCommitted = false,
            playerCastSpellInBlock = false,
            enemyCastBurstInBlock = false,
            playerFastSpellUsedInCombat = false,
            enemyFastSpellUsedInCombat = false,
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            consecutivePasses = 0,
            attackingUnitIds = effectiveChosenIds,
            blockPairings = aiChallenges,
            confirmedBlockedAttackerIds = aiChallenges.keys.toSet(),
            challengedPairings = emptyMap(),
            lockedBlockAttackerIds = aiChallenges.keys.toSet(),
            selectedAttackerForChallenger = null,
            selectedEnemyAttackerForBlock = null,
            combatLog = logs.takeLast(16)
        )
        val attackFastSpell = pickReactiveCombatSpell(attackState, playerIsAttacking = false, fastOnly = true)
        return if (attackFastSpell != null) {
            castEnemySpell(attackState, attackFastSpell.first, logs, targetUnitId = attackFastSpell.second)
        } else {
            attackState.copy(priorityHolder = PriorityHolder.PLAYER)
        }
    }

    // Case C: Pha Phòng thủ (DECLARING_BLOCK) - Giữ tối đa máu Nhà Chính bằng lính thường; Tướng chỉ đỡ khi sắp thua
    private fun handleBlockDeclaration(state: CombatState, logs: MutableList<String>): CombatState {
        val attackers = state.attackingUnitIds.mapNotNull { id ->
            state.playerBoard.find { it.instanceId == id }
        }
        val pairings = state.blockPairings.toMutableMap()
        val lockedBlockerIds = pairings.values.toSet()
        val availableNonChampBlockers = state.enemyBoard
            .filter { it.canBlock && !it.template.isChampion && !lockedBlockerIds.contains(it.instanceId) }
            .toMutableList()
        val availableChampBlockers = state.enemyBoard
            .filter { it.canBlock && it.template.isChampion && !lockedBlockerIds.contains(it.instanceId) }
            .toMutableList()

        val leveledAsheActive = state.playerBoard.any { it.template.id == "card_ashe" && it.isLeveledUp }
        val rageOfFreljordActive = state.playerBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }

        fun isLegalBlocker(blk: UnitOnBoard, atk: UnitOnBoard): Boolean =
            blk.canBlockAttacker(atk) &&
                (!leveledAsheActive || blk.effectivePower > 0) &&
                (!rageOfFreljordActive || blk.effectivePower > 3)

        fun legalNonChampBlockersFor(atk: UnitOnBoard): List<UnitOnBoard> =
            availableNonChampBlockers.filter { isLegalBlocker(it, atk) }

        fun legalChampBlockersFor(atk: UnitOnBoard): List<UnitOnBoard> =
            availableChampBlockers.filter { isLegalBlocker(it, atk) }

        val unblockedAttackers = attackers.filter { !pairings.containsKey(it.instanceId) }.toMutableList()

        fun wouldFeedFiora(atk: UnitOnBoard, sim: PairSimulationResult): Boolean =
            atk.template.id == "card_fiora" && !atk.isSilenced && sim.blockerDies && !sim.attackerDies

        // Tầng 1 (Favorable Trade - Chỉ dùng Lính Thường): blocker sống sót và tiêu diệt được kẻ tấn công
        val tier1Candidates = mutableListOf<Triple<UnitOnBoard, UnitOnBoard, Double>>()
        for (atk in unblockedAttackers) {
            val atkScore = CombatSimulator.threatScore(atk, state)
            for (blk in legalNonChampBlockersFor(atk)) {
                val sim = CombatSimulator.simulatePair(atk, blk, state.spellStack, state)
                if (!sim.blockerDiedOnStack && !sim.blockerDies && sim.attackerDies) {
                    val blkScore = CombatSimulator.threatScore(blk, state)
                    tier1Candidates += Triple(atk, blk, atkScore * 100.0 - blkScore)
                }
            }
        }
        for ((atk, blk, _) in tier1Candidates.sortedByDescending { it.third }) {
            if (!pairings.containsKey(atk.instanceId) && availableNonChampBlockers.contains(blk)) {
                pairings[atk.instanceId] = blk.instanceId
                availableNonChampBlockers.remove(blk)
                unblockedAttackers.remove(atk)
            }
        }

        // Tầng 2 (Value Trade - Chỉ dùng Lính Thường): lính thường có giá trị thấp hơn (hoặc Phù Du) đổi mạng tiêu diệt kẻ công
        val tier2Candidates = mutableListOf<Triple<UnitOnBoard, UnitOnBoard, Double>>()
        for (atk in unblockedAttackers) {
            val atkScore = CombatSimulator.threatScore(atk, state)
            for (blk in legalNonChampBlockersFor(atk)) {
                val sim = CombatSimulator.simulatePair(atk, blk, state.spellStack, state)
                if (wouldFeedFiora(atk, sim)) continue
                val isEphemeralBlk = !blk.isSilenced && blk.keywords.contains(Keyword.EPHEMERAL)
                val effectiveBlkCost = if (isEphemeralBlk) 0.5 else CombatSimulator.threatScore(blk, state)
                if (!sim.blockerDiedOnStack && sim.attackerDies && atkScore > effectiveBlkCost) {
                    tier2Candidates += Triple(atk, blk, (atkScore - effectiveBlkCost) * 100.0 - effectiveBlkCost)
                }
            }
        }
        for ((atk, blk, _) in tier2Candidates.sortedByDescending { it.third }) {
            if (!pairings.containsKey(atk.instanceId) && availableNonChampBlockers.contains(blk)) {
                pairings[atk.instanceId] = blk.instanceId
                availableNonChampBlockers.remove(blk)
                unblockedAttackers.remove(atk)
            }
        }

        var currentIncoming = CombatSimulator.estimateIncomingNexusDamage(
            attackers = attackers,
            blockPairings = pairings,
            defenderBoard = state.enemyBoard,
            pendingStack = state.spellStack,
            attackerIsPlayer = true,
            state = state
        )

        // Tầng 2.5: Ưu tiên dùng lính Phù Du chặn đòn sát thương lớn nhất còn lại
        val ephemeralBlockers = availableNonChampBlockers.filter {
            !it.isSilenced && it.keywords.contains(Keyword.EPHEMERAL)
        }
        if (ephemeralBlockers.isNotEmpty() && unblockedAttackers.isNotEmpty()) {
            val rankedForEphemeral = unblockedAttackers.sortedByDescending {
                CombatSimulator.simulatePair(it, null, state.spellStack, state).damageToDefenderNexus
            }
            for (atk in rankedForEphemeral) {
                if (pairings.containsKey(atk.instanceId)) continue
                val unblockedDmg = CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus
                if (unblockedDmg <= 0) continue
                val bestEph = legalNonChampBlockersFor(atk)
                    .filter { !it.isSilenced && it.keywords.contains(Keyword.EPHEMERAL) }
                    .firstOrNull { blk ->
                        val sim = CombatSimulator.simulatePair(atk, blk, state.spellStack, state)
                        !wouldFeedFiora(atk, sim) && (unblockedDmg - sim.damageToDefenderNexus >= 1 || sim.attackerDies)
                    }
                if (bestEph != null) {
                    val sim = CombatSimulator.simulatePair(atk, bestEph, state.spellStack, state)
                    pairings[atk.instanceId] = bestEph.instanceId
                    availableNonChampBlockers.remove(bestEph)
                    unblockedAttackers.remove(atk)
                    currentIncoming = maxOf(0, currentIncoming - (unblockedDmg - sim.damageToDefenderNexus))
                }
            }
        }

        // Tầng 3 (Bảo vệ máu Nhà Chính tối đa bằng Lính Thường):
        // Dùng toàn bộ lính thường còn lại chắn mọi đòn có thể (ưu tiên chặn kẻ không Áp Đảo trước để triệt tiêu 100% sát thương)
        val sortedForNexusSave = unblockedAttackers.sortedWith(
            compareBy<UnitOnBoard> { if (!it.isSilenced && it.keywords.contains(Keyword.OVERWHELM)) 1 else 0 }
                .thenByDescending { CombatSimulator.simulatePair(it, null, state.spellStack, state).damageToDefenderNexus }
                .thenByDescending { if (!it.isSilenced && it.keywords.contains(Keyword.LIFESTEAL)) 1 else 0 }
        )
        for (atk in sortedForNexusSave) {
            if (pairings.containsKey(atk.instanceId)) continue
            val unblockedDmg = CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus
            val hasLifesteal = !atk.isSilenced && atk.keywords.contains(Keyword.LIFESTEAL) && state.playerNexusHp < state.playerMaxHp
            if (unblockedDmg <= 0 && !hasLifesteal) continue

            val chosenFollower = legalNonChampBlockersFor(atk)
                .filter { blk ->
                    val sim = CombatSimulator.simulatePair(atk, blk, state.spellStack, state)
                    val avoidsInstantFioraLose = !wouldFeedFiora(atk, sim) ||
                        (currentIncoming >= state.enemyNexusHp && atk.killCount < 3)
                    val preventsDamageOrKills = (unblockedDmg - sim.damageToDefenderNexus > 0) || sim.attackerDies
                    avoidsInstantFioraLose && preventsDamageOrKills && (!sim.blockerDiedOnStack || currentIncoming >= state.enemyNexusHp)
                }
                .minWithOrNull(
                    compareBy<UnitOnBoard> { blk -> CombatSimulator.simulatePair(atk, blk, state.spellStack, state).damageToDefenderNexus }
                        .thenBy { blk -> if (CombatSimulator.simulatePair(atk, blk, state.spellStack, state).blockerDies) 1 else 0 }
                        .thenBy { blk -> CombatSimulator.threatScore(blk, state) }
                )

            if (chosenFollower != null) {
                val sim = CombatSimulator.simulatePair(atk, chosenFollower, state.spellStack, state)
                pairings[atk.instanceId] = chosenFollower.instanceId
                availableNonChampBlockers.remove(chosenFollower)
                unblockedAttackers.remove(atk)
                currentIncoming = maxOf(0, currentIncoming - (unblockedDmg - sim.damageToDefenderNexus))
            }
        }

        // Tầng 4 (Bảo vệ Tướng tuyệt đối): CHỈ dùng Tướng đỡ khi sát thương lọt qua khiến Nhà Chính Bot chắc chắn thua
        currentIncoming = CombatSimulator.estimateIncomingNexusDamage(
            attackers = attackers,
            blockPairings = pairings,
            defenderBoard = state.enemyBoard,
            pendingStack = state.spellStack,
            attackerIsPlayer = true,
            state = state
        )
        while (currentIncoming >= state.enemyNexusHp && unblockedAttackers.isNotEmpty() && availableChampBlockers.isNotEmpty()) {
            val emergencyOptions = mutableListOf<Triple<UnitOnBoard, UnitOnBoard, PairSimulationResult>>()
            for (atk in unblockedAttackers) {
                val unblockedDmg = CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus
                if (unblockedDmg <= 0) continue
                for (champ in legalChampBlockersFor(atk)) {
                    val sim = CombatSimulator.simulatePair(atk, champ, state.spellStack, state)
                    val reduction = unblockedDmg - sim.damageToDefenderNexus
                    val feedsInstantFioraWin = wouldFeedFiora(atk, sim) && atk.killCount >= 3
                    if (reduction > 0 && !feedsInstantFioraWin) {
                        emergencyOptions += Triple(atk, champ, sim)
                    }
                }
            }
            val bestEmergency = emergencyOptions.maxWithOrNull(
                compareBy<Triple<UnitOnBoard, UnitOnBoard, PairSimulationResult>> { (atk, _, sim) ->
                    val unblockedDmg = CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus
                    val reduction = unblockedDmg - sim.damageToDefenderNexus
                    if (currentIncoming - reduction < state.enemyNexusHp) 1 else 0
                }
                    .thenBy { (_, _, sim) -> if (!sim.blockerDies) 1 else 0 }
                    .thenBy { (atk, _, sim) ->
                        CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus - sim.damageToDefenderNexus
                    }
                    .thenByDescending { (_, champ, _) -> CombatSimulator.threatScore(champ, state) }
            ) ?: break

            val (atk, champ, sim) = bestEmergency
            val unblockedDmg = CombatSimulator.simulatePair(atk, null, state.spellStack, state).damageToDefenderNexus
            pairings[atk.instanceId] = champ.instanceId
            availableChampBlockers.remove(champ)
            unblockedAttackers.remove(atk)
            currentIncoming = maxOf(0, currentIncoming - (unblockedDmg - sim.damageToDefenderNexus))
        }

        val confirmedIds = pairings.keys.toSet()
        val blockedState = state.copy(
            blockPairings = pairings,
            confirmedBlockedAttackerIds = confirmedIds,
            blockCommitted = true,
            combatLog = logs.takeLast(16)
        )

        val reactiveSpell = pickReactiveCombatSpell(blockedState, playerIsAttacking = true)
        if (reactiveSpell != null) {
            logs.add("Địch đã gán ${pairings.size} quân chặn và dùng ${reactiveSpell.first.name}.")
            var afterSpell = castEnemySpell(blockedState, reactiveSpell.first, logs, targetUnitId = reactiveSpell.second)
            if (reactiveSpell.first.spellSpeed == SpellSpeed.BURST && !afterSpell.enemyFastSpellUsedInCombat) {
                val followUpFast = pickReactiveCombatSpell(afterSpell, playerIsAttacking = true, fastOnly = true)
                if (followUpFast != null) {
                    afterSpell = castEnemySpell(afterSpell, followUpFast.first, logs, targetUnitId = followUpFast.second)
                }
            }
            return afterSpell.copy(
                priorityHolder = PriorityHolder.PLAYER,
                blockCommitted = true,
                confirmedBlockedAttackerIds = confirmedIds,
                enemyCastBurstInBlock = false
            )
        }

        if (blockedState.spellStack.any { it.card.id == "skill_glacial_storm" }) {
            logs.add("Địch đã kéo ${pairings.size} quân chặn và không có hành động — Bão Băng Giá chuẩn bị áp dụng.")
            return blockedState.copy(
                priorityHolder = PriorityHolder.ENEMY,
                consecutivePasses = 0,
                combatLog = logs.takeLast(16)
            )
        }

        logs.add("Địch đã xác nhận ${pairings.size} quân chặn — đến lượt bạn phản hồi trước khi giao tranh.")
        return blockedState.copy(
            priorityHolder = PriorityHolder.PLAYER,
            consecutivePasses = 0,
            combatLog = logs.takeLast(16)
        )
    }

    private fun pickProactiveSpell(
        state: CombatState,
        totalMana: Int,
        preAttackBlockerClearOnly: Boolean = false
    ): Pair<CardTemplate, String?>? {
        val viegoAggro = isViegoNexusAggro(state)
        val aiHasChampOnBoard = hasAiChampionOnBoard(state)
        val candidateSpells = state.enemyHand.filter {
            it.type == CardType.SPELL &&
                it.cost <= totalMana &&
                CombatEngine.canPlayCard(state, it, isPlayer = false)
        }.sortedByDescending { spell ->
            when {
                viegoAggro && spell.effectType == CardEffectType.POSSESS_UNIT -> 100 + spell.cost
                viegoAggro && spell.effectType == CardEffectType.DEAL_DAMAGE_NEXUS -> 90 + spell.cost
                viegoAggro && spell.effectType == CardEffectType.SACRIFICE_DAMAGE -> 80 + spell.cost
                else -> spell.cost
            }
        }

        for (spell in candidateSpells) {
            // Giữ phép bảo kê cho Tướng: không xả bừa bãi ngoài giao tranh lên lính thường khi đang có Tướng
            if (aiHasChampOnBoard && isProtectiveSpellEffect(spell.effectType)) {
                val unsafeAttackingChamp = if (state.enemyHasAttackToken &&
                    (spell.effectType == CardEffectType.GIVE_BARRIER_AND_DRAW || spell.effectType == CardEffectType.RIPOSTE_BUFF)
                ) {
                    state.enemyBoard.firstOrNull { champ ->
                        champ.template.isChampion &&
                            !champ.isSilenced &&
                            champ.canAttack &&
                            !champ.hasBarrier &&
                            !isChampionSafeToAttack(champ, state) &&
                            isChampionSafeToAttack(champ.copy(hasBarrier = true), state)
                    }
                } else null
                if (unsafeAttackingChamp != null) {
                    return spell to unsafeAttackingChamp.instanceId
                }
                if (spell.effectType == CardEffectType.RALLY_AND_SHIELD && !state.enemyHasAttackToken) {
                    val champTarget = state.enemyBoard
                        .filter { it.template.isChampion && !it.hasBarrier }
                        .maxByOrNull { CombatSimulator.threatScore(it, state) }
                    if (champTarget != null) return spell to champTarget.instanceId
                }
                continue
            }

            when (spell.effectType) {
                CardEffectType.DEAL_DAMAGE_ANY,
                CardEffectType.FINAL_SPARK_DAMAGE,
                CardEffectType.DRAIN -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    if (state.playerNexusHp <= effDmg) return spell to "PLAYER_NEXUS"
                    val blockerTarget = pickTopPriorityPlayerTarget(
                        state.playerBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.hasBarrier && !it.hasSpellShield && it.health <= effDmg }
                            .filter {
                                if (viegoAggro && state.enemyHasAttackToken) {
                                    it.effectivePower >= 3 || CombatSimulator.threatScore(it, state) >= spell.cost
                                } else {
                                    CombatSimulator.threatScore(it, state) >= spell.cost * 1.2 || state.enemyHasAttackToken
                                }
                            },
                        state
                    )
                    if (blockerTarget != null) return spell to blockerTarget.instanceId
                    if ((viegoAggro && !preAttackBlockerClearOnly) ||
                        spell.effectType == CardEffectType.FINAL_SPARK_DAMAGE ||
                        (state.enemyHasAttackToken && state.playerBoard.isEmpty())
                    ) {
                        return spell to "PLAYER_NEXUS"
                    }
                }
                CardEffectType.DEAL_DAMAGE_UNIT_AND_NEXUS,
                CardEffectType.DEAL_DAMAGE_NEXUS -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    if (viegoAggro ||
                        state.playerNexusHp <= effDmg ||
                        state.playerBoard.any { it.template.type != CardType.LANDMARK && it.health <= effDmg }
                    ) {
                        return spell to null
                    }
                }
                CardEffectType.SACRIFICE_DAMAGE -> {
                    val sacrificeAlly = pickExpendableAiSacrifice(state)
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    if (sacrificeAlly != null) {
                        val bestEnemy = pickTopPriorityPlayerTarget(
                            state.playerBoard
                                .filter { it.template.type != CardType.LANDMARK && !it.hasSpellShield && it.health <= effDmg }
                                .filter {
                                    if (viegoAggro && state.enemyHasAttackToken) {
                                        it.effectivePower >= 3 || CombatSimulator.threatScore(it, state) >= CombatSimulator.threatScore(sacrificeAlly, state)
                                    } else {
                                        CombatSimulator.threatScore(it, state) > CombatSimulator.threatScore(sacrificeAlly, state)
                                    }
                                },
                            state
                        )
                        if (bestEnemy != null) return spell to "${sacrificeAlly.instanceId}|${bestEnemy.instanceId}"
                    }
                }
                CardEffectType.POSSESS_UNIT -> {
                    if (state.enemyBoard.size < 6) {
                        val minThreat = if (viegoAggro && state.enemyHasAttackToken) 3.0 else spell.cost * 1.2
                        val stealTarget = pickTopPriorityPlayerTarget(
                            state.playerBoard
                                .filter {
                                    it.template.type != CardType.LANDMARK &&
                                        !it.hasSpellShield &&
                                        !isBaronNashorCardId(it.template.id)
                                }
                                .filter {
                                    if (preAttackBlockerClearOnly) !it.isStunned && !it.isShackled && it.effectivePower >= 2
                                    else CombatSimulator.threatScore(it, state) >= minThreat
                                },
                            state
                        )
                        if (stealTarget != null) return spell to stealTarget.instanceId
                    }
                }
                CardEffectType.STUN_TARGET,
                CardEffectType.FROSTBITE_TARGET,
                CardEffectType.SUCCUMB_TO_THE_COLD -> {
                    val bestTarget = pickTopPriorityPlayerTarget(
                        state.playerBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.isStunned && (spell.effectType == CardEffectType.STUN_TARGET || !it.isFrostbitten) }
                            .filter { CombatSimulator.threatScore(it, state) >= spell.cost * 1.3 || state.enemyHasAttackToken },
                        state
                    )
                    if (bestTarget != null) return spell to bestTarget.instanceId
                }
                CardEffectType.FROSTBITE_TWO,
                CardEffectType.ANIVIA_CHAMPION_SPELL -> {
                    val eligible = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { it.template.type != CardType.LANDMARK && !it.isStunned && !it.isFrostbitten },
                        state
                    )
                    val bestPrimary = eligible.firstOrNull {
                        CombatSimulator.threatScore(it, state) >= spell.cost * 1.1 || state.enemyHasAttackToken
                    }
                    if (bestPrimary != null) {
                        val picked = eligible.take(2).joinToString("|") { it.instanceId }
                        return spell to picked
                    }
                }
                CardEffectType.GIVE_BARRIER_AND_DRAW,
                CardEffectType.RALLY_AND_SHIELD -> {
                    if (spell.effectType == CardEffectType.RALLY_AND_SHIELD && !state.enemyHasAttackToken) {
                        val bestAlly = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.hasBarrier }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (bestAlly != null) return spell to bestAlly.instanceId
                    } else if (state.enemyHasAttackToken) {
                        val bestAlly = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.hasBarrier }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (bestAlly != null) return spell to bestAlly.instanceId
                    }
                }
                CardEffectType.GIVE_ALLY_ROUND_STATS -> {
                    if (state.enemyHasAttackToken) {
                        val bestAlly = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (bestAlly != null) return spell to bestAlly.instanceId
                    }
                }
                CardEffectType.RALLY -> if (!state.enemyHasAttackToken && state.enemyBoard.any { it.template.type != CardType.LANDMARK }) return spell to null
                CardEffectType.FREE_ATTACK -> {
                    val bestAtk = state.enemyBoard
                        .filter {
                            it.template.type != CardType.LANDMARK &&
                                it.canAttack &&
                                (!it.template.isChampion || isChampionSafeToAttack(it, state))
                        }
                        .maxByOrNull { CombatSimulator.threatScore(it, state) }
                    if (bestAtk != null) return spell to bestAtk.instanceId
                }
                CardEffectType.SINGLE_COMBAT_STRIKE -> {
                    val nonChampAllies = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && !it.template.isChampion }
                    val safeChamps = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.template.isChampion }
                    val orderedAllies = nonChampAllies + safeChamps
                    val targets = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { p ->
                            p.template.type != CardType.LANDMARK &&
                                !p.hasSpellShield &&
                                CombatSimulator.threatScore(p, state) >= spell.cost * 1.2
                        },
                        state
                    )
                    val pair = targets.firstNotNullOfOrNull { p ->
                        orderedAllies.firstOrNull { e ->
                            e.strikePower >= p.health && e.health > p.strikePower
                        }?.let { e -> e to p }
                    }
                    if (pair != null) return spell to "${pair.first.instanceId}|${pair.second.instanceId}"
                }
                CardEffectType.PREDICT_DRAW,
                CardEffectType.PREDICT_ONLY,
                CardEffectType.PLANT_PUFFCAPS -> return spell to null
                CardEffectType.REKSAI_CHAMPION_SPELL -> {
                    if (state.enemyHand.size > 1) return spell to null
                }
                CardEffectType.TOC_HANH_HU_KHONG -> {
                    val hasRekSaiSource = state.enemyBoard.any { it.template.id == "card_reksai" } ||
                        (state.enemyBoard.size < 6 &&
                            (state.enemyDrawPile.any { it.id == "card_reksai" } || state.enemyHand.any { it.id == "card_reksai" }))
                    val target = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { p -> p.template.type != CardType.LANDMARK && !p.hasSpellShield },
                        state
                    ).firstOrNull()
                    if (hasRekSaiSource && target != null) return spell to target.instanceId
                }
                CardEffectType.KIET_SUC -> {
                    val target = pickTopPriorityPlayerTarget(
                        state.playerBoard.filter {
                            it.template.type != CardType.LANDMARK &&
                                !isHostileSpellImmune(state, it) &&
                                (state.enemyHasAttackToken || it.effectivePower >= 2)
                        },
                        state
                    )
                    if (target != null && (state.enemyHasAttackToken || CombatSimulator.threatScore(target, state) >= 4.0)) {
                        return spell to target.instanceId
                    }
                }
                CardEffectType.CAT_LUN -> {
                    val ranked = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { it.template.type != CardType.LANDMARK && !isHostileSpellImmune(state, it) },
                        state
                    )
                    if (ranked.isNotEmpty() && (state.enemyHasAttackToken || CombatSimulator.threatScore(ranked.first(), state) >= 5.0)) {
                        val twoTargets = ranked.size >= 2 &&
                            ranked[0].effectivePower < 5 &&
                            ranked.count { it.keywords.any { kw -> kw.category == com.example.model.KeywordCategory.COMBAT_POSITIVE } } >= 2
                        val picked = if (twoTargets) ranked.take(2).joinToString("|") { it.instanceId } else ranked.first().instanceId
                        return spell to picked
                    }
                }
                CardEffectType.MAU_TRONG_NUOC -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val shouldRally = !state.enemyHasAttackToken && state.enemyBoard.any { it.template.type != CardType.LANDMARK && it.canAttack }
                    val killTarget = pickTopPriorityPlayerTarget(
                        state.playerBoard.filter {
                            it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) && it.health <= effDmg
                        },
                        state
                    )
                    if (killTarget != null) return spell to killTarget.instanceId
                    if (shouldRally || state.playerNexusHp <= effDmg) {
                        return spell to "PLAYER_NEXUS"
                    }
                }
                CardEffectType.SUMMON_SPIDERS -> {
                    if (state.enemyBoard.size <= 4) return spell to null
                }
                CardEffectType.RANGERS_RESOLVE_BUFF -> {
                    val nonLandmarks = state.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                    if (state.enemyHasAttackToken && nonLandmarks.size >= 2 && nonLandmarks.any { !it.keywords.contains(Keyword.TOUGH) }) {
                        return spell to null
                    }
                }
                CardEffectType.RIPOSTE_BUFF -> {
                    if (state.enemyHasAttackToken) {
                        val candidate = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.hasBarrier }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (candidate != null) return spell to candidate.instanceId
                    }
                }
                CardEffectType.SUMMON_EPHEMERAL_COPY_1_1 -> {
                    if (state.enemyBoard.size < 6) {
                        val prioritySummonIds = setOf(
                            "card_fading_icon",
                            "card_old_timer",
                            "card_camavoran_soldier",
                            "card_invasive_hydravine",
                            "card_skittering_recluse",
                            "card_frenzied_skitterer"
                        )
                        val copyTarget = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK }
                            .maxByOrNull { u ->
                                (if (u.template.id in prioritySummonIds) 100.0 else 0.0) +
                                    CombatSimulator.threatScore(u, state)
                            }
                        if (copyTarget != null) return spell to copyTarget.instanceId
                    }
                }
                CardEffectType.VIEGO_DESPAIR -> {
                    val sacrificeOrLethal = state.enemyBoard
                        .filter {
                            it.template.type != CardType.LANDMARK &&
                                it.strikePower > 0 &&
                                (!it.template.isChampion || it.strikePower >= state.playerNexusHp)
                        }
                        .maxByOrNull { u ->
                            u.strikePower * 2.0 + if (u.keywords.contains(Keyword.EPHEMERAL)) 4.0 else 0.0
                        }
                    if (sacrificeOrLethal != null &&
                        (sacrificeOrLethal.strikePower >= state.playerNexusHp ||
                            sacrificeOrLethal.strikePower >= 4 ||
                            (viegoAggro && sacrificeOrLethal.strikePower >= 2))
                    ) {
                        return spell to sacrificeOrLethal.instanceId
                    }
                }
                CardEffectType.ENTOMB_UNIT,
                CardEffectType.VENGEANCE_KILL -> {
                    val target = pickTopPriorityPlayerTarget(
                        state.playerBoard
                            .filter {
                                it.template.type != CardType.LANDMARK &&
                                    !it.hasSpellShield &&
                                    !isBaronNashorCardId(it.template.id)
                            }
                            .filter { CombatSimulator.threatScore(it, state) >= spell.cost * 1.2 || state.enemyHasAttackToken },
                        state
                    )
                    if (target != null) return spell to target.instanceId
                }
                CardEffectType.BURIED_IN_ICE -> {
                    val oppUnits = state.playerBoard.filter { it.template.type != CardType.LANDMARK && !it.hasSpellShield }
                    if (oppUnits.size >= 2 || oppUnits.any { CombatSimulator.threatScore(it, state) >= spell.cost * 1.1 }) {
                        return spell to null
                    }
                }
                CardEffectType.ICE_SHARD_DAMAGE -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val safeForOwnNexus = state.enemyNexusHp > effDmg || state.playerNexusHp <= effDmg
                    val killsPlayerUnit = state.playerBoard.any {
                        it.template.type != CardType.LANDMARK && !it.hasBarrier && !it.hasSpellShield && it.health <= effDmg
                    }
                    if (safeForOwnNexus && (state.playerNexusHp <= effDmg || killsPlayerUnit)) {
                        return spell to null
                    }
                }
                CardEffectType.INVOCATION_OF_THUNDER -> {
                    if (state.enemyBoard.size < 6 || state.enemyBoard.any { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }) {
                        return spell to null
                    }
                }
                CardEffectType.NO_MAU_TRA_MAU -> {
                    val target = state.enemyBoard
                        .filter { it.template.type == CardType.UNIT && it.health >= 2 }
                        .maxByOrNull { CombatSimulator.threatScore(it, state) }
                    if (target != null && state.enemyHand.size < 10) {
                        return spell to target.instanceId
                    }
                }
                CardEffectType.KE_DU_CUOC_VUI -> {
                    if (state.enemyHasAttackToken && state.enemyBoard.count { it.template.type != CardType.LANDMARK } >= 2) {
                        val dmgTarget = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.template.isChampion && it.health > 2 }
                            .minByOrNull { it.effectivePower }
                        if (dmgTarget != null) return spell to dmgTarget.instanceId
                    }
                }
                CardEffectType.DEATH_MARK_TRANSFER -> {
                    val ephemeralAlly = state.enemyBoard
                        .filter { it.template.type != CardType.LANDMARK && !it.template.isChampion && it.keywords.contains(Keyword.EPHEMERAL) }
                        .maxByOrNull { CombatSimulator.threatScore(it, state) }
                    val playerThreat = pickTopPriorityPlayerTarget(
                        state.playerBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.hasSpellShield && !it.keywords.contains(Keyword.EPHEMERAL) },
                        state
                    )
                    if (ephemeralAlly != null && playerThreat != null) {
                        return spell to "${ephemeralAlly.instanceId}|${playerThreat.instanceId}"
                    }
                }
                CardEffectType.GHOST_ELUSIVE -> {
                    if (state.enemyHasAttackToken) {
                        val candidate = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.keywords.contains(Keyword.ELUSIVE) && it.canAttack }
                            .maxWithOrNull(
                                compareBy<UnitOnBoard> { if (it.template.isChampion) 1 else 0 }
                                    .thenBy { it.effectivePower }
                            )
                        if (candidate != null) return spell to candidate.instanceId
                    }
                }
                CardEffectType.DAWN_AND_DUSK -> {
                    if (state.enemyHasAttackToken && state.enemyBoard.size <= 4) {
                        val candidate = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && it.effectivePower >= 3 }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (candidate != null) return spell to candidate.instanceId
                    }
                }
                else -> {}
            }
        }
        return null
    }

    private fun pickReactiveCombatSpell(
        state: CombatState,
        playerIsAttacking: Boolean,
        fastOnly: Boolean = false
    ): Pair<CardTemplate, String?>? {
        val aiHasChampOnBoard = hasAiChampionOnBoard(state)
        val threatenedChamp = findThreatenedAiChampion(state)
        val combatSpells = state.enemyHand.filter {
            it.type == CardType.SPELL &&
                (!fastOnly || it.spellSpeed == SpellSpeed.FAST) &&
                CombatEngine.canPlayCard(state, it, isPlayer = false)
        }
        for (spell in combatSpells) {
            when (spell.effectType) {
                CardEffectType.GIVE_BARRIER_AND_DRAW -> {
                    val candidate = threatenedChamp?.takeIf { !it.hasBarrier && doesBarrierSaveAiUnit(it, state) }
                        ?: if (!aiHasChampOnBoard) {
                            state.enemyBoard
                                .filter { it.template.type != CardType.LANDMARK && !it.hasBarrier && (state.blockPairings.values.contains(it.instanceId) || state.attackingUnitIds.contains(it.instanceId)) }
                                .maxByOrNull { CombatSimulator.threatScore(it, state) }
                                ?: state.enemyBoard.firstOrNull { it.template.type != CardType.LANDMARK && !it.hasBarrier && CombatSimulator.threatScore(it, state) >= DEFENSIVE_TRICK_THREAT_THRESHOLD }
                        } else null
                    if (candidate != null) return spell to candidate.instanceId
                }
                CardEffectType.STUN_TARGET,
                CardEffectType.FROSTBITE_TARGET,
                CardEffectType.SUCCUMB_TO_THE_COLD,
                CardEffectType.FROSTBITE_TWO,
                CardEffectType.ANIVIA_CHAMPION_SPELL -> {
                    val isStun = spell.effectType == CardEffectType.STUN_TARGET
                    val isTwoTarget = spell.effectType == CardEffectType.FROSTBITE_TWO ||
                        spell.effectType == CardEffectType.ANIVIA_CHAMPION_SPELL
                    val targets = if (playerIsAttacking) {
                        state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                    } else {
                        state.playerBoard
                    }
                    val ranked = sortPlayerTargetsByPriority(
                        targets.filter {
                            it.template.type != CardType.LANDMARK &&
                                !it.isStunned &&
                                !isAttackingXinZhao6StarSpellImmune(state, it) &&
                                (isStun || !it.isFrostbitten)
                        },
                        state
                    )
                    if (ranked.isNotEmpty()) {
                        val chosenId = if (isTwoTarget) {
                            ranked.take(2).joinToString("|") { it.instanceId }
                        } else {
                            ranked.first().instanceId
                        }
                        return spell to chosenId
                    }
                }
                CardEffectType.KIET_SUC -> {
                    val targets = if (playerIsAttacking) {
                        state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                    } else {
                        state.playerBoard
                    }
                    val chosen = pickTopPriorityPlayerTarget(
                        targets.filter {
                            it.template.type != CardType.LANDMARK &&
                                !isHostileSpellImmune(state, it) &&
                                (it.effectivePower > 0 || !it.keywords.contains(Keyword.AGITATED))
                        },
                        state
                    )
                    if (chosen != null) return spell to chosen.instanceId
                }
                CardEffectType.CAT_LUN -> {
                    val targets = if (playerIsAttacking) {
                        state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                    } else {
                        state.playerBoard
                    }
                    val ranked = sortPlayerTargetsByPriority(
                        targets.filter { it.template.type != CardType.LANDMARK && !isHostileSpellImmune(state, it) },
                        state
                    )
                    if (ranked.isNotEmpty()) {
                        val twoTargets = ranked.size >= 2 &&
                            ranked[0].effectivePower < 5 &&
                            ranked.count { it.keywords.any { kw -> kw.category == com.example.model.KeywordCategory.COMBAT_POSITIVE } } >= 2
                        val picked = if (twoTargets) ranked.take(2).joinToString("|") { it.instanceId } else ranked.first().instanceId
                        return spell to picked
                    }
                }
                CardEffectType.DEAL_DAMAGE_ANY,
                CardEffectType.DRAIN -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    if (state.playerNexusHp <= effDmg) return spell to "PLAYER_NEXUS"
                    val viegoAggro = isViegoNexusAggro(state)
                    if (viegoAggro && !playerIsAttacking && state.blockCommitted) {
                        val overwhelmBlocker = state.blockPairings.entries.firstNotNullOfOrNull { (atkId, blkId) ->
                            val atk = state.enemyBoard.find { it.instanceId == atkId }
                            val blk = state.playerBoard.find { it.instanceId == blkId }
                            if (atk != null && blk != null && !atk.isSilenced && atk.keywords.contains(Keyword.OVERWHELM) &&
                                blk.template.type != CardType.LANDMARK && !blk.hasBarrier && !isHostileSpellImmune(state, blk) && blk.health <= effDmg
                            ) blk else null
                        }
                        if (overwhelmBlocker != null) return spell to overwhelmBlocker.instanceId
                    }
                    val killable = pickTopPriorityPlayerTarget(
                        state.playerBoard.filter { it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) && it.health <= effDmg },
                        state
                    )
                    if (killable != null) return spell to killable.instanceId
                    if (viegoAggro) return spell to "PLAYER_NEXUS"
                    if (!playerIsAttacking && state.blockCommitted) {
                        val barrierBlocker = state.blockPairings.values.firstOrNull { blkId ->
                            state.playerBoard.any { p -> p.instanceId == blkId && p.hasBarrier }
                        }
                        if (barrierBlocker != null) return spell to barrierBlocker
                    }
                }
                CardEffectType.SACRIFICE_DAMAGE -> {
                    val sacrificeAlly = pickExpendableAiSacrifice(state)
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    if (sacrificeAlly != null) {
                        val viegoAggro = isViegoNexusAggro(state)
                        if (viegoAggro && !playerIsAttacking && state.blockCommitted) {
                            val overwhelmBlocker = state.blockPairings.entries.firstNotNullOfOrNull { (atkId, blkId) ->
                                val atk = state.enemyBoard.find { it.instanceId == atkId }
                                val blk = state.playerBoard.find { it.instanceId == blkId }
                                if (atk != null && blk != null && !atk.isSilenced && atk.keywords.contains(Keyword.OVERWHELM) &&
                                    blk.template.type != CardType.LANDMARK && !isHostileSpellImmune(state, blk) && blk.health <= effDmg
                                ) blk else null
                            }
                            if (overwhelmBlocker != null) {
                                return spell to "${sacrificeAlly.instanceId}|${overwhelmBlocker.instanceId}"
                            }
                        }
                        val targets = if (playerIsAttacking) {
                            state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                        } else {
                            state.playerBoard
                        }
                        val bestEnemy = pickTopPriorityPlayerTarget(
                            targets.filter { it.template.type != CardType.LANDMARK && !isHostileSpellImmune(state, it) && it.health <= effDmg },
                            state
                        )
                        if (bestEnemy != null) return spell to "${sacrificeAlly.instanceId}|${bestEnemy.instanceId}"
                    }
                }
                CardEffectType.SINGLE_COMBAT_STRIKE -> {
                    val nonChampAllies = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && !it.template.isChampion }
                    val safeChamps = state.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.template.isChampion }
                    val orderedAllies = nonChampAllies + safeChamps
                    val targets = sortPlayerTargetsByPriority(
                        state.playerBoard.filter { it.template.type != CardType.LANDMARK && !isHostileSpellImmune(state, it) },
                        state
                    )
                    val pair = targets.firstNotNullOfOrNull { p ->
                        orderedAllies.firstOrNull { e ->
                            e.strikePower >= p.health && e.health > p.strikePower
                        }?.let { e -> e to p }
                    }
                    if (pair != null) return spell to "${pair.first.instanceId}|${pair.second.instanceId}"
                }
                CardEffectType.RIPOSTE_BUFF -> {
                    val candidate = threatenedChamp?.takeIf { !it.hasBarrier && doesBarrierSaveAiUnit(it, state) }
                        ?: if (!aiHasChampOnBoard) {
                            state.enemyBoard
                                .filter {
                                    it.template.type != CardType.LANDMARK &&
                                        !it.hasBarrier &&
                                        (state.blockPairings.values.contains(it.instanceId) || state.attackingUnitIds.contains(it.instanceId))
                                }
                                .maxByOrNull { CombatSimulator.threatScore(it, state) }
                                ?: findThreatenedAiUnit(state, maxOf(3.5, spell.cost * 1.1))
                                    ?.takeIf { it.template.type != CardType.LANDMARK && !it.hasBarrier }
                        } else null
                    if (candidate != null) return spell to candidate.instanceId
                }
                CardEffectType.GIVE_ALLY_ROUND_STATS -> {
                    val candidate = threatenedChamp
                        ?: if (!aiHasChampOnBoard) {
                            state.enemyBoard
                                .filter {
                                    it.template.type != CardType.LANDMARK &&
                                        (state.blockPairings.values.contains(it.instanceId) || state.attackingUnitIds.contains(it.instanceId))
                                }
                                .maxByOrNull { CombatSimulator.threatScore(it, state) }
                                ?: findThreatenedAiUnit(state, maxOf(3.0, spell.cost * 1.1))
                                    ?.takeIf { it.template.type != CardType.LANDMARK }
                        } else null
                    if (candidate != null) return spell to candidate.instanceId
                }
                CardEffectType.DENY_SPELL_OR_SKILL -> {
                    val targetEntry = state.spellStack.reversed().firstOrNull { entry ->
                        entry.sourceIsPlayer &&
                            CombatEngine.isDeniableStackEntry(state, entry) &&
                            (threatenedChamp != null || entry.card.cost >= 3)
                    }
                    if (targetEntry != null) return spell to targetEntry.id
                }
                CardEffectType.RANGERS_RESOLVE_BUFF -> {
                    val combatNonLandmarks = state.enemyBoard.filter {
                        it.template.type != CardType.LANDMARK &&
                            (state.blockPairings.values.contains(it.instanceId) || state.attackingUnitIds.contains(it.instanceId))
                    }
                    val protectsChamp = threatenedChamp != null ||
                        combatNonLandmarks.any { it.template.isChampion && !it.keywords.contains(Keyword.TOUGH) }
                    if ((protectsChamp || (!aiHasChampOnBoard && combatNonLandmarks.size >= 2)) &&
                        combatNonLandmarks.any { !it.keywords.contains(Keyword.TOUGH) }
                    ) {
                        return spell to null
                    }
                }
                CardEffectType.SUMMON_EPHEMERAL_COPY_1_1 -> {
                    if (state.enemyBoard.size < 6 && playerIsAttacking) {
                        val copyTarget = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK }
                            .maxByOrNull { CombatSimulator.threatScore(it, state) }
                        if (copyTarget != null) return spell to copyTarget.instanceId
                    }
                }
                CardEffectType.ENTOMB_UNIT,
                CardEffectType.VENGEANCE_KILL -> {
                    val pool = if (playerIsAttacking) {
                        state.attackingUnitIds.mapNotNull { id -> state.playerBoard.find { it.instanceId == id } }
                    } else {
                        state.playerBoard
                    }
                    val target = pickTopPriorityPlayerTarget(
                        pool.filter {
                            it.template.type != CardType.LANDMARK &&
                                !isBaronNashorCardId(it.template.id) &&
                                !isHostileSpellImmune(state, it)
                        },
                        state
                    )
                    if (target != null) return spell to target.instanceId
                }
                CardEffectType.ICE_SHARD_DAMAGE -> {
                    val effDmg = CombatEngine.calculateFinalDamage(spell.effectValue, spell, state, sourceIsPlayer = false)
                    val safeForOwnNexus = state.enemyNexusHp > effDmg || state.playerNexusHp <= effDmg
                    val killsPlayerUnit = state.playerBoard.any {
                        it.template.type != CardType.LANDMARK && !it.hasBarrier && !isHostileSpellImmune(state, it) && it.health <= effDmg
                    }
                    if (safeForOwnNexus && (state.playerNexusHp <= effDmg || killsPlayerUnit)) {
                        return spell to null
                    }
                }
                CardEffectType.NO_MAU_TRA_MAU -> {
                    val target = state.enemyBoard
                        .filter { it.template.type == CardType.UNIT && it.health >= 2 }
                        .maxByOrNull { CombatSimulator.threatScore(it, state) }
                    if (target != null && state.enemyHand.size < 10) {
                        return spell to target.instanceId
                    }
                }
                CardEffectType.KE_DU_CUOC_VUI -> {
                    val combatAllies = state.enemyBoard.filter {
                        it.template.type != CardType.LANDMARK &&
                            (state.attackingUnitIds.contains(it.instanceId) || state.blockPairings.values.contains(it.instanceId))
                    }
                    if (combatAllies.size >= 2) {
                        val dmgTarget = state.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK && !it.template.isChampion && it.health > 2 }
                            .minByOrNull { it.effectivePower }
                        if (dmgTarget != null) return spell to dmgTarget.instanceId
                    }
                }
                else -> {}
            }
        }
        return null
    }

    private fun isUnitAlreadyDyingOnStack(unit: UnitOnBoard, state: CombatState): Boolean {
        if (state.spellStack.isEmpty()) return false
        return CombatSimulator.simulatePair(
            attacker = unit,
            blocker = null,
            pendingStack = state.spellStack,
            state = state
        ).attackerDiedOnStack
    }

    private fun doesBarrierSaveAiUnit(unit: UnitOnBoard, state: CombatState): Boolean {
        val withBarrier = unit.copy(hasBarrier = true)
        val stackSim = CombatSimulator.simulatePair(
            attacker = withBarrier,
            blocker = null,
            pendingStack = state.spellStack,
            state = state
        )
        if (stackSim.attackerDiedOnStack) return false
        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
            for ((atkId, blkId) in state.blockPairings) {
                if (blkId == unit.instanceId) {
                    val atk = state.playerBoard.find { it.instanceId == atkId } ?: continue
                    if (CombatSimulator.simulatePair(atk, withBarrier, state.spellStack, state).blockerDies) {
                        return false
                    }
                } else if (atkId == unit.instanceId) {
                    val blk = state.playerBoard.find { it.instanceId == blkId }
                    if (CombatSimulator.simulatePair(withBarrier, blk, state.spellStack, state).attackerDies) {
                        return false
                    }
                }
            }
        }
        return true
    }

    private fun pickExpendableAiSacrifice(state: CombatState): UnitOnBoard? {
        return state.enemyBoard
            .filter {
                it.template.type != CardType.LANDMARK &&
                    !it.template.isChampion &&
                    !isBaronNashorCardId(it.template.id)
            }
            .minWithOrNull(
                compareBy<UnitOnBoard> { if (it.keywords.contains(Keyword.EPHEMERAL)) 0 else 1 }
                    .thenBy { if (it.template.id == "card_hapless_aristocrat") 0 else 1 }
                    .thenBy { CombatSimulator.threatScore(it, state) }
            )
    }

    private fun castEnemySpell(
        state: CombatState,
        spell: CardTemplate,
        logs: MutableList<String>,
        targetUnitId: String? = null
    ): CombatState {
        val spellAvail = state.enemySpellMana.coerceIn(0, 3)
        val regularAvail = state.enemyMana.coerceIn(0, 10)
        val spellCost = maxOf(0, spell.cost)
        val spellUsed = minOf(spellAvail, spellCost)
        val unitUsed = (spellCost - spellUsed).coerceAtLeast(0)
        val isInCombat = state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        val usedFastInCombat = spell.spellSpeed == SpellSpeed.FAST && isInCombat
        val castBurstInBlock = spell.spellSpeed == SpellSpeed.BURST &&
            state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE

        var s = state.copy(
            enemySpellMana = (spellAvail - spellUsed).coerceIn(0, 3),
            enemyMana = (regularAvail - unitUsed).coerceIn(0, 10),
            enemyHand = CombatEngine.removeFirstTemplate(state.enemyHand, spell.id),
            enemyCardsPlayedThisRound = state.enemyCardsPlayedThisRound + 1,
            enemyFastSpellUsedInCombat = state.enemyFastSpellUsedInCombat || usedFastInCombat,
            enemyCastBurstInBlock = state.enemyCastBurstInBlock || castBurstInBlock
        )
        if (CombatEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "ENLIGHTENED_HARMONY") {
            val healed = minOf(s.enemyMaxHp, s.enemyNexusHp + 1)
            if (healed > s.enemyNexusHp) {
                s = s.copy(enemyNexusHp = healed)
                logs.add("Hòa Hợp Khai Sáng hồi +1 Máu cho Nhà Chính địch.")
            }
        }

        return if (spell.spellSpeed == SpellSpeed.BURST || spell.spellSpeed == SpellSpeed.FOCUS) {
            s = CombatEngine.resolveSingleSpellEffect(
                state = s,
                card = spell,
                sourceIsPlayer = false,
                logs = logs,
                targetUnitId = targetUnitId
            )
            val nextPriority = if (s.isFreeAttack && s.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
                s.priorityHolder
            } else {
                PriorityHolder.ENEMY
            }
            CombatEngine.checkGameOver(
                s.copy(
                    consecutivePasses = 0,
                    priorityHolder = nextPriority,
                    combatLog = logs.takeLast(16)
                )
            )
        } else {
            val entry = SpellStackEntry(
                id = "st_${CombatEngine.generateId()}",
                sourceIsPlayer = false,
                card = spell,
                targetUnitId = targetUnitId
            )
            val nextPhase = if (s.phase == CombatPhase.MAIN_ACTION_PHASE) CombatPhase.SPELL_STACK_PHASE else s.phase
            logs.add("Địch đặt ${spell.name} (${spell.spellSpeed.displayName}) lên hàng chờ phép.")
            s.copy(
                spellStack = s.spellStack + entry,
                phase = nextPhase,
                lastStackCaster = PriorityHolder.ENEMY,
                consecutivePasses = 0,
                priorityHolder = PriorityHolder.PLAYER,
                combatLog = logs.takeLast(16)
            )
        }
    }

    private fun isHostileSpellImmune(state: CombatState, unit: UnitOnBoard): Boolean =
        unit.hasSpellShield || isAttackingXinZhao6StarSpellImmune(state, unit)
}
