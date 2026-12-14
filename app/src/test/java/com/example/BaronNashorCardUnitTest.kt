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
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.UnitOnBoard
import com.example.model.isTitanic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BaronNashorCardUnitTest {

    private fun baseState(
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        powerIds: List<String> = emptyList()
    ): CombatState {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        return CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = powerIds.map { CardCatalog.getPower(it) },
            mutators = emptyList(),
            playerNexusHp = 40,
            playerMaxHp = 40,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            playerMana = 10,
            playerMaxMana = 10,
            playerSpellMana = 3,
            playerHasAttackToken = true,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )
    }

    private fun baronUnit(
        instanceId: String = "baron_1",
        ownerIsPlayer: Boolean = false,
        health: Int = 200,
        power: Int = 2,
        keywords: Set<Keyword> = emptySet(),
        isFrostbitten: Boolean = false,
        frostbiteReduction: Int? = null
    ): UnitOnBoard {
        val tmpl = CardCatalog.getCard("card_baron_nashor")
        return UnitOnBoard(
            instanceId = instanceId,
            template = tmpl,
            ownerIsPlayer = ownerIsPlayer,
            power = power,
            health = health,
            maxHealth = 200,
            keywords = keywords,
            isFrostbitten = isFrostbitten,
            frostbiteReduction = frostbiteReduction
        )
    }

    private fun simpleUnit(
        instanceId: String,
        ownerIsPlayer: Boolean,
        power: Int,
        health: Int,
        keywords: Set<Keyword> = emptySet(),
        cardId: String = "card_cithria"
    ): UnitOnBoard {
        return UnitOnBoard(
            instanceId = instanceId,
            template = CardCatalog.getCard(cardId),
            ownerIsPlayer = ownerIsPlayer,
            power = power,
            health = health,
            maxHealth = health,
            keywords = keywords
        )
    }

    @Test
    fun `baron nashor card metadata matches specification and stays outside reward pool`() {
        val tmpl = CardCatalog.findCardOrNull("card_baron_nashor")
        assertNotNull(tmpl)
        tmpl!!
        assertEquals("Baron Nashor", tmpl.name)
        assertEquals(Region.RUNETERRA, tmpl.region)
        assertEquals(CardType.UNIT, tmpl.type)
        assertEquals(Rarity.EPIC, tmpl.rarity)
        assertEquals(9, tmpl.cost)
        assertEquals(2, tmpl.basePower)
        assertEquals(200, tmpl.baseHealth)
        assertFalse(tmpl.isCollectibleReward)
        assertTrue(tmpl.isTitanic())
        assertFalse(CardCatalog.collectibleRewardPool.any { it.id == "card_baron_nashor" })
    }

    @Test
    fun `baron nashor cannot be silenced recalled obliterated captured killed by non-damage gloom or transformed`() {
        val logs = mutableListOf<String>()
        val allyCaptor = simpleUnit("ally_tahm", ownerIsPlayer = true, power = 4, health = 8, cardId = "card_tahm_kench")
        val enemyBaron = baronUnit("enemy_baron", ownerIsPlayer = false)
        val playerBaron = baronUnit("player_baron", ownerIsPlayer = true)

        var s = baseState(
            playerBoard = listOf(allyCaptor, playerBaron),
            enemyBoard = listOf(enemyBaron)
        )

        // Silence
        s = CombatResolutionEngine.silenceUnit(s, "enemy_baron", isEnemy = true, isSpell = true, logs = logs)
        s = CombatResolutionEngine.silenceUnit(s, "player_baron", isEnemy = false, isSpell = true, logs = logs)
        assertFalse(s.enemyBoard.first { it.instanceId == "enemy_baron" }.isSilenced)
        assertFalse(s.playerBoard.first { it.instanceId == "player_baron" }.isSilenced)

        // Recall
        s = CombatResolutionEngine.recallUnit(s, "enemy_baron", isEnemy = true, isSpell = true, logs = logs)
        s = CombatResolutionEngine.recallUnit(s, "player_baron", isEnemy = false, isSpell = true, logs = logs)
        assertEquals(1, s.enemyBoard.count { it.instanceId == "enemy_baron" })
        assertEquals(1, s.playerBoard.count { it.instanceId == "player_baron" })
        assertTrue(s.playerHand.none { it.template.id == "card_baron_nashor" })

        // Obliterate
        s = CombatResolutionEngine.obliterateUnit(s, "enemy_baron", isEnemy = true, isSpell = true, logs = logs)
        s = CombatResolutionEngine.obliterateUnit(s, "player_baron", isEnemy = false, isSpell = true, logs = logs)
        assertEquals(1, s.enemyBoard.count { it.instanceId == "enemy_baron" })
        assertEquals(1, s.playerBoard.count { it.instanceId == "player_baron" })

        // Capture
        s = CombatResolutionEngine.captureUnit(
            state = s,
            captorId = "ally_tahm",
            captorIsPlayer = true,
            targetId = "enemy_baron",
            targetIsEnemy = true,
            isSpell = true,
            logs = logs
        )
        assertEquals(1, s.enemyBoard.count { it.instanceId == "enemy_baron" })
        assertTrue(s.playerBoard.first { it.instanceId == "ally_tahm" }.capturedUnits.isEmpty())

        // Non-damage kill (e.g., Kill spell / P0044 / Rhasa / Viego Despair)
        s = CombatResolutionEngine.removeUnit(s, "enemy_baron", isEnemy = true, logs = logs)
        s = CombatResolutionEngine.removeUnit(s, "player_baron", isEnemy = false, logs = logs)
        assertEquals(1, s.enemyBoard.count { it.instanceId == "enemy_baron" })
        assertEquals(1, s.playerBoard.count { it.instanceId == "player_baron" })

        // Ephemeral at Round End
        s = s.copy(
            enemyBoard = s.enemyBoard.map {
                if (it.instanceId == "enemy_baron") it.copy(keywords = it.keywords + Keyword.EPHEMERAL) else it
            },
            playerBoard = emptyList()
        )
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertEquals(1, s.enemyBoard.count { it.instanceId == "enemy_baron" })

        // Gloom stack >= 200 cannot kill Baron (not damage)
        s = CombatResolutionEngine.applyGloom(s, "enemy_baron", isEnemy = true, stacks = 250, logs = logs)
        val gloomedBaron = s.enemyBoard.firstOrNull { it.instanceId == "enemy_baron" }
        assertNotNull(gloomedBaron)
        assertTrue(gloomedBaron!!.health >= 1)

        // Transform blocked
        s = CombatEngine.transformPlayerUnitToTemplate(
            s.copy(playerBoard = listOf(baronUnit("player_baron_tx", ownerIsPlayer = true))),
            "player_baron_tx",
            CardCatalog.getCard("card_cithria"),
            logs
        )
        assertEquals("card_baron_nashor", s.playerBoard.first { it.instanceId == "player_baron_tx" }.template.id)
    }

    @Test
    fun `baron nashor dies normally when taking lethal damage`() {
        val logs = mutableListOf<String>()
        var s = baseState(enemyBoard = listOf(baronUnit("enemy_baron", ownerIsPlayer = false, health = 200)))

        s = CombatResolutionEngine.damageUnit(
            state = s,
            unitId = "enemy_baron",
            isEnemy = true,
            damage = 120,
            isSpell = true,
            logs = logs
        )
        assertEquals(80, s.enemyBoard.first { it.instanceId == "enemy_baron" }.health)

        s = CombatResolutionEngine.damageUnit(
            state = s,
            unitId = "enemy_baron",
            isEnemy = true,
            damage = 80,
            isSpell = false,
            logs = logs
        )
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "enemy_baron" })
        assertTrue(s.enemyGraveyard.any { it.id == "card_baron_nashor" })
    }

    @Test
    fun `enemy baron round end strikes all opponents first then baron strikes back then gains plus2 plus0`() {
        val logs = mutableListOf<String>()
        val playerWeak = simpleUnit("p_weak", ownerIsPlayer = true, power = 5, health = 2)
        val playerTank = simpleUnit("p_tank", ownerIsPlayer = true, power = 4, health = 5)
        val enemyBaron = baronUnit("e_baron", ownerIsPlayer = false, health = 200, power = 2)

        var s = baseState(
            playerBoard = listOf(playerWeak, playerTank),
            enemyBoard = listOf(enemyBaron)
        )

        // Round 1 end: p_weak (5) + p_tank (4) deal 9 dmg -> Baron 191 HP;
        // Baron (2 pow) strikes back -> p_weak (2 HP) dies, p_tank (5 HP) -> 3 HP;
        // Baron gains +2|+0 -> 4|191.
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))

        assertNull(s.playerBoard.firstOrNull { it.instanceId == "p_weak" })
        val tankAfterR1 = s.playerBoard.first { it.instanceId == "p_tank" }
        assertEquals(3, tankAfterR1.health)
        val baronAfterR1 = s.enemyBoard.first { it.instanceId == "e_baron" }
        assertEquals(4, baronAfterR1.power)
        assertEquals(191, baronAfterR1.health)

        // Round 2 end: p_tank (4) deals 4 dmg -> Baron 187 HP;
        // Baron (4 pow) kills p_tank (3 HP) and gains +2|+0 -> 6|187.
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertNull(s.playerBoard.firstOrNull { it.instanceId == "p_tank" })
        val baronAfterR2 = s.enemyBoard.first { it.instanceId == "e_baron" }
        assertEquals(6, baronAfterR2.power)
        assertEquals(187, baronAfterR2.health)
    }

    @Test
    fun `player sandbox baron round end executes identical strike and buff sequence against enemies`() {
        val logs = mutableListOf<String>()
        val playerBaron = baronUnit("p_baron", ownerIsPlayer = true, health = 200, power = 2)
        val enemySmall = simpleUnit("e_small", ownerIsPlayer = false, power = 3, health = 2)
        val enemyBig = simpleUnit("e_big", ownerIsPlayer = false, power = 6, health = 10)

        var s = baseState(
            playerBoard = listOf(playerBaron),
            enemyBoard = listOf(enemySmall, enemyBig)
        )

        s = RoundEngine.advanceToNextRound(s, logs, Random(1))

        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_small" })
        val bigAfter = s.enemyBoard.first { it.instanceId == "e_big" }
        assertEquals(8, bigAfter.health)
        val baronAfter = s.playerBoard.first { it.instanceId == "p_baron" }
        assertEquals(4, baronAfter.power)
        assertEquals(191, baronAfter.health)
    }

    @Test
    fun `baron killed by enemy round end strikes does not strike back or gain power`() {
        val logs = mutableListOf<String>()
        val heavyHitter = simpleUnit("p_heavy", ownerIsPlayer = true, power = 15, health = 3)
        val bystander = simpleUnit("p_bystander", ownerIsPlayer = true, power = 5, health = 5)
        val lowHpBaron = baronUnit("e_baron_low", ownerIsPlayer = false, health = 10, power = 6)

        val s = RoundEngine.advanceToNextRound(
            baseState(
                playerBoard = listOf(heavyHitter, bystander),
                enemyBoard = listOf(lowHpBaron)
            ),
            logs,
            Random(1)
        )

        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_baron_low" })
        assertEquals(3, s.playerBoard.first { it.instanceId == "p_heavy" }.health)
        assertEquals(5, s.playerBoard.first { it.instanceId == "p_bystander" }.health)
    }

    @Test
    fun `frostbitten baron deals 0 strike damage at round end then keeps +2 power next round`() {
        val logs = mutableListOf<String>()
        val enemyBaron = baronUnit(
            instanceId = "e_baron_frost",
            ownerIsPlayer = false,
            health = 200,
            power = 2,
            isFrostbitten = true,
            frostbiteReduction = 2
        )
        val ally = simpleUnit("p_ally", ownerIsPlayer = true, power = 3, health = 2)

        val s = RoundEngine.advanceToNextRound(
            baseState(
                playerBoard = listOf(ally),
                enemyBoard = listOf(enemyBaron)
            ),
            logs,
            Random(1)
        )

        val survivingAlly = s.playerBoard.first { it.instanceId == "p_ally" }
        assertEquals(2, survivingAlly.health)
        val baronNextRound = s.enemyBoard.first { it.instanceId == "e_baron_frost" }
        assertFalse(baronNextRound.isFrostbitten)
        assertEquals(4, baronNextRound.effectivePower)
        assertEquals(197, baronNextRound.health)
    }

    @Test
    fun `baron nashor is immune to possess viego lv2 steal and all oneshot spells and skills`() {
        val logs = mutableListOf<String>()
        val playerViegoLv2 = simpleUnit("p_viego", ownerIsPlayer = true, power = 6, health = 5, cardId = "card_viego")
            .copy(isLeveledUp = true)
        val enemyViegoLv2 = simpleUnit("e_viego", ownerIsPlayer = false, power = 6, health = 5, cardId = "card_viego")
            .copy(isLeveledUp = true)
        val playerBaron = baronUnit("p_baron", ownerIsPlayer = true, health = 180)
        val enemyBaron = baronUnit("e_baron", ownerIsPlayer = false, health = 180)
        val allyTahm = simpleUnit("p_tahm", ownerIsPlayer = true, power = 4, health = 8, cardId = "card_tahm_kench")

        var s = baseState(
            playerBoard = listOf(playerViegoLv2, playerBaron, allyTahm),
            enemyBoard = listOf(enemyViegoLv2, enemyBaron),
            powerIds = listOf("P0044")
        )

        // 1. Chiếm Hữu (POSSESS_UNIT) cannot steal enemy Baron onto player board
        s = CombatEngine.resolveSingleSpellEffect(
            state = s,
            card = CardCatalog.getCard("card_possession"),
            sourceIsPlayer = true,
            targetUnitId = "e_baron",
            logs = logs,
            rng = Random(1)
        )
        assertEquals(1, s.enemyBoard.count { it.instanceId == "e_baron" })
        assertEquals(0, s.playerBoard.count { it.instanceId == "e_baron" })

        // 2. Viego Lv2 Round Start cannot steal/kill either player Baron or enemy Baron
        s = RoundEngine.applyRoundStartHooks(s, isGameStart = false, rng = Random(1))
        assertEquals(1, s.enemyBoard.count { it.instanceId == "e_baron" })
        assertEquals(1, s.playerBoard.count { it.instanceId == "p_baron" })

        // 3. Sao Chổi Rơi (FALLING_COMET_OBLITERATE), Hầm Mộ (ENTOMB_UNIT), Chôn Vùi Dưới Băng (BURIED_IN_ICE)
        listOf("card_falling_comet", "card_lissandra_entomb", "card_chon_vui_duoi_bang").forEach { spellId ->
            s = CombatEngine.resolveSingleSpellEffect(
                state = s,
                card = CardCatalog.getCard(spellId),
                sourceIsPlayer = true,
                targetUnitId = "e_baron",
                logs = logs,
                rng = Random(1)
            )
            assertEquals("Baron must survive $spellId", 1, s.enemyBoard.count { it.instanceId == "e_baron" })
        }

        // 4. Khẩu Vị Lạ Kỳ (ACQUIRED_TASTE_CAPTURE) & Tuyệt Vọng Của Viego (VIEGO_DESPAIR)
        s = CombatEngine.resolveSingleSpellEffect(
            state = s,
            card = CardCatalog.getCard("card_acquired_taste"),
            sourceIsPlayer = true,
            targetUnitId = "e_baron",
            logs = logs,
            rng = Random(1)
        )
        assertEquals(1, s.enemyBoard.count { it.instanceId == "e_baron" })
        assertTrue(s.playerBoard.first { it.instanceId == "p_tahm" }.capturedUnits.isEmpty())

        s = CombatEngine.resolveSingleSpellEffect(
            state = s,
            card = CardCatalog.getCard("card_despair"),
            sourceIsPlayer = true,
            targetUnitId = "p_baron",
            logs = logs,
            rng = Random(1)
        )
        assertEquals(1, s.playerBoard.count { it.instanceId == "p_baron" })

        // 5. Rhasa Phân Ly (ON_SUMMON kill 2 weakest enemies) cannot kill enemy Baron
        val (sAfterRhasa, _) = SpellResolver.summonPlayerUnit(
            state = s.copy(enemyBoard = listOf(enemyBaron)),
            card = RoundEngine.createHandInstance(CardCatalog.getCard("card_rhasa")),
            logs = logs,
            rng = Random(1)
        )
        assertEquals(1, sAfterRhasa.enemyBoard.count { it.instanceId == "e_baron" })

        // 6. P0044 (An Tử: Round End kill all injured units) cannot kill injured Baron
        val sAfterRoundEnd = RoundEngine.advanceToNextRound(
            sAfterRhasa.copy(playerBoard = listOf(playerBaron)),
            logs,
            Random(1)
        )
        assertEquals(1, sAfterRoundEnd.enemyBoard.count { it.instanceId == "e_baron" })
        assertEquals(1, sAfterRoundEnd.playerBoard.count { it.instanceId == "p_baron" })
    }
}
