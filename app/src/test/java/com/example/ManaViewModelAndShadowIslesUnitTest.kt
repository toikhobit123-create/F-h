package com.example

import com.example.data.repository.GameRepository
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatSimulator
import com.example.engine.CombatState
import com.example.engine.EnemyAIController
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.DeckCardEntry
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.RunState
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.playCard
import com.example.viewmodel.quickStartBattle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManaViewModelAndShadowIslesUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `qa_test_1 starting hand draws 6 cards with at least 1 Anivia guaranteed`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val aniviaChamp = CardCatalog.getChampion("champ_anivia")
        val loadout = ChampionLoadout(championId = "champ_anivia", isUnlocked = true, starLevel = 1, championLevel = 1)
        val runState = RunState(
            runId = "qa_test_1",
            adventureId = adv.id,
            championId = "champ_anivia",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 40,
            maxNexusHp = 40,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = aniviaChamp.baseDeck
        )

        repeat(20) {
            val encounter = CombatEngine.createEncounter(runState, loadout, adv, node)
            assertEquals(6, encounter.playerHand.size)
            assertTrue(
                "Opening 6-card hand must contain at least 1 Champion",
                encounter.playerHand.any { it.template.isChampion && it.template.id == "card_anivia" }
            )
        }
    }

    @Test
    fun `qa_test_2 enlightened requires regularMana 10 at Round Start and ignores spellMana`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val anivia = UnitOnBoard("u_anv", CardCatalog.getCard("card_anivia"), true, 3, 5, 5, setOf(Keyword.ELEMENTAL))
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_cithria"), false, 0, 5, 5, emptySet())
        val fillerCards = List(5) { idx ->
            HandCardInstance("p_deck_$idx", CardCatalog.getCard("card_cithria"), effectiveCost = 1)
        }
        val enemyPool = List(5) { CardCatalog.getCard("card_cithria") }

        // Round Start with regularMana = 8 -> next round refills to 9 regularMana + 3 spellMana = 12 total -> NOT Enlightened!
        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 8,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 8, // Triggers AI block so combat tests Glacial Storm Nexus damage cleanly
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 8,
            playerSpellMana = 3,
            isEnlightened = false,
            playerHasAttackToken = true,
            playerDrawPile = fillerCards,
            enemyDrawPool = enemyPool,
            playerBoard = listOf(anivia),
            enemyBoard = listOf(enemy),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            consecutivePasses = 1
        )

        val round9State = CombatEngine.passPriority(state)
        assertEquals(9, round9State.playerMana)
        assertEquals(3, round9State.playerSpellMana)
        assertFalse("9 regular + 3 spellMana (12 total) must NOT trigger Enlightened", round9State.isEnlightened)
        val aniviaR9 = round9State.playerBoard.single()
        assertFalse(aniviaR9.isLeveledUp)

        // Attacking at Lv1 pushes Glacial Storm Skill (1 dmg) onto spellStack -> AI blocks -> resolves skill + combat
        val attackDeclared = CombatEngine.toggleUnitAttack(
            CombatEngine.enterAttackDeclaration(round9State.copy(playerHasAttackToken = true, priorityHolder = PriorityHolder.PLAYER)),
            "u_anv"
        )
        val afterCommit = CombatEngine.commitPlayerAttack(attackDeclared)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterCommit.phase)
        assertEquals(1, afterCommit.spellStack.size)
        assertEquals("skill_glacial_storm", afterCommit.spellStack.single().card.id)
        assertEquals(SpellSpeed.SKILL, afterCommit.spellStack.single().card.spellSpeed)
        assertEquals(1, afterCommit.elementalCardsPlayedCount)

        val afterAiBlock = EnemyAIController.executeTurn(afterCommit)
        assertTrue(afterAiBlock.blockCommitted)
        assertEquals(1, afterAiBlock.blockPairings.size)
        assertEquals(PriorityHolder.ENEMY, afterAiBlock.priorityHolder)
        assertEquals(1, afterAiBlock.spellStack.size)
        val afterSkillAndCombat = EnemyAIController.executeTurn(afterAiBlock)
        assertTrue(afterSkillAndCombat.spellStack.isEmpty())
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, afterSkillAndCombat.phase)
        assertEquals(7, afterSkillAndCombat.enemyNexusHp) // Glacial Storm Lv1 dealt exact 1 dmg to Enemy Nexus (8 -> 7)

        // Next Round Start: regularMana reaches 10 -> isEnlightened == true & Anivia levels up to 4|6 (Skill deals 2)
        val round10State = CombatEngine.passPriority(
            afterSkillAndCombat.copy(phase = CombatPhase.MAIN_ACTION_PHASE, priorityHolder = PriorityHolder.PLAYER, consecutivePasses = 1)
        )
        assertEquals(10, round10State.playerMana)
        assertTrue(round10State.isEnlightened)
        val aniviaLv2 = round10State.playerBoard.single()
        assertTrue(aniviaLv2.isLeveledUp)
        assertEquals(4, aniviaLv2.power)
        assertEquals(6, aniviaLv2.health)
    }

    @Test
    fun `qa_test_3 eggnivia death at Lv1 strips 6_8 buff and revives at base 3_5 on Enlightened Round Start`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        // Lv1 Anivia buffed to 6/8
        val buffedAniviaLv1 = UnitOnBoard(
            instanceId = "u_anv",
            template = CardCatalog.getCard("card_anivia"),
            ownerIsPlayer = true,
            power = 6,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.ELEMENTAL),
            isLeveledUp = false
        )
        val executioner = UnitOnBoard("e_kill", CardCatalog.getCard("card_garen"), false, 10, 10, 10, emptySet())

        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 9,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 9,
            playerMaxMana = 9,
            isEnlightened = false,
            playerBoard = listOf(buffedAniviaLv1),
            enemyBoard = listOf(executioner),
            attackingUnitIds = listOf("u_anv"),
            blockPairings = mapOf("u_anv" to "e_kill"),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        // Anivia Lv1 (6/8) dies -> transforms into Eggnivia (0/2) with diedAtLevel = 1
        state = CombatEngine.resolveCombatResolution(state, playerIsAttacking = true, logs = mutableListOf())
        val egg = state.playerBoard.single()
        assertEquals("card_eggnivia", egg.template.id)
        assertEquals(0, egg.power)
        assertEquals(2, egg.health)
        assertEquals(1, egg.diedAtLevel)

        // Round Start reaches 10 regularMana -> Eggnivia revives at exact Lv1 base stats (3/5), stripping 6/8 buffs!
        val nextRound = CombatEngine.passPriority(
            state.copy(phase = CombatPhase.MAIN_ACTION_PHASE, priorityHolder = PriorityHolder.PLAYER, consecutivePasses = 1)
        )
        assertTrue(nextRound.isEnlightened)
        val revived = nextRound.playerBoard.single()
        assertEquals("card_anivia", revived.template.id)
        assertFalse(revived.isLeveledUp)
        assertEquals(3, revived.power)
        assertEquals(5, revived.health)
        assertEquals(5, revived.maxHealth)
    }

    @Test
    fun `qa_test_4 champion spell transformation converts hand Anivia to Champion Spell and reverts when Eggnivia`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val anivia1 = HandCardInstance("hc_anv_1", CardCatalog.getCard("card_anivia"), effectiveCost = 6)
        val anivia2 = HandCardInstance("hc_anv_2", CardCatalog.getCard("card_anivia"), effectiveCost = 6)
        val anivia3 = HandCardInstance("hc_anv_3", CardCatalog.getCard("card_anivia"), effectiveCost = 6)
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_garen"), false, 8, 8, 8, emptySet())

        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 10,
            playerMaxMana = 10,
            playerHand = listOf(anivia1, anivia2, anivia3),
            enemyBoard = listOf(enemy),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        // Play first Anivia -> remaining hand copies transform into Anivia: Cuồng Phong
        state = CombatEngine.playCardFromHand(state, "hc_anv_1")
        assertEquals(1, state.playerBoard.size)
        assertTrue(state.playerHand.all { it.template.id == "card_anivia_harsh_winds" })

        // Cast one Anivia: Cuồng Phong -> frostbites enemy & shuffles 1 copy of Anivia into deck
        state = state.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 5)
        state = CombatEngine.playCardFromHand(state, "hc_anv_2", targetUnitId = "e1")
        assertTrue(state.enemyBoard.single().isFrostbitten)
        assertTrue(state.playerDrawPile.any { it.template.id == "card_anivia" })

        // Anivia on board dies -> turns into Eggnivia -> remaining hc_anv_3 reverts back to Anivia!
        val boardAniviaId = state.playerBoard.single().instanceId
        state = CombatEngine.removeUnit(state, boardAniviaId, isEnemy = false, logs = mutableListOf())
        assertEquals("card_eggnivia", state.playerBoard.single().template.id)
        val reverted = state.playerHand.single { it.instanceId == "hc_anv_3" }
        assertEquals("card_anivia", reverted.template.id)
    }

    @Test
    fun `qa_test_5 wings of cryophoenix scales with spell power and spares Champions and Wild Mystics`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }

        val allyAnivia = UnitOnBoard("u_anv", CardCatalog.getCard("card_anivia"), true, 3, 5, 5, setOf(Keyword.ELEMENTAL))
        val allyMystics = UnitOnBoard("u_mys", CardCatalog.getCard("card_wild_mystics"), true, 2, 2, 2, setOf(Keyword.OVERWHELM))
        val allyProphet = UnitOnBoard("u_pro", CardCatalog.getCard("card_mortal_prophet"), true, 0, 7, 7, emptySet())
        val enemyChamp = UnitOnBoard("e_garen", CardCatalog.getCard("card_garen"), false, 5, 5, 5, emptySet())
        val enemyFollower = UnitOnBoard("e_fol", CardCatalog.getCard("card_laurent_protege"), false, 2, 7, 7, emptySet())
        val enemyTough = UnitOnBoard("e_tough", CardCatalog.getCard("card_flame_eyed_caprine"), false, 3, 7, 7, setOf(Keyword.TOUGH))
        val wings = HandCardInstance("hc_wings", CardCatalog.getCard("card_wings_of_cryophoenix"), effectiveCost = 7)

        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = listOf(CardCatalog.getRelic("R0017")), // +1 dmg
            activePowers = listOf(CardCatalog.getPower("pow_spell_fury")), // +1 dmg -> 4 + 2 = 6 total dmg
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 7,
            playerMaxMana = 7,
            playerHand = listOf(wings),
            playerBoard = listOf(allyAnivia, allyMystics, allyProphet),
            enemyBoard = listOf(enemyChamp, enemyFollower, enemyTough),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        state = CombatEngine.playCardFromHand(state, "hc_wings")
        state = EnemyAIController.executeTurn(state)

        // Champions & Thầy Tu Hoang Dã take 0 damage
        assertEquals(5, state.playerBoard.first { it.instanceId == "u_anv" }.health)
        assertEquals(2, state.playerBoard.first { it.instanceId == "u_mys" }.health)
        assertEquals(5, state.enemyBoard.first { it.instanceId == "e_garen" }.health)

        // Regular followers take 4 + 1 (Luden) + 1 (Power) = 6 damage (Tough reduces to 5)
        assertEquals(1, state.playerBoard.first { it.instanceId == "u_pro" }.health)
        assertEquals(1, state.enemyBoard.first { it.instanceId == "e_fol" }.health)
        assertEquals(2, state.enemyBoard.first { it.instanceId == "e_tough" }.health)
    }

    @Test
    fun `qa_test_6 clash of giants discounts to 3 mana summons from 4-titan pool and revenant fearsome works`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val clash = HandCardInstance("hc_clash", CardCatalog.getCard("card_clash_of_giants"), effectiveCost = 13)

        val stateWith10Elemental = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 10,
            playerElementalAndSkillsPlayed = 10,
            playerHand = listOf(clash),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        // Base 13 - max 10 elemental discount = 3 Mana
        assertEquals(3, stateWith10Elemental.effectivePlayCost(clash))
        var resolved = CombatEngine.playCardFromHand(stateWith10Elemental, "hc_clash")
        resolved = EnemyAIController.executeTurn(resolved)

        val validTitanIds = setOf("card_uzgar", "card_rhasa", "card_rumul", "card_lost_soul")
        assertEquals(2, resolved.playerBoard.size)
        assertTrue(resolved.playerBoard.all { validTitanIds.contains(it.template.id) })

        // Verify Rhasa (kills 2 lowest-Power enemies) and Rumul (+0|+4 to highest Health ally)
        val allyTank = UnitOnBoard("u_tank", CardCatalog.getCard("card_mortal_prophet"), true, 0, 5, 5, emptySet())
        val lowEnemy1 = UnitOnBoard("e_l1", CardCatalog.getCard("card_cithria"), false, 1, 4, 4, emptySet())
        val lowEnemy2 = UnitOnBoard("e_l2", CardCatalog.getCard("card_cithria"), false, 2, 4, 4, emptySet())
        val highEnemy = UnitOnBoard("e_hi", CardCatalog.getCard("card_garen"), false, 6, 5, 5, emptySet())

        var titanState = stateWith10Elemental.copy(
            playerMana = 10,
            playerBoard = listOf(allyTank),
            enemyBoard = listOf(lowEnemy1, lowEnemy2, highEnemy),
            playerHand = listOf(
                HandCardInstance("hc_rhasa", CardCatalog.getCard("card_rhasa"), effectiveCost = 8),
                HandCardInstance("hc_rumul", CardCatalog.getCard("card_rumul"), effectiveCost = 8)
            )
        )
        titanState = CombatEngine.playCardFromHand(titanState, "hc_rhasa").copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 8)
        assertEquals(listOf("e_hi"), titanState.enemyBoard.map { it.instanceId }) // Both lowest-Power enemies destroyed!

        titanState = CombatEngine.playCardFromHand(titanState, "hc_rumul")
        // Rumul enters at 8/8 (highest current HP vs 5/5 tank and 8/6 Rhasa) and grants +0|+4 -> 8/12!
        val buffedUnit = titanState.playerBoard.first { it.template.id == "card_rumul" }
        assertEquals(12, buffedUnit.health)

        // Verify Uzgar Regeneration heals to full at Round End
        val damagedUzgar = UnitOnBoard("u_uzgar", CardCatalog.getCard("card_uzgar"), true, 8, 2, 8, setOf(Keyword.REGENERATION, Keyword.CHALLENGER))
        val regenRound = CombatEngine.passPriority(
            titanState.copy(playerBoard = listOf(damagedUzgar), phase = CombatPhase.MAIN_ACTION_PHASE, priorityHolder = PriorityHolder.PLAYER, consecutivePasses = 1)
        )
        assertEquals(8, regenRound.playerBoard.single().health)

        // Verify Linh Hồn Lạc Lối dying creates Song Kiếm Ác Quỷ (4/3 Fearsome) & enemy < 3 Power cannot block it
        val lostSoul = UnitOnBoard("u_lost", CardCatalog.getCard("card_lost_soul"), true, 5, 4, 4, emptySet())
        val afterSoulDeath = CombatEngine.removeUnit(
            stateWith10Elemental.copy(playerHand = emptyList(), playerBoard = listOf(lostSoul)),
            unitId = "u_lost",
            isEnemy = false,
            logs = mutableListOf()
        )
        val revenantInHand = afterSoulDeath.playerHand.single()
        assertEquals("card_twinblade_revenant", revenantInHand.template.id)
        val revenantUnit = UnitOnBoard("u_rev", revenantInHand.template, true, 4, 3, 3, setOf(Keyword.FEARSOME))
        val weakBlocker = UnitOnBoard("e_weak", CardCatalog.getCard("card_cithria"), false, 2, 5, 5, emptySet())
        val strongBlocker = UnitOnBoard("e_strong", CardCatalog.getCard("card_cithria"), false, 3, 5, 5, emptySet())
        assertFalse(weakBlocker.canBlockAttacker(revenantUnit))
        assertTrue(strongBlocker.canBlockAttacker(revenantUnit))
    }

    @Test
    fun `aniviaGlacialStormAutoAppliesAfterEnemyBlockWithNoActionAtLv1AndLv2`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }

        // 1. Lv1 Anivia attacks, AI pulls blocker with no spells -> auto-applies 1 damage Glacial Storm + combat
        val aniviaLv1 = UnitOnBoard("u_anv1", CardCatalog.getCard("card_anivia"), true, 3, 5, 5, setOf(Keyword.ELEMENTAL), isLeveledUp = false)
        val enemyBlocker = UnitOnBoard("e_blk", CardCatalog.getCard("card_cithria"), false, 1, 5, 5, emptySet())
        val lv1State = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 6,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 6,
            enemyMaxHp = 20,
            playerMana = 6,
            playerMaxMana = 6,
            playerHasAttackToken = true,
            playerBoard = listOf(aniviaLv1),
            enemyBoard = listOf(enemyBlocker),
            enemyHand = emptyList(),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        val lv1Commit = CombatEngine.commitPlayerAttack(
            CombatEngine.toggleUnitAttack(CombatEngine.enterAttackDeclaration(lv1State), "u_anv1")
        )
        val lv1AfterAiBlock = EnemyAIController.executeTurn(lv1Commit)
        assertTrue(lv1AfterAiBlock.blockCommitted)
        assertEquals(PriorityHolder.ENEMY, lv1AfterAiBlock.priorityHolder)
        val lv1Resolved = EnemyAIController.executeTurn(lv1AfterAiBlock)
        assertTrue(lv1Resolved.spellStack.isEmpty())
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, lv1Resolved.phase)
        assertEquals(5, lv1Resolved.enemyNexusHp) // Lv1 Glacial Storm deals 1 dmg
        assertEquals(1, lv1Resolved.enemyBoard.single().health) // 5 - 1 (storm) - 3 (anivia) = 1

        // 2. Lv2 Anivia attacks with empty enemy board (no action) -> auto-applies 2 damage Glacial Storm + 4 attack dmg
        val aniviaLv2 = UnitOnBoard("u_anv2", CardCatalog.getCard("card_anivia"), true, 4, 6, 6, setOf(Keyword.ELEMENTAL), isLeveledUp = true)
        val lv2State = lv1State.copy(
            round = 10,
            enemyNexusHp = 20,
            playerMana = 10,
            playerMaxMana = 10,
            isEnlightened = true,
            playerBoard = listOf(aniviaLv2),
            enemyBoard = emptyList()
        )
        val lv2Commit = CombatEngine.commitPlayerAttack(
            CombatEngine.toggleUnitAttack(CombatEngine.enterAttackDeclaration(lv2State), "u_anv2")
        )
        val lv2AfterAiBlock = EnemyAIController.executeTurn(lv2Commit)
        assertTrue(lv2AfterAiBlock.blockCommitted)
        assertEquals(PriorityHolder.ENEMY, lv2AfterAiBlock.priorityHolder)
        val lv2Resolved = EnemyAIController.executeTurn(lv2AfterAiBlock)
        assertTrue(lv2Resolved.spellStack.isEmpty())
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, lv2Resolved.phase)
        assertEquals(14, lv2Resolved.enemyNexusHp) // 20 - 2 (storm Lv2) - 4 (anivia Lv2) = 14

        // 3. When AI DOES cast a reactive spell during block, player still retains response priority
        val enemyReactiveBlocker = UnitOnBoard("e_blk2", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        val reactiveState = lv1State.copy(
            enemyNexusHp = 20,
            enemyMana = 4,
            enemyMaxMana = 4,
            enemyHand = listOf(CardCatalog.getCard("card_steel_tempest")),
            enemyBoard = listOf(enemyReactiveBlocker)
        )
        val reactiveCommit = CombatEngine.commitPlayerAttack(
            CombatEngine.toggleUnitAttack(CombatEngine.enterAttackDeclaration(reactiveState), "u_anv1")
        )
        val afterAiReactive = EnemyAIController.executeTurn(reactiveCommit)
        assertEquals(PriorityHolder.PLAYER, afterAiReactive.priorityHolder)
        assertEquals(2, afterAiReactive.spellStack.size)
    }

    @Test
    fun `generalizedAiRulesAndCombatSimulatorWorkEndToEnd`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }

        // 1. CombatSimulator pre-calculates pending Glacial Storm killing 1-HP blocker & Overwhelm bleedthrough
        val overwhelmAtk = UnitOnBoard("p_ovw", CardCatalog.getCard("card_wild_mystics"), true, 5, 4, 4, setOf(Keyword.OVERWHELM))
        val fragileBlk = UnitOnBoard("e_frag", CardCatalog.getCard("card_cithria"), false, 2, 1, 1, emptySet())
        val stormEntry = SpellStackEntry(
            id = "st_storm",
            sourceIsPlayer = true,
            card = CardCatalog.getCard("skill_glacial_storm").copy(effectValue = 1),
            targetUnitId = null,
            damageBonus = 0
        )
        val simUnderStorm = CombatSimulator.simulatePair(overwhelmAtk, fragileBlk, listOf(stormEntry))
        assertTrue(simUnderStorm.blockerDiedOnStack)
        assertEquals(5, simUnderStorm.damageToDefenderNexus)

        // 2. Lethal Check (Open Attack): AI has unit in hand + lethal on board -> attacks immediately without developing unit
        val aiAttacker = UnitOnBoard("e_garen", CardCatalog.getCard("card_garen"), false, 6, 5, 5, setOf(Keyword.OVERWHELM))
        val openAtkState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 5,
            playerNexusHp = 6,
            playerMaxHp = 40,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            enemyMana = 5,
            enemyMaxMana = 5,
            enemyHasAttackToken = true,
            enemyBoard = listOf(aiAttacker),
            enemyHand = listOf(CardCatalog.getCard("card_cithria")),
            playerBoard = emptyList(),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterOpenAtk = EnemyAIController.executeTurn(openAtkState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterOpenAtk.phase)
        assertEquals(listOf("e_garen"), afterOpenAtk.attackingUnitIds)
        assertEquals(1, afterOpenAtk.enemyHand.size) // Did NOT waste priority developing hand unit before open attack!

        // 3. 3-Tier Blocking: Tier 3 Chump Block activates when incoming damage drops AI Nexus <= 4 HP
        val nonOverwhelmThreat = UnitOnBoard("p_big", CardCatalog.getCard("card_uzgar"), true, 5, 8, 8, emptySet())
        val weakBlocker = UnitOnBoard("e_chump", CardCatalog.getCard("card_cithria"), false, 1, 1, 1, emptySet())
        val chumpBlockState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 5,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 8, // 8 - 5 = 3 <= 4 HP safety threshold -> forces Chump Block!
            enemyMaxHp = 20,
            playerBoard = listOf(nonOverwhelmThreat),
            enemyBoard = listOf(weakBlocker),
            attackingUnitIds = listOf("p_big"),
            playerInitiatedCombat = true,
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterChumpBlock = EnemyAIController.executeTurn(chumpBlockState)
        assertTrue(afterChumpBlock.blockCommitted)
        assertEquals(mapOf("p_big" to "e_chump"), afterChumpBlock.blockPairings)

        // 4. Defensive Trick: High-Threat Champion (ThreatScore >= 8.0) threatened by Mystic Shot -> AI casts Barrier to save
        val aiChamp = UnitOnBoard("e_champ", CardCatalog.getCard("card_garen"), false, 5, 2, 5, setOf(Keyword.REGENERATION))
        assertTrue(CombatSimulator.threatScore(aiChamp) >= 8.0)
        val mysticOnStack = SpellStackEntry(
            id = "st_m1",
            sourceIsPlayer = true,
            card = CardCatalog.getCard("card_mystic_shot"),
            targetUnitId = "e_champ",
            damageBonus = 0
        )
        val trickState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 4,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            enemyMana = 3,
            enemyMaxMana = 4,
            enemyBoard = listOf(aiChamp),
            enemyHand = listOf(CardCatalog.getCard("card_prismatic_barrier")),
            spellStack = listOf(mysticOnStack),
            phase = CombatPhase.SPELL_STACK_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterTrick = EnemyAIController.executeTurn(trickState)
        assertTrue(afterTrick.enemyBoard.single().hasBarrier)
        assertEquals(0, afterTrick.enemyHand.size)
    }

    @Test
    fun `enemyAi tracks consecutiveAiActionsInRound in CombatState and enforces canPlayCard fast spell rules`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val aiUnit = UnitOnBoard("e_1", CardCatalog.getCard("card_garen"), false, 5, 5, 5, emptySet())
        val playerUnit = UnitOnBoard("p_1", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())

        // 1. Burst spell keeps priority -> increments consecutiveAiActionsInRound; switching priority or round resets to 0
        val burstState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 2,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            enemyMana = 4,
            enemyMaxMana = 4,
            enemyHasAttackToken = false,
            enemyBoard = listOf(aiUnit),
            playerBoard = listOf(playerUnit),
            enemyHand = listOf(CardCatalog.getCard("card_flash_freeze")),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY,
            consecutiveAiActionsInRound = 0
        )
        val afterBurst = EnemyAIController.executeTurn(burstState)
        assertEquals(PriorityHolder.ENEMY, afterBurst.priorityHolder)
        assertEquals(1, afterBurst.consecutiveAiActionsInRound)

        val afterPass = EnemyAIController.executeTurn(afterBurst)
        assertEquals(PriorityHolder.PLAYER, afterPass.priorityHolder)
        assertEquals(0, afterPass.consecutiveAiActionsInRound)

        // 2. Safety limit triggers failsafe when consecutiveAiActionsInRound >= 24
        val limitState = burstState.copy(consecutiveAiActionsInRound = 24)
        val afterLimit = EnemyAIController.executeTurn(limitState)
        assertEquals(PriorityHolder.PLAYER, afterLimit.priorityHolder)
        assertEquals(0, afterLimit.consecutiveAiActionsInRound)

        // 3. Fast spell limit in combat is enforced by CombatEngine.canPlayCard for AI
        val fastSpell = CardCatalog.getCard("card_mystic_shot")
        val combatFastAllowed = burstState.copy(
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            enemyFastSpellUsedInCombat = false
        )
        val combatFastBlocked = combatFastAllowed.copy(enemyFastSpellUsedInCombat = true)
        assertTrue(CombatEngine.canPlayCard(combatFastAllowed, fastSpell, isPlayer = false))
        assertFalse(CombatEngine.canPlayCard(combatFastBlocked, fastSpell, isPlayer = false))
    }

    @Test
    fun `impact nexus damage applies after main combat strike damage and kill triggers`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val atk = UnitOnBoard(
            instanceId = "p_imp_ow",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.OVERWHELM, Keyword.IMPACT),
            impactStacks = 2
        )
        val blk = UnitOnBoard(
            instanceId = "e_blk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 1,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val logs = mutableListOf<String>()
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerBoard = listOf(atk),
            enemyBoard = listOf(blk),
            attackingUnitIds = listOf("p_imp_ow"),
            blockPairings = mapOf("p_imp_ow" to "e_blk")
        )
        val resolved = CombatEngine.resolveCombatResolution(state, playerIsAttacking = true, logs = logs)
        // Overwhelm excess = 5 - 2 = 3, plus Impact = 2 -> total 5 damage (20 -> 15)
        assertEquals(15, resolved.enemyNexusHp)
        // Blocker death log ("đã bị hạ gục") appears BEFORE Impact Nexus damage log
        val killLogIdx = logs.indexOfFirst { it.contains("đã bị hạ gục") }
        val impactLogIdx = logs.indexOfFirst { it.contains("Khí Lực") }
        assertTrue("Expected kill log before Impact log, logs=$logs", killLogIdx in 0 until impactLogIdx)
    }

    @Test
    fun `gameViewModel serializes activeRun saves sequentially and persists the latest state`() = runTest {
        val dao = FakeGameDao()
        val repo = GameRepository(dao, testDispatcher)
        repo.ensureSeeded()

        val vm = GameViewModel(repo)
        advanceUntilIdle()

        vm.quickStartBattle()
        vm.abandonSavedRun()
        advanceUntilIdle()
        assertNull(dao.getSavedRun())

        vm.startAdventure("adv_demacia_outskirts")
        advanceUntilIdle()
        val savedAfterStart = dao.getSavedRun()
        assertNotNull(savedAfterStart)
        val activeRunId = vm.uiState.value.activeRun?.runId
        assertNotNull(activeRunId)
        assertTrue(savedAfterStart!!.runJson.contains("\"adventureId\":\"adv_demacia_outskirts\""))
        assertTrue(savedAfterStart.runJson.contains("\"runId\":\"$activeRunId\""))
    }

    @Test
    fun `previewManaPayment splits spell cost spell-first and blocks units from using spell mana`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val spell4 = HandCardInstance(
            instanceId = "hc_spell4",
            template = CardCatalog.getCard("card_mystic_shot"),
            effectiveCost = 4
        )
        val unit4 = HandCardInstance(
            instanceId = "hc_unit4",
            template = CardCatalog.getCard("card_cithria"),
            effectiveCost = 4
        )
        val champ3 = HandCardInstance(
            instanceId = "hc_champ3",
            template = CardCatalog.getCard("card_anivia"),
            effectiveCost = 3
        )
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 5,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 3,
            playerSpellMana = 2,
            playerHand = listOf(spell4, unit4, champ3),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        val spellPreview = state.previewManaPayment(spell4)
        assertTrue(spellPreview.isSpellLike)
        assertEquals(2, spellPreview.spellManaUsed)
        assertEquals(2, spellPreview.regularManaUsed)
        assertEquals(0, spellPreview.spellManaRemaining)
        assertEquals(1, spellPreview.regularManaRemaining)
        assertTrue(spellPreview.hasEnoughMana)
        assertTrue(spellPreview.canPlay)

        val unitPreview = state.previewManaPayment(unit4)
        assertFalse(unitPreview.isSpellLike)
        assertEquals(0, unitPreview.spellManaUsed)
        assertEquals(3, unitPreview.regularManaUsed)
        assertEquals(1, unitPreview.regularShortfall)
        assertFalse(unitPreview.hasEnoughMana)
        assertFalse(unitPreview.canPlay)

        val champPreview = state.previewManaPayment(champ3)
        assertFalse(champPreview.isSpellLike)
        assertEquals(0, champPreview.spellManaUsed)
        assertEquals(3, champPreview.regularManaUsed)
        assertEquals(0, champPreview.regularManaRemaining)
        assertTrue(champPreview.hasEnoughMana)
        assertTrue(champPreview.canPlay)
    }

    @Test
    fun `combatState reports champion milestone bonus and caps regular mana display slots strictly at 10`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val base = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 4,
            playerMaxMana = 6
        )
        assertEquals(0, base.championMilestoneManaBonus)
        assertEquals(10, base.displayRegularManaSlots)
        assertEquals(10, base.displayEnemyManaSlots)

        val twoStar = base.copy(starLevel = 2)
        assertEquals(1, twoStar.championMilestoneManaBonus)
        assertEquals(10, twoStar.displayRegularManaSlots)

        val sixStarCappedAt10 = base.copy(starLevel = 6, playerMana = 12, playerMaxMana = 12, playerSpellMana = 3)
        assertEquals(2, sixStarCappedAt10.championMilestoneManaBonus)
        assertEquals(10, sixStarCappedAt10.displayRegularManaSlots)
        assertEquals(10, sixStarCappedAt10.displayEnemyManaSlots)
        assertEquals(13, sixStarCappedAt10.totalPlayerManaAvailable)
    }

    @Test
    fun `mana rules starting mana at turn 1 respects champion power 2 and power 5`() {
        assertEquals(1, CombatEngine.computeTurnRegularMana(turn = 1, hasPower2 = false, hasPower5 = false))
        assertEquals(2, CombatEngine.computeTurnRegularMana(turn = 1, hasPower2 = true, hasPower5 = false))
        assertEquals(2, CombatEngine.computeTurnRegularMana(turn = 1, hasPower2 = false, hasPower5 = true))
        assertEquals(3, CombatEngine.computeTurnRegularMana(turn = 1, hasPower2 = true, hasPower5 = true))

        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val anivia = CardCatalog.getChampion("champ_anivia")
        val run = RunState(
            runId = "run_mana_start",
            adventureId = adv.id,
            championId = "champ_anivia",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = anivia.baseDeck
        )
        val loadout1 = ChampionLoadout(
            championId = "champ_anivia",
            isUnlocked = true,
            starLevel = 1,
            championLevel = 1,
            equippedRelics = listOf(null, null, null)
        )
        val encounter1 = CombatEngine.createEncounter(run, loadout1, adv, node)
        assertEquals(1, encounter1.playerMana)
        assertEquals(1, encounter1.playerMaxMana)
        assertEquals(0, encounter1.playerSpellMana)

        val encounter2 = CombatEngine.createEncounter(run, loadout1.copy(starLevel = 2), adv, node)
        assertEquals(2, encounter2.playerMana)
        assertEquals(2, encounter2.playerMaxMana)

        val encounter5 = CombatEngine.createEncounter(run, loadout1.copy(starLevel = 5), adv, node)
        assertEquals(3, encounter5.playerMana)
        assertEquals(3, encounter5.playerMaxMana)
    }

    @Test
    fun `mana rules turn progression with power 2 and power 5 caps strictly at 10 while keeping 3 spell mana separate`() {
        val expectedByTurn = listOf(3, 4, 5, 6, 7, 8, 9, 10, 10, 10)
        expectedByTurn.forEachIndexed { idx, expected ->
            val turn = idx + 1
            assertEquals(
                "Turn $turn mana mismatch",
                expected,
                CombatEngine.computeTurnRegularMana(turn = turn, hasPower2 = true, hasPower5 = true)
            )
        }

        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        var state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 5,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 1,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 99,
            enemyMaxHp = 99,
            playerMana = 3,
            playerMaxMana = 3,
            playerSpellMana = 0,
            enemyMana = 1,
            enemyMaxMana = 1,
            enemySpellMana = 0
        )

        // End Turn 1 with 3 unused regular mana -> Turn 2: 4 regular + 3 spell
        state = CombatEngine.advanceToNextRound(state, mutableListOf())
        assertEquals(2, state.round)
        assertEquals(4, state.playerMaxMana)
        assertEquals(4, state.playerMana)
        assertEquals(3, state.playerSpellMana)

        // Advance through turns 3..10 keeping 3 spell mana separate and strictly capping regular mana at 10
        val expectedRegular = listOf(5, 6, 7, 8, 9, 10, 10, 10)
        for (exp in expectedRegular) {
            state = CombatEngine.advanceToNextRound(state, mutableListOf())
            assertEquals(exp, state.playerMaxMana)
            assertEquals(exp, state.playerMana)
            assertEquals(3, state.playerSpellMana)
        }
        assertEquals(13, state.totalPlayerManaAvailable)
    }

    @Test
    fun `mana rules spells use spell mana first while units and champions require regular mana only`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val spell4 = HandCardInstance(
            instanceId = "hc_spell4",
            template = CardCatalog.getCard("card_mystic_shot"),
            effectiveCost = 4
        )
        val unit4 = HandCardInstance(
            instanceId = "hc_unit4",
            template = CardCatalog.getCard("card_cithria"),
            effectiveCost = 4
        )
        val champ4 = HandCardInstance(
            instanceId = "hc_champ4",
            template = CardCatalog.getCard("card_cithria").copy(
                id = "test_champ_4",
                name = "Test Champion",
                type = CardType.CHAMPION,
                cost = 4
            ),
            effectiveCost = 4
        )

        // 3 Regular + 2 Spell: Cast cost-4 Spell -> uses 2 Spell + 2 Regular -> leaves 0 Spell, 1 Regular
        val spellState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 2,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 4,
            playerSpellMana = 2,
            playerHand = listOf(spell4),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        assertTrue(spellState.canPlayCard(spell4))
        val afterSpell = CombatEngine.playCardFromHand(spellState, "hc_spell4")
        assertEquals(0, afterSpell.playerSpellMana)
        assertEquals(1, afterSpell.playerMana)

        // 2 Regular + 3 Spell: Cost-4 Unit & Champion MUST NOT spend Spell Mana
        val unitState = spellState.copy(
            playerMana = 2,
            playerSpellMana = 3,
            playerHand = listOf(unit4, champ4)
        )
        assertFalse(unitState.canPlayCard(unit4))
        assertFalse(unitState.canPlayCard(champ4))
        val afterBlockedUnit = CombatEngine.playCardFromHand(unitState, "hc_unit4")
        assertEquals(2, afterBlockedUnit.playerMana)
        assertEquals(3, afterBlockedUnit.playerSpellMana)
        val afterBlockedChamp = CombatEngine.playCardFromHand(unitState, "hc_champ4")
        assertEquals(2, afterBlockedChamp.playerMana)
        assertEquals(3, afterBlockedChamp.playerSpellMana)
    }

    @Test
    fun `mana rules end of turn conversion caps at 3 discards excess and prevents negative values`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val base = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 2,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 2,
            playerMaxMana = 2,
            playerSpellMana = 1,
            enemyMana = 2,
            enemyMaxMana = 2,
            enemySpellMana = 3
        )

        // 2 unused regular + 1 spell -> 3/3 spell, regular becomes turn 3 max (3), zero carryover
        val next = CombatEngine.advanceToNextRound(base, mutableListOf())
        assertEquals(3, next.playerSpellMana)
        assertEquals(3, next.playerMana)
        assertEquals(3, next.playerMaxMana)
        // Enemy had 3/3 spell + 2 unused regular -> keeps 3/3 spell, excess discarded
        assertEquals(3, next.enemySpellMana)
        assertEquals(3, next.enemyMana)
        assertEquals(3, next.enemyMaxMana)

        // Verify negative/unaffordable spell cost is blocked and mana never becomes negative
        val cost6Spell = HandCardInstance(
            instanceId = "hc_spell6",
            template = CardCatalog.getCard("card_mystic_shot").copy(cost = 6),
            effectiveCost = 6
        )
        val lowMana = base.copy(
            playerMana = 3,
            playerMaxMana = 3,
            playerSpellMana = 2,
            playerHand = listOf(cost6Spell)
        )
        assertFalse(lowMana.canPlayCard(cost6Spell))
        val unchanged = CombatEngine.playCardFromHand(lowMana, "hc_spell6")
        assertTrue(unchanged.playerMana >= 0)
        assertTrue(unchanged.playerSpellMana >= 0)
        assertEquals(3, unchanged.playerMana)
        assertEquals(2, unchanged.playerSpellMana)
    }

    @Test
    fun `mana rules enemy AI spends spell mana first and respects regular only rule for units`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val enemySpell4 = CardCatalog.getCard("card_mystic_shot").copy(cost = 4)
        val enemyUnit4 = CardCatalog.getCard("card_cithria").copy(cost = 4)
        val stateForUnitCheck = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            enemyMana = 2,
            enemyMaxMana = 4,
            enemySpellMana = 3,
            enemyHand = listOf(enemyUnit4),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterAiMain = EnemyAIController.executeTurn(stateForUnitCheck)
        assertEquals(0, afterAiMain.enemyBoard.size)
        assertEquals(2, afterAiMain.enemyMana)
        assertEquals(3, afterAiMain.enemySpellMana)

        val stateForSpellCast = stateForUnitCheck.copy(
            playerNexusHp = 2,
            enemyMana = 3,
            enemySpellMana = 2,
            enemyHand = listOf(enemySpell4)
        )
        val afterAiSpell = EnemyAIController.executeTurn(stateForSpellCast)
        // Mystic Shot consumes 2 Spell Mana + 2 Regular Mana -> 0 Spell, 1 Regular
        assertEquals(0, afterAiSpell.enemySpellMana)
        assertEquals(1, afterAiSpell.enemyMana)
    }

    @Test
    fun `gameViewModel playCard prevents duplicate payment when called twice rapidly`() = runTest(testDispatcher) {
        val repo = GameRepository(FakeGameDao(), testDispatcher)
        repo.ensureSeeded()
        val vm = GameViewModel(repo, aiStepDelayMs = 700L)
        advanceUntilIdle()

        var initial = run {
            vm.quickStartBattle()
            runCurrent()
            vm.uiState.value.combatState!!
        }
        var attempts = 0
        while (initial.playerHand.none { initial.canPlayCard(it) } && attempts < 15) {
            vm.quickStartBattle()
            runCurrent()
            initial = vm.uiState.value.combatState!!
            attempts++
        }
        val cheapCard = initial.playerHand.firstOrNull { initial.canPlayCard(it) }
        assertNotNull(cheapCard)
        val manaBefore = initial.playerMana + initial.playerSpellMana

        // Rapid double click for same instanceId
        vm.playCard(cheapCard!!.instanceId)
        vm.playCard(cheapCard.instanceId)
        runCurrent()

        val after = vm.uiState.value.combatState!!
        val expectedSpent = initial.effectivePlayCost(cheapCard)
        assertEquals(manaBefore - expectedSpent, after.playerMana + after.playerSpellMana)
        assertFalse(after.playerHand.any { it.instanceId == cheapCard.instanceId })
    }

    @Test
    fun `frostbiteTwoAndAniviaSpellFrostbiteExactSelectedTargetsAndSingleTargetChoice`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val harshWinds = HandCardInstance(
            instanceId = "hc_hw",
            template = CardCatalog.getCard("card_harsh_winds"),
            effectiveCost = 5
        )
        val aniviaSpell = HandCardInstance(
            instanceId = "hc_anivia_hw",
            template = CardCatalog.getCard("card_anivia_harsh_winds"),
            effectiveCost = 5
        )
        val enemy1 = UnitOnBoard("e1", CardCatalog.getCard("card_cithria"), false, 3, 2, 2, emptySet())
        val enemy2 = UnitOnBoard("e2", CardCatalog.getCard("card_guardian_follower"), false, 5, 5, 5, emptySet())
        val enemy3 = UnitOnBoard("e3", CardCatalog.getCard("card_laurent_protege"), false, 2, 4, 4, emptySet())

        val baseState = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 10,
            playerMaxMana = 10,
            playerHand = listOf(harshWinds, aniviaSpell),
            playerDrawPile = listOf(HandCardInstance("d_1", CardCatalog.getCard("card_cithria"), effectiveCost = 1)),
            enemyBoard = listOf(enemy1, enemy2, enemy3),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        assertEquals(2, CombatEngine.requiredPlayerTargetCount(harshWinds.template))
        assertEquals(2, CombatEngine.requiredPlayerTargetCount(aniviaSpell.template))

        // Selecting e1|e3 must frostbite ONLY e1 and e3, leaving strongest e2 untouched
        val afterTwo = CombatEngine.playCardFromHand(baseState, "hc_hw", targetUnitId = "e1|e3")
        assertTrue(afterTwo.enemyBoard.first { it.instanceId == "e1" }.isFrostbitten)
        assertFalse(afterTwo.enemyBoard.first { it.instanceId == "e2" }.isFrostbitten)
        assertEquals(5, afterTwo.enemyBoard.first { it.instanceId == "e2" }.effectivePower)
        assertTrue(afterTwo.enemyBoard.first { it.instanceId == "e3" }.isFrostbitten)
        assertTrue(afterTwo.playerHand.any { it.instanceId == "d_1" })

        // Selecting single target "e2" must frostbite ONLY e2 and NOT auto-select another enemy
        val afterOne = CombatEngine.playCardFromHand(baseState, "hc_hw", targetUnitId = "e2")
        assertFalse(afterOne.enemyBoard.first { it.instanceId == "e1" }.isFrostbitten)
        assertTrue(afterOne.enemyBoard.first { it.instanceId == "e2" }.isFrostbitten)
        assertFalse(afterOne.enemyBoard.first { it.instanceId == "e3" }.isFrostbitten)

        // Anivia champion spell with "e1|e3" also frostbites ONLY e1 and e3 and shuffles Anivia into deck
        val afterAniviaSpell = CombatEngine.playCardFromHand(baseState, "hc_anivia_hw", targetUnitId = "e1|e3")
        assertTrue(afterAniviaSpell.enemyBoard.first { it.instanceId == "e1" }.isFrostbitten)
        assertFalse(afterAniviaSpell.enemyBoard.first { it.instanceId == "e2" }.isFrostbitten)
        assertTrue(afterAniviaSpell.enemyBoard.first { it.instanceId == "e3" }.isFrostbitten)
        assertTrue(afterAniviaSpell.playerDrawPile.any { it.template.id == "card_anivia" })
    }

    @Test
    fun `burstDirectNexusDamageSpellSkipsTargetSelectionAndHitsNexusImmediately`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val ignition = CardCatalog.getCard("card_ignition")
        val mysticShot = CardCatalog.getCard("card_mystic_shot")
        val superRocket = CardCatalog.getCard("card_super_mega_rocket")

        assertTrue(CombatEngine.isBurstDirectNexusDamageSpell(ignition))
        assertFalse(CombatEngine.requiresPlayerTarget(ignition))
        assertEquals(0, CombatEngine.requiredPlayerTargetCount(ignition))

        // Fast/Slow damage spells are not burst direct nexus spells
        assertFalse(CombatEngine.isBurstDirectNexusDamageSpell(mysticShot))
        assertTrue(CombatEngine.requiresPlayerTarget(mysticShot))
        assertFalse(CombatEngine.isBurstDirectNexusDamageSpell(superRocket))

        val ignCard = HandCardInstance("hc_ign", ignition, effectiveCost = 0)
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 15,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 3,
            playerHand = listOf(ignCard),
            enemyBoard = listOf(enemy),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        val after = CombatEngine.playCardFromHand(state, "hc_ign", targetUnitId = null)
        assertEquals(14, after.enemyNexusHp)
        assertEquals(2, after.enemyBoard.first().health)
        assertEquals(PriorityHolder.PLAYER, after.priorityHolder)
        assertTrue(after.spellStack.isEmpty())
    }

    @Test
    fun `shadowIsles5StarMapProgressionTwoPowerDraftsAndSharedStartingRules`() = runTest(testDispatcher) {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        assertEquals(5.0f, adv.starRating, 0.01f)
        assertEquals(listOf("mut_deadly", "mut_shadow_mist"), adv.mutators.map { it.id })

        val repo = GameRepository(FakeGameDao(), testDispatcher)
        repo.ensureSeeded()
        val vm = GameViewModel(repo, aiStepDelayMs = 700L)
        advanceUntilIdle()

        vm.startAdventure("adv_shadow_isles_5star")
        runCurrent()
        assertEquals(AppScreen.AdventureMap, vm.uiState.value.screen)
        assertEquals("s5_start", vm.uiState.value.activeRun?.currentNodeId)
        assertEquals(14, adv.mapNodes.size)

        // Enter Fight 1 (Chặng 2): B204 — Đội Vệ Binh (Sức Mạnh Hoàng Gia)
        vm.selectMapNode("s5_b204")
        runCurrent()
        assertEquals(AppScreen.Combat, vm.uiState.value.screen)
        val b204Combat = vm.uiState.value.combatState!!
        assertEquals(PriorityHolder.PLAYER, b204Combat.priorityHolder)
        assertTrue(b204Combat.playerHasAttackToken)
        assertFalse(b204Combat.enemyHasAttackToken)
        assertEquals(35, b204Combat.enemyMaxHp)
        assertEquals(4, b204Combat.enemyMana)
        assertEquals(4, b204Combat.enemyMaxMana)
        assertTrue(b204Combat.hasFiniteEnemyDeck)
        assertEquals(4, b204Combat.enemyHand.size)
        assertEquals(17, b204Combat.enemyDrawPile.size)

        // Check Fiora Mini-Boss (Chặng 6: s5_fiora - 45 HP, 4 mana -> scales to 5 at Round 2, +Sương Biến Ảo)
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        val fioraCombat = CombatEngine.startCombat(
            runState = vm.uiState.value.activeRun!!,
            node = fioraNode
        )
        assertEquals(45, fioraCombat.enemyMaxHp)
        assertEquals(4, fioraCombat.enemyMana)
        assertEquals(4, fioraCombat.enemyMaxMana)
        assertTrue(fioraCombat.hasFiniteEnemyDeck)
        assertEquals(4, fioraCombat.enemyHand.size)
        assertEquals(17, fioraCombat.enemyDrawPile.size)

        // Fiora 6/6 with Chí Tử (+ceil(6/2) = +3) -> 9/9 on board
        val fioraOnBoard = fioraCombat.enemyBoard.firstOrNull { it.template.id == "card_fiora" }
        assertNotNull(fioraOnBoard)
        assertEquals(9, fioraOnBoard!!.power)
        assertEquals(9, fioraOnBoard.health)

        // Advancing rounds scales enemy mana 4 -> 5 -> 6
        val r2 = CombatEngine.advanceToNextRound(fioraCombat.copy(enemyMana = 0), mutableListOf())
        assertEquals(5, r2.enemyMaxMana)
        assertTrue(r2.enemyHasAttackToken)
        // Sương Biến Ảo triggers on Round 2 because Enemy holds Attack Token -> Mist spawned + buffed
        assertTrue(r2.enemyBoard.any { it.template.id == "card_encroaching_mist" })
        val r3 = CombatEngine.advanceToNextRound(r2.copy(enemyMana = 0), mutableListOf())
        assertEquals(6, r3.enemyMaxMana)
    }

    @Test
    fun `deadlyAndShadowMistMutatorsRoundUpStatsDoubleSpellDamageAndBuffMists`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        val viegoNode = adv.mapNodes.first { it.id == "s5_viego" }

        val logs = mutableListOf<String>()
        val baseState = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 50,
            enemyMaxHp = 50,
            playerMana = 5,
            playerMaxMana = 5,
            enemyMana = 5,
            enemyMaxMana = 5,
            enemyHand = listOf(CardCatalog.getCard("card_laurent_bladekeeper"), CardCatalog.getCard("card_badgerbear")),
            playerBoard = listOf(
                UnitOnBoard("p_tank", CardCatalog.getCard("card_guardian_follower"), true, 4, 12, 12, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )

        // Chí Tử rounding check: 5/4 -> +3/+2 = 8/6; 4/6 -> +2/+3 = 6/9; Viego 6/6 -> +3/+3 = 9/9
        val sViego = CombatEngine.summonEnemyUnitFromPool(baseState, CardCatalog.getCard("card_viego"), 0, logs)
        val viego = sViego.enemyBoard.first { it.template.id == "card_viego" }
        assertEquals(9, viego.power)
        assertEquals(9, viego.health)

        val sLaurent = CombatEngine.summonEnemyUnitFromPool(sViego, CardCatalog.getCard("card_laurent_bladekeeper"), 0, logs)
        val laurent = sLaurent.enemyBoard.first { it.template.id == "card_laurent_bladekeeper" }
        assertEquals(8, laurent.power)
        assertEquals(6, laurent.health)
        // Laurent buffs strongest existing ally (Viego 9/8 -> 11/10)
        assertEquals(11, sLaurent.enemyBoard.first { it.template.id == "card_viego" }.power)

        val sBear = CombatEngine.summonEnemyUnitFromPool(sLaurent, CardCatalog.getCard("card_badgerbear"), 0, logs)
        val bear = sBear.enemyBoard.first { it.template.id == "card_badgerbear" }
        assertEquals(6, bear.power)
        assertEquals(9, bear.health)

        // Chí Tử doubles enemy spell damage (Bàn Tay Chết Chóc base 5 -> 10 damage)
        val spearCard = CardCatalog.getCard("card_black_spear_custom")
        assertEquals(10, CombatEngine.calculateFinalDamage(spearCard.effectValue, spearCard, sBear, sourceIsPlayer = false))
        val targetSpec = "${bear.instanceId}|p_tank"
        val afterSpear = CombatEngine.resolveSpellStack(
            sBear.copy(
                spellStack = listOf(SpellStackEntry("sp_1", false, spearCard, targetUnitId = targetSpec)),
                phase = CombatPhase.SPELL_STACK_PHASE
            )
        )
        assertFalse(afterSpear.enemyBoard.any { it.instanceId == bear.instanceId })
        assertEquals(2, afterSpear.playerBoard.first { it.instanceId == "p_tank" }.health)

        // Sương Biến Ảo triggers only when Enemy holds Attack Token (Round 2 -> true, Round 3 -> false)
        val round2 = CombatEngine.advanceToNextRound(baseState.copy(encounterNode = fioraNode), mutableListOf())
        assertTrue(round2.enemyHasAttackToken)
        // +1 from Sương Biến Ảo + 1 from the summoned Mist's own On Summon effect = 2
        assertEquals(2, round2.enemyMistStatBonus)
        val mistR2 = round2.enemyBoard.first { it.template.id == "card_encroaching_mist" }
        // Base 1/1 + mistBonus(1 -> 2/2) + Chí Tử(ceil(2/2)=1 -> 3/3) + Mist's own +1/+1 -> 4/4
        assertEquals(4, mistR2.power)
        assertEquals(4, mistR2.health)
        val round3 = CombatEngine.advanceToNextRound(round2, mutableListOf())
        assertFalse(round3.enemyHasAttackToken)
        // Mist died at Round End (Ephemeral), and Round 3 Player holds Attack Token so Sương Biến Ảo did NOT trigger
        assertEquals(2, round3.enemyMistStatBonus)
        assertFalse(round3.enemyBoard.any { it.template.id == "card_encroaching_mist" })
    }

    @Test
    fun `fioraEncounterCardsAndShowdownPowerWorkCorrectly`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        val logs = mutableListOf<String>()

        var state = CombatState(
            encounterNode = fioraNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 38,
            enemyMaxHp = 38,
            playerMana = 5,
            playerMaxMana = 5,
            enemyMana = 5,
            enemyMaxMana = 5,
            playerBoard = listOf(
                UnitOnBoard("p1", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )

        // Summon Fleetfeather Tracker (gains Challenger when another ally is summoned), Speaker, Tiana, Poro
        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_fleetfeather_tracker"), 0, logs)
        val trackerInitial = state.enemyBoard.first { it.template.id == "card_fleetfeather_tracker" }
        assertFalse(trackerInitial.keywords.contains(Keyword.CHALLENGER))

        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_dawnspeakers"), 0, logs)
        val trackerAfterSummon = state.enemyBoard.first { it.template.id == "card_fleetfeather_tracker" }
        assertTrue(trackerAfterSummon.keywords.contains(Keyword.CHALLENGER))

        // Tiana grants TOUGH to whole enemy team
        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_tiana_crownguard"), 0, logs)
        assertTrue(state.enemyBoard.all { it.keywords.contains(Keyword.TOUGH) })

        // Thời Khắc Đối Đầu grants +2|+2 + TOUGH on Challenge for the round, removed at Round End
        val afterShowdown = CombatEngine.grantEnemyChallengerShowdownBuff(state, trackerAfterSummon.instanceId, logs)
        val buffedTracker = afterShowdown.enemyBoard.first { it.instanceId == trackerAfterSummon.instanceId }
        assertEquals(trackerAfterSummon.power + 2, buffedTracker.power)
        assertEquals(trackerAfterSummon.health + 2, buffedTracker.health)
        assertTrue(buffedTracker.keywords.contains(Keyword.TOUGH))

        // Speaker Round End trigger when an enemy ally died this round
        val speakerState = CombatEngine.removeUnit(afterShowdown, trackerAfterSummon.instanceId, isEnemy = true, logs = logs)
        val tianaBeforeEnd = speakerState.enemyBoard.first { it.template.id == "card_tiana_crownguard" }
        val afterRoundEnd = CombatEngine.advanceToNextRound(speakerState, mutableListOf())
        val tianaAfterEnd = afterRoundEnd.enemyBoard.first { it.template.id == "card_tiana_crownguard" }
        assertEquals(tianaBeforeEnd.power + 1, tianaAfterEnd.power)
        assertEquals(tianaBeforeEnd.health + 1, tianaAfterEnd.health)
        // Permanent Tough on Tiana is preserved across round end
        assertTrue(tianaAfterEnd.keywords.contains(Keyword.TOUGH))
    }

    @Test
    fun `viegoBossPowerLevelUpCardsAndPossessionWorkCorrectly`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val viegoNode = adv.mapNodes.first { it.id == "s5_viego" }
        val logs = mutableListOf<String>()

        var state = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 50,
            enemyMaxHp = 50,
            playerMana = 10,
            playerMaxMana = 10,
            enemyMana = 10,
            enemyMaxMana = 10,
            playerBoard = listOf(
                UnitOnBoard("p_fodder", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet()),
                UnitOnBoard("p_big", CardCatalog.getCard("card_guardian_follower"), true, 7, 7, 7, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )

        // Summon Viego + Aristocrat + Soldier -> 4 units on board (room for Aristocrat Last Breath Spiderling + Viego Mist)
        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_viego"), 0, logs)
        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_hapless_aristocrat"), 0, logs)

        // Soldier summons 1 Mist -> Mist buffs Viego & Mists
        val viegoBeforeMist = state.enemyBoard.first { it.template.id == "card_viego" }
        state = CombatEngine.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_camavoran_soldier"), 0, logs)
        assertTrue(state.enemyBoard.any { it.template.id == "card_encroaching_mist" })
        val viegoAfterMist = state.enemyBoard.first { it.template.id == "card_viego" }
        assertEquals(viegoBeforeMist.power + 1, viegoAfterMist.power)
        assertEquals(viegoBeforeMist.health + 1, viegoAfterMist.health)

        // Aristocrat death summons Spiderling AND triggers Viego first-death Mist summon this round
        val mistCountBeforeDeath = state.enemyBoard.count { it.template.id == "card_encroaching_mist" }
        val aristocrat = state.enemyBoard.first { it.template.id == "card_hapless_aristocrat" }
        state = CombatEngine.removeUnit(state, aristocrat.instanceId, isEnemy = true, logs = logs)
        assertTrue(state.enemyBoard.any { it.template.id == "card_spiderling" })
        assertTrue(state.enemyBoard.count { it.template.id == "card_encroaching_mist" } >= mistCountBeforeDeath + 1)

        // Also test Fading Icon On Summon -> summons 1 Spiderling (after freeing 1 slot)
        val firstMist = state.enemyBoard.first { it.template.id == "card_encroaching_mist" }
        val iconState = CombatEngine.summonEnemyUnitFromPool(
            CombatEngine.removeUnit(state, firstMist.instanceId, isEnemy = true, logs = logs),
            CardCatalog.getCard("card_fading_icon"),
            0,
            logs
        )
        assertTrue(iconState.enemyBoard.count { it.template.id == "card_spiderling" } >= 2)

        // Chiếm Hữu (Possess) steals player follower for this round and returns it at Round End
        val possessCard = CardCatalog.getCard("card_possession")
        state = CombatEngine.resolveSpellStack(
            state.copy(
                spellStack = listOf(SpellStackEntry("sp_pos", false, possessCard, targetUnitId = "p_big")),
                phase = CombatPhase.SPELL_STACK_PHASE
            )
        )
        assertTrue(state.enemyBoard.any { it.instanceId == "p_big" })
        assertFalse(state.playerBoard.any { it.instanceId == "p_big" })

        // Player strongest follower dies -> Hoàng Đế Thống Trị summons Ephemeral copy next Round Start
        state = CombatEngine.removeUnit(state, "p_fodder", isEnemy = false, logs = logs)
        val round2 = CombatEngine.advanceToNextRound(state, mutableListOf())
        // p_big returned to player at Round End before next round hooks!
        assertTrue(round2.playerBoard.any { it.instanceId == "p_big" })
        // Hoàng Đế Thống Trị revived an Ephemeral copy of Cithria (p_fodder)
        assertTrue(round2.enemyBoard.any { it.template.id == "card_cithria" && it.keywords.contains(Keyword.EPHEMERAL) })

        // Rồng Camavor kills enemy -> drains 1 Nexus HP
        val dragonCard = CardCatalog.getCard("card_camavoran_dragon")
        val dragonState = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 20,
            playerMaxHp = 30,
            enemyNexusHp = 40,
            enemyMaxHp = 50,
            playerMana = 10,
            playerMaxMana = 10,
            playerHand = listOf(HandCardInstance("hc_drag", dragonCard, effectiveCost = 4)),
            playerBoard = listOf(
                UnitOnBoard("p_sac", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_tiny", CardCatalog.getCard("card_spiderling"), false, 1, 1, 1, emptySet())
            ),
            playerHasAttackToken = true,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        // Playing Camavoran Dragon requires sacrificing an ally
        assertTrue(CombatEngine.canPlayCard(dragonState, dragonState.playerHand.first()))
        val afterPlayDragon = CombatEngine.playCardFromHand(dragonState, "hc_drag", targetUnitId = "p_sac")
        assertFalse(afterPlayDragon.playerBoard.any { it.instanceId == "p_sac" })
        val playedDragon = afterPlayDragon.playerBoard.first { it.template.id == "card_camavoran_dragon" }
        val afterDragonCombat = CombatEngine.resolveCombatResolution(
            state = afterPlayDragon.copy(
                phase = CombatPhase.COMBAT_RESOLUTION_PHASE,
                playerInitiatedCombat = true,
                attackingUnitIds = listOf(playedDragon.instanceId),
                blockPairings = mapOf(playedDragon.instanceId to "e_tiny")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        // Killed spiderling -> drained 1 HP from enemy Nexus (plus 5 Overwhelm dmg) & healed player Nexus by 1 (20 -> 21)
        assertEquals(21, afterDragonCombat.playerNexusHp)
        assertEquals(34, afterDragonCombat.enemyNexusHp)

        // Quái Cây (Hydravine) summons Mist on Summon AND on Round Start
        val hydraBase = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 50,
            enemyMaxHp = 50,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val withHydra = CombatEngine.summonEnemyUnitFromPool(hydraBase, CardCatalog.getCard("card_invasive_hydravine"), 0, logs)
        assertEquals(1, withHydra.enemyMistStatBonus)
        assertTrue(withHydra.enemyBoard.any { it.template.id == "card_encroaching_mist" })
        val afterHydraRound = CombatEngine.advanceToNextRound(withHydra, mutableListOf())
        assertEquals(2, afterHydraRound.enemyMistStatBonus)
        assertTrue(afterHydraRound.enemyBoard.any { it.template.id == "card_encroaching_mist" })

        // Viego Lv2 Level-Up (20+ dead ally Power) -> Permanently steals strongest follower at Round Start, or kills if Champion
        val heavyDead1 = UnitOnBoard("hd1", CardCatalog.getCard("card_tiana_crownguard"), false, 12, 5, 5, emptySet())
        val heavyDead2 = UnitOnBoard("hd2", CardCatalog.getCard("card_tiana_crownguard"), false, 10, 5, 5, emptySet())
        val viegoLv1 = UnitOnBoard("ev_1", CardCatalog.getCard("card_viego"), false, 9, 8, 8, setOf(Keyword.FEARSOME))
        val preLevelState = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 50,
            enemyMaxHp = 50,
            enemyBoard = listOf(viegoLv1, heavyDead1, heavyDead2),
            playerBoard = listOf(
                UnitOnBoard("p_champ", CardCatalog.getCard("card_anivia"), true, 3, 4, 4, emptySet()),
                UnitOnBoard("p_follow", CardCatalog.getCard("card_guardian_follower"), true, 6, 5, 5, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        var lvlState = CombatEngine.removeUnit(preLevelState, "hd1", isEnemy = true, logs = mutableListOf())
        assertFalse(lvlState.enemyBoard.first { it.instanceId == "ev_1" }.isLeveledUp)
        lvlState = CombatEngine.removeUnit(lvlState, "hd2", isEnemy = true, logs = mutableListOf())
        val leveledViego = lvlState.enemyBoard.first { it.instanceId == "ev_1" }
        // 9/8 + 1/1 (Mist from hd1 death) + 1/2 (Level Up on hd2 death) = 11/11
        assertTrue(leveledViego.isLeveledUp)
        assertEquals(11, leveledViego.power)
        assertEquals(11, leveledViego.health)

        // Round Start triggers Viego Lv2: permanently steals p_follow (6 power > Anivia 3 power)
        val afterStealRound = CombatEngine.advanceToNextRound(lvlState, mutableListOf())
        assertTrue(afterStealRound.enemyBoard.any { it.instanceId == "p_follow" })
        assertFalse(afterStealRound.playerBoard.any { it.instanceId == "p_follow" })

        // Next Round Start: Anivia (Champion) is now strongest player unit -> Viego Lv2 KILLS it (transforms into Eggnivia)
        val afterChampKillRound = CombatEngine.advanceToNextRound(afterStealRound, mutableListOf())
        assertFalse(afterChampKillRound.enemyBoard.any { it.instanceId == "p_champ" })
        assertTrue(afterChampKillRound.playerBoard.any { it.template.id == "card_eggnivia" })
    }

    @Test
    fun `shadowIsles5StarCardsHaveDistinctIllustrations`() {
        val shadowIsles5StarCardIds = listOf(
            "card_fiora",
            "card_laurent_bladekeeper",
            "card_badgerbear",
            "card_tiana_crownguard",
            "card_tough_poro",
            "card_dawnspeakers",
            "card_fleetfeather_tracker",
            "card_viego",
            "card_encroaching_mist",
            "card_spiderling",
            "card_hapless_aristocrat",
            "card_fading_icon",
            "card_camavoran_soldier",
            "card_black_spear_custom",
            "card_camavoran_dragon",
            "card_possession",
            "card_invasive_hydravine",
            "card_riposte",
            "card_rangers_resolve",
            "card_battle_chef",
            "card_vanguard_defender",
            "card_antler_hound",
            "card_frenzied_skitterer",
            "card_arachnoid_horror",
            "card_crawling_sensation",
            "card_skittering_recluse",
            "card_evershade_stalker",
            "card_stygian_onlooker",
            "card_pesky_specter",
            "card_stirred_spirits",
            "card_ephemeral_copy_spell",
            "card_old_timer",
            "card_abyssal_horror",
            "card_soul_shepherd",
            "card_shark_chariot",
            "card_despair"
        )
        val artResources = shadowIsles5StarCardIds.map { cardId ->
            val res = cardPortraitRes(cardId)
            assertNotNull("Expected illustration for $cardId", res)
            res!!
        }
        assertEquals(36, artResources.size)
        assertEquals(36, artResources.toSet().size)
        assertEquals(
            cardPortraitRes("card_skittering_recluse"),
            cardPortraitRes("skill_skittering_recluse")
        )
    }

    @Test
    fun `fioraKillCounterIncrementsToFourAndImmediatelyDestroysPlayerNexus`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        var state = CombatState(
            encounterNode = fioraNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 35,
            playerMaxHp = 35,
            enemyNexusHp = 38,
            enemyMaxHp = 38,
            enemyBoard = listOf(
                UnitOnBoard(
                    instanceId = "e_fiora",
                    template = CardCatalog.getCard("card_fiora"),
                    ownerIsPlayer = false,
                    power = 9,
                    health = 20,
                    maxHealth = 20,
                    keywords = setOf(Keyword.CHALLENGER)
                )
            ),
            playerBoard = listOf(
                UnitOnBoard("p_1", CardCatalog.getCard("card_cithria"), true, 1, 2, 2, emptySet()),
                UnitOnBoard("p_2", CardCatalog.getCard("card_cithria"), true, 1, 2, 2, emptySet()),
                UnitOnBoard("p_3", CardCatalog.getCard("card_cithria"), true, 1, 2, 2, emptySet()),
                UnitOnBoard("p_4", CardCatalog.getCard("card_cithria"), true, 1, 2, 2, emptySet())
            ),
            phase = CombatPhase.COMBAT_RESOLUTION_PHASE,
            playerInitiatedCombat = false
        )

        listOf("p_1", "p_2", "p_3").forEachIndexed { idx, pid ->
            state = CombatEngine.resolveCombatResolution(
                state = state.copy(
                    phase = CombatPhase.COMBAT_RESOLUTION_PHASE,
                    attackingUnitIds = listOf("e_fiora"),
                    blockPairings = mapOf("e_fiora" to pid)
                ),
                playerIsAttacking = false,
                logs = mutableListOf()
            )
            val fiora = state.enemyBoard.first { it.instanceId == "e_fiora" }
            assertEquals(idx + 1, fiora.killCount)
            assertEquals(35, state.playerNexusHp)
            assertNull(state.playerWon)
            if (idx + 1 >= 2) assertTrue(fiora.isLeveledUp)
        }

        // 4th kill -> immediately reduces playerNexusHp to 0 and ends game
        state = CombatEngine.resolveCombatResolution(
            state = state.copy(
                phase = CombatPhase.COMBAT_RESOLUTION_PHASE,
                attackingUnitIds = listOf("e_fiora"),
                blockPairings = mapOf("e_fiora" to "p_4")
            ),
            playerIsAttacking = false,
            logs = mutableListOf()
        )
        assertEquals(4, state.enemyBoard.first { it.instanceId == "e_fiora" }.killCount)
        assertEquals(0, state.playerNexusHp)
        assertEquals(CombatPhase.GAME_OVER, state.phase)
        assertEquals(false, state.playerWon)
    }

    @Test
    fun `botDeckDrawsInfiniteCopiesWithoutDepletingDrawPool`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }

        // 1. Finite 21-card 3-copy deck (hasFiniteEnemyDeck = true) stops silently when empty (no fatigue)
        val finiteState = CombatEngine.createEncounter(
            runState = RunState(
                runId = "r_finite_test",
                adventureId = adv.id,
                championId = "champ_anivia",
                currentNodeId = fioraNode.id,
                completedNodeIds = emptyList(),
                currentNexusHp = 30,
                maxNexusHp = 30,
                gold = 0,
                rerollsRemaining = 0,
                revivesRemaining = 0,
                activePowerIds = emptyList(),
                runDeck = listOf(DeckCardEntry(cardId = "card_cithria", copies = 3))
            ),
            loadout = ChampionLoadout(championId = "champ_anivia"),
            adventure = adv,
            node = fioraNode
        )
        assertTrue(finiteState.hasFiniteEnemyDeck)
        assertEquals(4, finiteState.enemyHand.size)
        assertEquals(17, finiteState.enemyDrawPile.size)
        val allEnemyIds = finiteState.enemyHand.map { it.id } + finiteState.enemyDrawPile.map { it.id }
        assertEquals(21, allEnemyIds.size)
        assertTrue(allEnemyIds.groupingBy { it }.eachCount().values.all { it == 3 })

        var depletedState = finiteState
        repeat(17) {
            depletedState = CombatEngine.drawEnemyCard(depletedState.copy(enemyHand = emptyList()))
        }
        assertEquals(0, depletedState.enemyDrawPile.size)
        assertEquals(1, depletedState.enemyHand.size)
        val afterEmptyDraw = CombatEngine.drawEnemyCard(depletedState)
        assertEquals(1, afterEmptyDraw.enemyHand.size)
        assertEquals(45, afterEmptyDraw.enemyNexusHp)

        // 2. Legacy infinite pool fallback (hasFiniteEnemyDeck = false)
        val pool = fioraNode.enemyDeckCardIds.map { CardCatalog.getCard(it) }
        var state = CombatState(
            encounterNode = fioraNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 45,
            enemyMaxHp = 45,
            enemyHand = emptyList(),
            enemyDrawPool = pool,
            hasFiniteEnemyDeck = false
        )

        val drawnIds = mutableListOf<String>()
        repeat(24) {
            if (state.enemyHand.size >= 10) {
                state = state.copy(enemyHand = emptyList())
            }
            state = CombatEngine.drawEnemyCard(state)
            drawnIds += state.enemyHand.last().id
        }
        assertEquals(pool.size, state.enemyDrawPool.size)
        assertEquals(45, state.enemyNexusHp)
        assertTrue(drawnIds.size == 24)
        assertTrue(drawnIds.all { id -> pool.any { it.id == id } })
    }

    @Test
    fun `botFioraPrioritizesKillableChampionsThenWeakestFollowers`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        val fioraUnit = UnitOnBoard(
            instanceId = "e_fiora",
            template = CardCatalog.getCard("card_fiora"),
            ownerIsPlayer = false,
            power = 9,
            health = 9,
            maxHealth = 9,
            keywords = setOf(Keyword.CHALLENGER)
        )

        // 1. Killable Champion present alongside followers -> Fiora challenges the Champion first
        val stateWithKillableChamp = CombatState(
            encounterNode = fioraNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 38,
            enemyMaxHp = 38,
            enemyHasAttackToken = true,
            enemyBoard = listOf(fioraUnit),
            playerBoard = listOf(
                UnitOnBoard("p_weak", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet()),
                UnitOnBoard("p_champ", CardCatalog.getCard("card_ashe"), true, 5, 3, 3, emptySet()),
                UnitOnBoard("p_strong", CardCatalog.getCard("card_guardian_follower"), true, 6, 6, 6, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterChampChallenge = EnemyAIController.executeTurn(stateWithKillableChamp)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterChampChallenge.phase)
        assertEquals("p_champ", afterChampChallenge.blockPairings["e_fiora"])

        // 2. Champion cannot be killed (20/20) -> Fiora challenges the weakest follower (p_weak 2/2 over p_strong 6/6)
        val stateWithUnkillableChamp = stateWithKillableChamp.copy(
            playerBoard = listOf(
                UnitOnBoard("p_strong", CardCatalog.getCard("card_guardian_follower"), true, 6, 6, 6, emptySet()),
                UnitOnBoard("p_champ_big", CardCatalog.getCard("card_garen"), true, 20, 20, 20, emptySet()),
                UnitOnBoard("p_weak", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
            )
        )
        val afterWeakFollowerChallenge = EnemyAIController.executeTurn(stateWithUnkillableChamp)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterWeakFollowerChallenge.phase)
        assertEquals("p_weak", afterWeakFollowerChallenge.blockPairings["e_fiora"])
    }

    @Test
    fun `botViegoPrioritizesDealingDamageToPlayerNexus`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        val viegoNode = adv.mapNodes.first { it.id == "s5_viego" }

        // 1. Viego has Attack Token + attacker on board + Possession in hand -> steals player's blocker before attacking
        val stealState = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 25,
            playerMaxHp = 30,
            enemyNexusHp = 60,
            enemyMaxHp = 60,
            enemyMana = 6,
            enemyMaxMana = 6,
            enemyHasAttackToken = true,
            enemyHand = listOf(CardCatalog.getCard("card_possession")),
            enemyBoard = listOf(
                UnitOnBoard("e_viego", CardCatalog.getCard("card_viego"), false, 9, 8, 8, setOf(Keyword.FEARSOME))
            ),
            playerBoard = listOf(
                UnitOnBoard("p_blocker", CardCatalog.getCard("card_guardian_follower"), true, 5, 5, 5, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterPossessCast = EnemyAIController.executeTurn(stealState)
        assertTrue(afterPossessCast.spellStack.any { it.card.id == "card_possession" && it.targetUnitId == "p_blocker" })

        // 2. Viego pushes Ephemeral Mist + Overwhelm Dragon + Viego into attack for Nexus damage even with blocker present
        val attackState = CombatState(
            encounterNode = viegoNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = adv.mutators,
            playerNexusHp = 25,
            playerMaxHp = 30,
            enemyNexusHp = 60,
            enemyMaxHp = 60,
            enemyMana = 0,
            enemyMaxMana = 6,
            enemyHasAttackToken = true,
            enemyBoard = listOf(
                UnitOnBoard("e_viego", CardCatalog.getCard("card_viego"), false, 9, 8, 8, setOf(Keyword.FEARSOME)),
                UnitOnBoard("e_dragon", CardCatalog.getCard("card_camavoran_dragon"), false, 6, 6, 6, setOf(Keyword.OVERWHELM, Keyword.FEARSOME)),
                UnitOnBoard("e_mist", CardCatalog.getCard("card_encroaching_mist"), false, 3, 3, 3, setOf(Keyword.EPHEMERAL))
            ),
            playerBoard = listOf(
                UnitOnBoard("p_small", CardCatalog.getCard("card_cithria"), true, 2, 3, 3, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        val afterAttack = EnemyAIController.executeTurn(attackState)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, afterAttack.phase)
        assertTrue(afterAttack.attackingUnitIds.containsAll(listOf("e_viego", "e_dragon", "e_mist")))
    }

    @Test
    fun `shadowIsles5StarNewPowersCardsItemsAndMechanicsWorkCorrectly`() {
        val adv = AdventureCatalog.getAdventure("adv_shadow_isles_5star")
        assertEquals(14, adv.mapNodes.size)
        val b204 = adv.mapNodes.first { it.id == "s5_b204" }
        val b118 = adv.mapNodes.first { it.id == "s5_b118" }
        val b277 = adv.mapNodes.first { it.id == "s5_b277" }
        val fioraNode = adv.mapNodes.first { it.id == "s5_fiora" }
        val b184 = adv.mapNodes.first { it.id == "s5_b184" }
        val b178 = adv.mapNodes.first { it.id == "s5_b178" }
        val viegoNode = adv.mapNodes.first { it.id == "s5_viego" }
        assertEquals(45, fioraNode.enemyMaxHp)
        assertEquals(4, fioraNode.enemyStartingMana)
        assertEquals(60, viegoNode.enemyMaxHp)
        assertEquals(5, viegoNode.enemyStartingMana)

        val logs = mutableListOf<String>()

        // 1. ROYAL_STRENGTH (Sức Mạnh Hoàng Gia - B204): +1|+1 bonus whenever ally gains stats from another card
        var sRoyal = CombatState(
            encounterNode = b204,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 35,
            enemyMaxHp = 35,
            enemyBoard = listOf(UnitOnBoard("e_cith", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        )
        sRoyal = CombatEngine.summonEnemyUnitFromPool(sRoyal, CardCatalog.getCard("card_laurent_bladekeeper"), 0, logs)
        val boostedCith = sRoyal.enemyBoard.first { it.instanceId == "e_cith" }
        // Base 2/2 + Laurent(+2|+2) + Royal Strength(+1|+1) = 5/5
        assertEquals(5, boostedCith.power)
        assertEquals(5, boostedCith.health)

        // 2. CREEPING_WEB (Lưới Nhện Rình Rập - B118): Round start summons Spiderling if none; enemy Spider death deals 1 to player Nexus
        var sWeb = CombatState(
            encounterNode = b118,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 35,
            enemyMaxHp = 35,
            playerDrawPile = listOf(HandCardInstance("p_draw_1", CardCatalog.getCard("card_cithria"), effectiveCost = 1)),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        sWeb = CombatEngine.advanceToNextRound(sWeb, logs)
        val spider = sWeb.enemyBoard.firstOrNull { it.template.id == "card_spiderling" }
        assertNotNull(spider)
        sWeb = CombatEngine.removeUnit(sWeb, spider!!.instanceId, isEnemy = true, logs = logs)
        assertEquals(29, sWeb.playerNexusHp)

        // 3. CURSE_OF_TORMENT (Lời Nguyền Thống Khổ - B277): Surviving units on dying unit's board gain +1|+1
        var sTorment = CombatState(
            encounterNode = b277,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 35,
            enemyMaxHp = 35,
            enemyBoard = listOf(
                UnitOnBoard("e_dead", CardCatalog.getCard("card_hapless_aristocrat"), false, 2, 1, 1, emptySet()),
                UnitOnBoard("e_surv", CardCatalog.getCard("card_fading_icon"), false, 3, 1, 1, emptySet())
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        sTorment = CombatEngine.removeUnit(sTorment, "e_dead", isEnemy = true, logs = logs)
        val survTorment = sTorment.enemyBoard.first { it.instanceId == "e_surv" }
        assertEquals(4, survTorment.power)
        assertEquals(2, survTorment.health)

        // 4. DEMACIA_FORTITUDE (Lá Chắn Thép Demacia - B184): Enemy surviving >0 damage gains +1|+1
        var sFort = CombatState(
            encounterNode = b184,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 35,
            enemyMaxHp = 35,
            enemyBoard = listOf(UnitOnBoard("e_bear", CardCatalog.getCard("card_badgerbear"), false, 4, 6, 6, emptySet())),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        sFort = CombatResolutionEngine.damageUnit(sFort, "e_bear", isEnemy = true, damage = 2, isSpell = false, logs = logs)
        val survBear = sFort.enemyBoard.first { it.instanceId == "e_bear" }
        assertEquals(5, survBear.power)
        assertEquals(5, survBear.health)
        assertEquals(7, survBear.maxHealth)

        // 5. UNDYING_LEGION (Đoàn Quân Bất Tử - B178): Game start Soul Shepherd; Round End revives 1 dead ally
        val sUndying = CombatEngine.createEncounter(
            runState = RunState(
                runId = "r_undying_test",
                adventureId = adv.id,
                championId = "champ_anivia",
                currentNodeId = b178.id,
                completedNodeIds = emptyList(),
                currentNexusHp = 30,
                maxNexusHp = 30,
                gold = 0,
                rerollsRemaining = 0,
                revivesRemaining = 0,
                activePowerIds = emptyList(),
                runDeck = listOf(DeckCardEntry(cardId = "card_cithria", copies = 3))
            ),
            loadout = ChampionLoadout(championId = "champ_anivia"),
            adventure = adv,
            node = b178
        )
        assertTrue(sUndying.enemyBoard.any { it.template.id == "card_soul_shepherd" })
        val withOldTimer = CombatEngine.summonEnemyUnitFromPool(sUndying, CardCatalog.getCard("card_old_timer"), 0, logs)
        val oldTimerId = withOldTimer.enemyBoard.first { it.template.id == "card_old_timer" }.instanceId
        val afterDead = CombatEngine.removeUnit(withOldTimer, oldTimerId, isEnemy = true, logs = logs)
        val afterDeadAndEnd = CombatEngine.advanceToNextRound(afterDead, logs)
        // Abyssal Horror (Ephemeral) died at Round End -> UNDYING_LEGION revives the last unit that died this round (card_abyssal_horror)
        assertTrue(afterDeadAndEnd.enemyBoard.any { it.template.id == "card_soul_shepherd" })
        assertTrue(afterDeadAndEnd.enemyBoard.any { it.template.id == "card_abyssal_horror" })

        // 6. Old Timer Last Breath -> Abyssal Horror; Pesky Specter Last Breath -> 2 copies in opponent draw pile
        val oldAndPesky = CombatState(
            encounterNode = b178,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 40,
            enemyMaxHp = 40,
            enemyBoard = listOf(
                UnitOnBoard("e_old", CardCatalog.getCard("card_old_timer"), false, 2, 1, 1, emptySet()),
                UnitOnBoard("e_pesky", CardCatalog.getCard("card_pesky_specter"), false, 2, 2, 2, setOf(Keyword.EPHEMERAL))
            ),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        val afterOld = CombatEngine.removeUnit(oldAndPesky, "e_old", isEnemy = true, logs = logs)
        assertTrue(afterOld.enemyBoard.any { it.template.id == "card_abyssal_horror" })
        val afterPesky = CombatEngine.removeUnit(afterOld, "e_pesky", isEnemy = true, logs = logs)
        assertEquals(2, afterPesky.playerDrawPile.count { it.template.id == "card_pesky_specter" })

        // 7. Shark Chariot revives on Ephemeral ally attack (Player side)
        val sharkAttackState = CombatState(
            encounterNode = b178,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 40,
            enemyMaxHp = 40,
            playerHasAttackToken = true,
            playerDeadSharkChariots = 1,
            playerBoard = listOf(
                UnitOnBoard("p_eph", CardCatalog.getCard("card_encroaching_mist"), true, 2, 2, 2, setOf(Keyword.EPHEMERAL))
            ),
            attackingUnitIds = listOf("p_eph"),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        val afterSharkAttack = CombatResolutionEngine.commitPlayerAttack(sharkAttackState)
        assertEquals(0, afterSharkAttack.playerDeadSharkChariots)
        assertTrue(afterSharkAttack.playerBoard.any { it.template.id == "card_shark_chariot" })
        assertEquals(2, afterSharkAttack.attackingUnitIds.size)

        // 8. Nightfall (Stygian Onlooker & Evershade Stalker), Riposte, Despair, Skittering Recluse Skill, and item_mana_vitality
        val vitalityItem = CardCatalog.getItem("item_mana_vitality")
        val stygian = HandCardInstance("h_stygian", CardCatalog.getCard("card_stygian_onlooker"), attachedItems = listOf(vitalityItem), effectiveCost = 1)
        val riposte = HandCardInstance("h_riposte", CardCatalog.getCard("card_riposte"), effectiveCost = 4)
        val despair = HandCardInstance("h_despair", CardCatalog.getCard("card_despair"), effectiveCost = 4)
        val cithria = HandCardInstance("h_cith", CardCatalog.getCard("card_cithria"), effectiveCost = 1)

        var sPlay = CombatState(
            encounterNode = fioraNode,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 20,
            playerMaxHp = 30,
            enemyNexusHp = 45,
            enemyMaxHp = 45,
            playerMana = 10,
            playerMaxMana = 10,
            playerSpellMana = 3,
            playerHand = listOf(cithria, stygian, riposte, despair),
            playerHasAttackToken = true,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        sPlay = CombatEngine.playCardFromHand(sPlay, "h_cith")
            .copy(priorityHolder = PriorityHolder.PLAYER)
        sPlay = CombatEngine.playCardFromHand(sPlay, "h_stygian")
        val stygianUnit = sPlay.playerBoard.first { it.template.id == "card_stygian_onlooker" }
        // Nightfall +2|+0 triggered -> 4|1
        assertEquals(4, stygianUnit.power)
        // item_mana_vitality: after paying 1 mana from 9 -> 8 remaining -> heals +8 Nexus (20 -> 28)
        assertEquals(28, sPlay.playerNexusHp)

        // Cast Riposte (Burst) on Stygian -> +3|+0 (7|1) + Barrier
        sPlay = CombatEngine.playCardFromHand(
            sPlay.copy(priorityHolder = PriorityHolder.PLAYER),
            "h_riposte",
            targetUnitId = stygianUnit.instanceId
        )
        val riposted = sPlay.playerBoard.first { it.instanceId == stygianUnit.instanceId }
        assertEquals(7, riposted.power)
        assertTrue(riposted.hasBarrier)

        // Cast Despair (Slow -> stack) on Stygian -> deals 7 to Enemy Nexus & kills Stygian
        sPlay = CombatEngine.playCardFromHand(sPlay, "h_despair", targetUnitId = riposted.instanceId)
        val afterDespair = CombatEngine.resolveSpellStack(sPlay)
        assertEquals(38, afterDespair.enemyNexusHp)
        assertFalse(afterDespair.playerBoard.any { it.instanceId == riposted.instanceId })

        // Evershade Stalker Nightfall summons Ephemeral Skittering Recluse WITHOUT triggering skill_skittering_recluse
        val stalker = HandCardInstance("h_stalk", CardCatalog.getCard("card_evershade_stalker"), effectiveCost = 5)
        val recluse = HandCardInstance("h_rec", CardCatalog.getCard("card_skittering_recluse"), effectiveCost = 3)
        var sNight = CombatState(
            encounterNode = b118,
            adventure = adv,
            championId = "champ_anivia",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 35,
            enemyMaxHp = 35,
            playerMana = 10,
            playerMaxMana = 10,
            playerCardsPlayedThisRound = 1,
            playerHand = listOf(stalker, recluse),
            enemyBoard = listOf(UnitOnBoard("e_1", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())),
            playerHasAttackToken = true,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        sNight = CombatEngine.playCardFromHand(sNight, "h_stalk")
        assertTrue(sNight.spellStack.isEmpty())
        assertTrue(sNight.playerBoard.any { it.template.id == "card_skittering_recluse" && it.keywords.contains(Keyword.EPHEMERAL) })

        // Direct Skittering Recluse summon queues skill_skittering_recluse -> deals 1 to all enemies & Nexus
        sNight = CombatEngine.playCardFromHand(
            sNight.copy(priorityHolder = PriorityHolder.PLAYER),
            "h_rec"
        )
        assertEquals(1, sNight.spellStack.size)
        val afterSkill = CombatEngine.resolveSpellStack(sNight)
        assertEquals(34, afterSkill.enemyNexusHp)
        assertEquals(1, afterSkill.enemyBoard.first { it.instanceId == "e_1" }.health)
    }
}
