package com.example

import com.example.data.local.dao.GameDao
import com.example.data.local.entity.ChampionLoadoutEntity
import com.example.data.local.entity.PlayerMetaEntity
import com.example.data.local.entity.SavedRunEntity
import com.example.data.repository.GameRepository
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.ChampionLoadout
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.NodeType
import com.example.model.PowerCatalog
import com.example.model.RunState
import com.example.model.UnitOnBoard
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.finishCombatVictory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

private class BaronNashorFakeGameDao : GameDao {
    private val loadouts = MutableStateFlow<List<ChampionLoadoutEntity>>(emptyList())
    private val meta = MutableStateFlow<PlayerMetaEntity?>(null)
    private val savedRun = MutableStateFlow<SavedRunEntity?>(null)

    override fun observeChampionLoadouts(): Flow<List<ChampionLoadoutEntity>> = loadouts
    override suspend fun getChampionLoadout(id: String): ChampionLoadoutEntity? =
        loadouts.value.find { it.championId == id }

    override suspend fun upsertChampionLoadout(entity: ChampionLoadoutEntity) {
        loadouts.value = loadouts.value.filterNot { it.championId == entity.championId } + entity
    }

    override suspend fun upsertAllChampionLoadouts(entities: List<ChampionLoadoutEntity>) {
        val ids = entities.map { it.championId }.toSet()
        loadouts.value = loadouts.value.filterNot { ids.contains(it.championId) } + entities
    }

    override fun observePlayerMeta(): Flow<PlayerMetaEntity?> = meta
    override suspend fun getPlayerMeta(): PlayerMetaEntity? = meta.value
    override suspend fun upsertPlayerMeta(entity: PlayerMetaEntity) {
        meta.value = entity
    }

    override suspend fun deleteOtherChampionLoadouts(keepId: String) {
        loadouts.value = loadouts.value.filter { it.championId == keepId }
    }

    override fun observeSavedRun(): Flow<SavedRunEntity?> = savedRun
    override suspend fun getSavedRun(): SavedRunEntity? = savedRun.value
    override suspend fun upsertSavedRun(entity: SavedRunEntity) {
        savedRun.value = entity
    }

