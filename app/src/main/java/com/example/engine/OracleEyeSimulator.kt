package com.example.engine

import com.example.model.UnitOnBoard
import kotlin.random.Random

data class OracleUnitOutcome(
    val willDie: Boolean,
    val projectedHealth: Int,
    val healthDelta: Int,
    val projectedPower: Int
)

data class OraclePreviewResult(
    val projectedPlayerNexusHp: Int,
    val projectedEnemyNexusHp: Int,
    val playerNexusDelta: Int,
    val enemyNexusDelta: Int,
    val playerUnitOutcomes: Map<String, OracleUnitOutcome>,
    val enemyUnitOutcomes: Map<String, OracleUnitOutcome>,
    val isPlayerVictory: Boolean,
    val isPlayerDefeat: Boolean,
    val isApproximateDueToUnchosenBlocks: Boolean
)

/**
 * Mắt Tiên Tri (Oracle's Eye): Mô phỏng chính xác kết quả của Chuỗi Phép (Spell Stack)
 * và/hoặc Giao Tranh (Combat) hiện tại bằng chính Engine thực thi của game.
 */
object OracleEyeSimulator {

    fun canUseOracleEye(state: CombatState): Boolean {
        if (state.phase == CombatPhase.GAME_OVER) return false
        val hasPendingStack = state.spellStack.isNotEmpty()
        val hasPendingCombat = state.attackingUnitIds.isNotEmpty() &&
            (state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
                state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE)
        return hasPendingStack || hasPendingCombat
    }

    fun simulate(state: CombatState): OraclePreviewResult? {
        if (!canUseOracleEye(state)) return null
        val detRng = Random((state.rngSeed ?: 1337L) * 31L + state.rngCounter.toLong() + 99L)

        val simulatedAfter: CombatState = when {
            state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE && state.attackingUnitIds.isNotEmpty() -> {
                val afterCommit = CombatResolutionEngine.commitPlayerAttack(state, detRng)
                if (afterCommit.playerWon != null) {
                    afterCommit
                } else if (afterCommit.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
                    CombatResolutionEngine.finishPlayerAttackCombat(afterCommit, detRng)
                } else if (state.spellStack.isNotEmpty()) {
                    SpellResolver.resolveSpellStack(state, detRng)
                } else {
                    afterCommit
                }
            }
            state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && state.attackingUnitIds.isNotEmpty() -> {
                if (state.playerInitiatedCombat) {
                    CombatResolutionEngine.finishPlayerAttackCombat(state, detRng)
                } else {
                    CombatResolutionEngine.finishEnemyAttackCombat(state, detRng)
                }
            }
            state.spellStack.isNotEmpty() -> {
                SpellResolver.resolveSpellStack(state, detRng)
            }
            else -> return null
        }

        val playerOutcomes = buildOutcomes(state.playerBoard, simulatedAfter.playerBoard)
        val enemyOutcomes = buildOutcomes(state.enemyBoard, simulatedAfter.enemyBoard)

        val isApproxBlocks = state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE &&
            state.enemyBoard.any { it.canBlock }

        return OraclePreviewResult(
            projectedPlayerNexusHp = simulatedAfter.playerNexusHp,
            projectedEnemyNexusHp = simulatedAfter.enemyNexusHp,
            playerNexusDelta = simulatedAfter.playerNexusHp - state.playerNexusHp,
            enemyNexusDelta = simulatedAfter.enemyNexusHp - state.enemyNexusHp,
            playerUnitOutcomes = playerOutcomes,
            enemyUnitOutcomes = enemyOutcomes,
            isPlayerVictory = simulatedAfter.playerWon == true,
            isPlayerDefeat = simulatedAfter.playerWon == false,
            isApproximateDueToUnchosenBlocks = isApproxBlocks
        )
    }

    private fun buildOutcomes(
        beforeBoard: List<UnitOnBoard>,
        afterBoard: List<UnitOnBoard>
    ): Map<String, OracleUnitOutcome> {
        val afterById = afterBoard.associateBy { it.instanceId }
        return beforeBoard.associate { unit ->
            val afterUnit = afterById[unit.instanceId]
            val outcome = if (afterUnit == null) {
                OracleUnitOutcome(
                    willDie = true,
                    projectedHealth = 0,
                    healthDelta = -unit.health,
                    projectedPower = unit.effectivePower
                )
            } else {
                OracleUnitOutcome(
                    willDie = false,
                    projectedHealth = afterUnit.health,
                    healthDelta = afterUnit.health - unit.health,
                    projectedPower = afterUnit.effectivePower
                )
            }
            unit.instanceId to outcome
        }
    }
}
