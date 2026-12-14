package com.example.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.EnemyAIController
import com.example.engine.PriorityHolder
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.NodeType
import com.example.model.RunState
import com.example.util.AppLogger
import java.util.UUID
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// --- COMBAT CONTROLS & AI TURN SCHEDULING ---

fun GameViewModel.quickStartBattle() {
    val state = _uiState.value
    val fallbackChampId = if (state.championLoadouts[state.selectedChampionId]?.isUnlocked == true) {
        state.selectedChampionId
    } else {
        state.championLoadouts.entries.firstOrNull { it.value.isUnlocked }?.key ?: state.selectedChampionId
    }
    val loadout = state.championLoadouts[fallbackChampId] ?: return
    if (!loadout.isUnlocked) return

    val champion = CardCatalog.findChampionOrNull(fallbackChampId) ?: return
    val adventure = AdventureCatalog.adventures.firstOrNull() ?: return
    val startNode = adventure.mapNodes.firstOrNull() ?: return
    val firstBattleNode = adventure.mapNodes.firstOrNull { node ->
        startNode.nextNodeIds.contains(node.id) &&
            (node.type == NodeType.COMBAT || node.type == NodeType.ELITE_COMBAT ||
                node.type == NodeType.MID_BOSS || node.type == NodeType.FINAL_BOSS)
    } ?: adventure.mapNodes.firstOrNull {
        it.type == NodeType.COMBAT || it.type == NodeType.ELITE_COMBAT ||
            it.type == NodeType.MID_BOSS || it.type == NodeType.FINAL_BOSS
    } ?: return

    val initialDeck = applyLevelDeckItems(
        champion.baseDeck,
        loadout.championLevel,
        fallbackChampId,
        loadout.unlockedConstellationNodes
    )

    val run = RunState(
        runId = UUID.randomUUID().toString().take(8),
        championId = fallbackChampId,
        adventureId = adventure.id,
        currentNodeId = startNode.id,
        completedNodeIds = listOf(startNode.id),
        currentNexusHp = loadout.maxNexusHp,
        maxNexusHp = loadout.maxNexusHp,
        gold = loadout.startingGold,
        rerollsRemaining = loadout.startingRerolls,
        revivesRemaining = loadout.startingRevives,
        activePowerIds = emptyList(),
        runDeck = initialDeck,
        battlesWon = 0
    )

    val combat = CombatEngine.createEncounter(
        run,
        loadout,
        adventure,
        firstBattleNode,
        rngSeed = Random.nextLong()
    )
    aiTurnJob?.cancel()
    _uiState.update {
        it.copy(
            selectedChampionId = fallbackChampId,
            activeRun = run,
            combatState = combat,
            activeNodeIdInProgress = firstBattleNode.id,
            pendingPostCombatNode = firstBattleNode,
            screen = AppScreen.Combat,
            bannerMessage = null
        )
    }
    scheduleAiTurnIfNeeded(combat)
}

internal fun GameViewModel.scheduleAiTurnIfNeeded(combat: CombatState?) {
    aiTurnJob?.cancel()
    if (combat == null ||
        combat.phase == CombatPhase.GAME_OVER ||
        combat.priorityHolder != PriorityHolder.ENEMY
    ) {
        return
    }
    aiTurnJob = viewModelScope.launch {
        for (step in 0 until 20) {
            delay(aiStepDelayMs)
            val latest = _uiState.value.combatState ?: break
            if (latest.phase == CombatPhase.GAME_OVER || latest.priorityHolder != PriorityHolder.ENEMY) {
                break
            }
            val next = EnemyAIController.executeTurn(latest) { e ->
                AppLogger.e("EnemyAI", "AI decision failed", e)
            }
            var committed = false
            _uiState.update { state ->
                if (state.combatState === latest) {
                    committed = true
                    state.copy(combatState = next)
                } else {
                    state
                }
            }
            if (!committed ||
                next.phase == CombatPhase.GAME_OVER ||
                next.priorityHolder != PriorityHolder.ENEMY ||
                next == latest
            ) {
                break
            }
        }
        val remaining = _uiState.value.combatState
        if (remaining != null &&
            remaining.phase != CombatPhase.GAME_OVER &&
            remaining.priorityHolder == PriorityHolder.ENEMY
        ) {
            val safeNext = EnemyAIController.safeFailsafePass(remaining, remaining.combatLog.toMutableList())
            _uiState.update { state ->
                if (state.combatState === remaining) state.copy(combatState = safeNext) else state
            }
        }
    }
}

