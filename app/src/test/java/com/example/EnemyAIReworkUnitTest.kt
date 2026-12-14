package com.example

import com.example.engine.CombatPhase
import com.example.engine.EnemyAIController
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.Keyword
import com.example.model.UnitOnBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnemyAIReworkUnitTest {

    @Test
    fun `bot open attacks immediately only on lethal otherwise waits for mana exhaustion or player skip`() {
        val aiA = UnitOnBoard("e_a", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val aiB = UnitOnBoard("e_b", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())

        // 1. Non-lethal (8 < 20), player has not passed, AI has playable card and mana -> spends mana first
        val waitState = testBaseState(
            enemyMana = 4,
            enemyBoard = listOf(aiA, aiB),
            enemyHand = listOf(CardCatalog.getCard("card_cithria")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(playerNexusHp = 20, enemyHasAttackToken = true, consecutivePasses = 0)

        val afterFirstTurn = EnemyAIController.executeTurn(waitState)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, afterFirstTurn.phase)
        assertEquals(3, afterFirstTurn.enemyBoard.size)
        assertTrue(afterFirstTurn.enemyHasAttackToken)

        // 2. Lethal on board (8 >= 8), even with mana & playable unit -> open attacks immediately
        val lethalState = waitState.copy(playerNexusHp = 8)
        val afterLethal = EnemyAIController.executeTurn(lethalState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterLethal.phase)
        assertEquals(setOf("e_a", "e_b"), afterLethal.attackingUnitIds.toSet())
        assertEquals(2, afterLethal.enemyBoard.size)

        // 3. Player skipped once (consecutivePasses >= 1), even with mana & playable unit -> attacks immediately
        val afterPlayerSkipState = waitState.copy(consecutivePasses = 1)
        val afterSkipAttack = EnemyAIController.executeTurn(afterPlayerSkipState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterSkipAttack.phase)
        assertEquals(setOf("e_a", "e_b"), afterSkipAttack.attackingUnitIds.toSet())

        // 4. All usable mana exhausted (e.g. only 5-cost unit in hand with 2 mana) -> attacks immediately
        val exhaustedManaState = waitState.copy(
            enemyMana = 2,
            enemyHand = listOf(CardCatalog.getCard("card_garen"))
        )
        val afterExhaustedAttack = EnemyAIController.executeTurn(exhaustedManaState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterExhaustedAttack.phase)
        assertEquals(setOf("e_a", "e_b"), afterExhaustedAttack.attackingUnitIds.toSet())
    }

    @Test
    fun `bot prioritizes highest ATK then highest HP on challenger pulls and damage spells`() {
        // Challenger AI (4|6) survives all three targets and pulls 5|3 over 5|2 (tie-break HP) and 2|2 Lifesteal (ATK priority)
        val aiChallenger = UnitOnBoard(
            instanceId = "e_chal",
            template = CardCatalog.getCard("card_laurent_protege"),
            ownerIsPlayer = false,
            power = 4,
            health = 6,
            maxHealth = 6,
            keywords = setOf(Keyword.CHALLENGER)
        )
        val lowAtkKeyword = UnitOnBoard(
            instanceId = "p_kw",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.LIFESTEAL)
        )
        val highAtkLowerHp = UnitOnBoard(
            instanceId = "p_5_2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 5,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val highAtkHigherHp = UnitOnBoard(
            instanceId = "p_5_3",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 5,
            health = 3,
            maxHealth = 3,
            keywords = emptySet()
        )

        val challengeState = testBaseState(
            enemyMana = 0,
            playerBoard = listOf(lowAtkKeyword, highAtkLowerHp, highAtkHigherHp),
            enemyBoard = listOf(aiChallenger),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(enemyHasAttackToken = true, consecutivePasses = 1)

        val afterChallenge = EnemyAIController.executeTurn(challengeState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterChallenge.phase)
        assertEquals("p_5_3", afterChallenge.blockPairings["e_chal"])

        // Mystic Shot (2 dmg) targets highest-ATK killable unit (6|2 over 2|2 Lifesteal)
        val highAtkTwoHp = UnitOnBoard("p_6_2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 6, health = 2, maxHealth = 2, keywords = emptySet())
        val spellState = testBaseState(
            enemyMana = 4,
            playerBoard = listOf(lowAtkKeyword, highAtkTwoHp),
            enemyHand = listOf(CardCatalog.getCard("card_mystic_shot")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterSpell = EnemyAIController.executeTurn(spellState)
        assertEquals(CombatPhase.SPELL_STACK_PHASE, afterSpell.phase)
        assertEquals("p_6_2", afterSpell.spellStack.single().targetUnitId)
    }

    @Test
    fun `followers block aggressively to protect Nexus HP while champions only block lethal damage`() {
        val pAtk1 = UnitOnBoard("p_1", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 4, maxHealth = 4, keywords = emptySet())
        val pAtk2 = UnitOnBoard("p_2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 4, maxHealth = 4, keywords = emptySet())
        val f1 = UnitOnBoard("e_f1", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val f2 = UnitOnBoard("e_f2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = emptySet())

        // 1. At full 20 HP, non-champion followers block both 3|4 attackers to preserve Nexus HP
        val followerBlockState = testBaseState(
            playerBoard = listOf(pAtk1, pAtk2),
            enemyBoard = listOf(f1, f2),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_1", "p_2")
        ).copy(enemyNexusHp = 20)

        val afterFollowerBlock = EnemyAIController.executeTurn(followerBlockState)
        assertEquals(2, afterFollowerBlock.blockPairings.size)
        assertTrue(afterFollowerBlock.blockPairings.containsKey("p_1"))
        assertTrue(afterFollowerBlock.blockPairings.containsKey("p_2"))

        // 2. Champion does NOT block non-lethal damage (e.g. 7 HP vs 6 ATK leaves 1 HP)
        val aiGaren = UnitOnBoard(
            "e_garen",
            CardCatalog.getCard("card_garen"),
            ownerIsPlayer = false,
            power = 5,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.REGENERATION)
        )
        val bigPlayerAtk = UnitOnBoard("p_big", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 6, health = 6, maxHealth = 6, keywords = emptySet())
        val nonLethalChampDefend = testBaseState(
            playerBoard = listOf(bigPlayerAtk),
            enemyBoard = listOf(aiGaren),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_big")
        ).copy(enemyNexusHp = 7)

        val afterNonLethalChamp = EnemyAIController.executeTurn(nonLethalChampDefend)
        assertTrue("Champion must not block when Nexus survives (7 - 6 = 1 > 0)", afterNonLethalChamp.blockPairings.isEmpty())

        // 3. Champion DOES block when incoming unblocked damage is lethal (Nexus HP 6 vs 6 ATK)
        val lethalChampDefend = nonLethalChampDefend.copy(enemyNexusHp = 6)
        val afterLethalChamp = EnemyAIController.executeTurn(lethalChampDefend)
        assertEquals("e_garen", afterLethalChamp.blockPairings["p_big"])
    }

    @Test
    fun `bot preserves champions on non-lethal attack and reserves protective spells for champions`() {
        val aiZed = UnitOnBoard(
            "e_zed",
            CardCatalog.getCard("card_zed"),
            ownerIsPlayer = false,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.QUICK_ATTACK)
        )
        val aiFollower = UnitOnBoard(
            "e_f",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val playerWall = UnitOnBoard(
            "p_wall",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 6,
            maxHealth = 6,
            keywords = emptySet()
        )

        // 1. Zed (3|2 Quick Attack) dies against 4|6 wall -> Zed stays back
        val unsafeAttackState = testBaseState(
            enemyMana = 0,
            playerBoard = listOf(playerWall),
            enemyBoard = listOf(aiZed, aiFollower),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(enemyHasAttackToken = true, consecutivePasses = 1)
        val afterUnsafeAttack = EnemyAIController.executeTurn(unsafeAttackState)
        assertFalse("Zed must not attack into lethal 4|6 wall", afterUnsafeAttack.attackingUnitIds.contains("e_zed"))

        // 2. Bot uses Prismatic Barrier on stack to save low-stat Champion Zed from Mystic Shot
        val stackThreatState = testBaseState(
            enemyMana = 2,
            enemyBoard = listOf(aiZed, aiFollower),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            spellStack = listOf(
                SpellStackEntry("s_ms", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "e_zed")
            ),
            phase = CombatPhase.SPELL_STACK_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterSaveZed = EnemyAIController.executeTurn(stackThreatState)
        assertTrue(
            "Bot must cast Prismatic Barrier to rescue Zed from Mystic Shot",
            afterSaveZed.enemyBoard.first { it.instanceId == "e_zed" }.hasBarrier
        )

        // 3. Proactively casting Barrier on Zed when Zed needs Barrier to attack safely into 4|6 wall
        val barrierEnablesChampAttack = testBaseState(
            enemyMana = 2,
            playerBoard = listOf(playerWall),
            enemyBoard = listOf(aiZed),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(enemyHasAttackToken = true)
        val afterEnableBarrier = EnemyAIController.executeTurn(barrierEnablesChampAttack)
        assertTrue(
            "Bot may spend Prismatic Barrier proactively on its Champion to unlock a safe attack",
            afterEnableBarrier.enemyBoard.single().hasBarrier
        )
        val afterChampedAttack = EnemyAIController.executeTurn(afterEnableBarrier)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterChampedAttack.phase)
        assertTrue(afterChampedAttack.attackingUnitIds.contains("e_zed"))
        assertEquals(2, afterChampedAttack.attackingUnitIds.size)

        // 3b. Protective spell (Prismatic Barrier) is reserved rather than cast proactively on a follower while a Champion is on board
        val reserveCheckState = testBaseState(
            enemyMana = 2,
            playerBoard = emptyList(),
            enemyBoard = listOf(aiZed, aiFollower),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(enemyHasAttackToken = false)
        val afterReserveCheck = EnemyAIController.executeTurn(reserveCheckState)
        assertTrue(
            "Bot must reserve Prismatic Barrier instead of burning it proactively on a follower when Zed is on board",
            afterReserveCheck.enemyBoard.none { it.hasBarrier } && afterReserveCheck.enemyHand.size == 1
        )

        // 4. Viego Despair must NEVER sacrifice bot's Champion unless immediate Nexus lethal
        val aiGarenBig = UnitOnBoard(
            "e_garen",
            CardCatalog.getCard("card_garen"),
            ownerIsPlayer = false,
            power = 8,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.REGENERATION)
        )
        val despairState = testBaseState(
            enemyMana = 4,
            enemyBoard = listOf(aiGarenBig),
            enemyHand = listOf(CardCatalog.getCard("card_despair")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(playerNexusHp = 20)
        val afterDespairCheck = EnemyAIController.executeTurn(despairState)
        assertTrue("Despair must not sacrifice AI Champion when non-lethal", afterDespairCheck.spellStack.isEmpty())
        assertEquals(1, afterDespairCheck.enemyHand.size)
    }
}
