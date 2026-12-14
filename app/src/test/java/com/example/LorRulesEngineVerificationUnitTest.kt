package com.example

import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.PriorityHolder
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTargetingSpec
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.EffectScope
import com.example.model.HandCardInstance
import com.example.model.ItemCategory
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.SpellSpeed
import com.example.model.TargetSide
import com.example.model.TargetType
import com.example.model.UnitOnBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LorRulesEngineVerificationUnitTest {

    @Test
    fun `group 1 double attack vs barrier tough overwhelm, ghost block, challenger bypass and barrier cleanup`() {
        // 1A. Double Attack (5 atk, Overwhelm) vs Tough Barrier (3 hp):
        // Strike 1 (Quick Attack) pops Barrier (0 dmg) and strips Keyword.BARRIER;
        // Strike 2 hits 3hp Tough -> Tough absorbs 1 (4 dmg total): 3 kills blocker, 1 Overwhelm hits enemy Nexus.
        val dblOverwhelm = UnitOnBoard(
            instanceId = "p_dbl",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 5,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.DOUBLE_ATTACK, Keyword.OVERWHELM)
        )
        val toughBarrierBlocker = UnitOnBoard(
            instanceId = "e_tb",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.TOUGH, Keyword.BARRIER),
            hasBarrier = true
        )
        val combatResult = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(dblOverwhelm),
                enemyBoard = listOf(toughBarrierBlocker),
                attackingUnitIds = listOf("p_dbl"),
                blockPairings = mapOf("p_dbl" to "e_tb")
            ).copy(enemyNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertTrue(combatResult.enemyBoard.isEmpty())
        // Strike 1 (5 Overwhelm vs 3HP Barrier) overflows 5-3=2; Strike 2 (5 Overwhelm vs 3HP Tough=4 lethal) overflows 5-4=1 -> 17 HP!
        // Because blocker survived Strike 1 via Barrier, blocker strikes back simultaneously during Strike 2 (4 - 2 = 2 HP).
        assertEquals(17, combatResult.enemyNexusHp)
        assertEquals(2, combatResult.playerBoard.single().health)

        // 1B. Ghost Block: non-Overwhelm confirmedBlockedAttackerId deals 0 Nexus dmg if blocker dies pre-strike
        val normalAttacker = UnitOnBoard("p_norm", CardCatalog.getCard("card_cithria"), true, 5, 5, 5, emptySet())
        val ghostResult = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(normalAttacker),
                enemyBoard = emptyList(),
                attackingUnitIds = listOf("p_norm"),
                blockPairings = emptyMap(),
                confirmedBlockedAttackerIds = setOf("p_norm")
            ).copy(enemyNexusHp = 20),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(20, ghostResult.enemyNexusHp)

        // 1C. Challenger forcedByChallenge bypasses Elusive/Fearsome/Brash and allows CANT_BLOCK, IMMOBILE, and pre-combat STUN
        val elusiveBrashFearsome = UnitOnBoard(
            instanceId = "p_ebf",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = true,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.ELUSIVE, Keyword.FEARSOME, Keyword.BRASH, Keyword.CHALLENGER)
        )
        val vanillaEnemy = UnitOnBoard("e_van", CardCatalog.getCard("card_cithria"), false, 1, 2, 2, emptySet())
        val immobileEnemy = UnitOnBoard("e_imm", CardCatalog.getCard("card_cithria"), false, 2, 4, 4, setOf(Keyword.IMMOBILE))
        val cantBlockEnemy = UnitOnBoard("e_cb", CardCatalog.getCard("card_cithria"), false, 2, 4, 4, setOf(Keyword.CANT_BLOCK))
        val stunnedEnemy = UnitOnBoard("e_stn", CardCatalog.getCard("card_cithria"), false, 2, 5, 5, emptySet(), isStunned = true)
        assertFalse(vanillaEnemy.canBlockAttacker(elusiveBrashFearsome, forcedByChallenge = false))
        assertTrue(vanillaEnemy.canBlockAttacker(elusiveBrashFearsome, forcedByChallenge = true))
        assertFalse(cantBlockEnemy.canBlock)
        assertTrue(cantBlockEnemy.canBeChallenged)
        assertTrue(cantBlockEnemy.canBlockAttacker(elusiveBrashFearsome, forcedByChallenge = true))
        assertFalse(immobileEnemy.canBlock)
        assertTrue(immobileEnemy.canBeChallenged)
        assertTrue(immobileEnemy.canBlockAttacker(elusiveBrashFearsome, forcedByChallenge = true))
        assertFalse(stunnedEnemy.canBlock)
        assertTrue(stunnedEnemy.canBeChallenged)
        assertTrue(stunnedEnemy.canBlockAttacker(elusiveBrashFearsome, forcedByChallenge = true))

        var challState = testBaseState(
            playerBoard = listOf(elusiveBrashFearsome),
            enemyBoard = listOf(vanillaEnemy, immobileEnemy, cantBlockEnemy, stunnedEnemy),
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            attackingUnitIds = listOf("p_ebf")
        )
        challState = CombatEngine.selectChallengerAttacker(challState, "p_ebf")
        val okImm = CombatEngine.assignChallengerTarget(challState, "p_ebf", "e_imm")
        assertEquals("e_imm", okImm.challengedPairings["p_ebf"])
        val okChallenge = CombatEngine.assignChallengerTarget(challState, "p_ebf", "e_cb")
        assertEquals("e_cb", okChallenge.challengedPairings["p_ebf"])
        // Pre-combat Stunned blocker forced via Challenger participates in combat and strikes back if surviving
        val stunnedChallengedCombat = CombatEngine.resolveCombatResolution(
            testBaseState(
                playerBoard = listOf(elusiveBrashFearsome),
                enemyBoard = listOf(stunnedEnemy),
                attackingUnitIds = listOf("p_ebf"),
                blockPairings = mapOf("p_ebf" to "e_stn")
            ),
            playerIsAttacking = true,
            logs = mutableListOf()
        )
        assertEquals(2, stunnedChallengedCombat.playerBoard.single().health)
        assertEquals(1, stunnedChallengedCombat.enemyBoard.single().health)

        // 1D. Barrier shield clears on damage pop AND at round end (temporary round Barrier also strips keyword)
        val barrierDamaged = CombatEngine.damageUnit(
            testBaseState(
                playerBoard = listOf(
                    UnitOnBoard(
                        "p_bar", CardCatalog.getCard("card_cithria"), true, 2, 2, 2,
                        keywords = setOf(Keyword.BARRIER), hasBarrier = true
                    )
                )
            ),
            unitId = "p_bar",
            isEnemy = false,
            damage = 3,
            logs = mutableListOf()
        ).playerBoard.single()
        assertFalse(barrierDamaged.hasBarrier)

        val barrierRoundEnd = CombatEngine.advanceToNextRound(
            testBaseState(
                playerBoard = listOf(
                    UnitOnBoard(
                        "p_bar2", CardCatalog.getCard("card_cithria"), true, 2, 2, 2,
                        keywords = setOf(Keyword.BARRIER), hasBarrier = true
                    )
                )
            ).copy(roundTempKeywords = mapOf("p_bar2" to setOf(Keyword.BARRIER))),
            mutableListOf()
        ).playerBoard.single()
        assertFalse(barrierRoundEnd.hasBarrier)
        assertFalse(barrierRoundEnd.keywords.contains(Keyword.BARRIER))
    }

    @Test
    fun `group 2 toss deep, evolve sharable pool, forge lifecycle, reforge blade, and improvise`() {
        // 2A. Toss skips Champions and removes non-Champions from bottom, triggering Deep at <= 15
        val luxChamp = CardCatalog.getCard("card_lux")
        val cithria = CardCatalog.getCard("card_cithria")
        val deck = List(15) { HandCardInstance("d_$it", cithria, effectiveCost = cithria.cost) } +
            listOf(
                HandCardInstance("d_lux", luxChamp, effectiveCost = luxChamp.cost),
                HandCardInstance("d_bot", cithria, effectiveCost = cithria.cost)
            )
        val deepUnit = UnitOnBoard("p_deep", cithria, true, 3, 3, 3, setOf(Keyword.DEEP))
        val tossedState = CombatEngine.tossCards(
            testBaseState(playerBoard = listOf(deepUnit)).copy(playerDrawPile = deck),
            count = 2,
            isPlayer = true,
            logs = mutableListOf()
        )
        assertEquals(15, tossedState.playerDrawPile.size)
        assertEquals("d_lux", tossedState.playerDrawPile.last().instanceId) // Champion skipped at bottom
        val afterDeep = tossedState.playerBoard.single()
        assertTrue(afterDeep.hasDeepBonusApplied)
        assertEquals(6, afterDeep.power)
        assertEquals(6, afterDeep.health)

        // 2B. Evolve requires >= 6 unique positive keywords and canRandomGen=false excludes Hallowed/Evolve/Deep from sharablePool
        assertFalse(Keyword.HALLOWED in Keyword.sharablePool)
        assertFalse(Keyword.EVOLVE in Keyword.sharablePool)
        assertFalse(Keyword.DEEP in Keyword.sharablePool)
        assertFalse(Keyword.DOUBLE_ATTACK in Keyword.sharablePool)
        assertFalse(Keyword.SCOUT in Keyword.sharablePool)
        assertFalse(Keyword.LURK in Keyword.sharablePool)
        val evolveUnit = UnitOnBoard(
            "p_ev", cithria, true, 2, 2, 2,
            keywords = setOf(
                Keyword.EVOLVE, Keyword.TOUGH, Keyword.OVERWHELM,
                Keyword.QUICK_ATTACK, Keyword.CHALLENGER, Keyword.ELUSIVE, Keyword.FURY
            )
        )
        val evolved = CombatEngine.refreshEvolveAndSeenKeywords(
            testBaseState(playerBoard = listOf(evolveUnit)),
            mutableListOf()
        ).playerBoard.single()
        assertTrue(evolved.hasEvolveBonusApplied)
        assertEquals(4, evolved.power)
        assertEquals(4, evolved.health)

        // 2C. Forge grants +1|+1 directly if unequipped, or buffs equipped Equipment +1|+1 and persists across hand return
        var forgeState = testBaseState(
            playerBoard = listOf(UnitOnBoard("p_fg", cithria, true, 2, 2, 2, emptySet()))
        )
        forgeState = CombatEngine.forgeUnit(forgeState, "p_fg", isPlayer = true)
        var fgUnit = forgeState.playerBoard.single()
        assertNull(fgUnit.equippedGear)
        assertEquals(0, fgUnit.equippedGearForgeBonus)
        assertEquals(3, fgUnit.power)
        assertEquals(3, fgUnit.health)

        // Now equip a real Equipment and Forge it -> equippedGearForgeBonus increments and persists when returned to hand
        val testEquip = CardCatalog.getCard("card_imp_pot_lid")
        forgeState = forgeState.copy(
            playerHand = listOf(HandCardInstance("hc_eq", testEquip, effectiveCost = testEquip.cost))
        )
        forgeState = CombatEngine.playCardFromHand(forgeState, "hc_eq", targetUnitId = "p_fg")
        forgeState = CombatEngine.forgeUnit(forgeState, "p_fg", isPlayer = true)
        fgUnit = forgeState.playerBoard.single()
        assertEquals("card_imp_pot_lid", fgUnit.equippedGear?.id)
        assertEquals(1, fgUnit.equippedGearForgeBonus)
        assertEquals(6, fgUnit.power) // 3 (unequipped forged) + 2 (weapon) + 1 (forge on weapon)
        assertEquals(4, fgUnit.health)

        val returnedFromForge = CombatEngine.removeUnit(forgeState, "p_fg", isEnemy = false, logs = mutableListOf())
        val returnedEq = returnedFromForge.playerHand.single { it.template.id == "card_imp_pot_lid" }
        assertEquals(1, returnedEq.bonusPower)
        assertEquals(1, returnedEq.bonusHealth)
        assertTrue(returnedEq.usedThisRound)

        val afterSilenceForge = CombatEngine.silenceUnit(forgeState, "p_fg", isEnemy = false, isSpell = false)
            .playerBoard.single()
        assertNull(afterSilenceForge.equippedGear)
        assertEquals(0, afterSilenceForge.equippedGearForgeBonus)
        assertEquals(2, afterSilenceForge.power)
        assertEquals(2, afterSilenceForge.maxHealth)

        // 2D. Reforge generates 3 missing fragments; Blade of the Exile is created only after all 3 fragments are played
        var reforgeState = testBaseState(
            playerBoard = listOf(UnitOnBoard("p_rf_ally", cithria, true, 2, 2, 2, emptySet()))
        )
        reforgeState = CombatEngine.triggerReforge(reforgeState, isPlayer = true, rng = Random(42))
        reforgeState = CombatEngine.triggerReforge(reforgeState, isPlayer = true, rng = Random(42))
        reforgeState = CombatEngine.triggerReforge(reforgeState, isPlayer = true, rng = Random(42))
        assertEquals(3, reforgeState.playerReforgeFragments.size)
        assertEquals(3, reforgeState.playerHand.size)
        assertFalse(reforgeState.playerHand.any { it.template.id == "card_blade_of_the_exile" })

        for (frag in reforgeState.playerHand.toList()) {
            reforgeState = CombatEngine.playCardFromHand(reforgeState, frag.instanceId, targetUnitId = "p_rf_ally")
            reforgeState = CombatEngine.resolveSpellStack(reforgeState)
        }
        assertTrue(reforgeState.playerReforgeFragments.isEmpty())
        assertTrue(reforgeState.playerReforgeFragmentsUsed.isEmpty())
        assertEquals("card_blade_of_the_exile", reforgeState.playerHand.last().template.id)

        // Cast Blade of the Exile permanently buffs target ally (+2|+0, Quick Attack, Overwhelm)
        val bladeTarget = UnitOnBoard("p_bl", cithria, true, 2, 2, 2, emptySet())
        var bladeState = testBaseState(
            playerBoard = listOf(bladeTarget),
            playerHand = listOf(HandCardInstance("hc_blade", CardCatalog.getCard("card_blade_of_the_exile"), effectiveCost = 1))
        )
        bladeState = CombatEngine.playCardFromHand(bladeState, "hc_blade", targetUnitId = "p_bl")
        bladeState = CombatEngine.resolveSpellStack(bladeState)
        val buffedBlade = bladeState.playerBoard.single()
        assertEquals(4, buffedBlade.power)
        assertTrue(buffedBlade.keywords.containsAll(setOf(Keyword.QUICK_ATTACK, Keyword.OVERWHELM)))

        // 2E. Improvise draws from 8-weapon diminishing pool, refreshes at 1 remaining, and Combat Reel gives 1 spell mana on Attack
        var impPoolState = testBaseState(
            playerBoard = listOf(UnitOnBoard("p_imp", cithria, true, 3, 3, 3, emptySet()))
        )
        val drawnIds = mutableListOf<String>()
        repeat(8) {
            impPoolState = CombatEngine.improviseUnit(impPoolState, "p_imp", isPlayer = true, rng = Random(it))
            drawnIds += impPoolState.playerBoard.single().equippedGear!!.id
        }
        assertEquals(8, drawnIds.toSet().size) // first 8 drawn cover all 8 unique improvised weapons before resetting
        assertEquals(CardCatalog.improvisedWeaponIds.toSet(), impPoolState.playerImprovisePool.toSet())

        val reelState = CombatEngine.commitPlayerAttack(
            testBaseState(
                playerBoard = listOf(
                    UnitOnBoard(
                        "p_reel", cithria, true, 4, 3, 3, emptySet(),
                        equippedGear = CardCatalog.getCard("card_imp_fishing_rod"),
                        equippedGearName = CardCatalog.getCard("card_imp_fishing_rod").name
                    )
                ),
                phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
                attackingUnitIds = listOf("p_reel")
            ).copy(playerSpellMana = 0)
        )
        assertEquals(1, reelState.playerSpellMana)
    }

    @Test
    fun `group 3 silence hp clamping and capture release, recall keeps items and lurk, deathless vs obliterate vs ephemeral slay`() {
        val cithria = CardCatalog.getCard("card_cithria")
        val prisoner = UnitOnBoard("e_pris", cithria, false, 3, 3, 3, emptySet())
        // Damaged unit with captured prisoner & buff: 5/1 with maxHealth 6 (baseHealth=2) -> Silence keeps HP at 1, maxHealth at 2, releases prisoner
        val damagedCaptor = UnitOnBoard(
            instanceId = "p_cap",
            template = cithria,
            ownerIsPlayer = true,
            power = 5,
            health = 1,
            maxHealth = 6,
            keywords = setOf(Keyword.OVERWHELM),
            capturedUnits = listOf(prisoner)
        )
        val afterSilenceCap = CombatEngine.silenceUnit(
            testBaseState(playerBoard = listOf(damagedCaptor), enemyBoard = emptyList()),
            unitId = "p_cap",
            isEnemy = false,
            isSpell = false
        )
        val silencedCap = afterSilenceCap.playerBoard.single()
        assertEquals(2, silencedCap.power)
        assertEquals(2, silencedCap.maxHealth)
        assertEquals(1, silencedCap.health)
        assertTrue(silencedCap.capturedUnits.isEmpty())
        assertEquals(1, afterSilenceCap.enemyBoard.size)

        // Recall preserves PoC attachedItems & playerLurkBonus while resetting combat buffs/damage
        val itemBuff = ItemTemplate(
            id = "test_item_rec",
            name = "Giáp Đinh",
            rarity = Rarity.COMMON,
            category = ItemCategory.STAT_KEYWORD,
            description = "+1|+1",
            bonusPower = 1,
            bonusHealth = 1
        )
        val lurkUnit = UnitOnBoard(
            instanceId = "p_lurk_rec",
            template = cithria.copy(keywords = setOf(Keyword.LURK), subtype = "LURKER"),
            ownerIsPlayer = true,
            power = 10,
            health = 1,
            maxHealth = 8,
            keywords = setOf(Keyword.LURK, Keyword.OVERWHELM),
            attachedItems = listOf(itemBuff)
        )
        val afterRecall = CombatEngine.recallUnit(
            testBaseState(playerBoard = listOf(lurkUnit)).copy(playerLurkBonus = 3),
            unitId = "p_lurk_rec",
            isEnemy = false,
            isSpell = false
        )
        assertTrue(afterRecall.playerBoard.isEmpty())
        val recalledCard = afterRecall.playerHand.single()
        assertEquals(listOf(itemBuff), recalledCard.attachedItems)
        assertEquals(1, recalledCard.bonusPower) // item(+1) only; Lurk applies dynamically on summon without double-counting
        assertEquals(1, recalledCard.bonusHealth)
        val resummonedLurker = CombatEngine.playCardFromHand(
            afterRecall.copy(playerMana = 5),
            recalledCard.instanceId
        ).playerBoard.single()
        assertEquals(6, resummonedLurker.power) // base(2) + item(1) + lurk(3) = 6

        // Deathless revives stunned with 1 HP; Obliterate bypasses Deathless; Ephemeral round-end death does NOT count as Slay
        val deathlessUnit = UnitOnBoard(
            "p_dl", cithria, true, 3, 2, 2, setOf(Keyword.DEATHLESS), hasDeathless = true
        )
        val afterKillDl = CombatEngine.removeUnit(
            testBaseState(playerBoard = listOf(deathlessUnit)),
            unitId = "p_dl",
            isEnemy = false,
            logs = mutableListOf()
        )
        val revivedDl = afterKillDl.playerBoard.single()
        assertEquals(1, revivedDl.health)
        assertTrue(revivedDl.isStunned)
        assertFalse(revivedDl.hasDeathless)

        val afterOblDl = CombatEngine.obliterateUnit(
            testBaseState(playerBoard = listOf(deathlessUnit)),
            unitId = "p_dl",
            isEnemy = false,
            isSpell = false
        )
        assertTrue(afterOblDl.playerBoard.isEmpty())

        val nasusAlly = UnitOnBoard("p_nasus", CardCatalog.getCard("card_nasus"), true, 2, 2, 2, emptySet())
        val ephemeralEnemy = UnitOnBoard("e_eph", cithria, false, 2, 2, 2, setOf(Keyword.EPHEMERAL))
        val afterRoundEph = CombatEngine.advanceToNextRound(
            testBaseState(playerBoard = listOf(nasusAlly), enemyBoard = listOf(ephemeralEnemy)),
            mutableListOf()
        )
        assertTrue(afterRoundEph.enemyBoard.isEmpty())
        assertEquals(0, afterRoundEph.playerSlainCount)
        assertEquals(2, afterRoundEph.playerBoard.first { it.instanceId == "p_nasus" }.power)
    }

    @Test
    fun `group 4 hallowed, lurk, flow spells and skills, new card tracking, ambush and disguise, attach`() {
        val cithria = CardCatalog.getCard("card_cithria")

        // 4A. Hallowed death increments counter and buffs leftmost attacker on combat & free attack
        val hallowedUnit = UnitOnBoard("p_hal", cithria, true, 2, 1, 1, setOf(Keyword.HALLOWED))
        val leftAttacker = UnitOnBoard("p_left", cithria, true, 2, 2, 2, emptySet())
        val rightAttacker = UnitOnBoard("p_right", cithria, true, 2, 2, 2, emptySet())
        var halState = CombatEngine.removeUnit(
            testBaseState(playerBoard = listOf(hallowedUnit, leftAttacker, rightAttacker)),
            unitId = "p_hal",
            isEnemy = false,
            logs = mutableListOf()
        )
        assertEquals(1, halState.playerHallowedDeadCount)

        halState = CombatEngine.startFreeAttack(halState, listOf("p_left", "p_right"), playerIsAttacking = true)
        assertEquals(3, halState.playerBoard.first { it.instanceId == "p_left" }.power) // +1|+0 from Hallowed
        assertEquals(2, halState.playerBoard.first { it.instanceId == "p_right" }.power)

        // 4B. Lurk triggers +1|+0 globally when top deck card has LURK
        val lurkTop = HandCardInstance("top_lurk", cithria.copy(keywords = setOf(Keyword.LURK), subtype = "LURKER"), effectiveCost = cithria.cost)
        val lurker = UnitOnBoard("p_lrk", cithria.copy(keywords = setOf(Keyword.LURK), subtype = "LURKER"), true, 2, 2, 2, setOf(Keyword.LURK))
        val lurkedState = CombatEngine.startFreeAttack(
            testBaseState(playerBoard = listOf(lurker)).copy(playerDrawPile = listOf(lurkTop)),
            listOf("p_lrk"),
            playerIsAttacking = true
        )
        assertTrue(lurkedState.playerLurkTriggeredThisRound)
        assertEquals(1, lurkedState.playerLurkBonus)
        assertEquals(3, lurkedState.playerBoard.single().power)

        // 4C. Flow & New Card tracking across Spell + Skill + Round Transition
        val testBurstSpell = CardTemplate(
            id = "test_flow_burst",
            name = "Phép Thử",
            region = Region.IONIA,
            type = CardType.SPELL,
            cost = 0,
            spellSpeed = SpellSpeed.BURST,
            description = "Phép thử nghiệm Flow.",
            effectType = CardEffectType.NONE,
            effectValue = 0,
            targeting = CardTargetingSpec(TargetType.NONE, TargetSide.NONE, 0, scope = EffectScope.NONE)
        )
        val testSkill = CardTemplate(
            id = "test_flow_skill",
            name = "Kỹ Năng Thử",
            region = Region.IONIA,
            type = CardType.SPELL,
            cost = 0,
            spellSpeed = SpellSpeed.SKILL,
            description = "Kỹ năng thử nghiệm Flow.",
            effectType = CardEffectType.DEAL_DAMAGE_NEXUS,
            effectValue = 1
        )
        var flowState = testBaseState(
            playerHand = listOf(
                HandCardInstance("hc_sp1", testBurstSpell, effectiveCost = 0),
                HandCardInstance("hc_sp2", testBurstSpell, effectiveCost = 0)
            )
        )
        assertTrue(flowState.isNewCard("test_flow_burst"))
        flowState = CombatEngine.playCardFromHand(flowState, "hc_sp1")
        assertFalse(flowState.isNewCard("test_flow_burst"))
        assertTrue(flowState.playedRegionsThisGame.contains(Region.IONIA))
        assertEquals(1, flowState.playerSpellsAndSkillsThisRound)
        flowState = CombatEngine.queueSkillToStack(flowState, testSkill, sourceIsPlayer = true)
        assertEquals(2, flowState.playerSpellsAndSkillsThisRound)
        assertFalse(flowState.isFlowActive)

        flowState = CombatEngine.advanceToNextRound(flowState, mutableListOf())
        assertTrue(flowState.isFlowActive)
        assertEquals(0, flowState.playerSpellsAndSkillsThisRound)
        assertEquals(2, flowState.playerSpellsAndSkillsLastRound)

        // 4D. Ambush (2|2 Bush -> Reveal preserving damage) & Disguise (revealed on damage)
        val ambushTemplate = cithria.copy(id = "card_ambush_tiger", name = "Hổ Tập Kích", basePower = 5, baseHealth = 4, keywords = setOf(Keyword.IMPACT))
        var (ambState, ambId) = CombatEngine.summonAmbushUnit(
            testBaseState(),
            HandCardInstance("hc_amb", ambushTemplate, effectiveCost = ambushTemplate.cost),
            isPlayer = true
        )
        val hiddenBush = ambState.playerBoard.single()
        assertTrue(hiddenBush.isHiddenAmbush)
        assertEquals(2, hiddenBush.power)
        assertEquals(2, hiddenBush.health)
        ambState = CombatEngine.damageUnit(ambState, ambId!!, isEnemy = false, damage = 1, logs = mutableListOf())
        ambState = CombatEngine.revealAmbushUnit(ambState, ambId, isPlayer = true)
        val revealedTiger = ambState.playerBoard.single()
        assertFalse(revealedTiger.isHiddenAmbush)
        assertEquals("Hổ Tập Kích", revealedTiger.template.name)
        assertEquals(5, revealedTiger.power)
        assertEquals(4, revealedTiger.maxHealth)
        assertEquals(3, revealedTiger.health) // preserved 1 damage taken while hidden!

        var disgState = CombatEngine.applyDisguise(ambState, ambId, CardCatalog.getCard("card_garen"), isPlayer = true)
        assertEquals("card_garen", disgState.playerBoard.single().disguisedAs?.id)
        disgState = CombatEngine.damageUnit(disgState, ambId, isEnemy = false, damage = 1, logs = mutableListOf())
        assertNull(disgState.playerBoard.single().disguisedAs)

        // 4E. Attach (Quấn Quýt) shares 1-slot equipment limit & returns cleanly on host leave play
        val yuumiAttach = CardTemplate(
            id = "test_attach_yuumi",
            name = "Yuumi Thử",
            region = Region.TARGON,
            type = CardType.UNIT,
            cost = 2,
            basePower = 2,
            baseHealth = 2,
            keywords = setOf(Keyword.SPELLSHIELD),
            description = "Quấn Quýt +2|+2 và Khiên Phép."
        )
        var attachState = CombatEngine.attachCardToUnit(
            testBaseState(playerBoard = listOf(UnitOnBoard("p_host_a", cithria, true, 2, 2, 2, emptySet()))),
            attachTemplate = yuumiAttach,
            hostId = "p_host_a",
            hostIsPlayer = true
        )
        val attachedHost = attachState.playerBoard.single()
        assertTrue(attachedHost.isAttachBond)
        assertEquals(4, attachedHost.power)
        assertEquals(4, attachedHost.health)
        assertTrue(attachedHost.hasSpellShield)

        attachState = CombatEngine.recallUnit(attachState, "p_host_a", isEnemy = false, isSpell = false)
        assertTrue(attachState.playerHand.any { it.template.id == "test_attach_yuumi" })
        assertTrue(attachState.playerHand.any { it.template.id == "card_cithria" })
    }

    @Test
    fun `group 5 equipment per round limit, stunned and scout free attack, capture cleanse summon, frostbite buffs, lv2 silence, rhasa spellshield`() {
        val cithria = CardCatalog.getCard("card_cithria")
        val equip = CardCatalog.getCard("card_imp_pot_lid")

        // 5A. Equipment 1-use-per-round: blocked in same round after holder dies, unlocked next round;
        // if played in Round 1 and holder dies in Round 2, equipment is playable immediately in Round 2.
        var eqState = testBaseState(
            playerBoard = listOf(UnitOnBoard("p_eq1", cithria, true, 2, 2, 2, emptySet())),
            playerHand = listOf(HandCardInstance("hc_eq1", equip, effectiveCost = 2))
        ).copy(playerMana = 10)
        eqState = CombatEngine.playCardFromHand(eqState, "hc_eq1", targetUnitId = "p_eq1")
        assertTrue(eqState.playerBoard.single().equipmentPlayedThisRound)

        eqState = CombatEngine.removeUnit(eqState, "p_eq1", isEnemy = false, logs = mutableListOf())
        val returnedSameRound = eqState.playerHand.single { it.template.id == "card_imp_pot_lid" }
        assertTrue(returnedSameRound.usedThisRound)
        assertFalse(eqState.canPlayCard(returnedSameRound))

        // Next round resets usedThisRound so equipment can be played again
        eqState = CombatEngine.advanceToNextRound(eqState, mutableListOf())
        val unlockedNextRound = eqState.playerHand.single { it.template.id == "card_imp_pot_lid" }
        assertFalse(unlockedNextRound.usedThisRound)
        eqState = eqState.copy(
            playerBoard = listOf(UnitOnBoard("p_eq2", cithria, true, 2, 2, 2, emptySet())),
            playerMana = 10
        )
        eqState = CombatEngine.playCardFromHand(eqState, unlockedNextRound.instanceId, targetUnitId = "p_eq2")
        // Advance to Round 3 (equipmentPlayedThisRound resets to false) -> kill holder in Round 3 -> equipment is playable immediately!
        eqState = CombatEngine.advanceToNextRound(eqState, mutableListOf())
        assertFalse(eqState.playerBoard.single().equipmentPlayedThisRound)
        eqState = CombatEngine.removeUnit(eqState, "p_eq2", isEnemy = false, logs = mutableListOf())
        val returnedCrossRound = eqState.playerHand.single { it.template.id == "card_imp_pot_lid" }
        assertFalse(returnedCrossRound.usedThisRound)
        eqState = eqState.copy(
            playerBoard = listOf(UnitOnBoard("p_eq3", cithria, true, 2, 2, 2, emptySet())),
            playerMana = 10
        )
        assertTrue(eqState.canPlayCard(returnedCrossRound))

        // 5B. Stunned ally can Free Attack & strikes; Scout Free Attack rallies Attack Token
        val stunnedScout = UnitOnBoard(
            "p_st_sc", cithria, true, 3, 3, 3,
            keywords = setOf(Keyword.SCOUT), isStunned = true
        )
        assertTrue(stunnedScout.canFreeAttack)
        val freeAtkCombat = CombatEngine.startFreeAttack(
            testBaseState(playerBoard = listOf(stunnedScout)).copy(
                playerHasAttackToken = false,
                enemyNexusHp = 20
            ),
            attackerIds = listOf("p_st_sc"),
            playerIsAttacking = true
        )
        val resolvedFreeAtk = CombatEngine.finishPlayerAttackCombat(freeAtkCombat)
        assertEquals(17, resolvedFreeAtk.enemyNexusHp)
        assertTrue(resolvedFreeAtk.playerHasAttackToken)
        assertTrue(resolvedFreeAtk.scoutUsedThisRound)

        // 5C. Capture release cleanses debuffs/damage and triggers Summon effects (ATTUNE -> +1 spell mana)
        val attuneCard = cithria.copy(id = "test_attune_unit", keywords = setOf(Keyword.ATTUNE), basePower = 3, baseHealth = 4)
        val beatenCaptive = UnitOnBoard(
            instanceId = "p_captive",
            template = attuneCard,
            ownerIsPlayer = true,
            power = 0,
            health = 1,
            maxHealth = 4,
            keywords = setOf(Keyword.ATTUNE),
            isStunned = true
        )
        val captor = UnitOnBoard(
            instanceId = "e_captor",
            template = cithria,
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = emptySet(),
            capturedUnits = listOf(beatenCaptive)
        )
        val afterRelease = CombatEngine.removeUnit(
            testBaseState(enemyBoard = listOf(captor)).copy(playerSpellMana = 0),
            unitId = "e_captor",
            isEnemy = true,
            logs = mutableListOf()
        )
        val releasedUnit = afterRelease.playerBoard.single()
        assertEquals("p_captive", releasedUnit.instanceId)
        assertEquals(3, releasedUnit.power)
        assertEquals(4, releasedUnit.health)
        assertFalse(releasedUnit.isStunned)
        assertEquals(1, afterRelease.playerSpellMana)

        // 5D. Frostbite sets power to 0 cleanly, allowing subsequent Power buffs in the same round
        var frostState = CombatEngine.frostbiteUnit(
            testBaseState(playerBoard = listOf(UnitOnBoard("p_fr", cithria, true, 4, 4, 4, emptySet()))),
            unitId = "p_fr",
            isEnemy = false,
            logs = mutableListOf()
        )
        assertEquals(0, frostState.playerBoard.single().effectivePower)
        val powerBuffSpell = CardTemplate(
            id = "test_frost_buff",
            name = "Tăng Sức",
            region = Region.DEMACIA,
            type = CardType.SPELL,
            cost = 1,
            spellSpeed = SpellSpeed.BURST,
            description = "+2|+0.",
            effectType = CardEffectType.BUFF_ALLY_STATS,
            effectValue = 2,
            targeting = CardTargetingSpec(TargetType.UNIT, TargetSide.ALLY, 1, scope = EffectScope.SINGLE_TARGET)
        )
        frostState = frostState.copy(
            playerHand = listOf(HandCardInstance("hc_fb", powerBuffSpell, effectiveCost = 1)),
            playerMana = 5
        )
        frostState = CombatEngine.playCardFromHand(frostState, "hc_fb", targetUnitId = "p_fr")
        assertEquals(2, frostState.playerBoard.single().effectivePower)

        // 5E. Silence on Leveled-Up Champion preserves Lv2 base stats while stripping extra buffs & keywords
        val garen = CardCatalog.getCard("card_garen")
        val lv2Garen = UnitOnBoard(
            instanceId = "p_garen2",
            template = garen,
            ownerIsPlayer = true,
            power = garen.basePower + garen.levelUpPowerBonus + 3,
            health = garen.baseHealth + garen.levelUpHealthBonus + 2,
            maxHealth = garen.baseHealth + garen.levelUpHealthBonus + 2,
            keywords = garen.keywords + Keyword.OVERWHELM,
            isLeveledUp = true
        )
        val silencedLv2Garen = CombatEngine.silenceUnit(
            testBaseState(playerBoard = listOf(lv2Garen)),
            unitId = "p_garen2",
            isEnemy = false,
            isSpell = false
        ).playerBoard.single()
        assertEquals(garen.basePower + garen.levelUpPowerBonus, silencedLv2Garen.power)
        assertEquals(garen.baseHealth + garen.levelUpHealthBonus, silencedLv2Garen.maxHealth)
        assertEquals(setOf(Keyword.SILENCE), silencedLv2Garen.keywords)
        assertTrue(silencedLv2Garen.isSilenced)

        // 5F. Rhasa respects SpellShield (pops SpellShield instead of killing protected enemy)
        val rhasa = CardCatalog.getCard("card_rhasa")
        val shieldedEnemy = UnitOnBoard(
            "e_ss", cithria, false, 3, 3, 3,
            keywords = setOf(Keyword.SPELLSHIELD), hasSpellShield = true
        )
        val afterRhasa = CombatEngine.playCardFromHand(
            testBaseState(
                enemyBoard = listOf(shieldedEnemy),
                playerHand = listOf(HandCardInstance("hc_rhasa", rhasa, effectiveCost = rhasa.cost))
            ).copy(playerMana = 10, playerAllyDiedThisRound = true),
            "hc_rhasa"
        )
        assertEquals(1, afterRhasa.enemyBoard.size)
        assertFalse(afterRhasa.enemyBoard.single().hasSpellShield)
        assertFalse(afterRhasa.enemyBoard.single().keywords.contains(Keyword.SPELLSHIELD))
    }
}
