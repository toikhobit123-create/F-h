package com.example

import com.example.engine.CombatPhase
import com.example.engine.CombatEngine
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.Keyword
import com.example.model.Region
import com.example.model.RunState
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LuxDeckUnitTest {

    private fun luxState(
        playerMana: Int = 10,
        playerMaxMana: Int = 10,
        playerSpellMana: Int = 3,
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList()
    ): CombatState {
        return testBaseState(
            playerMana = playerMana,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard
        ).copy(
            championId = "champ_lux",
            starLevel = 1,
            playerMaxMana = playerMaxMana,
            playerSpellMana = playerSpellMana
        )
    }

    @Test
    fun `lux catalog deck cards portraits and 2 to 6 star constellation match specification`() {
        val champ = CardCatalog.getChampion("champ_lux")
        assertEquals("Lux", champ.name)
        assertEquals(Region.DEMACIA, champ.region)
        assertEquals("card_lux", champ.cardId)
        assertEquals(9, champ.baseDeck.size)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })

        assertEquals(listOf(2, 3, 4, 5, 6), champ.starPowers.map { it.starLevel })
        assertEquals(
            listOf(
                "Cố Gắng Hết Mình",
                "Ánh Sáng Dẫn Lối II",
                "Hỏa Thuật",
                "Dòng Chảy Năng Lượng",
                "Tinh Vân Vĩnh Hằng"
            ),
            champ.starPowers.map { it.title }
        )
        assertEquals(listOf(20, 40, 60, 80, 100), champ.starPowers.map { it.fragmentCost })
        assertEquals(listOf(0, 0, 10, 40, 0), champ.starPowers.map { it.starCrystalCost })
        assertEquals(listOf(0, 0, 0, 0, 1), champ.starPowers.map { it.novaCrystalCost })
        assertEquals(2, champ.nextStarPower(1)?.starLevel)

        assertEquals(1, champ.constellationNodes.size)
        val bonusNode = champ.constellationNodes.single()
        assertEquals("lux_star_of_blessings", bonusNode.id)
        assertEquals("Sao Phúc Lành", bonusNode.title)
        assertEquals(40, bonusNode.fragmentCost)
        assertEquals(0, bonusNode.gemstoneCost)
        assertTrue(CardCatalog.getItem("item_stopwatch").playAtBurstSpeed)

        val expectedIds = listOf(
            "card_lux",
            "card_mageseeker_conservator",
            "card_lux_brightsteel_protector",
            "card_mageseeker_persuader",
            "card_vanguard_sergeant",
            "card_lux_laurent_protege",
            "card_succession",
            "card_mageseeker_investigator",
            "card_remembrance"
        )
        assertEquals(expectedIds, champ.baseDeck.map { it.cardId })

        val framedArtIds = setOf("card_mageseeker_conservator", "card_mageseeker_investigator")
        expectedIds.forEach { cardId ->
            assertNotNull("Expected portrait for $cardId", cardPortraitRes(cardId))
            if (cardId in framedArtIds) {
                assertFalse("Expected framed artwork for $cardId", isFullFrameCardArt(cardId))
            } else {
                assertTrue("Expected full frame art for $cardId", isFullFrameCardArt(cardId))
            }
        }
        assertTrue(
            "Conservator and Investigator portraits must be distinct",
            cardPortraitRes("card_mageseeker_conservator") != cardPortraitRes("card_mageseeker_investigator")
        )
        assertNotNull(cardPortraitRes("card_final_spark"))
        assertTrue(isFullFrameCardArt("card_final_spark"))
        assertNotNull(cardPortraitRes("card_lux_prismatic_barrier"))
        assertTrue(isFullFrameCardArt("card_lux_prismatic_barrier"))
        assertEquals("card_lux_prismatic_barrier", CardCatalog.championSpellIdFor("card_lux"))
        assertTrue(championPortraitRes("card_lux", isLeveledUp = false) != championPortraitRes("card_lux", isLeveledUp = true))
    }

    @Test
    fun `lux level up requires seeing 6 spell mana and creates final spark with overwhelm`() {
        // Spell cast before Lux is on board does NOT count toward her "I've seen" level up
        val preSpell = RoundEngine.createHandInstance(CardCatalog.getCard("card_succession"))
        val luxInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux"))
        val barrier1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_prismatic_barrier"))
        val barrier2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_prismatic_barrier"))

        var s = luxState(playerMana = 10, playerSpellMana = 3).copy(
            playerHand = listOf(preSpell, luxInHand, barrier1, barrier2)
        )
        s = CombatEngine.playCardFromHand(s, preSpell.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertEquals(3, s.playerSpellsManaSpent)

        // Summon Lux (cost 5, 3|5 Barrier)
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10), luxInHand.instanceId)
        val luxUnitBefore = s.playerBoard.single { it.template.id == "card_lux" }
        assertFalse(luxUnitBefore.isLeveledUp)
        assertEquals(0, luxUnitBefore.levelProgress)
        assertTrue(luxUnitBefore.hasBarrier)

        // First 3-cost spell while Lux is on board -> progress 3, not leveled yet
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER), barrier1.instanceId, targetUnitId = luxUnitBefore.instanceId)
        val luxAfter3 = s.playerBoard.single { it.template.id == "card_lux" }
        assertFalse(luxAfter3.isLeveledUp)
        assertEquals(3, luxAfter3.levelProgress)

        // Second 3-cost spell -> seen 6 spell mana -> Lv2 (4|6) + Final Spark in hand
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), barrier2.instanceId, targetUnitId = luxAfter3.instanceId)
        val luxLv2 = s.playerBoard.single { it.template.id == "card_lux" }
        assertTrue(luxLv2.isLeveledUp)
        assertEquals(4, luxLv2.power)
        assertEquals(6, luxLv2.health)
        assertEquals(0, luxLv2.levelProgress)

        val sparksAfterLvUp = s.playerHand.filter { it.template.id == "card_final_spark" }
        assertEquals(1, sparksAfterLvUp.size)
        val spark = sparksAfterLvUp.single()
        assertEquals(0, s.effectivePlayCost(spark))
        assertTrue(s.effectiveIsFleeting(spark))
        assertEquals(SpellSpeed.SLOW, spark.template.spellSpeed)
        assertTrue(spark.template.keywords.contains(Keyword.OVERWHELM))

        // Cast Final Spark targeting a 2 HP enemy -> kills enemy and deals 2 Overwhelm to Enemy Nexus
        val lowEnemy = UnitOnBoard("e_low", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        s = s.copy(enemyBoard = listOf(lowEnemy), enemyNexusHp = 20, priorityHolder = PriorityHolder.PLAYER)
        s = CombatEngine.playCardFromHand(s, spark.instanceId, targetUnitId = "e_low")
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertTrue(s.enemyBoard.isEmpty())
        assertEquals(18, s.enemyNexusHp)

        // Cast another 6-cost spell while Lv2 Lux is on board -> generates another Final Spark
        val forDemacia = RoundEngine.createHandInstance(CardCatalog.getCard("card_for_demacia"))
        s = s.copy(playerMana = 6, playerHand = listOf(forDemacia), priorityHolder = PriorityHolder.PLAYER)
        s = CombatEngine.playCardFromHand(s, forDemacia.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        val secondSpark = s.playerHand.single { it.template.id == "card_final_spark" }
        assertNotNull(secondSpark)

        // Cast Final Spark when enemy board is empty -> deals full 4 damage directly to Enemy Nexus
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER), secondSpark.instanceId, targetUnitId = null)
        s = CombatEngine.resolveSpellStack(s)
        assertEquals(14, s.enemyNexusHp)
    }

    @Test
    fun `lux champion spell grants barrier and shuffles lux into deck`() {
        val ally = UnitOnBoard("u_1", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
        val champSpell = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_prismatic_barrier"))
        var s = luxState(playerMana = 3).copy(
            playerHand = listOf(champSpell),
            playerBoard = listOf(ally),
            playerDrawPile = emptyList()
        )
        s = CombatEngine.playCardFromHand(s, champSpell.instanceId, targetUnitId = "u_1")
        assertTrue(s.playerBoard.single().hasBarrier)
        assertEquals(1, s.playerDrawPile.size)
        assertEquals("card_lux", s.playerDrawPile.single().template.id)
    }

    @Test
    fun `mageseeker conservator persuader and investigator react to last breath and 6 plus spells`() {
        val conservator = UnitOnBoard("u_cons", CardCatalog.getCard("card_mageseeker_conservator"), true, 1, 1, 1, emptySet())
        val persuaderOnBoard = UnitOnBoard("u_pers1", CardCatalog.getCard("card_mageseeker_persuader"), true, 3, 2, 2, emptySet())
        val investigatorOnBoard = UnitOnBoard("u_inv1", CardCatalog.getCard("card_mageseeker_investigator"), true, 4, 4, 4, emptySet())
        val remembrance = RoundEngine.createHandInstance(CardCatalog.getCard("card_remembrance"))
        val persuaderInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_mageseeker_persuader"))
        val investigatorInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_mageseeker_investigator"))

        var s = luxState(playerMana = 10, playerSpellMana = 3).copy(
            playerBoard = listOf(conservator, persuaderOnBoard, investigatorOnBoard),
            playerHand = listOf(remembrance, persuaderInHand, investigatorInHand)
        )

        // Kill Conservator -> Last Breath creates a 6+ non-Demacia spell & Remembrance cost drops from 6 to 5!
        s = CombatEngine.damageUnit(s, "u_cons", isEnemy = false, damage = 1, logs = mutableListOf())
        assertEquals(1, s.playerAlliesDiedCountThisRound)
        assertEquals(5, s.effectivePlayCost(remembrance))
        val createdNonDemaciaSpell = s.playerHand.firstOrNull {
            it.isCreated && it.template.type == CardType.SPELL && it.template.cost >= 6 && it.template.region != Region.DEMACIA
        }
        assertNotNull(createdNonDemaciaSpell)

        // Cast discounted Remembrance (counts as 6+ spell) -> buffs Persuader & Investigator on board and summons 5-cost Demacia unit
        s = CombatEngine.playCardFromHand(s, remembrance.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertTrue(s.playerCast6PlusCostSpell)

        val remembranceSpirit = if (s.playerBoard.any { it.template.id == "card_tam_phap_ky_di" }) 1 else 0
        val p1 = s.playerBoard.single { it.instanceId == "u_pers1" }
        assertEquals(4 + remembranceSpirit, p1.power)
        assertEquals(3 + remembranceSpirit, p1.health)
        assertTrue(p1.keywords.contains(Keyword.CHALLENGER))

        val i1 = s.playerBoard.single { it.instanceId == "u_inv1" }
        assertEquals(6 + remembranceSpirit, i1.power)
        assertEquals(6 + remembranceSpirit, i1.health)

        val summoned5Cost = s.playerBoard.firstOrNull {
            it.template.type == CardType.UNIT && it.template.region == Region.DEMACIA && it.template.cost == 5
        }
        assertNotNull(summoned5Cost)

        // Summon Persuader & Investigator AFTER casting 6+ spell -> also enter with buffs!
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10), persuaderInHand.instanceId)
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), investigatorInHand.instanceId)
        val p2 = s.playerBoard.last { it.template.id == "card_mageseeker_persuader" }
        assertEquals(4, p2.power)
        assertEquals(3, p2.health)
        assertTrue(p2.keywords.contains(Keyword.CHALLENGER))
        val i2 = s.playerBoard.last { it.template.id == "card_mageseeker_investigator" }
        assertEquals(6, i2.power)
        assertEquals(6, i2.health)

        // Advancing round resets Remembrance ally death discount
        val nextRound = RoundEngine.advanceToNextRound(s.copy(playerHand = listOf(RoundEngine.createHandInstance(CardCatalog.getCard("card_remembrance")))), mutableListOf())
        assertEquals(0, nextRound.playerAlliesDiedCountThisRound)
        assertEquals(6, nextRound.effectivePlayCost(nextRound.playerHand.single { it.template.id == "card_remembrance" }))
    }

    @Test
    fun `vanguard sergeant brightsteel protector and succession work accurately`() {
        val sergeant = RoundEngine.createHandInstance(CardCatalog.getCard("card_vanguard_sergeant"))
        val protector = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_brightsteel_protector"))
        val succession = RoundEngine.createHandInstance(CardCatalog.getCard("card_succession"))

        var s = luxState(playerMana = 10, playerSpellMana = 3).copy(
            playerHand = listOf(sergeant, protector, succession)
        )

        // Play Vanguard Sergeant (3|3 Elite) -> creates For Demacia! in hand
        s = CombatEngine.playCardFromHand(s, sergeant.instanceId)
        val sergeantUnit = s.playerBoard.single { it.template.id == "card_vanguard_sergeant" }
        assertEquals(3, sergeantUnit.power)
        assertEquals(3, sergeantUnit.health)
        assertEquals("ELITE", sergeantUnit.template.resolvedSubtype)
        val forDemaciaCard = s.playerHand.single { it.template.id == "card_for_demacia" }

        // Play Brightsteel Protector (2|1) targeting Sergeant -> grants Barrier to Sergeant
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER), protector.instanceId, targetUnitId = sergeantUnit.instanceId)
        assertTrue(s.playerBoard.single { it.instanceId == sergeantUnit.instanceId }.hasBarrier)

        // Play Succession -> summons Dauntless Vanguard (3|3 Elite)
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER), succession.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        val vanguard = s.playerBoard.single { it.template.id == "card_dauntless_vanguard" }
        assertEquals(3, vanguard.power)
        assertEquals(3, vanguard.health)
        assertEquals("ELITE", vanguard.template.resolvedSubtype)

        // Play For Demacia! -> grants +3|+3 to all allies this round, then stripped next round
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 6, priorityHolder = PriorityHolder.PLAYER), forDemaciaCard.instanceId)
        s = CombatEngine.resolveSpellStack(s)
        assertEquals(6, s.playerBoard.single { it.instanceId == sergeantUnit.instanceId }.power)
        assertEquals(6, s.playerBoard.single { it.instanceId == sergeantUnit.instanceId }.health)
        assertEquals(6, s.playerBoard.single { it.instanceId == vanguard.instanceId }.power)

        val nextRound = RoundEngine.advanceToNextRound(s, mutableListOf())
        assertEquals(3, nextRound.playerBoard.single { it.instanceId == sergeantUnit.instanceId }.power)
        assertEquals(3, nextRound.playerBoard.single { it.instanceId == sergeantUnit.instanceId }.health)
        assertEquals(3, nextRound.playerBoard.single { it.instanceId == vanguard.instanceId }.power)
    }

    @Test
    fun `lux 2 star and 5 star provide 2 and 3 starting mana respectively`() {
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyDeckCardIds.isNotEmpty() }
        val run = RunState(
            runId = "run_lux_mana",
            championId = "champ_lux",
            adventureId = adv.id,
            currentNodeId = node.id,
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 100,
            rerollsRemaining = 2,
            runDeck = CardCatalog.getChampion("champ_lux").baseDeck
        )

        val star2State = RoundEngine.createEncounter(
            node = node,
            adventure = adv,
            loadout = ChampionLoadout("champ_lux", isUnlocked = true, starLevel = 2),
            runState = run
        )
        assertEquals(2, star2State.playerMana)
        assertEquals(2, star2State.playerMaxMana)

        val star5State = RoundEngine.createEncounter(
            node = node,
            adventure = adv,
            loadout = ChampionLoadout("champ_lux", isUnlocked = true, starLevel = 5),
            runState = run
        )
        assertEquals(3, star5State.playerMana)
        assertEquals(3, star5State.playerMaxMana)
    }

    @Test
    fun `lux 2 star cumulative counter 3 star refill ordering and 4 star non scaling burn work accurately`() {
        val ally = UnitOnBoard("u_1", CardCatalog.getCard("card_vanguard_sergeant"), true, 3, 3, 3, emptySet())
        val zeroSpark = RoundEngine.createLuxFinalSparkHandCard(luxState().copy(starLevel = 6))
        val barrier3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_prismatic_barrier")) // 3 mana
        val remembrance6 = RoundEngine.createHandInstance(CardCatalog.getCard("card_remembrance")) // 6 mana
        val enemy = UnitOnBoard("e_1", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())

        // 4★ state: 0-cost spell triggers 4★ 1 nexus dmg, does NOT consume 3★ first-spell refill or add to 2★/6★ counters
        var s = luxState(playerMana = 5, playerMaxMana = 5, playerSpellMana = 3, playerBoard = listOf(ally), enemyBoard = listOf(enemy)).copy(
            starLevel = 4,
            enemyNexusHp = 25,
            playerHand = listOf(zeroSpark, barrier3, remembrance6)
        )
        s = CombatEngine.playCardFromHand(s, zeroSpark.instanceId, targetUnitId = "e_1")
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        // 4★ dealt 1 direct nexus dmg + Final Spark (4 dmg) killed 2 HP enemy & dealt 2 overwhelm = 3 total nexus dmg
        assertEquals(22, s.enemyNexusHp)
        assertFalse(s.firstSpellRefilledThisRound)
        assertEquals(0, s.totalSpellManaSpent)
        assertEquals(0, s.spellCounter2Star)

        // First X>0 spell (cost 3, paid from spell mana -> regular mana stays 5, firstSpellRefilledThisRound becomes true)
        s = CombatEngine.playCardFromHand(s, barrier3.instanceId, targetUnitId = "u_1")
        assertTrue(s.firstSpellRefilledThisRound)
        assertEquals(3, s.totalSpellManaSpent)
        assertEquals(3, s.spellCounter2Star)
        assertEquals(21, s.enemyNexusHp) // 4★ 1 dmg
        assertEquals(5, s.playerMana)
        assertEquals(0, s.playerSpellMana)

        // Second X>0 spell in same round (cost 6 -> wait: only 5 mana; test with 5-cost discounted Remembrance)
        val deadAlly = UnitOnBoard("u_dead", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
        s = s.copy(playerBoard = s.playerBoard + deadAlly)
        s = CombatEngine.damageUnit(s, "u_dead", isEnemy = false, damage = 2, logs = mutableListOf())
        assertEquals(5, s.effectivePlayCost(remembrance6))
        s = CombatEngine.playCardFromHand(s, remembrance6.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        // 3★ does NOT refill on second spell in round -> playerMana drops to 0
        assertEquals(0, s.playerMana)
        // totalSpellManaSpent = 3 + 5 = 8; spellCounter2Star = (3 + 5) % 6 = 2; 1 Golden Aegis (0-cost) created!
        assertEquals(8, s.totalSpellManaSpent)
        assertEquals(2, s.spellCounter2Star)
        val createdAegis = s.playerHand.single { it.template.id == "card_golden_aegis" }
        assertEquals(0, s.effectivePlayCost(createdAegis))
        // 4★ triggered again -> enemyNexusHp = 20
        assertEquals(20, s.enemyNexusHp)

        // Round advance resets firstSpellRefilledThisRound, preserves totalSpellManaSpent & spellCounter2Star
        val roundNext = RoundEngine.advanceToNextRound(s, mutableListOf())
        assertFalse(roundNext.firstSpellRefilledThisRound)
        assertEquals(8, roundNext.totalSpellManaSpent)
        assertEquals(2, roundNext.spellCounter2Star)
    }

    @Test
    fun `lux 6 star boosts both damaging spells and unit skills while 4 star burn remains 1`() {
        val caprine = RoundEngine.createHandInstance(CardCatalog.getCard("card_flame_eyed_caprine")) // skill deals 1 to enemy nexus & board
        val enemy = UnitOnBoard("e_1", CardCatalog.getCard("card_vanguard_sergeant"), false, 3, 5, 5, emptySet())
        val forDemacia = RoundEngine.createHandInstance(CardCatalog.getCard("card_for_demacia")) // 6 mana

        var s = luxState(playerMana = 10, playerMaxMana = 10, playerSpellMana = 3, enemyBoard = listOf(enemy)).copy(
            starLevel = 6,
            enemyNexusHp = 30,
            playerHand = listOf(forDemacia, caprine)
        )
        // Cast 6-cost spell -> totalSpellManaSpent = 6 -> bonusSpellDamage = 1; 4★ deals strictly 1 (NOT 2!)
        s = CombatEngine.playCardFromHand(s, forDemacia.instanceId)
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertEquals(6, s.totalSpellManaSpent)
        assertEquals(1, s.bonusSpellDamage)
        assertEquals(29, s.enemyNexusHp)

        // Summon Flame-Eyed Caprine (unit Skill base 1 dmg) -> boosted by +1 from 6★ = 2 dmg to enemy nexus & enemy unit
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10), caprine.instanceId)
        assertEquals(27, s.enemyNexusHp)
        assertEquals(3, s.enemyBoard.single { it.instanceId == "e_1" }.health)
    }

    @Test
    fun `lux full section 4 combat scenario matches all steps and star of blessings burst speed`() {
        val luxLv1 = UnitOnBoard("u_lux", CardCatalog.getCard("card_lux"), true, 3, 5, 5, emptySet(), hasBarrier = true)
        val sergeant = UnitOnBoard("u_sgt", CardCatalog.getCard("card_vanguard_sergeant"), true, 3, 3, 3, emptySet())
        val lowEnemy = UnitOnBoard("e_2hp", CardCatalog.getCard("card_cithria"), false, 2, 2, 2, emptySet())
        val remembrance = RoundEngine.createHandInstance(CardCatalog.getCard("card_remembrance")) // cost 6
        val discountedForDemacia = RoundEngine.createHandInstance(CardCatalog.getCard("card_for_demacia")).copy(effectiveCost = 5)

        // Start of Round 3: 5 regular mana + 1 spell mana, 6★ + Star of Blessings unlocked
        var s = luxState(
            playerMana = 5,
            playerMaxMana = 5,
            playerSpellMana = 1,
            playerBoard = listOf(luxLv1, sergeant),
            enemyBoard = listOf(lowEnemy)
        ).copy(
            round = 3,
            starLevel = 6,
            unlockedConstellationNodes = setOf("lux_star_of_blessings"),
            enemyNexusHp = 30,
            playerHand = listOf(remembrance, discountedForDemacia)
        )

        // Step 1: Cast Remembrance (6 mana = 5 regular + 1 spell)
        s = CombatEngine.playCardFromHand(s, remembrance.instanceId)
        assertEquals(5, s.playerMana) // 3★ refilled 5 regular mana (capped at round max 5)
        assertEquals(0, s.playerSpellMana)
        assertTrue(s.firstSpellRefilledThisRound)
        assertEquals(6, s.totalSpellManaSpent)
        assertEquals(0, s.spellCounter2Star)
        assertEquals(1, s.bonusSpellDamage)
        assertEquals(29, s.enemyNexusHp) // 4★ dealt 1 direct dmg

        val aegisFromStep1 = s.playerHand.single { it.template.id == "card_golden_aegis" }
        assertEquals(0, s.effectivePlayCost(aegisFromStep1))

        val luxLv2 = s.playerBoard.single { it.instanceId == "u_lux" }
        assertTrue(luxLv2.isLeveledUp)
        assertEquals(4, luxLv2.power)
        assertEquals(6, luxLv2.health)

        val spark1 = s.playerHand.single { it.template.id == "card_final_spark" }
        assertEquals(0, s.effectivePlayCost(spark1))
        assertEquals(SpellSpeed.BURST, s.effectiveSpellSpeed(spark1.template))
        assertTrue(spark1.attachedItems.any { it.id == "item_stopwatch" })

        s = CombatEngine.resolveSpellStack(s, rng = kotlin.random.Random(1)).copy(priorityHolder = PriorityHolder.PLAYER)

        // Step 2: Cast discounted For Demacia! (5 mana) -> 3★ does NOT re-trigger
        s = CombatEngine.playCardFromHand(s, discountedForDemacia.instanceId)
        assertEquals(0, s.playerMana)
        assertEquals(11, s.totalSpellManaSpent)
        assertEquals(5, s.spellCounter2Star)
        assertEquals(1, s.bonusSpellDamage)
        assertEquals(28, s.enemyNexusHp) // 4★ dealt 1 direct dmg
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertEquals(7, s.playerBoard.single { it.instanceId == "u_lux" }.power)

        // Step 3: Attack Declare with multiple allies -> 6★ creates exactly ONE additional 0-cost Burst Final Spark
        s = CombatEngine.enterAttackDeclaration(s)
        s = CombatEngine.toggleUnitAttack(s, "u_lux")
        s = CombatEngine.toggleUnitAttack(s, "u_sgt")
        s = CombatEngine.commitPlayerAttack(s)
        val sparksInHand = s.playerHand.filter { it.template.id == "card_final_spark" }
        assertEquals(2, sparksInHand.size)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, s.phase)

        // Step 4: Cast Burst Final Spark during attack (before block resolution) targeting 2 HP enemy
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        val sparkToFire = sparksInHand.first()
        assertTrue(s.canPlayCard(sparkToFire))
        s = CombatEngine.playCardFromHand(s, sparkToFire.instanceId, targetUnitId = "e_2hp")
        // 4★ dealt 1 dmg + Final Spark dealt 4+1=5 Overwhelm dmg (2 lethal + 3 overwhelm) -> total 4 dmg -> 28 - 4 = 24
        assertTrue(s.enemyBoard.isEmpty())
        assertEquals(24, s.enemyNexusHp)
        assertEquals(1, s.playerHand.count { it.template.id == "card_final_spark" })

        // Finish attack (Lux 7 + Sergeant 6 = 13 unblocked strike dmg -> 24 - 13 = 11)
        s = CombatResolutionEngine.commitPlayerBlock(s)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, s.phase)
        assertFalse(s.playerHasAttackToken)
        assertEquals(11, s.enemyNexusHp)
        assertEquals(1, s.playerHand.count { it.template.id == "card_final_spark" })
        // Step 5: Cast 0-cost Golden Aegis -> 4★ deals 1 dmg (11 - 1 = 10) & Rally grants attack token
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER), aegisFromStep1.instanceId, targetUnitId = "u_lux")
        assertEquals(10, s.enemyNexusHp) // 4★ triggered on 0-cost Golden Aegis
        s = CombatEngine.resolveSpellStack(s).copy(priorityHolder = PriorityHolder.PLAYER)
        assertTrue(s.playerHasAttackToken)
        assertEquals(1, s.playerHand.count { it.template.id == "card_final_spark" })

        // Second attack via Rally triggers 6★ again and creates another Final Spark!
        s = CombatEngine.enterAttackDeclaration(s)
        s = CombatEngine.toggleUnitAttack(s, "u_lux")
        s = CombatEngine.commitPlayerAttack(s)
        assertEquals(2, s.playerHand.count { it.template.id == "card_final_spark" })
    }

    @Test
    fun `lux level 20 attaches exact items to all 8 deck cards while below level 20 does not`() {
        val lux = CardCatalog.getChampion("champ_lux")
        val lv19Deck = CardCatalog.applyLevelDeckItems("champ_lux", lux.baseDeck, 19)
            .associateBy { it.cardId }
        assertTrue(lv19Deck.getValue("card_succession").attachedItemIds.isEmpty())
        assertTrue(lv19Deck.getValue("card_remembrance").attachedItemIds.isEmpty())
        assertTrue(lv19Deck.getValue("card_lux_brightsteel_protector").attachedItemIds.isEmpty())

        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_lux", lux.baseDeck, 20)
            .associateBy { it.cardId }

        assertEquals(emptyList<String>(), lv20Deck.getValue("card_lux").attachedItemIds)
        assertEquals(
            listOf("item_studded_leather", "item_common_philosophers_stone"),
            lv20Deck.getValue("card_mageseeker_conservator").attachedItemIds
        )
        assertEquals(
            listOf("item_common_locket_iron_solari"),
            lv20Deck.getValue("card_lux_brightsteel_protector").attachedItemIds
        )
        assertEquals(
            listOf("item_dragon_tooth", "item_giants_belt"),
            lv20Deck.getValue("card_mageseeker_persuader").attachedItemIds
        )
        assertEquals(
            listOf("item_studded_leather"),
            lv20Deck.getValue("card_lux_laurent_protege").attachedItemIds
        )
        assertEquals(
            listOf("item_empty_mana_gem"),
            lv20Deck.getValue("card_succession").attachedItemIds
        )
        assertEquals(
            listOf("item_savage_shield"),
            lv20Deck.getValue("card_vanguard_sergeant").attachedItemIds
        )
        assertEquals(
            listOf("item_common_serrated_dirk"),
            lv20Deck.getValue("card_mageseeker_investigator").attachedItemIds
        )
        assertEquals(
            listOf("item_hextech_fabricator_1"),
            lv20Deck.getValue("card_remembrance").attachedItemIds
        )
    }

    @Test
    fun `lux level 20 deck items execute accurately in combat`() {
        val lux = CardCatalog.getChampion("champ_lux")
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first()
        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_lux", lux.baseDeck, 20)
        val run = RunState(
            runId = "run_lux_lv20",
            adventureId = adv.id,
            championId = "champ_lux",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 0,
            revivesRemaining = 0,
            runDeck = lv20Deck
        )
        val encounter = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout("champ_lux", isUnlocked = true, starLevel = 1, championLevel = 20),
            adventure = adv,
            node = node,
            rngSeed = 42L
        )
        val allCards = encounter.playerHand + encounter.playerDrawPile
        fun takeFirst(cardId: String) = allCards.first { it.template.id == cardId }

        val conservator = takeFirst("card_mageseeker_conservator")
        val protector = takeFirst("card_lux_brightsteel_protector")
        val persuader = takeFirst("card_mageseeker_persuader")
        val protege = takeFirst("card_lux_laurent_protege")
        val succession = takeFirst("card_succession")
        val sergeant = takeFirst("card_vanguard_sergeant")
        val investigator = takeFirst("card_mageseeker_investigator")
        val remembrance = takeFirst("card_remembrance")

        // Part 1: Summon upgraded followers & play Succession (Ngọc Mana)
        val fillerDraw = RoundEngine.createHandInstance(CardCatalog.getCard("card_lux_prismatic_barrier"))
        var s = encounter.copy(
            playerMana = 10,
            playerMaxMana = 10,
            playerSpellMana = 3,
            playerBoard = emptyList(),
            enemyBoard = emptyList(),
            playerHand = listOf(conservator, protector, persuader, protege, sergeant, investigator),
            playerDrawPile = listOf(fillerDraw),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        // 1. Tầm Pháp Hộ Vệ: +1|+1 (2|2) and draws 1 on summon
        s = CombatEngine.playCardFromHand(s, conservator.instanceId)
        val uConservator = s.playerBoard.single { it.template.id == "card_mageseeker_conservator" }
        assertEquals(2, uConservator.power)
        assertEquals(2, uConservator.health)
        assertTrue(s.playerDrawPile.isEmpty())
        assertTrue(s.playerHand.any { it.instanceId == fillerDraw.instanceId })

        // 2. Vệ Binh Giáp Sắt: enters with Barrier from Locket of the Iron Solari
        s = CombatEngine.playCardFromHand(
            s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER),
            protector.instanceId,
            targetUnitId = uConservator.instanceId
        )
        val uProtector = s.playerBoard.single { it.template.id == "card_lux_brightsteel_protector" }
        assertTrue(uProtector.hasBarrier)

        // 3. Tầm Pháp Thuyết Giả: +1|+1 & Fury + 0|+2 => 4|5 with Fury
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), persuader.instanceId)
        val uPersuader = s.playerBoard.single { it.template.id == "card_mageseeker_persuader" }
        assertEquals(4, uPersuader.power)
        assertEquals(5, uPersuader.health)
        assertTrue(uPersuader.keywords.contains(Keyword.FURY))

        // 4. Môn Đệ Laurent: +1|+1 => 3|5 with Challenger
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), protege.instanceId)
        val uProtege = s.playerBoard.single { it.template.id == "card_lux_laurent_protege" }
        assertEquals(3, uProtege.power)
        assertEquals(5, uProtege.health)
        assertTrue(uProtege.keywords.contains(Keyword.CHALLENGER))

        // 6. Trung Sĩ Tiên Phong: +1|+3 => 4|6
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), sergeant.instanceId)
        val uSergeant = s.playerBoard.single { it.template.id == "card_vanguard_sergeant" }
        assertEquals(4, uSergeant.power)
        assertEquals(6, uSergeant.health)

        // 7. Tầm Pháp Tưởng Khách: Challenger
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER), investigator.instanceId)
        val uInvestigator = s.playerBoard.single { it.template.id == "card_mageseeker_investigator" }
        assertTrue(uInvestigator.keywords.contains(Keyword.CHALLENGER))

        // 5. Kế Thừa (Ngọc Mana): grants 1 empty mana gem
        var manaState = luxState(playerMana = 3, playerMaxMana = 3, playerSpellMana = 0).copy(
            playerHand = listOf(succession),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        manaState = CombatEngine.playCardFromHand(manaState, succession.instanceId)
        assertEquals(1, manaState.pendingEmptyManaGems)
        manaState = CombatEngine.resolveSpellStack(manaState)
        val nextRoundManaState = RoundEngine.advanceToNextRound(manaState, mutableListOf())
        // Round 1 -> Round 2 normal max mana (4) + 1 empty mana gem = 5 max mana
        assertEquals(5, nextRoundManaState.playerMaxMana)

        // 8. Tưởng Niệm (Máy Chế Tạo Hextech I): grants strongest ally 1 random Common item
        val commonIds = CardCatalog.commonMapItems.map { it.id }.toSet()
        val sergeantOnBoard = UnitOnBoard("u_strong", CardCatalog.getCard("card_vanguard_sergeant"), true, 6, 6, 6, emptySet())
        val weakOnBoard = UnitOnBoard("u_weak", CardCatalog.getCard("card_cithria"), true, 2, 2, 2, emptySet())
        var hextechState = luxState(playerMana = 10, playerSpellMana = 0).copy(
            playerBoard = listOf(weakOnBoard, sergeantOnBoard),
            playerHand = listOf(remembrance),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        hextechState = CombatEngine.playCardFromHand(hextechState, remembrance.instanceId)
        hextechState = CombatEngine.resolveSpellStack(hextechState)
        val updatedStrongest = hextechState.playerBoard.single { it.instanceId == "u_strong" }
        assertEquals(1, updatedStrongest.attachedItems.size)
        val grantedItem = updatedStrongest.attachedItems.single()
        assertTrue("Expected a Common map item, got ${grantedItem.id}", grantedItem.id in commonIds)
        val summonedMageseekerSpirit = if (hextechState.playerBoard.any { it.template.id == "card_tam_phap_ky_di" }) 1 else 0
        assertEquals(6 + grantedItem.bonusPower + grantedItem.spiritStacks + summonedMageseekerSpirit, updatedStrongest.power)
        assertEquals(6 + grantedItem.bonusHealth + grantedItem.spiritStacks + summonedMageseekerSpirit, updatedStrongest.health)
        grantedItem.allGrantedKeywords.forEach { kw ->
            assertTrue("Expected granted keyword $kw", updatedStrongest.keywords.contains(kw))
        }

        // Edge case: Casting Remembrance on an empty board summons a 5-cost ally first, then grants it a random Common item
        var emptyBoardState = luxState(playerMana = 10, playerSpellMana = 0).copy(
            playerBoard = emptyList(),
            playerHand = listOf(remembrance),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        emptyBoardState = CombatEngine.playCardFromHand(emptyBoardState, remembrance.instanceId)
        emptyBoardState = CombatEngine.resolveSpellStack(emptyBoardState)
        assertEquals(1, emptyBoardState.playerBoard.size)
        val summonedAndBuffed = emptyBoardState.playerBoard.single()
        assertEquals(1, summonedAndBuffed.attachedItems.size)
        assertTrue(summonedAndBuffed.attachedItems.single().id in commonIds)
    }

    @Test
    fun `remembrance randomly summons from the 6 new demacia 5-cost followers with portraits`() {
        val expectedPool = setOf(
            "card_linh_moi_tot_bung",
            "card_rong_dat",
            "card_rong_thinh_no",
            "card_sung_khung_dong_hanh",
            "card_tam_phap_ky_di",
            "card_tham_minh_ho_ve"
        )
        assertEquals(expectedPool, CardCatalog.remembranceFollowerIds.toSet())
        expectedPool.forEach { cardId ->
            val card = CardCatalog.getCard(cardId)
            assertEquals(Region.DEMACIA, card.region)
            assertEquals(5, card.cost)
            assertNotNull("Expected portrait for $cardId", cardPortraitRes(cardId))
            assertTrue("Expected full frame art for $cardId", isFullFrameCardArt(cardId))
        }

        val summonedIds = mutableSetOf<String>()
        val remembrance = RoundEngine.createHandInstance(CardCatalog.getCard("card_remembrance"))
        for (seed in 1L..40L) {
            var s = luxState(playerMana = 10, playerSpellMana = 0).copy(
                playerHand = listOf(remembrance),
                rngSeed = seed
            )
            s = CombatEngine.playCardFromHand(s, remembrance.instanceId)
            s = CombatEngine.resolveSpellStack(s)
            val summoned = s.playerBoard.single()
            assertTrue("Unexpected summoned unit ${summoned.template.id}", summoned.template.id in expectedPool)
            summonedIds.add(summoned.template.id)
        }
        assertEquals("Expected all 6 Remembrance followers to be reachable across seeds", expectedPool, summonedIds)
    }

    @Test
    fun `all 6 demacia 5-cost followers execute their stats keywords and abilities accurately`() {
        val equip = CardCatalog.getCard("card_forged_blade")
        val equippedAlly = UnitOnBoard(
            instanceId = "u_eq",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet(),
            equippedGear = equip,
            equippedGearName = equip.name
        )
        val unequippedAlly = UnitOnBoard(
            instanceId = "u_uneq",
            template = CardCatalog.getCard("card_vanguard_defender"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.TOUGH)
        )

        // 1. Lính Mới Tốt Bụng (5|5): grants Barrier only to equipped allies
        var s = luxState(playerMana = 10, playerBoard = listOf(equippedAlly, unequippedAlly))
        val recruit = RoundEngine.createHandInstance(CardCatalog.getCard("card_linh_moi_tot_bung"))
        s = CombatEngine.playCardFromHand(s.copy(playerHand = listOf(recruit)), recruit.instanceId)
        assertTrue(s.playerBoard.single { it.instanceId == "u_eq" }.hasBarrier)
        assertFalse(s.playerBoard.single { it.instanceId == "u_uneq" }.hasBarrier)

        // 2. Tầm Pháp Kỳ Dị (2|3 Challenger): grants Spirit (+1|+1 & SPIRIT) to OTHER allies
        val mage = RoundEngine.createHandInstance(CardCatalog.getCard("card_tam_phap_ky_di"))
        s = CombatEngine.playCardFromHand(s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER, playerHand = listOf(mage)), mage.instanceId)
        val buffedEq = s.playerBoard.single { it.instanceId == "u_eq" }
        val summonedMage = s.playerBoard.single { it.template.id == "card_tam_phap_ky_di" }
        assertEquals(5, buffedEq.power)
        assertEquals(5, buffedEq.health)
        assertEquals(1, buffedEq.spiritStacks)
        assertTrue(buffedEq.keywords.contains(Keyword.SPIRIT))
        assertEquals(2, summonedMage.power)
        assertEquals(3, summonedMage.health)
        assertTrue(summonedMage.keywords.contains(Keyword.CHALLENGER))

        // 3. Rồng Đất (0|6 Fury + Formidable): Fury kill grants +0|+2 instead of +1|+1
        val earthDragonCard = CardCatalog.getCard("card_rong_dat")
        assertTrue(earthDragonCard.isDragon)
        val earthDragonUnit = UnitOnBoard(
            instanceId = "u_edrag",
            template = earthDragonCard,
            ownerIsPlayer = true,
            power = earthDragonCard.basePower,
            health = earthDragonCard.baseHealth,
            maxHealth = earthDragonCard.baseHealth,
            keywords = earthDragonCard.keywords
        )
        assertEquals(6, earthDragonUnit.strikePower)
        val victimEnemy = UnitOnBoard("e_1", CardCatalog.getCard("card_spiderling"), false, 1, 1, 1, emptySet())
        var dragonState = luxState(playerBoard = listOf(earthDragonUnit), enemyBoard = listOf(victimEnemy))
        dragonState = CombatResolutionEngine.performNonCombatStrike(
            state = dragonState,
            strikerId = "u_edrag",
            strikerIsPlayer = true,
            targetId = "e_1",
            targetIsEnemy = true,
            logs = mutableListOf()
        )
        val afterFuryDragon = dragonState.playerBoard.single()
        assertEquals(0, afterFuryDragon.power)
        assertEquals(8, afterFuryDragon.health)
        assertEquals(8, afterFuryDragon.maxHealth)

        // 4. Rồng Thịnh Nộ (4|5 Dragon Challenger Fury) & Sừng Khủng Đồng Hành (5|6 Scout)
        val furyDragon = CardCatalog.getCard("card_rong_thinh_no")
        assertTrue(furyDragon.isDragon)
        assertEquals(4, furyDragon.basePower)
        assertEquals(5, furyDragon.baseHealth)
        assertEquals(setOf(Keyword.CHALLENGER, Keyword.FURY), furyDragon.keywords)

        val horned = CardCatalog.getCard("card_sung_khung_dong_hanh")
        assertEquals(5, horned.basePower)
        assertEquals(6, horned.baseHealth)
        assertEquals(setOf(Keyword.SCOUT), horned.keywords)

        // 5. Thậm Minh Hộ Vệ (5|5): gains Lifesteal + Tough only if an ally died this round
        val guardianCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_tham_minh_ho_ve"))
        val noDeathState = CombatEngine.playCardFromHand(
            luxState(playerMana = 10).copy(playerHand = listOf(guardianCard)),
            guardianCard.instanceId
        )
        assertTrue(noDeathState.playerBoard.single().keywords.isEmpty())

        val withDeathState = CombatEngine.playCardFromHand(
            luxState(playerMana = 10).copy(
                playerAlliesDiedCountThisRound = 1,
                playerAllyDiedThisRound = true,
                playerHand = listOf(guardianCard)
            ),
            guardianCard.instanceId
        )
        val buffedGuardian = withDeathState.playerBoard.single()
        assertTrue(buffedGuardian.keywords.contains(Keyword.LIFESTEAL))
        assertTrue(buffedGuardian.keywords.contains(Keyword.TOUGH))
    }
}
