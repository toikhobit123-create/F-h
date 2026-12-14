package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.Keyword
import com.example.model.Region
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BaronNashorDeckUnitTest {

    private fun testCombatState(
        playerHandIds: List<String> = emptyList(),
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        playerMana: Int = 10,
        enemyMana: Int = 10,
        enemyVoidlingRoundKeyword: Keyword? = null
    ): CombatState {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val normalNode = adv.mapNodes.first { it.id == "d_fight_1a" }
        return CombatState(
            encounterNode = normalNode,
            adventure = adv.copy(mutators = emptyList()),
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 99,
            enemyMaxHp = 99,
            playerMana = playerMana,
            playerMaxMana = 10,
            playerSpellMana = 3,
            enemyMana = enemyMana,
            enemyMaxMana = 10,
            playerHasAttackToken = true,
            playerHand = playerHandIds.map { RoundEngine.createHandInstance(CardCatalog.getCard(it), isCreated = false) },
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            enemyVoidlingRoundKeyword = enemyVoidlingRoundKeyword,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
    }

    @Test
    fun `baron nashor boss node uses exact 9-card deck with portraits and Bandle City region`() {
        val adv = AdventureCatalog.getAdventure("adv_baron_nashor")
        val boss = adv.mapNodes.first { it.id == "bn_boss" }
        val expectedIds = listOf(
            "card_dong_bang_sieu_toc",
            "card_phuc_han",
            "card_linh_xu",
            "card_bo_hu_khong",
            "card_co_nhan_belveth",
            "card_dai_bac_hu_khong",
            "card_quai_vat_hu_khong",
            "card_su_gia_bay_dan",
            "card_noi_kinh_hoang_an_minh"
        )
        assertEquals(expectedIds, boss.enemyDeckCardIds)

        expectedIds.forEach { cardId ->
            val card = CardCatalog.findCardOrNull(cardId)
            assertNotNull("Card $cardId missing in CardCatalog", card)
            assertNotNull("Portrait missing for $cardId", cardPortraitRes(cardId))
            assertTrue("Expected full-frame card art for $cardId", isFullFrameCardArt(cardId))
        }
        assertNotNull(CardCatalog.findCardOrNull("skill_noi_kinh_hoang_an_minh"))
        assertNotNull(cardPortraitRes("skill_noi_kinh_hoang_an_minh"))
        assertTrue(isFullFrameCardArt("skill_noi_kinh_hoang_an_minh"))

        val linhXu = CardCatalog.getCard("card_linh_xu")
        assertEquals(Region.BANDLE_CITY, linhXu.region)
        assertEquals(Region.SHADOW_ISLES, linhXu.secondaryRegion)
        assertEquals(listOf(Region.BANDLE_CITY, Region.SHADOW_ISLES), linhXu.allRegions)

        assertEquals(1000, boss.enemyMaxHp)
        assertEquals(5, boss.enemyStartingMana)
        assertEquals(5, boss.enemyDeckCopiesPerCard)

        val champ = CardCatalog.getChampion("champ_lux")
        val boostedDeck = champ.baseDeck.map { it.copy(copies = it.copies + 2) }
        val encounterState = RoundEngine.createEncounter(
            runState = com.example.model.RunState(
                runId = "test_baron_46",
                adventureId = adv.id,
                championId = champ.id,
                currentNodeId = boss.id,
                completedNodeIds = emptyList(),
                currentNexusHp = 40,
                maxNexusHp = 40,
                gold = 0,
                rerollsRemaining = 0,
                runDeck = boostedDeck
            ),
            loadout = com.example.model.ChampionLoadout(
                championId = champ.id,
                isUnlocked = true,
                starLevel = 1,
                championLevel = 1
            ),
            adventure = adv,
            node = boss,
            rng = Random(42),
            rngSeed = 42L
        )
        assertEquals(1000, encounterState.enemyMaxHp)
        assertEquals(1000, encounterState.enemyNexusHp)
        assertEquals(5, encounterState.enemyMana)
        assertEquals(1, encounterState.enemyBoard.count { it.template.id == "card_baron_nashor" })
        val allDeckCards = encounterState.enemyHand + encounterState.enemyDrawPile
        assertEquals(45, allDeckCards.size)
        assertEquals(46, allDeckCards.size + encounterState.enemyBoard.count { it.template.id == "card_baron_nashor" })
        expectedIds.forEach { cardId ->
            assertEquals("Expected 5 copies of $cardId in boss deck", 5, allDeckCards.count { it.id == cardId })
        }
        assertEquals(0, allDeckCards.count { it.id == "card_baron_nashor" })
    }

    @Test
    fun `phuc han kills unit respects spellshield and baron nashor cannot be killed by non-damage`() {
        val logs = mutableListOf<String>()
        val shieldedUnit = UnitOnBoard(
            instanceId = "u_shield",
            template = CardCatalog.getCard("card_co_nhan_belveth"),
            ownerIsPlayer = true,
            power = 3,
            health = 1,
            maxHealth = 1,
            keywords = setOf(Keyword.SPELLSHIELD, Keyword.EVOLVE),
            hasSpellShield = true
        )
        val plainUnit = UnitOnBoard(
            instanceId = "u_plain",
            template = CardCatalog.getCard("card_linh_xu"),
            ownerIsPlayer = false,
            power = 2,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        val baronUnit = UnitOnBoard(
            instanceId = "eu_baron",
            template = CardCatalog.getCard("card_baron_nashor"),
            ownerIsPlayer = false,
            power = 2,
            health = 200,
            maxHealth = 200,
            keywords = emptySet()
        )
        val phucHan = CardCatalog.getCard("card_phuc_han")
        assertEquals(SpellSpeed.FAST, phucHan.spellSpeed)
        assertEquals(CardEffectType.VENGEANCE_KILL, phucHan.effectType)

        var state = testCombatState(
            playerBoard = listOf(shieldedUnit),
            enemyBoard = listOf(plainUnit, baronUnit)
        )

        // Enemy Vengeance hits player SpellShield unit -> pops SpellShield only
        state = CombatEngine.resolveSingleSpellEffect(
            state = state,
            card = phucHan,
            sourceIsPlayer = false,
            targetUnitId = "u_shield",
            logs = logs,
            rng = Random(1)
        )
        val shieldAfter = state.playerBoard.find { it.instanceId == "u_shield" }
        assertNotNull(shieldAfter)
        assertFalse(shieldAfter!!.hasSpellShield)

        // Player Vengeance kills plain enemy unit
        state = CombatEngine.resolveSingleSpellEffect(
            state = state,
            card = phucHan,
            sourceIsPlayer = true,
            targetUnitId = "u_plain",
            logs = logs,
            rng = Random(1)
        )
        assertTrue(state.enemyBoard.none { it.instanceId == "u_plain" })
        assertEquals(1, state.pendingEnemyMinionsNextRound)

        // Baron Nashor survives non-damage kill effect
        state = CombatEngine.resolveSingleSpellEffect(
            state = state,
            card = phucHan,
            sourceIsPlayer = true,
            targetUnitId = "eu_baron",
            logs = logs,
            rng = Random(1)
        )
        assertTrue(state.enemyBoard.any { it.instanceId == "eu_baron" })
    }

    @Test
    fun `linh xu last breath creates a copy in hand at next round start for both player and enemy`() {
        val logs = mutableListOf<String>()
        val playerMinion = UnitOnBoard(
            instanceId = "u_p_lx",
            template = CardCatalog.getCard("card_linh_xu"),
            ownerIsPlayer = true,
            power = 2,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        val enemyMinion = UnitOnBoard(
            instanceId = "u_e_lx",
            template = CardCatalog.getCard("card_linh_xu"),
            ownerIsPlayer = false,
            power = 2,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        var state = testCombatState(
            playerBoard = listOf(playerMinion),
            enemyBoard = listOf(enemyMinion)
        )
        state = CombatResolutionEngine.removeUnit(state, "u_p_lx", isEnemy = false, logs = logs, fromDamage = true)
        state = CombatResolutionEngine.removeUnit(state, "u_e_lx", isEnemy = true, logs = logs, fromDamage = true)

        assertEquals(1, state.pendingPlayerMinionsNextRound)
        assertEquals(1, state.pendingEnemyMinionsNextRound)
        assertTrue(state.playerHand.none { it.template.id == "card_linh_xu" })
        assertTrue(state.enemyHand.none { it.id == "card_linh_xu" })

        state = RoundEngine.advanceToNextRound(state, logs, Random(5))
        assertEquals(0, state.pendingPlayerMinionsNextRound)
        assertEquals(0, state.pendingEnemyMinionsNextRound)
        assertEquals(1, state.playerHand.count { it.template.id == "card_linh_xu" })
        assertEquals(1, state.enemyHand.count { it.id == "card_linh_xu" })
    }

    @Test
    fun `bo hu khong rotates hand keyword each round and inherits it on summon for player and enemy`() {
        val logs = mutableListOf<String>()
        val voidlingHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_bo_hu_khong"))
        val round1Kw = voidlingHand.voidlingRoundKeyword
        assertNotNull(round1Kw)
        assertTrue(round1Kw in Keyword.sharablePool)

        var state = testCombatState(
            enemyVoidlingRoundKeyword = Keyword.ELUSIVE
        ).copy(playerHand = listOf(voidlingHand))

        // Reroll on new round guarantees different keyword from previous round
        state = RoundEngine.rerollVoidlingHandKeywords(state, isGameStart = false, rng = Random(7))
        val round2Kw = state.playerHand.first().voidlingRoundKeyword
        assertNotNull(round2Kw)
        assertNotEquals(round1Kw, round2Kw)
        assertNotNull(state.enemyVoidlingRoundKeyword)
        assertNotEquals(Keyword.ELUSIVE, state.enemyVoidlingRoundKeyword)

        // Summon player Voidling with Spirit -> gains SPIRIT keyword and +1|+1
        val spiritVoidling = voidlingHand.copy(voidlingRoundKeyword = Keyword.SPIRIT)
        val (afterPlayerSummon, pUnitId) = SpellResolver.summonPlayerUnit(
            state = state,
            card = spiritVoidling,
            logs = logs,
            rng = Random(3)
        )
        assertNotNull(pUnitId)
        val pUnit = afterPlayerSummon.playerBoard.first { it.instanceId == pUnitId }
        assertTrue(pUnit.keywords.contains(Keyword.SPIRIT))
        assertTrue(pUnit.keywords.contains(Keyword.EVOLVE))
        assertEquals(2, pUnit.power)
        assertEquals(2, pUnit.health)

        // Summon enemy Voidling with Overwhelm -> gains OVERWHELM
        val afterEnemySummon = SpellResolver.summonEnemyUnitFromPool(
            state = afterPlayerSummon.copy(enemyVoidlingRoundKeyword = Keyword.OVERWHELM),
            chosen = CardCatalog.getCard("card_bo_hu_khong"),
            spendMana = 0,
            logs = logs,
            rng = Random(3),
            overrideUnitId = "eu_voidling"
        )
        val eUnit = afterEnemySummon.enemyBoard.first { it.instanceId == "eu_voidling" }
        assertTrue(eUnit.keywords.contains(Keyword.OVERWHELM))
        assertTrue(eUnit.keywords.contains(Keyword.EVOLVE))
    }

    @Test
    fun `quai vat hu khong absorbs past and newly gained ally traits and activates evolve`() {
        val logs = mutableListOf<String>()
        var state = testCombatState()

        // Enemy previously saw 4 distinct positive keywords across earlier summons
        state = state.copy(
            enemyUniqueKeywordsSeen = setOf(
                Keyword.SPELLSHIELD,
                Keyword.OVERWHELM,
                Keyword.FEARSOME,
                Keyword.ELUSIVE
            )
        )

        // Summon Quai Vat Hu Khong -> immediately inherits those 4 traits + Evolve not active yet (4 < 6)
        state = SpellResolver.summonEnemyUnitFromPool(
            state = state,
            chosen = CardCatalog.getCard("card_quai_vat_hu_khong"),
            spendMana = 0,
            logs = logs,
            rng = Random(11),
            overrideUnitId = "eu_abom"
        )
        var abom = state.enemyBoard.first { it.instanceId == "eu_abom" }
        assertTrue(abom.hasSpellShield)
        assertTrue(abom.keywords.containsAll(listOf(Keyword.SPELLSHIELD, Keyword.OVERWHELM, Keyword.FEARSOME, Keyword.ELUSIVE, Keyword.EVOLVE)))
        assertFalse(abom.hasEvolveBonusApplied)
        assertEquals(5, abom.power)
        assertEquals(5, abom.health)

        // Summon ally then grant Spirit + Quick Attack -> Quai Vat Hu Khong absorbs and activates Evolve at 6+ seen keywords
        state = SpellResolver.summonEnemyUnitFromPool(
            state = state,
            chosen = CardCatalog.getCard("card_tham_minh_ho_ve"),
            spendMana = 0,
            logs = logs,
            rng = Random(11),
            overrideUnitId = "eu_ally_lt"
        )
        state = CombatResolutionEngine.applySpirit(state, "eu_ally_lt", isEnemy = true, stacks = 1, logs = logs)
        state = state.copy(
            enemyBoard = state.enemyBoard.map {
                if (it.instanceId == "eu_ally_lt") it.copy(keywords = it.keywords + Keyword.QUICK_ATTACK) else it
            }
        )
        state = RoundEngine.refreshEvolveAndSeenKeywords(state, logs)

        abom = state.enemyBoard.first { it.instanceId == "eu_abom" }
        assertTrue(abom.keywords.contains(Keyword.SPIRIT))
        assertTrue(abom.keywords.contains(Keyword.QUICK_ATTACK))
        assertTrue(abom.hasEvolveBonusApplied)
        // Base 5|5 + Spirit (+1|+1) + Evolve (+2|+2) = 8|8
        assertEquals(8, abom.power)
        assertEquals(8, abom.health)
    }

    @Test
    fun `su gia bay dan shares positive traits mutually between self and ally on play`() {
        val belvethEnemy = UnitOnBoard(
            instanceId = "eu_belveth",
            template = CardCatalog.getCard("card_co_nhan_belveth"),
            ownerIsPlayer = false,
            power = 3,
            health = 1,
            maxHealth = 1,
            keywords = setOf(Keyword.SPELLSHIELD, Keyword.EVOLVE),
            hasSpellShield = true
        )
        val stateBefore = testCombatState(
            playerHandIds = listOf("card_su_gia_bay_dan"),
            playerBoard = listOf(
                UnitOnBoard(
                    instanceId = "u_canon",
                    template = CardCatalog.getCard("card_dai_bac_hu_khong"),
                    ownerIsPlayer = true,
                    power = 4,
                    health = 4,
                    maxHealth = 4,
                    keywords = setOf(Keyword.OVERWHELM, Keyword.EVOLVE)
                )
            ),
            enemyBoard = listOf(belvethEnemy)
        )

        // Player plays Su Gia Bay Dan targeting u_canon -> gains OVERWHELM mutually
        val suGiaCardId = stateBefore.playerHand.first().instanceId
        val afterPlayerPlay = CombatEngine.playCardFromHand(
            state = stateBefore,
            handCardId = suGiaCardId,
            targetUnitId = "u_canon",
            rng = Random(4)
        )
        val suGiaPlayer = afterPlayerPlay.playerBoard.first { it.template.id == "card_su_gia_bay_dan" }
        assertTrue(suGiaPlayer.keywords.contains(Keyword.OVERWHELM))

        // Enemy plays Su Gia Bay Dan -> shares SPELLSHIELD and TOUGH mutually with ally
        val logs = mutableListOf<String>()
        val afterEnemyPlay = SpellResolver.summonEnemyUnitFromPool(
            state = stateBefore.copy(enemyBoard = listOf(belvethEnemy.copy(keywords = setOf(Keyword.SPELLSHIELD, Keyword.TOUGH)))),
            chosen = CardCatalog.getCard("card_su_gia_bay_dan"),
            spendMana = 0,
            logs = logs,
            removeFromHand = true,
            rng = Random(4),
            overrideUnitId = "eu_sugia"
        )
        val enemySuGia = afterEnemyPlay.enemyBoard.first { it.instanceId == "eu_sugia" }
        assertTrue(enemySuGia.hasSpellShield)
        assertTrue(enemySuGia.keywords.contains(Keyword.TOUGH))
    }

    @Test
    fun `noi kinh hoang an minh queues play strike skill and strikes enemy unit respecting spellshield`() {
        val targetDummy = UnitOnBoard(
            instanceId = "eu_dummy",
            template = CardCatalog.getCard("card_dai_bac_hu_khong"),
            ownerIsPlayer = false,
            power = 4,
            health = 6,
            maxHealth = 6,
            keywords = emptySet()
        )
        val shieldedDummy = UnitOnBoard(
            instanceId = "eu_shielded",
            template = CardCatalog.getCard("card_co_nhan_belveth"),
            ownerIsPlayer = false,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )
        var state = testCombatState(
            playerHandIds = listOf("card_noi_kinh_hoang_an_minh", "card_noi_kinh_hoang_an_minh"),
            enemyBoard = listOf(targetDummy, shieldedDummy)
        )

        // First play targeting unshielded 4|6 -> deals 5 strike damage -> 4|1
        val firstHorrorId = state.playerHand.first().instanceId
        state = CombatEngine.playCardFromHand(
            state = state,
            handCardId = firstHorrorId,
            targetUnitId = "eu_dummy",
            rng = Random(9)
        )
        assertEquals(1, state.spellStack.size)
        assertEquals("skill_noi_kinh_hoang_an_minh", state.spellStack.first().card.id)
        state = SpellResolver.resolveSpellStack(state, Random(9))
        val dummyAfter = state.enemyBoard.find { it.instanceId == "eu_dummy" }
        assertNotNull(dummyAfter)
        assertEquals(1, dummyAfter!!.health)

        // Second play targeting shielded 3|3 -> SpellShield absorbs the skill strike
        state = state.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        val secondHorrorId = state.playerHand.first().instanceId
        state = CombatEngine.playCardFromHand(
            state = state,
            handCardId = secondHorrorId,
            targetUnitId = "eu_shielded",
            rng = Random(9)
        )
        state = SpellResolver.resolveSpellStack(state, Random(9))
        val shieldedAfter = state.enemyBoard.find { it.instanceId == "eu_shielded" }
        assertNotNull(shieldedAfter)
        assertFalse(shieldedAfter!!.hasSpellShield)
        assertEquals(3, shieldedAfter.health)
    }
}
