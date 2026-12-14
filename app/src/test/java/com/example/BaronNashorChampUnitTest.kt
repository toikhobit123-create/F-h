package com.example

import com.example.data.repository.GameRepository
import com.example.engine.ChampionLevelUpEngine
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.RunState
import com.example.model.UnitOnBoard
import com.example.model.isTitanic
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.maxChampionForTesting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class BaronNashorChampUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun baseState(
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        round: Int = 1
    ): CombatState {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        return CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_baron_nashor",
            starLevel = 0,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 50,
            playerMaxHp = 50,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            playerMana = 10,
            playerMaxMana = 10,
            playerSpellMana = 3,
            playerHasAttackToken = true,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            round = round
        )
    }

    @Test
    fun `champ_baron_nashor uses boss deck has zero star powers and keeps valid art`() {
        val champ = CardCatalog.findChampionOrNull("champ_baron_nashor")
        assertNotNull(champ)
        champ!!

        assertEquals("Baron Nashor", champ.name)
        assertEquals(Region.RUNETERRA, champ.region)
        assertEquals("card_champ_baron_nashor", champ.cardId)
        assertEquals(0, champ.unlockFragmentCost)
        assertTrue(champ.starPowers.isEmpty())
        assertTrue(champ.constellationNodes.isEmpty())

        val baronCard = CardCatalog.findCardOrNull("card_champ_baron_nashor")
        assertNotNull(baronCard)
        baronCard!!
        assertEquals(CardType.CHAMPION, baronCard.type)
        assertTrue(baronCard.isChampion)
        assertEquals(9, baronCard.cost)
        assertEquals(2, baronCard.basePower)
        assertEquals(200, baronCard.baseHealth)
        assertEquals(Rarity.LEGENDARY, baronCard.rarity)
        assertFalse(baronCard.isCollectibleReward)
        assertTrue(baronCard.isTitanic())
        assertEquals("card_champ_baron_nashor", CardCatalog.championCardIdFor("champ_baron_nashor"))

        val bossNode = AdventureCatalog.getAdventure("adv_baron_nashor").mapNodes.first { it.id == "bn_boss" }
        val expectedDeckIds = listOf("card_champ_baron_nashor") + bossNode.enemyDeckCardIds
        assertEquals(expectedDeckIds, champ.baseDeck.map { it.cardId })
        assertEquals(20, champ.baseDeck.sumOf { it.copies })
        assertEquals(champ.baseDeck, CardCatalog.applyLevelDeckItems("champ_baron_nashor", champ.baseDeck, 30))

        assertNotNull(championPortraitRes("champ_baron_nashor"))
        champ.baseDeck.forEach { entry ->
            assertNotNull("Expected portrait for ${entry.cardId}", cardPortraitRes(entry.cardId))
            assertTrue("Expected full-frame art for ${entry.cardId}", isFullFrameCardArt(entry.cardId))
        }
        val spellId = CardCatalog.championSpellIdFor("card_champ_baron_nashor")
        assertEquals("card_baron_phuc_han", spellId)
        assertNotNull(cardPortraitRes("card_baron_phuc_han"))
        assertTrue(isFullFrameCardArt("card_baron_phuc_han"))
    }

    @Test
    fun `champ_baron_nashor seeds unlocked at zero stars and stays zero stars on max test button`() = runTest(testDispatcher) {
        val dao = FakeGameDao()
        val repo = GameRepository(dao, testDispatcher)
        repo.ensureSeeded()

        val seeded = repo.championLoadouts.first()["champ_baron_nashor"]
        assertNotNull(seeded)
        assertTrue(seeded!!.isUnlocked)
        assertEquals(0, seeded.starLevel)
        assertEquals(1, seeded.championLevel)
        assertEquals(3, seeded.unlockedRelicSlots)

        val vm = GameViewModel(repo)
        advanceUntilIdle()
        vm.maxChampionForTesting("champ_baron_nashor")
        advanceUntilIdle()

        val maxed = vm.uiState.value.championLoadouts["champ_baron_nashor"]!!
        assertEquals(30, maxed.championLevel)
        assertEquals(0, maxed.starLevel)
        assertEquals(3, maxed.unlockedRelicSlots)
    }

    @Test
    fun `champ_baron_nashor enters combat without star powers preserves immunities round end and champ spell`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_test",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 0, championLevel = 1)
        val combat = CombatEngine.createEncounter(run, loadout, adv, node, rngSeed = 7L)
        assertTrue(combat.playerHand.any { it.template.id == "card_champ_baron_nashor" })

        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val playerBaron = UnitOnBoard(
            instanceId = "p_champ_baron",
            template = baronTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 200,
            maxHealth = 200,
            keywords = emptySet()
        )
        val enemyWeak = UnitOnBoard(
            instanceId = "e_weak",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 5,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val secondBaronInHand = RoundEngine.createHandInstance(baronTmpl)
        var s = baseState(
            playerBoard = listOf(playerBaron),
            enemyBoard = listOf(enemyWeak),
            round = 3
        ).copy(playerHand = listOf(secondBaronInHand))

        // Sync champion spell in hand
        s = RoundEngine.syncChampionSpellsInHand(s)
        assertEquals("card_baron_phuc_han", s.playerHand.single().template.id)

        // Cannot auto-level on round 3 or via forced levelUpSpecificChampion
        s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs, isRoundStart = true)
        s = ChampionLevelUpEngine.levelUpSpecificChampion(s, "p_champ_baron", logs)
        assertFalse(s.playerBoard.single().isLeveledUp)

        // Immunities: silence, recall, obliterate, non-damage remove, transform
        s = CombatResolutionEngine.silenceUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.recallUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.obliterateUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.removeUnit(s, "p_champ_baron", isEnemy = false, logs = logs)
        s = CombatEngine.transformPlayerUnitToTemplate(s, "p_champ_baron", CardCatalog.getCard("card_cithria"), logs)
        val intactBaron = s.playerBoard.single()
        assertEquals("card_champ_baron_nashor", intactBaron.template.id)
        assertFalse(intactBaron.isSilenced)

        // Round End: enemy (5|2) strikes Baron -> Baron 195 HP; Baron (2 pow) kills enemy & gains +2|+0 -> 4|195
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertTrue(s.enemyBoard.isEmpty())
        val baronAfterEnd = s.playerBoard.single()
        assertEquals(4, baronAfterEnd.power)
        assertEquals(195, baronAfterEnd.health)

        // Casting card_baron_phuc_han shuffles a Baron Nashor champion copy into playerDrawPile
        val deckBefore = s.playerDrawPile.size
        s = CombatEngine.resolveSingleSpellEffect(
            state = s.copy(enemyBoard = listOf(enemyWeak.copy(instanceId = "e_killable"))),
            card = CardCatalog.getCard("card_baron_phuc_han"),
            sourceIsPlayer = true,
            targetUnitId = "e_killable",
            logs = logs,
            rng = Random(1)
        )
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_killable" })
        assertEquals(deckBefore + 1, s.playerDrawPile.size)
        assertTrue(s.playerDrawPile.any { it.template.id == "card_champ_baron_nashor" })
    }
}