private inline fun GameViewModel.updatePlayerCombatState(
    scheduleAiOnChange: Boolean = false,
    crossinline transform: (CombatState) -> CombatState
) {
    var nextCombatForAi: CombatState? = null
    var changed = false
    _uiState.update { state ->
        val current = state.combatState ?: return@update state
        if (current.priorityHolder != PriorityHolder.PLAYER || current.phase == CombatPhase.GAME_OVER) {
            return@update state
        }
        val next = transform(current)
        if (next !== current && next != current) {
            changed = true
            nextCombatForAi = next
            state.copy(combatState = next)
        } else {
            state
        }
    }
    if (changed) {
        aiTurnJob?.cancel()
        if (scheduleAiOnChange) {
            scheduleAiTurnIfNeeded(nextCombatForAi)
        }
    }
}

fun GameViewModel.playCard(handCardId: String, targetUnitId: String? = null, replaceUnitId: String? = null) {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.playCardFromHand(current, handCardId, targetUnitId, replaceUnitId = replaceUnitId)
    }
}

fun GameViewModel.chooseFollowerTransform(cardId: String) {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.resolveFollowerTransformChoice(current, cardId)
    }
}

fun GameViewModel.chooseHandCardToShuffle(handInstanceId: String) {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.resolveHandShuffleChoice(current, handInstanceId)
    }
}

fun GameViewModel.chooseHandCardToBuff(handInstanceId: String) {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.resolveHandBuffChoice(current, handInstanceId)
    }
}

fun GameViewModel.choosePredictCard(instanceId: String) {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.resolvePredictChoice(current, instanceId)
    }
}

fun GameViewModel.enterAttack() {
    updatePlayerCombatState { current ->
        CombatEngine.enterAttackDeclaration(current)
    }
}

fun GameViewModel.cancelAttack() {
    updatePlayerCombatState { current ->
        CombatEngine.cancelAttackDeclaration(current)
    }
}

fun GameViewModel.toggleAttacker(unitId: String) {
    updatePlayerCombatState { current ->
        CombatEngine.toggleUnitAttack(current, unitId)
    }
}

fun GameViewModel.selectChallengerAttacker(attackerId: String?) {
    updatePlayerCombatState { current ->
        CombatEngine.selectChallengerAttacker(current, attackerId)
    }
}

fun GameViewModel.challengeEnemyUnit(attackerId: String, enemyId: String) {
    updatePlayerCombatState { current ->
        CombatEngine.assignChallengerTarget(current, attackerId, enemyId)
    }
}

fun GameViewModel.clearChallenge(attackerId: String) {
    updatePlayerCombatState { current ->
        CombatEngine.clearChallengerTarget(current, attackerId)
    }
}

fun GameViewModel.dragBenchUnitToAttack(unitId: String) {
    updatePlayerCombatState { current ->
        if (current.priorityHolder != PriorityHolder.PLAYER ||
            !current.playerHasAttackToken ||
            current.spellStack.isNotEmpty()
        ) {
            return@updatePlayerCombatState current
        }
        val prepared = if (current.phase == CombatPhase.MAIN_ACTION_PHASE) {
            CombatEngine.enterAttackDeclaration(current)
        } else {
            current
        }
        if (prepared.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !prepared.playerHasAttackToken ||
            !prepared.playerInitiatedCombat ||
            prepared.attackingUnitIds.contains(unitId)
        ) {
            current
        } else {
            CombatEngine.toggleUnitAttack(prepared, unitId)
        }
    }
}

fun GameViewModel.removeAttacker(unitId: String) {
    updatePlayerCombatState { current ->
        if (current.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !current.playerHasAttackToken ||
            !current.playerInitiatedCombat ||
            current.spellStack.isNotEmpty() ||
            !current.attackingUnitIds.contains(unitId)
        ) {
            current
        } else {
            CombatEngine.toggleUnitAttack(current, unitId)
        }
    }
}

fun GameViewModel.commitAttack() {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.commitPlayerAttack(current)
    }
}

fun GameViewModel.selectEnemyAttackerForBlock(enemyUnitId: String?) {
    updatePlayerCombatState { current ->
        if (current.phase != CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ||
            current.playerInitiatedCombat ||
            current.blockCommitted
        ) {
            current
        } else {
            current.copy(selectedEnemyAttackerForBlock = enemyUnitId)
        }
    }
}

fun GameViewModel.assignBlocker(attackerId: String, blockerId: String) {
    updatePlayerCombatState { current ->
        CombatEngine.assignPlayerBlocker(current, attackerId, blockerId)
    }
}

