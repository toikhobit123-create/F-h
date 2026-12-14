package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.HandShuffleMode
import com.example.engine.PendingPredictChoice
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import com.example.model.isLurker
import com.example.ui.components.CardInspectionHelper
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RekSaiChampionUnitTest {

    private fun baseRekSaiState(
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        phase: CombatPhase = CombatPhase.MAIN_ACTION_PHASE
    ): CombatState {
        return testBaseState(
            playerMana = 10,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = phase,
            playerHasAttackToken = true
        ).copy(
            championId = "champ_reksai",
            starLevel = 0,
            round = 1,
            playerMaxMana = 10,
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 40,
            enemyMaxHp = 40,
            enemyDrawPool = listOf(CardCatalog.getCard("card_badgerbear")),
            rngSeed = 99L
        )
    }

    @Test
    fun `reksai catalog template champion roster and full frame portraits match spec`() {
        val card = CardCatalog.getCard("card_reksai")
        assertEquals("Rek'Sai", card.name)
        assertEquals(Region.SHURIMA, card.region)
        assertEquals(CardType.CHAMPION, card.type)
        assertEquals(3, card.cost)
        assertEquals(3, card.basePower)
        assertEquals(6, card.baseHealth)
        assertEquals("LURKER", card.resolvedSubtype)
        assertTrue(card.isLurker())
        assertTrue(card.keywords.contains(Keyword.LURK))
        assertEquals(1, card.levelUpPowerBonus)
        assertEquals(1, card.levelUpHealthBonus)

        val champ = CardCatalog.getChampion("champ_reksai")
        assertEquals("Rek'Sai", champ.name)
        assertEquals(Region.SHURIMA, champ.region)
        assertEquals("card_reksai", champ.cardId)
        assertEquals(6, champ.starPowers.size)
        assertEquals(
            listOf(
                "Tiếng Gọi Bầy Đàn",
                "Di Truyền Hư Không",
                "Bầy Đàn Tiến Hóa",
                "Bản Năng Tiên Đoán",
                "Lãnh Địa Hư Không",
                "Nữ Hoàng Hư Không"
            ),
            champ.starPowers.map { it.title }
        )
        assertEquals(
            listOf("reksai_bonus_star_1", "reksai_bonus_star_2", "reksai_bonus_star_3"),
            champ.constellationNodes.map { it.id }
        )
        assertEquals(9, champ.baseDeck.size)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertEquals(
            listOf(
                "card_xersai_moi_no",
                "card_kiet_suc",
                "card_reksai",
                "card_xersai_bao_hieu",
                "card_cat_lun",
                "card_xerxareth",
                "card_mau_trong_nuoc",
                "card_xersai_pha_da",
                "card_bay_dan_quai_sung"
            ),
            champ.baseDeck.map { it.cardId }
        )
        assertTrue(champ.baseDeck.all { it.copies == 2 })

        assertTrue(isFullFrameCardArt("card_reksai"))
        val lv1Res = cardPortraitRes("card_reksai")
        val lv2Res = championPortraitRes("card_reksai", isLeveledUp = true)
        val hudRes = com.example.ui.components.championPortraitRes("champ_reksai")
        assertNotNull(lv1Res)
        assertNotNull(lv2Res)
        assertNotNull(hudRes)
        assertEquals(lv1Res, hudRes)
        assertNotEquals(lv1Res, lv2Res)
    }

    @Test
    fun `lurk triggers from any attacker checks spell or unit top card and distinguishes LURK keyword vs LURKER subtype`() {
        val cithria = CardCatalog.getCard("card_cithria")
        val lurkSpell = cithria.copy(
            id = "test_lurk_spell",
            name = "Bẫy Rình Rập",
            type = CardType.SPELL,
            spellSpeed = SpellSpeed.BURST,
            cost = 1,
            basePower = 0,
            baseHealth = 0,
            keywords = setOf(Keyword.LURK),
            subtype = null
        )
        // Unit with LURKER subtype ONLY (no LURK keyword) -> receives +1|+0 buff
        val lurkerFollower = cithria.copy(
            id = "test_lurker_only",
            name = "Quái Vật Cát",
            keywords = emptySet(),
            subtype = "LURKER"
        )
        // Unit with LURK keyword ONLY (no LURKER subtype) -> does NOT receive LURKER stat buff
        val nonLurkerWithLurkKeyword = cithria.copy(
            id = "test_lurk_kw_only",
            name = "Thám Thính",
            keywords = setOf(Keyword.LURK),
            subtype = null
        )

        val nonLurkScoutAttacker = UnitOnBoard(
            instanceId = "p_atk",
            template = cithria.copy(keywords = setOf(Keyword.SCOUT)),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.SCOUT)
        )
        val lurkerOnBoard = UnitOnBoard(
            instanceId = "p_lurker",
            template = lurkerFollower,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val nonLurkerOnBoard = UnitOnBoard(
            instanceId = "p_kw_only",
            template = nonLurkerWithLurkKeyword,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.LURK)
        )
        val lurkerInHand = RoundEngine.createHandInstance(lurkerFollower)
        val topSpell = RoundEngine.createHandInstance(lurkSpell)
        val secondRekSai = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai"))

        var state = baseRekSaiState(
            playerBoard = listOf(nonLurkScoutAttacker, lurkerOnBoard, nonLurkerOnBoard),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            attackingUnitIds = listOf("p_atk"),
            playerHand = listOf(lurkerInHand),
            playerDrawPile = listOf(topSpell, secondRekSai)
        )

        // Any unit attacking checks top card (a Spell with Keyword.LURK) -> triggers Lurk once!
        state = CombatEngine.commitPlayerAttack(state)
        assertTrue(state.playerLurkTriggeredThisRound)
        assertEquals(1, state.playerLurkBonus)
        assertEquals(3, state.playerBoard.first { it.instanceId == "p_lurker" }.power)
        assertEquals(2, state.playerBoard.first { it.instanceId == "p_kw_only" }.power)

        // Hand inspection shows +1|+0 Rình Rập buff for LURKER subtype
        val inspected = CardInspectionHelper.fromHandCard(state.playerHand.single(), state)
        assertEquals(3, inspected.effectivePower)
        assertTrue(inspected.modifiers.any { it.title == "Rình Rập" && it.detail == "+1|+0" })

        // Finish Scout combat (keeps Attack Token) and swap Rek'Sai to top via Predict -> 2nd attack same round CANNOT re-trigger Lurk!
        state = CombatEngine.finishPlayerAttackCombat(state)
        assertTrue(state.playerHasAttackToken)
        state = state.copy(
            playerDrawPile = listOf(secondRekSai, topSpell),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_atk")
        )
        state = CombatEngine.commitPlayerAttack(state)
        assertEquals(1, state.playerLurkBonus)
        assertEquals(3, state.playerBoard.first { it.instanceId == "p_lurker" }.power)
    }

    @Test
    fun `predict places lurk card on top of deck for attack trigger`() {
        val cithria = CardCatalog.getCard("card_cithria")
        val rekSaiCard = CardCatalog.getCard("card_reksai")
        val filler1 = RoundEngine.createHandInstance(cithria)
        val filler2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
        val rekSaiTopTarget = RoundEngine.createHandInstance(rekSaiCard)

        val attacker = UnitOnBoard(
            instanceId = "p_atk",
            template = cithria,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        var state = baseRekSaiState(playerBoard = listOf(attacker)).copy(
            playerDrawPile = listOf(filler1, filler2, rekSaiTopTarget),
            pendingPredictChoice = PendingPredictChoice(
                sourceName = "Tiên Tri",
                candidateInstanceIds = listOf(filler1.instanceId, filler2.instanceId, rekSaiTopTarget.instanceId)
            )
        )
        state = CombatEngine.resolvePredictChoice(state, rekSaiTopTarget.instanceId)
        assertEquals("card_reksai", state.playerDrawPile.first().template.id)

        state = CombatEngine.commitPlayerAttack(
            state.copy(
                phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
                attackingUnitIds = listOf("p_atk")
            )
        )
        // Lurk (+1) + Rek'Sai on top (+1) = +2|+0 everywhere!
        assertEquals(2, state.playerLurkBonus)
    }

    @Test
    fun `reksai attack grants +1 power everywhere and lv1 shuffles into deck at round end`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        val rekSaiUnit = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val cithriaTop = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val secondRekSaiInHand = RoundEngine.createHandInstance(rekSaiTmpl)

        var state = baseRekSaiState(
            playerBoard = listOf(rekSaiUnit),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            round = 3, // Even at round 3+, Rek'Sai does NOT level up unless attacking with 10+ Power
            attackingUnitIds = listOf("p_reksai"),
            playerHand = listOf(secondRekSaiInHand),
            playerDrawPile = listOf(cithriaTop)
        )

        state = CombatEngine.commitPlayerAttack(state)
        // Top card was Cithria (no LURK), so Lurk didn't trigger, but Rek'Sai Attack granted +1|+0 everywhere!
        assertFalse(state.playerLurkTriggeredThisRound)
        assertEquals(1, state.playerLurkBonus)
        val attackingRekSai = state.playerBoard.single()
        assertEquals(4, attackingRekSai.power)
        assertFalse(attackingRekSai.isLeveledUp)

        // Finish combat and advance round -> Lv1 Rek'Sai returns to deck (removed from board, total copies in hand+deck preserved)
        state = CombatEngine.finishPlayerAttackCombat(state)
        val roundLogs = mutableListOf<String>()
        state = CombatEngine.advanceToNextRound(state, roundLogs)
        assertTrue(state.playerBoard.none { it.template.id == "card_reksai" })
        assertTrue("roundLogs=$roundLogs", roundLogs.any { it.contains("Rek'Sai") && it.contains("bộ bài") })
        assertEquals(2, (state.playerDrawPile + state.playerHand).count { it.template.id == "card_reksai" })

        // Playing the hand copy of Rek'Sai dynamically applies playerLurkBonus (+1 -> 4|6)
        val summoned = CombatEngine.playCardFromHand(
            state.copy(playerMana = 5, priorityHolder = com.example.engine.PriorityHolder.PLAYER),
            state.playerHand.first { it.template.id == "card_reksai" }.instanceId
        )
        val newRekSai = summoned.playerBoard.single()
        assertEquals(4, newRekSai.power)
        assertEquals(6, newRekSai.health)
    }

    @Test
    fun `reksai attacking with 10 plus power levels up before strike gains overwhelm creates 3 lurkers and stays at round end`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        // Prior Lurk bonus = 5 -> Rek'Sai starts at 3 + 5 = 8|6
        // With Rek'Sai on top of deck (+2 from Lurk + Rek'Sai Lurk) + Rek'Sai Attack (+1) => 11|6 >= 10!
        val rekSaiUnit = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 8,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val blocker = UnitOnBoard(
            instanceId = "e_blk",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val rekSaiTop = RoundEngine.createHandInstance(rekSaiTmpl)

        var state = baseRekSaiState(
            playerBoard = listOf(rekSaiUnit),
            enemyBoard = listOf(blocker),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            playerLurkBonus = 5,
            attackingUnitIds = listOf("p_reksai"),
            playerDrawPile = listOf(rekSaiTop)
        )

        state = CombatEngine.commitPlayerAttack(state)
        val lv2RekSai = state.playerBoard.single()
        // 8 + 2 (Rek'Sai top-deck Lurk) + 1 (Rek'Sai Attack) + 1 (Lv2 +1|+1) = 12|7!
        assertTrue(lv2RekSai.isLeveledUp)
        assertTrue(state.leveledUpPlayerChampionIds.contains("card_reksai"))
        assertTrue(lv2RekSai.keywords.contains(Keyword.OVERWHELM))
        assertEquals(12, lv2RekSai.power)
        assertEquals(7, lv2RekSai.health)
        assertEquals(8, state.playerLurkBonus)
        assertEquals(3, state.playerHand.size)
        assertTrue(state.playerHand.all { it.isLurker() && it.isCreated })

        // Assign blocker and finish combat -> Overwhelm deals 12 - 2 = 10 damage to enemy Nexus (40 -> 30)
        state = state.copy(
            blockPairings = mapOf("p_reksai" to "e_blk"),
            blockCommitted = true
        )
        state = CombatEngine.finishPlayerAttackCombat(state)
        assertEquals(30, state.enemyNexusHp)

        // Lv2 Rek'Sai does NOT shuffle back into deck at Round End (stays on board; round-start draws the 1 top card)
        val afterRoundEnd = CombatEngine.advanceToNextRound(state, mutableListOf())
        assertTrue(afterRoundEnd.playerBoard.any { it.template.id == "card_reksai" && it.isLeveledUp })
        assertTrue(afterRoundEnd.playerDrawPile.isEmpty())
    }

    @Test
    fun `three new reksai spells match card catalog spec portraits and champion spell mapping`() {
        val predictSpell = CardCatalog.getCard("card_ban_nang_tien_doan")
        assertEquals("Bản Năng Tiên Đoán", predictSpell.name)
        assertEquals(Region.SHURIMA, predictSpell.region)
        assertEquals(CardType.SPELL, predictSpell.type)
        assertEquals(0, predictSpell.cost)
        assertEquals(SpellSpeed.BURST, predictSpell.spellSpeed)
        assertTrue(predictSpell.keywords.isEmpty())
        assertEquals(Rarity.RARE, predictSpell.rarity)
        assertFalse(predictSpell.isCollectibleReward)
        assertEquals(CardEffectType.PREDICT_ONLY, predictSpell.effectType)
        assertTrue(isFullFrameCardArt("card_ban_nang_tien_doan"))
        assertNotNull(cardPortraitRes("card_ban_nang_tien_doan"))

        val champSpell = CardCatalog.getCard("card_reksai_goi_bay")
        assertEquals("Rek'Sai Gọi Bầy", champSpell.name)
        assertEquals(Region.SHURIMA, champSpell.region)
        assertEquals(CardType.SPELL, champSpell.type)
        assertEquals(2, champSpell.cost)
        assertEquals(SpellSpeed.BURST, champSpell.spellSpeed)
        assertEquals(setOf(Keyword.LURK), champSpell.keywords)
        assertEquals(Rarity.LEGENDARY, champSpell.rarity)
        assertFalse(champSpell.isCollectibleReward)
        assertEquals(CardEffectType.REKSAI_CHAMPION_SPELL, champSpell.effectType)
        assertEquals("card_reksai_goi_bay", CardCatalog.championSpellIdFor("card_reksai"))
        assertTrue(isFullFrameCardArt("card_reksai_goi_bay"))
        assertNotNull(cardPortraitRes("card_reksai_goi_bay"))

        val voidRush = CardCatalog.getCard("card_toc_hanh_hu_khong")
        assertEquals("Tốc Hành Hư Không", voidRush.name)
        assertEquals(Region.SHURIMA, voidRush.region)
        assertEquals(CardType.SPELL, voidRush.type)
        assertEquals(4, voidRush.cost)
        assertEquals(SpellSpeed.FAST, voidRush.spellSpeed)
        assertEquals(setOf(Keyword.FLEETING), voidRush.keywords)
        assertEquals(Rarity.RARE, voidRush.rarity)
        assertFalse(voidRush.isCollectibleReward)
        assertEquals(CardEffectType.TOC_HANH_HU_KHONG, voidRush.effectType)
        assertEquals(TargetType.UNIT, voidRush.targeting.targetType)
        assertEquals(TargetSide.ENEMY, voidRush.targeting.targetSide)
        assertEquals(1, voidRush.targeting.targetCount)
        assertFalse(voidRush.targeting.allowFewerTargets)
        assertTrue(isFullFrameCardArt("card_toc_hanh_hu_khong"))
        assertNotNull(cardPortraitRes("card_toc_hanh_hu_khong"))

        // Starter deck populated (9 cards x 2 copies = 18) and 6 Star Powers configured
        val champ = CardCatalog.getChampion("champ_reksai")
        assertEquals(9, champ.baseDeck.size)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertEquals(6, champ.starPowers.size)
        assertEquals((1..6).toList(), champ.starPowers.map { it.starLevel })
        assertEquals(3, champ.constellationNodes.size)
        assertEquals(
            listOf("reksai_bonus_star_1", "reksai_bonus_star_2", "reksai_bonus_star_3"),
            champ.constellationNodes.map { it.id }
        )
    }

    @Test
    fun `ban nang tien doan predicts without drawing and puts chosen card on top`() {
        val spell = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val d1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val d2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
        val d3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai"))

        var state = baseRekSaiState().copy(
            playerMana = 3,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell),
            playerDrawPile = listOf(d1, d2, d3)
        )

        state = CombatEngine.playCardFromHand(state, spell.instanceId, rng = Random(7))
        assertEquals(3, state.playerMana)
        assertTrue("Bản Năng Tiên Đoán must not draw a card", state.playerHand.isEmpty())
        val predict = state.pendingPredictChoice
        assertNotNull(predict)
        assertEquals(3, predict!!.candidateInstanceIds.size)
        assertTrue(predict.candidateInstanceIds.contains(d3.instanceId))

        state = CombatEngine.resolvePredictChoice(state, d3.instanceId, rng = Random(7))
        assertNull(state.pendingPredictChoice)
        assertEquals("card_reksai", state.playerDrawPile.first().template.id)
        assertEquals(3, state.playerDrawPile.size)
        assertTrue(state.playerHand.isEmpty())
    }

    @Test
    fun `reksai goi bay requires another card in hand puts card on top creates 2 lurkers and shuffles reksai`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        val champSpellInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai_goi_bay"))

        // Blocked when it is the only card in hand
        val soloHandState = baseRekSaiState().copy(
            playerMana = 5,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(champSpellInHand)
        )
        assertFalse(CombatEngine.canPlayCard(soloHandState, champSpellInHand))
        assertNotNull(soloHandState.previewManaPayment(champSpellInHand).blockReason)

        // When Rek'Sai is on board, a 2nd Rek'Sai in hand transforms into Rek'Sai Gọi Bầy
        val rekSaiOnBoard = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val secondRekSaiInHand = RoundEngine.createHandInstance(rekSaiTmpl)
        val handLurkCard = RoundEngine.createHandInstance(rekSaiTmpl)
        val fillerDeckCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))

        var state = RoundEngine.syncChampionSpellsInHand(
            baseRekSaiState(playerBoard = listOf(rekSaiOnBoard)).copy(
                playerMana = 4,
                priorityHolder = PriorityHolder.PLAYER,
                playerHand = listOf(secondRekSaiInHand, handLurkCard),
                playerDrawPile = listOf(fillerDeckCard)
            )
        )
        val syncedChampSpell = state.playerHand.first()
        assertEquals("card_reksai_goi_bay", syncedChampSpell.template.id)
        assertEquals("card_reksai", syncedChampSpell.transformedFromCard?.template?.id)
        assertTrue(CombatEngine.canPlayCard(state, syncedChampSpell))

        // Playing opens PUT_ON_TOP_CALL_THE_PACK choice
        state = CombatEngine.playCardFromHand(state, syncedChampSpell.instanceId, rng = Random(12))
        assertEquals(2, state.playerMana)
        val shuffleChoice = state.pendingHandShuffleChoice
        assertNotNull(shuffleChoice)
        assertEquals(HandShuffleMode.PUT_ON_TOP_CALL_THE_PACK, shuffleChoice!!.mode)
        assertEquals(listOf(handLurkCard.instanceId), shuffleChoice.candidateInstanceIds)

        // Choose the remaining transformed card -> unwraps back to card_reksai on top, creates 2 Lurkers in hand + 1 Rek'Sai in deck
        state = CombatEngine.resolveHandShuffleChoice(state, handLurkCard.instanceId, rng = Random(12))
        assertNull(state.pendingHandShuffleChoice)
        assertEquals("card_reksai", state.playerDrawPile.first().template.id)
        assertEquals(handLurkCard.instanceId, state.playerDrawPile.first().instanceId)
        assertEquals(3, state.playerDrawPile.size) // top card + filler + created Rek'Sai
        assertEquals(2, state.playerDrawPile.count { it.template.id == "card_reksai" })
        assertEquals(2, state.playerHand.size)
        assertTrue(state.playerHand.all { it.isCreated })
        val expectedXersaiIds = setOf("card_xersai_moi_no", "card_xersai_bao_hieu", "card_xerxareth", "card_xersai_pha_da")
        assertTrue(state.playerHand.all { it.template.id in expectedXersaiIds })

        // Advancing to next round (even while Lv1 Rek'Sai shuffles back into deck) still draws the pinned top card!
        for (seed in 0..10) {
            val nextRound = CombatEngine.advanceToNextRound(state, mutableListOf(), rng = Random(seed))
            assertTrue(
                "Seed $seed should draw top-placed card (${handLurkCard.instanceId}) next round",
                nextRound.playerHand.any { it.instanceId == handLurkCard.instanceId }
            )
        }
    }

    @Test
    fun `toc hanh hu khong summons reksai from deck first else hand and strikes enemy with reksai power`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        val voidRush = RoundEngine.createHandInstance(CardCatalog.getCard("card_toc_hanh_hu_khong"))
        val enemy = UnitOnBoard(
            instanceId = "e_target",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )
        val deckRekSai = RoundEngine.createHandInstance(rekSaiTmpl)
        val handRekSai = RoundEngine.createHandInstance(rekSaiTmpl)

        // Case A: Rek'Sai in BOTH deck and hand -> summons from deck first; Lurk bonus +2 => 5 power kills 4|5 enemy
        var state = baseRekSaiState(enemyBoard = listOf(enemy)).copy(
            playerMana = 4,
            playerLurkBonus = 2,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(voidRush, handRekSai),
            playerDrawPile = listOf(deckRekSai)
        )
        state = CombatEngine.playCardFromHand(state, voidRush.instanceId, targetUnitId = "e_target", rng = Random(5))
        assertEquals(1, state.spellStack.size)
        state = CombatEngine.resolveSpellStack(state, rng = Random(5))

        assertTrue(state.playerDrawPile.isEmpty())
        assertEquals(1, state.playerHand.count { it.transformedFromCard?.template?.id == "card_reksai" || it.template.id == "card_reksai_goi_bay" })
        assertTrue(state.playerBoard.any { it.template.id == "card_reksai" && it.effectivePower == 5 })
        assertTrue("5 power Rek'Sai strike should kill 5 HP enemy", state.enemyBoard.isEmpty())

        // Case B: Rek'Sai only in hand (board empty, deck empty) + SpellShield on enemy consumes shield
        val voidRush2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_toc_hanh_hu_khong"))
        val shieldedEnemy = UnitOnBoard(
            instanceId = "e_shield",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )
        val handOnlyRekSai = RoundEngine.createHandInstance(rekSaiTmpl)
        var handState = baseRekSaiState(enemyBoard = listOf(shieldedEnemy)).copy(
            playerMana = 4,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(voidRush2, handOnlyRekSai),
            playerDrawPile = emptyList()
        )
        handState = CombatEngine.playCardFromHand(handState, voidRush2.instanceId, targetUnitId = "e_shield", rng = Random(5))
        handState = CombatEngine.resolveSpellStack(handState, rng = Random(5))

        assertTrue(handState.playerHand.isEmpty())
        assertTrue(handState.playerBoard.any { it.template.id == "card_reksai" })
        val postShieldEnemy = handState.enemyBoard.single()
        assertFalse(postShieldEnemy.hasSpellShield)
        assertEquals(4, postShieldEnemy.health)
    }

    @Test
    fun `toc hanh hu khong pulls attacking or blocking reksai to bench and keeps ghost block`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        val rekSaiUnit = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 5,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val voidRushAtk = RoundEngine.createHandInstance(CardCatalog.getCard("card_toc_hanh_hu_khong"))
        val enemySurvives = UnitOnBoard(
            instanceId = "e_big",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 8,
            maxHealth = 8,
            keywords = emptySet()
        )

        // Attacking Rek'Sai pulled back to bench and strikes target for 5 (8 -> 3)
        var atkState = baseRekSaiState(
            playerBoard = listOf(rekSaiUnit),
            enemyBoard = listOf(enemySurvives),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            playerMana = 4,
            priorityHolder = PriorityHolder.PLAYER,
            attackingUnitIds = listOf("p_reksai"),
            playerHand = listOf(voidRushAtk)
        )
        atkState = CombatEngine.playCardFromHand(atkState, voidRushAtk.instanceId, targetUnitId = "e_big", rng = Random(3))
        atkState = CombatEngine.resolveSpellStack(atkState, rng = Random(3))
        assertFalse(atkState.attackingUnitIds.contains("p_reksai"))
        assertTrue(atkState.playerBoard.any { it.instanceId == "p_reksai" })
        assertEquals(3, atkState.enemyBoard.single().health)

        // Committed blocking Rek'Sai pulled back to bench leaves enemy attacker ghost-blocked (0 Nexus damage)
        val voidRushBlk = RoundEngine.createHandInstance(CardCatalog.getCard("card_toc_hanh_hu_khong"))
        val enemyAttacker = UnitOnBoard(
            instanceId = "e_atk",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 8,
            maxHealth = 8,
            keywords = emptySet()
        )
        var blkState = baseRekSaiState(
            playerBoard = listOf(rekSaiUnit),
            enemyBoard = listOf(enemyAttacker),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        ).copy(
            playerMana = 4,
            playerNexusHp = 40,
            playerHasAttackToken = false,
            priorityHolder = PriorityHolder.PLAYER,
            attackingUnitIds = listOf("e_atk"),
            blockPairings = mapOf("e_atk" to "p_reksai"),
            blockCommitted = true,
            confirmedBlockedAttackerIds = setOf("e_atk"),
            lockedBlockAttackerIds = setOf("e_atk"),
            playerHand = listOf(voidRushBlk)
        )
        blkState = CombatEngine.playCardFromHand(blkState, voidRushBlk.instanceId, targetUnitId = "e_atk", rng = Random(3))
        blkState = CombatEngine.resolveSpellStack(blkState, rng = Random(3))

        // Since blockCommitted == true, resolveSpellStack resolves the spell (pulling Rek'Sai to bench + striking e_atk)
        // and then resolves combat with e_atk ghost-blocked (0 damage to Nexus and 0 damage to Rek'Sai).
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, blkState.phase)
        assertTrue(blkState.blockPairings.isEmpty())
        assertTrue(blkState.playerBoard.any { it.instanceId == "p_reksai" })
        assertEquals(6, blkState.playerBoard.single { it.instanceId == "p_reksai" }.health)
        assertEquals(3, blkState.enemyBoard.single().health)
        assertEquals(40, blkState.playerNexusHp)
    }

    @Test
    fun `reksai 8 deck cards match catalog spec subtypes keywords and full frame portraits`() {
        val moiNo = CardCatalog.getCard("card_xersai_moi_no")
        assertEquals("Xer'sai Mới Nở", moiNo.name)
        assertEquals(Region.SHURIMA, moiNo.region)
        assertEquals(CardType.UNIT, moiNo.type)
        assertEquals(1, moiNo.cost)
        assertEquals(1, moiNo.basePower)
        assertEquals(1, moiNo.baseHealth)
        assertEquals(setOf(Keyword.FEARSOME, Keyword.LURK), moiNo.keywords)
        assertEquals("LURKER", moiNo.resolvedSubtype)
        assertEquals(Rarity.COMMON, moiNo.rarity)
        assertTrue(isFullFrameCardArt("card_xersai_moi_no"))
        assertNotNull(cardPortraitRes("card_xersai_moi_no"))

        val kietSuc = CardCatalog.getCard("card_kiet_suc")
        assertEquals("Kiệt Sức", kietSuc.name)
        assertEquals(Region.SHURIMA, kietSuc.region)
        assertEquals(CardType.SPELL, kietSuc.type)
        assertEquals(1, kietSuc.cost)
        assertEquals(SpellSpeed.BURST, kietSuc.spellSpeed)
        assertEquals(CardEffectType.KIET_SUC, kietSuc.effectType)
        assertEquals(2, kietSuc.effectValue)
        assertEquals(TargetType.UNIT, kietSuc.targeting.targetType)
        assertEquals(TargetSide.ENEMY, kietSuc.targeting.targetSide)
        assertEquals(1, kietSuc.targeting.targetCount)
        assertEquals(Rarity.COMMON, kietSuc.rarity)
        assertTrue(isFullFrameCardArt("card_kiet_suc"))
        assertNotNull(cardPortraitRes("card_kiet_suc"))

        val baoHieu = CardCatalog.getCard("card_xersai_bao_hieu")
        assertEquals("Xer'sai Báo Hiệu", baoHieu.name)
        assertEquals(Region.SHURIMA, baoHieu.region)
        assertEquals(CardType.UNIT, baoHieu.type)
        assertEquals(3, baoHieu.cost)
        assertEquals(2, baoHieu.basePower)
        assertEquals(3, baoHieu.baseHealth)
        assertEquals(setOf(Keyword.LURK), baoHieu.keywords)
        assertEquals("LURKER", baoHieu.resolvedSubtype)
        assertEquals(Rarity.COMMON, baoHieu.rarity)
        assertTrue(isFullFrameCardArt("card_xersai_bao_hieu"))
        assertNotNull(cardPortraitRes("card_xersai_bao_hieu"))

        val catLun = CardCatalog.getCard("card_cat_lun")
        assertEquals("Cát Lún", catLun.name)
        assertEquals(Region.SHURIMA, catLun.region)
        assertEquals(CardType.SPELL, catLun.type)
        assertEquals(3, catLun.cost)
        assertEquals(SpellSpeed.BURST, catLun.spellSpeed)
        assertEquals(setOf(Keyword.ELEMENTAL), catLun.keywords)
        assertEquals(CardEffectType.CAT_LUN, catLun.effectType)
        assertEquals(4, catLun.effectValue)
        assertEquals(TargetType.UNIT, catLun.targeting.targetType)
        assertEquals(TargetSide.ENEMY, catLun.targeting.targetSide)
        assertEquals(2, catLun.targeting.targetCount)
        assertTrue(catLun.targeting.allowFewerTargets)
        assertEquals(Rarity.COMMON, catLun.rarity)
        assertTrue(isFullFrameCardArt("card_cat_lun"))
        assertNotNull(cardPortraitRes("card_cat_lun"))

        val xerxareth = CardCatalog.getCard("card_xerxareth")
        assertEquals("Xerxa'reth, Kẻ Khổng Lồ Đáy Sâu", xerxareth.name)
        assertEquals(Region.SHURIMA, xerxareth.region)
        assertEquals(CardType.UNIT, xerxareth.type)
        assertEquals(5, xerxareth.cost)
        assertEquals(2, xerxareth.basePower)
        assertEquals(6, xerxareth.baseHealth)
        assertEquals(setOf(Keyword.LURK), xerxareth.keywords)
        assertEquals("LURKER", xerxareth.resolvedSubtype)
        assertEquals(Rarity.EPIC, xerxareth.rarity)
        assertTrue(isFullFrameCardArt("card_xerxareth"))
        assertNotNull(cardPortraitRes("card_xerxareth"))

        val mauTrongNuoc = CardCatalog.getCard("card_mau_trong_nuoc")
        assertEquals("Máu Trong Nước", mauTrongNuoc.name)
        assertEquals(Region.BILGEWATER, mauTrongNuoc.region)
        assertEquals(CardType.SPELL, mauTrongNuoc.type)
        assertEquals(5, mauTrongNuoc.cost)
        assertEquals(SpellSpeed.SLOW, mauTrongNuoc.spellSpeed)
        assertEquals(setOf(Keyword.LURK), mauTrongNuoc.keywords)
        assertEquals(CardEffectType.MAU_TRONG_NUOC, mauTrongNuoc.effectType)
        assertEquals(1, mauTrongNuoc.effectValue)
        assertEquals(TargetType.UNIT_OR_NEXUS, mauTrongNuoc.targeting.targetType)
        assertEquals(TargetSide.ANY, mauTrongNuoc.targeting.targetSide)
        assertEquals(1, mauTrongNuoc.targeting.targetCount)
        assertTrue(isFullFrameCardArt("card_mau_trong_nuoc"))
        assertNotNull(cardPortraitRes("card_mau_trong_nuoc"))

        val phaDa = CardCatalog.getCard("card_xersai_pha_da")
        assertEquals("Xer'sai Phá Đá", phaDa.name)
        assertEquals(Region.SHURIMA, phaDa.region)
        assertEquals(CardType.UNIT, phaDa.type)
        assertEquals(6, phaDa.cost)
        assertEquals(3, phaDa.basePower)
        assertEquals(5, phaDa.baseHealth)
        assertEquals(setOf(Keyword.OVERWHELM, Keyword.LURK), phaDa.keywords)
        assertEquals("LURKER", phaDa.resolvedSubtype)
        assertEquals(Rarity.RARE, phaDa.rarity)
        assertTrue(isFullFrameCardArt("card_xersai_pha_da"))
        assertNotNull(cardPortraitRes("card_xersai_pha_da"))

        val quaiSung = CardCatalog.getCard("card_bay_dan_quai_sung")
        assertEquals("Bầy Đàn Quái Sừng", quaiSung.name)
        assertEquals(Region.SHURIMA, quaiSung.region)
        assertEquals(CardType.UNIT, quaiSung.type)
        assertEquals(7, quaiSung.cost)
        assertEquals(6, quaiSung.basePower)
        assertEquals(6, quaiSung.baseHealth)
        assertEquals(setOf(Keyword.FURY), quaiSung.keywords)
        assertTrue(quaiSung.isDragon)
        assertEquals(CardEffectType.BAY_DAN_QUAI_SUNG_PLAY, quaiSung.effectType)
        assertEquals(1, quaiSung.effectValue)
        assertEquals(TargetType.UNIT, quaiSung.targeting.targetType)
        assertEquals(TargetSide.ENEMY, quaiSung.targeting.targetSide)
        assertEquals(2, quaiSung.targeting.targetCount)
        assertTrue(quaiSung.targeting.allowFewerTargets)
        assertEquals(Rarity.COMMON, quaiSung.rarity)
        assertTrue(isFullFrameCardArt("card_bay_dan_quai_sung"))
        assertNotNull(cardPortraitRes("card_bay_dan_quai_sung"))
    }

    @Test
    fun `kiet suc gives -2 power and agitated this round honors spellshield and expires at round end`() {
        val kietSuc1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_kiet_suc"))
        val kietSuc2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_kiet_suc"))
        val enemy = UnitOnBoard(
            instanceId = "e_normal",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val shieldedEnemy = UnitOnBoard(
            instanceId = "e_shield",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )

        var state = baseRekSaiState(enemyBoard = listOf(enemy, shieldedEnemy)).copy(
            playerMana = 4,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(kietSuc1, kietSuc2)
        )

        state = CombatEngine.playCardFromHand(state, kietSuc1.instanceId, targetUnitId = "e_normal")
        val debuffed = state.enemyBoard.first { it.instanceId == "e_normal" }
        assertEquals(2, debuffed.effectivePower)
        assertEquals(2, debuffed.roundPowerDebuff)
        assertTrue(debuffed.keywords.contains(Keyword.AGITATED))

        val inspectDebuffed = CardInspectionHelper.fromBoardUnit(debuffed, state)
        assertEquals(2, inspectDebuffed.effectivePower)
        assertTrue(inspectDebuffed.modifiers.any { it.title == "Giảm Sức Mạnh vòng này" && it.detail == "-2|-0" })

        // SpellShield blocks second Kiệt Sức
        state = CombatEngine.playCardFromHand(state, kietSuc2.instanceId, targetUnitId = "e_shield")
        val postShield = state.enemyBoard.first { it.instanceId == "e_shield" }
        assertFalse(postShield.hasSpellShield)
        assertEquals(4, postShield.effectivePower)
        assertFalse(postShield.keywords.contains(Keyword.AGITATED))

        // Debuff & Agitated expire at Round End
        val nextRound = CombatEngine.advanceToNextRound(state, mutableListOf())
        val recovered = nextRound.enemyBoard.first { it.instanceId == "e_normal" }
        assertEquals(4, recovered.effectivePower)
        assertEquals(0, recovered.roundPowerDebuff)
        assertFalse(recovered.keywords.contains(Keyword.AGITATED))
    }

    @Test
    fun `cat lun debuffs 1 target by 4 or 2 targets by 1 disables positive traits keeps negative ones and restores at round end`() {
        val catLunSingle = RoundEngine.createHandInstance(CardCatalog.getCard("card_cat_lun"))
        val catLunDouble = RoundEngine.createHandInstance(CardCatalog.getCard("card_cat_lun"))
        val e1 = UnitOnBoard(
            instanceId = "e_1",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 5,
            health = 5,
            maxHealth = 5,
            keywords = setOf(
                Keyword.ELUSIVE,
                Keyword.TOUGH,
                Keyword.BARRIER,
                Keyword.DEATHLESS,
                Keyword.IMPACT,
                Keyword.AGITATED,
                Keyword.VULNERABLE
            ),
            hasBarrier = true,
            hasDeathless = true,
            impactStacks = 2
        )
        val e2 = UnitOnBoard(
            instanceId = "e_2",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.OVERWHELM, Keyword.SPELLSHIELD),
            hasSpellShield = true
        )

        // Case A: Single target -> -4|-0 and disables positive traits while keeping AGITATED & VULNERABLE
        var singleState = baseRekSaiState(enemyBoard = listOf(e1)).copy(
            playerMana = 6,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(catLunSingle)
        )
        singleState = CombatEngine.playCardFromHand(singleState, catLunSingle.instanceId, targetUnitId = "e_1")
        val postSingle = singleState.enemyBoard.single()
        assertEquals(1, postSingle.effectivePower)
        assertEquals(4, postSingle.roundPowerDebuff)
        assertFalse(postSingle.keywords.contains(Keyword.ELUSIVE))
        assertFalse(postSingle.keywords.contains(Keyword.TOUGH))
        assertFalse(postSingle.keywords.contains(Keyword.BARRIER))
        assertFalse(postSingle.keywords.contains(Keyword.DEATHLESS))
        assertFalse(postSingle.keywords.contains(Keyword.IMPACT))
        assertFalse(postSingle.hasBarrier)
        assertFalse(postSingle.hasDeathless)
        assertEquals(0, postSingle.impactStacks)
        assertTrue("Negative keywords must remain active", postSingle.keywords.contains(Keyword.AGITATED))
        assertTrue("Negative keywords must remain active", postSingle.keywords.contains(Keyword.VULNERABLE))

        val inspectSingle = CardInspectionHelper.fromBoardUnit(postSingle, singleState)
        assertTrue(inspectSingle.modifiers.any { it.title == "Giảm Sức Mạnh vòng này" && it.detail == "-4|-0" })
        assertTrue(inspectSingle.modifiers.any { it.title.contains("Vô hiệu hóa") })

        // Round end restores positive traits (except Barrier) and resets roundPowerDebuff
        val nextRound = CombatEngine.advanceToNextRound(singleState, mutableListOf())
        val restored = nextRound.enemyBoard.single()
        assertEquals(5, restored.effectivePower)
        assertEquals(0, restored.roundPowerDebuff)
        assertTrue(restored.keywords.contains(Keyword.ELUSIVE))
        assertTrue(restored.keywords.contains(Keyword.TOUGH))
        assertTrue(restored.keywords.contains(Keyword.DEATHLESS))
        assertTrue(restored.hasDeathless)
        assertEquals(2, restored.impactStacks)
        assertFalse("Barrier does not persist across round end", restored.hasBarrier)
        assertFalse(restored.keywords.contains(Keyword.BARRIER))
        assertTrue(nextRound.roundDisabledPositiveTraits.isEmpty())

        // Case B: Two targets -> -1|-0 each; e2's SpellShield blocks Cát Lún on e2 while e1 gets -1|-0
        var doubleState = baseRekSaiState(enemyBoard = listOf(e1, e2)).copy(
            playerMana = 6,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(catLunDouble)
        )
        doubleState = CombatEngine.playCardFromHand(doubleState, catLunDouble.instanceId, targetUnitId = "e_1|e_2")
        val d1 = doubleState.enemyBoard.first { it.instanceId == "e_1" }
        val d2 = doubleState.enemyBoard.first { it.instanceId == "e_2" }
        assertEquals(4, d1.effectivePower)
        assertEquals(1, d1.roundPowerDebuff)
        assertFalse(d1.keywords.contains(Keyword.ELUSIVE))
        assertFalse(d2.hasSpellShield)
        assertEquals(4, d2.effectivePower)
        assertTrue(d2.keywords.contains(Keyword.OVERWHELM))
    }

    @Test
    fun `xersai bao hieu predicts on play for player and enemy summon`() {
        val baoHieuInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_xersai_bao_hieu"))
        val topLurk = RoundEngine.createHandInstance(CardCatalog.getCard("card_xersai_pha_da"))
        val filler1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val filler2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))

        var state = baseRekSaiState().copy(
            playerMana = 5,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(baoHieuInHand),
            playerDrawPile = listOf(filler1, filler2, topLurk)
        )

        state = CombatEngine.playCardFromHand(state, baoHieuInHand.instanceId, rng = Random(7))
        assertTrue(state.playerBoard.any { it.template.id == "card_xersai_bao_hieu" })
        val predict = state.pendingPredictChoice
        assertNotNull("Playing Xer'sai Báo Hiệu should open Predict choice", predict)
        state = CombatEngine.resolvePredictChoice(state, topLurk.instanceId, rng = Random(7))
        assertNull(state.pendingPredictChoice)
        assertEquals("card_xersai_pha_da", state.playerDrawPile.first().template.id)

        // Enemy playing Xer'sai Báo Hiệu predicts LURK/high-cost onto enemyDrawPile top
        val enemyBaoHieu = CardCatalog.getCard("card_xersai_bao_hieu")
        val enemyFiller = CardCatalog.getCard("card_cithria")
        val enemyLurk = CardCatalog.getCard("card_xersai_pha_da")
        var enemyState = baseRekSaiState().copy(
            enemyMana = 5,
            enemyHand = listOf(enemyBaoHieu),
            enemyDrawPile = listOf(enemyFiller, enemyLurk)
        )
        enemyState = SpellResolver.summonEnemyUnitFromPool(
            state = enemyState,
            chosen = enemyBaoHieu,
            spendMana = 3,
            logs = mutableListOf(),
            removeFromHand = true,
            rng = Random(4)
        )
        assertTrue(enemyState.enemyBoard.any { it.template.id == "card_xersai_bao_hieu" })
        assertEquals("card_xersai_pha_da", enemyState.enemyDrawPile.first().id)
    }

    @Test
    fun `xerxareth grants fearsome overwhelm spellshield for round when attacking with 8 plus power`() {
        val xerxarethTmpl = CardCatalog.getCard("card_xerxareth")
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")

        // Case A: Attacking with < 8 power (2 + 4 = 6) does not grant traits
        val lowXerx = UnitOnBoard(
            instanceId = "p_xerx",
            template = xerxarethTmpl,
            ownerIsPlayer = true,
            power = 6,
            health = 6,
            maxHealth = 6,
            keywords = xerxarethTmpl.keywords
        )
        var lowState = baseRekSaiState(
            playerBoard = listOf(lowXerx),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            playerLurkBonus = 4,
            attackingUnitIds = listOf("p_xerx"),
            playerDrawPile = listOf(RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria")))
        )
        lowState = CombatEngine.commitPlayerAttack(lowState)
        val postLow = lowState.playerBoard.single()
        assertEquals(6, postLow.effectivePower)
        assertFalse(postLow.keywords.contains(Keyword.FEARSOME))
        assertFalse(postLow.keywords.contains(Keyword.OVERWHELM))
        assertFalse(postLow.hasSpellShield)

        // Case B: Xerxa'reth at 5 power + Rek'Sai Attack (+1) + Rek'Sai top-deck Lurk (+2) => 8 power triggers!
        val highXerx = UnitOnBoard(
            instanceId = "p_xerx",
            template = xerxarethTmpl,
            ownerIsPlayer = true,
            power = 5,
            health = 6,
            maxHealth = 6,
            keywords = xerxarethTmpl.keywords
        )
        val rekSai = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 6,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        var highState = baseRekSaiState(
            playerBoard = listOf(highXerx, rekSai),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            playerLurkBonus = 3,
            attackingUnitIds = listOf("p_reksai", "p_xerx"),
            playerDrawPile = listOf(RoundEngine.createHandInstance(rekSaiTmpl))
        )
        highState = CombatEngine.commitPlayerAttack(highState)
        val postHigh = highState.playerBoard.first { it.instanceId == "p_xerx" }
        assertTrue(postHigh.effectivePower >= 8)
        assertTrue(postHigh.keywords.contains(Keyword.FEARSOME))
        assertTrue(postHigh.keywords.contains(Keyword.OVERWHELM))
        assertTrue(postHigh.keywords.contains(Keyword.SPELLSHIELD))
        assertTrue(postHigh.hasSpellShield)

        // Round End strips the temporary Fearsome, Overwhelm, SpellShield
        val afterCombat = CombatEngine.finishPlayerAttackCombat(highState)
        val nextRound = CombatEngine.advanceToNextRound(afterCombat, mutableListOf())
        val postRoundXerx = nextRound.playerBoard.first { it.instanceId == "p_xerx" }
        assertFalse(postRoundXerx.keywords.contains(Keyword.FEARSOME))
        assertFalse(postRoundXerx.keywords.contains(Keyword.OVERWHELM))
        assertFalse(postRoundXerx.keywords.contains(Keyword.SPELLSHIELD))
        assertFalse(postRoundXerx.hasSpellShield)
    }

    @Test
    fun `mau trong nuoc deals 1 to unit or nexus then rallies unless blocked by spellshield`() {
        val spell1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_mau_trong_nuoc"))
        val spell2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_mau_trong_nuoc"))
        val spell3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_mau_trong_nuoc"))

        val enemy = UnitOnBoard(
            instanceId = "e_target",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val shieldedEnemy = UnitOnBoard(
            instanceId = "e_shield",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )

        // Case A: Hits unit -> 1 damage + Rallies
        var unitState = baseRekSaiState(enemyBoard = listOf(enemy)).copy(
            playerMana = 5,
            playerHasAttackToken = false,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell1)
        )
        unitState = CombatEngine.playCardFromHand(unitState, spell1.instanceId, targetUnitId = "e_target")
        unitState = CombatEngine.resolveSpellStack(unitState)
        assertEquals(3, unitState.enemyBoard.single().health)
        assertTrue(unitState.playerHasAttackToken)

        // Case B: Hits Enemy Nexus -> 1 damage + Rallies
        var nexusState = baseRekSaiState().copy(
            playerMana = 5,
            enemyNexusHp = 40,
            playerHasAttackToken = false,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell2)
        )
        nexusState = CombatEngine.playCardFromHand(nexusState, spell2.instanceId, targetUnitId = "ENEMY_NEXUS")
        nexusState = CombatEngine.resolveSpellStack(nexusState)
        assertEquals(39, nexusState.enemyNexusHp)
        assertTrue(nexusState.playerHasAttackToken)

        // Case C: SpellShield blocks -> pops SpellShield, 0 damage, does NOT Rally
        var shieldState = baseRekSaiState(enemyBoard = listOf(shieldedEnemy)).copy(
            playerMana = 5,
            playerHasAttackToken = false,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell3)
        )
        shieldState = CombatEngine.playCardFromHand(shieldState, spell3.instanceId, targetUnitId = "e_shield")
        shieldState = CombatEngine.resolveSpellStack(shieldState)
        val postShield = shieldState.enemyBoard.single()
        assertFalse(postShield.hasSpellShield)
        assertEquals(4, postShield.health)
        assertFalse("SpellShield blocking Máu Trong Nước must prevent Rally", shieldState.playerHasAttackToken)
    }

    @Test
    fun `bay dan quai sung play gives -1 power and disables positive traits bypassing spellshield and fury grows on kill`() {
        val quaiSungCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_bay_dan_quai_sung"))
        val e1 = UnitOnBoard(
            instanceId = "e_1",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD, Keyword.TOUGH, Keyword.OVERWHELM),
            hasSpellShield = true
        )
        val e2 = UnitOnBoard(
            instanceId = "e_2",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.ELUSIVE)
        )

        var state = baseRekSaiState(enemyBoard = listOf(e1, e2)).copy(
            playerMana = 7,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(quaiSungCard)
        )
        state = CombatEngine.playCardFromHand(state, quaiSungCard.instanceId, targetUnitId = "e_1|e_2")
        val summoned = state.playerBoard.single { it.template.id == "card_bay_dan_quai_sung" }
        assertEquals(6, summoned.power)
        assertEquals(6, summoned.health)
        assertTrue(summoned.keywords.contains(Keyword.FURY))

        val postE1 = state.enemyBoard.first { it.instanceId == "e_1" }
        val postE2 = state.enemyBoard.first { it.instanceId == "e_2" }
        // Play effect without Skill bypasses SpellShield and disables SpellShield too
        assertEquals(3, postE1.effectivePower)
        assertFalse(postE1.hasSpellShield)
        assertFalse(postE1.keywords.contains(Keyword.SPELLSHIELD))
        assertFalse(postE1.keywords.contains(Keyword.TOUGH))
        assertFalse(postE1.keywords.contains(Keyword.OVERWHELM))

        assertEquals(1, postE2.effectivePower)
        assertFalse(postE2.keywords.contains(Keyword.ELUSIVE))

        // Combat kill by Bầy Đàn Quái Sừng triggers Fury (+1|+1)
        state = state.copy(
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf(summoned.instanceId)
        )
        state = CombatEngine.commitPlayerAttack(state)
        state = state.copy(
            blockPairings = mapOf(summoned.instanceId to "e_2"),
            blockCommitted = true
        )
        state = CombatEngine.finishPlayerAttackCombat(state)
        val postCombat = state.playerBoard.single { it.instanceId == summoned.instanceId }
        assertEquals(7, postCombat.power)
        assertEquals(6, postCombat.health) // took 1 damage from debuffed 1|2 enemy and gained +1|+1 from Fury -> 7|6
    }

    @Test
    fun `reksai 1 star summons xersai hatchling on first predict each round only`() {
        val spell1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val spell2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val spell3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val d1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val d2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
        val d3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai"))

        var state = baseRekSaiState().copy(
            starLevel = 1,
            playerMana = 5,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell1, spell2, spell3),
            playerDrawPile = listOf(d1, d2, d3)
        )

        // 1st Predict in Round 1 -> summons 1 Xer'sai Mới Nở (1|1)
        state = CombatEngine.playCardFromHand(state, spell1.instanceId, rng = Random(11))
        val firstChoiceId = state.pendingPredictChoice!!.candidateInstanceIds.first()
        state = CombatEngine.resolvePredictChoice(state, firstChoiceId, rng = Random(11))
        assertTrue(state.playerPredictTriggeredThisRound)
        assertEquals(1, state.playerBoard.count { it.template.id == "card_xersai_moi_no" })
        val hatchling = state.playerBoard.single()
        assertEquals(1, hatchling.power)
        assertEquals(1, hatchling.health)
        val firstEvent = state.lastPredictSummonEvent
        assertNotNull(firstEvent)
        assertEquals(hatchling.instanceId, firstEvent?.unitInstanceId)
        assertEquals("card_xersai_moi_no", firstEvent?.cardId)
        assertFalse(firstEvent?.isEvolvedStrike == true)

        // 2nd Predict in Round 1 -> does NOT summon another hatchling or emit new event
        state = CombatEngine.playCardFromHand(state, spell2.instanceId, rng = Random(12))
        val secondChoiceId = state.pendingPredictChoice!!.candidateInstanceIds.first()
        state = CombatEngine.resolvePredictChoice(state, secondChoiceId, rng = Random(12))
        assertEquals(1, state.playerBoard.count { it.template.id == "card_xersai_moi_no" })
        assertEquals(firstEvent?.eventId, state.lastPredictSummonEvent?.eventId)

        // Advance to Round 2 -> resets per-round flag; 1st Predict in Round 2 summons another hatchling
        state = CombatEngine.advanceToNextRound(state, mutableListOf(), rng = Random(13))
        assertFalse(state.playerPredictTriggeredThisRound)
        state = CombatEngine.playCardFromHand(
            state.copy(priorityHolder = PriorityHolder.PLAYER),
            spell3.instanceId,
            rng = Random(14)
        )
        val thirdChoiceId = state.pendingPredictChoice!!.candidateInstanceIds.first()
        state = CombatEngine.resolvePredictChoice(state, thirdChoiceId, rng = Random(14))
        assertEquals(2, state.playerBoard.count { it.template.id == "card_xersai_moi_no" })
    }

    @Test
    fun `reksai 2 star grants +0|+1 everywhere and -1 hand cost when xersai ally dies`() {
        val hatchlingTmpl = CardCatalog.getCard("card_xersai_moi_no")
        val baoHieuTmpl = CardCatalog.getCard("card_xersai_bao_hieu")
        val xerxarethTmpl = CardCatalog.getCard("card_xerxareth")

        val dyingHatchling = UnitOnBoard(
            instanceId = "p_h1",
            template = hatchlingTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = hatchlingTmpl.keywords
        )
        val livingHatchling = UnitOnBoard(
            instanceId = "p_h2",
            template = hatchlingTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = hatchlingTmpl.keywords
        )
        val livingXerx = UnitOnBoard(
            instanceId = "p_xerx",
            template = xerxarethTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 6,
            maxHealth = 6,
            keywords = xerxarethTmpl.keywords
        )
        val handHatchling = RoundEngine.createHandInstance(hatchlingTmpl)
        val handBaoHieu = RoundEngine.createHandInstance(baoHieuTmpl)
        val deckHatchling = RoundEngine.createHandInstance(hatchlingTmpl)

        var state = baseRekSaiState(
            playerBoard = listOf(dyingHatchling, livingHatchling, livingXerx)
        ).copy(
            starLevel = 2,
            playerHand = listOf(handHatchling, handBaoHieu),
            playerDrawPile = listOf(deckHatchling)
        )

        // Kill 1 Xer'sai Mới Nở -> matching copies get +0|+1 everywhere and -1 cost in hand
        state = CombatEngine.removeUnit(state, "p_h1", isEnemy = false, logs = mutableListOf())
        assertEquals(1, state.playerXersaiDeathHealthBonuses["card_xersai_moi_no"])
        assertEquals(2, state.playerBoard.first { it.instanceId == "p_h2" }.health)
        assertEquals(2, state.playerBoard.first { it.instanceId == "p_h2" }.maxHealth)
        // Other cards unaffected
        assertEquals(6, state.playerBoard.first { it.instanceId == "p_xerx" }.health)

        val postHandHatchling = state.playerHand.first { it.instanceId == handHatchling.instanceId }
        val postHandBaoHieu = state.playerHand.first { it.instanceId == handBaoHieu.instanceId }
        assertEquals(0, state.effectivePlayCost(postHandHatchling))
        assertEquals(3, state.effectivePlayCost(postHandBaoHieu))

        val inspected = CardInspectionHelper.fromHandCard(postHandHatchling, state)
        assertEquals(2, inspected.effectiveHealth)
        assertEquals(0, inspected.effectiveCost)
        assertTrue(inspected.modifiers.any { it.title.contains("Di Truyền Hư Không") && it.detail == "+0|+1" })

        // Playing deck copy applies the +0|+1 everywhere health bonus on summon (1|2)
        state = state.copy(playerMana = 5, priorityHolder = PriorityHolder.PLAYER)
        state = RoundEngine.drawPlayerCard(state).let { drawnState ->
            val drawnCard = drawnState.playerHand.last()
            CombatEngine.playCardFromHand(drawnState, drawnCard.instanceId)
        }
        val summonedDeckCopy = state.playerBoard.last()
        assertEquals("card_xersai_moi_no", summonedDeckCopy.template.id)
        assertEquals(2, summonedDeckCopy.health)
        assertEquals(2, summonedDeckCopy.maxHealth)

        // Non-Xer'sai ally (Xerxa'reth) dying does NOT trigger 2★
        state = CombatEngine.removeUnit(state, "p_xerx", isEnemy = false, logs = mutableListOf())
        assertNull(state.playerXersaiDeathHealthBonuses["card_xerxareth"])
    }

    @Test
    fun `reksai 3 star predicts once to summon hatchling that strikes weakest and evolves next round if alive`() {
        val spell1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val spell2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_ban_nang_tien_doan"))
        val d1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val d2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai"))

        val strongEnemy = UnitOnBoard(
            instanceId = "e_strong",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val weakEnemy = UnitOnBoard(
            instanceId = "e_weak",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 1,
            health = 3,
            maxHealth = 3,
            keywords = emptySet()
        )

        var state = baseRekSaiState(enemyBoard = listOf(strongEnemy, weakEnemy)).copy(
            starLevel = 3,
            playerMana = 5,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(spell1, spell2),
            playerDrawPile = listOf(d1, d2),
            playerUniqueKeywordsSeen = setOf(
                Keyword.FEARSOME,
                Keyword.LURK,
                Keyword.OVERWHELM,
                Keyword.CHALLENGER
            )
        )

        // 1st Predict -> summons 1 Xer'sai Mới Nở (1|1), strikes weakest enemy (e_weak 3 -> 2 HP)
        state = CombatEngine.playCardFromHand(state, spell1.instanceId, rng = Random(21))
        val choice1 = state.pendingPredictChoice!!.candidateInstanceIds.first()
        state = CombatEngine.resolvePredictChoice(state, choice1, rng = Random(21))
        assertEquals(1, state.playerBoard.count { it.template.id == "card_xersai_moi_no" })
        val hatchling = state.playerBoard.single()
        assertEquals(2, state.enemyBoard.first { it.instanceId == "e_weak" }.health)
        assertEquals(4, state.enemyBoard.first { it.instanceId == "e_strong" }.health)
        assertTrue(state.reksai3StarPendingUnitIds.contains(hatchling.instanceId))
        val evolvedEvent = state.lastPredictSummonEvent
        assertNotNull(evolvedEvent)
        assertEquals(hatchling.instanceId, evolvedEvent?.unitInstanceId)
        assertTrue(evolvedEvent?.isEvolvedStrike == true)
        assertFalse(hatchling.keywords.contains(Keyword.EVOLVE))
        assertFalse(hatchling.keywords.contains(Keyword.BRASH))
        assertFalse(hatchling.keywords.contains(Keyword.QUICK_ATTACK))

        // 2nd Predict in same round does NOT summon or strike again
        state = CombatEngine.playCardFromHand(state, spell2.instanceId, rng = Random(22))
        val choice2 = state.pendingPredictChoice!!.candidateInstanceIds.first()
        state = CombatEngine.resolvePredictChoice(state, choice2, rng = Random(22))
        assertEquals(1, state.playerBoard.count { it.template.id == "card_xersai_moi_no" })
        assertEquals(2, state.enemyBoard.first { it.instanceId == "e_weak" }.health)

        // Surviving to start of next round grants EVOLVE, BRASH, QUICK_ATTACK (and triggers Evolve +2|+2 since 6+ keywords seen!)
        state = CombatEngine.advanceToNextRound(state, mutableListOf(), rng = Random(23))
        val evolved = state.playerBoard.single { it.instanceId == hatchling.instanceId }
        assertTrue(evolved.keywords.contains(Keyword.EVOLVE))
        assertTrue(evolved.keywords.contains(Keyword.BRASH))
        assertTrue(evolved.keywords.contains(Keyword.QUICK_ATTACK))
        assertTrue(evolved.hasEvolveBonusApplied)
        assertEquals(3, evolved.power)
        assertEquals(3, evolved.health)
        assertTrue(state.reksai3StarPendingUnitIds.isEmpty())
    }

    @Test
    fun `reksai 4 5 and 6 star round start hooks grant mana and fleeting spells`() {
        val champ = CardCatalog.getChampion("champ_reksai")
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyMaxHp > 0 }
        val baseRun = com.example.model.RunState(
            runId = "r_reksai",
            championId = "champ_reksai",
            adventureId = adv.id,
            currentNodeId = node.id,
            currentNexusHp = 40,
            maxNexusHp = 40,
            gold = 100,
            rerollsRemaining = 2,
            runDeck = champ.baseDeck
        )
        val sixStarLoadout = com.example.model.ChampionLoadout(championId = "champ_reksai", starLevel = 6)

        var state = RoundEngine.createEncounter(
            runState = baseRun,
            loadout = sixStarLoadout,
            adventure = adv,
            node = node,
            rngSeed = 42L
        )
        // 2★ (+1) + 5★ (+1) + base 1 = 3 starting mana
        assertEquals(3, state.playerMana)
        assertEquals(3, state.playerMaxMana)
        // 4★ Bản Năng Tiên Đoán Phù Du + 6★ Tốc Hành Hư Không Phù Du created at round 1 start
        val predictSpellsR1 = state.playerHand.filter { it.template.id == "card_ban_nang_tien_doan" }
        val voidRushSpellsR1 = state.playerHand.filter { it.template.id == "card_toc_hanh_hu_khong" }
        assertEquals(1, predictSpellsR1.size)
        assertTrue(predictSpellsR1.single().isFleeting)
        assertEquals(1, voidRushSpellsR1.size)
        assertTrue(voidRushSpellsR1.single().isFleeting)

        // Unplayed fleeting spells discard at round end, and fresh ones are created at round 2 start
        state = CombatEngine.advanceToNextRound(state, mutableListOf(), rng = Random(43))
        assertEquals(1, state.playerHand.count { it.template.id == "card_ban_nang_tien_doan" && it.isFleeting })
        assertEquals(1, state.playerHand.count { it.template.id == "card_toc_hanh_hu_khong" && it.isFleeting })
    }

    @Test
    fun `reksai 6 star attack buff triggers only with attacking xersai grants +2|+2 tough overwhelm and preserves lv2 overwhelm`() {
        val rekSaiTmpl = CardCatalog.getCard("card_reksai")
        val hatchlingTmpl = CardCatalog.getCard("card_xersai_moi_no")
        val cithriaTmpl = CardCatalog.getCard("card_cithria")

        // Case A: Rek'Sai attacks WITHOUT a Xer'sai ally -> NO 6★ +2|+2 / Tough / Overwhelm
        val soloRekSai = UnitOnBoard(
            instanceId = "p_reksai_solo",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val cithriaAlly = UnitOnBoard(
            instanceId = "p_cithria",
            template = cithriaTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = cithriaTmpl.keywords
        )
        val benchHatchling = UnitOnBoard(
            instanceId = "p_bench_xersai",
            template = hatchlingTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = hatchlingTmpl.keywords
        )
        var soloState = baseRekSaiState(
            playerBoard = listOf(soloRekSai, cithriaAlly, benchHatchling),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            starLevel = 6,
            attackingUnitIds = listOf("p_reksai_solo", "p_cithria"),
            playerDrawPile = listOf(RoundEngine.createHandInstance(cithriaTmpl))
        )
        soloState = CombatEngine.commitPlayerAttack(soloState)
        val postSoloRekSai = soloState.playerBoard.first { it.instanceId == "p_reksai_solo" }
        assertEquals(4, postSoloRekSai.power) // 3 + 1 attack trigger only
        assertFalse(postSoloRekSai.keywords.contains(Keyword.TOUGH))
        assertFalse(postSoloRekSai.keywords.contains(Keyword.OVERWHELM))

        // Case B: Rek'Sai attacks WITH an attacking Xer'sai (7 + 1 attack = 8 + 2 from 6★ = 10 -> triggers Lv2!)
        val strongRekSai = UnitOnBoard(
            instanceId = "p_reksai",
            template = rekSaiTmpl,
            ownerIsPlayer = true,
            power = 7,
            health = 6,
            maxHealth = 6,
            keywords = rekSaiTmpl.keywords
        )
        val attackingHatchling = UnitOnBoard(
            instanceId = "p_atk_xersai",
            template = hatchlingTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = hatchlingTmpl.keywords
        )
        var teamState = baseRekSaiState(
            playerBoard = listOf(strongRekSai, attackingHatchling, benchHatchling, cithriaAlly),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            starLevel = 6,
            playerLurkBonus = 4,
            attackingUnitIds = listOf("p_reksai", "p_atk_xersai", "p_cithria"),
            playerDrawPile = listOf(RoundEngine.createHandInstance(cithriaTmpl))
        )
        teamState = CombatEngine.commitPlayerAttack(teamState)
        val postRekSai = teamState.playerBoard.first { it.instanceId == "p_reksai" }
        val postAtkXersai = teamState.playerBoard.first { it.instanceId == "p_atk_xersai" }
        val postBenchXersai = teamState.playerBoard.first { it.instanceId == "p_bench_xersai" }
        val postCithria = teamState.playerBoard.first { it.instanceId == "p_cithria" }

        // Rek'Sai: 7 + 1 (Attack Lurk) + 2 (6★) + 1 (Lv2) = 11 power, 6 + 2 (6★) + 1 (Lv2) = 9 health, Tough + Overwhelm, Lv2!
        assertTrue(postRekSai.isLeveledUp)
        assertEquals(11, postRekSai.power)
        assertEquals(9, postRekSai.health)
        assertTrue(postRekSai.keywords.contains(Keyword.TOUGH))
        assertTrue(postRekSai.keywords.contains(Keyword.OVERWHELM))

        // Attacking Xer'sai Mới Nở: 1 + 1 (Attack Lurk) + 2 (6★) = 4 power, 1 + 2 (6★) = 3 health, Tough + Overwhelm
        assertEquals(4, postAtkXersai.power)
        assertEquals(3, postAtkXersai.health)
        assertTrue(postAtkXersai.keywords.contains(Keyword.TOUGH))
        assertTrue(postAtkXersai.keywords.contains(Keyword.OVERWHELM))

        // Bench Xer'sai & attacking Cithria do NOT receive 6★ +2|+2 / Tough / Overwhelm
        assertEquals(2, postBenchXersai.power) // 1 + 1 Attack Lurk only
        assertEquals(1, postBenchXersai.health)
        assertFalse(postBenchXersai.keywords.contains(Keyword.TOUGH))
        assertFalse(postBenchXersai.keywords.contains(Keyword.OVERWHELM))
        assertEquals(2, postCithria.power)
        assertEquals(2, postCithria.health)
        assertFalse(postCithria.keywords.contains(Keyword.OVERWHELM))

        // Round End strips temporary +2|+2 and TOUGH, while Lv2 Rek'Sai KEEPS her permanent OVERWHELM!
        teamState = CombatEngine.finishPlayerAttackCombat(teamState)
        val nextRound = CombatEngine.advanceToNextRound(teamState, mutableListOf())
        val nextRoundRekSai = nextRound.playerBoard.first { it.instanceId == "p_reksai" }
        val nextRoundXersai = nextRound.playerBoard.first { it.instanceId == "p_atk_xersai" }

        assertFalse(nextRoundRekSai.keywords.contains(Keyword.TOUGH))
        assertTrue("Lv2 Rek'Sai must retain permanent Overwhelm after round end", nextRoundRekSai.keywords.contains(Keyword.OVERWHELM))
        assertEquals(9, nextRoundRekSai.power)
        assertEquals(7, nextRoundRekSai.health)

        assertFalse(nextRoundXersai.keywords.contains(Keyword.TOUGH))
        assertFalse(nextRoundXersai.keywords.contains(Keyword.OVERWHELM))
        assertEquals(2, nextRoundXersai.power)
        assertEquals(1, nextRoundXersai.health)

        // Case C: Free Attack with Rek'Sai + Xer'sai also triggers 6★ buff
        var freeAttackState = baseRekSaiState(
            playerBoard = listOf(
                UnitOnBoard(
                    instanceId = "p_reksai_fa",
                    template = rekSaiTmpl,
                    ownerIsPlayer = true,
                    power = 4,
                    health = 6,
                    maxHealth = 6,
                    keywords = rekSaiTmpl.keywords
                ),
                UnitOnBoard(
                    instanceId = "p_xersai_fa",
                    template = hatchlingTmpl,
                    ownerIsPlayer = true,
                    power = 2,
                    health = 1,
                    maxHealth = 1,
                    keywords = hatchlingTmpl.keywords
                )
            )
        ).copy(
            starLevel = 6,
            playerDrawPile = listOf(RoundEngine.createHandInstance(cithriaTmpl))
        )
        freeAttackState = CombatEngine.startFreeAttack(
            state = freeAttackState,
            attackerIds = listOf("p_reksai_fa", "p_xersai_fa"),
            playerIsAttacking = true
        )
        val postFreeRekSai = freeAttackState.playerBoard.first { it.instanceId == "p_reksai_fa" }
        val postFreeXersai = freeAttackState.playerBoard.first { it.instanceId == "p_xersai_fa" }
        assertEquals(7, postFreeRekSai.power) // 4 + 1 (Attack) + 2 (6★)
        assertEquals(8, postFreeRekSai.health)
        assertTrue(postFreeRekSai.keywords.contains(Keyword.TOUGH))
        assertTrue(postFreeRekSai.keywords.contains(Keyword.OVERWHELM))
        assertEquals(5, postFreeXersai.power) // 2 + 1 (Attack) + 2 (6★)
        assertEquals(3, postFreeXersai.health)
        assertTrue(postFreeXersai.keywords.contains(Keyword.TOUGH))
        assertTrue(postFreeXersai.keywords.contains(Keyword.OVERWHELM))
    }

    @Test
    fun `reksai level 20 deck items attach 6 common and 3 rare items excluding reksai and trigger in combat`() {
        val champ = CardCatalog.getChampion("champ_reksai")

        // Lv.19 must have no bonus items (must NOT fall back to generic Lv10/Lv20 items)
        val lv19Deck = CardCatalog.applyLevelDeckItems("champ_reksai", champ.baseDeck, championLevel = 19)
        assertTrue(lv19Deck.all { it.attachedItemIds.isEmpty() })

        // Lv.20 must keep Rek'Sai empty and populate all 8 other cards with 6 Common + 3 Rare items
        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_reksai", champ.baseDeck, championLevel = 20)
        val byCardId = lv20Deck.associateBy { it.cardId }
        assertTrue(byCardId.getValue("card_reksai").attachedItemIds.isEmpty())
        assertEquals(listOf("item_common_pickaxe"), byCardId.getValue("card_xersai_moi_no").attachedItemIds)
        assertEquals(listOf("item_elixir_of_skill"), byCardId.getValue("card_kiet_suc").attachedItemIds)
        assertEquals(listOf("item_common_locket_iron_solari"), byCardId.getValue("card_xersai_bao_hieu").attachedItemIds)
        assertEquals(
            listOf("item_mana_potion_cost", "item_may_quet_oracle"),
            byCardId.getValue("card_cat_lun").attachedItemIds
        )
        assertEquals(listOf("item_phage"), byCardId.getValue("card_xerxareth").attachedItemIds)
        assertEquals(listOf("item_tear_of_the_goddess"), byCardId.getValue("card_mau_trong_nuoc").attachedItemIds)
        assertEquals(listOf("item_nomads_medallion_rare"), byCardId.getValue("card_xersai_pha_da").attachedItemIds)
        assertEquals(listOf("item_common_ancient_coin"), byCardId.getValue("card_bay_dan_quai_sung").attachedItemIds)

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

        val hatchlingHand = handFromEntry(byCardId.getValue("card_xersai_moi_no"))
        val exhaustHand = handFromEntry(byCardId.getValue("card_kiet_suc"))
        val callerHand = handFromEntry(byCardId.getValue("card_xersai_bao_hieu"))
        val quicksandHand = handFromEntry(byCardId.getValue("card_cat_lun"))
        val xerxarethHand = handFromEntry(byCardId.getValue("card_xerxareth"))
        val bloodHand = handFromEntry(byCardId.getValue("card_mau_trong_nuoc"))
        val crusherHand = handFromEntry(byCardId.getValue("card_xersai_pha_da"))
        val hornedHand = handFromEntry(byCardId.getValue("card_bay_dan_quai_sung"))

        val enemy = UnitOnBoard(
            instanceId = "e_bear",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 5,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.TOUGH)
        )
        val draw1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_cithria"))
        val draw2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_reksai"))
        val draw3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_xersai_moi_no"))

        var s = baseRekSaiState(enemyBoard = listOf(enemy)).copy(
            starLevel = 1,
            playerMana = 10,
            playerSpellMana = 3,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(hatchlingHand, exhaustHand, callerHand, quicksandHand, xerxarethHand, bloodHand, crusherHand, hornedHand),
            playerDrawPile = listOf(draw1, draw2, draw3)
        )

        // Cost reductions apply cleanly
        assertEquals(2, s.effectivePlayCost(quicksandHand))
        assertEquals(3, s.effectivePlayCost(bloodHand))
        assertEquals(4, s.effectivePlayCost(crusherHand))
        assertEquals(6, s.effectivePlayCost(hornedHand))

        // Play Xer'sai Mới Nở -> 3|1 (+2|+0 from Pickaxe)
        s = CombatEngine.playCardFromHand(s, hatchlingHand.instanceId, rng = Random(30))
        val hatchlingBoard = s.playerBoard.first { it.template.id == "card_xersai_moi_no" }
        assertEquals(3, hatchlingBoard.power)
        assertEquals(1, hatchlingBoard.health)

        // Play Kiệt Sức -> draws 1 card from Thuốc Tinh Thông (hand 7 -> 6 -> 7)
        val handBeforeExhaust = s.playerHand.size
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10), exhaustHand.instanceId, targetUnitId = "e_bear", rng = Random(31))
        assertEquals(handBeforeExhaust, s.playerHand.size)
        assertEquals(3, s.enemyBoard.first { it.instanceId == "e_bear" }.effectivePower)

        // Play Cát Lún (2 mana) -> debuffs enemy & triggers Máy Quét Oracle Predict -> resolves 1★ Hatchling summon!
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10), quicksandHand.instanceId, targetUnitId = "e_bear", rng = Random(32))
        val predict = requireNotNull(s.pendingPredictChoice) {
            "Cát Lún with Máy Quét Oracle must open Predict choice"
        }
        s = CombatEngine.resolvePredictChoice(s, predict.candidateInstanceIds.first(), rng = Random(32))
        assertTrue(s.playerPredictTriggeredThisRound)
        assertEquals(2, s.playerBoard.count { it.template.id == "card_xersai_moi_no" })

        // Play Xer'sai Báo Hiệu -> enters as 2|3 with Barrier (Locket of the Iron Solari)
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10), callerHand.instanceId, rng = Random(33))
        if (s.pendingPredictChoice != null) {
            s = CombatEngine.resolvePredictChoice(s, s.pendingPredictChoice!!.candidateInstanceIds.first(), rng = Random(33))
        }
        val callerBoard = s.playerBoard.first { it.template.id == "card_xersai_bao_hieu" }
        assertEquals(2, callerBoard.power)
        assertEquals(3, callerBoard.health)
        assertTrue(callerBoard.hasBarrier)

        // Play Xerxa'reth -> enters as 4|8 (+2|+2 from Phage)
        s = CombatEngine.playCardFromHand(s.copy(priorityHolder = PriorityHolder.PLAYER, playerMana = 10), xerxarethHand.instanceId, rng = Random(34))
        val xerxBoard = s.playerBoard.first { it.template.id == "card_xerxareth" }
        assertEquals(4, xerxBoard.power)
        assertEquals(8, xerxBoard.health)
    }

    @Test
    fun `reksai constellation bonus stars grant lurker subtype farsight keywords and lurk sustain`() {
        val champ = CardCatalog.getChampion("champ_reksai")
        val allNodeIds = champ.constellationNodes.map { it.id }
        val fullDeck = CardCatalog.applyLevelDeckItems(
            championId = "champ_reksai",
            baseDeck = champ.baseDeck,
            championLevel = 20,
            unlockedConstellationNodes = allNodeIds
        )
        val byCardId = fullDeck.associateBy { it.cardId }

        assertEquals(
            listOf("item_common_ancient_coin", "item_mariners_ruse"),
            byCardId.getValue("card_bay_dan_quai_sung").attachedItemIds
        )
        assertEquals(
            listOf("item_common_locket_iron_solari", "item_farsight"),
            byCardId.getValue("card_xersai_bao_hieu").attachedItemIds
        )
        assertEquals(
            listOf("item_nomads_medallion_rare", "item_dao_dung_do"),
            byCardId.getValue("card_xersai_pha_da").attachedItemIds
        )
        assertEquals(
            listOf("item_common_pickaxe", "item_common_skirmishers_sabre"),
            byCardId.getValue("card_xersai_moi_no").attachedItemIds
        )

        // 1. Mariner's Ruse makes Bầy Đàn Quái Sừng both a LURKER & LURK top-deck trigger
        val quaiSungItems = byCardId.getValue("card_bay_dan_quai_sung").attachedItemIds.map { CardCatalog.getItem(it) }
        val quaiSungHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_bay_dan_quai_sung")).copy(
            attachedItems = quaiSungItems,
            effectiveCost = 6,
            bonusPower = quaiSungItems.sumOf { it.bonusPower },
            bonusHealth = quaiSungItems.sumOf { it.bonusHealth },
            extraKeywords = quaiSungItems.flatMap { it.allGrantedKeywords }.toSet()
        )
        assertTrue(quaiSungHand.isLurker())

        val cithriaAlly = UnitOnBoard(
            instanceId = "p_cithria",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val crusherItems = byCardId.getValue("card_xersai_pha_da").attachedItemIds.map { CardCatalog.getItem(it) }
        val crusherUnit = UnitOnBoard(
            instanceId = "p_crusher",
            template = CardCatalog.getCard("card_xersai_pha_da"),
            ownerIsPlayer = true,
            power = 3,
            health = 5,
            maxHealth = 5,
            keywords = CardCatalog.getCard("card_xersai_pha_da").keywords + crusherItems.flatMap { it.allGrantedKeywords },
            attachedItems = crusherItems
        )
        assertTrue(crusherUnit.keywords.contains(Keyword.CHALLENGER))

        var combatState = baseRekSaiState(
            playerBoard = listOf(crusherUnit, cithriaAlly),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(
            playerNexusHp = 35,
            playerMaxHp = 40,
            unlockedConstellationNodes = allNodeIds.toSet(),
            attackingUnitIds = listOf("p_crusher"),
            playerHand = listOf(quaiSungHand),
            playerDrawPile = listOf(quaiSungHand)
        )

        combatState = CombatEngine.commitPlayerAttack(combatState)
        assertTrue(combatState.playerLurkTriggeredThisRound)
        assertEquals(1, combatState.playerLurkBonus)
        // Bonus Star 3: healed 2 Nexus HP (35 -> 37) and granted +0|+1 to Lurker on board (5 -> 6 HP), not Cithria
        assertEquals(37, combatState.playerNexusHp)
        val postCrusher = combatState.playerBoard.first { it.instanceId == "p_crusher" }
        assertEquals(4, postCrusher.power)
        assertEquals(6, postCrusher.health)
        assertEquals(6, postCrusher.maxHealth)
        val postCithria = combatState.playerBoard.first { it.instanceId == "p_cithria" }
        assertEquals(2, postCithria.power)
        assertEquals(2, postCithria.health)

        // Playing Bầy Đàn Quái Sừng inherits playerLurkBonus (+1) + Mariner's Ruse (+1|+1) -> 8|7 Lurker
        combatState = CombatEngine.finishPlayerAttackCombat(combatState)
        combatState = CombatEngine.playCardFromHand(
            combatState.copy(phase = CombatPhase.MAIN_ACTION_PHASE, priorityHolder = PriorityHolder.PLAYER, playerMana = 10),
            quaiSungHand.instanceId
        )
        val quaiSungBoard = combatState.playerBoard.first { it.template.id == "card_bay_dan_quai_sung" }
        assertTrue(quaiSungBoard.isLurker())
        assertTrue(quaiSungBoard.keywords.contains(Keyword.LURK))
        assertEquals(8, quaiSungBoard.power)
        assertEquals(7, quaiSungBoard.health)

        // 2. Farsight on Xer'sai Báo Hiệu draws it in opening hand during createEncounter
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyMaxHp > 0 }
        val encounter = RoundEngine.createEncounter(
            runState = com.example.model.RunState(
                runId = "r_reksai_bonus",
                championId = "champ_reksai",
                adventureId = adv.id,
                currentNodeId = node.id,
                currentNexusHp = 40,
                maxNexusHp = 40,
                gold = 100,
                rerollsRemaining = 2,
                runDeck = fullDeck
            ),
            loadout = com.example.model.ChampionLoadout(
                championId = "champ_reksai",
                starLevel = 1,
                championLevel = 20,
                unlockedConstellationNodes = allNodeIds
            ),
            adventure = adv,
            node = node,
            rngSeed = 55L
        )
        assertTrue(
            "Xer'sai Báo Hiệu with Farsight must appear in opening hand",
            encounter.playerHand.any { it.template.id == "card_xersai_bao_hieu" }
        )
    }
}