    override suspend fun clearSavedRun() {
        savedRun.value = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BaronNashorMapAndPowersUnitTest {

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
        powerIds: List<String>,
        playerHand: List<HandCardInstance> = emptyList(),
        playerDrawPile: List<HandCardInstance> = emptyList(),
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        playerMana: Int = 10,
        playerMaxMana: Int = 10,
        playerSpellMana: Int = 3,
        playerHasAttackToken: Boolean = true,
        adventureId: String = "adv_baron_nashor"
    ): CombatState {
        val adv = AdventureCatalog.getAdventure(adventureId)
        val fallbackNode = AdventureCatalog.getAdventure("adv_demacia_outskirts").mapNodes.first { it.id == "d_fight_1a" }
        return CombatState(
            encounterNode = fallbackNode,
            adventure = adv,
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = powerIds.map { CardCatalog.getPower(it) },
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            playerMana = playerMana,
            playerMaxMana = playerMaxMana,
            playerSpellMana = playerSpellMana,
            playerHasAttackToken = playerHasAttackToken,
            playerHand = playerHand,
            playerDrawPile = playerDrawPile,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
    }

    @Test
    fun `baron nashor map structure and custom 9-power pool are properly configured`() {
        val adv = AdventureCatalog.findAdventureOrNull("adv_baron_nashor")
        assertNotNull(adv)
        adv!!
        assertEquals(9, adv.customPowerPoolIds.distinct().size)
        assertEquals(PowerCatalog.baronNashorPowerIds.toSet(), adv.customPowerPoolIds.toSet())
        adv.customPowerPoolIds.forEach { powerId ->
            assertNotNull("Power $powerId must resolve", CardCatalog.findPowerOrNull(powerId))
        }
        assertEquals(listOf("mut_deadly", "mut_baron_minions"), adv.mutators.map { it.id })

        val nodes = adv.mapNodes
        assertEquals(6, nodes.size)
        assertEquals(NodeType.START, nodes[0].type)
        assertEquals(listOf("bn_power_1"), nodes[0].nextNodeIds)
        assertEquals(NodeType.POWER_NODE, nodes[1].type)
        assertEquals(listOf("bn_power_2"), nodes[1].nextNodeIds)
        assertEquals(NodeType.POWER_NODE, nodes[2].type)
        assertEquals(listOf("bn_deck_item"), nodes[2].nextNodeIds)
        assertEquals(NodeType.ITEM_CHEST, nodes[3].type)
        assertFalse(nodes[3].isChampionItemNode)
        assertEquals(listOf("bn_champ_item"), nodes[3].nextNodeIds)
        assertEquals(NodeType.ITEM_CHEST, nodes[4].type)
        assertTrue(nodes[4].isChampionItemNode)
        assertEquals(listOf("bn_boss"), nodes[4].nextNodeIds)
        assertEquals("bn_boss", nodes[5].id)
        assertEquals(NodeType.FINAL_BOSS, nodes[5].type)
        assertEquals("Vực Thẳm", nodes[5].enemyPowerTitle)
        assertEquals(1000, nodes[5].enemyMaxHp)
        assertEquals(5, nodes[5].enemyStartingMana)
        assertTrue(nodes[5].nextNodeIds.isEmpty())
    }

    @Test
    fun `bn_boss encounter summons Baron Nashor with Deadly and Minions buffs and doubles enemy spell and skill damage`() {
        val adv = AdventureCatalog.getAdventure("adv_baron_nashor")
        val bossNode = adv.mapNodes.first { it.id == "bn_boss" }
        val runState = RunState(
            runId = "test_bn_1",
            adventureId = adv.id,
            championId = "champ_lux",
            currentNodeId = "bn_champ_item",
            completedNodeIds = listOf("bn_start", "bn_power_1", "bn_power_2", "bn_deck_item", "bn_champ_item"),
            currentNexusHp = 40,
            maxNexusHp = 40,
            gold = 0,
            rerollsRemaining = 2
        )
        val loadout = ChampionLoadout(
            championId = "champ_lux",
            isUnlocked = true,
            starLevel = 1,
            championLevel = 10
        )

        var state = RoundEngine.createEncounter(
            runState = runState,
            loadout = loadout,
            adventure = adv,
            node = bossNode,
            rng = Random(42),
            rngSeed = 42L
        )
        assertEquals(1000, state.enemyMaxHp)
        assertEquals(1000, state.enemyNexusHp)
        assertEquals(5, state.enemyMana)
        assertEquals(5, state.enemyMaxMana)

        val baron = state.enemyBoard.firstOrNull { it.template.id == "card_baron_nashor" }
        assertNotNull("Baron Nashor must be summoned at game start under Vực Thẳm", baron)
        baron!!
        // Base 2|200 -> Quái Lính (+0|+4 -> 2|204, Kích Động, 2 Khí Lực) -> Chí Tử (+50% ceil = +1|+102) => 3|306
        assertEquals(3, baron.power)
        assertEquals(306, baron.health)
        assertEquals(306, baron.maxHealth)
        assertTrue(baron.keywords.contains(Keyword.AGITATED))
        assertTrue(baron.keywords.contains(Keyword.IMPACT))
        assertEquals(2, baron.impactStacks)

        // Verify enemy unit summon gets Quái Lính + Chí Tử and queues skill with doubled damage
        val logs = mutableListOf<String>()
        state = SpellResolver.summonEnemyUnitFromPool(
            state = state,
            chosen = CardCatalog.getCard("card_skittering_recluse"), // 2|2, Skill deals 1 to all enemies + Nexus
            spendMana = 0,
            logs = logs,
            rng = Random(42),
            overrideUnitId = "enemy_recluse"
        )
        val recluse = state.enemyBoard.first { it.instanceId == "enemy_recluse" }
        // Base 2|2 -> Quái Lính (+0|+4 -> 2|6) -> Chí Tử (+50% ceil = +1|+3) => 3|9
        assertEquals(3, recluse.power)
        assertEquals(9, recluse.health)
        assertTrue(recluse.keywords.contains(Keyword.AGITATED))
        assertTrue(recluse.keywords.contains(Keyword.IMPACT))
        assertEquals(2, recluse.impactStacks)

        // Skill damage doubled from 1 -> 2 by Chí Tử
        val hpBeforeSkill = state.playerNexusHp
        state = CombatEngine.resolveSpellStack(state, rng = Random(42))
        assertEquals(hpBeforeSkill - 2, state.playerNexusHp)

        // Enemy fast spell damage doubled from 2 -> 4 by Chí Tử
        val hpBeforeSpell = state.playerNexusHp
        state = CombatEngine.resolveSingleSpellEffect(
            state = state,
            card = CardCatalog.getCard("card_mystic_shot"),
            sourceIsPlayer = false,
            targetUnitId = "PLAYER_NEXUS",
            logs = logs,
            rng = Random(42)
        )
        assertEquals(hpBeforeSpell - 4, state.playerNexusHp)
    }

    @Test
    fun `killing enemy Baron Nashor under Vuc Tham wins immediately regardless of enemy nexus hp`() {
        val adv = AdventureCatalog.getAdventure("adv_baron_nashor")
        val bossNode = adv.mapNodes.first { it.id == "bn_boss" }
        val runState = RunState(
            runId = "test_bn_2",
            adventureId = adv.id,
            championId = "champ_lux",
            currentNodeId = "bn_champ_item",
            completedNodeIds = listOf("bn_start", "bn_power_1", "bn_power_2", "bn_deck_item", "bn_champ_item"),
            currentNexusHp = 40,
            maxNexusHp = 40,
            gold = 0,
            rerollsRemaining = 2
        )
        val loadout = ChampionLoadout(
            championId = "champ_lux",
            isUnlocked = true,
            starLevel = 1,
            championLevel = 10
        )

        var state = RoundEngine.createEncounter(
            runState = runState,
            loadout = loadout,
            adventure = adv,
            node = bossNode,
            rng = Random(7),
            rngSeed = 7L
        )
        val baron = state.enemyBoard.first { it.template.id == "card_baron_nashor" }
        val logs = mutableListOf<String>()
        // Lethal damage kills Baron Nashor -> triggers Vực Thẳm win even while enemyNexusHp == 1000
        state = CombatResolutionEngine.damageUnit(
            state = state,
            unitId = baron.instanceId,
            isEnemy = true,
            damage = 400,
            isSpell = true,
            logs = logs
        )
        assertEquals(CombatPhase.GAME_OVER, state.phase)
        assertEquals(true, state.playerWon)
        assertEquals(1000, state.enemyNexusHp)

        // Subsequent checkGameOver does not overwrite instant victory
        val checked = CombatResolutionEngine.checkGameOver(state.copy(playerNexusHp = 0))
        assertEquals(CombatPhase.GAME_OVER, checked.phase)
        assertEquals(true, checked.playerWon)

        // Contrast: killing enemy Baron Nashor without Vực Thẳm does NOT auto-win when enemy Nexus > 0
        var normalState = baseState(powerIds = emptyList(), adventureId = "adv_demacia_outskirts")
        normalState = SpellResolver.summonEnemyUnitFromPool(
            state = normalState,
            chosen = CardCatalog.getCard("card_baron_nashor"),
            spendMana = 0,
            logs = logs,
            overrideUnitId = "non_abyss_baron"
        )
        normalState = CombatResolutionEngine.damageUnit(
            state = normalState,
            unitId = "non_abyss_baron",
            isEnemy = true,
            damage = 300,
            isSpell = true,
            logs = logs
        )
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, normalState.phase)
        assertEquals(null, normalState.playerWon)
    }

    @Test
    fun `pow_bn_nexus_30 adds 30 max and current nexus hp at game start`() {
        val state = RoundEngine.applyRoundStartHooks(
            state = baseState(powerIds = listOf("pow_bn_nexus_30")),
            isGameStart = true,
            rng = Random(42)
        )
        assertEquals(70, state.playerMaxHp)
        assertEquals(70, state.playerNexusHp)
    }

    @Test
    fun `pow_bn_five_cost_scaling buffs existing and future 5-plus cost units per 1-2 cost summoned`() {
        val logs = mutableListOf<String>()
        var s = baseState(powerIds = listOf("pow_bn_five_cost_scaling"))

        // Play a 5-cost unit first (0 low-cost summoned so far -> base stats)
        val fiveCostTmpl = CardCatalog.getCard("card_radiant_guardian") // 5 mana 4/5
        val (s1, firstFiveId) = SpellResolver.summonPlayerUnit(
            state = s,
            card = RoundEngine.createHandInstance(fiveCostTmpl),
            logs = logs
        )
        s = s1
        val guardianBefore = s.playerBoard.first { it.instanceId == firstFiveId }
        assertEquals(fiveCostTmpl.basePower, guardianBefore.power)
        assertEquals(fiveCostTmpl.baseHealth, guardianBefore.health)

        // Summon a 1-cost unit and a 2-cost unit
        val oneCostTmpl = CardCatalog.getCard("card_cithria") // 1 mana
        val twoCostTmpl = CardCatalog.getCard("card_laurent_protege").copy(cost = 2)
        s = SpellResolver.summonPlayerUnit(s, RoundEngine.createHandInstance(oneCostTmpl), logs).first
        s = SpellResolver.summonPlayerUnit(s, RoundEngine.createHandInstance(twoCostTmpl), logs).first

        assertEquals(2, s.playerOneTwoCostSummonedCount)
        val guardianAfter = s.playerBoard.first { it.instanceId == firstFiveId }
        assertEquals(fiveCostTmpl.basePower + 2, guardianAfter.power)
        assertEquals(fiveCostTmpl.baseHealth + 2, guardianAfter.health)

        // Summon a second 5-cost unit -> enters with +2|+2 already applied
        val (s2, secondFiveId) = SpellResolver.summonPlayerUnit(
            state = s,
            card = RoundEngine.createHandInstance(fiveCostTmpl),
            logs = logs
        )
        val secondGuardian = s2.playerBoard.first { it.instanceId == secondFiveId }
        assertEquals(fiveCostTmpl.basePower + 2, secondGuardian.power)
        assertEquals(fiveCostTmpl.baseHealth + 2, secondGuardian.health)
    }

    @Test
    fun `P0914 grants plus1 plus1 per attached item capped at 3`() {
        val unitTmpl = CardCatalog.getCard("card_cithria")
        val item = CardCatalog.items.first { it.bonusPower == 0 && it.bonusHealth == 0 && it.spiritStacks == 0 }
        val fourItemsCard = RoundEngine.createHandInstance(unitTmpl).copy(
            attachedItems = List(4) { item }
        )
        val (s, unitId) = SpellResolver.summonPlayerUnit(
            state = baseState(powerIds = listOf("P0914")),
            card = fourItemsCard,
            logs = mutableListOf()
        )
        val summoned = s.playerBoard.first { it.instanceId == unitId }
        assertEquals(unitTmpl.basePower + 3, summoned.power)
        assertEquals(unitTmpl.baseHealth + 3, summoned.health)
    }

    @Test
    fun `pow_bn_replicator_spell gives unique slow spell that creates exact permanent clone`() {
        val logs = mutableListOf<String>()
        var s = RoundEngine.applyRoundStartHooks(
            state = baseState(powerIds = listOf("pow_bn_replicator_spell")),
            isGameStart = true,
            rng = Random(7)
        )
        assertEquals(1, s.playerHand.count { it.template.id == "card_may_sao_chep" })

        // Does not create another copy on next round
        s = RoundEngine.advanceToNextRound(s, logs, Random(7))
        assertEquals(1, s.playerHand.count { it.template.id == "card_may_sao_chep" })

        // Place an ally with custom stats and keywords on board
        val allyTmpl = CardCatalog.getCard("card_cithria")
        val buffedAlly = UnitOnBoard(
            instanceId = "u_buffed",
            template = allyTmpl,
            ownerIsPlayer = true,
            power = 9,
            health = 7,
            maxHealth = 10,
            keywords = setOf(Keyword.OVERWHELM, Keyword.TOUGH),
            impactStacks = 2,
            hasSpellShield = true
        )
        s = s.copy(
            playerBoard = listOf(buffedAlly),
            playerMana = 10,
            playerMaxMana = 10,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        val replicatorCard = s.playerHand.first { it.template.id == "card_may_sao_chep" }
        assertTrue(CombatEngine.canPlayCard(s, replicatorCard))
        s = CombatEngine.playCardFromHand(s, replicatorCard.instanceId, targetUnitId = buffedAlly.instanceId, rng = Random(7))
        // Resolve the Slow spell on the stack
        s = CombatEngine.resolveSpellStack(s, rng = Random(7))

        assertEquals(2, s.playerBoard.size)
        val clone = s.playerBoard.first { it.instanceId != buffedAlly.instanceId }
        assertEquals(9, clone.power)
        assertEquals(7, clone.health)
        assertEquals(10, clone.maxHealth)
        assertEquals(2, clone.impactStacks)
        assertTrue(clone.hasSpellShield)
        assertFalse(clone.keywords.contains(Keyword.EPHEMERAL))
        assertTrue(clone.keywords.contains(Keyword.OVERWHELM))
        assertTrue(clone.keywords.contains(Keyword.TOUGH))
        assertEquals(0, s.playerHand.count { it.template.id == "card_may_sao_chep" })
    }

    @Test
    fun `pow_bn_round_start_discount_4plus discounts one 4-plus cost card in hand by 1`() {
        val lowCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria")) // cost 1
        val highCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_radiant_guardian")) // cost 5
        val s = RoundEngine.applyRoundStartHooks(
            state = baseState(
                powerIds = listOf("pow_bn_round_start_discount_4plus"),
                playerHand = listOf(lowCard, highCard)
            ),
            isGameStart = false,
            rng = Random(1)
        )
        assertEquals(1, s.effectivePlayCost(s.playerHand[0]))
        assertEquals(4, s.effectivePlayCost(s.playerHand[1]))
    }

    @Test
    fun `pow_bn_first_enemy_frostbite frostbites only first enemy summoned each round`() {
        val logs = mutableListOf<String>()
        var s = baseState(powerIds = listOf("pow_bn_first_enemy_frostbite"))
        val enemyTmpl = CardCatalog.getCard("card_badgerbear") // 3/4

        s = SpellResolver.summonEnemyUnitFromPool(s, enemyTmpl, spendMana = 0, logs = logs, rng = Random(1), overrideUnitId = "e1")
        s = SpellResolver.summonEnemyUnitFromPool(s, enemyTmpl, spendMana = 0, logs = logs, rng = Random(1), overrideUnitId = "e2")

        val e1 = s.enemyBoard.first { it.instanceId == "e1" }
        val e2 = s.enemyBoard.first { it.instanceId == "e2" }
        assertTrue(e1.isFrostbitten)
        assertEquals(0, e1.effectivePower)
        assertFalse(e2.isFrostbitten)
        // adv_baron_nashor has starRating >= 3.0f which grants +1|+1 to summoned enemy units
        assertEquals(enemyTmpl.basePower + 1, e2.effectivePower)

        // Next round resets the first-summon trigger
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        s = SpellResolver.summonEnemyUnitFromPool(s, enemyTmpl, spendMana = 0, logs = logs, rng = Random(1), overrideUnitId = "e3")
        val e3 = s.enemyBoard.first { it.instanceId == "e3" }
        assertTrue(e3.isFrostbitten)
    }

    @Test
    fun `pow_bn_allies_overwhelm grants overwhelm to allies`() {
        val unitTmpl = CardCatalog.getCard("card_cithria")
        val (s, unitId) = SpellResolver.summonPlayerUnit(
            state = baseState(powerIds = listOf("pow_bn_allies_overwhelm")),
            card = RoundEngine.createHandInstance(unitTmpl),
            logs = mutableListOf()
        )
        val summoned = s.playerBoard.first { it.instanceId == unitId }
        assertTrue(summoned.keywords.contains(Keyword.OVERWHELM))
    }

    @Test
    fun `pow_bn_attack_reduce_atk lowers enemy power equal to health lost when attacked`() {
        val logs = mutableListOf<String>()
        val attacker = UnitOnBoard(
            instanceId = "atk_1",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 3,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )
        val blocker = UnitOnBoard(
            instanceId = "blk_1",
            template = CardCatalog.getCard("card_uzgar"),
            ownerIsPlayer = false,
            power = 6,
            health = 7,
            maxHealth = 7,
            keywords = emptySet()
        )
        var s = baseState(
            powerIds = listOf("pow_bn_attack_reduce_atk"),
            playerBoard = listOf(attacker),
            enemyBoard = listOf(blocker)
        ).copy(
            attackingUnitIds = listOf("atk_1"),
            blockPairings = mapOf("atk_1" to "blk_1"),
            phase = CombatPhase.COMBAT_RESOLUTION_PHASE
        )

        s = CombatResolutionEngine.resolveCombatResolution(s, playerIsAttacking = true, logs = logs, rng = Random(1))
        val updatedBlocker = s.enemyBoard.first { it.instanceId == "blk_1" }
        assertEquals(4, updatedBlocker.health)
        assertEquals(3, updatedBlocker.power)
    }

    @Test
    fun `pow_bn_enemy_2hp_ping deals 1 damage only to summoned enemies with 2 or more health`() {
        val logs = mutableListOf<String>()
        var s = baseState(
            powerIds = listOf("pow_bn_enemy_2hp_ping"),
            adventureId = "adv_demacia_outskirts" // < 3.0★ so baseHealth is unmodified
        )
        val oneHpUnit = CardTemplate(
            id = "test_1hp",
            name = "1HP Unit",
            region = com.example.model.Region.SHADOW_ISLES,
            type = com.example.model.CardType.UNIT,
            cost = 1,
            basePower = 2,
            baseHealth = 1,
            description = ""
        )
        val fourHpUnit = CardCatalog.getCard("card_badgerbear") // 3/4

        s = SpellResolver.summonEnemyUnitFromPool(s, oneHpUnit, spendMana = 0, logs = logs, overrideUnitId = "e_1hp")
        s = SpellResolver.summonEnemyUnitFromPool(s, fourHpUnit, spendMana = 0, logs = logs, overrideUnitId = "e_4hp")

        val surviving1Hp = s.enemyBoard.firstOrNull { it.instanceId == "e_1hp" }
        val pinged4Hp = s.enemyBoard.first { it.instanceId == "e_4hp" }
        assertNotNull(surviving1Hp)
        assertEquals(1, surviving1Hp!!.health)
        assertEquals(fourHpUnit.baseHealth - 1, pinged4Hp.health)
    }

    @Test
    fun `viewmodel baron nashor flow drafts exclusively from 9-power pool then deck item then champion item`() = runTest(testDispatcher) {
        val dao = BaronNashorFakeGameDao()
        val repo = GameRepository(dao, testDispatcher)
        repo.ensureSeeded()
        repo.saveChampionLoadout(
            ChampionLoadout(
                championId = "champ_lux",
                isUnlocked = true,
                starLevel = 1,
                championLevel = 10
            )
        )
        val vm = GameViewModel(repo)
        advanceUntilIdle()

        vm.selectChampion("champ_lux")
        vm.startAdventure("adv_baron_nashor")
        advanceUntilIdle()

        val baronSet = PowerCatalog.baronNashorPowerIds.toSet()
        assertEquals(AppScreen.AdventureMap, vm.uiState.value.screen)
        assertEquals("bn_start", vm.uiState.value.activeRun?.currentNodeId)

        val baseDeck = CardCatalog.getChampion("champ_lux").baseDeck
        val activeRunDeck = vm.uiState.value.activeRun!!.runDeck
        assertEquals(baseDeck.size, activeRunDeck.size)
        baseDeck.forEach { baseEntry ->
            val runEntry = activeRunDeck.first { it.cardId == baseEntry.cardId }
            assertEquals(
                "Card ${baseEntry.cardId} should gain +2 copies on Hang Baron Nashor",
                baseEntry.copies + 2,
                runEntry.copies
            )
        }
        val expectedExpandedDeckSize = baseDeck.sumOf { it.copies + 2 }
        val previewBossState = RoundEngine.createEncounter(
            runState = vm.uiState.value.activeRun!!,
            loadout = vm.uiState.value.championLoadouts["champ_lux"]!!,
            adventure = AdventureCatalog.getAdventure("adv_baron_nashor"),
            node = AdventureCatalog.getAdventure("adv_baron_nashor").mapNodes.first { it.id == "bn_boss" },
            rng = Random(99),
            rngSeed = 99L
        )
        assertEquals(expectedExpandedDeckSize, previewBossState.playerHand.size + previewBossState.playerDrawPile.size)

        // Step 1: First power node
        vm.selectMapNode("bn_power_1")
        val firstOffers = vm.uiState.value.powerDraftOptions
        assertEquals(AppScreen.PowerDraft, vm.uiState.value.screen)
        assertEquals(3, firstOffers.size)
        assertTrue(firstOffers.all { it.id in baronSet })

        // Reroll stays in Baron Nashor pool
        if ((vm.uiState.value.activeRun?.rerollsRemaining ?: 0) > 0) {
            vm.rerollPowerDraft()
            val rerolled = vm.uiState.value.powerDraftOptions
            assertEquals(3, rerolled.size)
            assertTrue(rerolled.all { it.id in baronSet })
        }

        val picked1 = vm.uiState.value.powerDraftOptions.first()
        vm.pickPowerReward(picked1)
        advanceUntilIdle()
        assertEquals(AppScreen.AdventureMap, vm.uiState.value.screen)
        assertEquals(listOf(picked1.id), vm.uiState.value.activeRun?.activePowerIds)

        // Step 2: Second power node excludes already owned power and stays in Baron pool
        vm.selectMapNode("bn_power_2")
        val secondOffers = vm.uiState.value.powerDraftOptions
        assertEquals(AppScreen.PowerDraft, vm.uiState.value.screen)
        assertEquals(3, secondOffers.size)
        assertTrue(secondOffers.all { it.id in baronSet && it.id != picked1.id })

        val picked2 = secondOffers.first()
        vm.pickPowerReward(picked2)
        advanceUntilIdle()
        assertEquals(listOf(picked1.id, picked2.id), vm.uiState.value.activeRun?.activePowerIds)

        // Step 3: Random item for a deck card
        vm.selectMapNode("bn_deck_item")
        assertEquals(AppScreen.ItemChest, vm.uiState.value.screen)
        val deckItem = vm.uiState.value.chestOfferedItem
        assertNotNull(deckItem)
        assertTrue(vm.uiState.value.chestChampionItemOptions.isEmpty())

        val compatibleCardId = vm.uiState.value.activeRun!!.runDeck.first { entry ->
            val tmpl = CardCatalog.findCardOrNull(entry.cardId)
            tmpl != null && vm.isItemCompatibleWithCard(deckItem!!, tmpl)
        }.cardId
        vm.applyChestItemToCard(compatibleCardId)
        advanceUntilIdle()
        assertEquals(AppScreen.AdventureMap, vm.uiState.value.screen)
        assertTrue(
            vm.uiState.value.activeRun!!.runDeck
                .first { it.cardId == compatibleCardId }
                .attachedItemIds
                .contains(deckItem!!.id)
        )

        // Step 4: Champion item choice
        vm.selectMapNode("bn_champ_item")
        assertEquals(AppScreen.ItemChest, vm.uiState.value.screen)
        val champChoices = vm.uiState.value.chestChampionItemOptions
        assertTrue(champChoices.isNotEmpty())
        val chosenChampItem = champChoices.first()
        vm.applyChampionChestItem(chosenChampItem.id)
        advanceUntilIdle()
        assertEquals(AppScreen.AdventureMap, vm.uiState.value.screen)
        assertTrue(
            vm.uiState.value.activeRun!!.runDeck
                .first { it.cardId == "card_lux" }
                .attachedItemIds
                .contains(chosenChampItem.id)
        )

        // Step 5: Enter Final Boss Baron Nashor stage
        vm.selectMapNode("bn_boss")
        assertEquals(AppScreen.Combat, vm.uiState.value.screen)
        val bossCombat = vm.uiState.value.combatState
        assertNotNull(bossCombat)
        bossCombat!!
        assertEquals("bn_boss", bossCombat.encounterNode.id)
        assertEquals(listOf("mut_deadly", "mut_baron_minions"), bossCombat.mutators.map { it.id })
        val summonedBaron = bossCombat.enemyBoard.firstOrNull { it.template.id == "card_baron_nashor" }
        assertNotNull(summonedBaron)
        assertEquals(3, summonedBaron!!.power)
        assertEquals(306, summonedBaron.health)

        // Simulate defeating Baron Nashor -> Vực Thẳm wins combat -> complete FINAL_BOSS run
        val wonCombat = CombatResolutionEngine.damageUnit(
            state = bossCombat,
            unitId = summonedBaron.instanceId,
            isEnemy = true,
            damage = 500,
            isSpell = true,
            logs = mutableListOf()
        )
        assertEquals(CombatPhase.GAME_OVER, wonCombat.phase)
        assertEquals(true, wonCombat.playerWon)

        // Apply winning combat state via ViewModel and complete victory rewards
        vm._uiState.value = vm._uiState.value.copy(combatState = wonCombat)
        vm.finishCombatVictory()
        advanceUntilIdle()

        assertEquals(AppScreen.RunSummary, vm.uiState.value.screen)
        assertEquals(true, vm.uiState.value.runRewardsSummary?.isVictory)
        assertTrue(vm.uiState.value.legendProfile.completedAdventureIds.contains("adv_baron_nashor"))
    }

    @Test
    fun `2 impact deals 1 nexus damage twice instead of one 2-damage hit`() {
        val logs = mutableListOf<String>()
        // Part A: Enemy with 2 Impact strikes Tough player Nexus (Lissandra Lv2):
        // Each 1-damage Impact ping is reduced to 0 by Tough -> total 0 damage instead of 2-1=1
        val enemyAttacker = UnitOnBoard(
            instanceId = "e_imp2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 3,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.IMPACT),
            impactStacks = 2
        )
        val toughLissandra = UnitOnBoard(
            instanceId = "p_liss",
            template = CardCatalog.getCard("card_lissandra"),
            ownerIsPlayer = true,
            power = 3,
            health = 8,
            maxHealth = 8,
            keywords = emptySet(),
            isLeveledUp = true
        )
        val toughState = baseState(
            powerIds = emptyList(),
            playerBoard = listOf(toughLissandra),
            enemyBoard = listOf(enemyAttacker)
        ).copy(
            playerNexusHp = 40,
            attackingUnitIds = listOf("e_imp2"),
            blockPairings = mapOf("e_imp2" to "p_liss"),
            phase = CombatPhase.COMBAT_RESOLUTION_PHASE
        )
        val afterTough = CombatResolutionEngine.resolveCombatResolution(toughState, playerIsAttacking = false, logs = logs, rng = Random(1))
        assertEquals(40, afterTough.playerNexusHp)

        // Part B: Player ally with 2 Impact triggers pow_raiding_party twice (2 separate 1-dmg hits -> +2|+2 in hand)
        val handUnit = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val allyImp2 = UnitOnBoard(
            instanceId = "p_imp2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.IMPACT),
            impactStacks = 2
        )
        val enemyBlocker = UnitOnBoard(
            instanceId = "e_blk",
            template = CardCatalog.getCard("card_uzgar"),
            ownerIsPlayer = false,
            power = 2,
            health = 8,
            maxHealth = 8,
            keywords = emptySet()
        )
        val raidingState = baseState(
            powerIds = listOf("pow_raiding_party"),
            playerHand = listOf(handUnit),
            playerBoard = listOf(allyImp2),
            enemyBoard = listOf(enemyBlocker)
        ).copy(
            enemyNexusHp = 30,
            attackingUnitIds = listOf("p_imp2"),
            blockPairings = mapOf("p_imp2" to "e_blk"),
            phase = CombatPhase.COMBAT_RESOLUTION_PHASE
        )
        val afterRaiding = CombatResolutionEngine.resolveCombatResolution(raidingState, playerIsAttacking = true, logs = logs, rng = Random(1))
        assertEquals(28, afterRaiding.enemyNexusHp)
        assertEquals(2, afterRaiding.playerHand.first().bonusPower)
        assertEquals(2, afterRaiding.playerHand.first().bonusHealth)
    }
}
