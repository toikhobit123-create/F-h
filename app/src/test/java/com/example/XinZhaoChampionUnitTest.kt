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
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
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
import kotlin.random.Random

class XinZhaoChampionUnitTest {

    private fun baseXinState(
        starLevel: Int = 0,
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
            starLevel = starLevel,
            round = 1,
            playerMaxMana = 10,
            playerSpellMana = playerSpellMana,
            playerNexusHp = 50,
            playerMaxHp = 50,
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
    fun `xin zhao catalog cards portraits and constellation star powers match spec`() {
        val champ = CardCatalog.getChampion("champ_xin_zhao")
        assertEquals("Xin Zhao", champ.name)
        assertEquals(Region.DEMACIA, champ.region)
        assertEquals("card_xin_zhao", champ.cardId)
        assertEquals(6, champ.starPowers.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), champ.starPowers.map { it.starLevel })
        assertEquals("Mũi Giáo Tiên Phong", champ.starPowers[0].title)
        assertEquals("Bản Lĩnh Đấu Sĩ", champ.starPowers[1].title)
        assertEquals("Mũi Giáo Tiên Phong II", champ.starPowers[2].title)
        assertEquals("Thương Thế Phá Trận", champ.starPowers[3].title)
        assertEquals("Dòng Chảy Mana", champ.starPowers[4].title)
        assertEquals("Bán Nguyệt Quét Ngang", champ.starPowers[5].title)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })

        val xinCard = CardCatalog.getCard("card_xin_zhao")
        assertEquals(4, xinCard.cost)
        assertEquals(4, xinCard.basePower)
        assertEquals(5, xinCard.baseHealth)
        assertEquals(setOf(Keyword.CHALLENGER), xinCard.keywords)
        assertEquals("ELITE", xinCard.resolvedSubtype)
        assertEquals(listOf(Region.DEMACIA, Region.IONIA), xinCard.allRegions)
        assertEquals(2, xinCard.levelUpPowerBonus)
        assertEquals(1, xinCard.levelUpHealthBonus)
        assertEquals("card_xin_zhao_spell_1", CardCatalog.championSpellIdFor("card_xin_zhao"))

        val s1 = CardCatalog.getCard("card_xin_zhao_spell_1")
        assertEquals(3, s1.cost)
        assertEquals(SpellSpeed.SLOW, s1.spellSpeed)
        assertEquals(CardEffectType.XIN_ZHAO_SPELL_STAGE_1, s1.effectType)

        val s2 = CardCatalog.getCard("card_xin_zhao_spell_2")
        assertEquals(0, s2.cost)
        assertEquals(SpellSpeed.FAST, s2.spellSpeed)
        assertEquals(CardEffectType.XIN_ZHAO_SPELL_STAGE_2, s2.effectType)

        val s3 = CardCatalog.getCard("card_xin_zhao_spell_3")
        assertEquals(0, s3.cost)
        assertEquals(SpellSpeed.BURST, s3.spellSpeed)
        assertEquals(CardEffectType.XIN_ZHAO_SPELL_STAGE_3, s3.effectType)

        val spear = CardCatalog.getCard("card_truong_thuong_dung_cam")
        assertEquals(CardType.EQUIPMENT, spear.type)
        assertEquals(0, spear.cost)
        assertEquals(1, spear.basePower)
        assertEquals(2, spear.baseHealth)
        assertEquals(setOf(Keyword.CHALLENGER), spear.keywords)

        val skill4 = CardCatalog.getCard("skill_xin_zhao_4star")
        assertEquals(SpellSpeed.SKILL, skill4.spellSpeed)
        assertEquals(CardEffectType.XIN_ZHAO_SKILL_4STAR, skill4.effectType)

        val lv1Res = championPortraitRes("champ_xin_zhao")
        val cardLv1Res = championPortraitRes("card_xin_zhao", isLeveledUp = false)
        val cardLv2Res = championPortraitRes("card_xin_zhao", isLeveledUp = true)
        val spellRes = cardPortraitRes("card_xin_zhao_spell_1")
        val spearRes = cardPortraitRes("card_truong_thuong_dung_cam")
        val skillRes = cardPortraitRes("skill_xin_zhao_4star")
        assertNotNull(lv1Res)
        assertEquals(lv1Res, cardLv1Res)
        assertNotNull(cardLv2Res)
        assertNotNull(spellRes)
        assertNotNull(spearRes)
        assertNotNull(skillRes)
        assertEquals(5, setOf(cardLv1Res, cardLv2Res, spellRes, spearRes, skillRes).size)
        assertTrue(isFullFrameCardArt("card_xin_zhao"))
        assertTrue(isFullFrameCardArt("card_xin_zhao_spell_1"))
        assertTrue(isFullFrameCardArt("card_truong_thuong_dung_cam"))
        assertTrue(isFullFrameCardArt("skill_xin_zhao_4star"))
    }

    @Test
    fun `xin zhao levels up after challenging 3 enemies and gains lv2 keywords plus challenge and kill buffs`() {
        val xinTmpl = CardCatalog.getCard("card_xin_zhao")
        val enemyTmpl = CardCatalog.getCard("card_cithria")
        var state = baseXinState(
            playerBoard = listOf(
                UnitOnBoard("u_xin", xinTmpl, true, 4, 5, 5, setOf(Keyword.CHALLENGER))
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_1", enemyTmpl, false, 1, 2, 2, emptySet()),
                UnitOnBoard("e_2", enemyTmpl, false, 1, 2, 2, emptySet()),
                UnitOnBoard("e_3", enemyTmpl, false, 1, 10, 10, emptySet()),
                UnitOnBoard("e_4", enemyTmpl, false, 1, 2, 2, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        )

        // Attack 1 WITHOUT challenging -> progress must remain 0
        state = state.copy(attackingUnitIds = listOf("u_xin"))
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(1))
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(1))
        assertEquals(0, state.playerBoard.find { it.instanceId == "u_xin" }?.levelProgress)
        assertFalse(state.playerBoard.find { it.instanceId == "u_xin" }?.isLeveledUp ?: true)

        // Challenge 1 -> 1/3
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_1")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(2))
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(2))
        assertEquals(1, state.playerBoard.find { it.instanceId == "u_xin" }?.levelProgress)
        assertFalse(state.playerBoard.find { it.instanceId == "u_xin" }?.isLeveledUp ?: true)

        // Challenge 2 -> 2/3
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_2")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(3))
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(3))
        assertEquals(2, state.playerBoard.find { it.instanceId == "u_xin" }?.levelProgress)
        assertFalse(state.playerBoard.find { it.instanceId == "u_xin" }?.isLeveledUp ?: true)

        // Challenge 3 -> Levels Up to Lv2 (6|6 Overwhelm, Challenger, Quick Attack)!
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_3")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(4))
        val lv2Commit = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertTrue(lv2Commit.isLeveledUp)
        assertEquals(6, lv2Commit.power)
        assertEquals(6, lv2Commit.maxHealth)
        assertTrue(lv2Commit.keywords.containsAll(setOf(Keyword.OVERWHELM, Keyword.CHALLENGER, Keyword.QUICK_ATTACK)))
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(4))

        // Challenge 4 (already Lv2, vs 1|2 e_4): gains +1|+1 temp (7|7), kills e_4 -> gains +1|+1 perm (8|8) -> temp expires at round end -> 7|7 permanent!
        state = state.copy(
            playerHasAttackToken = true,
            priorityHolder = PriorityHolder.PLAYER,
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_4")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(5))
        val duringChallenge = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertEquals(7, duringChallenge.power)
        assertEquals(7, duringChallenge.maxHealth)
        assertEquals(4, duringChallenge.health) // 5 - 1 - 1 + 1(lvUp) - 1 + 1(temp) = 4

        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(5))
        val afterKill = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertEquals(8, afterKill.power)
        assertEquals(8, afterKill.maxHealth)
        assertEquals(5, afterKill.health) // Quick Attack kills e_4 without taking dmg, +1 perm HP

        val logs = mutableListOf<String>()
        state = RoundEngine.advanceToNextRound(state, logs, Random(6))
        val nextRoundXin = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertEquals(7, nextRoundXin.power)
        assertEquals(7, nextRoundXin.maxHealth)
        assertEquals(5, nextRoundXin.health)
    }

    @Test
    fun `three stage champion spell casts 3 separate spells dealing 1 dmg then 2 dmg then stun`() {
        val enemyTmpl = CardCatalog.getCard("card_badgerbear")
        val spell1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_xin_zhao_spell_1"))
        var state = baseXinState(
            enemyBoard = listOf(
                UnitOnBoard("e_1", enemyTmpl, false, 4, 6, 6, emptySet()),
                UnitOnBoard("e_shield", enemyTmpl, false, 4, 6, 6, setOf(Keyword.SPELLSHIELD), hasSpellShield = true)
            ),
            playerMana = 4,
            playerSpellMana = 0
        ).copy(playerHand = listOf(spell1))

        // Cast Stage 1 (3 mana Slow -> 1 dmg to e_1, creates Stage 2 in hand, shuffles Xin Zhao into deck)
        val deckBefore = state.playerDrawPile.size
        state = SpellResolver.playCardFromHand(state, spell1.instanceId, targetUnitId = "e_1", rng = Random(1))
        state = SpellResolver.resolveSpellStack(state, Random(1))
        assertEquals(1, state.playerMana) // 4 - 3 = 1 mana left
        assertEquals(5, state.enemyBoard.find { it.instanceId == "e_1" }?.health)
        assertEquals(deckBefore + 1, state.playerDrawPile.size)
        assertTrue(state.playerDrawPile.any { it.template.id == "card_xin_zhao" })
        val stage2 = state.playerHand.find { it.template.id == "card_xin_zhao_spell_2" }
        assertNotNull(stage2)
        assertEquals(0, state.effectivePlayCost(stage2!!))

        // Cast Stage 2 (0 mana Fast -> 2 dmg to e_1, creates Stage 3 in hand)
        state = state.copy(priorityHolder = PriorityHolder.PLAYER)
        state = SpellResolver.playCardFromHand(state, stage2.instanceId, targetUnitId = "e_1", rng = Random(2))
        state = SpellResolver.resolveSpellStack(state, Random(2))
        assertEquals(1, state.playerMana) // still 1 mana
        assertEquals(3, state.enemyBoard.find { it.instanceId == "e_1" }?.health)
        val stage3 = state.playerHand.find { it.template.id == "card_xin_zhao_spell_3" }
        assertNotNull(stage3)
        assertEquals(0, state.effectivePlayCost(stage3!!))

        // Cast Stage 3 (0 mana Burst -> Stun e_1 immediately without using spell stack)
        state = state.copy(priorityHolder = PriorityHolder.PLAYER)
        state = SpellResolver.playCardFromHand(state, stage3.instanceId, targetUnitId = "e_1", rng = Random(3))
        assertTrue(state.spellStack.isEmpty())
        assertTrue(state.enemyBoard.find { it.instanceId == "e_1" }?.isStunned == true)
        assertEquals(3, state.playerSpellsPlayedThisRound)

        // Stage 3 respects SpellShield
        val extraStage3 = RoundEngine.createHandInstance(CardCatalog.getCard("card_xin_zhao_spell_3"))
        state = state.copy(playerHand = state.playerHand + extraStage3, priorityHolder = PriorityHolder.PLAYER)
        state = SpellResolver.playCardFromHand(state, extraStage3.instanceId, targetUnitId = "e_shield", rng = Random(4))
        val shieldEnemy = state.enemyBoard.find { it.instanceId == "e_shield" }!!
        assertFalse(shieldEnemy.isStunned)
        assertFalse(shieldEnemy.hasSpellShield)
    }

    @Test
    fun `1 star grants quick attack and 3 star grants double attack to quick attack allies plus unique spear`() {
        val badger = RoundEngine.createHandInstance(CardCatalog.getCard("card_badgerbear"))
        val xin = RoundEngine.createHandInstance(CardCatalog.getCard("card_xin_zhao"))

        // 1★: Badgerbear (no Quick Attack) gains QUICK_ATTACK
        var state1 = baseXinState(starLevel = 1).copy(playerHand = listOf(badger))
        state1 = SpellResolver.playCardFromHand(state1, badger.instanceId, rng = Random(1))
        val b1 = state1.playerBoard.first()
        assertTrue(b1.keywords.contains(Keyword.QUICK_ATTACK))
        assertFalse(b1.keywords.contains(Keyword.DOUBLE_ATTACK))

        // 3★ via createEncounter: +1 mana milestone, creates 1 unique Trường Thương Dũng Cảm
        val champ = CardCatalog.getChampion("champ_xin_zhao")
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyMaxHp > 0 }
        val baseRun = com.example.model.RunState(
            runId = "r_xin",
            championId = "champ_xin_zhao",
            adventureId = adv.id,
            currentNodeId = node.id,
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            runDeck = champ.baseDeck
        )
        val threeStarLoadout = com.example.model.ChampionLoadout(championId = "champ_xin_zhao", starLevel = 3)
        val fiveStarLoadout = com.example.model.ChampionLoadout(championId = "champ_xin_zhao", starLevel = 5)
        assertEquals(3, RoundEngine.createEncounter(baseRun, fiveStarLoadout, adv, node, Random(42)).playerMaxMana)

        var encounter = RoundEngine.createEncounter(
            runState = baseRun,
            loadout = threeStarLoadout,
            adventure = adv,
            node = node,
            rng = Random(42)
        )
        assertEquals(2, encounter.playerMana) // 1 base + 1 from 2★
        assertEquals(1, encounter.playerHand.count { it.template.id == "card_truong_thuong_dung_cam" })

        // Verify unique: round 2 hook doesn't duplicate Trường Thương Dũng Cảm
        encounter = RoundEngine.advanceToNextRound(encounter, mutableListOf(), Random(43))
        assertEquals(1, encounter.playerHand.count { it.template.id == "card_truong_thuong_dung_cam" })

        // 3★: unit with native QUICK_ATTACK (Ren Hắc Đao) or Lv2 Xin Zhao gains DOUBLE_ATTACK on summon
        val ren = RoundEngine.createHandInstance(CardCatalog.getCard("card_ren_hac_dao"))
        var state3 = baseXinState(starLevel = 3).copy(
            playerHand = listOf(ren, xin),
            leveledUpPlayerChampionIds = setOf("card_xin_zhao")
        )
        state3 = SpellResolver.playCardFromHand(state3, ren.instanceId, rng = Random(2))
        assertTrue(state3.playerBoard.first().keywords.contains(Keyword.DOUBLE_ATTACK))

        state3 = state3.copy(priorityHolder = PriorityHolder.PLAYER)
        state3 = SpellResolver.playCardFromHand(state3, xin.instanceId, rng = Random(3))
        val summonedLv2Xin = state3.playerBoard.find { it.template.id == "card_xin_zhao" }!!
        assertTrue(summonedLv2Xin.keywords.contains(Keyword.DOUBLE_ATTACK))
    }

    @Test
    fun `2 star grants tough on damage survive and +1|+0 full heal on kill, plus spear +2 max hp and return to hand on death`() {
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val enemyTmpl = CardCatalog.getCard("card_cithria")
        val spear = RoundEngine.createHandInstance(CardCatalog.getCard("card_truong_thuong_dung_cam"))

        var state = baseXinState(
            starLevel = 3,
            playerBoard = listOf(
                UnitOnBoard("u_bear", bearTmpl, true, 4, 6, 6, emptySet())
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_weak", enemyTmpl, false, 2, 2, 2, emptySet()),
                UnitOnBoard("e_killer", bearTmpl, false, 20, 10, 10, emptySet())
            )
        ).copy(playerHand = listOf(spear))

        // Equip Trường Thương Dũng Cảm (+1|+2, Challenger) -> Bear becomes 5|8
        state = SpellResolver.playCardFromHand(state, spear.instanceId, targetUnitId = "u_bear", rng = Random(1))
        val equippedBear = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(5, equippedBear.power)
        assertEquals(8, equippedBear.maxHealth)
        assertTrue(equippedBear.keywords.contains(Keyword.CHALLENGER))

        // Take 3 damage and survive -> drops to 5|5/8 and gains TOUGH from 2★!
        val logs = mutableListOf<String>()
        state = CombatResolutionEngine.damageUnit(state, "u_bear", isEnemy = false, damage = 3, logs = logs)
        val hurtBear = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(5, hurtBear.health)
        assertTrue(hurtBear.keywords.contains(Keyword.TOUGH))

        // Strike & kill e_weak -> Spear grants +2 maxHp (to 10) AND 2★ grants +1|+0 (to 6) & heals to full HP (10)!
        state = CombatResolutionEngine.performNonCombatStrike(
            state = state,
            strikerId = "u_bear",
            strikerIsPlayer = true,
            targetId = "e_weak",
            targetIsEnemy = true,
            logs = logs
        )
        val postKillBear = state.playerBoard.find { it.instanceId == "u_bear" }!!
        assertEquals(6, postKillBear.power)
        assertEquals(10, postKillBear.maxHealth)
        assertEquals(10, postKillBear.health)

        // Bear dies -> Trường Thương Dũng Cảm returns to hand!
        state = CombatResolutionEngine.damageUnit(state, "u_bear", isEnemy = false, damage = 20, logs = logs)
        assertTrue(state.playerBoard.none { it.instanceId == "u_bear" })
        assertTrue(state.playerHand.any { it.template.id == "card_truong_thuong_dung_cam" })
    }

    @Test
    fun `4 star skill triggers on xin zhao damage, deals 3 to challenged and 2 to random, scales with skill relics`() {
        val xinTmpl = CardCatalog.getCard("card_xin_zhao")
        val enemyTmpl = CardCatalog.getCard("card_badgerbear")
        val ludenRelic = CardCatalog.relics.first { it.id == "R0017" } // +1 Spell & Skill damage

        var state = baseXinState(
            starLevel = 4,
            playerBoard = listOf(
                UnitOnBoard("u_xin", xinTmpl, true, 4, 8, 8, setOf(Keyword.CHALLENGER))
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_challenged", enemyTmpl, false, 2, 10, 10, emptySet()),
                UnitOnBoard("e_other", enemyTmpl, false, 2, 10, 10, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(equippedRelics = listOf(ludenRelic))

        // Challenge e_challenged (10 HP). Combat deals 4 -> 6 HP.
        // 4★ Skill (with Luden +1): deals 3+1 = 4 to challenged (6 -> 2 HP) AND 2+1 = 3 to random enemy!
        state = state.copy(
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_challenged")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(7))
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(7))

        val totalDamageTakenByChallenged = 10 - (state.enemyBoard.find { it.instanceId == "e_challenged" }?.health ?: 0)
        val totalDamageTakenByOther = 10 - (state.enemyBoard.find { it.instanceId == "e_other" }?.health ?: 0)
        // Total damage across board = 4 (combat) + 4 (skill challenged) + 3 (skill random) = 11!
        assertEquals(11, totalDamageTakenByChallenged + totalDamageTakenByOther)
        assertTrue(totalDamageTakenByChallenged >= 8) // 4 combat + 4 skill
    }

    @Test
    fun `6 star stuns all enemies on xin zhao attack except 1 challenged or blocking enemy and respects spellshield`() {
        val xinTmpl = CardCatalog.getCard("card_xin_zhao")
        val enemyTmpl = CardCatalog.getCard("card_badgerbear")

        var state = baseXinState(
            starLevel = 6,
            playerBoard = listOf(
                UnitOnBoard("u_xin", xinTmpl, true, 4, 5, 5, setOf(Keyword.CHALLENGER))
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_challenged", enemyTmpl, false, 3, 5, 5, emptySet()),
                UnitOnBoard("e_normal", enemyTmpl, false, 4, 5, 5, emptySet()),
                UnitOnBoard("e_shield", enemyTmpl, false, 4, 5, 5, setOf(Keyword.SPELLSHIELD), hasSpellShield = true)
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        )

        state = state.copy(
            attackingUnitIds = listOf("u_xin"),
            challengedPairings = mapOf("u_xin" to "e_challenged")
        )
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(10))

        // e_challenged spared, e_normal stunned, e_shield pops SpellShield and avoids stun!
        assertFalse(state.enemyBoard.find { it.instanceId == "e_challenged" }!!.isStunned)
        assertTrue(state.enemyBoard.find { it.instanceId == "e_normal" }!!.isStunned)
        val shielded = state.enemyBoard.find { it.instanceId == "e_shield" }!!
        assertFalse(shielded.isStunned)
        assertFalse(shielded.hasSpellShield)

        // When unchallenged, still leaves exactly 1 enemy un-stunned and stuns the other(s)
        var unchallengedState = baseXinState(
            starLevel = 6,
            playerBoard = listOf(
                UnitOnBoard("u_xin", xinTmpl, true, 4, 5, 5, setOf(Keyword.CHALLENGER))
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_1", enemyTmpl, false, 2, 4, 4, emptySet()),
                UnitOnBoard("e_2", enemyTmpl, false, 5, 6, 6, emptySet()),
                UnitOnBoard("e_3", enemyTmpl, false, 3, 4, 4, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(attackingUnitIds = listOf("u_xin"))

        unchallengedState = CombatResolutionEngine.commitPlayerAttack(unchallengedState, Random(11))
        assertEquals(1, unchallengedState.enemyBoard.count { !it.isStunned })
        assertEquals(2, unchallengedState.enemyBoard.count { it.isStunned })
    }

    @Test
    fun `6 star xin zhao is immune to all enemy spells while attacking without consuming spellshield`() {
        val xinTmpl = CardCatalog.getCard("card_xin_zhao")
        val enemyTmpl = CardCatalog.getCard("card_badgerbear")
        val mysticShot = CardCatalog.getCard("card_mystic_shot")
        val steelTempest = CardCatalog.getCard("card_steel_tempest")
        val flashFreeze = CardCatalog.getCard("card_flash_freeze")
        val recallSpell = CardCatalog.getCard("card_will_of_ionia")
        val buriedInIce = CardCatalog.getCard("card_buried_in_ice")
        val possession = CardCatalog.getCard("card_possession")
        val singleCombat = CardCatalog.getCard("card_single_combat")
        val allyBuff = CardCatalog.getCard("card_hay_vung_vang")

        var state = baseXinState(
            starLevel = 6,
            playerBoard = listOf(
                UnitOnBoard(
                    instanceId = "u_xin",
                    template = xinTmpl,
                    ownerIsPlayer = true,
                    power = 4,
                    health = 6,
                    maxHealth = 6,
                    keywords = setOf(Keyword.CHALLENGER, Keyword.SPELLSHIELD),
                    hasSpellShield = true
                )
            ),
            enemyBoard = listOf(
                UnitOnBoard("e_1", enemyTmpl, false, 4, 5, 5, emptySet())
            ),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(attackingUnitIds = listOf("u_xin"))

        // Commit player attack -> phase = COMBAT_DECLARE_BLOCK_PHASE, playerInitiatedCombat = true
        state = CombatResolutionEngine.commitPlayerAttack(state, Random(12))
        assertTrue(state.attackingUnitIds.contains("u_xin"))

        // Enemy casts multiple consecutive spells targeting / hitting attacking Xin Zhao
        val logs = mutableListOf<String>()
        state = SpellResolver.resolveSingleSpellEffect(state, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, steelTempest, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, flashFreeze, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, recallSpell, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, buriedInIce, sourceIsPlayer = false, logs = logs, targetUnitId = null, rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, possession, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        state = SpellResolver.resolveSingleSpellEffect(state, singleCombat, sourceIsPlayer = false, logs = logs, targetUnitId = "e_1|u_xin", rng = Random(12))
        state = CombatResolutionEngine.silenceUnit(state, "u_xin", isEnemy = false, isSpell = true, fromAllyEffect = false, logs = logs)

        val xinAfterEnemySpells = state.playerBoard.find { it.instanceId == "u_xin" }
        assertNotNull(xinAfterEnemySpells)
        assertEquals(6, xinAfterEnemySpells!!.health)
        assertEquals(4, xinAfterEnemySpells.effectivePower)
        assertFalse(xinAfterEnemySpells.isStunned)
        assertFalse(xinAfterEnemySpells.isFrostbitten)
        assertFalse(xinAfterEnemySpells.isSilenced)
        // SpellShield is preserved because 6★ immunity blocks spells directly
        assertTrue(xinAfterEnemySpells.hasSpellShield)

        // Player's own ally buff spell still works on attacking Xin Zhao
        state = SpellResolver.resolveSingleSpellEffect(state, allyBuff, sourceIsPlayer = true, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        val xinAfterAllyBuff = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertTrue(xinAfterAllyBuff.health > 6)

        // After combat finishes, Xin Zhao is no longer attacking -> enemy spell now affects him normally (pops SpellShield then damages)
        state = CombatResolutionEngine.finishPlayerAttackCombat(state, Random(12))
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, state.phase)
        assertFalse(state.attackingUnitIds.contains("u_xin"))

        state = SpellResolver.resolveSingleSpellEffect(state, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        val xinAfterPostCombatFirstSpell = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertFalse(xinAfterPostCombatFirstSpell.hasSpellShield)

        val hpBeforeSecond = xinAfterPostCombatFirstSpell.health
        state = SpellResolver.resolveSingleSpellEffect(state, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(12))
        val xinAfterPostCombatSecondSpell = state.playerBoard.find { it.instanceId == "u_xin" }!!
        assertEquals(hpBeforeSecond - mysticShot.effectValue, xinAfterPostCombatSecondSpell.health)
    }

    @Test
    fun `xin zhao spell immunity requires 6 star and active attack via free attack or standard attack`() {
        val xinTmpl = CardCatalog.getCard("card_xin_zhao")
        val enemyTmpl = CardCatalog.getCard("card_badgerbear")
        val mysticShot = CardCatalog.getCard("card_mystic_shot")
        val steelTempest = CardCatalog.getCard("card_steel_tempest")
        val logs = mutableListOf<String>()

        // 1) At 5★ while attacking, Xin Zhao is NOT spell-immune
        var fiveStarState = baseXinState(
            starLevel = 5,
            playerBoard = listOf(UnitOnBoard("u_xin", xinTmpl, true, 4, 6, 6, setOf(Keyword.CHALLENGER))),
            enemyBoard = listOf(UnitOnBoard("e_1", enemyTmpl, false, 3, 5, 5, emptySet())),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ).copy(attackingUnitIds = listOf("u_xin"))
        fiveStarState = CombatResolutionEngine.commitPlayerAttack(fiveStarState, Random(20))
        fiveStarState = SpellResolver.resolveSingleSpellEffect(fiveStarState, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(20))
        assertEquals(4, fiveStarState.playerBoard.find { it.instanceId == "u_xin" }!!.health)

        // 2) At 6★ when Free Attacking, Xin Zhao IS spell-immune
        var freeAtkState = baseXinState(
            starLevel = 6,
            playerBoard = listOf(UnitOnBoard("u_xin", xinTmpl, true, 4, 6, 6, setOf(Keyword.CHALLENGER))),
            enemyBoard = listOf(UnitOnBoard("e_1", enemyTmpl, false, 3, 5, 5, emptySet())),
            phase = CombatPhase.MAIN_ACTION_PHASE
        )
        freeAtkState = CombatResolutionEngine.startFreeAttack(freeAtkState, listOf("u_xin"), playerIsAttacking = true, logs = logs, rng = Random(21))
        freeAtkState = SpellResolver.resolveSingleSpellEffect(freeAtkState, steelTempest, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(21))
        freeAtkState = SpellResolver.resolveSingleSpellEffect(freeAtkState, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(21))
        val freeAtkXin = freeAtkState.playerBoard.find { it.instanceId == "u_xin" }!!
        assertFalse(freeAtkXin.isStunned)
        assertEquals(6, freeAtkXin.health)

        // 3) At 6★ when defending (not attacking), enemy spells still hit Xin Zhao normally
        var defendingState = baseXinState(
            starLevel = 6,
            playerBoard = listOf(UnitOnBoard("u_xin", xinTmpl, true, 4, 6, 6, setOf(Keyword.CHALLENGER))),
            enemyBoard = listOf(UnitOnBoard("e_1", enemyTmpl, false, 3, 5, 5, emptySet())),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        ).copy(
            playerInitiatedCombat = false,
            attackingUnitIds = listOf("e_1"),
            blockPairings = mapOf("e_1" to "u_xin")
        )
        defendingState = SpellResolver.resolveSingleSpellEffect(defendingState, mysticShot, sourceIsPlayer = false, logs = logs, targetUnitId = "u_xin", rng = Random(22))
        assertEquals(4, defendingState.playerBoard.find { it.instanceId == "u_xin" }!!.health)
    }
}