fun GameViewModel.removeBlocker(attackerId: String) {
    updatePlayerCombatState { current ->
        CombatEngine.removePlayerBlocker(current, attackerId)
    }
}

fun GameViewModel.commitBlock() {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.commitPlayerBlock(current)
    }
}

fun GameViewModel.resolveSpellStack() {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        if (current.spellStack.isEmpty()) current else CombatEngine.passPriority(current)
    }
}

fun GameViewModel.passTurn() {
    updatePlayerCombatState(scheduleAiOnChange = true) { current ->
        CombatEngine.passPriority(current)
    }
}

fun GameViewModel.finishCombatVictory() {
    aiTurnJob?.cancel()
    val state = _uiState.value
    val combat = state.combatState ?: return
    val run = state.activeRun ?: return
    if (combat.phase != CombatPhase.GAME_OVER || combat.playerWon != true) return

    val node = combat.encounterNode
    val loadout = state.championLoadouts[run.championId]
    val champLevel = loadout?.championLevel ?: 1
    val victoryHeal = loadout?.victoryHeal ?: 2
    val healedHp = maxOf(1, minOf(run.maxNexusHp, combat.playerNexusHp + victoryHeal))
    val goldMultiplier = 1.0 + (loadout?.equippedRelics
        ?.mapNotNull { it?.let { id -> CardCatalog.findRelicOrNull(id) } }
        ?.sumOf { it.goldMultiplierBonus } ?: 0.0)
    val extraGoldFromPowers = 200 * combat.activePowers.count { it.id == "P0073" }
    val goldGained = (node.goldReward * goldMultiplier).toInt() + extraGoldFromPowers
    val updatedRun = run.copy(
        currentNexusHp = healedHp,
        gold = run.gold + goldGained,
        battlesWon = run.battlesWon + 1,
        currentNodeId = node.id,
        completedNodeIds = (run.completedNodeIds + node.id).distinct()
    )

    if (combat.adventure.isSandbox) {
        val sandboxRun = updatedRun.copy(currentNexusHp = run.maxNexusHp)
        _uiState.update {
            it.copy(
                activeRun = sandboxRun,
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = null,
                screen = AppScreen.AdventureMap,
                bannerMessage = "Hoàn tất trận test! Đã hồi đầy Máu Nhà Chính và quay lại bản đồ."
            )
        }
    } else if (node.type == NodeType.FINAL_BOSS) {
        finishRunWithRewards(updatedRun, isVictory = true)
    } else {
        _uiState.update {
            it.copy(
                activeRun = updatedRun,
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = node,
                cardDraftOptions = rollCardOffers(3, champLevel),
                screen = AppScreen.CardDraft,
                bannerMessage = "Chiến thắng! +${goldGained} Vàng • +$victoryHeal Máu. Chọn 1 lá bài."
            )
        }
    }
}

fun GameViewModel.useReviveAndRetry() {
    val state = _uiState.value
    val run = state.activeRun ?: return
    val combat = state.combatState ?: return
    if (run.revivesRemaining <= 0) return

    val loadout = state.championLoadouts[run.championId] ?: return
    val restoredHp = maxOf(1, run.maxNexusHp / 2)
    val revivedRun = run.copy(
        revivesRemaining = run.revivesRemaining - 1,
        currentNexusHp = restoredHp
    )
    val freshCombat = CombatEngine.createEncounter(
        revivedRun,
        loadout,
        combat.adventure,
        combat.encounterNode,
        rngSeed = Random.nextLong()
    )
    _uiState.update {
        it.copy(
            activeRun = revivedRun,
            combatState = freshCombat,
            bannerMessage = "Đã dùng Ấn Hồi Sinh! Nhà Chính khôi phục về $restoredHp Máu."
        )
    }
    scheduleAiTurnIfNeeded(freshCombat)
}

fun GameViewModel.acceptDefeat() {
    aiTurnJob?.cancel()
    val state = _uiState.value
    val run = state.activeRun ?: return
    val isSandbox = state.combatState?.adventure?.isSandbox == true ||
        com.example.model.AdventureCatalog.findAdventureOrNull(run.adventureId)?.isSandbox == true
    if (isSandbox) {
        _uiState.update {
            it.copy(
                activeRun = run.copy(currentNexusHp = run.maxNexusHp),
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = null,
                screen = AppScreen.AdventureMap,
                bannerMessage = "Đã thoát trận test và hồi đầy Máu Nhà Chính."
            )
        }
        return
    }
    finishRunWithRewards(run, isVictory = false)
}
