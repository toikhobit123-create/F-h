package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.CombatStrikeType
import com.example.engine.EnemyAIController
import com.example.engine.OracleEyeSimulator
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.HandCardInstance
import com.example.model.ItemCategory
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.LocalizationRepository
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.RunState
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatRulesAndKeywordsUnitTest {

    @Test
    fun `new battle resets playerMaxMana and enemyMaxMana to match baseline capped at 10`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val anivia = CardCatalog.getChampion("champ_anivia")
        val star1Loadout = ChampionLoadout(
            championId = "champ_anivia",
            isUnlocked = true,
            starLevel = 1,
            championLevel = 1
        )
        val runState = RunState(
            runId = "run_reset_mana",
            adventureId = adv.id,
            championId = "champ_anivia",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = anivia.baseDeck
        )

        var firstBattle = CombatEngine.createEncounter(runState, star1Loadout, adv, node)
        assertEquals(1, firstBattle.playerMaxMana)
        assertEquals(1, firstBattle.enemyMaxMana)

        // Advance first battle to Round 7 (7/7 mana)
        repeat(6) {
            firstBattle = CombatEngine.advanceToNextRound(firstBattle, mutableListOf())
        }
        assertEquals(7, firstBattle.playerMaxMana)
        assertEquals(7, firstBattle.enemyMaxMana)

        // Advance beyond Round 10 -> strictly capped at 10
        repeat(5) {
            firstBattle = CombatEngine.advanceToNextRound(firstBattle, mutableListOf())
        }
        assertEquals(10, firstBattle.playerMaxMana)
        assertEquals(10, firstBattle.enemyMaxMana)

        // Starting a fresh encounter resets playerMaxMana and enemyMaxMana to baseline (1 for 1★, 2 for 2★)
        val freshBattle = CombatEngine.createEncounter(runState, star1Loadout, adv, node)
        assertEquals(1, freshBattle.round)
        assertEquals(1, freshBattle.playerMana)
        assertEquals(1, freshBattle.playerMaxMana)
        assertEquals(1, freshBattle.enemyMana)
        assertEquals(1, freshBattle.enemyMaxMana)

        val star2Loadout = star1Loadout.copy(starLevel = 2)
        val star2Battle = CombatEngine.createEncounter(runState, star2Loadout, adv, node)
        assertEquals(2, star2Battle.playerMana)
        assertEquals(2, star2Battle.playerMaxMana)
    }

    @Test
    fun `bot attack round gives priority to AI first and blocks player attack declarations`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val playerUnit = UnitOnBoard(
            instanceId = "p_1",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val enemyUnit = UnitOnBoard(
            instanceId = "e_1",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = emptySet()
        )
        // Round 1 ends -> Round 2 is Bot's Attack Round (enemyHasAttackToken = true, priorityHolder = ENEMY)
        val round1End = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_garen",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 1,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 1,
            playerMaxMana = 1,
            enemyMana = 1,
            enemyMaxMana = 1,
            playerHasAttackToken = true,
            enemyHasAttackToken = false,
            playerBoard = listOf(playerUnit),
            enemyBoard = listOf(enemyUnit),
            playerDrawPile = listOf(
                HandCardInstance("hc_draw", CardCatalog.getCard("card_cithria"), effectiveCost = 1)
            ),
            enemyDrawPool = listOf(CardCatalog.getCard("card_cithria")),
            enemyHand = listOf(CardCatalog.getCard("card_cithria")),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            consecutivePasses = 1
        )

        var round2 = CombatEngine.passPriority(round1End)
        assertEquals(2, round2.round)
        assertFalse(round2.playerHasAttackToken)
        assertTrue(round2.enemyHasAttackToken)
        assertEquals(PriorityHolder.ENEMY, round2.priorityHolder)

        // Player cannot play cards or enter/toggle/commit attack while priorityHolder == ENEMY
        val playerHandCard = round2.playerHand.first()
        assertFalse(round2.canPlayCard(playerHandCard))
        assertEquals(round2, CombatEngine.enterAttackDeclaration(round2))

        // AI acts first on Bot Attack round (summons 1-cost unit -> passes priority to PLAYER)
        round2 = EnemyAIController.executeTurn(round2)
        assertEquals(2, round2.enemyBoard.size)
        assertEquals(PriorityHolder.PLAYER, round2.priorityHolder)

        // Player STILL cannot initiate an attack on Bot's attack round because playerHasAttackToken == false
        assertFalse(round2.playerHasAttackToken)
        val attemptedAttack = CombatEngine.enterAttackDeclaration(round2)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, attemptedAttack.phase)
        val forcedAttack = CombatEngine.toggleUnitAttack(
            round2.copy(phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE),
            "p_1"
        )
        assertTrue(forcedAttack.attackingUnitIds.isEmpty())
        val forcedCommit = CombatEngine.commitPlayerAttack(
            round2.copy(
                phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
                attackingUnitIds = listOf("p_1")
            )
        )
        assertEquals(CombatPhase.COMBAT_DECLARE_ATTACK_PHASE, forcedCommit.phase)
    }

    @Test
    fun `full bot attack to player block with burst spell and AI fast response resolves cleanly`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }

        val playerBlocker = UnitOnBoard(
            instanceId = "p_blk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = emptySet()
        )
        val enemyAttacker = UnitOnBoard(
            instanceId = "e_atk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val playerBarrierSpell = HandCardInstance(
            instanceId = "hc_bar",
            template = CardCatalog.getCard("card_prismatic_barrier"), // 2-cost Burst
            effectiveCost = 2
        )
        val playerFastSpell = HandCardInstance(
            instanceId = "hc_fast",
            template = CardCatalog.getCard("card_mystic_shot"), // 2-cost Fast
            effectiveCost = 2
        )

        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_garen",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 2,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 4,
            playerMaxMana = 4,
            enemyMana = 4,
            enemyMaxMana = 4,
            playerHasAttackToken = false,
            enemyHasAttackToken = true,
            playerInitiatedCombat = false,
            playerBoard = listOf(playerBlocker),
            enemyBoard = listOf(enemyAttacker),
            playerHand = listOf(playerBarrierSpell, playerFastSpell),
            playerDrawPile = listOf(
                HandCardInstance("hc_draw", CardCatalog.getCard("card_cithria"), effectiveCost = 1)
            ),
            enemyHand = listOf(CardCatalog.getCard("card_mystic_shot")), // AI holds Fast burn spell
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )

        // 1. AI has Attack Token & priority -> AI declares attack with e_atk (4|4 vs 3|3)
        state = EnemyAIController.executeTurn(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertFalse(state.playerInitiatedCombat)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertEquals(listOf("e_atk"), state.attackingUnitIds)

        // 2. Player assigns blocker and casts Burst Prismatic Barrier (keeps priority on PLAYER)
        state = CombatEngine.assignPlayerBlocker(state, attackerId = "e_atk", blockerId = "p_blk")
        assertEquals(mapOf("e_atk" to "p_blk"), state.blockPairings)
        state = CombatEngine.playCardFromHand(state, "hc_bar")
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertTrue(state.playerBoard.single().hasBarrier)
        assertTrue(state.playerCastSpellInBlock)

        // 3. Player commits block -> passes priority back to AI to respond with Fast/Burst spells
        state = CombatEngine.commitPlayerBlock(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertTrue(state.blockCommitted)
        assertEquals(PriorityHolder.ENEMY, state.priorityHolder)

        // 4. AI casts Mystic Shot (2 dmg) to pop Barrier -> passes priority back to PLAYER
        state = EnemyAIController.executeTurn(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertEquals(1, state.spellStack.size)

        // 5. Player passes/commits on stack -> Mystic Shot pops Barrier, combat strikes trade (p_blk slain, e_atk drops to 1 HP), return to MAIN_ACTION_PHASE
        state = CombatEngine.commitPlayerBlock(state)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, state.phase)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertTrue(state.spellStack.isEmpty())
        assertFalse(state.blockCommitted)
        assertEquals(30, state.playerNexusHp)
        assertTrue(state.playerBoard.isEmpty())
        assertEquals(1, state.enemyBoard.single().health)
    }

    @Test
    fun `player attack with AI reactive fast spell gives player final response window before resolving`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }

        val playerAttacker = UnitOnBoard(
            instanceId = "p_atk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val enemyDefender = UnitOnBoard(
            instanceId = "e_def",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )

        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_garen",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 1,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 3,
            enemyMana = 4,
            enemyMaxMana = 4,
            playerHasAttackToken = true,
            enemyHasAttackToken = false,
            playerBoard = listOf(playerAttacker),
            enemyBoard = listOf(enemyDefender),
            enemyHand = listOf(CardCatalog.getCard("card_steel_tempest")), // 2-cost Fast stun
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_atk"),
            priorityHolder = PriorityHolder.PLAYER
        )

        state = CombatEngine.commitPlayerAttack(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertTrue(state.playerInitiatedCombat)
        assertEquals(PriorityHolder.ENEMY, state.priorityHolder)

        // AI assigns blocker AND casts Steel Tempest -> yields final response window to PLAYER
        state = EnemyAIController.executeTurn(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertTrue(state.playerInitiatedCombat)
        assertTrue(state.blockCommitted)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertEquals(1, state.spellStack.size)

        // Player clicks OK / passes -> resolves Steel Tempest (stuns p_atk) and resolves combat cleanly -> MAIN_ACTION_PHASE
        state = CombatEngine.passPriority(state)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, state.phase)
        assertTrue(state.spellStack.isEmpty())
        assertTrue(state.attackingUnitIds.isEmpty())
        assertEquals(20, state.enemyNexusHp)
        assertEquals(4, state.enemyBoard.single().health)
    }

    // --- PHẦN 1/3: LUỒNG GIAO TRANH, TỐC ĐỘ PHÉP VÀ PHẢN HỒI ---

    @Test
    fun `four spell speeds obey exact timing windows across main stack and combat`() {
        val burst = HandCardInstance("h_burst", CardCatalog.getCard("card_flash_freeze"), effectiveCost = 3)
        val fast = HandCardInstance("h_fast", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)
        val focus = HandCardInstance("h_focus", CardCatalog.getCard("card_time_trick"), effectiveCost = 2)
        val slow = HandCardInstance("h_slow", CardCatalog.getCard("card_golden_aegis"), effectiveCost = 4)

        val mainEmpty = testBaseState(
            phase = CombatPhase.MAIN_ACTION_PHASE,
            playerHand = listOf(burst, fast, focus, slow)
        )
        assertTrue(mainEmpty.canPlayCard(burst))
        assertTrue(mainEmpty.canPlayCard(fast))
        assertTrue(mainEmpty.canPlayCard(focus))
        assertTrue(mainEmpty.canPlayCard(slow))

        val stackOpen = testBaseState(
            phase = CombatPhase.SPELL_STACK_PHASE,
            playerHand = listOf(burst, fast, focus, slow),
            spellStack = listOf(
                SpellStackEntry(
                    id = "st_1",
                    sourceIsPlayer = false,
                    card = CardCatalog.getCard("card_mystic_shot")
                )
            )
        )
        assertTrue(stackOpen.canPlayCard(burst))
        assertTrue(stackOpen.canPlayCard(fast))
        assertFalse(stackOpen.canPlayCard(focus))
        assertFalse(stackOpen.canPlayCard(slow))

        val declareAttack = testBaseState(phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE)
        assertTrue(declareAttack.canPlayCard(burst))
        assertTrue(declareAttack.canPlayCard(fast))
        assertFalse(declareAttack.canPlayCard(focus))
        assertFalse(declareAttack.canPlayCard(slow))

        val declareBlock = testBaseState(phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE)
        assertTrue(declareBlock.canPlayCard(burst))
        assertTrue(declareBlock.canPlayCard(fast))
        assertFalse(declareBlock.canPlayCard(focus))
        assertFalse(declareBlock.canPlayCard(slow))
    }

    @Test
    fun `burst spells resolve immediately can be chained consecutively and keep priority`() {
        val e1 = UnitOnBoard("e1", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val e2 = UnitOnBoard("e2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 5, health = 4, maxHealth = 4, keywords = emptySet())
        val b1 = HandCardInstance("hc_b1", CardCatalog.getCard("card_flash_freeze"), effectiveCost = 3)
        val b2 = HandCardInstance("hc_b2", CardCatalog.getCard("card_flash_freeze"), effectiveCost = 3)

        var state = testBaseState(
            playerMana = 8,
            enemyBoard = listOf(e1, e2),
            playerHand = listOf(b1, b2)
        )

        state = CombatEngine.playCardFromHand(state, "hc_b1", targetUnitId = "e1")
        assertTrue(state.spellStack.isEmpty())
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertTrue(state.enemyBoard.first { it.instanceId == "e1" }.isFrostbitten)
        assertEquals(5, state.playerMana)

        state = CombatEngine.playCardFromHand(state, "hc_b2", targetUnitId = "e2")
        assertTrue(state.spellStack.isEmpty())
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertTrue(state.enemyBoard.first { it.instanceId == "e2" }.isFrostbitten)
        assertEquals(2, state.playerMana)
    }

    @Test
    fun `each side can play at most one Fast spell per combat and counter resets next combat`() {
        val f1 = HandCardInstance("hc_f1", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)
        val f2 = HandCardInstance("hc_f2", CardCatalog.getCard("card_get_excited"), effectiveCost = 3)
        val atk = UnitOnBoard("p_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 3, maxHealth = 3, keywords = emptySet())
        val killable1 = UnitOnBoard("p_kill1", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val killable2 = UnitOnBoard("p_kill2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 1, health = 2, maxHealth = 2, keywords = emptySet())
        val eDef = UnitOnBoard("e_def", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 5, maxHealth = 5, keywords = emptySet())

        var state = testBaseState(
            playerMana = 10,
            playerBoard = listOf(atk, killable1, killable2),
            enemyBoard = listOf(eDef),
            playerHand = listOf(f1, f2),
            enemyHand = listOf(CardCatalog.getCard("card_mystic_shot"), CardCatalog.getCard("card_mystic_shot")),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_atk")
        )

        // Player casts 1st Fast spell during attack declaration
        state = CombatEngine.playCardFromHand(state, "hc_f1", targetUnitId = "e_def")
        assertTrue(state.playerFastSpellUsedInCombat)
        assertEquals(PriorityHolder.ENEMY, state.priorityHolder)
        assertEquals(1, state.spellStack.size)

        // AI responds with 1st Fast spell on stack
        state = EnemyAIController.executeTurn(state)
        assertTrue(state.enemyFastSpellUsedInCombat)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertEquals(2, state.spellStack.size)

        // Player CANNOT cast a 2nd Fast spell during this same combat
        assertFalse(state.canPlayCard(f2))
        val unchanged = CombatEngine.playCardFromHand(state, "hc_f2", targetUnitId = "ENEMY_NEXUS")
        assertEquals(2, unchanged.spellStack.size)

        // Pass to resolve stack -> stays in DECLARE_ATTACK with playerFastSpellUsedInCombat STILL true
        state = CombatEngine.passPriority(state)
        assertTrue(state.spellStack.isEmpty())
        assertEquals(CombatPhase.COMBAT_DECLARE_ATTACK_PHASE, state.phase)
        assertTrue(state.playerFastSpellUsedInCombat)
        assertFalse(state.canPlayCard(f2))

        // Commit attack -> AI blocks -> AI still blocked from casting a 2nd Fast spell in this combat
        state = CombatEngine.commitPlayerAttack(state)
        state = EnemyAIController.executeTurn(state)
        assertTrue(state.blockCommitted)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertTrue(state.spellStack.isEmpty()) // AI's 2nd Mystic Shot was blocked by enemyFastSpellUsedInCombat!
        assertFalse(state.canPlayCard(f2)) // Player's 2nd Fast spell still blocked in Step 4!

        // Finish combat -> returns to MAIN_ACTION_PHASE and resets Fast combat flags
        state = CombatEngine.passPriority(state)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, state.phase)
        assertFalse(state.playerFastSpellUsedInCombat)
        assertFalse(state.enemyFastSpellUsedInCombat)
    }

    @Test
    fun `phantom block rule blocks Nexus damage after blocker dies post-confirmation except Overwhelm`() {
        val normalAtk = UnitOnBoard(
            "p_norm",
            CardCatalog.getCard("card_boomcrew_rookie"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.IMPACT),
            impactStacks = 1
        )
        val overwhelmAtk = UnitOnBoard(
            "p_ovw",
            CardCatalog.getCard("card_ruthless_raider"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.OVERWHELM, Keyword.DOUBLE_ATTACK)
        )
        val blk1 = UnitOnBoard("e_b1", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = emptySet())
        val blk2 = UnitOnBoard("e_b2", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = emptySet())
        val mystic1 = HandCardInstance("hc_m1", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)
        val getExcited = HandCardInstance("hc_g2", CardCatalog.getCard("card_get_excited"), effectiveCost = 3)

        // Part A: Normal + Impact attacker whose blocker is killed in Step 4 deals 0 Nexus damage (no Impact either)
        var stateA = testBaseState(
            playerBoard = listOf(normalAtk),
            enemyBoard = listOf(blk1),
            playerHand = listOf(mystic1),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("p_norm"),
            blockPairings = mapOf("p_norm" to "e_b1"),
            confirmedBlockedAttackerIds = setOf("p_norm")
        )
        stateA = CombatEngine.playCardFromHand(stateA, "hc_m1", targetUnitId = "e_b1")
        stateA = EnemyAIController.executeTurn(stateA) // AI passes -> resolves Mystic Shot + finishes combat
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, stateA.phase)
        assertTrue(stateA.enemyBoard.isEmpty())
        assertEquals(20, stateA.enemyNexusHp) // Phantom block stopped both strike AND Impact!

        // Part B: Overwhelm + Double Attack attacker whose blocker is killed in Step 4 deals full 2x strike power (10)
        var stateB = testBaseState(
            playerBoard = listOf(overwhelmAtk),
            enemyBoard = listOf(blk2),
            playerHand = listOf(getExcited),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("p_ovw"),
            blockPairings = mapOf("p_ovw" to "e_b2"),
            confirmedBlockedAttackerIds = setOf("p_ovw")
        )
        stateB = CombatEngine.playCardFromHand(stateB, "hc_g2", targetUnitId = "e_b2")
        stateB = EnemyAIController.executeTurn(stateB)
        assertEquals(10, stateB.enemyNexusHp) // 20 - (5 * 2) = 10
    }

    @Test
    fun `recall obliterate capture and stun preserve ghost block only after block confirmation`() {
        val atk = UnitOnBoard("p_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val blk = UnitOnBoard("e_blk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 3, maxHealth = 3, keywords = emptySet())
        val captor = UnitOnBoard("p_cap", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 3, maxHealth = 3, keywords = emptySet())

        // Pre-confirmation (!blockCommitted): removal clears block -> attacker strikes Nexus
        val preConfirm = testBaseState(
            playerBoard = listOf(atk),
            enemyBoard = listOf(blk),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            playerInitiatedCombat = true,
            blockCommitted = false,
            attackingUnitIds = listOf("p_atk"),
            blockPairings = mapOf("p_atk" to "e_blk")
        )
        val preRecalled = CombatEngine.recallUnit(preConfirm, "e_blk", isEnemy = true, isSpell = true)
        assertTrue(preRecalled.blockPairings.isEmpty())
        assertTrue(preRecalled.confirmedBlockedAttackerIds.isEmpty())
        val resolvedPre = CombatEngine.finishPlayerAttackCombat(preRecalled)
        assertEquals(16, resolvedPre.enemyNexusHp)

        // Post-confirmation (blockCommitted = true): Recall / Obliterate / Capture / Stun all preserve wasBlocked = true
        val postConfirm = preConfirm.copy(
            playerBoard = listOf(atk, captor),
            blockCommitted = true,
            confirmedBlockedAttackerIds = setOf("p_atk")
        )

        val postRecall = CombatEngine.recallUnit(postConfirm, "e_blk", isEnemy = true, isSpell = true)
        assertEquals(20, CombatEngine.finishPlayerAttackCombat(postRecall).enemyNexusHp)
        assertTrue(postRecall.enemyHand.any { it.id == "card_cithria" })

        val postObliterate = CombatEngine.obliterateUnit(postConfirm, "e_blk", isEnemy = true, isSpell = true)
        assertEquals(20, CombatEngine.finishPlayerAttackCombat(postObliterate).enemyNexusHp)
        assertTrue(postObliterate.enemyGraveyard.isEmpty())

        val postCapture = CombatEngine.captureUnit(postConfirm, "p_cap", captorIsPlayer = true, targetId = "e_blk", targetIsEnemy = true, isSpell = true)
        assertEquals(20, CombatEngine.finishPlayerAttackCombat(postCapture).enemyNexusHp)
        // Killing captor releases e_blk back to enemy bench
        val captorSlain = CombatEngine.removeUnit(postCapture, "p_cap", isEnemy = false, logs = mutableListOf())
        assertTrue(captorSlain.enemyBoard.any { it.instanceId == "e_blk" })

        val postStun = CombatEngine.stunUnit(postConfirm, "e_blk", isEnemy = true, isSpell = true)
        assertEquals(20, CombatEngine.finishPlayerAttackCombat(postStun).enemyNexusHp)
    }

    @Test
    fun `attacker killed or stunned before strike deals zero Nexus damage and blocker deals zero Nexus damage`() {
        val atk = UnitOnBoard("e_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 5, health = 2, maxHealth = 2, keywords = emptySet())
        val blk = UnitOnBoard("p_blk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val mystic = HandCardInstance("hc_m", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)

        var stateKill = testBaseState(
            playerBoard = listOf(blk),
            enemyBoard = listOf(atk),
            playerHand = listOf(mystic),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = false,
            blockCommitted = false,
            attackingUnitIds = listOf("e_atk"),
            blockPairings = mapOf("e_atk" to "p_blk")
        )
        stateKill = CombatEngine.playCardFromHand(stateKill, "hc_m", targetUnitId = "e_atk")
        stateKill = EnemyAIController.executeTurn(stateKill) // AI passes -> Mystic Shot kills e_atk
        stateKill = CombatEngine.commitPlayerBlock(stateKill)
        stateKill = EnemyAIController.executeTurn(stateKill)
        assertEquals(30, stateKill.playerNexusHp)
        assertEquals(20, stateKill.enemyNexusHp) // Blocker never deals Nexus damage
    }

    @Test
    fun `scenario 5D AI responds to Fast damage spell on blocker with Burst Barrier and saves blocker`() {
        val atk = UnitOnBoard("p_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 1, health = 4, maxHealth = 4, keywords = emptySet())
        val blk = UnitOnBoard("e_blk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 2, maxHealth = 2, keywords = emptySet())
        val mystic = HandCardInstance("hc_m", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)

        var state = testBaseState(
            playerBoard = listOf(atk),
            enemyBoard = listOf(blk),
            playerHand = listOf(mystic),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("p_atk"),
            blockPairings = mapOf("p_atk" to "e_blk"),
            confirmedBlockedAttackerIds = setOf("p_atk")
        )

        state = CombatEngine.playCardFromHand(state, "hc_m", targetUnitId = "e_blk")
        assertEquals(PriorityHolder.ENEMY, state.priorityHolder)

        // AI casts Prismatic Barrier (Burst) targeting e_blk, keeping priority, then passes to resolve Mystic Shot
        state = EnemyAIController.executeTurn(state)
        assertTrue(state.enemyBoard.single().hasBarrier)
        state = EnemyAIController.executeTurn(state)
        // Barrier absorbed the 2-dmg Mystic Shot -> e_blk then took 1 combat strike damage from p_atk and survives with 1 HP!
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, state.phase)
        assertEquals(1, state.enemyBoard.size)
        assertEquals(1, state.enemyBoard.single().health)
        assertFalse(state.enemyBoard.single().hasBarrier)
    }

    @Test
    fun `scenario 5E SpellShield blocks one targeted spell across damage stun frostbite recall and single combat`() {
        val shielded = UnitOnBoard(
            "e_ss",
            CardCatalog.getCard("card_aurelion_sol"),
            ownerIsPlayer = false,
            power = 8,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )
        val ally = UnitOnBoard("p_a", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 5, maxHealth = 5, keywords = emptySet())
        val mystic = HandCardInstance("hc_m", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)
        val frost = HandCardInstance("hc_fr", CardCatalog.getCard("card_flash_freeze"), effectiveCost = 3)
        val singleCombat = HandCardInstance("hc_sc", CardCatalog.getCard("card_single_combat"), effectiveCost = 2)

        var state = testBaseState(
            playerMana = 10,
            playerBoard = listOf(ally),
            enemyBoard = listOf(shielded),
            playerHand = listOf(mystic, frost, singleCombat)
        )

        // 1st spell (Flash Freeze Burst) pops SpellShield without frostbiting
        state = CombatEngine.playCardFromHand(state, "hc_fr", targetUnitId = "e_ss")
        assertFalse(state.enemyBoard.single().hasSpellShield)
        assertFalse(state.enemyBoard.single().isFrostbitten)

        // 2nd spell (Mystic Shot Fast) hits cleanly for 2 damage (8 -> 6 HP)
        state = CombatEngine.playCardFromHand(state, "hc_m", targetUnitId = "e_ss")
        state = EnemyAIController.executeTurn(state)
        assertEquals(6, state.enemyBoard.single().health)

        // Fresh SpellShield unit blocks Single Combat entirely (neither unit strikes!)
        val shielded2 = shielded.copy(instanceId = "e_ss2", hasSpellShield = true)
        var state2 = testBaseState(
            playerMana = 10,
            playerBoard = listOf(ally),
            enemyBoard = listOf(shielded2),
            playerHand = listOf(singleCombat)
        )
        state2 = CombatEngine.playCardFromHand(state2, "hc_sc", targetUnitId = "p_a|e_ss2")
        state2 = EnemyAIController.executeTurn(state2)
        assertFalse(state2.enemyBoard.single().hasSpellShield)
        assertEquals(5, state2.playerBoard.single().health)
        assertEquals(8, state2.enemyBoard.single().health)
    }

    @Test
    fun `scenario 5F stack resolves LIFO and fizzles when target left play`() {
        val ally = UnitOnBoard("p_a", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val enemy = UnitOnBoard("e_t", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val mysticOnEnemy = HandCardInstance("hc_p1", CardCatalog.getCard("card_mystic_shot"), effectiveCost = 2)
        val barrierOnEnemy = HandCardInstance("hc_p2", CardCatalog.getCard("card_prismatic_barrier"), effectiveCost = 2)

        var state = testBaseState(
            playerBoard = listOf(ally),
            enemyBoard = listOf(enemy),
            playerHand = listOf(mysticOnEnemy, barrierOnEnemy),
            spellStack = listOf(
                SpellStackEntry("st_bot", sourceIsPlayer = false, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "p_a"),
                SpellStackEntry("st_top", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "e_t")
            ),
            phase = CombatPhase.SPELL_STACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            lastStackCaster = PriorityHolder.PLAYER
        )

        // Burst Barrier resolves immediately BEFORE stack resolves, saving p_a from bottom Mystic Shot!
        state = CombatEngine.playCardFromHand(state, "hc_p2", targetUnitId = "p_a")
        assertTrue(state.playerBoard.single().hasBarrier)

        // Resolve stack LIFO: st_top kills e_t; st_bot pops p_a's Barrier -> p_a survives!
        state = CombatEngine.resolveSpellStack(state)
        assertTrue(state.enemyBoard.isEmpty())
        assertEquals(1, state.playerBoard.size)
        assertEquals(2, state.playerBoard.single().health)
        assertFalse(state.playerBoard.single().hasBarrier)

        // Fizzle test: spell targeting missing unit logs fizzle and deals no damage
        val fizzleState = testBaseState(
            playerBoard = listOf(ally),
            enemyBoard = emptyList(),
            spellStack = listOf(
                SpellStackEntry("st_f", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "missing_id")
            ),
            phase = CombatPhase.SPELL_STACK_PHASE
        )
        val afterFizzle = CombatEngine.resolveSpellStack(fizzleState)
        assertEquals(20, afterFizzle.enemyNexusHp)
        assertTrue(afterFizzle.combatLog.any { it.contains("vô hiệu") })
    }

    @Test
    fun `concussive palm during block response summons Tail of the Dragon onto bench not as blocker`() {
        val atk = UnitOnBoard("e_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 3, maxHealth = 3, keywords = emptySet())
        val otherEnemy = UnitOnBoard("e_other", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val palm = HandCardInstance("hc_palm", CardCatalog.getCard("card_concussive_palm"), effectiveCost = 4)

        var state = testBaseState(
            playerMana = 4,
            playerBoard = emptyList(),
            enemyBoard = listOf(atk, otherEnemy),
            playerHand = listOf(palm),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = false,
            blockCommitted = false,
            attackingUnitIds = listOf("e_atk")
        )

        state = CombatEngine.playCardFromHand(state, "hc_palm", targetUnitId = "e_other")
        state = EnemyAIController.executeTurn(state) // AI passes -> resolves Concussive Palm
        // Tail of the Dragon summoned onto playerBench, NOT auto-assigned to block e_atk
        assertEquals(1, state.playerBoard.size)
        assertEquals("card_tail_of_the_dragon", state.playerBoard.single().template.id)
        assertTrue(state.blockPairings.isEmpty())
    }

    @Test
    fun `challenger locks forced blocker across attack commit and prevents manual blocker removal`() {
        val challenger = UnitOnBoard("p_chal", CardCatalog.getCard("card_laurent_protege"), ownerIsPlayer = true, power = 2, health = 4, maxHealth = 4, keywords = setOf(Keyword.CHALLENGER))
        val weakEnemy = UnitOnBoard("e_weak", CardCatalog.getCard("card_sumpworks_mapper"), ownerIsPlayer = false, power = 1, health = 1, maxHealth = 1, keywords = setOf(Keyword.ELUSIVE))
        val bigEnemy = UnitOnBoard("e_big", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())

        var state = testBaseState(
            playerBoard = listOf(challenger),
            enemyBoard = listOf(weakEnemy, bigEnemy),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_chal")
        )

        state = CombatEngine.selectChallengerAttacker(state, "p_chal")
        assertEquals("p_chal", state.selectedAttackerForChallenger)
        state = CombatEngine.assignChallengerTarget(state, "p_chal", "e_weak")
        assertEquals(mapOf("p_chal" to "e_weak"), state.challengedPairings)

        state = CombatEngine.commitPlayerAttack(state)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, state.phase)
        assertEquals(mapOf("p_chal" to "e_weak"), state.blockPairings)
        assertTrue(state.lockedBlockAttackerIds.contains("p_chal"))

        // AI block declaration preserves locked Challenger block (even though e_weak is Elusive!)
        state = EnemyAIController.executeTurn(state)
        assertEquals("e_weak", state.blockPairings["p_chal"])

        // Resolve Step 4 -> p_chal slays e_weak
        state = CombatEngine.passPriority(state)
        assertFalse(state.enemyBoard.any { it.instanceId == "e_weak" })
    }

    // --- PHẦN 2/3: TỪ KHÓA TẤN CÔNG, PHÒNG THỦ VÀ SÁT THƯƠNG ---

    @Test
    fun `part 2 3 quick double attack overwhelm barrier tough combinations resolve accurately`() {
        val qaOw = UnitOnBoard(
            "p_qa_ow",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 5,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.QUICK_ATTACK, Keyword.OVERWHELM)
        )
        val toughBlk = UnitOnBoard(
            "e_tough",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 4,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.TOUGH)
        )
        // Quick Attack + Overwhelm (5 power) vs Tough (2 HP -> lethalNeeded = 3):
        // Blocker dies in First Strike (deals 0 back), Nexus takes 5 - 3 = 2!
        val qaState = testBaseState(
            playerBoard = listOf(qaOw),
            enemyBoard = listOf(toughBlk),
            attackingUnitIds = listOf("p_qa_ow"),
            blockPairings = mapOf("p_qa_ow" to "e_tough")
        )
        val afterQaOw = CombatEngine.resolveCombatResolution(qaState, playerIsAttacking = true, logs = mutableListOf())
        assertEquals(18, afterQaOw.enemyNexusHp)
        assertEquals(3, afterQaOw.playerBoard.single().health)
        assertTrue(afterQaOw.enemyBoard.isEmpty())

        // Double Attack + Quick Attack still strikes twice (not 3 times); without Overwhelm, hit 2 hits nothing after blocker dies
        val daNoOw = UnitOnBoard(
            "p_da",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.DOUBLE_ATTACK, Keyword.QUICK_ATTACK)
        )
        val chumpBlk = UnitOnBoard("e_chump", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = emptySet())
        val afterDaNoOw = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(daNoOw),
                enemyBoard = listOf(chumpBlk),
                attackingUnitIds = listOf("p_da"),
                blockPairings = mapOf("p_da" to "e_chump")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(20, afterDaNoOw.enemyNexusHp)
        assertEquals(4, afterDaNoOw.playerBoard.single().health)

        // Double Attack + Impact unblocked strikes twice -> (4 + 1) * 2 = 10 Nexus damage (never 3 strikes with QA+DA)
        val daQaImpact = daNoOw.copy(
            keywords = setOf(Keyword.DOUBLE_ATTACK, Keyword.QUICK_ATTACK, Keyword.IMPACT),
            impactStacks = 1
        )
        val afterUnblockedDa = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(daQaImpact),
                enemyBoard = emptyList(),
                attackingUnitIds = listOf("p_da"),
                blockPairings = emptyMap()
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(10, afterUnblockedDa.enemyNexusHp)

        // Overwhelm (6 power) vs Barrier (3 HP) & Tough+Barrier (3 HP): Barrier absorbs 3, Overwhelm deals 6 - 3 = 3 to Nexus
        val owAtk = UnitOnBoard("p_ow", CardCatalog.getCard("card_wild_mystics"), ownerIsPlayer = true, power = 6, health = 4, maxHealth = 4, keywords = setOf(Keyword.OVERWHELM))
        val barToughBlk = UnitOnBoard(
            "e_bt",
            CardCatalog.getCard("card_brightsteel_protector"),
            ownerIsPlayer = false,
            power = 2,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.BARRIER, Keyword.TOUGH),
            hasBarrier = true
        )
        val afterOwBar = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(owAtk),
                enemyBoard = listOf(barToughBlk),
                attackingUnitIds = listOf("p_ow"),
                blockPairings = mapOf("p_ow" to "e_bt")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(17, afterOwBar.enemyNexusHp)
        val survivingBlk = afterOwBar.enemyBoard.single()
        assertEquals(3, survivingBlk.health)
        assertFalse(survivingBlk.hasBarrier)
    }

    @Test
    fun `part 2 3 fearsome brash elusive sharpsight challenger and vulnerable blocking rules work`() {
        val elusiveAtk = UnitOnBoard("e_elu", CardCatalog.getCard("card_sumpworks_mapper"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = setOf(Keyword.ELUSIVE))
        val fearsomeAtk = UnitOnBoard("e_fear", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 3, maxHealth = 3, keywords = setOf(Keyword.FEARSOME))
        val brashAtk = UnitOnBoard("e_brash", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 3, maxHealth = 3, keywords = setOf(Keyword.BRASH))

        val normal22 = UnitOnBoard("p_22", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val sharpsight13 = UnitOnBoard("p_ss", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 1, health = 3, maxHealth = 3, keywords = setOf(Keyword.SHARPSIGHT))
        val brashCapable33 = UnitOnBoard("p_33", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 3, maxHealth = 3, keywords = emptySet())
        val cantBlock = UnitOnBoard("p_cb", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 5, health = 5, maxHealth = 5, keywords = setOf(Keyword.CANT_BLOCK))
        val immobile = UnitOnBoard("p_imm", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 4, health = 4, maxHealth = 4, keywords = setOf(Keyword.IMMOBILE))

        assertFalse(normal22.canBlockAttacker(elusiveAtk))
        assertTrue(sharpsight13.canBlockAttacker(elusiveAtk))
        assertFalse(normal22.canBlockAttacker(fearsomeAtk))
        assertTrue(brashCapable33.canBlockAttacker(fearsomeAtk))
        assertFalse(normal22.canBlockAttacker(brashAtk))
        assertTrue(sharpsight13.canBlockAttacker(brashAtk))
        assertFalse(cantBlock.canBlock)
        assertFalse(immobile.canAttack)
        assertFalse(immobile.canBlock)

        // Vulnerable enemy with Can't Block + Elusive can still be pulled by a normal (non-Challenger) attacker!
        val nonChallengerAtk = UnitOnBoard("p_norm", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 3, maxHealth = 3, keywords = emptySet())
        val vulnEnemy = UnitOnBoard(
            "e_vuln",
            CardCatalog.getCard("card_sumpworks_mapper"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.VULNERABLE, Keyword.ELUSIVE, Keyword.CANT_BLOCK)
        )
        var state = testBaseState(
            playerBoard = listOf(nonChallengerAtk),
            enemyBoard = listOf(vulnEnemy),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_norm")
        )
        state = CombatEngine.selectChallengerAttacker(state, "p_norm")
        assertEquals("p_norm", state.selectedAttackerForChallenger)
        state = CombatEngine.assignChallengerTarget(state, "p_norm", "e_vuln")
        state = CombatEngine.commitPlayerAttack(state)
        assertEquals(mapOf("p_norm" to "e_vuln"), state.blockPairings)
        assertTrue(state.lockedBlockAttackerIds.contains("p_norm"))

        // AI attack uses Challenger / Vulnerable to lock player blockers cleanly
        val aiChal = UnitOnBoard("e_chal", CardCatalog.getCard("card_laurent_protege"), ownerIsPlayer = false, power = 4, health = 5, maxHealth = 5, keywords = setOf(Keyword.CHALLENGER))
        val playerWeak = UnitOnBoard("p_w", CardCatalog.getCard("card_sumpworks_mapper"), ownerIsPlayer = true, power = 2, health = 2, maxHealth = 2, keywords = setOf(Keyword.ELUSIVE))
        val aiAtkState = testBaseState(
            playerBoard = listOf(playerWeak),
            enemyBoard = listOf(aiChal),
            playerHasAttackToken = false,
            playerInitiatedCombat = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterAiDecl = EnemyAIController.executeTurn(aiAtkState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterAiDecl.phase)
        assertEquals(mapOf("e_chal" to "p_w"), afterAiDecl.blockPairings)
        assertTrue(afterAiDecl.lockedBlockAttackerIds.contains("e_chal"))
        // Player cannot remove a Challenger-locked blocker
        val afterRemoveAttempt = CombatEngine.removePlayerBlocker(afterAiDecl, "e_chal")
        assertEquals("p_w", afterRemoveAttempt.blockPairings["e_chal"])
    }

    @Test
    fun `part 2 3 formidable frostbite buffs and lifesteal barrier fury combinations work`() {
        // Formidable + Frostbite: Frostbite drops Power to 0, but Formidable still strikes using Health!
        val formUnit = UnitOnBoard(
            "p_form",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.FORMIDABLE)
        )
        var state = testBaseState(playerBoard = listOf(formUnit))
        state = CombatEngine.frostbiteUnit(state, "p_form", isEnemy = false, isSpell = false)
        val frozenForm = state.playerBoard.single()
        assertEquals(0, frozenForm.effectivePower)
        assertEquals(5, frozenForm.strikePower)

        // Buffing a Frostbitten unit raises effectivePower back above 0 during the same round, and Frostbite clears at round end
        val buffedFrozen = CombatEngine.applySpirit(state, "p_form", isEnemy = false, stacks = 2).playerBoard.single()
        assertEquals(2, buffedFrozen.effectivePower) // 4 + 2 - 4 = 2
        assertEquals(7, buffedFrozen.strikePower) // Formidable uses 7 health
        val nextRoundState = CombatEngine.advanceToNextRound(state.copy(playerBoard = listOf(buffedFrozen)), mutableListOf())
        assertEquals(6, nextRoundState.playerBoard.single().effectivePower) // Frostbite expired, +2|+2 Spirit remains

        // Lifesteal vs Barrier deals 0 actual damage -> heals 0; Lifesteal+Overwhelm heals for Nexus overflow
        val lsAtk = UnitOnBoard("p_ls", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 5, health = 4, maxHealth = 4, keywords = setOf(Keyword.LIFESTEAL))
        val barBlk = UnitOnBoard("e_bar", CardCatalog.getCard("card_brightsteel_protector"), ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = setOf(Keyword.BARRIER), hasBarrier = true)
        val afterLsBlocked = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(lsAtk),
                enemyBoard = listOf(barBlk),
                attackingUnitIds = listOf("p_ls"),
                blockPairings = mapOf("p_ls" to "e_bar")
            ).copy(playerNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(20, afterLsBlocked.playerNexusHp) // 0 damage dealt through Barrier -> 0 heal

        val lsOwAtk = lsAtk.copy(keywords = setOf(Keyword.LIFESTEAL, Keyword.OVERWHELM))
        val afterLsOw = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(lsOwAtk),
                enemyBoard = listOf(barBlk),
                attackingUnitIds = listOf("p_ls"),
                blockPairings = mapOf("p_ls" to "e_bar")
            ).copy(playerNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(17, afterLsOw.enemyNexusHp) // 5 - 2 = 3 Overwhelm damage to Enemy Nexus
        assertEquals(23, afterLsOw.playerNexusHp) // Lifesteal heals for actual 3 Nexus damage dealt!

        // Lifesteal + Fury on Single Combat non-combat strike triggers both heal & Fury +1|+1
        val lsFuryAlly = UnitOnBoard("p_lsf", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 4, health = 5, maxHealth = 5, keywords = setOf(Keyword.LIFESTEAL, Keyword.FURY))
        val weakEnemy = UnitOnBoard("e_w", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 3, maxHealth = 3, keywords = emptySet())
        val singleCombat = HandCardInstance("hc_sc", CardCatalog.getCard("card_single_combat"), effectiveCost = 2)
        var scState = testBaseState(
            playerBoard = listOf(lsFuryAlly),
            enemyBoard = listOf(weakEnemy),
            playerHand = listOf(singleCombat)
        ).copy(playerNexusHp = 20)
        scState = CombatEngine.playCardFromHand(scState, "hc_sc", targetUnitId = "p_lsf|e_w")
        scState = EnemyAIController.executeTurn(scState)
        assertEquals(24, scState.playerNexusHp) // Lifesteal heals 4 on Single Combat strike!
        val survivor = scState.playerBoard.single()
        assertEquals(5, survivor.power) // Fury +1|+1
        assertEquals(4, survivor.health) // 5 - 2 + 1 = 4
    }

    @Test
    fun `part 2 3 spellshield multi target deathless revival and silence work properly`() {
        // Multi-target spell (Wings of the Cryophoenix): Enemy SpellShield blocks it; Ally SpellShield is NOT popped by own spell!
        val allySS = UnitOnBoard("p_ss", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 5, maxHealth = 5, keywords = setOf(Keyword.SPELLSHIELD), hasSpellShield = true)
        val enemySS = UnitOnBoard("e_ss", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 4, maxHealth = 4, keywords = setOf(Keyword.SPELLSHIELD), hasSpellShield = true)
        val enemyNoSS = UnitOnBoard("e_no", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 5, maxHealth = 5, keywords = emptySet())
        val wings = HandCardInstance("hc_w", CardCatalog.getCard("card_wings_of_cryophoenix"), effectiveCost = 7)

        var multiState = testBaseState(
            playerBoard = listOf(allySS),
            enemyBoard = listOf(enemySS, enemyNoSS),
            playerHand = listOf(wings)
        )
        multiState = CombatEngine.playCardFromHand(multiState, "hc_w")
        multiState = EnemyAIController.executeTurn(multiState)
        assertTrue(multiState.playerBoard.single().hasSpellShield) // Allied spell did NOT break own SpellShield
        assertEquals(1, multiState.playerBoard.single().health) // Non-champion ally took 4 Wings dmg (5 -> 1)
        val postEnemySS = multiState.enemyBoard.first { it.instanceId == "e_ss" }
        assertFalse(postEnemySS.hasSpellShield)
        assertEquals(4, postEnemySS.health) // Blocked Wings damage
        assertEquals(1, multiState.enemyBoard.first { it.instanceId == "e_no" }.health) // Unshielded enemy took 4 dmg (5 -> 1)

        // Deathless + Double Attack: hit 1 kills enemy -> revives with NEW instanceId, 1 HP, Stunned, no Deathless; hit 2 does NOT strike revived unit & counts as death for Fury/Hallowed
        val daFuryAtk = UnitOnBoard("p_daf", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 5, maxHealth = 5, keywords = setOf(Keyword.DOUBLE_ATTACK, Keyword.FURY))
        val deathlessBlk = UnitOnBoard("e_dl", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = setOf(Keyword.DEATHLESS), hasDeathless = true)
        val afterDeathlessCombat = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(daFuryAtk),
                enemyBoard = listOf(deathlessBlk),
                attackingUnitIds = listOf("p_daf"),
                blockPairings = mapOf("p_daf" to "e_dl")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        val revived = afterDeathlessCombat.enemyBoard.single()
        assertFalse(revived.instanceId == "e_dl") // New instanceId on Deathless revival
        assertEquals(1, revived.health)
        assertTrue(revived.isStunned)
        assertFalse(revived.hasDeathless)
        assertEquals(4, afterDeathlessCombat.playerBoard.single().power) // Fury triggered on Deathless death!

        // Silence removes keywords, buffs, Frostbite, Stun, Gloom, caps HP to base MaxHealth while preserving damage, and releases Captured units
        val capturedAlly = UnitOnBoard("p_cap", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 2, health = 2, maxHealth = 2, keywords = emptySet())
        val buffedCaptor = UnitOnBoard(
            "e_boss",
            CardCatalog.getCard("card_cithria"), // Base 2|2
            ownerIsPlayer = false,
            power = 7,
            health = 5, // Base maxHealth is 2 -> capped to 2
            maxHealth = 6,
            keywords = setOf(Keyword.ELUSIVE, Keyword.TOUGH, Keyword.OVERWHELM),
            isFrostbitten = true,
            frostbiteReduction = 7,
            isStunned = true,
            gloomStacks = 2,
            capturedUnits = listOf(capturedAlly)
        )
        val afterSilence = CombatEngine.silenceUnit(
            testBaseState(enemyBoard = listOf(buffedCaptor)),
            "e_boss",
            isEnemy = true,
            isSpell = false
        )
        val silencedUnit = afterSilence.enemyBoard.single()
        assertTrue(silencedUnit.isSilenced)
        assertEquals(2, silencedUnit.effectivePower) // Base power 2, Frostbite & Gloom cleared
        assertEquals(2, silencedUnit.maxHealth)
        assertEquals(2, silencedUnit.health)
        assertFalse(silencedUnit.isStunned)
        assertFalse(silencedUnit.keywords.contains(Keyword.ELUSIVE))
        assertEquals(1, afterSilence.playerBoard.size) // Captured ally released!
    }

    @Test
    fun `part 2 3 ephemeral augment deep evolve fated lurk spirit gloom support scout work`() {
        // 1. Ephemeral + Quick Attack: kills blocker cleanly without dying in strike, THEN self-destructs immediately after striking;
        // a second non-striking Ephemeral ally on bench survives combat and dies at Round End
        val ephQa = UnitOnBoard(
            "p_eqh",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.EPHEMERAL, Keyword.QUICK_ATTACK)
        )
        val ephBench = UnitOnBoard(
            "p_ebh",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.EPHEMERAL)
        )
        val weakBlk = UnitOnBoard("e_w", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 2, maxHealth = 2, keywords = emptySet())
        var ephState = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(ephQa, ephBench),
                enemyBoard = listOf(weakBlk),
                attackingUnitIds = listOf("p_eqh"),
                blockPairings = mapOf("p_eqh" to "e_w")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        // Striker died immediately after striking via Ephemeral; bench Ephemeral survived combat
        assertEquals(listOf("p_ebh"), ephState.playerBoard.map { it.instanceId })
        ephState = CombatEngine.advanceToNextRound(ephState, mutableListOf())
        assertTrue(ephState.playerBoard.isEmpty()) // Bench Ephemeral died at Round End

        // 2. Augment only triggers on created cards, Fated triggers once per round on targeted ally (not in hand)
        val augFatedUnit = UnitOnBoard(
            "p_af",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.AUGMENT, Keyword.FATED)
        )
        val nonCreatedBarrier = HandCardInstance("hc_nc", CardCatalog.getCard("card_prismatic_barrier"), effectiveCost = 2, isCreated = false)
        val createdBarrier = HandCardInstance("hc_cr", CardCatalog.getCard("card_prismatic_barrier"), effectiveCost = 2, isCreated = true)
        var afState = testBaseState(
            playerBoard = listOf(augFatedUnit),
            playerHand = listOf(nonCreatedBarrier, createdBarrier)
        )
        afState = CombatEngine.playCardFromHand(afState, "hc_nc", targetUnitId = "p_af")
        // Non-created spell: Augment did NOT trigger, Fated DID trigger (+1|+1 -> 3|4)
        assertEquals(3, afState.playerBoard.single().power)
        assertEquals(4, afState.playerBoard.single().health)
        afState = CombatEngine.playCardFromHand(afState, "hc_cr", targetUnitId = "p_af")
        // Created spell: Augment triggers (+1|+0 -> 4|4), Fated already used this round -> no 2nd +1|+1!
        assertEquals(4, afState.playerBoard.single().power)
        assertEquals(4, afState.playerBoard.single().health)

        // 3. Deep (+3|+3 when deck <= 15) and Evolve (>= 6 unique sharable positive keywords, duplicates ignored)
        val deepEvolveCard = CardCatalog.getCard("card_cithria").copy(
            id = "test_deep_evolve",
            name = "Deep Evolver",
            cost = 2,
            basePower = 2,
            baseHealth = 2,
            keywords = setOf(Keyword.DEEP, Keyword.EVOLVE, Keyword.TOUGH, Keyword.FURY)
        )
        val fourKwAlly = UnitOnBoard(
            "p_4kw",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.OVERWHELM, Keyword.QUICK_ATTACK, Keyword.ELUSIVE, Keyword.CHALLENGER)
        )
        val deepDeck16 = List(16) { HandCardInstance("d_$it", CardCatalog.getCard("card_cithria"), effectiveCost = 1) }
        var deState = testBaseState(
            playerBoard = listOf(fourKwAlly),
            playerHand = listOf(HandCardInstance("hc_de", deepEvolveCard, effectiveCost = 2))
        ).copy(playerDrawPile = deepDeck16)
        deState = CombatEngine.playCardFromHand(deState, "hc_de")
        val spawnedBeforeDeep = deState.playerBoard.first { it.template.id == "test_deep_evolve" }
        // 6 unique sharable positive keywords seen (OVERWHELM, QUICK_ATTACK, ELUSIVE, CHALLENGER, TOUGH, FURY) -> Evolve +2|+2 triggered!
        // Deck has 16 cards -> Deep NOT triggered yet!
        assertTrue(spawnedBeforeDeep.hasEvolveBonusApplied)
        assertFalse(spawnedBeforeDeep.hasDeepBonusApplied)
        assertEquals(4, spawnedBeforeDeep.power)
        assertEquals(4, spawnedBeforeDeep.health)
        // Draw 1 card -> deck drops from 16 to 15 -> Deep triggers retroactively (+3|+3 -> 7|7)!
        deState = CombatEngine.drawPlayerCard(deState)
        val afterDeepDraw = deState.playerBoard.first { it.template.id == "test_deep_evolve" }
        assertTrue(afterDeepDraw.hasDeepBonusApplied)
        assertEquals(7, afterDeepDraw.power)
        assertEquals(7, afterDeepDraw.health)

        // 4. Lurk (once per round if top card has Lurk) + Support + Scout
        val lurkScoutCard = CardCatalog.getCard("card_cithria").copy(
            id = "test_lurk_scout",
            name = "Lurk Scout",
            cost = 2,
            basePower = 2,
            baseHealth = 3,
            keywords = setOf(Keyword.LURK, Keyword.SCOUT),
            subtype = "LURKER"
        )
        val supporterCard = CardCatalog.getCard("card_cithria").copy(
            id = "test_supporter",
            name = "Scout Supporter",
            cost = 2,
            basePower = 2,
            baseHealth = 3,
            keywords = setOf(Keyword.SUPPORT, Keyword.SCOUT),
            supportPowerBonus = 2,
            supportHealthBonus = 1,
            supportKeyword = Keyword.OVERWHELM
        )
        val leftSupporter = UnitOnBoard("p_sup", supporterCard, ownerIsPlayer = true, power = 2, health = 3, maxHealth = 3, keywords = setOf(Keyword.SUPPORT, Keyword.SCOUT))
        val rightLurker = UnitOnBoard("p_lrk", lurkScoutCard, ownerIsPlayer = true, power = 2, health = 3, maxHealth = 3, keywords = setOf(Keyword.LURK, Keyword.SCOUT))
        val lurkerInHand = HandCardInstance("hc_lurk_hand", lurkScoutCard, effectiveCost = 2)
        val lurkerOnTop = HandCardInstance("hc_lurk_top", lurkScoutCard, effectiveCost = 2)

        var comboState = testBaseState(
            playerBoard = listOf(leftSupporter, rightLurker),
            playerHand = listOf(lurkerInHand),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_sup", "p_lrk")
        ).copy(
            playerDrawPile = listOf(lurkerOnTop)
        )
        comboState = CombatEngine.commitPlayerAttack(comboState)
        // Lurk buffed rightLurker (+1 -> 3) & hand/deck; Support buffed rightLurker (+2|+1 + Overwhelm -> 5|4)!
        assertEquals(2, comboState.playerBoard.first { it.instanceId == "p_sup" }.power)
        val supportedLurker = comboState.playerBoard.first { it.instanceId == "p_lrk" }
        assertEquals(5, supportedLurker.power)
        assertEquals(4, supportedLurker.health)
        assertTrue(supportedLurker.keywords.contains(Keyword.OVERWHELM))
        assertEquals(0, comboState.playerHand.single().bonusPower)
        assertEquals(1, comboState.playerLurkBonus)
        // Finish Scout combat -> Player keeps Attack Token & returns to MAIN_ACTION_PHASE!
        comboState = CombatEngine.finishPlayerAttackCombat(comboState)
        assertTrue(comboState.playerHasAttackToken)
        assertTrue(comboState.scoutUsedThisRound)
        // Playing the hand Lurker after Lurk triggered applies +1 Lurk once (2 + 1 = 3, not 4)
        val afterSummonHandLurker = CombatEngine.playCardFromHand(
            comboState.copy(playerMana = 5),
            "hc_lurk_hand"
        )
        assertEquals(3, afterSummonHandLurker.playerBoard.first { it.template.id == "test_lurk_scout" && it.instanceId != "p_lrk" }.power)

        // Gloom (-1|-1 kills at 0 HP) & Support temporary buff expires at Round End
        val afterRoundEnd = CombatEngine.advanceToNextRound(comboState, mutableListOf())
        assertEquals(2, afterRoundEnd.playerBoard.first { it.instanceId == "p_sup" }.power)
        val lurkerPostRound = afterRoundEnd.playerBoard.first { it.instanceId == "p_lrk" }
        assertEquals(3, lurkerPostRound.power) // Lurk (+1) kept, Support (+2|+1, Overwhelm) expired!
        assertEquals(3, lurkerPostRound.health)
        assertFalse(lurkerPostRound.keywords.contains(Keyword.OVERWHELM))

        val afterGloom = CombatEngine.applyGloom(afterRoundEnd, "p_sup", isEnemy = false, stacks = 3)
        assertFalse(afterGloom.playerBoard.any { it.instanceId == "p_sup" }) // 3 HP - 3 Gloom = 0 -> died!
    }

    @Test
    fun `part 3 attack strike nexus strike impact distinction and garen two strike level up`() {
        // 1. Impact deals Nexus damage on Attack Strike, NOT Nexus Strike; unblocked/Overwhelm excess counts as Nexus Strike
        val impactAtk = UnitOnBoard(
            instanceId = "p_imp",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.IMPACT),
            impactStacks = 2
        )
        val sturdyBlk = UnitOnBoard(
            instanceId = "e_blk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 1,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )
        val afterBlockedImpact = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(impactAtk),
                enemyBoard = listOf(sturdyBlk),
                attackingUnitIds = listOf("p_imp"),
                blockPairings = mapOf("p_imp" to "e_blk")
            ).copy(enemyNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(18, afterBlockedImpact.enemyNexusHp) // Impact dealt 2 Nexus damage
        assertEquals(1, afterBlockedImpact.playerTotalStrikes)
        assertEquals(0, afterBlockedImpact.playerNexusStrikesCount) // Impact alone is NOT a Nexus Strike!

        // 2. Non-combat Strike (Single Combat): triggers Strike & Garen level-up on 2 strikes WITHOUT triggering Attack effects (Hallowed)
        val garen = UnitOnBoard(
            instanceId = "p_garen",
            template = CardCatalog.getCard("card_garen"), // 5|5, levels up on 2 strikes
            ownerIsPlayer = true,
            power = 5,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.REGENERATION)
        )
        val weakEnemy1 = UnitOnBoard("e_1", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        val weakEnemy2 = UnitOnBoard("e_2", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        val sc1 = HandCardInstance("hc_sc1", CardCatalog.getCard("card_single_combat"), effectiveCost = 2)
        val sc2 = HandCardInstance("hc_sc2", CardCatalog.getCard("card_single_combat"), effectiveCost = 2)

        var garenState = testBaseState(
            playerBoard = listOf(garen),
            enemyBoard = listOf(weakEnemy1, weakEnemy2),
            playerHand = listOf(sc1, sc2),
            playerMana = 10
        ).copy(round = 1)

        garenState = CombatEngine.playCardFromHand(garenState, "hc_sc1", targetUnitId = "p_garen|e_1")
        garenState = EnemyAIController.executeTurn(garenState)
        assertEquals(5, garenState.playerBoard.single().power)
        assertEquals(1, garenState.playerTotalStrikes)
        assertEquals(1, garenState.playerBoard.single().levelProgress)
        assertFalse(garenState.playerBoard.single().isLeveledUp)
        // Garen took 2 damage during strike 1 (5 -> 3 HP)
        assertEquals(3, garenState.playerBoard.single().health)

        // Strike 2 -> Garen reaches 2 strikes -> Levels up (+1|+1) while PRESERVING 2 damage taken!
        garenState = CombatEngine.playCardFromHand(garenState.copy(priorityHolder = PriorityHolder.PLAYER), "hc_sc2", targetUnitId = "p_garen|e_2")
        garenState = EnemyAIController.executeTurn(garenState)
        val leveledGaren = garenState.playerBoard.single()
        assertTrue(leveledGaren.isLeveledUp)
        assertEquals(6, leveledGaren.power)
        assertEquals(2, leveledGaren.health) // 5 - 2 (sc1) - 2 (sc2) + 1 (LevelUp) = 2 (4 total damage preserved on 6 maxHealth)
        assertEquals(6, leveledGaren.maxHealth)
    }

    @Test
    fun `part 3 drain barrier tough spellshield rally free attack and skill stack work accurately`() {
        val drainSpell = CardTemplate(
            id = "test_drain_3",
            name = "Hút Linh Hồn",
            region = Region.SHADOW_ISLES,
            type = CardType.SPELL,
            cost = 2,
            spellSpeed = SpellSpeed.FAST,
            description = "Hút Cạn 3.",
            effectType = CardEffectType.DRAIN,
            effectValue = 3
        )
        val barrierEnemy = UnitOnBoard("e_bar", CardCatalog.getCard("card_cithria"), false, 2, 4, 4, setOf(Keyword.BARRIER), hasBarrier = true)
        val toughEnemy = UnitOnBoard("e_tough", CardCatalog.getCard("card_cithria"), false, 2, 4, 4, setOf(Keyword.TOUGH))

        var drainState = testBaseState(
            enemyBoard = listOf(barrierEnemy, toughEnemy),
            playerHand = listOf(
                HandCardInstance("hc_d1", drainSpell, effectiveCost = 2),
                HandCardInstance("hc_d2", drainSpell, effectiveCost = 2)
            ),
            playerMana = 10
        ).copy(playerNexusHp = 20, playerMaxHp = 30)

        // 1. Drain vs Barrier -> 0 actual damage dealt -> 0 heal!
        drainState = CombatEngine.playCardFromHand(drainState, "hc_d1", targetUnitId = "e_bar")
        drainState = CombatEngine.resolveSpellStack(drainState)
        assertFalse(drainState.enemyBoard.first { it.instanceId == "e_bar" }.hasBarrier)
        assertEquals(4, drainState.enemyBoard.first { it.instanceId == "e_bar" }.health)
        assertEquals(20, drainState.playerNexusHp)

        // 2. Drain 3 vs Tough -> deals 2 actual damage -> heals +2 (20 -> 22)!
        drainState = CombatEngine.playCardFromHand(drainState.copy(priorityHolder = PriorityHolder.PLAYER), "hc_d2", targetUnitId = "e_tough")
        drainState = CombatEngine.resolveSpellStack(drainState)
        assertEquals(2, drainState.enemyBoard.first { it.instanceId == "e_tough" }.health)
        assertEquals(22, drainState.playerNexusHp)

        // 3. Skill enters stack and allows opponent Burst Barrier response before resolving
        val dmgSkill = CardTemplate(
            id = "test_skill_3",
            name = "Tia Năng Lượng",
            region = Region.DEMACIA,
            type = CardType.SPELL,
            cost = 0,
            spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ Năng. Gây 3 sát thương.",
            effectType = CardEffectType.DEAL_DAMAGE_ANY,
            effectValue = 3
        )
        var skillState = testBaseState(
            enemyBoard = listOf(UnitOnBoard("e_target", CardCatalog.getCard("card_cithria"), false, 2, 3, 3, emptySet())),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            enemyMana = 3
        )
        skillState = CombatEngine.queueSkillToStack(skillState, dmgSkill, sourceIsPlayer = true, targetUnitId = "e_target")
        assertEquals(CombatPhase.SPELL_STACK_PHASE, skillState.phase)
        assertEquals(PriorityHolder.ENEMY, skillState.priorityHolder)
        // AI responds with Burst Prismatic Barrier (keeps priority on Burst), then passes on stack to resolve LIFO
        skillState = EnemyAIController.executeTurn(skillState)
        assertTrue(skillState.enemyBoard.single().hasBarrier)
        skillState = EnemyAIController.executeTurn(skillState)
        assertTrue(skillState.spellStack.isEmpty())
        assertEquals(3, skillState.enemyBoard.single().health) // Barrier blocked the Skill!

        // 4. Free Attack starts combat WITHOUT requiring or consuming Attack Token, triggers Attack buffs,
        //    and Rally grants Attack Token afterward
        val freeAttackSpell = CardTemplate(
            id = "test_free_atk",
            name = "Xung Phong Tự Do",
            region = Region.DEMACIA,
            type = CardType.SPELL,
            cost = 1,
            spellSpeed = SpellSpeed.SLOW,
            description = "Đồng minh chỉ định Tấn Công Tự Do.",
            effectType = CardEffectType.FREE_ATTACK
        )
        val rallySpell = CardTemplate(
            id = "test_rally",
            name = "Hiệu Triệu Tập Hợp",
            region = Region.DEMACIA,
            type = CardType.SPELL,
            cost = 1,
            spellSpeed = SpellSpeed.FAST,
            description = "Tập Hợp.",
            effectType = CardEffectType.RALLY
        )
        val freeAlly = UnitOnBoard("p_free", CardCatalog.getCard("card_cithria"), true, 3, 3, 3, emptySet())
        var freeState = testBaseState(
            playerBoard = listOf(freeAlly),
            playerHand = listOf(
                HandCardInstance("hc_fa", freeAttackSpell, effectiveCost = 1),
                HandCardInstance("hc_rl", rallySpell, effectiveCost = 1)
            ),
            playerMana = 10
        ).copy(playerHasAttackToken = false, enemyNexusHp = 20)

        freeState = CombatEngine.playCardFromHand(freeState, "hc_fa", targetUnitId = "p_free")
        freeState = EnemyAIController.executeTurn(freeState) // AI passes on stack -> Free Attack launches
        assertTrue(freeState.isFreeAttack)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, freeState.phase)
        assertEquals(3, freeState.playerBoard.single().power)
        assertEquals(listOf("p_free"), freeState.attackingUnitIds)
        freeState = EnemyAIController.executeTurn(freeState) // AI commits 0 blockers
        freeState = CombatEngine.commitPlayerBlock(freeState) // Resolve combat
        assertEquals(17, freeState.enemyNexusHp)
        assertFalse(freeState.playerHasAttackToken) // Attack Token remained false!
        assertFalse(freeState.isFreeAttack)

        // Rally grants Attack Token
        freeState = CombatEngine.playCardFromHand(freeState.copy(priorityHolder = PriorityHolder.PLAYER), "hc_rl")
        freeState = CombatEngine.resolveSpellStack(freeState)
        assertTrue(freeState.playerHasAttackToken)
    }

    @Test
    fun `part 3 equipment lifecycle and dynamic left to right combat and leave play rules`() {
        // 1. Equipment attaches +2|+1 & Challenger; replacement returns old gear to hand; bearer Death & Recall return gear to hand; Silence strips gear
        val ally = UnitOnBoard("p_host", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
        val gear1 = CardCatalog.getCard("card_forged_blade") // +2|+1, Challenger
        val gear2 = CardTemplate(
            id = "test_gear_2",
            name = "Khiên Cổ Ngữ",
            region = Region.DEMACIA,
            type = CardType.EQUIPMENT,
            cost = 1,
            basePower = 1,
            baseHealth = 2,
            keywords = setOf(Keyword.TOUGH),
            description = "+1|+2 và Cứng Cáp."
        )
        var eqState = testBaseState(
            playerBoard = listOf(ally),
            playerHand = listOf(
                HandCardInstance("hc_g1", gear1, effectiveCost = 2),
                HandCardInstance("hc_g2", gear2, effectiveCost = 1)
            ),
            playerMana = 10
        )
        eqState = CombatEngine.playCardFromHand(eqState, "hc_g1", targetUnitId = "p_host")
        val equipped1 = eqState.playerBoard.single()
        assertEquals(4, equipped1.power)
        assertEquals(3, equipped1.health)
        assertTrue(equipped1.keywords.contains(Keyword.CHALLENGER))

        // Replace with gear2 -> returns gear1 to hand cleanly, stats swap cleanly (2+1=3 power, 2+2=4 health, Tough not Challenger)
        eqState = CombatEngine.playCardFromHand(eqState.copy(priorityHolder = PriorityHolder.PLAYER), "hc_g2", targetUnitId = "p_host")
        assertTrue(eqState.playerHand.any { it.template.id == "card_forged_blade" })
        val equipped2 = eqState.playerBoard.single()
        assertEquals(3, equipped2.power)
        assertEquals(4, equipped2.health)
        assertTrue(equipped2.keywords.contains(Keyword.TOUGH))
        assertFalse(equipped2.keywords.contains(Keyword.CHALLENGER))

        // Bearer killed -> gear2 returns to hand
        val afterKill = CombatEngine.removeUnit(eqState.copy(playerHand = emptyList()), "p_host", isEnemy = false, logs = mutableListOf())
        assertEquals(listOf("test_gear_2"), afterKill.playerHand.map { it.template.id })

        // Bearer recalled / obliterated / captured -> gear2 returns to hand cleanly without Last Breath
        val lbRallyItem = ItemTemplate(
            id = "test_lbr",
            name = "Cờ Tập Hợp",
            rarity = Rarity.RARE,
            category = ItemCategory.TRIGGER,
            description = "Trăn Trối: Tập Hợp.",
            onLastBreathRally = true
        )
        val unitWithLbAndGear = equipped2.copy(
            attachedItems = listOf(lbRallyItem)
        )
        val baseLeaveState = testBaseState(
            playerBoard = listOf(unitWithLbAndGear),
            enemyBoard = listOf(UnitOnBoard("e_cap", CardCatalog.getCard("card_cithria"), false, 4, 4, 4, emptySet())),
            attackingUnitIds = listOf("e_atk"),
            blockPairings = mapOf("e_atk" to "p_host")
        ).copy(
            confirmedBlockedAttackerIds = setOf("e_atk"),
            blockCommitted = true,
            playerHasAttackToken = false
        )

        val afterRecall = CombatEngine.recallUnit(baseLeaveState, "p_host", isEnemy = false, isSpell = false)
        assertEquals(setOf("card_cithria", "test_gear_2"), afterRecall.playerHand.map { it.template.id }.toSet())
        assertFalse(afterRecall.playerHasAttackToken) // Last Breath did NOT fire on Recall
        assertTrue(afterRecall.confirmedBlockedAttackerIds.contains("e_atk")) // wasBlocked preserved!

        val afterObliterate = CombatEngine.obliterateUnit(baseLeaveState, "p_host", isEnemy = false, isSpell = false)
        assertEquals(listOf("test_gear_2"), afterObliterate.playerHand.map { it.template.id })
        assertFalse(afterObliterate.playerHasAttackToken) // Last Breath did NOT fire on Obliterate
        assertTrue(afterObliterate.confirmedBlockedAttackerIds.contains("e_atk"))

        val afterCapture = CombatEngine.captureUnit(baseLeaveState, captorId = "e_cap", captorIsPlayer = false, targetId = "p_host", targetIsEnemy = false, isSpell = false)
        assertEquals(listOf("test_gear_2"), afterCapture.playerHand.map { it.template.id })
        assertFalse(afterCapture.playerHasAttackToken) // Last Breath did NOT fire on Capture
        assertTrue(afterCapture.confirmedBlockedAttackerIds.contains("e_atk"))

        // True death triggers Last Breath Rally
        val afterTrueDeath = CombatEngine.removeUnit(baseLeaveState, "p_host", isEnemy = false, logs = mutableListOf())
        assertTrue(afterTrueDeath.playerHasAttackToken)

        // Silence strips gear stats & keywords cleanly
        val afterSilence = CombatEngine.silenceUnit(baseLeaveState, "p_host", isEnemy = false, isSpell = false).playerBoard.single()
        assertNull(afterSilence.equippedGear)
        assertEquals(2, afterSilence.power)
        assertEquals(2, afterSilence.maxHealth)

        // 2. Dynamic left-to-right combat order: Pair 1 kills Frostbitten enemy -> Pair 2 loses Ashe 2★ Frostbite aura dynamically!
        val atk1 = UnitOnBoard("p_1", CardCatalog.getCard("card_cithria"), true, 2, 3, 3, emptySet())
        val atk2 = UnitOnBoard("p_2", CardCatalog.getCard("card_cithria"), true, 2, 3, 3, emptySet())
        val frzEnemy = UnitOnBoard("e_frz", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet(), isFrostbitten = true)
        val afterDynamicPairs = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(atk1, atk2),
                enemyBoard = listOf(frzEnemy),
                attackingUnitIds = listOf("p_1", "p_2"),
                blockPairings = mapOf("p_1" to "e_frz") // p_1 +1 aura = 3 kills e_frz -> p_2 then strikes unblocked with 2 instead of 3!
            ).copy(championId = "champ_ashe", starLevel = 2, enemyNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(18, afterDynamicPairs.enemyNexusHp)

        // 3. Silenced Champion cannot level up, and Curse Shackles purge unshackles linked unit
        val silencedGaren = UnitOnBoard("p_sg", CardCatalog.getCard("card_garen"), true, 5, 5, 5, setOf(Keyword.SILENCE), isSilenced = true, levelProgress = 5)
        val shackledAlly = UnitOnBoard("p_sh", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, setOf(Keyword.SHACKLED), isShackled = true)
        val shacklesCard = HandCardInstance("hc_shk", CardCatalog.getCard("card_curse_shackles"), effectiveCost = 2, linkedShackledUnitId = "p_sh")
        var checkState = CombatEngine.checkChampionLevelUps(
            testBaseState(playerBoard = listOf(silencedGaren, shackledAlly), playerHand = listOf(shacklesCard), playerMana = 5).copy(round = 4),
            mutableListOf()
        )
        assertFalse(checkState.playerBoard.first { it.instanceId == "p_sg" }.isLeveledUp)
        checkState = CombatEngine.playCardFromHand(checkState, "hc_shk")
        assertFalse(checkState.playerBoard.first { it.instanceId == "p_sh" }.isShackled)
        assertTrue(checkState.playerBoard.first { it.instanceId == "p_sh" }.canAttack)
    }

    @Test
    fun `globals-vi_vn json loads and maps nameRef values cleanly while keeping enum identifiers intact`() {
        val assetCandidates = listOf(
            java.io.File("src/main/assets/globals-vi_vn.json"),
            java.io.File("app/src/main/assets/globals-vi_vn.json")
        )
        val jsonFile = assetCandidates.firstOrNull { it.exists() }
        assertNotNull("Expected app/src/main/assets/globals-vi_vn.json to exist", jsonFile)

        LocalizationRepository.clearForTesting()
        val loaded = LocalizationRepository.loadFromJson(jsonFile!!.readText(Charsets.UTF_8))
        assertTrue(loaded)
        assertTrue(LocalizationRepository.isLoaded)

        // Internal nameRefs remain exact English Riot identifiers
        assertEquals("Overwhelm", Keyword.OVERWHELM.nameRef)
        assertEquals("Frostbite", Keyword.FROSTBITE.nameRef)
        assertEquals("QuickStrike", Keyword.QUICK_ATTACK.nameRef)
        assertEquals("Elusive", Keyword.ELUSIVE.nameRef)
        assertEquals("Slow", SpellSpeed.SLOW.nameRef)
        assertEquals("Fast", SpellSpeed.FAST.nameRef)
        assertEquals("Burst", SpellSpeed.BURST.nameRef)
        assertEquals("Common", Rarity.COMMON.nameRef)
        assertEquals("Rare", Rarity.RARE.nameRef)
        assertEquals("Epic", Rarity.EPIC.nameRef)
        assertEquals("ShadowIsles", Region.SHADOW_ISLES.nameRef)

        // Display names & descriptions resolve to official Vietnamese localization
        assertEquals("Áp Đảo", Keyword.OVERWHELM.displayName)
        assertEquals("Đóng Băng", Keyword.FROSTBITE.displayName)
        assertEquals("Tấn Công Nhanh", Keyword.QUICK_ATTACK.displayName)
        assertEquals("Huyền Ảo", Keyword.ELUSIVE.displayName)
        assertEquals("Chỉ có thể bị chặn bởi một đơn vị có Huyền Ảo.", Keyword.ELUSIVE.description)
        assertEquals("Khí Lực", Keyword.IMPACT.displayName)
        assertEquals("Chậm", SpellSpeed.SLOW.displayName)
        assertEquals("Nhanh", SpellSpeed.FAST.displayName)
        assertEquals("Siêu Tốc", SpellSpeed.BURST.displayName)
        assertEquals("THƯỜNG", Rarity.COMMON.displayName)
        assertEquals("HIẾM", Rarity.RARE.displayName)
        assertEquals("SỬ THI", Rarity.EPIC.displayName)
        assertEquals("HUYỀN THOẠI", Rarity.LEGENDARY.displayName)
        assertEquals("Quần Đảo Bóng Đêm", Region.SHADOW_ISLES.displayName)
        assertEquals("Piltover & Zaun", Region.PILTOVER_ZAUN.displayName)

        // Blank descriptions in JSON cleanly retain non-empty fallback tooltip copy
        assertEquals("Biển Sâu", Keyword.DEEP.displayName)
        assertTrue(Keyword.DEEP.description.isNotBlank())
    }

    @Test
    fun `oracle eye simulates combat and spell stack outcomes accurately without mutating state`() {
        // 1. Idle state -> unavailable
        val idle = testBaseState()
        assertFalse(OracleEyeSimulator.canUseOracleEye(idle))
        assertNull(OracleEyeSimulator.simulate(idle))

        // 2. Combat preview with Overwhelm + Lifesteal vs blocker and an unblocked lethal attacker
        val owLsAtk = UnitOnBoard(
            "p_owls",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 6,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.OVERWHELM, Keyword.LIFESTEAL)
        )
        val enemyBlk = UnitOnBoard(
            "e_blk",
            CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val combatState = testBaseState(
            playerBoard = listOf(owLsAtk),
            enemyBoard = listOf(enemyBlk),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("p_owls"),
            blockPairings = mapOf("p_owls" to "e_blk")
        ).copy(playerNexusHp = 20, playerMaxHp = 30, enemyNexusHp = 4, enemyMaxHp = 20)

        assertTrue(OracleEyeSimulator.canUseOracleEye(combatState))
        val combatPreview = OracleEyeSimulator.simulate(combatState)!!
        // 6 Overwhelm vs 2 HP blocker => 2 dmg to blocker + 4 Overwhelm to Nexus (4 -> 0 HP victory), Lifesteal heals 6 (20 -> 26 HP)
        assertEquals(0, combatPreview.projectedEnemyNexusHp)
        assertEquals(-4, combatPreview.enemyNexusDelta)
        assertEquals(26, combatPreview.projectedPlayerNexusHp)
        assertEquals(6, combatPreview.playerNexusDelta)
        assertTrue(combatPreview.isPlayerVictory)
        assertFalse(combatPreview.isPlayerDefeat)
        assertTrue(combatPreview.enemyUnitOutcomes["e_blk"]!!.willDie)
        assertFalse(combatPreview.playerUnitOutcomes["p_owls"]!!.willDie)
        assertEquals(3, combatPreview.playerUnitOutcomes["p_owls"]!!.projectedHealth)

        // 3. Spell stack preview
        val targetUnit = UnitOnBoard("e_t", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 2, maxHealth = 2, keywords = emptySet())
        val stackState = testBaseState(
            enemyBoard = listOf(targetUnit),
            spellStack = listOf(
                SpellStackEntry("s1", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "e_t")
            ),
            phase = CombatPhase.SPELL_STACK_PHASE
        )
        assertTrue(OracleEyeSimulator.canUseOracleEye(stackState))
        val stackPreview = OracleEyeSimulator.simulate(stackState)!!
        assertTrue(stackPreview.enemyUnitOutcomes["e_t"]!!.willDie)
        assertEquals(2, stackState.enemyBoard.single().health) // Original state untouched
    }

    @Test
    fun `smarter AI avoids feeding Fiora 4th kill wastes no doomed barrier uses ephemeral blockers and punishes empty board`() {
        // 1. Anti-Fiora: Fiora (3|3, 3 kills) attacks with non-lethal damage (AI has 15 HP). AI has 1|1 chump blocker -> must NOT feed Fiora!
        val fiora = UnitOnBoard(
            "p_fiora",
            CardCatalog.getCard("card_fiora"),
            ownerIsPlayer = true,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.CHALLENGER),
            levelProgress = 3
        )
        val chump = UnitOnBoard("e_chump", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 1, health = 1, maxHealth = 1, keywords = emptySet())
        val fioraAtkState = testBaseState(
            playerBoard = listOf(fiora),
            enemyBoard = listOf(chump),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_fiora")
        ).copy(enemyNexusHp = 15)
        val afterFioraBlock = EnemyAIController.executeTurn(fioraAtkState)
        assertTrue("AI should not feed 1/1 chump to 3-kill Fiora", afterFioraBlock.blockPairings.isEmpty())

        // 2. Ephemeral blocker value: AI uses 2|1 Ephemeral unit to block a 3|4 attacker to save 3 Nexus HP
        val playerAtk = UnitOnBoard("p_atk", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 3, health = 4, maxHealth = 4, keywords = emptySet())
        val ephBlk = UnitOnBoard("e_eph", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 1, maxHealth = 1, keywords = setOf(Keyword.EPHEMERAL))
        val ephBlockState = testBaseState(
            playerBoard = listOf(playerAtk),
            enemyBoard = listOf(ephBlk),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_atk")
        ).copy(enemyNexusHp = 18)
        val afterEphBlock = EnemyAIController.executeTurn(ephBlockState)
        assertEquals("e_eph", afterEphBlock.blockPairings["p_atk"])

        // 3. Barrier survival check: AI does NOT waste Prismatic Barrier when two spells on stack still kill the unit
        val doomedAiUnit = UnitOnBoard("e_doomed", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 3, health = 2, maxHealth = 2, keywords = emptySet())
        val doubleStackState = testBaseState(
            enemyBoard = listOf(doomedAiUnit),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            spellStack = listOf(
                SpellStackEntry("s_bot", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "e_doomed"),
                SpellStackEntry("s_top", sourceIsPlayer = true, card = CardCatalog.getCard("card_mystic_shot"), targetUnitId = "e_doomed")
            ),
            phase = CombatPhase.SPELL_STACK_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterStackAi = EnemyAIController.executeTurn(doubleStackState)
        assertFalse("AI should not waste Barrier when unit still dies on stack", afterStackAi.enemyBoard.singleOrNull()?.hasBarrier == true)

        // 4. Non-lethal AI with mana waits to spend mana first; lethal or exhausted usable mana attacks empty board immediately
        val aiA = UnitOnBoard("e_a", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val aiB = UnitOnBoard("e_b", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val nonLethalWaitState = testBaseState(
            playerBoard = emptyList(),
            enemyBoard = listOf(aiA, aiB),
            enemyHand = listOf(CardCatalog.getCard("card_cithria")),
            playerHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(playerNexusHp = 14, enemyHasAttackToken = true)
        val afterDevelop = EnemyAIController.executeTurn(nonLethalWaitState)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, afterDevelop.phase)
        assertEquals(3, afterDevelop.enemyBoard.size)

        val lethalPunishState = nonLethalWaitState.copy(playerNexusHp = 8)
        val afterLethalPunish = EnemyAIController.executeTurn(lethalPunishState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterLethalPunish.phase)
        assertEquals(setOf("e_a", "e_b"), afterLethalPunish.attackingUnitIds.toSet())
    }

    @Test
    fun `combat resolution and strike spells record CombatStrikeBatchRecord events accurately`() {
        val atkBlocked = UnitOnBoard(
            instanceId = "p_atk1",
            template = CardCatalog.getCard("card_ruthless_raider"),
            ownerIsPlayer = true,
            power = 5,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.QUICK_ATTACK, Keyword.OVERWHELM)
        )
        val atkDirect = UnitOnBoard(
            instanceId = "p_atk2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val enemyBlocker = UnitOnBoard(
            instanceId = "e_blk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )

        val combatState = testBaseState(
            playerBoard = listOf(atkBlocked, atkDirect),
            enemyBoard = listOf(enemyBlocker),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_atk1", "p_atk2"),
            blockPairings = mapOf("p_atk1" to "e_blk")
        ).copy(enemyNexusHp = 20, enemyMaxHp = 20)

        val afterCombat = CombatEngine.resolveCombatResolution(
            combatState,
            playerIsAttacking = true,
            logs = combatState.combatLog.toMutableList()
        )
        val combatBatch = afterCombat.lastCombatStrikeBatch
        assertNotNull(combatBatch)
        assertEquals(2, combatBatch!!.strikes.size)

        val clashEntry = combatBatch.strikes[0]
        assertEquals(CombatStrikeType.CLASH_EXCHANGE, clashEntry.strikeType)
        assertEquals("p_atk1", clashEntry.attackerId)
        assertEquals("e_blk", clashEntry.targetId)
        assertEquals(2, clashEntry.attackerDamage)
        assertEquals(0, clashEntry.blockerDamage) // Quick Attack killed blocker before retaliation
        assertEquals(3, clashEntry.nexusOverflowDamage)
        assertTrue(clashEntry.isFirstStrike)
        assertTrue(clashEntry.isOverwhelm)
        assertTrue(clashEntry.attackerKilledTarget)

        val nexusEntry = combatBatch.strikes[1]
        assertEquals(CombatStrikeType.UNBLOCKED_NEXUS, nexusEntry.strikeType)
        assertEquals("p_atk2", nexusEntry.attackerId)
        assertEquals("ENEMY_NEXUS", nexusEntry.targetId)
        assertEquals(3, nexusEntry.attackerDamage)

        // Non-combat strike spell (Single Combat) records NON_COMBAT_STRIKE entries
        val striker = UnitOnBoard("p_s", CardCatalog.getCard("card_cithria"), ownerIsPlayer = true, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val barrierEnemy = UnitOnBoard("e_b", CardCatalog.getCard("card_cithria"), ownerIsPlayer = false, power = 2, health = 2, maxHealth = 2, keywords = setOf(Keyword.BARRIER), hasBarrier = true)
        val strikeSpell = HandCardInstance(
            instanceId = "hc_strike",
            template = CardCatalog.getCard("card_single_combat"),
            effectiveCost = 2
        )
        val spellState = testBaseState(
            playerBoard = listOf(striker),
            enemyBoard = listOf(barrierEnemy),
            playerHand = listOf(strikeSpell),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            attackingUnitIds = listOf("p_s")
        ).copy(playerMana = 2)

        val onStack = CombatEngine.playCardFromHand(spellState, "hc_strike", targetUnitId = "p_s|e_b")
        val afterSpell = EnemyAIController.executeTurn(onStack)
        val spellBatch = afterSpell.lastCombatStrikeBatch
        assertNotNull(spellBatch)
        val allyStrike = spellBatch!!.strikes.firstOrNull {
            it.strikeType == CombatStrikeType.NON_COMBAT_STRIKE && it.attackerId == "p_s"
        }
        assertNotNull(allyStrike)
        assertEquals("e_b", allyStrike!!.targetId)
        assertEquals(0, allyStrike.attackerDamage)
        assertTrue(allyStrike.blockerHitBarrier)
        assertFalse(allyStrike.attackerKilledTarget)

        val enemyRetaliation = spellBatch.strikes.firstOrNull {
            it.strikeType == CombatStrikeType.NON_COMBAT_STRIKE && it.attackerId == "e_b"
        }
        assertNotNull(enemyRetaliation)
        assertEquals("p_s", enemyRetaliation!!.targetId)
        assertEquals(2, enemyRetaliation.attackerDamage)
    }

    @Test
    fun `ephemeral unit with deathless revives at 1 hp stunned and loses ephemeral and deathless`() {
        // 1. Lethal spell damage on an Ephemeral + Deathless unit revives it at 1 HP without Deathless or Ephemeral
        val ephDeathless = UnitOnBoard(
            instanceId = "p_eph_dl",
            template = CardCatalog.getCard("card_shadow_fiend"), // native Ephemeral
            ownerIsPlayer = true,
            power = 4,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.EPHEMERAL, Keyword.DEATHLESS),
            hasDeathless = true
        )
        val afterLethal = CombatEngine.damageUnit(
            state = testBaseState(playerBoard = listOf(ephDeathless)),
            unitId = "p_eph_dl",
            isEnemy = false,
            damage = 5,
            isSpell = true,
            logs = mutableListOf()
        )
        val revivedAfterSpell = afterLethal.playerBoard.single()
        assertFalse(revivedAfterSpell.instanceId == "p_eph_dl")
        assertEquals(1, revivedAfterSpell.health)
        assertTrue(revivedAfterSpell.isStunned)
        assertFalse(revivedAfterSpell.hasDeathless)
        assertFalse(revivedAfterSpell.keywords.contains(Keyword.DEATHLESS))
        assertFalse(revivedAfterSpell.keywords.contains(Keyword.EPHEMERAL))

        // Survives Round End because Ephemeral was cleared upon Deathless revival
        val afterRoundEndFromSpell = CombatEngine.advanceToNextRound(afterLethal, mutableListOf())
        assertEquals(1, afterRoundEndFromSpell.playerBoard.size)
        assertFalse(afterRoundEndFromSpell.playerBoard.single().keywords.contains(Keyword.EPHEMERAL))

        // 2. Ephemeral + Deathless attacker strikes unblocked -> Ephemeral triggers Deathless revival -> loses Ephemeral & Deathless
        val striker = UnitOnBoard(
            instanceId = "p_str_dl",
            template = CardCatalog.getCard("card_zed_shadow"),
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.EPHEMERAL, Keyword.DEATHLESS),
            hasDeathless = true
        )
        val afterCombat = CombatEngine.resolveCombatResolution(
            state = testBaseState(
                playerBoard = listOf(striker),
                attackingUnitIds = listOf("p_str_dl")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        val revivedAfterStrike = afterCombat.playerBoard.single()
        assertEquals(1, revivedAfterStrike.health)
        assertTrue(revivedAfterStrike.isStunned)
        assertFalse(revivedAfterStrike.hasDeathless)
        assertFalse(revivedAfterStrike.keywords.contains(Keyword.DEATHLESS))
        assertFalse(revivedAfterStrike.keywords.contains(Keyword.EPHEMERAL))

        // 3. Ephemeral + Deathless unit surviving until Round End revives at 1 HP without Ephemeral and remains on board in the next round
        val enemyEphDl = UnitOnBoard(
            instanceId = "e_eph_dl",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 5,
            health = 2,
            maxHealth = 2,
            attachedItems = listOf(CardCatalog.getItem("item_common_consuming_wrath")),
            keywords = setOf(Keyword.EPHEMERAL, Keyword.DEATHLESS),
            hasDeathless = true
        )
        val afterRound1 = CombatEngine.advanceToNextRound(
            testBaseState(enemyBoard = listOf(enemyEphDl)),
            mutableListOf()
        )
        val revivedAtRoundEnd = afterRound1.enemyBoard.single()
        assertEquals(1, revivedAtRoundEnd.health)
        assertFalse(revivedAtRoundEnd.hasDeathless)
        assertFalse(revivedAtRoundEnd.keywords.contains(Keyword.DEATHLESS))
        assertFalse(revivedAtRoundEnd.keywords.contains(Keyword.EPHEMERAL))

        // Next round end does NOT kill it again
        val afterRound2 = CombatEngine.advanceToNextRound(afterRound1, mutableListOf())
        assertEquals(1, afterRound2.enemyBoard.size)
        assertEquals(1, afterRound2.enemyBoard.single().health)
    }
}
