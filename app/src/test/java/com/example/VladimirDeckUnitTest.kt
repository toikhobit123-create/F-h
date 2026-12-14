package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatSimulator
import com.example.engine.CombatState
import com.example.engine.OracleEyeSimulator
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.Region
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VladimirDeckUnitTest {

    private fun vladState(
        starLevel: Int = 0,
        playerMana: Int = 10,
        playerMaxMana: Int = 10,
        playerSpellMana: Int = 3,
        playerNexusHp: Int = 30,
        playerMaxHp: Int = 30,
        enemyNexusHp: Int = 30,
        enemyMaxHp: Int = 30,
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        playerHasAttackToken: Boolean = true
    ): CombatState {
        return testBaseState(
            playerMana = playerMana,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            playerHasAttackToken = playerHasAttackToken
        ).copy(
            championId = "champ_vladimir",
            starLevel = starLevel,
            playerMaxMana = playerMaxMana,
            playerSpellMana = playerSpellMana,
            playerNexusHp = playerNexusHp,
            playerMaxHp = playerMaxHp,
            enemyNexusHp = enemyNexusHp,
            enemyMaxHp = enemyMaxHp
        )
    }

    @Test
    fun `vladimir catalog baseDeck 9 cards 18 copies portraits and no unrequested lv20 items`() {
        val champ = CardCatalog.getChampion("champ_vladimir")
        assertEquals("Vladimir", champ.name)
        assertEquals(Region.NOXUS, champ.region)
        assertEquals(9, champ.baseDeck.size)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertTrue(champ.baseDeck.all { it.copies == 2 })

        val expectedIds = listOf(
            "card_vladimir",
            "card_nhen_cung",
            "card_huyet_hau",
            "card_huyet_do",
            "card_no_mau_tra_mau",
            "card_huyet_giam",
            "card_ke_du_cuoc_vui",
            "card_quan_doan_thiet_giap",
            "card_huyet_minh"
        )
        assertEquals(expectedIds, champ.baseDeck.map { it.cardId })

        val lv19Deck = CardCatalog.applyLevelDeckItems("champ_vladimir", champ.baseDeck, 19)
        assertEquals(champ.baseDeck, lv19Deck)

        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_vladimir", champ.baseDeck, 20)
        assertEquals(listOf("item_ao_da_tan_dinh", "item_shadow_totem_rare"), lv20Deck.first { it.cardId == "card_huyet_do" }.attachedItemIds)
        assertEquals(listOf("item_da_hien_triet"), lv20Deck.first { it.cardId == "card_huyet_hau" }.attachedItemIds)
        assertEquals(listOf("item_giants_belt"), lv20Deck.first { it.cardId == "card_nhen_cung" }.attachedItemIds)
        assertEquals(listOf("item_giants_belt", "item_dai_truong"), lv20Deck.first { it.cardId == "card_quan_doan_thiet_giap" }.attachedItemIds)
        assertEquals(listOf("item_dao_dung_do"), lv20Deck.first { it.cardId == "card_huyet_giam" }.attachedItemIds)
        assertEquals(listOf("item_hearty_rations"), lv20Deck.first { it.cardId == "card_huyet_minh" }.attachedItemIds)
        assertEquals(listOf("item_co_hieu_giao_tranh"), lv20Deck.first { it.cardId == "card_ke_du_cuoc_vui" }.attachedItemIds)
        assertEquals(listOf("item_trieu_hoi_huyet_do"), lv20Deck.first { it.cardId == "card_no_mau_tra_mau" }.attachedItemIds)
        assertTrue(lv20Deck.first { it.cardId == "card_vladimir" }.attachedItemIds.isEmpty())

        assertEquals(3, champ.constellationNodes.size)
        val fullDeck = CardCatalog.applyLevelDeckItems(
            "champ_vladimir",
            champ.baseDeck,
            20,
            champ.constellationNodes.map { it.id }
        )
        assertEquals(
            listOf("item_trieu_hoi_huyet_do", "item_may_quet_oracle"),
            fullDeck.first { it.cardId == "card_no_mau_tra_mau" }.attachedItemIds
        )
        assertEquals(
            listOf("item_co_hieu_giao_tranh", "item_mana_potion_cost"),
            fullDeck.first { it.cardId == "card_ke_du_cuoc_vui" }.attachedItemIds
        )
        assertEquals(
            listOf("item_ao_da_tan_dinh", "item_shadow_totem_rare", "item_quyen_truong_huyet_tu"),
            fullDeck.first { it.cardId == "card_huyet_do" }.attachedItemIds
        )
        assertEquals(
            listOf("item_giants_belt", "item_dai_truong", "item_thu_thap_cai_ac"),
            fullDeck.first { it.cardId == "card_quan_doan_thiet_giap" }.attachedItemIds
        )

        val relatedSkillIds = listOf(
            "skill_vladimir_play",
            "skill_vladimir_attack",
            "skill_quan_doan_thiet_giap",
            "card_huyet_thuat",
            "card_thuong_vu_huyet_sac",
            "card_ho_mau",
            "card_thuy_trieu_mau",
            "card_vladimir_truyen_mau"
        )
        (expectedIds + relatedSkillIds).forEach { id ->
            val card = CardCatalog.findCardOrNull(id)
            assertNotNull("Expected card $id in CardCatalog", card)
            assertNotNull("Expected portrait for $id", cardPortraitRes(id))
            assertTrue("Expected full-frame art for $id", isFullFrameCardArt(id))
        }
        assertEquals(R.drawable.img_vlad_01nx052, cardPortraitRes("card_no_mau_tra_mau"))
        assertEquals(R.drawable.img_vlad_06nx039, cardPortraitRes("card_ke_du_cuoc_vui"))

        val vladCard = CardCatalog.getCard("card_vladimir")
        assertEquals(5, vladCard.cost)
        assertEquals(5, vladCard.basePower)
        assertEquals(5, vladCard.baseHealth)
        assertTrue(vladCard.keywords.contains(Keyword.FEARSOME))

        val lv1Res = championPortraitRes("card_vladimir", isLeveledUp = false)
        val lv2Res = championPortraitRes("card_vladimir", isLeveledUp = true)
        assertNotNull(lv1Res)
        assertNotNull(lv2Res)
        assertNotEquals(lv1Res, lv2Res)
    }

    @Test
    fun `vladimir play skill deals 1 to chosen allies and equal total damage to 1 enemy and plays cleanly without enemy`() {
        val ally1 = UnitOnBoard("a1", CardCatalog.getCard("card_huyet_do"), true, 2, 3, 3, emptySet())
        val ally2 = UnitOnBoard("a2", CardCatalog.getCard("card_huyet_giam"), true, 3, 3, 3, emptySet())
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val vladHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))

        val state = vladState(
            playerMana = 5,
            playerBoard = listOf(ally1, ally2),
            enemyBoard = listOf(enemy)
        ).copy(playerHand = listOf(vladHand))

        val afterPlay = CombatEngine.playCardFromHand(state, vladHand.instanceId, targetUnitId = "a1,a2|e1")
        assertTrue(afterPlay.playerBoard.any { it.template.id == "card_vladimir" })
        assertEquals(1, afterPlay.spellStack.size)
        assertEquals("skill_vladimir_play", afterPlay.spellStack.first().card.id)
        assertEquals(PriorityHolder.ENEMY, afterPlay.priorityHolder)

        val resolved = CombatEngine.resolveSpellStack(afterPlay)
        assertEquals(2, resolved.playerBoard.find { it.instanceId == "a1" }?.health)
        assertEquals(2, resolved.playerBoard.find { it.instanceId == "a2" }?.health)
        assertEquals(2, resolved.enemyBoard.find { it.instanceId == "e1" }?.health)
        // Ally1 (Huyết Đồ) survived 1 damage -> enemy Nexus took 1 damage
        assertEquals(29, resolved.enemyNexusHp)
        // Ally2 (Huyết Giám) survived 1 damage -> created 1 Crimson card in hand
        assertEquals(1, resolved.playerHand.size)

        // Playing Vladimir with no enemies on board summons him directly without queueing skill
        val vladNoEnemy = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
        val emptyEnemyState = vladState(playerMana = 5, playerBoard = listOf(ally1)).copy(playerHand = listOf(vladNoEnemy))
        val afterEmptyEnemyPlay = CombatEngine.playCardFromHand(emptyEnemyState, vladNoEnemy.instanceId, targetUnitId = null)
        assertTrue(afterEmptyEnemyPlay.playerBoard.any { it.template.id == "card_vladimir" })
        assertTrue(afterEmptyEnemyPlay.spellStack.isEmpty())

        // Playing Vladimir with no allies on board (or only a landmark) even when enemy exists -> summons directly without Play skill
        val vladNoAlly = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
        val landmark = UnitOnBoard("lm1", CardCatalog.getCard("card_bieu_tuong_bao_to"), true, 0, 1, 1, emptySet())
        val emptyAllyState = vladState(
            playerMana = 5,
            playerBoard = listOf(landmark),
            enemyBoard = listOf(enemy)
        ).copy(playerHand = listOf(vladNoAlly))
        val afterEmptyAllyPlay = CombatEngine.playCardFromHand(emptyAllyState, vladNoAlly.instanceId, targetUnitId = "|e1")
        assertTrue(afterEmptyAllyPlay.playerBoard.any { it.template.id == "card_vladimir" })
        assertTrue("Vladimir Play skill must NOT trigger without ally targets", afterEmptyAllyPlay.spellStack.isEmpty())
        assertEquals(PriorityHolder.ENEMY, afterEmptyAllyPlay.priorityHolder)
        assertEquals(4, afterEmptyAllyPlay.enemyBoard.first { it.instanceId == "e1" }.health)
    }

    @Test
    fun `vladimir levels up after 5 allies survive damage and Lv2 attack skill hits only right allies`() {
        val toughAllyLeft = UnitOnBoard("left1", CardCatalog.getCard("card_tough_poro"), false, 1, 1, 1, setOf(Keyword.TOUGH))
        val vladUnit = UnitOnBoard("vlad1", CardCatalog.getCard("card_vladimir"), false, 5, 5, 5, setOf(Keyword.FEARSOME))
        val rightAlly1 = UnitOnBoard("right1", CardCatalog.getCard("card_huyet_do"), true, 2, 3, 3, emptySet())
        val rightAlly2 = UnitOnBoard("right2", CardCatalog.getCard("card_huyet_minh"), true, 5, 5, 5, emptySet())

        val minhHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_minh"))
        val noMauHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        var s = vladState(
            playerBoard = listOf(toughAllyLeft, vladUnit, rightAlly1, rightAlly2),
            enemyNexusHp = 30,
            playerNexusHp = 25
        ).copy(playerHand = listOf(minhHand, noMauHand))
        // Huyết Minh damages all 4 other allies: toughAllyLeft (Tough -> 0 dmg, does not count) + vlad1 + right1 + right2 = 3 survive damage!
        s = CombatEngine.playCardFromHand(s, minhHand.instanceId)
        assertEquals(3, s.playerAlliesSurvivedDamageCount)
        assertFalse(s.leveledUpPlayerChampionIds.contains("card_vladimir"))

        // 4th survive via Nợ Máu Trả Máu on rightAlly2 (4 -> 3) -> still 4 (< 5)
        s = CombatEngine.playCardFromHand(
            s.copy(priorityHolder = PriorityHolder.PLAYER),
            noMauHand.instanceId,
            targetUnitId = "right2"
        )
        assertEquals(4, s.playerAlliesSurvivedDamageCount)
        assertFalse(s.leveledUpPlayerChampionIds.contains("card_vladimir"))

        // 5th survive via Nợ Máu Trả Máu on rightAlly2 (3 -> 2) -> reaches 5 -> Vladimir levels up!
        val noMauHand2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        s = s.copy(playerHand = s.playerHand + noMauHand2, priorityHolder = PriorityHolder.PLAYER)
        s = CombatEngine.playCardFromHand(s, noMauHand2.instanceId, targetUnitId = "right2")

        assertTrue(s.playerAlliesSurvivedDamageCount >= 5)
        assertTrue(s.leveledUpPlayerChampionIds.contains("card_vladimir"))
        val lv2Vlad = s.playerBoard.first { it.instanceId == "vlad1" }
        assertTrue(lv2Vlad.isLeveledUp)
        assertEquals(6, lv2Vlad.power)
        assertEquals(6, lv2Vlad.maxHealth)
        assertTrue(lv2Vlad.keywords.contains(Keyword.REGENERATION))

        // Enter attack phase and declare attackers: left1, vlad1, right1, right2
        s = CombatEngine.enterAttackDeclaration(s).copy(
            attackingUnitIds = listOf("left1", "vlad1", "right1", "right2")
        )
        val committed = CombatEngine.commitPlayerAttack(s)
        assertEquals(1, committed.spellStack.size)
        assertEquals("skill_vladimir_attack", committed.spellStack.first().card.id)
        assertEquals("right1,right2", committed.spellStack.first().targetUnitId)

        val afterSkill = CombatEngine.resolveSpellStack(committed)
        // Left ally untouched
        assertEquals(1, afterSkill.playerBoard.find { it.instanceId == "left1" }?.health)
        // Right allies each took 1 damage (Huyết Đồ: 3 -> 2 from Huyết Minh -> 1 from Attack Skill; Huyết Minh: 5 -> 4 -> 3 -> 2 -> 1)
        assertEquals(1, afterSkill.playerBoard.find { it.instanceId == "right1" }?.health)
        assertEquals(1, afterSkill.playerBoard.find { it.instanceId == "right2" }?.health)
        // Enemy Nexus took: 1 (Huyết Đồ survive from Huyết Minh)
        // + 2 (Lv2 Vladimir drains 1 per right ally) + 1 (Huyết Đồ survive from Attack Skill) = 4 total (30 -> 26)
        assertEquals(26, afterSkill.enemyNexusHp)
        // Player Nexus healed +2 from Lv2 Vladimir Attack Skill (25 -> 27)
        assertEquals(27, afterSkill.playerNexusHp)
    }

    @Test
    fun `nhen cung huyet hau huyet do huyet minh and huyet giam work as specified`() {
        // Nhện Cưng is a 1-cost 2|1 Fearsome Spider
        val spiderCard = CardCatalog.getCard("card_nhen_cung")
        assertEquals(1, spiderCard.cost)
        assertEquals(2, spiderCard.basePower)
        assertEquals(1, spiderCard.baseHealth)
        assertEquals("SPIDER", spiderCard.subtype)
        assertTrue(spiderCard.keywords.contains(Keyword.FEARSOME))

        val skittererHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_frenzied_skitterer"))
        val spiderBoard = UnitOnBoard("sp1", spiderCard, false, 2, 1, 1, setOf(Keyword.FEARSOME))
        val spiderBuffState = vladState(playerBoard = listOf(spiderBoard)).copy(playerHand = listOf(skittererHand))
        val afterSkitterer = CombatEngine.playCardFromHand(spiderBuffState, skittererHand.instanceId)
        assertEquals(3, afterSkitterer.playerBoard.find { it.instanceId == "sp1" }?.power)

        // Huyết Hậu: Play deals 1 to 1 ally, gives +1|+0 & Overwhelm
        val bear = UnitOnBoard("bear1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val huyetHauHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_hau"))
        val hauState = vladState(playerBoard = listOf(bear)).copy(playerHand = listOf(huyetHauHand))
        val afterHau = CombatEngine.playCardFromHand(hauState, huyetHauHand.instanceId, targetUnitId = "bear1")
        val bearAfterHau = afterHau.playerBoard.first { it.instanceId == "bear1" }
        assertEquals(5, bearAfterHau.power)
        assertEquals(3, bearAfterHau.health)
        assertTrue(bearAfterHau.keywords.contains(Keyword.OVERWHELM))

        // Huyết Minh: on summon deals 1 to all other allies (including Huyết Đồ & Huyết Giám), not self
        val huyetDo = UnitOnBoard("hd1", CardCatalog.getCard("card_huyet_do"), false, 2, 3, 3, emptySet())
        val huyetGiam = UnitOnBoard("hg1", CardCatalog.getCard("card_huyet_giam"), false, 3, 3, 3, emptySet())
        val huyetMinhHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_minh"))
        val minhState = vladState(
            playerBoard = listOf(huyetDo, huyetGiam),
            enemyNexusHp = 30
        ).copy(playerHand = listOf(huyetMinhHand))

        val afterMinh = CombatEngine.playCardFromHand(minhState, huyetMinhHand.instanceId)
        val summonedMinh = afterMinh.playerBoard.first { it.template.id == "card_huyet_minh" }
        assertEquals(5, summonedMinh.health)
        assertEquals(2, afterMinh.playerBoard.first { it.instanceId == "hd1" }.health)
        assertEquals(2, afterMinh.playerBoard.first { it.instanceId == "hg1" }.health)
        assertEquals(29, afterMinh.enemyNexusHp)
        assertEquals(1, afterMinh.playerHand.size)
        val createdCrimsonId = afterMinh.playerHand.single().template.id
        assertTrue(createdCrimsonId in setOf("card_huyet_hau", "card_huyet_do", "card_huyet_minh", "card_huyet_giam"))
    }

    @Test
    fun `no mau tra mau targets followers only and creates copy only if follower survives`() {
        val champ = UnitOnBoard("c1", CardCatalog.getCard("card_vladimir"), false, 5, 5, 5, setOf(Keyword.FEARSOME))
        val healthyFollower = UnitOnBoard("f1", CardCatalog.getCard("card_huyet_giam"), false, 3, 3, 3, emptySet())
        val fragileFollower = UnitOnBoard("f2", CardCatalog.getCard("card_nhen_cung"), false, 2, 1, 1, setOf(Keyword.FEARSOME))
        val spell1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        val spell2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        assertEquals(SpellSpeed.BURST, spell1.template.spellSpeed)

        val state = vladState(playerBoard = listOf(champ, healthyFollower, fragileFollower))
            .copy(playerHand = listOf(spell1, spell2))

        val (_, validAllies) = CombatEngine.getValidSpellTargetIds(state, spell1.template)
        assertFalse("Champion must not be targetable by Nợ Máu Trả Máu", validAllies.contains("c1"))
        assertTrue(validAllies.contains("f1"))
        assertTrue(validAllies.contains("f2"))

        // Survivor -> copy created in hand
        val afterSurvive = CombatEngine.playCardFromHand(state, spell1.instanceId, targetUnitId = "f1")
        assertEquals(2, afterSurvive.playerBoard.first { it.instanceId == "f1" }.health)
        assertTrue(afterSurvive.playerHand.any { it.template.id == "card_huyet_giam" && it.isCreated })

        // Killed -> NO copy created
        val handCountBeforeKill = afterSurvive.playerHand.size
        val afterKill = CombatEngine.playCardFromHand(afterSurvive, spell2.instanceId, targetUnitId = "f2")
        assertFalse(afterKill.playerBoard.any { it.instanceId == "f2" })
        assertEquals(handCountBeforeKill - 1, afterKill.playerHand.size)
    }

    @Test
    fun `ke du cuoc vui deals 2 to 1 ally and buffs other allies +2 +0 this round only`() {
        val targetAlly = UnitOnBoard("a1", CardCatalog.getCard("card_huyet_do"), false, 2, 3, 3, emptySet())
        val otherAlly = UnitOnBoard("a2", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val spell = RoundEngine.createHandInstance(CardCatalog.getCard("card_ke_du_cuoc_vui"))
        assertEquals(SpellSpeed.FOCUS, spell.template.spellSpeed)

        val state = vladState(playerBoard = listOf(targetAlly, otherAlly)).copy(playerHand = listOf(spell))
        val afterSpell = CombatEngine.playCardFromHand(state, spell.instanceId, targetUnitId = "a1")

        val a1After = afterSpell.playerBoard.first { it.instanceId == "a1" }
        val a2After = afterSpell.playerBoard.first { it.instanceId == "a2" }
        assertEquals(1, a1After.health)
        assertEquals(2, a1After.power)
        assertEquals(6, a2After.power)

        val nextRound = RoundEngine.advanceToNextRound(afterSpell, mutableListOf())
        assertEquals(4, nextRound.playerBoard.first { it.instanceId == "a2" }.power)
    }

    @Test
    fun `quan doan thiet giap deals 3 to 1 ally and 3 to 1 enemy via skill and summons cleanly if targets missing`() {
        val bear = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 4, 4, emptySet())
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val unitHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_quan_doan_thiet_giap"))

        val state = vladState(playerBoard = listOf(bear), enemyBoard = listOf(enemy))
            .copy(playerHand = listOf(unitHand))

        val afterPlay = CombatEngine.playCardFromHand(state, unitHand.instanceId, targetUnitId = "a1|e1")
        assertTrue(afterPlay.playerBoard.any { it.template.id == "card_quan_doan_thiet_giap" })
        assertEquals(1, afterPlay.spellStack.size)
        assertEquals("skill_quan_doan_thiet_giap", afterPlay.spellStack.first().card.id)

        val resolved = CombatEngine.resolveSpellStack(afterPlay)
        assertEquals(1, resolved.playerBoard.first { it.instanceId == "a1" }.health)
        assertEquals(1, resolved.enemyBoard.first { it.instanceId == "e1" }.health)

        // Empty enemy board -> still summons 5|1 without queueing skill
        val unitHand2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_quan_doan_thiet_giap"))
        val emptyEnemyState = vladState(playerBoard = listOf(bear)).copy(playerHand = listOf(unitHand2))
        val afterEmptyPlay = CombatEngine.playCardFromHand(emptyEnemyState, unitHand2.instanceId, targetUnitId = null)
        assertTrue(afterEmptyPlay.playerBoard.any { it.template.id == "card_quan_doan_thiet_giap" })
        assertTrue(afterEmptyPlay.spellStack.isEmpty())
    }

    @Test
    fun `huyet thuat thuong vu huyet sac deals 10 to player nexus draws 1 card with -4 cost this round only`() {
        val huyetThuat = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val topDeckCard = CardCatalog.getCard("card_huyet_minh") // base cost 4
        val state = vladState(
            starLevel = 2,
            playerMana = 5,
            playerNexusHp = 25,
            playerMaxHp = 30
        ).copy(
            playerHand = listOf(huyetThuat),
            playerDrawPile = listOf(
                RoundEngine.createHandInstance(topDeckCard),
                RoundEngine.createHandInstance(CardCatalog.getCard("card_nhen_cung"))
            )
        )

        val queued = CombatEngine.playCardFromHand(state, huyetThuat.instanceId, targetUnitId = "card_thuong_vu_huyet_sac")
        assertEquals(1, queued.spellStack.size)
        assertEquals("card_thuong_vu_huyet_sac", queued.spellStack.first().card.id)
        assertEquals(SpellSpeed.FAST, queued.spellStack.first().card.spellSpeed)

        val resolved = CombatEngine.resolveSpellStack(queued)
        assertEquals(15, resolved.playerNexusHp)
        val drawnInHand = resolved.playerHand.firstOrNull { it.template.id == "card_huyet_minh" }
        assertNotNull(drawnInHand)
        assertEquals(0, resolved.effectivePlayCost(drawnInHand!!))
        assertEquals(4, drawnInHand.roundTempCostReduction)

        // Next round resets temporary -4 cost discount back to 4
        val nextRound = RoundEngine.advanceToNextRound(resolved, mutableListOf())
        val nextRoundCopy = nextRound.playerHand.first { it.template.id == "card_huyet_minh" }
        assertEquals(0, nextRoundCopy.roundTempCostReduction)
        assertEquals(4, nextRound.effectivePlayCost(nextRoundCopy))
    }

    @Test
    fun `huyet thuat ho mau deals 5 to nexus gives temporary spellshield and removes ally from combat`() {
        val ally = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val huyetThuat = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val state = vladState(
            starLevel = 2,
            playerNexusHp = 25,
            playerBoard = listOf(ally)
        ).copy(
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("a1"),
            playerHand = listOf(huyetThuat)
        )

        val queued = CombatEngine.playCardFromHand(state, huyetThuat.instanceId, targetUnitId = "card_ho_mau|a1")
        assertEquals(1, queued.spellStack.size)
        assertEquals("card_ho_mau", queued.spellStack.first().card.id)

        val resolved = CombatEngine.resolveSpellStack(queued)
        assertEquals(20, resolved.playerNexusHp)
        assertFalse("Ally should be removed from attackingUnitIds", resolved.attackingUnitIds.contains("a1"))
        val buffedAlly = resolved.playerBoard.first { it.instanceId == "a1" }
        assertTrue(buffedAlly.hasSpellShield)
        assertTrue(buffedAlly.keywords.contains(Keyword.SPELLSHIELD))

        // Temporary SpellShield expires at round end
        val nextRound = RoundEngine.advanceToNextRound(resolved, mutableListOf())
        val allyNextRound = nextRound.playerBoard.first { it.instanceId == "a1" }
        assertFalse(allyNextRound.hasSpellShield)
        assertFalse(allyNextRound.keywords.contains(Keyword.SPELLSHIELD))
    }

    @Test
    fun `huyet thuat thuy trieu mau damages selected allies and scales damage to any target and own nexus`() {
        val ally1 = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 5, 5, emptySet())
        val ally2 = UnitOnBoard("a2", CardCatalog.getCard("card_huyet_do"), true, 2, 5, 5, emptySet())
        val ally3 = UnitOnBoard("a3", CardCatalog.getCard("card_ruthless_boar"), true, 3, 5, 5, emptySet())
        val ally4 = UnitOnBoard("a4", CardCatalog.getCard("card_vladimir"), true, 5, 5, 5, emptySet())
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_avarosan_hearthguard"), false, 5, 10, 10, emptySet())
        val huyetThuat1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val huyetThuat2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))

        // 1. With Luden's Tempest (+1 spell/skill damage) and 4 selected allies:
        // perAllyDmg = 2 -> deals 2 to each of the 4 allies, and 4 * 2 = 8 to Enemy Nexus AND 8 to Player Nexus!
        val ludenState = vladState(
            starLevel = 2,
            playerNexusHp = 25,
            enemyNexusHp = 30,
            playerBoard = listOf(ally1, ally2, ally3, ally4),
            enemyBoard = listOf(enemy)
        ).copy(
            equippedRelics = listOf(CardCatalog.getRelic("R0017")),
            playerHand = listOf(huyetThuat1)
        )

        val queuedLuden = CombatEngine.playCardFromHand(
            ludenState,
            huyetThuat1.instanceId,
            targetUnitId = "card_thuy_trieu_mau|a1,a2,a3,a4|ENEMY_NEXUS"
        )
        assertEquals(1, queuedLuden.spellStack.size)
        assertEquals("card_thuy_trieu_mau", queuedLuden.spellStack.first().card.id)

        val oracleLuden = OracleEyeSimulator.simulate(queuedLuden)
        assertNotNull(oracleLuden)
        assertEquals(3, oracleLuden!!.playerUnitOutcomes["a1"]?.projectedHealth)
        assertEquals(3, oracleLuden.playerUnitOutcomes["a4"]?.projectedHealth)

        val resolvedLuden = CombatEngine.resolveSpellStack(queuedLuden)
        listOf("a1", "a2", "a3", "a4").forEach { id ->
            assertEquals(3, resolvedLuden.playerBoard.first { it.instanceId == id }.health)
        }
        assertEquals(21, resolvedLuden.enemyNexusHp) // 30 - 8 (Thủy Triều Máu) - 1 (Huyết Đồ sống sót) = 21
        assertEquals(17, resolvedLuden.playerNexusHp) // 25 - 8 = 17

        // 2. Without spell bonus, selecting 2 allies deals 1 dmg to each selected ally, 2 to enemy unit e1, and 2 to Player Nexus
        val plainState = vladState(
            starLevel = 2,
            playerNexusHp = 20,
            enemyNexusHp = 30,
            playerBoard = listOf(ally1, ally2),
            enemyBoard = listOf(enemy)
        ).copy(playerHand = listOf(huyetThuat2))

        val resolvedUnitHit = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(
                plainState,
                huyetThuat2.instanceId,
                targetUnitId = "card_thuy_trieu_mau|a1,a2|e1"
            )
        )
        assertEquals(4, resolvedUnitHit.playerBoard.first { it.instanceId == "a1" }.health)
        assertEquals(4, resolvedUnitHit.playerBoard.first { it.instanceId == "a2" }.health)
        assertEquals(8, resolvedUnitHit.enemyBoard.first { it.instanceId == "e1" }.health)
        assertEquals(18, resolvedUnitHit.playerNexusHp)
    }

    @Test
    fun `vladimir play skill scales both ally and enemy damage with power and relics`() {
        val ally1 = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 10, 10, emptySet())
        val ally2 = UnitOnBoard("a2", CardCatalog.getCard("card_badgerbear"), true, 4, 10, 10, emptySet())
        val enemyTarget = UnitOnBoard("e1", CardCatalog.getCard("card_avarosan_hearthguard"), false, 5, 20, 20, emptySet())
        val stunnedEnemy = UnitOnBoard("e2", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet(), isStunned = true)
        val vladHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))

        // Powers: pow_spell_fury (+1) + P0326 (+2) = +3
        // Relics: 3x R0017 Luden's Tempest (+3)
        // Total bonus = +6 -> per ally damage = 1 + 6 = 7 (10 -> 3 HP each), enemy damage = 2 * 7 = 14 (20 -> 6 HP)
        val state = vladState(
            playerMana = 5,
            playerBoard = listOf(ally1, ally2),
            enemyBoard = listOf(enemyTarget, stunnedEnemy)
        ).copy(
            playerHand = listOf(vladHand),
            activePowers = listOf(
                CardCatalog.getPower("pow_spell_fury"),
                CardCatalog.getPower("P0326")
            ),
            equippedRelics = listOf(
                CardCatalog.getRelic("R0017"),
                CardCatalog.getRelic("R0017"),
                CardCatalog.getRelic("R0017")
            )
        )

        val queued = CombatEngine.playCardFromHand(state, vladHand.instanceId, targetUnitId = "a1,a2|e1")
        assertEquals(1, queued.spellStack.size)
        assertEquals(SpellSpeed.SKILL, queued.spellStack.first().card.spellSpeed)

        val oracle = OracleEyeSimulator.simulate(queued)
        assertNotNull(oracle)
        assertEquals(3, oracle!!.playerUnitOutcomes["a1"]?.projectedHealth)
        assertEquals(3, oracle.playerUnitOutcomes["a2"]?.projectedHealth)
        assertEquals(6, oracle.enemyUnitOutcomes["e1"]?.projectedHealth)

        val resolved = CombatEngine.resolveSpellStack(queued)
        assertEquals(3, resolved.playerBoard.first { it.instanceId == "a1" }.health)
        assertEquals(3, resolved.playerBoard.first { it.instanceId == "a2" }.health)
        assertEquals(6, resolved.enemyBoard.first { it.instanceId == "e1" }.health)
    }

    @Test
    fun `vladimir Lv2 attack skill scales both ally damage and enemy nexus drain with power and relics`() {
        val vladLv2 = UnitOnBoard(
            instanceId = "vlad1",
            template = CardCatalog.getCard("card_vladimir"),
            ownerIsPlayer = true,
            power = 6,
            health = 6,
            maxHealth = 6,
            keywords = setOf(Keyword.FEARSOME, Keyword.REGENERATION),
            isLeveledUp = true
        )
        val rightAlly1 = UnitOnBoard("r1", CardCatalog.getCard("card_badgerbear"), true, 4, 6, 6, emptySet())
        val rightAlly2 = UnitOnBoard("r2", CardCatalog.getCard("card_badgerbear"), true, 4, 6, 6, emptySet())
        val stunnedEnemy = UnitOnBoard("e1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet(), isStunned = true)

        // Powers: pow_spell_fury (+1)
        // Relics: 3x R0017 Luden's Tempest (+3)
        // Total bonus = +4 -> per right ally damage & drain = 1 + 4 = 5 (2 right allies -> 5 dmg each, 10 enemy Nexus damage & 10 player Nexus heal)
        val state = vladState(
            playerNexusHp = 15,
            playerMaxHp = 30,
            enemyNexusHp = 30,
            playerBoard = listOf(vladLv2, rightAlly1, rightAlly2),
            enemyBoard = listOf(stunnedEnemy)
        ).copy(
            activePowers = listOf(CardCatalog.getPower("pow_spell_fury")),
            equippedRelics = listOf(
                CardCatalog.getRelic("R0017"),
                CardCatalog.getRelic("R0017"),
                CardCatalog.getRelic("R0017")
            )
        )

        val attackPrep = CombatEngine.enterAttackDeclaration(state).copy(
            attackingUnitIds = listOf("vlad1", "r1", "r2")
        )
        val committed = CombatEngine.commitPlayerAttack(attackPrep)
        assertEquals(1, committed.spellStack.size)
        assertEquals("skill_vladimir_attack", committed.spellStack.first().card.id)
        assertEquals(SpellSpeed.SKILL, committed.spellStack.first().card.spellSpeed)

        // Simulator includes boosted VLADIMIR_ATTACK_SKILL Nexus damage (attackers 6+4+4 = 14 + skill 10 = 24)
        val incoming = CombatSimulator.estimateIncomingNexusDamage(
            attackers = committed.playerBoard,
            blockPairings = emptyMap(),
            defenderBoard = committed.enemyBoard,
            pendingStack = committed.spellStack,
            attackerIsPlayer = true,
            state = committed
        )
        assertEquals(24, incoming)

        val oracle = OracleEyeSimulator.simulate(committed)
        assertNotNull(oracle)
        assertEquals(1, oracle!!.playerUnitOutcomes["r1"]?.projectedHealth)
        assertEquals(1, oracle.playerUnitOutcomes["r2"]?.projectedHealth)
        assertEquals(25, oracle.projectedPlayerNexusHp)
        assertEquals(6, oracle.projectedEnemyNexusHp)

        val afterSkill = CombatEngine.resolveSpellStack(committed)
        // Right allies take scaled 5 damage each (6 -> 1 HP)
        assertEquals(1, afterSkill.playerBoard.first { it.instanceId == "r1" }.health)
        assertEquals(1, afterSkill.playerBoard.first { it.instanceId == "r2" }.health)
        // Enemy Nexus took 5 per right ally = 10 total (30 -> 20)
        assertEquals(20, afterSkill.enemyNexusHp)
        // Player Nexus healed 10 total (15 -> 25)
        assertEquals(25, afterSkill.playerNexusHp)
    }

    @Test
    fun `dinner invitation grants +0 +2 and on Champion Play summons random Crimson follower and creates Huyet Thuat`() {
        val relic = CardCatalog.getRelic("R0190")
        assertEquals("Dinner Invitation", relic.name)
        assertEquals(com.example.model.Rarity.EPIC, relic.rarity)
        assertEquals(0, relic.bonusPower)
        assertEquals(2, relic.bonusHealth)

        val crimsonIds = setOf("card_huyet_hau", "card_huyet_do", "card_huyet_minh", "card_huyet_giam")
        val seenSummonedCrimson = mutableSetOf<String>()

        // Run multiple deterministic RNG seeds to verify random Crimson follower selection, +0|+2 HP on Vlad, and Huyết Thuật creation
        for (seed in 1..25) {
            val vladHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
            val state = vladState(playerMana = 5).copy(
                equippedRelics = listOf(relic),
                playerHand = listOf(vladHand),
                rngSeed = seed.toLong(),
                rngCounter = 0
            )
            val afterPlay = CombatEngine.playCardFromHand(state, vladHand.instanceId)

            val vladOnBoard = afterPlay.playerBoard.firstOrNull { it.template.id == "card_vladimir" }
            assertNotNull(vladOnBoard)
            assertEquals(5, vladOnBoard!!.power)
            // +0|+2 from Dinner Invitation (base 5 HP -> 7 maxHealth; health 6 if Huyết Minh dealt 1 to allies, else 7)
            assertEquals(7, vladOnBoard.maxHealth)

            val summonedFollower = afterPlay.playerBoard.firstOrNull { it.template.id != "card_vladimir" }
            assertNotNull("Expected a random Crimson follower summoned on seed $seed", summonedFollower)
            assertTrue(summonedFollower!!.template.id in crimsonIds)
            assertTrue(summonedFollower.ownerIsPlayer)
            seenSummonedCrimson.add(summonedFollower.template.id)

            val createdHuyetThuat = afterPlay.playerHand.firstOrNull { it.template.id == "card_huyet_thuat" }
            assertNotNull("Expected Huyết Thuật created in hand", createdHuyetThuat)
            assertTrue(createdHuyetThuat!!.isCreated)
        }
        assertTrue("Expected multiple Crimson followers from random pool, got $seenSummonedCrimson", seenSummonedCrimson.size >= 2)

        // Playing a non-champion follower must NOT trigger Dinner Invitation
        val nonChampHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_do"))
        val nonChampState = vladState(playerMana = 5).copy(
            equippedRelics = listOf(relic),
            playerHand = listOf(nonChampHand)
        )
        val afterFollowerPlay = CombatEngine.playCardFromHand(nonChampState, nonChampHand.instanceId)
        assertEquals(1, afterFollowerPlay.playerBoard.size)
        assertTrue(afterFollowerPlay.playerHand.none { it.template.id == "card_huyet_thuat" })

        // Edge case: 5 allies already on board -> playing Champion fills 6th slot, no overflow summon; still creates Huyết Thuật
        val fiveAllies = (1..5).map { i ->
            UnitOnBoard("a$i", CardCatalog.getCard("card_nhen_cung"), true, 2, 1, 1, setOf(Keyword.FEARSOME))
        }
        val vladFullBoard = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
        val fullBoardState = vladState(playerMana = 5, playerBoard = fiveAllies).copy(
            equippedRelics = listOf(relic),
            playerHand = listOf(vladFullBoard)
        )
        val afterFullBoardPlay = CombatEngine.playCardFromHand(fullBoardState, vladFullBoard.instanceId)
        assertEquals(6, afterFullBoardPlay.playerBoard.size)
        assertEquals(1, afterFullBoardPlay.playerHand.count { it.template.id == "card_huyet_thuat" })
    }

    @Test
    fun `ho mau returns confirmed attacker and defending blocker to bench during combat block phase`() {
        // 1. Player attacked and enemy confirmed block (blockCommitted = true, priorityHolder = PLAYER):
        // Casting Hồ Máu on attacking ally a1 returns a1 to bench (removed from attackingUnitIds & blockPairings)
        val attacker = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 4, 4, emptySet())
        val enemyBlocker = UnitOnBoard("e1", CardCatalog.getCard("card_avarosan_hearthguard"), false, 5, 5, 5, emptySet())
        val hoMauAttacker = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val attackBlockState = vladState(
            starLevel = 2,
            playerNexusHp = 25,
            playerBoard = listOf(attacker),
            enemyBoard = listOf(enemyBlocker)
        ).copy(
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("a1"),
            blockPairings = mapOf("a1" to "e1"),
            confirmedBlockedAttackerIds = setOf("a1"),
            playerHand = listOf(hoMauAttacker)
        )

        val queuedAtk = CombatEngine.playCardFromHand(attackBlockState, hoMauAttacker.instanceId, targetUnitId = "card_ho_mau|a1")
        assertEquals(1, queuedAtk.spellStack.size)
        val resolvedAtk = CombatEngine.resolveSpellStack(queuedAtk)
        assertFalse(resolvedAtk.attackingUnitIds.contains("a1"))
        assertTrue(resolvedAtk.blockPairings.isEmpty())
        val returnedAttacker = resolvedAtk.playerBoard.first { it.instanceId == "a1" }
        assertTrue(returnedAttacker.hasSpellShield)
        assertEquals(4, returnedAttacker.health)

        // 2. Enemy is attacking and player assigned defender p_blk (even if locked by Challenger or uncommitted):
        // Casting Hồ Máu on p_blk returns p_blk to bench with SpellShield and keeps Ghost Block when committed!
        val enemyAtk = UnitOnBoard("ea1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, setOf(Keyword.CHALLENGER))
        val defender = UnitOnBoard("p_blk", CardCatalog.getCard("card_huyet_do"), true, 2, 3, 3, emptySet())
        val hoMauDefender = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val defendState = vladState(
            starLevel = 2,
            playerNexusHp = 25,
            playerBoard = listOf(defender),
            enemyBoard = listOf(enemyAtk)
        ).copy(
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = false,
            blockCommitted = false,
            attackingUnitIds = listOf("ea1"),
            blockPairings = mapOf("ea1" to "p_blk"),
            confirmedBlockedAttackerIds = setOf("ea1"),
            lockedBlockAttackerIds = setOf("ea1"),
            playerHand = listOf(hoMauDefender)
        )

        val queuedDef = CombatEngine.playCardFromHand(defendState, hoMauDefender.instanceId, targetUnitId = "card_ho_mau|p_blk")
        val resolvedDef = CombatEngine.resolveSpellStack(queuedDef)
        assertFalse(resolvedDef.blockPairings.containsValue("p_blk"))
        assertFalse(resolvedDef.lockedBlockAttackerIds.contains("ea1"))
        assertTrue(resolvedDef.confirmedBlockedAttackerIds.contains("ea1"))
        assertTrue(resolvedDef.playerBoard.first { it.instanceId == "p_blk" }.hasSpellShield)

        // Finishing combat with Ghost Block leaves player Nexus unharmed (25 -> 20 from Hồ Máu only)
        val afterCombat = CombatResolutionEngine.finishEnemyAttackCombat(resolvedDef)
        assertEquals(20, afterCombat.playerNexusHp)
        assertEquals(3, afterCombat.playerBoard.first { it.instanceId == "p_blk" }.health)
    }

    @Test
    fun `vladimir self nexus damage spells execute normally at 1 HP without dropping below 1 HP`() {
        val ally1 = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 5, 5, emptySet())
        val ally2 = UnitOnBoard("a2", CardCatalog.getCard("card_huyet_do"), true, 2, 5, 5, emptySet())
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_avarosan_hearthguard"), false, 5, 10, 10, emptySet())
        val cast1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val cast2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val cast3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_thuat"))
        val topCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_minh"))

        // Even at Star Level 2 (before 4★), at 1 HP Vladimir's self-Nexus spells stay at 1 HP and execute normally
        val stateAtOneHp = vladState(
            starLevel = 2,
            playerMana = 5,
            playerNexusHp = 1,
            playerMaxHp = 30,
            enemyNexusHp = 25,
            playerBoard = listOf(ally1, ally2),
            enemyBoard = listOf(enemy)
        ).copy(
            playerHand = listOf(cast1, cast2, cast3),
            playerDrawPile = listOf(topCard)
        )

        // 1. Thương Vụ Huyết Sắc: deals 10 self-Nexus dmg -> stays 1 HP, still draws & applies -4 cost
        val afterThuongVu = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(stateAtOneHp, cast1.instanceId, targetUnitId = "card_thuong_vu_huyet_sac")
        )
        assertEquals(1, afterThuongVu.playerNexusHp)
        assertEquals(null, afterThuongVu.playerWon)
        val drawn = afterThuongVu.playerHand.firstOrNull { it.template.id == "card_huyet_minh" }
        assertNotNull(drawn)
        assertEquals(0, afterThuongVu.effectivePlayCost(drawn!!))

        // 2. Thủy Triều Máu: deals 1 to each ally, 2 to Enemy Nexus, and 2 to own Nexus -> stays 1 HP!
        val afterThuyTrieu = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(
                afterThuongVu.copy(priorityHolder = PriorityHolder.PLAYER),
                cast2.instanceId,
                targetUnitId = "card_thuy_trieu_mau|a1,a2|ENEMY_NEXUS"
            )
        )
        assertEquals(1, afterThuyTrieu.playerNexusHp)
        assertEquals(null, afterThuyTrieu.playerWon)
        assertEquals(22, afterThuyTrieu.enemyNexusHp) // 25 - 2 (Thủy Triều Máu) - 1 (Huyết Đồ sống sót) = 22
        assertEquals(4, afterThuyTrieu.playerBoard.first { it.instanceId == "a1" }.health)
        assertEquals(4, afterThuyTrieu.playerBoard.first { it.instanceId == "a2" }.health)

        // 3. Hồ Máu in combat: deals 5 to own Nexus -> stays 1 HP, still grants SpellShield and returns attacker to bench!
        val combatAtOne = afterThuyTrieu.copy(
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            blockCommitted = true,
            attackingUnitIds = listOf("a1")
        )
        val afterHoMau = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(combatAtOne, cast3.instanceId, targetUnitId = "card_ho_mau|a1")
        )
        assertEquals(1, afterHoMau.playerNexusHp)
        assertEquals(null, afterHoMau.playerWon)
        assertFalse(afterHoMau.attackingUnitIds.contains("a1"))
        assertTrue(afterHoMau.playerBoard.first { it.instanceId == "a1" }.hasSpellShield)

        // Enemy damage from 1 HP still kills the player normally!
        val killedByEnemy = CombatResolutionEngine.dealDamageToPlayerNexus(
            afterHoMau,
            dmg = 1,
            logs = mutableListOf(),
            fromPlayerSource = false
        )
        assertEquals(0, killedByEnemy.playerNexusHp)
        assertEquals(false, killedByEnemy.playerWon)
    }

    @Test
    fun `vladimir champion spell truyen mau transforms in hand, bursts 1 dmg to ally and +2 +2 round buff to another ally, and creates Vladimir in deck`() {
        assertEquals("card_vladimir_truyen_mau", CardCatalog.championSpellIdFor("card_vladimir"))
        val champSpellTmpl = CardCatalog.getCard("card_vladimir_truyen_mau")
        assertEquals(2, champSpellTmpl.cost)
        assertEquals(SpellSpeed.BURST, champSpellTmpl.spellSpeed)
        assertEquals(Region.NOXUS, champSpellTmpl.region)

        // With Vladimir on board alone (< 2 allies), second Vladimir in hand transforms into Truyền Máu but cannot be cast yet
        val vladOnBoard = UnitOnBoard("vlad1", CardCatalog.getCard("card_vladimir"), true, 5, 5, 5, setOf(Keyword.FEARSOME))
        val vladHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
        val soloBoardState = RoundEngine.syncChampionSpellsInHand(
            vladState(playerMana = 2, playerBoard = listOf(vladOnBoard)).copy(
                playerHand = listOf(vladHand),
                playerDrawPile = emptyList()
            )
        )
        val transformedCard = soloBoardState.playerHand.first()
        assertEquals("card_vladimir_truyen_mau", transformedCard.template.id)
        assertFalse("Need at least 2 allies on board to cast Truyền Máu", CombatEngine.canPlayCard(soloBoardState, transformedCard))

        // Add a second ally (damagedAlly a1, buffedAlly a2 = vlad1), cast at Burst speed during combat block phase
        val ally1 = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), true, 4, 4, 4, emptySet())
        val twoAllyState = soloBoardState.copy(
            playerBoard = listOf(vladOnBoard, ally1),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        assertTrue(CombatEngine.canPlayCard(twoAllyState, transformedCard))

        val afterCast = CombatEngine.playCardFromHand(
            twoAllyState,
            transformedCard.instanceId,
            targetUnitId = "a1|vlad1"
        )
        // Burst spell resolves immediately without entering spellStack (spends 2 spell mana first)
        assertTrue(afterCast.spellStack.isEmpty())
        assertEquals(2, afterCast.playerMana)
        assertEquals(1, afterCast.playerSpellMana)
        assertEquals(3, afterCast.playerBoard.first { it.instanceId == "a1" }.health)
        val buffedVlad = afterCast.playerBoard.first { it.instanceId == "vlad1" }
        assertEquals(7, buffedVlad.power)
        assertEquals(7, buffedVlad.health)
        assertEquals(7, buffedVlad.maxHealth)
        assertTrue("Expected 1 Vladimir created in draw pile", afterCast.playerDrawPile.any { it.template.id == "card_vladimir" && it.isCreated })

        // +2|+2 expires at round end
        val nextRound = RoundEngine.advanceToNextRound(afterCast, mutableListOf())
        val vladNextRound = nextRound.playerBoard.first { it.instanceId == "vlad1" }
        assertEquals(5, vladNextRound.power)
        assertEquals(5, vladNextRound.maxHealth)
    }

    @Test
    fun `vladimir lv20 items and bonus star items function properly in combat`() {
        // 1. Huyết Đồ with Áo Da Tán Đinh (+1|+1) + Vật Tổ Bóng Đêm + Quyền Trượng Huyết Tự
        val huyetDoCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_do")).let { hc ->
            val items = listOf(
                CardCatalog.getItem("item_ao_da_tan_dinh"),
                CardCatalog.getItem("item_shadow_totem_rare"),
                CardCatalog.getItem("item_quyen_truong_huyet_tu")
            )
            hc.copy(
                attachedItems = items,
                bonusPower = 1,
                bonusHealth = 1
            )
        }
        val state1 = vladState(starLevel = 4, playerMana = 10, enemyNexusHp = 30).copy(
            playerHand = listOf(huyetDoCard),
            enemyDrawPile = listOf(CardCatalog.getCard("card_cithria"), CardCatalog.getCard("card_cithria"))
        )
        val afterHuyetDo = CombatEngine.playCardFromHand(state1, huyetDoCard.instanceId)
        assertEquals(2, afterHuyetDo.playerBoard.size)
        assertEquals(29, afterHuyetDo.enemyNexusHp)
        val realHuyetDo = afterHuyetDo.playerBoard[0]
        val ephHuyetDo = afterHuyetDo.playerBoard[1]
        // Vladimir 3★ drains 1 HP on play -> 1★ grants +2|+0 this round -> 5|3, Enemy Nexus 30 -> 29
        assertEquals(5, realHuyetDo.power)
        assertEquals(3, realHuyetDo.health)
        assertTrue(ephHuyetDo.keywords.contains(Keyword.EPHEMERAL))
        assertEquals(3, ephHuyetDo.power)
        assertEquals(4, ephHuyetDo.health)

        // Round End expires Ephemeral copy first, then Quyền Trượng Huyết Tự deals 1 self-damage to realHuyetDo (3->2) -> Enemy Nexus 29 -> 28 and grants permanent +2|+0 -> 5|2
        val afterRoundEnd = RoundEngine.advanceToNextRound(afterHuyetDo, mutableListOf())
        assertEquals(1, afterRoundEnd.playerBoard.size) // Ephemeral copy died at round end
        val survivingHuyetDo = afterRoundEnd.playerBoard.single()
        assertEquals(5, survivingHuyetDo.power) // 3 + 2 permanent from Quyền Trượng Huyết Tự
        assertEquals(2, survivingHuyetDo.health)
        assertEquals(28, afterRoundEnd.enemyNexusHp)

        // Even at 1 HP with Vladimir 4★, Quyền Trượng Huyết Tự cannot kill Huyết Đồ and still grants +2|+0
        val lowHpState = afterRoundEnd.copy(
            playerBoard = listOf(survivingHuyetDo.copy(health = 1)),
            playerHand = emptyList(),
            playerDrawPile = emptyList()
        )
        val afterLowRoundEnd = RoundEngine.advanceToNextRound(lowHpState, mutableListOf())
        val stillAliveLow = afterLowRoundEnd.playerBoard.single()
        assertEquals(1, stillAliveLow.health)
        assertEquals(7, stillAliveLow.power)

        // 2. Huyết Hầu with Đá Hiền Triết draws 1 card on summon
        val drawCard1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_nhen_cung"))
        val huyetHauCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_hau")).copy(
            attachedItems = listOf(CardCatalog.getItem("item_da_hien_triet"))
        )
        val sDraw = vladState(starLevel = 0, playerMana = 5).copy(
            playerHand = listOf(huyetHauCard),
            playerDrawPile = listOf(drawCard1)
        )
        val afterHuyetHau = CombatEngine.playCardFromHand(sDraw, huyetHauCard.instanceId)
        assertEquals(1, afterHuyetHau.playerHand.size)
        assertEquals("card_nhen_cung", afterHuyetHau.playerHand.single().template.id)

        // 3. Kẻ Dự Cuộc Vui with Bình Năng Lượng (-1 cost) & Cờ Hiệu Giao Tranh (+1|+1 allies this round)
        val allyBear = UnitOnBoard("bear1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val allyHuyetDo = UnitOnBoard("hd1", CardCatalog.getCard("card_huyet_do"), false, 2, 3, 3, emptySet())
        val keDuCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_ke_du_cuoc_vui")).let { hc ->
            val items = listOf(
                CardCatalog.getItem("item_co_hieu_giao_tranh"),
                CardCatalog.getItem("item_mana_potion_cost")
            )
            hc.copy(
                attachedItems = items,
                effectiveCost = maxOf(0, hc.template.cost - items.sumOf { it.costReduction })
            )
        }
        assertEquals(2, keDuCard.effectiveCost)
        val sKeDu = vladState(starLevel = 0, playerMana = 2, playerSpellMana = 0, playerBoard = listOf(allyBear, allyHuyetDo))
            .copy(playerHand = listOf(keDuCard))
        val afterKeDu = CombatEngine.playCardFromHand(sKeDu, keDuCard.instanceId, targetUnitId = "hd1")
        assertEquals(0, afterKeDu.playerMana)
        // hd1 took 2 dmg (3->1) then +1|+1 round buff -> 3|2; bear1 got +2|+0 (Kẻ Dự) + +1|+1 (Cờ Hiệu) -> 7|5
        val hdAfter = afterKeDu.playerBoard.first { it.instanceId == "hd1" }
        val bearAfter = afterKeDu.playerBoard.first { it.instanceId == "bear1" }
        assertEquals(3, hdAfter.power)
        assertEquals(2, hdAfter.health)
        assertEquals(7, bearAfter.power)
        assertEquals(5, bearAfter.health)

        // 4. Nợ Máu Trả Máu with Triệu Hồi: Huyết Đồ + Máy Quét Oracle (Predict 1 of 3, drawn next round)
        val d1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_vladimir"))
        val d2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_nhen_cung"))
        val d3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_minh"))
        val d4 = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_giam"))
        val noMauCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau")).copy(
            attachedItems = listOf(
                CardCatalog.getItem("item_trieu_hoi_huyet_do"),
                CardCatalog.getItem("item_may_quet_oracle")
            )
        )
        val sNoMau = vladState(starLevel = 4, playerMana = 5, playerBoard = listOf(allyHuyetDo)).copy(
            playerHand = listOf(noMauCard),
            playerDrawPile = listOf(d1, d2, d3, d4)
        )
        val afterNoMau = CombatEngine.playCardFromHand(sNoMau, noMauCard.instanceId, targetUnitId = "hd1")
        // Summoned 1 Huyết Đồ on board + copy of hd1 on hand + PendingPredictChoice open with 3 candidates
        assertEquals(2, afterNoMau.playerBoard.count { it.template.id == "card_huyet_do" })
        assertTrue(afterNoMau.playerHand.any { it.template.id == "card_huyet_do" && it.isCreated })
        val pendingPredict = afterNoMau.pendingPredictChoice
        assertNotNull(pendingPredict)
        assertEquals(3, pendingPredict!!.candidateInstanceIds.size)
        val chosenPredictId = pendingPredict.candidateInstanceIds.last()
        val afterPredict = CombatEngine.resolvePredictChoice(afterNoMau, chosenPredictId)
        assertEquals(null, afterPredict.pendingPredictChoice)
        assertEquals(chosenPredictId, afterPredict.playerDrawPile.first().instanceId)
        val nextRoundAfterPredict = RoundEngine.advanceToNextRound(afterPredict, mutableListOf())
        assertTrue(nextRoundAfterPredict.playerHand.any { it.instanceId == chosenPredictId })

        // 5. Quân Đoàn Thiết Giáp with Đai Khổng Lồ (+0|+2), Đại Trượng (Overwhelm) & Thu Thập Cái Ác (3 AoE dmg to all other units)
        val oneHpAlly = UnitOnBoard("spider1", CardCatalog.getCard("card_nhen_cung"), false, 2, 1, 1, setOf(Keyword.FEARSOME))
        val fragileEnemy = UnitOnBoard("e_poro", CardCatalog.getCard("card_lonely_poro"), true, 1, 3, 3, emptySet())
        val legionCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_quan_doan_thiet_giap")).let { hc ->
            val items = listOf(
                CardCatalog.getItem("item_giants_belt"),
                CardCatalog.getItem("item_dai_truong"),
                CardCatalog.getItem("item_thu_thap_cai_ac")
            )
            hc.copy(
                attachedItems = items,
                bonusHealth = 2,
                extraKeywords = setOf(Keyword.OVERWHELM)
            )
        }
        val sLegion = vladState(
            starLevel = 4,
            playerMana = 5,
            playerBoard = listOf(oneHpAlly),
            enemyBoard = listOf(fragileEnemy)
        ).copy(playerHand = listOf(legionCard))
        val afterLegionPlay = CombatEngine.playCardFromHand(sLegion, legionCard.instanceId)
        // Enemy took 3 AoE dmg and died; 1 HP ally survived at 1 HP thanks to Vladimir 4★; Legion (5|1 + 0|2 belt = 5|3 -> 3★ drain 1 -> 7|2) did NOT self-damage
        assertTrue(afterLegionPlay.enemyBoard.isEmpty())
        assertEquals(1, afterLegionPlay.playerBoard.first { it.instanceId == "spider1" }.health)
        val legionOnBoard = afterLegionPlay.playerBoard.first { it.template.id == "card_quan_doan_thiet_giap" }
        assertEquals(7, legionOnBoard.power)
        assertEquals(2, legionOnBoard.health) // 5|3 - 1 from Vladimir 3★ only (did NOT take 3 self-damage)
        assertTrue(legionOnBoard.keywords.contains(Keyword.OVERWHELM))
    }
}
