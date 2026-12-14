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
import com.example.model.DeckCardEntry
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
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
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ZedChampionUnitTest {

    private fun baseZedState(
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
            championId = "champ_zed",
            starLevel = 0,
            round = 1,
            playerMaxMana = 10,
            playerSpellMana = playerSpellMana,
            playerNexusHp = 50,
            playerMaxHp = 50,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            playerDrawPile = listOf(
                RoundEngine.createHandInstance(CardCatalog.getCard("card_zed")),
                RoundEngine.createHandInstance(CardCatalog.getCard("card_zed"))
            ),
            enemyDrawPool = listOf(CardCatalog.getCard("card_badgerbear")),
            rngSeed = 42L
        )
    }

    @Test
    fun `zed catalog cards portraits and empty star powers match spec`() {
        val champ = CardCatalog.getChampion("champ_zed")
        assertEquals("Zed", champ.name)
        assertEquals(Region.IONIA, champ.region)
        assertEquals("card_zed", champ.cardId)
        assertEquals(6, champ.starPowers.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), champ.starPowers.map { it.starLevel })
        assertEquals(
            listOf(Rarity.RARE, Rarity.RARE, Rarity.EPIC, Rarity.EPIC, Rarity.EPIC, Rarity.LEGENDARY),
            champ.starPowers.map { it.rarity }
        )
        assertEquals("Thu Hoạch Bóng Đêm", champ.starPowers[0].title)
        assertEquals("Ám Khí Hắc Ám", champ.starPowers[1].title)
        assertEquals("Bóng Ma Phục Kích", champ.starPowers[2].title)
        assertEquals("Quá Khứ Đen Tối", champ.starPowers[3].title)
        assertEquals("Dòng Chảy Mana", champ.starPowers[4].title)
        assertEquals("Tuyệt Kỹ Cấm Thuật", champ.starPowers[5].title)
        assertEquals(2, champ.constellationNodes.size)
        assertEquals(listOf("zed_bonus_star_1", "zed_bonus_star_2"), champ.constellationNodes.map { it.id })
        assertEquals(
            listOf(
                DeckCardEntry("card_zed", 2),
                DeckCardEntry("card_ao_ma", 2),
                DeckCardEntry("card_quy_du_bong_toi", 2),
                DeckCardEntry("card_dau_hieu_xuan_sang", 2),
                DeckCardEntry("card_hau_dai_vien", 2),
                DeckCardEntry("card_nghe_nhan", 2),
                DeckCardEntry("card_dau_an_tu_than", 2),
                DeckCardEntry("card_ren_hac_dao", 2),
                DeckCardEntry("card_binh_minh_va_hoang_hon", 2)
            ),
            champ.baseDeck
        )
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertFalse(champ.baseDeck.any { it.cardId == "card_qua_khu_den_toi" })

        val zed = CardCatalog.getCard("card_zed")
        assertEquals(3, zed.cost)
        assertEquals(3, zed.basePower)
        assertEquals(2, zed.baseHealth)
        assertEquals(setOf(Keyword.QUICK_ATTACK), zed.keywords)
        assertEquals(1, zed.levelUpPowerBonus)
        assertEquals(1, zed.levelUpHealthBonus)

        val shadow = CardCatalog.getCard("card_living_shadow")
        assertEquals("Phân Thân Bóng Tối", shadow.name)
        assertEquals(Region.IONIA, shadow.region)
        assertEquals(CardType.UNIT, shadow.type)
        assertEquals(3, shadow.cost)
        assertEquals(3, shadow.basePower)
        assertEquals(2, shadow.baseHealth)
        assertEquals(setOf(Keyword.EPHEMERAL), shadow.keywords)
        assertFalse(shadow.isCollectibleReward)

        val champSpell = CardCatalog.getCard("card_zed_ao_anh_bong_dem")
        assertEquals("Zed Ảo Ảnh Bóng Đêm", champSpell.name)
        assertEquals(2, champSpell.cost)
        assertEquals(SpellSpeed.FAST, champSpell.spellSpeed)
        assertEquals(CardEffectType.ZED_SHADOWSHIFT, champSpell.effectType)
        assertEquals("card_zed_ao_anh_bong_dem", CardCatalog.championSpellIdFor("card_zed"))

        val darkPast = CardCatalog.getCard("card_qua_khu_den_toi")
        assertEquals("Quá Khứ Đen Tối", darkPast.name)
        assertEquals(Region.IONIA, darkPast.region)
        assertEquals(CardType.SPELL, darkPast.type)
        assertEquals(5, darkPast.cost)
        assertEquals(SpellSpeed.FAST, darkPast.spellSpeed)
        assertEquals(Rarity.RARE, darkPast.rarity)
        assertEquals(CardEffectType.ZED_QUA_KHU_DEN_TOI, darkPast.effectType)
        assertFalse(darkPast.isCollectibleReward)

        val lv1Res = championPortraitRes("champ_zed")
        val cardLv1Res = championPortraitRes("card_zed", isLeveledUp = false)
        val cardLv2Res = championPortraitRes("card_zed", isLeveledUp = true)
        val shadowRes = cardPortraitRes("card_living_shadow")
        val spellRes = cardPortraitRes("card_zed_ao_anh_bong_dem")
        val darkPastRes = cardPortraitRes("card_qua_khu_den_toi")
        assertNotNull(lv1Res)
        assertEquals(lv1Res, cardLv1Res)
        assertNotNull(cardLv2Res)
        assertNotNull(shadowRes)
        assertNotNull(spellRes)
        assertNotNull(darkPastRes)
        assertEquals(5, setOf(cardLv1Res, cardLv2Res, shadowRes, spellRes, darkPastRes).size)
        assertTrue(isFullFrameCardArt("card_zed"))
        assertTrue(isFullFrameCardArt("card_living_shadow"))
        assertTrue(isFullFrameCardArt("card_zed_ao_anh_bong_dem"))
        assertTrue(isFullFrameCardArt("card_qua_khu_den_toi"))
    }

    @Test
    fun `zed lv1 attack summons attacking living shadow copying buffed stats without lv2 keywords`() {
        val zedTmpl = CardCatalog.getCard("card_zed")
        val zedUnit = UnitOnBoard(
            instanceId = "u_zed",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = zedTmpl.keywords + Keyword.OVERWHELM,
            isLeveledUp = false
        )
        var s = baseZedState(playerBoard = listOf(zedUnit))
        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_zed")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(7))

        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, s.phase)
        assertEquals(2, s.playerBoard.size)
        assertEquals("card_zed", s.playerBoard[0].template.id)
        val shadow = s.playerBoard[1]
        assertEquals("card_living_shadow", shadow.template.id)
        assertEquals(5, shadow.power)
        assertEquals(4, shadow.health)
        assertEquals(4, shadow.maxHealth)
        assertTrue(shadow.keywords.contains(Keyword.EPHEMERAL))
        assertFalse(shadow.keywords.contains(Keyword.OVERWHELM))
        assertFalse(shadow.keywords.contains(Keyword.QUICK_ATTACK))
        assertEquals(listOf("u_zed", shadow.instanceId), s.attackingUnitIds)
    }

    @Test
    fun `zed lv1 only progresses on nexus strikes by self or allied living shadow while on board`() {
        val zedTmpl = CardCatalog.getCard("card_zed")
        val blockerTmpl = CardCatalog.getCard("card_badgerbear")
        val zedUnit = UnitOnBoard(
            instanceId = "u_zed",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = zedTmpl.keywords
        )
        val blocker = UnitOnBoard(
            instanceId = "e_blk",
            template = blockerTmpl,
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = blockerTmpl.keywords
        )

        // Striking a blocker with no Overwhelm gives 0 progress
        var s = baseZedState(playerBoard = listOf(zedUnit), enemyBoard = listOf(blocker))
        s = CombatResolutionEngine.onUnitStrike(s, "u_zed", isPlayerStriker = true, hitNexus = false, logs = mutableListOf())
        assertEquals(0, s.playerBoard.first().levelProgress)
        assertFalse(s.playerBoard.first().isLeveledUp)

        // Zed attacks unblocked with Living Shadow; both hit enemy Nexus -> 2 Nexus strikes -> Zed levels to Lv2!
        s = baseZedState(playerBoard = listOf(zedUnit))
        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_zed")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(11))
        s = CombatResolutionEngine.finishPlayerAttackCombat(s, Random(11))

        assertEquals(24, s.enemyNexusHp) // 30 - 3 (Zed) - 3 (Shadow)
        val leveledZed = s.playerBoard.find { it.instanceId == "u_zed" }
        assertNotNull(leveledZed)
        assertTrue(leveledZed!!.isLeveledUp)
        assertEquals(4, leveledZed.power)
        assertEquals(3, leveledZed.health)
        assertTrue(s.leveledUpPlayerChampionIds.contains("card_zed"))
    }

    @Test
    fun `zed lv2 attack summons living shadow with stats and positive sharable keywords`() {
        val zedTmpl = CardCatalog.getCard("card_zed")
        val leveledZed = UnitOnBoard(
            instanceId = "u_zed_lv2",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 6,
            health = 5,
            maxHealth = 5,
            keywords = zedTmpl.keywords + Keyword.OVERWHELM + Keyword.LIFESTEAL + Keyword.BARRIER + Keyword.IMPACT,
            impactStacks = 2,
            hasBarrier = true,
            isLeveledUp = true
        )
        var s = baseZedState(playerBoard = listOf(leveledZed))
        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_zed_lv2")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(5))

        val shadow = s.playerBoard.find { it.template.id == "card_living_shadow" }
        assertNotNull(shadow)
        assertEquals(6, shadow!!.power)
        assertEquals(5, shadow.health)
        assertTrue(shadow.keywords.contains(Keyword.EPHEMERAL))
        assertTrue(shadow.keywords.contains(Keyword.QUICK_ATTACK))
        assertTrue(shadow.keywords.contains(Keyword.OVERWHELM))
        assertTrue(shadow.keywords.contains(Keyword.LIFESTEAL))
        assertTrue(shadow.hasBarrier)
        assertEquals(2, shadow.impactStacks)
    }

    @Test
    fun `zed champion spell transforms hand zed, recalls ally into living shadow at combat slot, and shuffles zed into deck`() {
        val zedTmpl = CardCatalog.getCard("card_zed")
        val poroTmpl = CardCatalog.getCard("card_plucky_poro")
        val zedUnit = UnitOnBoard(
            instanceId = "u_zed",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = zedTmpl.keywords
        )
        val allyUnit = UnitOnBoard(
            instanceId = "u_ally",
            template = poroTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = poroTmpl.keywords
        )
        val enemyAttacker = UnitOnBoard(
            instanceId = "e_atk",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        var s = baseZedState(
            playerBoard = listOf(allyUnit, zedUnit),
            enemyBoard = listOf(enemyAttacker),
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        ).copy(
            playerHasAttackToken = false,
            playerInitiatedCombat = false,
            attackingUnitIds = listOf("e_atk"),
            blockPairings = mapOf("e_atk" to "u_ally"),
            lockedBlockAttackerIds = setOf("e_atk"),
            playerHand = listOf(RoundEngine.createHandInstance(zedTmpl))
        )
        s = RoundEngine.syncChampionSpellsInHand(s)
        val champSpellInHand = s.playerHand.first()
        assertEquals("card_zed_ao_anh_bong_dem", champSpellInHand.template.id)

        val drawSizeBefore = s.playerDrawPile.size
        s = SpellResolver.playCardFromHand(s, champSpellInHand.instanceId, targetUnitId = "u_ally", rng = Random(3))
        s = SpellResolver.resolveSpellStack(s, Random(3))

        // Target ally was recalled to hand
        assertTrue(s.playerBoard.none { it.instanceId == "u_ally" })
        assertTrue(s.playerHand.any { it.template.id == poroTmpl.id })

        // Living Shadow was summoned at index 0 (in place of u_ally) and replaced it as blocker
        assertEquals("card_living_shadow", s.playerBoard[0].template.id)
        val shadowId = s.playerBoard[0].instanceId
        assertEquals(shadowId, s.blockPairings["e_atk"])
        assertEquals(drawSizeBefore + 1, s.playerDrawPile.size)
        assertTrue(s.playerDrawPile.any { it.template.id == "card_zed" && it.isCreated })
    }

    @Test
    fun `zed 1 star grants random hand ally +1+1 and discounts at most 1 per round per card when ephemeral ally dies`() {
        val shadowTmpl = CardCatalog.getCard("card_living_shadow")
        val handAllyTmpl = CardCatalog.getCard("card_badgerbear") // cost 3
        val shadow1 = UnitOnBoard(
            instanceId = "u_sh1",
            template = shadowTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = shadowTmpl.keywords
        )
        val shadow2 = UnitOnBoard(
            instanceId = "u_sh2",
            template = shadowTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = shadowTmpl.keywords
        )
        val handAlly = RoundEngine.createHandInstance(handAllyTmpl)
        var s = baseZedState(playerBoard = listOf(shadow1, shadow2)).copy(
            starLevel = 1,
            playerHand = listOf(handAlly)
        )

        s = CombatResolutionEngine.removeUnit(s, "u_sh1", isEnemy = false, logs = mutableListOf(), rng = Random(1))
        assertEquals(1, s.playerHand[0].bonusPower)
        assertEquals(1, s.playerHand[0].bonusHealth)
        assertEquals(2, s.effectivePlayCost(s.playerHand[0]))
        assertTrue(s.playerHand[0].zed1StarDiscountedThisRound)

        // Second Ephemeral death in same round still buffs +1|+1, but cost does NOT drop below 2
        s = CombatResolutionEngine.removeUnit(s, "u_sh2", isEnemy = false, logs = mutableListOf(), rng = Random(1))
        assertEquals(2, s.playerHand[0].bonusPower)
        assertEquals(2, s.playerHand[0].bonusHealth)
        assertEquals(2, s.effectivePlayCost(s.playerHand[0]))

        // Advancing round resets per-round discount cap
        val nextRoundState = CombatEngine.advanceToNextRound(s, mutableListOf(), Random(1))
        val bearNextRound = nextRoundState.playerHand.first { it.template.id == handAllyTmpl.id }
        assertFalse(bearNextRound.zed1StarDiscountedThisRound)
    }

    @Test
    fun `zed 2 star and 5 star provide starting mana and recall deals 2 damage and applies death mark (+1 dmg from all sources)`() {
        val champ = CardCatalog.getChampion("champ_zed")
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyMaxHp > 0 }
        val baseRun = com.example.model.RunState(
            runId = "r_zed",
            championId = "champ_zed",
            adventureId = adv.id,
            currentNodeId = node.id,
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            runDeck = champ.baseDeck
        )
        val twoStarLoadout = com.example.model.ChampionLoadout(championId = "champ_zed", starLevel = 2)
        val fiveStarLoadout = com.example.model.ChampionLoadout(championId = "champ_zed", starLevel = 5)
        assertEquals(2, CombatEngine.createEncounter(baseRun, twoStarLoadout, adv, node).playerMaxMana)
        assertEquals(3, CombatEngine.createEncounter(baseRun, fiveStarLoadout, adv, node).playerMaxMana)

        val poroTmpl = CardCatalog.getCard("card_plucky_poro")
        val ally = UnitOnBoard("u_ally", poroTmpl, ownerIsPlayer = true, power = 1, health = 1, maxHealth = 1, keywords = poroTmpl.keywords)
        val enemyWeak = UnitOnBoard("e_weak", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 2, health = 6, maxHealth = 6, keywords = emptySet())
        val enemyStrong = UnitOnBoard("e_strong", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 5, health = 6, maxHealth = 6, keywords = emptySet())

        var s = baseZedState(
            playerBoard = listOf(ally),
            enemyBoard = listOf(enemyWeak, enemyStrong)
        ).copy(starLevel = 2)

        // Enemy-caused recall must NOT trigger Zed 2★
        s = CombatEngine.recallUnit(s, "u_ally", isEnemy = false, isSpell = true, fromAllyEffect = false, causedByPlayer = false)
        assertEquals(6, s.enemyBoard.first { it.instanceId == "e_weak" }.health)
        assertFalse(s.enemyBoard.first { it.instanceId == "e_weak" }.hasDeathMark)

        // Put ally back and trigger player-caused recall -> 2 dmg to weakest enemy (e_weak), Death Mark to highest-power enemy (e_strong)
        val ally2 = ally.copy(instanceId = "u_ally2")
        s = s.copy(playerBoard = listOf(ally2))
        s = CombatEngine.recallUnit(s, "u_ally2", isEnemy = false, isSpell = true, fromAllyEffect = true, causedByPlayer = true)
        val damagedWeak = s.enemyBoard.first { it.instanceId == "e_weak" }
        val markedStrong = s.enemyBoard.first { it.instanceId == "e_strong" }
        assertEquals(4, damagedWeak.health) // 6 - 2 = 4
        assertFalse(damagedWeak.hasDeathMark)
        assertEquals(6, markedStrong.health)
        assertTrue(markedStrong.hasDeathMark)

        // Death Marked enemy takes +1 damage from any source (e.g. 1 spell dmg -> 2)
        s = CombatResolutionEngine.damageUnit(s, "e_strong", isEnemy = true, damage = 1, isSpell = true, logs = mutableListOf())
        assertEquals(4, s.enemyBoard.first { it.instanceId == "e_strong" }.health)

        // Fallback test: tied highest power [e_fragile(5|2), e_backup(4|6)] where weakest e_other/e_fragile dies before Death Mark
        val fragileHigh = UnitOnBoard("e_fragile", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 5, health = 2, maxHealth = 2, keywords = emptySet())
        val backupEnemy = UnitOnBoard("e_backup", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 5, health = 6, maxHealth = 6, keywords = emptySet())
        val ally3 = ally.copy(instanceId = "u_ally3")
        var sFallback = baseZedState(
            playerBoard = listOf(ally3),
            enemyBoard = listOf(fragileHigh, backupEnemy)
        ).copy(starLevel = 2)
        sFallback = CombatEngine.recallUnit(sFallback, "u_ally3", isEnemy = false, isSpell = true, fromAllyEffect = true, causedByPlayer = true)
        assertTrue(sFallback.enemyBoard.none { it.instanceId == "e_fragile" })
        assertTrue(sFallback.enemyBoard.first { it.instanceId == "e_backup" }.hasDeathMark)
    }

    @Test
    fun `zed 3 star buffs all hand allies, discounts most expensive card, and cost-reduced summon strikes weakest enemy prioritizing death mark`() {
        val shadowTmpl = CardCatalog.getCard("card_living_shadow")
        val allyA = CardCatalog.getCard("card_plucky_poro") // cost 1, 1|1
        val allyB = CardCatalog.getCard("card_zed") // cost 3, 3|2
        val spellExpensive = CardCatalog.getCard("card_qua_khu_den_toi") // cost 5
        val shadow = UnitOnBoard("u_sh", shadowTmpl, ownerIsPlayer = true, power = 3, health = 2, maxHealth = 2, keywords = shadowTmpl.keywords)

        val enemyUnmarked = UnitOnBoard("e_unmarked", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = emptySet(), hasDeathMark = false)
        val enemyMarked = UnitOnBoard("e_marked", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 4, health = 5, maxHealth = 5, keywords = emptySet(), hasDeathMark = true)

        var s = baseZedState(
            playerBoard = listOf(shadow),
            enemyBoard = listOf(enemyUnmarked, enemyMarked)
        ).copy(
            starLevel = 3,
            playerHand = listOf(
                RoundEngine.createHandInstance(allyA),
                RoundEngine.createHandInstance(allyB),
                RoundEngine.createHandInstance(spellExpensive)
            )
        )

        // Ephemeral ally dies -> BOTH hand allies gain +1|+1, and cost-5 spell (most expensive) drops to 4
        s = CombatResolutionEngine.removeUnit(s, "u_sh", isEnemy = false, logs = mutableListOf(), rng = Random(2))
        assertEquals(1, s.playerHand[0].bonusPower)
        assertEquals(1, s.playerHand[0].bonusHealth)
        assertEquals(1, s.playerHand[1].bonusPower)
        assertEquals(1, s.playerHand[1].bonusHealth)
        assertEquals(4, s.effectivePlayCost(s.playerHand[2]))

        // Give allyB (Zed, cost 3 -> 2) a cost reduction and summon from hand -> strikes marked enemy FIRST despite higher power
        val discountedZed = s.playerHand[1].copy(effectiveCost = 2)
        s = s.copy(playerHand = listOf(discountedZed))
        s = SpellResolver.playCardFromHand(s, discountedZed.instanceId, rng = Random(2))

        // Zed (3+1=4 power) hits e_marked (5 HP) for 4 + 1 (Death Mark) = 5 -> e_marked is slain, e_unmarked untouched!
        assertTrue(s.enemyBoard.none { it.instanceId == "e_marked" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_unmarked" })
    }

    @Test
    fun `zed 4 star creates or discounts Qua Khu Den Toi at round start and casting recalls all allies into living shadows`() {
        val champ = CardCatalog.getChampion("champ_zed")
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first { it.enemyMaxHp > 0 }
        val run = com.example.model.RunState(
            runId = "r_zed4",
            championId = "champ_zed",
            adventureId = adv.id,
            currentNodeId = node.id,
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            runDeck = listOf(DeckCardEntry("card_zed", 2))
        )
        val fourStar = com.example.model.ChampionLoadout(championId = "champ_zed", starLevel = 4)
        var s = CombatEngine.createEncounter(run, fourStar, adv, node)
        val darkPastRound1 = s.playerHand.find { it.template.id == "card_qua_khu_den_toi" }
        assertNotNull(darkPastRound1)
        assertEquals(5, s.effectivePlayCost(darkPastRound1!!))

        // Next round: already has Quá Khứ Đen Tối -> cost reduced by 1 (to 4)
        s = CombatEngine.advanceToNextRound(s, mutableListOf(), Random(3))
        val darkPastRound2 = s.playerHand.filter { it.template.id == "card_qua_khu_den_toi" }
        assertEquals(1, darkPastRound2.size)
        assertEquals(4, s.effectivePlayCost(darkPastRound2.first()))

        // Put 2 allies on board (1 attacking, 1 normal) and 1 enemy on board, then cast Quá Khứ Đen Tối
        val poro = CardCatalog.getCard("card_plucky_poro")
        val zed = CardCatalog.getCard("card_zed")
        val u1 = UnitOnBoard("u1", poro, ownerIsPlayer = true, power = 1, health = 1, maxHealth = 1, keywords = emptySet())
        val u2 = UnitOnBoard("u2", zed, ownerIsPlayer = true, power = 3, health = 2, maxHealth = 2, keywords = zed.keywords)
        val enemy = UnitOnBoard("e1", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 4, health = 8, maxHealth = 8, keywords = emptySet())

        s = s.copy(
            playerMana = 10,
            playerBoard = listOf(u1, u2),
            enemyBoard = listOf(enemy),
            playerHand = listOf(darkPastRound2.first()),
            attackingUnitIds = listOf("u1", "u2"),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
        s = SpellResolver.playCardFromHand(s, darkPastRound2.first().instanceId, rng = Random(3))
        s = SpellResolver.resolveSpellStack(s, Random(3))

        // Both allies recalled to hand; 2 Living Shadows summoned in slots and attacking
        assertEquals(2, s.playerBoard.size)
        assertTrue(s.playerBoard.all { it.template.id == "card_living_shadow" })
        assertEquals(s.playerBoard.map { it.instanceId }, s.attackingUnitIds)
        assertTrue(s.playerHand.any { it.template.id == "card_plucky_poro" })
        assertTrue(s.playerHand.any { it.template.id == "card_zed" })
        // Recall #1 deals 2 damage (8 -> 6) and applies Death Mark; Recall #2 deals 2 + 1 (Death Mark) = 3 damage (6 -> 3)
        val postEnemy = s.enemyBoard.first { it.instanceId == "e1" }
        assertEquals(3, postEnemy.health)
        assertTrue(postEnemy.hasDeathMark)
    }

    @Test
    fun `zed 6 star doubles damage on death marked enemy and overflows excess to enemy nexus`() {
        val enemy = UnitOnBoard(
            instanceId = "e_marked",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = emptySet(),
            hasDeathMark = true
        )
        var s = baseZedState(enemyBoard = listOf(enemy)).copy(
            starLevel = 6,
            enemyNexusHp = 30
        )

        // Base 4 dmg + 1 Death Mark = 5, doubled at 6★ = 10 dmg -> 3 kills enemy, 7 excess overflows to Enemy Nexus!
        s = CombatResolutionEngine.damageUnit(s, "e_marked", isEnemy = true, damage = 4, isSpell = true, logs = mutableListOf())
        assertTrue(s.enemyBoard.isEmpty())
        assertEquals(23, s.enemyNexusHp)

        // Also verify Overwhelm combat strike on Death Marked blocker at 6★:
        // Attacker 5|5 Overwhelm vs 3 HP Death Marked blocker -> (5+1)*2 = 12 dmg -> 3 lethal + 9 excess to Nexus!
        val atk = UnitOnBoard(
            instanceId = "p_ow",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 5,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.OVERWHELM)
        )
        val blk = enemy.copy(instanceId = "e_blk", health = 3, maxHealth = 3, hasDeathMark = true)
        s = baseZedState(playerBoard = listOf(atk), enemyBoard = listOf(blk)).copy(
            starLevel = 6,
            enemyNexusHp = 30,
            phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("p_ow"),
            blockPairings = mapOf("p_ow" to "e_blk"),
            confirmedBlockedAttackerIds = setOf("p_ow")
        )
        s = CombatResolutionEngine.finishPlayerAttackCombat(s, Random(9))
        assertTrue(s.enemyBoard.isEmpty())
        assertEquals(21, s.enemyNexusHp) // 30 - 9 = 21
    }

    @Test
    fun `zed deck 9 cards catalog specs portraits and full frame art match deck images`() {
        val deathMark = CardCatalog.getCard("card_dau_an_tu_than")
        assertEquals("Dấu Ấn Tử Thần", deathMark.name)
        assertEquals(Region.IONIA, deathMark.region)
        assertEquals(CardType.SPELL, deathMark.type)
        assertEquals(3, deathMark.cost)
        assertEquals(SpellSpeed.FAST, deathMark.spellSpeed)
        assertEquals(Rarity.RARE, deathMark.rarity)
        assertEquals(CardEffectType.DEATH_MARK_TRANSFER, deathMark.effectType)

        val ren = CardCatalog.getCard("card_ren_hac_dao")
        assertEquals("Ren Hắc Đao", ren.name)
        assertEquals(Region.IONIA, ren.region)
        assertEquals(CardType.UNIT, ren.type)
        assertEquals(4, ren.cost)
        assertEquals(4, ren.basePower)
        assertEquals(3, ren.baseHealth)
        assertEquals(setOf(Keyword.QUICK_ATTACK), ren.keywords)
        assertEquals(Rarity.EPIC, ren.rarity)

        val fiend = CardCatalog.getCard("card_quy_du_bong_toi")
        assertEquals("Quỷ Dữ Bóng Tối", fiend.name)
        assertEquals(Region.IONIA, fiend.region)
        assertEquals(CardType.UNIT, fiend.type)
        assertEquals(1, fiend.cost)
        assertEquals(4, fiend.basePower)
        assertEquals(3, fiend.baseHealth)
        assertEquals(setOf(Keyword.EPHEMERAL), fiend.keywords)
        assertEquals(Rarity.COMMON, fiend.rarity)

        val ghost = CardCatalog.getCard("card_ao_ma")
        assertEquals("Ảo Ma", ghost.name)
        assertEquals(Region.IONIA, ghost.region)
        assertEquals(CardType.SPELL, ghost.type)
        assertEquals(1, ghost.cost)
        assertEquals(SpellSpeed.BURST, ghost.spellSpeed)
        assertEquals(Rarity.COMMON, ghost.rarity)
        assertEquals(CardEffectType.GHOST_ELUSIVE, ghost.effectType)

        val dawnAndDusk = CardCatalog.getCard("card_binh_minh_va_hoang_hon")
        assertEquals("Bình Minh Và Hoàng Hôn", dawnAndDusk.name)
        assertEquals(Region.IONIA, dawnAndDusk.region)
        assertEquals(CardType.SPELL, dawnAndDusk.type)
        assertEquals(6, dawnAndDusk.cost)
        assertEquals(SpellSpeed.SLOW, dawnAndDusk.spellSpeed)
        assertEquals(Rarity.RARE, dawnAndDusk.rarity)
        assertEquals(CardEffectType.DAWN_AND_DUSK, dawnAndDusk.effectType)

        val greenglade = CardCatalog.getCard("card_linh_canh_greenglade")
        assertEquals("Lính Canh Greenglade", greenglade.name)
        assertEquals(Region.IONIA, greenglade.region)
        assertEquals(CardType.UNIT, greenglade.type)
        assertEquals(2, greenglade.cost)
        assertEquals(2, greenglade.basePower)
        assertEquals(2, greenglade.baseHealth)
        assertEquals("YORDLE", greenglade.resolvedSubtype)
        assertEquals(Rarity.COMMON, greenglade.rarity)

        val ngheNhan = CardCatalog.getCard("card_nghe_nhan")
        assertEquals("Nghệ Nhân", ngheNhan.name)
        assertEquals(Region.IONIA, ngheNhan.region)
        assertEquals(CardType.UNIT, ngheNhan.type)
        assertEquals(3, ngheNhan.cost)
        assertEquals(3, ngheNhan.basePower)
        assertEquals(2, ngheNhan.baseHealth)
        assertEquals(Rarity.RARE, ngheNhan.rarity)
        assertEquals(TargetType.UNIT, ngheNhan.targeting.targetType)
        assertEquals(TargetSide.ENEMY, ngheNhan.targeting.targetSide)
        assertTrue(ngheNhan.targeting.allowFewerTargets)

        val herald = CardCatalog.getCard("card_dau_hieu_xuan_sang")
        assertEquals("Dấu Hiệu Xuân Sang", herald.name)
        assertEquals(Region.IONIA, herald.region)
        assertEquals(CardType.UNIT, herald.type)
        assertEquals(2, herald.cost)
        assertEquals(2, herald.basePower)
        assertEquals(2, herald.baseHealth)
        assertEquals(setOf(Keyword.SUPPORT), herald.keywords)
        assertEquals(Keyword.LIFESTEAL, herald.supportKeyword)
        assertEquals(Rarity.COMMON, herald.rarity)

        val stagehand = CardCatalog.getCard("card_hau_dai_vien")
        assertEquals("Hậu Đài Viên", stagehand.name)
        assertEquals(Region.IONIA, stagehand.region)
        assertEquals(CardType.UNIT, stagehand.type)
        assertEquals(2, stagehand.cost)
        assertEquals(4, stagehand.basePower)
        assertEquals(2, stagehand.baseHealth)
        assertEquals(setOf(Keyword.EPHEMERAL), stagehand.keywords)
        assertEquals(Rarity.COMMON, stagehand.rarity)

        val stagehandSkill = CardCatalog.getCard("skill_hau_dai_vien")
        assertEquals(SpellSpeed.SKILL, stagehandSkill.spellSpeed)
        assertEquals(CardEffectType.STUN_TARGET, stagehandSkill.effectType)
        assertFalse(stagehandSkill.isCollectibleReward)

        val ids = listOf(
            "card_dau_an_tu_than",
            "card_ren_hac_dao",
            "card_quy_du_bong_toi",
            "card_ao_ma",
            "card_binh_minh_va_hoang_hon",
            "card_linh_canh_greenglade",
            "card_nghe_nhan",
            "card_dau_hieu_xuan_sang",
            "card_qua_khu_den_toi",
            "card_hau_dai_vien"
        )
        val drawables = ids.map { id ->
            assertTrue(isFullFrameCardArt(id))
            val res = cardPortraitRes(id)
            assertNotNull(res)
            res!!
        }
        assertEquals(10, drawables.toSet().size)
        assertEquals(cardPortraitRes("card_hau_dai_vien"), cardPortraitRes("skill_hau_dai_vien"))
        assertTrue(isFullFrameCardArt("skill_hau_dai_vien"))
    }

    @Test
    fun `dau an tu than targets only ephemeral ally transfers ephemeral to enemy and respects spellshield`() {
        val deathMarkCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_dau_an_tu_than"))
        val normalAlly = UnitOnBoard(
            instanceId = "a_norm",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val ephemAlly = UnitOnBoard(
            instanceId = "a_eph",
            template = CardCatalog.getCard("card_quy_du_bong_toi"),
            ownerIsPlayer = true,
            power = 4,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.EPHEMERAL)
        )
        val enemyNormal = UnitOnBoard(
            instanceId = "e_norm",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val enemySpellShield = UnitOnBoard(
            instanceId = "e_ss",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )

        // Cannot play without an Ephemeral ally
        val noEphemState = baseZedState(playerBoard = listOf(normalAlly), enemyBoard = listOf(enemyNormal))
            .copy(playerHand = listOf(deathMarkCard))
        assertFalse(CombatEngine.canPlayCard(noEphemState, deathMarkCard))

        // Valid target set includes ONLY Ephemeral ally
        var s = baseZedState(
            playerBoard = listOf(normalAlly, ephemAlly),
            enemyBoard = listOf(enemyNormal, enemySpellShield)
        ).copy(playerHand = listOf(deathMarkCard))
        assertTrue(CombatEngine.canPlayCard(s, deathMarkCard))
        val (validEnemies, validAllies) = CombatEngine.getValidSpellTargetIds(s, deathMarkCard.template)
        assertEquals(setOf("e_norm", "e_ss"), validEnemies)
        assertEquals(setOf("a_eph"), validAllies)

        // Transfer Ephemeral from a_eph to e_norm
        s = SpellResolver.playCardFromHand(s, deathMarkCard.instanceId, targetUnitId = "a_eph|e_norm", rng = Random(1))
        s = SpellResolver.resolveSpellStack(s, Random(1))
        assertFalse(s.playerBoard.first { it.instanceId == "a_eph" }.keywords.contains(Keyword.EPHEMERAL))
        assertTrue(s.enemyBoard.first { it.instanceId == "e_norm" }.keywords.contains(Keyword.EPHEMERAL))

        // Enemy SpellShield blocks receiving Ephemeral, but ally still loses Ephemeral
        val dm2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_dau_an_tu_than"))
        val ephemAlly2 = ephemAlly.copy(instanceId = "a_eph2", keywords = setOf(Keyword.EPHEMERAL))
        var s2 = baseZedState(
            playerBoard = listOf(ephemAlly2),
            enemyBoard = listOf(enemySpellShield)
        ).copy(playerHand = listOf(dm2))
        s2 = SpellResolver.playCardFromHand(s2, dm2.instanceId, targetUnitId = "a_eph2|e_ss", rng = Random(2))
        s2 = SpellResolver.resolveSpellStack(s2, Random(2))
        assertFalse(s2.playerBoard.first { it.instanceId == "a_eph2" }.keywords.contains(Keyword.EPHEMERAL))
        val postSs = s2.enemyBoard.first { it.instanceId == "e_ss" }
        assertFalse(postSs.hasSpellShield)
        assertFalse(postSs.keywords.contains(Keyword.EPHEMERAL))
    }

    @Test
    fun `ren hac dao strike creates quy du bong toi and linh canh greenglade discounts highest cost unit`() {
        val renUnit = UnitOnBoard(
            instanceId = "u_ren",
            template = CardCatalog.getCard("card_ren_hac_dao"),
            ownerIsPlayer = true,
            power = 4,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.QUICK_ATTACK)
        )
        val lookoutUnit = UnitOnBoard(
            instanceId = "u_lookout",
            template = CardCatalog.getCard("card_linh_canh_greenglade"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val expensiveSpell = RoundEngine.createHandInstance(CardCatalog.getCard("card_binh_minh_va_hoang_hon")) // spell cost 6 (ignored)
        val expensiveUnit = RoundEngine.createHandInstance(CardCatalog.getCard("card_ren_hac_dao")) // unit cost 4 (should discount -> 3)
        val cheaperUnit = RoundEngine.createHandInstance(CardCatalog.getCard("card_quy_du_bong_toi")) // unit cost 1

        var s = baseZedState(playerBoard = listOf(renUnit, lookoutUnit)).copy(
            playerHand = listOf(expensiveSpell, expensiveUnit, cheaperUnit)
        )

        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_ren")
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_lookout")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(3))
        s = CombatResolutionEngine.finishPlayerAttackCombat(s, Random(3))

        // Ren Shadowblade strike created 1 Quỷ Dữ Bóng Tối
        assertTrue(s.playerHand.any { it.template.id == "card_quy_du_bong_toi" && it.isCreated })
        // Greenglade Lookout discounted Ren Hắc Đao (4 -> 3), NOT Bình Minh Và Hoàng Hôn (spell cost 6)
        assertEquals(6, s.effectivePlayCost(s.playerHand.first { it.instanceId == expensiveSpell.instanceId }))
        assertEquals(3, s.effectivePlayCost(s.playerHand.first { it.instanceId == expensiveUnit.instanceId }))
        assertEquals(1, s.effectivePlayCost(s.playerHand.first { it.instanceId == cheaperUnit.instanceId }))
    }

    @Test
    fun `ao ma grants elusive for this round only and expires next round`() {
        val ghostCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_ao_ma"))
        val ally = UnitOnBoard(
            instanceId = "u_ally",
            template = CardCatalog.getCard("card_linh_canh_greenglade"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        var s = baseZedState(playerBoard = listOf(ally)).copy(playerHand = listOf(ghostCard))
        s = SpellResolver.playCardFromHand(s, ghostCard.instanceId, targetUnitId = "u_ally", rng = Random(4))

        assertTrue(s.playerBoard.first { it.instanceId == "u_ally" }.keywords.contains(Keyword.ELUSIVE))
        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(4))
        assertFalse(s.playerBoard.first { it.instanceId == "u_ally" }.keywords.contains(Keyword.ELUSIVE))
    }

    @Test
    fun `binh minh va hoang hon summons 2 exact ephemeral copies preserving stats and keywords`() {
        val dawnCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_binh_minh_va_hoang_hon"))
        val buffedUnit = UnitOnBoard(
            instanceId = "u_target",
            template = CardCatalog.getCard("card_ren_hac_dao"),
            ownerIsPlayer = true,
            power = 7,
            health = 5,
            maxHealth = 6,
            keywords = setOf(Keyword.QUICK_ATTACK, Keyword.OVERWHELM),
            hasBarrier = true
        )
        var s = baseZedState(playerBoard = listOf(buffedUnit)).copy(playerHand = listOf(dawnCard))
        s = SpellResolver.playCardFromHand(s, dawnCard.instanceId, targetUnitId = "u_target", rng = Random(5))
        s = SpellResolver.resolveSpellStack(s, Random(5))

        assertEquals(3, s.playerBoard.size)
        val copies = s.playerBoard.filter { it.instanceId != "u_target" }
        assertEquals(2, copies.size)
        copies.forEach { copy ->
            assertEquals("card_ren_hac_dao", copy.template.id)
            assertEquals(7, copy.power)
            assertEquals(5, copy.health)
            assertEquals(6, copy.maxHealth)
            assertTrue(copy.hasBarrier)
            assertTrue(copy.keywords.contains(Keyword.QUICK_ATTACK))
            assertTrue(copy.keywords.contains(Keyword.OVERWHELM))
            assertTrue(copy.keywords.contains(Keyword.EPHEMERAL))
        }
    }

    @Test
    fun `dau hieu xuan sang support grants lifesteal for round and heals nexus on strike`() {
        val herald = UnitOnBoard(
            instanceId = "u_herald",
            template = CardCatalog.getCard("card_dau_hieu_xuan_sang"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.SUPPORT),
            supportKeyword = Keyword.LIFESTEAL
        )
        val supported = UnitOnBoard(
            instanceId = "u_sup",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        var s = baseZedState(playerBoard = listOf(herald, supported)).copy(
            playerNexusHp = 35,
            playerMaxHp = 50
        )
        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_herald")
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_sup")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(6))

        val postSupported = s.playerBoard.first { it.instanceId == "u_sup" }
        assertTrue(postSupported.keywords.contains(Keyword.LIFESTEAL))

        s = CombatResolutionEngine.finishPlayerAttackCombat(s, Random(6))
        // Badgerbear 4 power Lifesteal heals Nexus from 35 -> 39
        assertEquals(39, s.playerNexusHp)

        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(6))
        assertFalse(s.playerBoard.first { it.instanceId == "u_sup" }.keywords.contains(Keyword.LIFESTEAL))
    }

    @Test
    fun `hau dai vien queues stun play skill when enemy targeted and plays cleanly on empty enemy board`() {
        val stagehand1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_hau_dai_vien"))
        val enemy = UnitOnBoard(
            instanceId = "e_stun",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        var s = baseZedState(enemyBoard = listOf(enemy)).copy(playerHand = listOf(stagehand1))
        s = SpellResolver.playCardFromHand(s, stagehand1.instanceId, targetUnitId = "e_stun", rng = Random(8))
        assertEquals(1, s.playerBoard.size)
        assertTrue(s.playerBoard[0].keywords.contains(Keyword.EPHEMERAL))
        assertEquals(1, s.spellStack.size)
        assertEquals("skill_hau_dai_vien", s.spellStack[0].card.id)

        s = SpellResolver.resolveSpellStack(s, Random(8))
        assertTrue(s.enemyBoard.first { it.instanceId == "e_stun" }.isStunned)

        // On empty enemy board, plays cleanly with allowFewerTargets = true without crashing or queuing skill
        val stagehand2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_hau_dai_vien"))
        var sEmpty = baseZedState(enemyBoard = emptyList()).copy(playerHand = listOf(stagehand2))
        sEmpty = SpellResolver.playCardFromHand(sEmpty, stagehand2.instanceId, targetUnitId = null, rng = Random(8))
        assertEquals(1, sEmpty.playerBoard.size)
        assertTrue(sEmpty.spellStack.isEmpty())
    }

    @Test
    fun `zed bonus star deals 1 damage to enemy nexus whenever an ephemeral ally dies`() {
        val shadowTmpl = CardCatalog.getCard("card_living_shadow")
        val normalTmpl = CardCatalog.getCard("card_badgerbear")
        val shadow1 = UnitOnBoard("u_sh1", shadowTmpl, ownerIsPlayer = true, power = 3, health = 2, maxHealth = 2, keywords = setOf(Keyword.EPHEMERAL))
        val shadow2 = UnitOnBoard("u_sh2", shadowTmpl, ownerIsPlayer = true, power = 3, health = 2, maxHealth = 2, keywords = setOf(Keyword.EPHEMERAL))
        val normalAlly = UnitOnBoard("u_norm", normalTmpl, ownerIsPlayer = true, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        val enemyEph = UnitOnBoard("e_eph", shadowTmpl, ownerIsPlayer = false, power = 3, health = 2, maxHealth = 2, keywords = setOf(Keyword.EPHEMERAL))

        // Without Bonus Star unlocked: ephemeral ally death does NOT damage enemy Nexus
        var withoutBonus = baseZedState(playerBoard = listOf(shadow1)).copy(
            starLevel = 1,
            unlockedConstellationNodes = emptySet(),
            enemyNexusHp = 30
        )
        withoutBonus = CombatResolutionEngine.removeUnit(withoutBonus, "u_sh1", isEnemy = false, logs = mutableListOf(), rng = Random(1))
        assertEquals(30, withoutBonus.enemyNexusHp)

        // With Bonus Star unlocked (even at 0★ and empty hand): ephemeral ally death deals 1 damage to enemy Nexus
        var withBonus = baseZedState(
            playerBoard = listOf(shadow1, shadow2, normalAlly),
            enemyBoard = listOf(enemyEph)
        ).copy(
            starLevel = 0,
            playerHand = emptyList(),
            unlockedConstellationNodes = setOf("zed_bonus_star_1"),
            enemyNexusHp = 30
        )
        // Non-ephemeral ally dying does NOT deal damage
        withBonus = CombatResolutionEngine.removeUnit(withBonus, "u_norm", isEnemy = false, logs = mutableListOf(), rng = Random(1))
        assertEquals(30, withBonus.enemyNexusHp)

        // Ephemeral enemy dying does NOT deal damage
        withBonus = CombatResolutionEngine.removeUnit(withBonus, "e_eph", isEnemy = true, logs = mutableListOf(), rng = Random(1))
        assertEquals(30, withBonus.enemyNexusHp)

        // Ephemeral ally #1 dies -> enemy Nexus drops 30 -> 29
        withBonus = CombatResolutionEngine.removeUnit(withBonus, "u_sh1", isEnemy = false, logs = mutableListOf(), rng = Random(1))
        assertEquals(29, withBonus.enemyNexusHp)

        // Ephemeral ally #2 expires at Round End -> enemy Nexus drops 29 -> 28
        withBonus = RoundEngine.advanceToNextRound(withBonus, mutableListOf(), Random(1))
        assertEquals(28, withBonus.enemyNexusHp)
    }

    @Test
    fun `attacking summons like living shadow are placed at the outermost right of attacking row and board`() {
        val zedTmpl = CardCatalog.getCard("card_zed")
        val allyTmpl = CardCatalog.getCard("card_badgerbear")

        val zedUnit = UnitOnBoard(
            instanceId = "u_zed",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 4,
            health = 3,
            maxHealth = 3,
            keywords = zedTmpl.keywords
        )
        val rightAlly = UnitOnBoard(
            instanceId = "u_ally",
            template = allyTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        var s = baseZedState(playerBoard = listOf(zedUnit, rightAlly))
        s = CombatResolutionEngine.enterAttackDeclaration(s)
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_zed")
        s = CombatResolutionEngine.toggleUnitAttack(s, "u_ally")
        s = CombatResolutionEngine.commitPlayerAttack(s, Random(7))

        assertEquals(3, s.playerBoard.size)
        val shadow = s.playerBoard.last()
        assertEquals("card_living_shadow", shadow.template.id)
        assertEquals(listOf("u_zed", "u_ally", shadow.instanceId), s.playerBoard.map { it.instanceId })
        assertEquals(listOf("u_zed", "u_ally", shadow.instanceId), s.attackingUnitIds)

        // Enemy Zed + enemy ally attacking: Living Shadow also spawns at outermost right
        val eZed = UnitOnBoard(
            instanceId = "e_zed",
            template = zedTmpl,
            ownerIsPlayer = false,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = zedTmpl.keywords
        )
        val eAlly = UnitOnBoard(
            instanceId = "e_ally",
            template = allyTmpl,
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val enemyState = baseZedState(enemyBoard = listOf(eZed, eAlly)).copy(
            playerHasAttackToken = false,
            enemyHasAttackToken = true
        )
        val (afterEnemyShadow, enemyOrder) = CombatResolutionEngine.summonZedLivingShadowOnAttack(
            state = enemyState,
            zedId = "e_zed",
            currentAttackerIds = listOf("e_zed", "e_ally"),
            playerIsAttacking = false,
            logs = mutableListOf(),
            rng = Random(7)
        )
        val enemyShadow = afterEnemyShadow.enemyBoard.last()
        assertEquals("card_living_shadow", enemyShadow.template.id)
        assertEquals(listOf("e_zed", "e_ally", enemyShadow.instanceId), afterEnemyShadow.enemyBoard.map { it.instanceId })
        assertEquals(listOf("e_zed", "e_ally", enemyShadow.instanceId), enemyOrder)
    }

    @Test
    fun `zed second bonus star deals first summoned ally power to enemy nexus if enemy nexus was damaged last round`() {
        val bearTmpl = CardCatalog.getCard("card_badgerbear") // 4|6 cost 3
        val poroTmpl = CardCatalog.getCard("card_plucky_poro") // 1|1 cost 1

        // Round 1: without prior-round enemy Nexus damage, summoning an ally does NOT deal Nexus damage
        var s = baseZedState().copy(
            unlockedConstellationNodes = setOf("zed_bonus_star_2"),
            enemyNexusHp = 30,
            playerHand = listOf(RoundEngine.createHandInstance(poroTmpl))
        )
        s = SpellResolver.playCardFromHand(s, s.playerHand.first().instanceId, rng = Random(1))
        assertEquals(1, s.playerBoard.size)
        assertEquals(30, s.enemyNexusHp)
        assertFalse(s.playerPlunderActive)

        // Advance to Round 2 without having damaged enemy Nexus in Round 1 -> still does NOT trigger
        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(1))
        assertFalse(s.enemyNexusDamagedLastRound)
        val bearR2 = RoundEngine.createHandInstance(bearTmpl)
        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER, playerHand = listOf(bearR2))
        s = SpellResolver.playCardFromHand(s, bearR2.instanceId, rng = Random(1))
        assertEquals(2, s.playerBoard.size)
        assertEquals(30, s.enemyNexusHp)

        // Deal damage to enemy Nexus during Round 2 (e.g. via combat / Nexus damage)
        s = CombatEngine.dealDamageToEnemyNexus(s, 2, mutableListOf())
        assertEquals(28, s.enemyNexusHp)
        assertTrue(s.playerPlunderActive)

        // Advance to Round 3: enemyNexusDamagedLastRound is true, playerPlunderActive resets to false
        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(1))
        assertTrue(s.enemyNexusDamagedLastRound)
        assertFalse(s.playerPlunderActive)

        // First ally summoned in Round 3 deals its Power (4) to enemy Nexus (28 -> 24)
        val firstBearR3 = RoundEngine.createHandInstance(bearTmpl)
        val secondBearR3 = RoundEngine.createHandInstance(bearTmpl)
        s = s.copy(playerMana = 10, playerHand = listOf(firstBearR3, secondBearR3))
        s = SpellResolver.playCardFromHand(s, firstBearR3.instanceId, rng = Random(1))
        assertEquals(3, s.playerBoard.size)
        assertEquals(24, s.enemyNexusHp)
        assertTrue(s.playerPlunderActive) // Damaging enemy Nexus in Round 3 counts for Round 4

        // Second ally summoned in Round 3 does NOT trigger zed_bonus_star_2 again
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, secondBearR3.instanceId, rng = Random(1))
        assertEquals(4, s.playerBoard.size)
        assertEquals(24, s.enemyNexusHp)

        // Clear enemyNexusDamaged in Round 4 by advancing when Round 4 deals no Nexus damage -> Round 5 does not trigger
        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(1)) // Round 4: enemyNexusDamagedLastRound = true
        assertTrue(s.enemyNexusDamagedLastRound)
        s = RoundEngine.advanceToNextRound(s, mutableListOf(), Random(1)) // Round 5: Round 4 dealt no damage -> false
        assertFalse(s.enemyNexusDamagedLastRound)
        val bearR5 = RoundEngine.createHandInstance(bearTmpl)
        s = s.copy(playerMana = 10, playerHand = listOf(bearR5))
        s = SpellResolver.playCardFromHand(s, bearR5.instanceId, rng = Random(1))
        assertEquals(5, s.playerBoard.size)
        assertEquals(24, s.enemyNexusHp)
    }

    @Test
    fun `nghe nhan targeting filters strictly to enemy units with lower attack and expands with hand buffs`() {
        val artisanCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_nghe_nhan"))
        val buffedArtisanCard = artisanCard.copy(bonusPower = 1) // 4|2

        val weakEnemy = UnitOnBoard(
            instanceId = "e_weak",
            template = CardCatalog.getCard("card_spiderling"), // 1|1
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val equalEnemy = UnitOnBoard(
            instanceId = "e_equal",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val strongEnemy = UnitOnBoard(
            instanceId = "e_strong",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val landmarkEnemy = UnitOnBoard(
            instanceId = "e_landmark",
            template = CardCatalog.getCard("card_tuy_tung_dong_bang"),
            ownerIsPlayer = false,
            power = 0,
            health = 0,
            maxHealth = 0,
            keywords = emptySet(),
            countdownRemaining = 4
        )

        val state = baseZedState(
            enemyBoard = listOf(weakEnemy, equalEnemy, strongEnemy, landmarkEnemy)
        ).copy(playerHand = listOf(artisanCard))

        val (validBaseEnemies, validBaseAllies) = CombatEngine.getValidSpellTargetIds(state, artisanCard)
        assertEquals(setOf("e_weak"), validBaseEnemies)
        assertTrue(validBaseAllies.isEmpty())

        val (validBuffedEnemies, _) = CombatEngine.getValidSpellTargetIds(state, buffedArtisanCard)
        assertEquals(setOf("e_weak", "e_equal"), validBuffedEnemies)
    }

    @Test
    fun `nghe nhan play and copy summon recall lower attack enemy to enemy hand`() {
        val artisan1 = RoundEngine.createHandInstance(CardCatalog.getCard("card_nghe_nhan"))
        val artisan2 = RoundEngine.createHandInstance(CardCatalog.getCard("card_nghe_nhan"))
        val dawnDusk = RoundEngine.createHandInstance(CardCatalog.getCard("card_binh_minh_va_hoang_hon"))

        val enemy1Atk = UnitOnBoard(
            instanceId = "e_1",
            template = CardCatalog.getCard("card_spiderling"),
            ownerIsPlayer = false,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = emptySet()
        )
        val enemy2Atk = UnitOnBoard(
            instanceId = "e_2",
            template = CardCatalog.getCard("card_linh_canh_greenglade"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val enemy4Atk = UnitOnBoard(
            instanceId = "e_4",
            template = CardCatalog.getCard("card_badgerbear"),
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )

        // Playing Nghệ Nhân choosing e_2 recalls e_2 to enemy hand
        var s = baseZedState(
            enemyBoard = listOf(enemy1Atk, enemy2Atk, enemy4Atk)
        ).copy(
            playerMana = 10,
            playerHand = listOf(artisan1, artisan2, dawnDusk)
        )
        s = SpellResolver.playCardFromHand(s, artisan1.instanceId, targetUnitId = "e_2", rng = Random(7))
        assertEquals(1, s.playerBoard.count { it.template.id == "card_nghe_nhan" })
        assertFalse(s.enemyBoard.any { it.instanceId == "e_2" })
        assertTrue(s.enemyHand.any { it.id == "card_linh_canh_greenglade" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_1" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_4" })

        // Explicitly passing invalid higher-attack target does NOT recall it
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, artisan2.instanceId, targetUnitId = "e_4", rng = Random(7))
        assertEquals(2, s.playerBoard.count { it.template.id == "card_nghe_nhan" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_4" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_1" })

        // Summoning copies of Nghệ Nhân via Bình Minh Và Hoàng Hôn also triggers recall on eligible enemy
        val firstArtisanId = s.playerBoard.first { it.template.id == "card_nghe_nhan" }.instanceId
        s = s.copy(priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, dawnDusk.instanceId, targetUnitId = firstArtisanId, rng = Random(7))
        s = SpellResolver.resolveSpellStack(s, Random(7))
        assertEquals(4, s.playerBoard.count { it.template.id == "card_nghe_nhan" })
        assertFalse(s.enemyBoard.any { it.instanceId == "e_1" })
        assertTrue(s.enemyHand.any { it.id == "card_spiderling" })
        assertTrue(s.enemyBoard.any { it.instanceId == "e_4" })
    }

    @Test
    fun `zed lv20 deck attaches items to all 8 non-champion cards using common and 3 rare items while keeping zed unequipped`() {
        val champ = CardCatalog.getChampion("champ_zed")

        // Lv 19 and below keep baseDeck clean
        val lv19Deck = CardCatalog.applyLevelDeckItems("champ_zed", champ.baseDeck, 19)
        assertTrue(lv19Deck.all { it.attachedItemIds.isEmpty() })

        // Lv 20+ equips all 8 non-Zed cards and leaves card_zed unequipped
        val lv20Deck = CardCatalog.applyLevelDeckItems("champ_zed", champ.baseDeck, 20)
        val byCardId = lv20Deck.associateBy { it.cardId }

        assertTrue(byCardId.getValue("card_zed").attachedItemIds.isEmpty())
        assertEquals(listOf("item_elixir_of_skill"), byCardId.getValue("card_ao_ma").attachedItemIds)
        assertEquals(listOf("item_common_coralcrush_gauntlets"), byCardId.getValue("card_quy_du_bong_toi").attachedItemIds)
        assertEquals(listOf("item_common_locket_iron_solari"), byCardId.getValue("card_dau_hieu_xuan_sang").attachedItemIds)
        assertEquals(listOf("item_shadow_totem_rare"), byCardId.getValue("card_hau_dai_vien").attachedItemIds)
        assertEquals(listOf("item_phage"), byCardId.getValue("card_nghe_nhan").attachedItemIds)
        assertEquals(listOf("item_mana_potion_cost"), byCardId.getValue("card_dau_an_tu_than").attachedItemIds)
        assertEquals(listOf("item_common_serrated_dirk", "item_studded_leather"), byCardId.getValue("card_ren_hac_dao").attachedItemIds)
        assertEquals(listOf("item_tear_of_the_goddess"), byCardId.getValue("card_binh_minh_va_hoang_hon").attachedItemIds)

        // Verify rarity distribution: only COMMON and 3 RARE items (no EPIC/LEGENDARY)
        val allAttachedItems = lv20Deck.flatMap { it.attachedItemIds }.map { CardCatalog.getItem(it) }
        assertEquals(9, allAttachedItems.size)
        assertTrue(allAttachedItems.all { it.rarity == Rarity.COMMON || it.rarity == Rarity.RARE })
        assertEquals(3, allAttachedItems.count { it.rarity == Rarity.RARE })

        // Functional check: Lv20 Nghệ Nhân (+2|+2 -> 5|4) recalls 4-Atk enemy; Hậu Đài Viên spawns copy; spell discounts apply
        val artisanEntry = byCardId.getValue("card_nghe_nhan")
        val stagehandEntry = byCardId.getValue("card_hau_dai_vien")
        val deathMarkEntry = byCardId.getValue("card_dau_an_tu_than")
        val dawnDuskEntry = byCardId.getValue("card_binh_minh_va_hoang_hon")
        val renEntry = byCardId.getValue("card_ren_hac_dao")
        val heraldEntry = byCardId.getValue("card_dau_hieu_xuan_sang")
        val fiendEntry = byCardId.getValue("card_quy_du_bong_toi")

        val handFromEntry: (DeckCardEntry) -> com.example.model.HandCardInstance = { e ->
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
        val artisanHand = handFromEntry(artisanEntry)
        val stagehandHand = handFromEntry(stagehandEntry)
        val deathMarkHand = handFromEntry(deathMarkEntry)
        val dawnDuskHand = handFromEntry(dawnDuskEntry)
        val renHand = handFromEntry(renEntry)
        val heraldHand = handFromEntry(heraldEntry)
        val fiendHand = handFromEntry(fiendEntry)

        val ghostEntry = byCardId.getValue("card_ao_ma")
        val ghostHand = handFromEntry(ghostEntry)

        val enemy4Atk = UnitOnBoard("e_4", CardCatalog.getCard("card_badgerbear"), ownerIsPlayer = false, power = 4, health = 4, maxHealth = 4, keywords = emptySet())
        var s = baseZedState(enemyBoard = listOf(enemy4Atk)).copy(
            playerMana = 10,
            playerHand = listOf(artisanHand, stagehandHand, deathMarkHand, dawnDuskHand, renHand, heraldHand, fiendHand, ghostHand)
        )
        assertEquals(2, s.effectivePlayCost(deathMarkHand))
        assertEquals(4, s.effectivePlayCost(dawnDuskHand))
        val (validEnemies, _) = CombatEngine.getValidSpellTargetIds(s, artisanHand)
        assertTrue("Lv20 Nghe Nhan (5|4) should be able to target 4-Atk enemy", validEnemies.contains("e_4"))

        s = SpellResolver.playCardFromHand(s, artisanHand.instanceId, targetUnitId = "e_4", rng = Random(11))
        val artisanBoard = s.playerBoard.first { it.template.id == "card_nghe_nhan" }
        assertEquals(5, artisanBoard.power)
        assertEquals(4, artisanBoard.health)
        assertFalse(s.enemyBoard.any { it.instanceId == "e_4" })

        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, stagehandHand.instanceId, targetUnitId = null, rng = Random(11))
        assertEquals(2, s.playerBoard.count { it.template.id == "card_hau_dai_vien" })

        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, renHand.instanceId, rng = Random(11))
        val renBoard = s.playerBoard.first { it.template.id == "card_ren_hac_dao" }
        assertEquals(5, renBoard.power)
        assertEquals(4, renBoard.health)
        assertTrue(renBoard.keywords.contains(Keyword.CHALLENGER))
        assertTrue(renBoard.keywords.contains(Keyword.QUICK_ATTACK))

        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, heraldHand.instanceId, rng = Random(11))
        assertTrue(s.playerBoard.first { it.template.id == "card_dau_hieu_xuan_sang" }.hasBarrier)

        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, fiendHand.instanceId, rng = Random(11))
        assertTrue(s.playerBoard.first { it.template.id == "card_quy_du_bong_toi" }.keywords.contains(Keyword.OVERWHELM))

        val handCountBeforeGhost = s.playerHand.size
        s = s.copy(playerMana = 10, priorityHolder = PriorityHolder.PLAYER)
        s = SpellResolver.playCardFromHand(s, ghostHand.instanceId, targetUnitId = renBoard.instanceId, rng = Random(11))
        assertTrue(s.playerBoard.first { it.instanceId == renBoard.instanceId }.keywords.contains(Keyword.ELUSIVE))
        // Playing Ghost removes 1 card from hand and draws 1 card via Elixir of Skill -> net hand size unchanged
        assertEquals(handCountBeforeGhost, s.playerHand.size)
    }

    @Test
    fun `zed epic relic R0191 grants 1-3 deathless and powers living shadows everywhere even off board`() {
        val relic = CardCatalog.getRelic("R0191")
        assertEquals("Song Trảo Bóng Tối", relic.name)
        assertEquals(Rarity.EPIC, relic.rarity)
        assertEquals(1, relic.bonusPower)
        assertEquals(3, relic.bonusHealth)
        assertEquals(Keyword.DEATHLESS, relic.grantedKeyword)
        assertNotNull(com.example.ui.screens.relicArtworkRes("R0191"))
        assertTrue(com.example.model.RelicLoadoutLogic.defaultOwnedRelicIds().contains("R0191"))

        // 1) Bearer Zed receives +1|+3 and Deathless when summoned
        val zedHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_zed"))
        var state = baseZedState().copy(
            equippedRelics = listOf(relic),
            playerHand = listOf(zedHand),
            playerMana = 10
        )
        state = SpellResolver.playCardFromHand(state, zedHand.instanceId, rng = Random(7))
        val zedUnit = state.playerBoard.first { it.template.id == "card_zed" }
        assertEquals(4, zedUnit.power)
        assertEquals(5, zedUnit.health)
        assertTrue(zedUnit.hasDeathless)
        assertTrue(zedUnit.keywords.contains(Keyword.DEATHLESS))

        // 2) Active even when Zed is NOT on the board
        val allyUnit = UnitOnBoard(
            instanceId = "ally_1",
            template = CardCatalog.getCard("card_nghe_nhan"),
            ownerIsPlayer = true,
            power = 3,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val shadowshiftHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_zed_ao_anh_bong_dem"), isCreated = true)
        var offBoardState = baseZedState(playerBoard = listOf(allyUnit)).copy(
            equippedRelics = listOf(relic),
            playerHand = listOf(shadowshiftHand),
            playerMana = 10
        )
        offBoardState = SpellResolver.playCardFromHand(offBoardState, shadowshiftHand.instanceId, targetUnitId = "ally_1", rng = Random(11))
        offBoardState = SpellResolver.resolveSpellStack(offBoardState, Random(11))
        val shadow1 = offBoardState.playerBoard.first { it.template.id == "card_living_shadow" }
        assertEquals(1, offBoardState.playerLivingShadowStatBonus)
        assertEquals(4, shadow1.power)
        assertEquals(3, shadow1.health)
        assertTrue(offBoardState.livingShadowRandomKeywordGrantedThisRound)
        assertTrue(shadow1.keywords.any { it in Keyword.sharablePool })

        // 3) Second Living Shadow in the same round buffs all shadows (+2|+2 total) but grants NO 2nd random keyword
        val shadow2Hand = RoundEngine.createHandInstance(CardCatalog.getCard("card_living_shadow"), isCreated = true)
        offBoardState = offBoardState.copy(
            playerHand = offBoardState.playerHand + shadow2Hand,
            priorityHolder = PriorityHolder.PLAYER,
            playerMana = 10
        )
        offBoardState = SpellResolver.playCardFromHand(offBoardState, shadow2Hand.instanceId, rng = Random(13))
        assertEquals(2, offBoardState.playerLivingShadowStatBonus)
        val boardShadows = offBoardState.playerBoard.filter { it.template.id == "card_living_shadow" }
        assertEquals(2, boardShadows.size)
        assertTrue(boardShadows.all { it.power == 5 + it.spiritStacks && it.health == 4 + it.spiritStacks })
        val secondShadow = boardShadows.last()
        assertFalse(
            "Second Living Shadow in same round must not get a random sharable keyword",
            secondShadow.keywords.any { it in Keyword.sharablePool }
        )

        // Check everywhere stat bonus is reflected in hand / inspection
        val shadowInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_living_shadow"), isCreated = true)
        val handInspected = com.example.ui.components.CardInspectionHelper.fromHandCard(shadowInHand, offBoardState)
        assertEquals(5, handInspected.effectivePower)
        assertEquals(4, handInspected.effectiveHealth)
        assertTrue(handInspected.modifiers.any { it.title == "Song Trảo Bóng Tối" && it.detail == "+2|+2" })

        // 4) Next round resets random keyword flag so the first Living Shadow in Round 2 gets a keyword + +1|+1 everywhere
        val round2Start = RoundEngine.advanceToNextRound(offBoardState, mutableListOf(), rng = Random(17))
        val expectedRound2StartBonus = if (shadow1.hasDeathless) 3 else 2
        assertEquals(expectedRound2StartBonus, round2Start.playerLivingShadowStatBonus)
        assertFalse(round2Start.livingShadowRandomKeywordGrantedThisRound)
        val round2ShadowHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_living_shadow"), isCreated = true)
        val round2After = SpellResolver.playCardFromHand(
            round2Start.copy(
                playerHand = round2Start.playerHand + round2ShadowHand,
                priorityHolder = PriorityHolder.PLAYER,
                playerMana = 10
            ),
            round2ShadowHand.instanceId,
            rng = Random(19)
        )
        assertEquals(expectedRound2StartBonus + 1, round2After.playerLivingShadowStatBonus)
        assertTrue(round2After.livingShadowRandomKeywordGrantedThisRound)
        val round2Shadow = round2After.playerBoard.last { it.template.id == "card_living_shadow" }
        assertTrue(
            round2Shadow.power >= 3 + expectedRound2StartBonus + 1 &&
                round2Shadow.health >= 2 + expectedRound2StartBonus + 1
        )
        assertTrue(round2Shadow.keywords.any { it in Keyword.sharablePool })

        // 5) Non-Zed bearer does NOT trigger Living Shadow everywhere power, though bearer still gets +1|+3 Deathless
        val aniviaShadowHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_living_shadow"), isCreated = true)
        val nonZedState = baseZedState().copy(
            championId = "champ_anivia",
            equippedRelics = listOf(relic),
            playerHand = listOf(aniviaShadowHand),
            playerMana = 10
        )
        val afterNonZedShadow = SpellResolver.playCardFromHand(nonZedState, aniviaShadowHand.instanceId, rng = Random(23))
        val plainShadow = afterNonZedShadow.playerBoard.first { it.template.id == "card_living_shadow" }
        assertEquals(0, afterNonZedShadow.playerLivingShadowStatBonus)
        assertFalse(afterNonZedShadow.livingShadowRandomKeywordGrantedThisRound)
        assertEquals(3, plainShadow.power)
        assertEquals(2, plainShadow.health)
        assertFalse(plainShadow.keywords.any { it in Keyword.sharablePool })
    }
}
