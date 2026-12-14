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
import com.example.model.ChampionLoadout
import com.example.model.Keyword
import com.example.model.Region
import com.example.model.RunState
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TahmKenchDeckUnitTest {

    private fun tahmState(
        starLevel: Int = 1,
        playerMana: Int = 10,
        playerMaxMana: Int = 10,
        playerSpellMana: Int = 3,
        playerNexusHp: Int = 20,
        playerMaxHp: Int = 30,
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        playerPlunderActive: Boolean = false
    ): CombatState {
        return testBaseState(
            playerMana = playerMana,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard
        ).copy(
            championId = "champ_tahm_kench",
            starLevel = starLevel,
            playerMaxMana = playerMaxMana,
            playerSpellMana = playerSpellMana,
            playerNexusHp = playerNexusHp,
            playerMaxHp = playerMaxHp,
            playerPlunderActive = playerPlunderActive
        )
    }

    @Test
    fun `tahm kench catalog deck cards have no unrequested items and match updated stats and constellations`() {
        val champ = CardCatalog.getChampion("champ_tahm_kench")
        assertEquals("Tahm Kench", champ.name)
        assertEquals(Region.BILGEWATER, champ.region)
        assertEquals("card_tahm_kench", champ.cardId)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertEquals(6, champ.starPowers.size)
        assertEquals(3, champ.constellationNodes.size)
        assertEquals("card_tahm_kench_bayou_brunch", CardCatalog.championSpellIdFor("card_tahm_kench"))
        assertNotNull(championPortraitRes("champ_tahm_kench"))
        assertEquals(R.drawable.img_tahm_kench_lv2, championPortraitRes("card_tahm_kench", isLeveledUp = true))

        // No unrequested items on any Tahm Kench deck entry, and deleted unused items stay removed
        assertTrue(champ.baseDeck.all { it.attachedItemIds.isEmpty() })
        assertNull(CardCatalog.findItemOrNull("item_chain_vest"))
        assertNull(CardCatalog.findItemOrNull("item_locket_solari"))
        assertNull(CardCatalog.findItemOrNull("item_bounty_chest"))

        val expectedIds = listOf(
            "card_tahm_kench",
            "card_crusty_codger",
            "card_health_potion",
            "card_boxtopus",
            "card_bayou_brunch",
            "card_wandering_water_spirit",
            "card_lounging_lizard",
            "card_razorscale_hunter",
            "card_citrus_courier"
        )
        assertEquals(expectedIds, champ.baseDeck.map { it.cardId })
        expectedIds.forEach { cardId ->
            assertTrue("Expected full frame art for $cardId", isFullFrameCardArt(cardId))
            assertNotNull("Expected portrait res for $cardId", cardPortraitRes(cardId))
        }
        assertTrue(isFullFrameCardArt("card_acquired_taste"))
        assertTrue(isFullFrameCardArt("card_tahm_kench_bayou_brunch"))
        assertEquals(R.drawable.img_acquired_taste, cardPortraitRes("card_acquired_taste"))
        assertEquals(R.drawable.img_tahm_kench_bayou_brunch, cardPortraitRes("card_tahm_kench_bayou_brunch"))

        // Verify exact card stats, costs & keywords
        val codger = CardCatalog.getCard("card_crusty_codger")
        assertEquals(1, codger.cost)
        assertEquals(2, codger.basePower)
        assertEquals(4, codger.baseHealth)
        assertEquals(setOf(Keyword.QUICK_ATTACK, Keyword.SUPPORT), codger.keywords)
        assertEquals(1, codger.supportPowerBonus)
        assertEquals(1, codger.supportHealthBonus)

        val boxtopus = CardCatalog.getCard("card_boxtopus")
        assertEquals(setOf(Keyword.CHALLENGER, Keyword.SPELLSHIELD), boxtopus.keywords)

        assertEquals(2, CardCatalog.getCard("card_bayou_brunch").cost)
        assertEquals(2, CardCatalog.getCard("card_tahm_kench_bayou_brunch").cost)

        val spirit = CardCatalog.getCard("card_wandering_water_spirit")
        assertEquals(5, spirit.basePower)
        assertEquals(4, spirit.baseHealth)

        val hunter = CardCatalog.getCard("card_razorscale_hunter")
        assertEquals(6, hunter.basePower)
        assertEquals(6, hunter.baseHealth)
        assertEquals(setOf(Keyword.SCOUT, Keyword.REGENERATION), hunter.keywords)

        val courier = CardCatalog.getCard("card_citrus_courier")
        assertEquals(4, courier.cost)
        assertEquals(6, courier.basePower)
        assertEquals(5, courier.baseHealth)

        val taste = CardCatalog.getCard("card_acquired_taste")
        assertEquals(2, taste.cost)
        assertEquals(SpellSpeed.SLOW, taste.spellSpeed)
        assertTrue(taste.keywords.contains(Keyword.FLEETING))

        // Star power titles
        assertEquals(
            listOf(
                "Dã Tâm Trừng Phạt",
                "Giao Kèo Dài Hạn",
                "Dã Tâm Trừng Phạt II",
                "Phép Thuật",
                "Chòm Năng Lượng",
                "Yến Tiệc Vua Sông"
            ),
            champ.starPowers.map { it.title }
        )
    }

    @Test
    fun `crusty codger quick attack and temp 1-1 support plus boxtopus spellshield and lounging lizard mana`() {
        val codgerCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_crusty_codger"))
        val boxtopusCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_boxtopus"))

        var s1 = tahmState(starLevel = 1).copy(playerHand = listOf(codgerCard, boxtopusCard))
        s1 = SpellResolver.playCardFromHand(s1, codgerCard.instanceId)
        val codgerOnBoard = s1.playerBoard.first { it.template.id == "card_crusty_codger" }
        // Base 2|4 takes 2 self-dmg -> 2|2, 1★ adds +1|+1 -> 3|3, has QUICK_ATTACK + SUPPORT
        assertEquals(3, codgerOnBoard.power)
        assertEquals(3, codgerOnBoard.health)
        assertTrue(codgerOnBoard.keywords.contains(Keyword.QUICK_ATTACK))
        assertTrue(codgerOnBoard.keywords.contains(Keyword.SUPPORT))

        s1 = s1.copy(priorityHolder = PriorityHolder.PLAYER)
        s1 = SpellResolver.playCardFromHand(s1, boxtopusCard.instanceId)
        val boxOnBoard = s1.playerBoard.first { it.template.id == "card_boxtopus" }
        // Base 3|4 takes 3 self-dmg -> 3|1, 1★ adds +1|+1 -> 4|2, has SPELLSHIELD
        assertEquals(4, boxOnBoard.power)
        assertEquals(2, boxOnBoard.health)
        assertTrue(boxOnBoard.hasSpellShield)

        // Attack with Codger supporting Boxtopus -> Boxtopus gets temporary +1|+1 this round, then expires at round end
        var sAtk = s1.copy(priorityHolder = PriorityHolder.PLAYER, playerHasAttackToken = true, enemyBoard = emptyList())
        sAtk = CombatEngine.enterAttackDeclaration(sAtk)
        sAtk = CombatEngine.toggleUnitAttack(sAtk, codgerOnBoard.instanceId)
        sAtk = CombatEngine.toggleUnitAttack(sAtk, boxOnBoard.instanceId)
        sAtk = CombatEngine.commitPlayerAttack(sAtk)
        sAtk = CombatEngine.finishPlayerAttackCombat(sAtk)
        val supportedBox = sAtk.playerBoard.first { it.instanceId == boxOnBoard.instanceId }
        assertEquals(5, supportedBox.power)
        assertEquals(3, supportedBox.health)
        assertEquals(6, supportedBox.maxHealth)

        val afterRound = RoundEngine.advanceToNextRound(sAtk, mutableListOf())
        val boxAfterRound = afterRound.playerBoard.first { it.instanceId == boxOnBoard.instanceId }
        assertEquals(4, boxAfterRound.power)
        assertEquals(3, boxAfterRound.health)
        assertEquals(5, boxAfterRound.maxHealth)

        // Enemy spell targeting Boxtopus is blocked by SpellShield
        val afterEnemyPing = CombatResolutionEngine.damageUnit(
            s1,
            boxOnBoard.instanceId,
            isEnemy = false,
            damage = 2,
            isSpell = true,
            fromAllyEffect = false,
            logs = mutableListOf()
        )
        val shieldedBox = afterEnemyPing.playerBoard.first { it.instanceId == boxOnBoard.instanceId }
        assertFalse(shieldedBox.hasSpellShield)
        assertEquals(2, shieldedBox.health)

        // 3★ +2|+2 on surviving self-damage at round start via Lounging Lizard + grants +1 mana
        val healthyLizard = UnitOnBoard(
            instanceId = "liz_1",
            template = CardCatalog.getCard("card_lounging_lizard"),
            ownerIsPlayer = true,
            power = 3,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.ELUSIVE)
        )
        val s3 = RoundEngine.applyRoundStartHooks(
            tahmState(starLevel = 3, playerMana = 4, playerMaxMana = 4, playerBoard = listOf(healthyLizard)),
            isGameStart = false
        )
        val updatedLiz = s3.playerBoard.first { it.instanceId == "liz_1" }
        assertEquals(5, updatedLiz.power)
        assertEquals(5, updatedLiz.health)
        assertEquals(5, s3.playerMana)

        // Dying Lounging Lizard (2 HP takes 2 dmg -> dies) does NOT grant +1 mana
        val dyingLizard = healthyLizard.copy(instanceId = "liz_dead", health = 2)
        val sDead = RoundEngine.applyRoundStartHooks(
            tahmState(starLevel = 3, playerMana = 4, playerMaxMana = 4, playerBoard = listOf(dyingLizard)),
            isGameStart = false
        )
        assertTrue(sDead.playerBoard.none { it.instanceId == "liz_dead" })
        assertEquals(4, sDead.playerMana)
    }

    @Test
    fun `health potion heals 3 and grants permanent 2-2 to strongest ally and citrus courier requires plunder`() {
        val woundedAlly = UnitOnBoard(
            instanceId = "ally_1",
            template = CardCatalog.getCard("card_boxtopus"),
            ownerIsPlayer = true,
            power = 3,
            health = 1,
            maxHealth = 4,
            keywords = setOf(Keyword.CHALLENGER)
        )
        val strongestAlly = UnitOnBoard(
            instanceId = "ally_strong",
            template = CardCatalog.getCard("card_wandering_water_spirit"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.ATTUNE)
        )
        val potOnUnit = RoundEngine.createHandInstance(CardCatalog.getCard("card_health_potion"))
        val potOnNexus = RoundEngine.createHandInstance(CardCatalog.getCard("card_health_potion"))

        var s = tahmState(
            starLevel = 4,
            playerNexusHp = 20,
            playerMaxHp = 30,
            playerBoard = listOf(woundedAlly, strongestAlly)
        ).copy(playerHand = listOf(potOnUnit, potOnNexus), playerHasAttackToken = false)

        s = SpellResolver.playCardFromHand(s, potOnUnit.instanceId, targetUnitId = "ally_1")
        val healedAlly = s.playerBoard.first { it.instanceId == "ally_1" }
        val buffedStrongest = s.playerBoard.first { it.instanceId == "ally_strong" }
        // Healed ally gets only heal (no 4★ bonus), Nexus unchanged, strongest ally permanently gets +2|+2
        assertEquals(3, healedAlly.power)
        assertEquals(4, healedAlly.health)
        assertEquals(7, buffedStrongest.power)
        assertEquals(6, buffedStrongest.health)
        assertEquals(6, buffedStrongest.maxHealth)
        assertEquals(20, s.playerNexusHp)

        // Health Potion targeting Nexus also grants +2|+2 to strongest ally permanently
        s = SpellResolver.playCardFromHand(s, potOnNexus.instanceId, targetUnitId = "PLAYER_NEXUS")
        assertEquals(23, s.playerNexusHp)
        val strongestAfterSecond = s.playerBoard.first { it.instanceId == "ally_strong" }
        assertEquals(9, strongestAfterSecond.power)
        assertEquals(8, strongestAfterSecond.health)

        // Bonus persists across round end
        val nextRound = RoundEngine.advanceToNextRound(s, mutableListOf())
        assertEquals(9, nextRound.playerBoard.first { it.instanceId == "ally_strong" }.power)
        assertEquals(8, nextRound.playerBoard.first { it.instanceId == "ally_strong" }.health)

        // Citrus Courier does NOT trigger without Plunder
        val courierNoPlunder = RoundEngine.createHandInstance(CardCatalog.getCard("card_citrus_courier"))
        val sNoPlunder = tahmState(
            starLevel = 1,
            playerNexusHp = 20,
            playerMaxHp = 30,
            playerBoard = listOf(woundedAlly),
            playerPlunderActive = false
        ).copy(playerHand = listOf(courierNoPlunder), playerHasAttackToken = false)
        val afterNoPlunder = SpellResolver.playCardFromHand(sNoPlunder, courierNoPlunder.instanceId)
        assertEquals(1, afterNoPlunder.playerBoard.first { it.instanceId == "ally_1" }.health)
        assertEquals(20, afterNoPlunder.playerNexusHp)
        assertFalse(afterNoPlunder.playerHasAttackToken)

        // Dealing damage to enemy Nexus enables Plunder -> Citrus Courier heals allies + Nexus + Rallies
        val withDamage = CombatResolutionEngine.dealDamageToEnemyNexus(sNoPlunder, 1, mutableListOf())
        assertTrue(withDamage.playerPlunderActive)
        val afterPlunder = SpellResolver.playCardFromHand(withDamage, courierNoPlunder.instanceId)
        assertEquals(4, afterPlunder.playerBoard.first { it.instanceId == "ally_1" }.health)
        assertEquals(23, afterPlunder.playerNexusHp)
        assertTrue(afterPlunder.playerHasAttackToken)
    }

    @Test
    fun `all champions start with 3 mana at 5 star and tahm 4 star refills spell mana`() {
        val adventure = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adventure.mapNodes.first { it.id == "d_fight_1a" }
        listOf("champ_anivia", "champ_tryndamere", "champ_tahm_kench").forEach { champId ->
            val encounter = RoundEngine.createEncounter(
                node = node,
                adventure = adventure,
                loadout = ChampionLoadout(championId = champId, starLevel = 5),
                runState = RunState(
                    runId = "test_run",
                    championId = champId,
                    adventureId = adventure.id,
                    currentNodeId = node.id,
                    currentNexusHp = 30,
                    maxNexusHp = 30,
                    gold = 0,
                    rerollsRemaining = 2
                ),
                rng = Random(42)
            )
            assertEquals("Expected 3 starting mana for $champId at 5★", 3, encounter.playerMana)
            assertEquals("Expected 3 max mana for $champId at 5★", 3, encounter.playerMaxMana)
        }

        val encounterTahm4 = RoundEngine.createEncounter(
            node = node,
            adventure = adventure,
            loadout = ChampionLoadout(championId = "champ_tahm_kench", starLevel = 4),
            runState = RunState(
                runId = "test_run_tahm",
                championId = "champ_tahm_kench",
                adventureId = adventure.id,
                currentNodeId = node.id,
                currentNexusHp = 30,
                maxNexusHp = 30,
                gold = 0,
                rerollsRemaining = 2
            ),
            rng = Random(42)
        )
        assertEquals(3, encounterTahm4.playerSpellMana)

        val roundStartTahm4 = RoundEngine.applyRoundStartHooks(
            tahmState(starLevel = 4, playerSpellMana = 0),
            isGameStart = false
        )
        assertEquals(3, roundStartTahm4.playerSpellMana)
    }

    @Test
    fun `tahm 2 star creates discounted copy on capture and 6 star upgrades acquired taste to fast and absorbs lv2 enemy keywords and temp stats`() {
        val tahmLv2 = UnitOnBoard(
            instanceId = "tahm_lv2",
            template = CardCatalog.getCard("card_tahm_kench"),
            ownerIsPlayer = true,
            power = 3,
            health = 7,
            maxHealth = 7,
            keywords = emptySet(),
            isLeveledUp = true
        )
        val enemy = UnitOnBoard(
            instanceId = "big_enemy",
            template = CardCatalog.getCard("card_razorscale_hunter"),
            ownerIsPlayer = false,
            power = 6,
            health = 6,
            maxHealth = 6,
            keywords = setOf(Keyword.SCOUT, Keyword.REGENERATION, Keyword.OVERWHELM, Keyword.AGITATED, Keyword.VULNERABLE)
        )
        val allyToEat = UnitOnBoard(
            instanceId = "ally_snack",
            template = CardCatalog.getCard("card_wandering_water_spirit"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.ATTUNE)
        )
        val taste = RoundEngine.createHandInstance(CardCatalog.getCard("card_acquired_taste"), isFleeting = true)
        val bayou = RoundEngine.createHandInstance(CardCatalog.getCard("card_bayou_brunch"))

        assertEquals(TargetType.UNIT, taste.template.targeting.targetType)
        assertEquals(TargetSide.ENEMY, taste.template.targeting.targetSide)
        assertEquals(1, taste.template.targeting.targetCount)

        // Cannot play Acquired Taste without Tahm Kench on board
        val stateWithoutTahm = tahmState(
            starLevel = 6,
            playerMana = 4,
            playerBoard = listOf(allyToEat),
            enemyBoard = listOf(enemy)
        ).copy(playerHand = listOf(taste))
        assertFalse("Acquired Taste requires Tahm Kench on board", stateWithoutTahm.canPlayCard(taste))

        // 1. Acquired Taste keeps cost 2 at 6★ and switches speed from SLOW to FAST (usable in combat!)
        var s = tahmState(
            starLevel = 6,
            playerMana = 4,
            playerSpellMana = 3,
            playerBoard = listOf(tahmLv2, allyToEat),
            enemyBoard = listOf(enemy)
        ).copy(
            playerHand = listOf(taste, bayou),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("tahm_lv2")
        )
        assertEquals(2, s.effectivePlayCost(taste))
        assertEquals(SpellSpeed.FAST, s.effectiveSpellSpeed(taste.template))
        assertTrue("Acquired Taste must be playable in combat as Fast spell at 6★", s.canPlayCard(taste))
        assertFalse("Bayou Brunch stays Slow so cannot be played in combat", s.canPlayCard(bayou))

        // 2. Play Acquired Taste targeting ONLY enemy -> enemy strikes Tahm (6 dmg -> 7-6=1, +2|+2 from 3★ -> 5|3), then Lv2 Tahm captures enemy!
        //    6★ grants positive keywords permanently (SCOUT, REGENERATION, OVERWHELM — NOT AGITATED or VULNERABLE)
        //    and gives enemy's current Power|Health (+6|+6) temporarily this round!
        //    2★ creates 1 copy of Razorscale Hunter in hand with -1 cost (5 -> 4).
        s = SpellResolver.playCardFromHand(s, taste.instanceId, targetUnitId = "big_enemy")
        s = CombatEngine.resolveSpellStack(s)

        val tahmAfterEnemyCapture = s.playerBoard.first { it.instanceId == "tahm_lv2" }
        assertTrue(tahmAfterEnemyCapture.keywords.contains(Keyword.SCOUT))
        assertTrue(tahmAfterEnemyCapture.keywords.contains(Keyword.REGENERATION))
        assertTrue(tahmAfterEnemyCapture.keywords.contains(Keyword.OVERWHELM))
        assertFalse(tahmAfterEnemyCapture.keywords.contains(Keyword.AGITATED))
        assertFalse(tahmAfterEnemyCapture.keywords.contains(Keyword.VULNERABLE))
        assertEquals(11, tahmAfterEnemyCapture.power) // 3 + 2 (3★ survive) + 6 (temp)
        assertEquals(9, tahmAfterEnemyCapture.health) // (7 - 6 + 2) + 6 (temp)
        assertEquals(15, tahmAfterEnemyCapture.maxHealth) // (7 + 2) + 6 (temp)

        val createdHunter = s.playerHand.lastOrNull { it.template.id == "card_razorscale_hunter" }
        assertNotNull("2★ must create copy of captured enemy in hand", createdHunter)
        assertEquals(4, createdHunter!!.effectiveCost)

        // End round -> temp +6|+6 expires, REGENERATION heals back to maxHealth (9), positive keywords stay permanently!
        val afterRound = RoundEngine.advanceToNextRound(s, mutableListOf())
        val tahmNextRound = afterRound.playerBoard.first { it.instanceId == "tahm_lv2" }
        assertEquals(5, tahmNextRound.power)
        assertEquals(9, tahmNextRound.maxHealth)
        assertEquals(9, tahmNextRound.health)
        assertTrue(tahmNextRound.keywords.contains(Keyword.SCOUT))
        assertTrue(tahmNextRound.keywords.contains(Keyword.REGENERATION))
        assertTrue(tahmNextRound.keywords.contains(Keyword.OVERWHELM))

        // 3. Bayou Brunch (2 mana) + Champ Spell (2 mana, shuffles 1 Tahm into draw pile) + 2★ discounted copy of ally
        val champSpell = RoundEngine.createHandInstance(CardCatalog.getCard("card_tahm_kench_bayou_brunch"))
        val drawCountBefore = afterRound.playerDrawPile.count { it.template.id == "card_tahm_kench" }
        var sChamp = afterRound.copy(
            playerMana = 2,
            playerSpellMana = 0,
            playerHand = listOf(champSpell),
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.MAIN_ACTION_PHASE
        )
        sChamp = SpellResolver.playCardFromHand(sChamp, champSpell.instanceId, targetUnitId = "tahm_lv2|ally_snack")
        sChamp = CombatEngine.resolveSpellStack(sChamp)
        assertEquals(drawCountBefore + 1, sChamp.playerDrawPile.count { it.template.id == "card_tahm_kench" })
        val createdSpirit = sChamp.playerHand.lastOrNull { it.template.id == "card_wandering_water_spirit" }
        assertNotNull("2★ must create copy of captured ally in hand", createdSpirit)
        assertEquals(2, createdSpirit!!.effectiveCost) // 3 - 1 = 2

        // 4. Lv2 Tahm Kench Attack trigger: obliterates captured enemies and releases captured allies
        assertEquals(2, sChamp.playerBoard.first { it.instanceId == "tahm_lv2" }.capturedUnits.size)
        assertTrue(sChamp.playerBoard.none { it.instanceId == "ally_snack" })
        var sLv2Attack = sChamp.copy(
            priorityHolder = PriorityHolder.PLAYER,
            playerHasAttackToken = true,
            phase = CombatPhase.MAIN_ACTION_PHASE
        )
        sLv2Attack = CombatEngine.enterAttackDeclaration(sLv2Attack)
        sLv2Attack = CombatEngine.toggleUnitAttack(sLv2Attack, "tahm_lv2")
        sLv2Attack = CombatEngine.commitPlayerAttack(sLv2Attack)

        val tahmAfterAttack = sLv2Attack.playerBoard.first { it.instanceId == "tahm_lv2" }
        assertTrue("Lv2 Tahm Kench attack must empty capturedUnits", tahmAfterAttack.capturedUnits.isEmpty())
        assertTrue("Captured enemy must remain obliterated", sLv2Attack.enemyBoard.none { it.instanceId == "big_enemy" })
        assertTrue("Captured ally must be released back onto player board", sLv2Attack.playerBoard.any { it.instanceId == "ally_snack" })
        assertNotNull(sLv2Attack.lastTahmFeastEvent)
        val feastEvent = sLv2Attack.lastTahmFeastEvent!!
        assertFalse(feastEvent.isLevelUp)
        assertEquals(listOf("big_enemy"), feastEvent.obliteratedEnemies.map { it.instanceId })
        assertEquals(listOf("ally_snack"), feastEvent.releasedAllies.map { it.instanceId })
    }

    @Test
    fun `lv1 tahm kench capturing 3 mixed units levels up obliterates enemies releases allies and emits feast event`() {
        val tahmLv1 = UnitOnBoard(
            instanceId = "tahm_lv1",
            template = CardCatalog.getCard("card_tahm_kench"),
            ownerIsPlayer = true,
            power = 2,
            health = 6,
            maxHealth = 6,
            keywords = emptySet(),
            isLeveledUp = false
        )
        val allySnack = UnitOnBoard(
            instanceId = "ally_1",
            template = CardCatalog.getCard("card_wandering_water_spirit"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.ATTUNE)
        )
        val enemy1 = UnitOnBoard(
            instanceId = "enemy_1",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val enemy2 = UnitOnBoard(
            instanceId = "enemy_2",
            template = CardCatalog.getCard("card_brightsteel_protector"),
            ownerIsPlayer = false,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val bayou = RoundEngine.createHandInstance(CardCatalog.getCard("card_bayou_brunch"))
        val taste1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_acquired_taste"), isFleeting = true)
        val taste2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_acquired_taste"), isFleeting = true)

        var s = tahmState(
            starLevel = 3,
            playerMana = 10,
            playerSpellMana = 3,
            playerBoard = listOf(tahmLv1, allySnack),
            enemyBoard = listOf(enemy1, enemy2)
        ).copy(
            playerHand = listOf(bayou, taste1, taste2),
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.MAIN_ACTION_PHASE
        )

        // Capture #1: ally via Bayou Brunch (1/3)
        s = SpellResolver.playCardFromHand(s, bayou.instanceId, targetUnitId = "tahm_lv1|ally_1")
        s = CombatEngine.resolveSpellStack(s)
        var liveTahm = s.playerBoard.first { it.instanceId == "tahm_lv1" }
        assertFalse(liveTahm.isLeveledUp)
        assertEquals(1, liveTahm.levelProgress)
        assertEquals(1, liveTahm.capturedUnits.size)

        // Capture #2: enemy1 via Acquired Taste (2/3)
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, taste1.instanceId, targetUnitId = "enemy_1")
        s = CombatEngine.resolveSpellStack(s)
        liveTahm = s.playerBoard.first { it.instanceId == "tahm_lv1" }
        assertFalse(liveTahm.isLeveledUp)
        assertEquals(2, liveTahm.levelProgress)
        assertEquals(2, liveTahm.capturedUnits.size)

        // Capture #3: enemy2 via Acquired Taste (3/3 -> Lv2 + obliterate both enemies + release ally + emit level-up feast event!)
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, taste2.instanceId, targetUnitId = "enemy_2")
        s = CombatEngine.resolveSpellStack(s)
        liveTahm = s.playerBoard.first { it.instanceId == "tahm_lv1" }
        assertTrue("Tahm Kench must level up to Lv2 after 3 mixed captures", liveTahm.isLeveledUp)
        assertTrue(liveTahm.capturedUnits.isEmpty())
        assertTrue(s.enemyBoard.none { it.instanceId == "enemy_1" || it.instanceId == "enemy_2" })
        assertTrue("Captured ally must return to board on Lv2 level-up", s.playerBoard.any { it.instanceId == "ally_1" })

        val feast = s.lastTahmFeastEvent
        assertNotNull("Level-up feast event must be recorded for visual overlay", feast)
        assertTrue(feast!!.isLevelUp)
        assertEquals("tahm_lv1", feast.tahmInstanceId)
        assertEquals(listOf("enemy_1", "enemy_2"), feast.obliteratedEnemies.map { it.instanceId })
        assertEquals(listOf("ally_1"), feast.releasedAllies.map { it.instanceId })
    }
}
