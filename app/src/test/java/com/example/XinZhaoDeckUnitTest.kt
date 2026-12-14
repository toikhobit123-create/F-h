package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.engine.SpellStackEntry
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.SpellSpeed
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class XinZhaoDeckUnitTest {

    private fun baseState(
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        phase: CombatPhase = CombatPhase.MAIN_ACTION_PHASE,
        playerMana: Int = 10,
        playerSpellMana: Int = 3
    ): CombatState {
        return testBaseState(
            playerMana = playerMana,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = phase,
            playerHasAttackToken = true
        ).copy(
            championId = "champ_xin_zhao",
            starLevel = 0,
            round = 1,
            playerMaxMana = 10,
            playerSpellMana = playerSpellMana,
            enemyMana = 10,
            enemyMaxMana = 10,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 40,
            enemyMaxHp = 40,
            playerDrawPile = listOf(
                RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria")),
                RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
            ),
            enemyDrawPool = listOf(CardCatalog.getCard("card_badgerbear")),
            rngSeed = 42L
        )
    }

    @Test
    fun `xin zhao base deck and all 8 new cards match spec and portraits`() {
        val champ = CardCatalog.getChampion("champ_xin_zhao")
        val expectedCounts = mapOf(
            "card_xin_zhao" to 2,
            "card_xin_laurent_bladekeeper" to 2,
            "card_cithria_can_truong" to 2,
            "card_su_phu_nhiet_huyet" to 2,
            "card_tu_choi" to 2,
            "card_pix" to 2,
            "card_lanh_chua_dang_kinh" to 2,
            "card_huou_khang_ma_thach" to 2,
            "card_hay_vung_vang" to 2
        )
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertEquals(expectedCounts, champ.baseDeck.associate { it.cardId to it.copies })

        val deckCardIds = listOf(
            "card_xin_laurent_bladekeeper",
            "card_cithria_can_truong",
            "card_su_phu_nhiet_huyet",
            "card_tu_choi",
            "card_pix",
            "card_lanh_chua_dang_kinh",
            "card_huou_khang_ma_thach",
            "card_hay_vung_vang"
        )
        deckCardIds.forEach { id ->
            assertNotNull("Missing portrait for $id", cardPortraitRes(id))
            assertTrue("Expected full-frame card art for $id", isFullFrameCardArt(id))
        }

        // Preserve shared/enemy Laurent Bladekeeper (5|4) separately from Xin deck version (3|3)
        val sharedLaurent = CardCatalog.getCard("card_laurent_bladekeeper")
        assertEquals(5, sharedLaurent.basePower)
        assertEquals(4, sharedLaurent.baseHealth)

        val xinLaurent = CardCatalog.getCard("card_xin_laurent_bladekeeper")
        assertEquals("Người Giữ Gươm Laurent", xinLaurent.name)
        assertEquals(Region.DEMACIA, xinLaurent.region)
        assertEquals(CardType.UNIT, xinLaurent.type)
        assertEquals(4, xinLaurent.cost)
        assertEquals(3, xinLaurent.basePower)
        assertEquals(3, xinLaurent.baseHealth)
        assertEquals(Rarity.RARE, xinLaurent.rarity)

        val cithria = CardCatalog.getCard("card_cithria_can_truong")
        assertEquals("Cithria Can Trường", cithria.name)
        assertEquals(Region.DEMACIA, cithria.region)
        assertEquals(6, cithria.cost)
        assertEquals(6, cithria.basePower)
        assertEquals(6, cithria.baseHealth)
        assertEquals("ELITE", cithria.resolvedSubtype)
        assertEquals(Rarity.EPIC, cithria.rarity)

        val mentor = CardCatalog.getCard("card_su_phu_nhiet_huyet")
        assertEquals("Sư Phụ Nhiệt Huyết", mentor.name)
        assertEquals(Region.IONIA, mentor.region)
        assertEquals(1, mentor.cost)
        assertEquals(2, mentor.basePower)
        assertEquals(1, mentor.baseHealth)
        assertEquals(Rarity.COMMON, mentor.rarity)

        val deny = CardCatalog.getCard("card_tu_choi")
        assertEquals("Từ Chối", deny.name)
        assertEquals(Region.IONIA, deny.region)
        assertEquals(CardType.SPELL, deny.type)
        assertEquals(SpellSpeed.FAST, deny.spellSpeed)
        assertEquals(4, deny.cost)
        assertEquals(Rarity.RARE, deny.rarity)
        assertEquals(CardEffectType.DENY_SPELL_OR_SKILL, deny.effectType)
        assertEquals(TargetType.SPELL_STACK, deny.targeting.targetType)

        val pix = CardCatalog.getCard("card_pix")
        assertEquals("Pix!", pix.name)
        assertEquals(Region.IONIA, pix.region)
        assertEquals(1, pix.cost)
        assertEquals(0, pix.basePower)
        assertEquals(2, pix.baseHealth)
        assertEquals("FAE", pix.resolvedSubtype)
        assertEquals(setOf(Keyword.BARRIER, Keyword.SUPPORT), pix.keywords)
        assertEquals(Rarity.COMMON, pix.rarity)

        val squire = CardCatalog.getCard("card_lanh_chua_dang_kinh")
        assertEquals("Lãnh Chúa Đáng Kính", squire.name)
        assertEquals(Region.DEMACIA, squire.region)
        assertEquals(2, squire.cost)
        assertEquals(3, squire.basePower)
        assertEquals(2, squire.baseHealth)
        assertEquals("ELITE", squire.resolvedSubtype)
        assertEquals(Rarity.COMMON, squire.rarity)

        val stag = CardCatalog.getCard("card_huou_khang_ma_thach")
        assertEquals("Hươu Kháng Ma Thạch", stag.name)
        assertEquals(Region.DEMACIA, stag.region)
        assertEquals(4, stag.cost)
        assertEquals(3, stag.basePower)
        assertEquals(5, stag.baseHealth)
        assertEquals(setOf(Keyword.SUPPORT), stag.keywords)
        assertEquals(Rarity.EPIC, stag.rarity)

        val standUnited = CardCatalog.getCard("card_hay_vung_vang")
        assertEquals("Hãy Vững Vàng!", standUnited.name)
        assertEquals(Region.DEMACIA, standUnited.region)
        assertEquals(CardType.SPELL, standUnited.type)
        assertEquals(SpellSpeed.BURST, standUnited.spellSpeed)
        assertEquals(2, standUnited.cost)
        assertEquals(CardEffectType.GIVE_ALLY_ROUND_STATS, standUnited.effectType)
        assertEquals(Rarity.COMMON, standUnited.rarity)
    }

    @Test
    fun `laurent bladekeeper grants +2|+2 permanently to chosen ally on play`() {
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val keeperCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_xin_laurent_bladekeeper"))
        var state = baseState(
            playerBoard = listOf(UnitOnBoard("u_bear", bearTmpl, true, 3, 4, 4, emptySet()))
        ).copy(playerHand = listOf(keeperCard))

        state = SpellResolver.playCardFromHand(state, keeperCard.instanceId, targetUnitId = "u_bear", rng = Random(1))
        val buffed = state.playerBoard.find { it.instanceId == "u_bear" }!!
        val keeper = state.playerBoard.find { it.template.id == "card_xin_laurent_bladekeeper" }!!
        assertEquals(5, buffed.power)
        assertEquals(6, buffed.health)
        assertEquals(6, buffed.maxHealth)
        assertEquals(3, keeper.power)
        assertEquals(3, keeper.health)

        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(2))
        val nextRoundBuffed = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(5, nextRoundBuffed.power)
        assertEquals(6, nextRoundBuffed.maxHealth)
    }

    @Test
    fun `cithria can truong buffs other attacking allies +1|+1 and fearsome for this round only`() {
        val cithriaTmpl = CardCatalog.getCard("card_cithria_can_truong")
        val allyTmpl = CardCatalog.getCard("card_cithria") // 2|2

        var state = baseState(
            playerBoard = listOf(
                UnitOnBoard("u_cithria_bold", cithriaTmpl, true, 6, 6, 6, emptySet()),
                UnitOnBoard("u_atk_ally", allyTmpl, true, 2, 2, 2, emptySet()),
                UnitOnBoard("u_bench_ally", allyTmpl, true, 2, 2, 2, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(attackingUnitIds = listOf("u_cithria_bold", "u_atk_ally"))

        state = CombatResolutionEngine.commitPlayerAttack(state, Random(3))

        val selfUnit = state.playerBoard.find { it.instanceId == "u_cithria_bold" }!!
        val atkAlly = state.playerBoard.find { it.instanceId == "u_atk_ally" }!!
        val benchAlly = state.playerBoard.find { it.instanceId == "u_bench_ally" }!!

        assertEquals(6, selfUnit.power)
        assertFalse(selfUnit.keywords.contains(Keyword.FEARSOME))

        assertEquals(3, atkAlly.power)
        assertEquals(3, atkAlly.health)
        assertEquals(3, atkAlly.maxHealth)
        assertTrue(atkAlly.keywords.contains(Keyword.FEARSOME))

        assertEquals(2, benchAlly.power)
        assertFalse(benchAlly.keywords.contains(Keyword.FEARSOME))

        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(3))
        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(4))

        val nextRoundAlly = state.playerBoard.find { it.instanceId == "u_atk_ally" }!!
        assertEquals(2, nextRoundAlly.power)
        assertEquals(2, nextRoundAlly.health)
        assertEquals(2, nextRoundAlly.maxHealth)
        assertFalse(nextRoundAlly.keywords.contains(Keyword.FEARSOME))
    }

    @Test
    fun `su phu nhiet huyet prompts hand buff +1|+0 then restores enemy priority and skips if no unit in hand`() {
        val mentor1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_su_phu_nhiet_huyet"))
        val targetHandUnit = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
        val spellInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_hay_vung_vang"))

        var state = baseState().copy(playerHand = listOf(mentor1, targetHandUnit, spellInHand))
        state = SpellResolver.playCardFromHand(state, mentor1.instanceId, rng = Random(5))

        val choice = state.pendingHandBuffChoice
        assertNotNull(choice)
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)
        assertEquals(listOf(targetHandUnit.instanceId), choice!!.candidateInstanceIds)
        assertEquals(1, choice.powerGain)
        assertEquals(0, choice.healthGain)

        state = CombatEngine.resolveHandBuffChoice(state, targetHandUnit.instanceId)
        assertNull(state.pendingHandBuffChoice)
        assertEquals(PriorityHolder.ENEMY, state.priorityHolder)
        val buffedInHand = state.playerHand.find { it.instanceId == targetHandUnit.instanceId }!!
        assertEquals(1, buffedInHand.bonusPower)
        assertEquals(0, buffedInHand.bonusHealth)

        // When no unit/champion remains in hand, no prompt is created and priority passes normally
        val mentor2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_su_phu_nhiet_huyet"))
        var noUnitState = baseState().copy(playerHand = listOf(mentor2, spellInHand))
        noUnitState = SpellResolver.playCardFromHand(noUnitState, mentor2.instanceId, rng = Random(6))
        assertNull(noUnitState.pendingHandBuffChoice)
        assertEquals(PriorityHolder.ENEMY, noUnitState.priorityHolder)
    }

    @Test
    fun `tu choi cancels enemy fast slow and skill entries, rejects burst, and supports deny on deny lifo`() {
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val mystShot = CardCatalog.getCard("card_mystic_shot")
        val burstBuff = CardCatalog.getCard("card_hay_vung_vang")
        val skillCard = CardCatalog.getCard("skill_xin_zhao_4star")
        val denyTmpl = CardCatalog.getCard("card_tu_choi")

        val enemyShotEntry = SpellStackEntry(
            id = "e_shot",
            sourceIsPlayer = false,
            card = mystShot,
            targetUnitId = "u_bear"
        )
        val enemySkillEntry = SpellStackEntry(
            id = "e_skill",
            sourceIsPlayer = false,
            card = skillCard,
            targetUnitId = null
        )
        val burstDummyEntry = SpellStackEntry(
            id = "e_burst",
            sourceIsPlayer = false,
            card = burstBuff,
            targetUnitId = "u_bear"
        )

        val baseWithBear = baseState(
            playerBoard = listOf(UnitOnBoard("u_bear", bearTmpl, true, 4, 4, 4, emptySet()))
        )

        assertTrue(CombatEngine.isDeniableStackEntry(baseWithBear, enemyShotEntry))
        assertTrue(CombatEngine.isDeniableStackEntry(baseWithBear, enemySkillEntry))
        assertFalse(CombatEngine.isDeniableStackEntry(baseWithBear, burstDummyEntry))

        // 1. Player casts Từ Chối targeting Enemy Mystic Shot -> Mystic Shot is negated, Bear stays 4 HP
        val playerDeny = RoundEngine.createHandInstance(denyTmpl)
        var deniedState = baseWithBear.copy(
            phase = CombatPhase.SPELL_STACK_PHASE,
            spellStack = listOf(enemyShotEntry),
            playerHand = listOf(playerDeny)
        )
        deniedState = SpellResolver.playCardFromHand(
            deniedState,
            playerDeny.instanceId,
            targetUnitId = enemyShotEntry.id,
            rng = Random(7)
        )
        deniedState = SpellResolver.resolveSpellStack(deniedState, Random(7))
        assertEquals(4, deniedState.playerBoard.find { it.instanceId == "u_bear" }!!.health)
        assertTrue(deniedState.spellStack.isEmpty())

        // 2. Deny-on-Deny LIFO: Enemy Mystic Shot <- Player Deny #1 <- Enemy Deny #2
        // Enemy Deny #2 cancels Player Deny #1, so Enemy Mystic Shot resolves and deals 2 damage (4 -> 2 HP)
        val playerDenyForChain = RoundEngine.createHandInstance(denyTmpl)
        var lifoState = baseWithBear.copy(
            phase = CombatPhase.SPELL_STACK_PHASE,
            spellStack = listOf(enemyShotEntry),
            playerHand = listOf(playerDenyForChain)
        )
        lifoState = SpellResolver.playCardFromHand(
            lifoState,
            playerDenyForChain.instanceId,
            targetUnitId = enemyShotEntry.id,
            rng = Random(8)
        )
        val playerDenyEntryId = lifoState.spellStack.last().id
        val enemyCounterDeny = SpellStackEntry(
            id = "enemy_counter_deny",
            sourceIsPlayer = false,
            card = denyTmpl,
            targetUnitId = playerDenyEntryId
        )
        lifoState = lifoState.copy(spellStack = lifoState.spellStack + enemyCounterDeny)
        lifoState = SpellResolver.resolveSpellStack(lifoState, Random(8))
        assertEquals(2, lifoState.playerBoard.find { it.instanceId == "u_bear" }!!.health)
    }

    @Test
    fun `pix has barrier and supports ally +2|+1 for this round`() {
        val pixTmpl = CardCatalog.getCard("card_pix")
        val allyTmpl = CardCatalog.getCard("card_cithria")
        var state = baseState(
            playerBoard = listOf(
                UnitOnBoard("u_pix", pixTmpl, true, 0, 2, 2, setOf(Keyword.BARRIER, Keyword.SUPPORT), hasBarrier = true),
                UnitOnBoard("u_ally", allyTmpl, true, 2, 2, 2, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(attackingUnitIds = listOf("u_pix", "u_ally"))

        assertTrue(state.playerBoard.first().hasBarrier)

        state = CombatResolutionEngine.commitPlayerAttack(state, Random(9))
        val supported = state.playerBoard.find { it.instanceId == "u_ally" }!!
        assertEquals(4, supported.power)
        assertEquals(3, supported.health)
        assertEquals(3, supported.maxHealth)

        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(9))
        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(10))
        val nextRoundAlly = state.playerBoard.find { it.instanceId == "u_ally" }!!
        assertEquals(2, nextRoundAlly.power)
        assertEquals(2, nextRoundAlly.maxHealth)
    }

    @Test
    fun `lanh chua dang kinh gains barrier on first challenge only`() {
        val squireTmpl = CardCatalog.getCard("card_lanh_chua_dang_kinh")
        val weakEnemyTmpl = CardCatalog.getCard("card_cithria") // 2|2

        var state = baseState(
            playerBoard = listOf(UnitOnBoard("u_squire", squireTmpl, true, 3, 2, 2, emptySet())),
            enemyBoard = listOf(
                UnitOnBoard("e_1", weakEnemyTmpl, false, 1, 2, 2, emptySet()),
                UnitOnBoard("e_2", weakEnemyTmpl, false, 1, 2, 2, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            attackingUnitIds = listOf("u_squire"),
            challengedPairings = mapOf("u_squire" to "e_1")
        )

        state = CombatResolutionEngine.commitPlayerAttack(state, Random(11))
        val duringFirst = state.playerBoard.find { it.instanceId == "u_squire" }!!
        assertTrue(duringFirst.firstChallengeUsed)
        // Barrier blocks the 1 damage from e_1 during strike and is popped cleanly or keeps squire at full 2 HP!
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(11))
        val afterFirst = state.playerBoard.find { it.instanceId == "u_squire" }!!
        assertEquals(2, afterFirst.health)
        assertFalse(afterFirst.hasBarrier)
        assertTrue(afterFirst.firstChallengeUsed)

        // Advance to round 2 and challenge e_2 -> must NOT grant Barrier again, so takes 1 damage (2 -> 1 HP)
        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(12))
        state = state.copy(
            playerHasAttackToken = true,
            playerInitiatedCombat = true,
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("u_squire"),
            challengedPairings = mapOf("u_squire" to "e_2")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(13))
        assertFalse(state.playerBoard.find { it.instanceId == "u_squire" }!!.hasBarrier)
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(13))
        val afterSecond = state.playerBoard.find { it.instanceId == "u_squire" }!!
        assertEquals(1, afterSecond.health)
    }

    @Test
    fun `huou khang ma thach redirects all spell and combat damage from supported ally until round end`() {
        val stagTmpl = CardCatalog.getCard("card_huou_khang_ma_thach")
        val allyTmpl = CardCatalog.getCard("card_cithria")
        val enemyTmpl = CardCatalog.getCard("card_cithria")

        var state = baseState(
            playerBoard = listOf(
                UnitOnBoard("u_stag", stagTmpl, true, 3, 5, 5, setOf(Keyword.SUPPORT)),
                UnitOnBoard("u_ally", allyTmpl, true, 2, 2, 2, emptySet())
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_blocker", enemyTmpl, false, 2, 5, 5, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            attackingUnitIds = listOf("u_stag", "u_ally")
        )

        // Commit attack triggers support redirect; enemy e_blocker blocks u_ally and deals 2 combat damage -> redirected to u_stag!
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(14))
        assertEquals("u_stag", state.roundDamageRedirectToUnitId["u_ally"])
        state = state.copy(
            blockPairings = mapOf("u_ally" to "e_blocker"),
            confirmedBlockedAttackerIds = setOf("u_ally")
        )
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(14))

        assertEquals(2, state.playerBoard.find { it.instanceId == "u_ally" }!!.health)
        assertEquals(3, state.playerBoard.find { it.instanceId == "u_stag" }!!.health)

        // Direct spell damage to u_ally in the same round also redirects to u_stag (3 - 2 = 1 HP)
        state = CombatResolutionEngine.damageUnit(state, "u_ally", isEnemy = false, damage = 2, logs = mutableListOf())
        assertEquals(2, state.playerBoard.find { it.instanceId == "u_ally" }!!.health)
        assertEquals(1, state.playerBoard.find { it.instanceId == "u_stag" }!!.health)

        // Advance to next round -> redirect expires, so damage hits u_ally normally
        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(15))
        assertTrue(state.roundDamageRedirectToUnitId.isEmpty())
        state = CombatResolutionEngine.damageUnit(state, "u_ally", isEnemy = false, damage = 1, logs = mutableListOf())
        assertEquals(1, state.playerBoard.find { it.instanceId == "u_ally" }!!.health)
        assertEquals(1, state.playerBoard.find { it.instanceId == "u_stag" }!!.health)
    }

    @Test
    fun `hay vung vang gives +2|+2 for this round at burst speed and expires next round`() {
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val spell = RoundEngine.createHandInstance(CardCatalog.getCard("card_hay_vung_vang"))
        var state = baseState(
            playerBoard = listOf(UnitOnBoard("u_bear", bearTmpl, true, 3, 4, 4, emptySet()))
        ).copy(playerHand = listOf(spell))

        state = SpellResolver.playCardFromHand(state, spell.instanceId, targetUnitId = "u_bear", rng = Random(16))
        assertTrue(state.spellStack.isEmpty())
        assertEquals(PriorityHolder.PLAYER, state.priorityHolder)

        val buffed = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(5, buffed.power)
        assertEquals(6, buffed.health)
        assertEquals(6, buffed.maxHealth)

        state = RoundEngine.advanceToNextRound(state, mutableListOf(), Random(17))
        val expired = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(3, expired.power)
        assertEquals(4, expired.health)
        assertEquals(4, expired.maxHealth)
    }

    @Test
    fun `xin zhao level 20 deck items attach 6 common and 3 rare items excluding xin zhao and trigger in combat`() {
        val champ = CardCatalog.getChampion("champ_xin_zhao")

        // Lv.19 must have no bonus items
        val lv19Deck = CardCatalog.applyLevelDeckItems("champ_xin_zhao", champ.baseDeck, championLevel = 19)
        assertTrue(lv19Deck.all { it.attachedItemIds.isEmpty() })

        // Lv.20 must keep Xin Zhao empty and populate all 8 other cards
        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_xin_zhao", champ.baseDeck, championLevel = 20)
        val byCardId = lv20Deck.associateBy { it.cardId }
        assertTrue(byCardId.getValue("card_xin_zhao").attachedItemIds.isEmpty())
        assertEquals(listOf("item_da_hien_triet"), byCardId.getValue("card_su_phu_nhiet_huyet").attachedItemIds)
        assertEquals(listOf("item_common_resplendent_plate_armor"), byCardId.getValue("card_pix").attachedItemIds)
        assertEquals(listOf("item_dao_dung_do"), byCardId.getValue("card_lanh_chua_dang_kinh").attachedItemIds)
        assertEquals(listOf("item_binh_mau"), byCardId.getValue("card_hay_vung_vang").attachedItemIds)
        assertEquals(
            listOf("item_common_ancient_coin", "item_common_skirmishers_sabre"),
            byCardId.getValue("card_xin_laurent_bladekeeper").attachedItemIds
        )
        assertEquals(listOf("item_tear_of_the_goddess"), byCardId.getValue("card_tu_choi").attachedItemIds)
        assertEquals(listOf("item_hearty_rations"), byCardId.getValue("card_huou_khang_ma_thach").attachedItemIds)
        assertEquals(listOf("item_nomads_medallion_rare"), byCardId.getValue("card_cithria_can_truong").attachedItemIds)

        val allAttachedItems = lv20Deck.flatMap { it.attachedItemIds }.map { CardCatalog.getItem(it) }
        assertEquals(9, allAttachedItems.size)
        assertTrue(allAttachedItems.all { it.rarity == Rarity.COMMON || it.rarity == Rarity.RARE })
        assertEquals(6, allAttachedItems.count { it.rarity == Rarity.COMMON })
        assertEquals(3, allAttachedItems.count { it.rarity == Rarity.RARE })

        val handFromEntry: (com.example.model.DeckCardEntry) -> com.example.model.HandCardInstance = { e ->
            val tmpl = CardCatalog.getCard(e.cardId)
            val items = e.attachedItemIds.map { CardCatalog.getItem(it) }
            RoundEngine.createHandInstance(tmpl).copy(
                attachedItems = items,
                effectiveCost = maxOf(0, tmpl.cost - items.sumOf { it.costReduction }),
                bonusPower = items.sumOf { it.bonusPower },
                bonusHealth = items.sumOf { it.bonusHealth },
                extraKeywords = items.flatMap { it.allGrantedKeywords }.toSet()
            )
        }

        val mentorHand = handFromEntry(byCardId.getValue("card_su_phu_nhiet_huyet"))
        val pixHand = handFromEntry(byCardId.getValue("card_pix"))
        val squireHand = handFromEntry(byCardId.getValue("card_lanh_chua_dang_kinh"))
        val standHand = handFromEntry(byCardId.getValue("card_hay_vung_vang"))
        val laurentHand = handFromEntry(byCardId.getValue("card_xin_laurent_bladekeeper"))
        val denyHand = handFromEntry(byCardId.getValue("card_tu_choi"))
        val stagHand = handFromEntry(byCardId.getValue("card_huou_khang_ma_thach"))
        val cithriaHand = handFromEntry(byCardId.getValue("card_cithria_can_truong"))

        var s = baseState(playerMana = 10, playerSpellMana = 3).copy(
            starLevel = 3,
            playerNexusHp = 30,
            playerMaxHp = 40,
            playerHand = listOf(mentorHand, pixHand, squireHand, standHand, laurentHand, denyHand, stagHand, cithriaHand)
        )

        // Cost reductions apply cleanly
        assertEquals(3, s.effectivePlayCost(laurentHand))
        assertEquals(2, s.effectivePlayCost(denyHand))
        assertEquals(4, s.effectivePlayCost(cithriaHand))

        // Play Pix! -> 1|4 with Barrier
        s = SpellResolver.playCardFromHand(s, pixHand.instanceId, rng = Random(20))
        val pixBoard = s.playerBoard.first { it.template.id == "card_pix" }
        assertEquals(1, pixBoard.power)
        assertEquals(4, pixBoard.health)
        assertTrue(pixBoard.hasBarrier)

        // Play Hãy Vững Vàng! (2 mana) with Bình Máu -> heals Nexus by 2 (30 -> 32)
        s = s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        s = SpellResolver.playCardFromHand(s, standHand.instanceId, targetUnitId = pixBoard.instanceId, rng = Random(21))
        assertEquals(32, s.playerNexusHp)

        // Play Người Giữ Gươm Laurent at 3★ -> upgrades Quick Attack item into Double Attack
        s = s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        s = SpellResolver.playCardFromHand(s, laurentHand.instanceId, targetUnitId = pixBoard.instanceId, rng = Random(22))
        val laurentBoard = s.playerBoard.first { it.template.id == "card_xin_laurent_bladekeeper" }
        assertTrue(laurentBoard.keywords.contains(Keyword.DOUBLE_ATTACK))

        // Play Sư Phụ Nhiệt Huyết -> draws 1 card via Đá Hiền Triết
        val handSizeBeforeMentor = s.playerHand.size
        s = s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        s = SpellResolver.playCardFromHand(s, mentorHand.instanceId, rng = Random(23))
        if (s.pendingHandBuffChoice != null) {
            s = CombatEngine.resolveHandBuffChoice(s, s.pendingHandBuffChoice!!.candidateInstanceIds.first())
        }
        assertEquals(handSizeBeforeMentor, s.playerHand.size)

        // Play Lãnh Chúa Đáng Kính -> has Challenger from Đao Đụng Độ
        s = s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        s = SpellResolver.playCardFromHand(s, squireHand.instanceId, rng = Random(24))
        assertTrue(s.playerBoard.first { it.template.id == "card_lanh_chua_dang_kinh" }.keywords.contains(Keyword.CHALLENGER))

        // Play Hươu Kháng Ma Thạch -> has Regeneration from Khẩu Phần Thịnh Soạn
        s = s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10)
        s = SpellResolver.playCardFromHand(s, stagHand.instanceId, rng = Random(25))
        assertTrue(s.playerBoard.first { it.template.id == "card_huou_khang_ma_thach" }.keywords.contains(Keyword.REGENERATION))
    }
}
