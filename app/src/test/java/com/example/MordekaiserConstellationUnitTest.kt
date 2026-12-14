package com.example

import com.example.data.repository.GameRepository
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PowerResolver
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.DeckCardEntry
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MordekaiserConstellationUnitTest {

    private fun baseMordState(
        starLevel: Int = 1,
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        playerHasAttackToken: Boolean = true,
        round: Int = 1
    ): CombatState {
        return testBaseState(
            playerMana = 10,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            playerHasAttackToken = playerHasAttackToken
        ).copy(
            championId = "champ_mordekaiser",
            starLevel = starLevel,
            round = round,
            playerMaxMana = 10,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            enemyDrawPool = listOf(CardCatalog.getCard("card_badgerbear")),
            rngSeed = 42L
        )
    }

    @Test
    fun `mordekaiser catalog star powers minimal base deck and portraits match spec`() {
        val champ = CardCatalog.getChampion("champ_mordekaiser")
        assertEquals("Mordekaiser", champ.name)
        assertEquals(Region.SHADOW_ISLES, champ.region)
        assertEquals("card_mordekaiser", champ.cardId)
        assertTrue("No unrequested constellation nodes should be added", champ.constellationNodes.isEmpty())
        val expectedDeck = listOf(
            DeckCardEntry("card_ac_linh_xieng_xich", 2),
            DeckCardEntry("card_quan_doan_boc_pha", 2),
            DeckCardEntry("card_bua_tiec_ghe_tom", 2),
            DeckCardEntry("card_ac_quy_dam_kiem", 2),
            DeckCardEntry("card_tieng_goi_man_suong", 2),
            DeckCardEntry("card_ban_tay_chet_choc", 2),
            DeckCardEntry("card_bong_ma_co_ngu", 2),
            DeckCardEntry("card_chua_te_mallat", 2),
            DeckCardEntry("card_mordekaiser", 2)
        )
        assertEquals(expectedDeck, champ.baseDeck)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertEquals(
            expectedDeck,
            CardCatalog.applyLevelDeckItems("champ_mordekaiser", champ.baseDeck, 30)
        )
        assertEquals(6, champ.starPowers.size)
        assertEquals(
            listOf(
                "Hai Lần Bị Hạ Gục",
                "Ba Lần Tái Sinh",
                "Hai Lần Bị Hạ Gục II",
                "Vương Quốc Tử Vong",
                "Quân Đoàn Cõi Chết",
                "Vương Quốc Linh Hồn"
            ),
            champ.starPowers.map { it.title }
        )

        val mordCard = CardCatalog.getCard("card_mordekaiser")
        assertEquals(CardType.CHAMPION, mordCard.type)
        assertTrue(mordCard.isChampion)
        assertEquals(7, mordCard.cost)
        assertEquals(5, mordCard.basePower)
        assertEquals(8, mordCard.baseHealth)
        assertTrue(mordCard.keywords.contains(Keyword.CHALLENGER))
        assertEquals(TargetType.UNIT, mordCard.targeting.targetType)
        assertEquals(TargetSide.ALLY, mordCard.targeting.targetSide)
        assertEquals(2, mordCard.targeting.targetCount)
        assertTrue(mordCard.targeting.allowFewerTargets)

        val giapBatDiet = CardCatalog.getCard("card_giap_bat_diet")
        assertEquals(CardType.SPELL, giapBatDiet.type)
        assertEquals(Region.NOXUS, giapBatDiet.region)
        assertEquals(SpellSpeed.BURST, giapBatDiet.spellSpeed)
        assertEquals(3, giapBatDiet.cost)
        assertEquals(CardEffectType.GRANT_DEATHLESS_ALLY, giapBatDiet.effectType)
        assertEquals(TargetType.UNIT, giapBatDiet.targeting.targetType)
        assertEquals(TargetSide.ALLY, giapBatDiet.targeting.targetSide)

        val deathRealm = CardCatalog.getCard("card_vuong_quoc_tu_vong")
        assertEquals(CardType.SPELL, deathRealm.type)
        assertEquals(Region.NOXUS, deathRealm.region)
        assertEquals(SpellSpeed.FOCUS, deathRealm.spellSpeed)
        assertEquals(2, deathRealm.cost)
        assertTrue(deathRealm.keywords.isEmpty())
        assertEquals(CardEffectType.MORDEKAISER_DEATH_REALM, deathRealm.effectType)
        assertEquals(TargetType.UNIT_PAIR, deathRealm.targeting.targetType)
        assertEquals(TargetSide.ALLY_AND_ENEMY, deathRealm.targeting.targetSide)

        val mordRes = cardPortraitRes("card_mordekaiser")
        val mordLv2Res = championPortraitRes("card_mordekaiser", isLeveledUp = true, isLevel3 = false)
        val mordLv3Res = championPortraitRes("card_mordekaiser", isLeveledUp = true, isLevel3 = true)
        val champRes = championPortraitRes("champ_mordekaiser")
        val giapRes = cardPortraitRes("card_giap_bat_diet")
        val realmRes = cardPortraitRes("card_vuong_quoc_tu_vong")
        assertNotNull(mordRes)
        assertNotNull(mordLv2Res)
        assertNotNull(mordLv3Res)
        assertNotNull(champRes)
        assertNotNull(giapRes)
        assertNotNull(realmRes)
        assertEquals(mordRes, champRes)
        assertNotEquals(mordRes, mordLv2Res)
        assertNotEquals(mordLv2Res, mordLv3Res)
        assertNotEquals(mordRes, mordLv3Res)
        assertNotEquals(mordRes, giapRes)
        assertNotEquals(mordRes, realmRes)
        assertNotEquals(giapRes, realmRes)
        val deckCardIds = listOf(
            "card_ac_linh_xieng_xich",
            "card_quan_doan_boc_pha",
            "card_bua_tiec_ghe_tom",
            "card_ac_quy_dam_kiem",
            "card_tieng_goi_man_suong",
            "card_ban_tay_chet_choc",
            "card_bong_ma_co_ngu",
            "card_chua_te_mallat",
            "card_mordekaiser",
            "card_giap_bat_diet",
            "card_vuong_quoc_tu_vong"
        )
        val artResources = deckCardIds.map { id ->
            val res = cardPortraitRes(id)
            assertNotNull("Expected portrait for $id", res)
            assertTrue("Expected full-frame art for $id", isFullFrameCardArt(id))
            res!!
        }
        assertEquals(deckCardIds.size, artResources.toSet().size)
        assertEquals("card_mordekaiser_vuong_quoc_tu_vong", CardCatalog.championSpellIdFor("card_mordekaiser"))
        val champSpell = CardCatalog.getCard("card_mordekaiser_vuong_quoc_tu_vong")
        assertEquals(CardType.SPELL, champSpell.type)
        assertEquals(CardEffectType.MORDEKAISER_DEATH_REALM, champSpell.effectType)
        assertEquals(realmRes, cardPortraitRes("card_mordekaiser_vuong_quoc_tu_vong"))
        assertTrue(isFullFrameCardArt("card_mordekaiser_vuong_quoc_tu_vong"))
        assertNotEquals(0, R.raw.mordekaiser_lv2_up)
        assertNotEquals(0, R.raw.mordekaiser_lv3_up)

        val dummyMordLv1 = UnitOnBoard(
            instanceId = "u_mord_1",
            template = mordCard,
            ownerIsPlayer = true,
            power = 5,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.CHALLENGER),
            isLeveledUp = false,
            isLevel3 = false
        )
        assertFalse(com.example.ui.components.shouldPlayMordekaiserLevelUpVideo(dummyMordLv1))
        assertNull(com.example.ui.components.mordekaiserLevelUpVideoRes(dummyMordLv1))
        assertTrue(com.example.ui.components.shouldPlayMordekaiserLevelUpVideo(dummyMordLv1.copy(isLeveledUp = true, isLevel3 = false)))
        assertEquals(
            R.raw.mordekaiser_lv2_up,
            com.example.ui.components.mordekaiserLevelUpVideoRes(dummyMordLv1.copy(isLeveledUp = true, isLevel3 = false))
        )
        assertTrue(com.example.ui.components.shouldPlayMordekaiserLevelUpVideo(dummyMordLv1.copy(isLeveledUp = true, isLevel3 = true)))
        assertEquals(
            R.raw.mordekaiser_lv3_up,
            com.example.ui.components.mordekaiserLevelUpVideoRes(dummyMordLv1.copy(isLeveledUp = true, isLevel3 = true))
        )
    }

    @Test
    fun `1 star creates Giap Bat Diet only with attack token and discounts existing copy`() {
        var state = baseMordState(starLevel = 1, playerHasAttackToken = true, round = 1)
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = true)
        assertEquals(1, state.playerHand.count { it.template.id == "card_giap_bat_diet" })
        assertEquals(2, state.playerHand.first { it.template.id == "card_giap_bat_diet" }.effectiveCost)

        // Round without attack token: does NOT create or discount
        state = state.copy(round = 2, playerHasAttackToken = false)
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = false)
        assertEquals(1, state.playerHand.count { it.template.id == "card_giap_bat_diet" })
        assertEquals(2, state.playerHand.first { it.template.id == "card_giap_bat_diet" }.effectiveCost)

        // Round with attack token while already in hand: discounts by 1 without creating another copy
        state = state.copy(round = 3, playerHasAttackToken = true)
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = false)
        assertEquals(1, state.playerHand.count { it.template.id == "card_giap_bat_diet" })
        assertEquals(1, state.playerHand.first { it.template.id == "card_giap_bat_diet" }.effectiveCost)
    }

    @Test
    fun `2 star adds +1 starting mana and grants +2|+0 and Overwhelm on ally revival`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val run = RunState(
            runId = "r_mord_2",
            adventureId = adv.id,
            championId = "champ_mordekaiser",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 0,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = listOf(DeckCardEntry("card_mordekaiser", 2))
        )
        val loadout2 = ChampionLoadout(championId = "champ_mordekaiser", starLevel = 2, championLevel = 1, isUnlocked = true)
        val encounter2 = CombatEngine.createEncounter(run, loadout2, adv, node)
        assertEquals(2, encounter2.playerMaxMana)
        assertEquals(2, encounter2.playerMana)

        val deathlessAlly = UnitOnBoard(
            instanceId = "p_ally",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            hasDeathless = true,
            keywords = setOf(Keyword.DEATHLESS)
        )
        var state = baseMordState(starLevel = 2, playerBoard = listOf(deathlessAlly))
        val logs = mutableListOf<String>()
        state = CombatEngine.removeUnit(
            state = state,
            unitId = "p_ally",
            isEnemy = false,
            logs = logs
        )
        assertEquals(1, state.playerBoard.size)
        val revived = state.playerBoard.first()
        assertNotEquals("p_ally", revived.instanceId)
        assertEquals(5, revived.effectivePower) // 3 + 2 from 2★
        assertEquals(1, revived.health)
        assertTrue(revived.keywords.contains(Keyword.OVERWHELM))
    }

    @Test
    fun `3 star triggers every round without attack token and buffs Deathless allies +1|+1 once`() {
        var state = baseMordState(starLevel = 3, playerHasAttackToken = false, round = 1)
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = true)
        assertEquals(1, state.playerHand.count { it.template.id == "card_giap_bat_diet" })
        assertEquals(2, state.playerHand.first { it.template.id == "card_giap_bat_diet" }.effectiveCost)

        state = state.copy(round = 2, playerHasAttackToken = false)
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = false)
        assertEquals(1, state.playerHand.count { it.template.id == "card_giap_bat_diet" })
        assertEquals(1, state.playerHand.first { it.template.id == "card_giap_bat_diet" }.effectiveCost)

        // Casting Giap Bat Diet grants Deathless and immediately grants +1|+1 under 3★
        val ally = UnitOnBoard(
            instanceId = "p_cithria",
            template = CardCatalog.getCard("card_cithria"), // 2|2
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val giapCard = state.playerHand.first { it.template.id == "card_giap_bat_diet" }
        var castState = state.copy(
            playerBoard = listOf(ally),
            playerMana = 10
        )
        castState = CombatEngine.playCardFromHand(castState, giapCard.instanceId, targetUnitId = "p_cithria")
        val buffed = castState.playerBoard.first { it.instanceId == "p_cithria" }
        assertTrue(buffed.hasDeathless)
        assertTrue(buffed.keywords.contains(Keyword.DEATHLESS))
        assertEquals(3, buffed.effectivePower)
        assertEquals(3, buffed.health)
        assertEquals(3, buffed.maxHealth)

        // Applying 3★ Deathless check again must NOT double-buff
        val logs = mutableListOf<String>()
        castState = PowerResolver.applyMordekaiser3StarDeathlessBuff(castState, "p_cithria", logs)
        val stillOnce = castState.playerBoard.first { it.instanceId == "p_cithria" }
        assertEquals(3, stillOnce.effectivePower)
        assertEquals(3, stillOnce.health)

        // Summoning a unit that already has DEATHLESS gets +1|+1 too
        val deathlessCard = RoundEngine.createHandInstance(
            CardCatalog.getCard("card_cithria").copy(keywords = setOf(Keyword.DEATHLESS)),
            isCreated = true
        )
        val (summonedState, summonedId) = SpellResolver.summonPlayerUnit(castState, deathlessCard, logs)
        assertNotNull(summonedId)
        val summonedUnit = summonedState.playerBoard.first { it.instanceId == summonedId }
        assertEquals(3, summonedUnit.effectivePower)
        assertEquals(3, summonedUnit.health)
    }

    @Test
    fun `4 star creates Focus Fleeting Vuong Quoc Tu Vong discounts Mordekaiser and drains 1 per unit death`() {
        val mordInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        var state = baseMordState(starLevel = 4, round = 1).copy(playerHand = listOf(mordInHand))
        state = RoundEngine.applyRoundStartHooks(state, isGameStart = true)
        val realmCard = state.playerHand.firstOrNull { it.template.id == "card_vuong_quoc_tu_vong" }
        assertNotNull(realmCard)
        assertTrue(realmCard!!.isFleeting)
        assertEquals(2, realmCard.effectiveCost)
        assertEquals(SpellSpeed.FOCUS, realmCard.template.spellSpeed)

        // Case 1: Both ally and enemy die from mutual strike -> drains 2 total (enemy -2, player +2), Mordekaiser cost reduced by 1
        val fragileAlly = UnitOnBoard(
            instanceId = "p_glass",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val fragileEnemy = UnitOnBoard(
            instanceId = "e_glass",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        state = state.copy(
            playerNexusHp = 25,
            enemyNexusHp = 25,
            playerBoard = listOf(fragileAlly),
            enemyBoard = listOf(fragileEnemy),
            playerMana = 10
        )
        val afterBothDie = CombatEngine.playCardFromHand(state, realmCard.instanceId, targetUnitId = "p_glass|e_glass")
        assertTrue(afterBothDie.playerBoard.isEmpty())
        assertTrue(afterBothDie.enemyBoard.isEmpty())
        assertEquals(23, afterBothDie.enemyNexusHp)
        assertEquals(27, afterBothDie.playerNexusHp)
        assertEquals(6, afterBothDie.playerHand.first { hc -> hc.template.id == "card_mordekaiser" }.effectiveCost)

        // Case 2: Only enemy dies -> drains 1, Mordekaiser discounts again
        val toughAlly = fragileAlly.copy(instanceId = "p_tank", power = 5, health = 8, maxHealth = 8)
        val weakEnemy = fragileEnemy.copy(instanceId = "e_weak", power = 2, health = 5, maxHealth = 5)
        val secondRealm = RoundEngine.createHandInstance(CardCatalog.getCard("card_vuong_quoc_tu_vong"), isFleeting = true)
        val stateOneDie = afterBothDie.copy(
            playerBoard = listOf(toughAlly),
            enemyBoard = listOf(weakEnemy),
            playerHand = afterBothDie.playerHand + secondRealm,
            playerMana = 10
        )
        val afterOneDies = CombatEngine.playCardFromHand(stateOneDie, secondRealm.instanceId, targetUnitId = "p_tank|e_weak")
        assertEquals(1, afterOneDies.playerBoard.size)
        assertTrue(afterOneDies.enemyBoard.isEmpty())
        assertEquals(22, afterOneDies.enemyNexusHp)
        assertEquals(28, afterOneDies.playerNexusHp)
        assertEquals(5, afterOneDies.playerHand.first { hc -> hc.template.id == "card_mordekaiser" }.effectiveCost)
    }

    @Test
    fun `5 star gives +2 starting mana and summons Ephemeral copy of strongest enemy killed last round on attack`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val run = RunState(
            runId = "r_mord_5",
            adventureId = adv.id,
            championId = "champ_mordekaiser",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 0,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = listOf(DeckCardEntry("card_mordekaiser", 2))
        )
        val loadout5 = ChampionLoadout(championId = "champ_mordekaiser", starLevel = 5, championLevel = 1, isUnlocked = true)
        val encounter5 = CombatEngine.createEncounter(run, loadout5, adv, node)
        assertEquals(3, encounter5.playerMaxMana) // 1 base + 1 (2★) + 1 (5★)

        val weakEnemy = UnitOnBoard(
            instanceId = "e_small",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val strongEnemy = UnitOnBoard(
            instanceId = "e_big",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 6,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.OVERWHELM)
        )
        val allyAttacker = UnitOnBoard(
            instanceId = "p_atk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        var state = baseMordState(
            starLevel = 5,
            playerBoard = listOf(allyAttacker),
            enemyBoard = listOf(weakEnemy, strongEnemy),
            round = 1
        )
        val logs = mutableListOf<String>()
        state = CombatEngine.removeUnit(state, "e_small", isEnemy = true, logs = logs)
        state = CombatEngine.removeUnit(state, "e_big", isEnemy = true, logs = logs)
        assertEquals(2, state.enemyUnitDeathsThisRound.size)

        // Advance to round 2 -> strongest killed enemy cached, round list cleared
        state = CombatEngine.advanceToNextRound(state, logs)
        assertTrue(state.enemyUnitDeathsThisRound.isEmpty())
        assertEquals("card_badgerbear", state.enemyStrongestUnitDiedLastRound?.template?.id)
        assertEquals(6, state.enemyStrongestUnitDiedLastRound?.effectivePower)

        // Commit player attack -> Ephemeral copy of strongEnemy joins attackingUnitIds
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = com.example.engine.PriorityHolder.PLAYER,
            phase = CombatPhase.MAIN_ACTION_PHASE
        )
        state = CombatEngine.enterAttackDeclaration(state)
        state = CombatEngine.toggleUnitAttack(state, "p_atk")
        state = CombatEngine.commitPlayerAttack(state)
        assertEquals(2, state.playerBoard.size)
        val summonedCopy = state.playerBoard.first { it.instanceId != "p_atk" }
        assertEquals("card_badgerbear", summonedCopy.template.id)
        assertEquals(6, summonedCopy.effectivePower)
        assertTrue(summonedCopy.keywords.contains(Keyword.EPHEMERAL))
        assertTrue(summonedCopy.keywords.contains(Keyword.OVERWHELM))
        assertTrue(state.attackingUnitIds.contains(summonedCopy.instanceId))

        // Advance to round 3 with no enemy deaths in round 2 -> cache clears
        state = CombatEngine.advanceToNextRound(state, logs)
        assertNull(state.enemyStrongestUnitDiedLastRound)
    }

    @Test
    fun `6 star collects 13 souls for Lv3 damage immunity gains +1|+0 per kill and prevents lethal at 1 HP for 1 round`() {
        val mordUnit = UnitOnBoard(
            instanceId = "p_mord",
            template = CardCatalog.getCard("card_mordekaiser"),
            ownerIsPlayer = true,
            power = 5,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.CHALLENGER)
        )
        var state = baseMordState(starLevel = 6, playerBoard = listOf(mordUnit), round = 1)
        val logs = mutableListOf<String>()

        // While Mordekaiser is still Lv1, unit deaths do NOT count toward Lv3 souls (0/13)
        val preLv2Enemy = UnitOnBoard(
            instanceId = "e_pre_lv2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        state = state.copy(enemyBoard = listOf(preLv2Enemy))
        state = CombatEngine.removeUnit(state, preLv2Enemy.instanceId, isEnemy = true, logs = logs)
        assertEquals(0, state.mordekaiserSoulsCollected)

        // Level Mordekaiser to Lv2 via ally deaths (8 x 5-power allies = 16 >= 15 points)
        // Note: deaths before Lv2 completes (including the 8th death that triggers Lv2) count 0 souls
        repeat(8) { i ->
            val a = UnitOnBoard(
                instanceId = "a_lv2_$i",
                template = CardCatalog.getCard("card_badgerbear"),
                ownerIsPlayer = true,
                power = 5,
                health = 4,
                maxHealth = 4,
                keywords = emptySet()
            )
            state = state.copy(playerBoard = state.playerBoard + a)
            state = CombatEngine.removeUnit(state, a.instanceId, isEnemy = false, logs = logs)
        }
        assertTrue(state.playerBoard.first { it.instanceId == "p_mord" }.isLeveledUp)
        assertEquals(0, state.mordekaiserSoulsCollected)
        assertFalse(state.mordekaiserLv3Unlocked)

        // Kill 12 units (mix of enemy and ally) after reaching Lv2 -> 12 souls, not yet Lv3
        repeat(6) { i ->
            val e = UnitOnBoard(
                instanceId = "e_fodder_$i",
                template = CardCatalog.getCard("card_cithria"),
                ownerIsPlayer = false,
                power = 2,
                health = 2,
                maxHealth = 2,
                keywords = emptySet()
            )
            state = state.copy(enemyBoard = state.enemyBoard + e)
            state = CombatEngine.removeUnit(state, e.instanceId, isEnemy = true, logs = logs)
        }
        repeat(6) { i ->
            val a = UnitOnBoard(
                instanceId = "a_fodder_$i",
                template = CardCatalog.getCard("card_cithria"),
                ownerIsPlayer = true,
                power = 2,
                health = 2,
                maxHealth = 2,
                keywords = emptySet()
            )
            state = state.copy(playerBoard = state.playerBoard + a)
            state = CombatEngine.removeUnit(state, a.instanceId, isEnemy = false, logs = logs)
        }
        assertEquals(12, state.mordekaiserSoulsCollected)
        assertFalse(state.mordekaiserLv3Unlocked)
        assertFalse(state.playerBoard.first { it.instanceId == "p_mord" }.isLevel3)

        // 13th death: Mordekaiser strikes and kills an enemy -> Lv3 unlocks (7|10) AND Mordekaiser gets +1|+0 for kill (= 8|10)
        val targetEnemy = UnitOnBoard(
            instanceId = "e_13",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        state = state.copy(enemyBoard = listOf(targetEnemy))
        state = CombatEngine.performNonCombatStrike(
            state = state,
            strikerId = "p_mord",
            strikerIsPlayer = true,
            targetId = "e_13",
            targetIsEnemy = true,
            logs = logs
        )
        assertEquals(13, state.mordekaiserSoulsCollected)
        assertTrue(state.mordekaiserLv3Unlocked)
        val lv3Mord = state.playerBoard.first { it.instanceId == "p_mord" }
        assertTrue(lv3Mord.isLeveledUp)
        assertTrue(lv3Mord.isLevel3)
        // Base 5 + Lv2 (+1) + Lv3 (+1) + Kill (+1) = 8; Health 8 + 1 + 1 = 10
        assertEquals(8, lv3Mord.effectivePower)
        assertEquals(10, lv3Mord.maxHealth)
        val hpBeforeDamage = lv3Mord.health

        // Lv3 Mordekaiser is immune to combat, spell damage, and kill effects
        val (afterSpellHit, spellDealt) = CombatResolutionEngine.damageUnitWithResult(
            state = state,
            unitId = "p_mord",
            isEnemy = false,
            damage = 20,
            isSpell = true,
            fromAllyEffect = false,
            logs = logs
        )
        assertEquals(0, spellDealt)
        assertEquals(hpBeforeDamage, afterSpellHit.playerBoard.first { it.instanceId == "p_mord" }.health)

        val (afterCombatHit, combatDealt) = CombatResolutionEngine.damageUnitWithResult(
            state = afterSpellHit,
            unitId = "p_mord",
            isEnemy = false,
            damage = 50,
            isSpell = false,
            fromAllyEffect = false,
            logs = logs
        )
        assertEquals(0, combatDealt)
        assertEquals(hpBeforeDamage, afterCombatHit.playerBoard.first { it.instanceId == "p_mord" }.health)

        val afterKillAttempt = CombatEngine.removeUnit(afterCombatHit, "p_mord", isEnemy = false, logs = logs)
        assertTrue(afterKillAttempt.playerBoard.any { it.instanceId == "p_mord" })

        // Newly summoned Mordekaiser while mordekaiserLv3Unlocked is true also enters as Lv3 (7|10)
        val secondMordCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        val (afterSecondSummon, secondMordId) = SpellResolver.summonPlayerUnit(afterKillAttempt, secondMordCard, logs)
        assertNotNull(secondMordId)
        val secondMord = afterSecondSummon.playerBoard.first { it.instanceId == secondMordId }
        assertTrue(secondMord.isLeveledUp)
        assertTrue(secondMord.isLevel3)
        assertEquals(7, secondMord.effectivePower)
        assertEquals(10, secondMord.health)

        // Nexus 1-HP protection: 10 HP taking 25 damage clamps to 1 and grants 1 round of immunity
        var nexusState = afterSecondSummon.copy(playerNexusHp = 10, playerNexusImmuneRounds = 0)
        nexusState = CombatResolutionEngine.dealDamageToPlayerNexus(nexusState, 25, logs)
        assertEquals(1, nexusState.playerNexusHp)
        assertEquals(1, nexusState.playerNexusImmuneRounds)
        assertNull(nexusState.playerWon)

        // Subsequent damage in the same round deals 0
        nexusState = CombatResolutionEngine.dealDamageToPlayerNexus(nexusState, 15, logs)
        assertEquals(1, nexusState.playerNexusHp)
        assertNull(nexusState.playerWon)

        // Next round resets immunity, allowing lethal damage
        nexusState = CombatEngine.advanceToNextRound(nexusState, logs)
        assertEquals(0, nexusState.playerNexusImmuneRounds)
        nexusState = CombatResolutionEngine.dealDamageToPlayerNexus(nexusState, 5, logs)
        assertEquals(0, nexusState.playerNexusHp)
        assertEquals(false, nexusState.playerWon)
    }

    @Test
    fun `mordekaiser play sacrifices 0 to 2 allies revives them levels up at 15 ally deaths and Lv2 attack drains on slay`() {
        val smallAlly = UnitOnBoard(
            instanceId = "p_small",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val bigAlly = UnitOnBoard(
            instanceId = "p_big",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val mordCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        var state = baseMordState(
            starLevel = 2,
            playerBoard = listOf(smallAlly, bigAlly),
            round = 1
        ).copy(
            playerHand = listOf(mordCard),
            playerMana = 10,
            playerNexusHp = 20,
            enemyNexusHp = 25
        )

        // Play Mordekaiser sacrificing both allies -> both sacrificed allies revive with 2★ +2|+0 & Overwhelm
        // Progress: smallAlly (+1) + bigAlly 5+ power (+2) = 3/15
        state = CombatEngine.playCardFromHand(state, mordCard.instanceId, targetUnitId = "p_small|p_big")
        val mordOnBoard = state.playerBoard.first { it.template.id == "card_mordekaiser" }
        assertEquals(5, mordOnBoard.effectivePower)
        assertEquals(8, mordOnBoard.health)
        assertFalse(mordOnBoard.isLeveledUp)
        assertEquals(3, state.playerBoard.size)
        assertEquals(3, state.mordekaiserAllyDeathsProgress)
        assertEquals(3, mordOnBoard.levelProgress)
        val revivedBig = state.playerBoard.first { it.template.id == "card_badgerbear" }
        assertEquals(6, revivedBig.effectivePower) // 4 base Badgerbear + 2 (2★)
        assertTrue(revivedBig.keywords.contains(Keyword.OVERWHELM))

        // Playing Mordekaiser with 0 sacrifices (allowFewerTargets = true) is valid
        val secondMord = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        val zeroSacrificeState = CombatEngine.playCardFromHand(
            state.copy(
                playerHand = listOf(secondMord),
                playerMana = 10,
                priorityHolder = com.example.engine.PriorityHolder.PLAYER
            ),
            secondMord.instanceId,
            targetUnitId = null
        )
        assertEquals(4, zeroSacrificeState.playerBoard.size)

        // Enemy killing an ally does NOT trigger Mordekaiser revive, but still counts ally death (5+ pow = +2)
        val logs = mutableListOf<String>()
        state = CombatEngine.removeUnit(
            state = state,
            unitId = revivedBig.instanceId,
            isEnemy = false,
            logs = logs,
            slainByPlayer = false
        )
        assertEquals(2, state.playerBoard.size) // Not revived since slainByPlayer = false
        assertEquals(5, state.mordekaiserAllyDeathsProgress) // 3 + 2

        // Reach 15+ ally deaths -> Mordekaiser levels up to Lv2 (6|9)
        repeat(5) { idx ->
            val bigFodder = UnitOnBoard(
                instanceId = "p_big_$idx",
                template = CardCatalog.getCard("card_badgerbear"),
                ownerIsPlayer = true,
                power = 5,
                health = 4,
                maxHealth = 4,
                keywords = emptySet()
            )
            state = state.copy(playerBoard = state.playerBoard + bigFodder)
            state = CombatEngine.removeUnit(state, bigFodder.instanceId, isEnemy = false, logs = logs, slainByPlayer = false)
        }
        assertEquals(15, state.mordekaiserAllyDeathsProgress)
        val lv2Mord = state.playerBoard.first { it.template.id == "card_mordekaiser" }
        assertTrue(lv2Mord.isLeveledUp)
        assertEquals(6, lv2Mord.effectivePower)
        assertEquals(9, lv2Mord.health)

        // Lv2 Mordekaiser attacks -> permanent Attack aura activates for rest of match
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = com.example.engine.PriorityHolder.PLAYER,
            phase = CombatPhase.MAIN_ACTION_PHASE
        )
        state = CombatEngine.enterAttackDeclaration(state)
        state = CombatEngine.toggleUnitAttack(state, lv2Mord.instanceId)
        state = CombatEngine.commitPlayerAttack(state)
        assertTrue(state.mordekaiserAttackDrainActive)

        // Resolve combat and advance round -> aura persists; slaying enemy drains 1 HP from enemy Nexus
        state = CombatEngine.advanceToNextRound(state, logs)
        assertTrue(state.mordekaiserAttackDrainActive)
        val enemyTarget = UnitOnBoard(
            instanceId = "e_victim",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val beforeEnemyHp = state.enemyNexusHp
        val beforePlayerHp = state.playerNexusHp
        state = CombatEngine.removeUnit(
            state = state.copy(enemyBoard = listOf(enemyTarget)),
            unitId = "e_victim",
            isEnemy = true,
            logs = logs,
            slainByPlayer = true
        )
        assertEquals(beforeEnemyHp - 1, state.enemyNexusHp)
        assertEquals(beforePlayerHp + 1, state.playerNexusHp)
    }

    @Test
    fun `mordekaiser seeds in repository at level 30 with 6 stars unlocked and all 3 relic slots`() = runBlocking {
        val dao = FakeGameDao()
        val repo = GameRepository(dao)
        repo.ensureSeeded()
        val loadout = repo.championLoadouts.first()["champ_mordekaiser"]
        assertNotNull(loadout)
        assertTrue(loadout!!.isUnlocked)
        assertEquals(30, loadout.championLevel)
        assertEquals(6, loadout.starLevel)
        assertEquals(3, loadout.unlockedRelicSlots)
        assertEquals(3, loadout.cosmicForgedSlots)
    }

    @Test
    fun `mordekaiser starter deck units and spells execute their mechanics`() {
        val logs = mutableListOf<String>()

        // 1. Quân Đoàn Bộc Phá (2 mana 3|2 Noxus): Last Breath deals 1 damage to enemy Nexus
        val legion = UnitOnBoard(
            instanceId = "p_legion",
            template = CardCatalog.getCard("card_quan_doan_boc_pha"),
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        assertEquals(Region.NOXUS, legion.template.region)
        assertEquals(2, legion.template.cost)
        var state = baseMordState(starLevel = 1, playerBoard = listOf(legion)).copy(enemyNexusHp = 20)
        state = CombatEngine.removeUnit(state, "p_legion", isEnemy = false, logs = logs)
        assertEquals(19, state.enemyNexusHp)

        // 2. Ác Linh Xiềng Xích (1 mana 1|1 SI): Last Breath queues 1 copy created in hand on next ally revive
        //    plus Ác Quỷ Đâm Kiếm (3 mana 2|3 Noxus Deathless): grants Challenger to revived allies
        val geist = UnitOnBoard(
            instanceId = "p_geist",
            template = CardCatalog.getCard("card_ac_linh_xieng_xich"),
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        val fiend = UnitOnBoard(
            instanceId = "p_fiend",
            template = CardCatalog.getCard("card_ac_quy_dam_kiem"),
            ownerIsPlayer = true,
            power = 2,
            health = 3,
            maxHealth = 3,
            hasDeathless = true,
            keywords = setOf(Keyword.DEATHLESS)
        )
        val revivable = UnitOnBoard(
            instanceId = "p_cithria",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        state = baseMordState(starLevel = 1, playerBoard = listOf(geist, fiend, revivable))
        state = CombatEngine.removeUnit(state, "p_geist", isEnemy = false, logs = logs)
        assertEquals(1, state.pendingPlayerShackledGeistReviveCopies)
        assertTrue(state.playerAlliesDiedThisRound.any { it.template.id == "card_ac_linh_xieng_xich" })

        // 3. Bóng Ma Cổ Ngữ (4 mana 3|3 SI): Play sacrifices an ally and immediately revives it, triggering Geist & Fiend
        val chroniclerHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_bong_ma_co_ngu"))
        state = state.copy(playerHand = listOf(chroniclerHand), playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        state = CombatEngine.playCardFromHand(state, chroniclerHand.instanceId, targetUnitId = "p_cithria")
        val revivedCithria = state.playerBoard.find { it.template.id == "card_cithria" }
        assertNotNull(revivedCithria)
        assertNotEquals("p_cithria", revivedCithria!!.instanceId)
        assertTrue("Revived ally should gain Challenger from Ác Quỷ Đâm Kiếm", revivedCithria.keywords.contains(Keyword.CHALLENGER))
        assertEquals(1, state.playerHand.count { it.template.id == "card_ac_linh_xieng_xich" && it.isCreated })
        assertEquals(0, state.pendingPlayerShackledGeistReviveCopies)

        // Playable with 0 allies (allowFewerTargets = true)
        val emptyBoardChronicler = RoundEngine.createHandInstance(CardCatalog.getCard("card_bong_ma_co_ngu"))
        val soloChroniclerState = CombatEngine.playCardFromHand(
            baseMordState(starLevel = 1).copy(playerHand = listOf(emptyBoardChronicler), playerMana = 10),
            emptyBoardChronicler.instanceId,
            targetUnitId = null
        )
        assertEquals(1, soloChroniclerState.playerBoard.size)

        // 4. Tiếng Gọi Màn Sương (3 mana Fast SI): Revives a dead ally from this round; resets on next round
        val mistCall = RoundEngine.createHandInstance(CardCatalog.getCard("card_tieng_goi_man_suong"))
        state = state.copy(
            playerBoard = listOf(fiend),
            playerHand = listOf(mistCall),
            playerAlliesDiedThisRound = listOf(legion),
            playerMana = 10,
            priorityHolder = PriorityHolder.PLAYER
        )
        state = CombatEngine.playCardFromHand(state, mistCall.instanceId)
        state = CombatEngine.resolveSpellStack(state)
        val revivedLegion = state.playerBoard.find { it.template.id == "card_quan_doan_boc_pha" }
        assertNotNull(revivedLegion)
        assertTrue(revivedLegion!!.keywords.contains(Keyword.CHALLENGER))
        val nextRoundState = CombatEngine.advanceToNextRound(state, logs)
        assertTrue(nextRoundState.playerAlliesDiedThisRound.isEmpty())

        // 5. Bữa Tiệc Ghê Tởm (2 mana Fast SI): Drains 1 from unit & summons Spiderling
        val vileFeast = RoundEngine.createHandInstance(CardCatalog.getCard("card_bua_tiec_ghe_tom"))
        val enemySpiderVictim = UnitOnBoard(
            instanceId = "e_vile",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        var vileState = baseMordState(starLevel = 1, enemyBoard = listOf(enemySpiderVictim)).copy(
            playerHand = listOf(vileFeast),
            playerMana = 10,
            playerNexusHp = 20,
            playerMaxHp = 30
        )
        vileState = CombatEngine.playCardFromHand(vileState, vileFeast.instanceId, targetUnitId = "e_vile")
        vileState = CombatEngine.resolveSpellStack(vileState)
        assertEquals(3, vileState.enemyBoard.first { it.instanceId == "e_vile" }.health)
        assertEquals(21, vileState.playerNexusHp)
        assertTrue(vileState.playerBoard.any { it.template.id == "card_spiderling" })

        // 6. Bàn Tay Chết Chóc (3 mana Fast SI): Sacrifices 1 ally to deal 5 damage to enemy
        val hateSpike = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_tay_chet_choc"))
        val fodderAlly = UnitOnBoard(
            instanceId = "p_fodder",
            template = CardCatalog.getCard("card_spiderling"),
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        val beefyEnemy = UnitOnBoard(
            instanceId = "e_tank",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 6,
            maxHealth = 6,
            keywords = emptySet()
        )
        var spikeState = baseMordState(
            starLevel = 1,
            playerBoard = listOf(fodderAlly),
            enemyBoard = listOf(beefyEnemy)
        ).copy(playerHand = listOf(hateSpike), playerMana = 10)
        spikeState = CombatEngine.playCardFromHand(spikeState, hateSpike.instanceId, targetUnitId = "p_fodder|e_tank")
        spikeState = CombatEngine.resolveSpellStack(spikeState)
        assertTrue(spikeState.playerBoard.isEmpty())
        assertEquals(1, spikeState.enemyBoard.first { it.instanceId == "e_tank" }.health)

        // 7. Chúa Tể Mallat (4 mana 5|2 Noxus Deathless) gains +1|+1 under Mordekaiser 3★
        val mallatCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_chua_te_mallat"))
        val (mallatState, mallatId) = SpellResolver.summonPlayerUnit(
            baseMordState(starLevel = 3),
            mallatCard,
            logs
        )
        assertNotNull(mallatId)
        val mallatUnit = mallatState.playerBoard.first { it.instanceId == mallatId }
        assertTrue(mallatUnit.hasDeathless)
        assertEquals(6, mallatUnit.effectivePower)
        assertEquals(3, mallatUnit.health)
    }

    @Test
    fun `mordekaiser transforms hand copies to champion spell at Lv1 Lv2 and Lv3 and shuffles copy to deck`() {
        val mordInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        val mordLv3OnBoard = UnitOnBoard(
            instanceId = "p_mord_lv3",
            template = CardCatalog.getCard("card_mordekaiser"),
            ownerIsPlayer = true,
            power = 7,
            health = 10,
            maxHealth = 10,
            keywords = setOf(Keyword.CHALLENGER),
            isLeveledUp = true,
            isLevel3 = true
        )
        val allyStriker = UnitOnBoard(
            instanceId = "p_ally",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val enemyTarget = UnitOnBoard(
            instanceId = "e_target",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        // 1. Lv3 Mordekaiser on board transforms hand copy into champion spell
        var state = baseMordState(
            starLevel = 6,
            playerBoard = listOf(mordLv3OnBoard, allyStriker),
            enemyBoard = listOf(enemyTarget)
        ).copy(
            playerHand = listOf(mordInHand),
            playerDrawPile = emptyList(),
            mordekaiserLv3Unlocked = true,
            leveledUpPlayerChampionIds = setOf("card_mordekaiser")
        )
        state = RoundEngine.syncChampionSpellsInHand(state)
        assertEquals(1, state.playerHand.size)
        val transformed = state.playerHand.first()
        assertEquals("card_mordekaiser_vuong_quoc_tu_vong", transformed.template.id)
        assertEquals("card_mordekaiser", transformed.transformedFromCard?.template?.id)

        // Casting the champion spell resolves strike & drain and shuffles 1 Mordekaiser into playerDrawPile
        state = CombatEngine.playCardFromHand(
            state = state,
            handCardId = transformed.instanceId,
            targetUnitId = "p_ally|e_target"
        )
        assertTrue(state.playerDrawPile.any { it.template.id == "card_mordekaiser" })
        assertTrue(state.enemyBoard.none { it.instanceId == "e_target" })
        assertEquals(29, state.enemyNexusHp)

        // 2. Lv1 Mordekaiser on board also transforms second copy, and removing Mordekaiser reverts it
        val mordLv1 = UnitOnBoard(
            instanceId = "p_mord_lv1",
            template = CardCatalog.getCard("card_mordekaiser"),
            ownerIsPlayer = true,
            power = 5,
            health = 8,
            maxHealth = 8,
            keywords = setOf(Keyword.CHALLENGER),
            isLeveledUp = false,
            isLevel3 = false
        )
        val secondCopy = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        val dummyEnemy = UnitOnBoard(
            instanceId = "e_dummy",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 1,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        var revertState = baseMordState(
            starLevel = 4,
            playerBoard = listOf(mordLv1),
            enemyBoard = listOf(dummyEnemy)
        ).copy(playerHand = listOf(secondCopy))
        revertState = RoundEngine.syncChampionSpellsInHand(revertState)
        assertEquals("card_mordekaiser_vuong_quoc_tu_vong", revertState.playerHand.first().template.id)

        // Casting 4★ spell discounts transformedFromCard (card_mordekaiser) by 1 so reverting keeps the discount
        val logs = mutableListOf<String>()
        val fourStarSpell = RoundEngine.createHandInstance(CardCatalog.getCard("card_vuong_quoc_tu_vong"))
        revertState = CombatEngine.playCardFromHand(
            state = revertState.copy(playerHand = revertState.playerHand + fourStarSpell, playerMana = 10),
            handCardId = fourStarSpell.instanceId,
            targetUnitId = "p_mord_lv1|e_dummy"
        )
        revertState = CombatEngine.removeUnit(revertState, "p_mord_lv1", isEnemy = false, logs = logs)
        val reverted = revertState.playerHand.first()
        assertEquals("card_mordekaiser", reverted.template.id)
        assertEquals(6, reverted.effectiveCost)
    }

    @Test
    fun `mordekaiser Lv1 counts 4-power as 1 and 6-power as 2 off-board including Ephemeral and requires Lv2 before souls`() {
        val fourPowAlly = UnitOnBoard(
            instanceId = "p_4pow",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val sixPowAlly = UnitOnBoard(
            instanceId = "p_6pow",
            template = CardCatalog.getCard("card_chua_te_mallat"),
            ownerIsPlayer = true,
            power = 6,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val ephemeralFivePow = UnitOnBoard(
            instanceId = "p_eph_5",
            template = CardCatalog.getCard("card_chua_te_mallat"),
            ownerIsPlayer = true,
            power = 5,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.EPHEMERAL)
        )
        val mordInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_mordekaiser"))
        val logs = mutableListOf<String>()

        // No Mordekaiser on board at all
        var state = baseMordState(
            starLevel = 6,
            playerBoard = listOf(fourPowAlly, sixPowAlly, ephemeralFivePow)
        ).copy(playerHand = listOf(mordInHand))

        // 4-power ally dies -> +1 (1/15), 0 souls because not Lv2 yet
        state = CombatEngine.removeUnit(state, "p_4pow", isEnemy = false, logs = logs)
        assertEquals(1, state.mordekaiserAllyDeathsProgress)
        assertEquals(0, state.mordekaiserSoulsCollected)

        // 6-power ally dies -> +2 (3/15), still 0 souls
        state = CombatEngine.removeUnit(state, "p_6pow", isEnemy = false, logs = logs)
        assertEquals(3, state.mordekaiserAllyDeathsProgress)
        assertEquals(0, state.mordekaiserSoulsCollected)

        // Ephemeral 5-power ally dies with countsAsSlay = false -> +2 (5/15), still 0 souls
        state = CombatEngine.removeUnit(state, "p_eph_5", isEnemy = false, logs = logs, countsAsSlay = false)
        assertEquals(5, state.mordekaiserAllyDeathsProgress)
        assertEquals(0, state.mordekaiserSoulsCollected)
        assertFalse(state.leveledUpPlayerChampionIds.contains("card_mordekaiser"))

        // 5 more 6-power ally deaths -> 15/15 -> Mordekaiser levels to Lv2 even while off-board!
        repeat(5) { idx ->
            val big = UnitOnBoard(
                instanceId = "p_off_$idx",
                template = CardCatalog.getCard("card_chua_te_mallat"),
                ownerIsPlayer = true,
                power = 6,
                health = 2,
                maxHealth = 2,
                keywords = emptySet()
            )
            state = state.copy(playerBoard = state.playerBoard + big)
            state = CombatEngine.removeUnit(state, big.instanceId, isEnemy = false, logs = logs, countsAsSlay = false)
        }
        assertEquals(15, state.mordekaiserAllyDeathsProgress)
        assertTrue(state.leveledUpPlayerChampionIds.contains("card_mordekaiser"))
        assertEquals(0, state.mordekaiserSoulsCollected)

        // Next death AFTER Lv2 starts counting souls (1/13), and summoning Mordekaiser enters as Lv2 (6|9)
        val afterLv2Enemy = UnitOnBoard(
            instanceId = "e_after_lv2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        state = state.copy(enemyBoard = listOf(afterLv2Enemy))
        state = CombatEngine.removeUnit(state, "e_after_lv2", isEnemy = true, logs = logs)
        assertEquals(1, state.mordekaiserSoulsCollected)

        val (summonedState, mordId) = SpellResolver.summonPlayerUnit(state, state.playerHand.first(), logs)
        assertNotNull(mordId)
        val summonedMord = summonedState.playerBoard.first { it.instanceId == mordId }
        assertTrue(summonedMord.isLeveledUp)
        assertFalse(summonedMord.isLevel3)
        assertEquals(6, summonedMord.effectivePower)
        assertEquals(9, summonedMord.health)
    }
}
