package com.example

import com.example.data.repository.GameRepository
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.PowerResolver
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.ChampionLoadout
import com.example.model.Keyword
import com.example.model.PowerCatalog
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.RunState
import com.example.model.UnitOnBoard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VladimirStarPowersUnitTest {

    private fun vladimirState(
        starLevel: Int = 6,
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
    fun `vladimir catalog star powers rarities and repository seeding`() = runBlocking {
        val champ = CardCatalog.getChampion("champ_vladimir")
        assertEquals("Vladimir", champ.name)
        assertEquals(Region.NOXUS, champ.region)
        assertEquals("card_vladimir", champ.cardId)
        assertEquals(6, champ.starPowers.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), champ.starPowers.map { it.starLevel })
        assertEquals(
            listOf(
                "Xung Kích Đỏ Thẫm",
                "Huyết Thuật",
                "Xung Kích Đỏ Thẫm II",
                "Nỗi Đau Bất Tận",
                "Dòng Chảy Năng Lượng",
                "Máu Độc"
            ),
            champ.starPowers.map { it.title }
        )
        assertEquals(
            listOf(Rarity.RARE, Rarity.EPIC, Rarity.EPIC, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY),
            champ.starPowers.map { it.rarity }
        )

        val repo = GameRepository(FakeGameDao())
        repo.ensureSeeded()
        val loadout = repo.championLoadouts.first()["champ_vladimir"]!!
        assertTrue(loadout.isUnlocked)
        assertEquals(6, loadout.starLevel)
        assertEquals(30, loadout.championLevel)
        assertEquals(
            setOf("vlad_bonus_star_1", "vlad_bonus_star_2", "vlad_bonus_star_3"),
            loadout.unlockedConstellationNodes.toSet()
        )
    }

    @Test
    fun `vladimir 1 star gives +2 +0 this round when ally survives player damage and resets next round`() {
        val ally = UnitOnBoard("ally1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val state1Star = vladimirState(starLevel = 1, playerBoard = listOf(ally))
        val logs = mutableListOf<String>()

        // Player-caused damage (fromAllyEffect = true) -> survives -> +2|+0 this round
        val afterSelfDmg = CombatResolutionEngine.damageUnit(
            state = state1Star,
            unitId = "ally1",
            isEnemy = false,
            damage = 1,
            isSpell = true,
            fromAllyEffect = true,
            logs = logs
        )
        val buffedAlly = afterSelfDmg.playerBoard.single()
        assertEquals(6, buffedAlly.power)
        assertEquals(3, buffedAlly.health)
        assertEquals(2, afterSelfDmg.roundTempPowerBuffs["ally1"])

        // Enemy-caused damage (fromAllyEffect = false) must NOT trigger 1★
        val afterEnemyDmg = CombatResolutionEngine.damageUnit(
            state = afterSelfDmg,
            unitId = "ally1",
            isEnemy = false,
            damage = 1,
            isSpell = true,
            fromAllyEffect = false,
            logs = logs
        )
        assertEquals(6, afterEnemyDmg.playerBoard.single().power)
        assertEquals(2, afterEnemyDmg.playerBoard.single().health)

        // Advancing to next round removes the temporary +2|+0 buff
        val nextRound = RoundEngine.advanceToNextRound(afterEnemyDmg, logs)
        val nextRoundAlly = nextRound.playerBoard.single()
        assertEquals(4, nextRoundAlly.power)
    }

    @Test
    fun `vladimir 2 star and 5 star grant starting mana bonus`() {
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first()
        val run = RunState(
            runId = "r_vlad",
            adventureId = adv.id,
            championId = "champ_vladimir",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 30,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 0,
            revivesRemaining = 0,
            runDeck = CardCatalog.getChampion("champ_vladimir").baseDeck
        )

        val enc1 = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout("champ_vladimir", isUnlocked = true, starLevel = 1, championLevel = 30),
            adventure = adv,
            node = node,
            rngSeed = 7L
        )
        assertEquals(1, enc1.playerMaxMana)
        assertEquals(0, enc1.playerHand.count { it.template.id == "card_huyet_thuat" })

        val enc2 = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout("champ_vladimir", isUnlocked = true, starLevel = 2, championLevel = 30),
            adventure = adv,
            node = node,
            rngSeed = 7L
        )
        assertEquals(2, enc2.playerMaxMana)
        assertEquals(2, enc2.playerMana)
        assertEquals(1, enc2.playerHand.count { it.template.id == "card_huyet_thuat" })

        // Advancing round while still holding Huyết Thuật must NOT create a duplicate
        val afterHoldRound = RoundEngine.advanceToNextRound(enc2, mutableListOf())
        assertEquals(1, afterHoldRound.playerHand.count { it.template.id == "card_huyet_thuat" })

        // After playing Huyết Thuật, next round creates 1 fresh copy
        val huyetThuatCard = afterHoldRound.playerHand.first { it.template.id == "card_huyet_thuat" }
        val afterCast = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(
                afterHoldRound.copy(priorityHolder = PriorityHolder.PLAYER),
                huyetThuatCard.instanceId,
                targetUnitId = "card_thuong_vu_huyet_sac"
            )
        )
        assertEquals(0, afterCast.playerHand.count { it.template.id == "card_huyet_thuat" })
        val afterUsedRound = RoundEngine.advanceToNextRound(afterCast, mutableListOf())
        assertEquals(1, afterUsedRound.playerHand.count { it.template.id == "card_huyet_thuat" })

        val enc5 = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout("champ_vladimir", isUnlocked = true, starLevel = 5, championLevel = 30),
            adventure = adv,
            node = node,
            rngSeed = 7L
        )
        assertEquals(3, enc5.playerMaxMana)
        assertEquals(3, enc5.playerMana)
    }

    @Test
    fun `vladimir 3 star drains 1 hp from played ally to heal nexus and grants +2 +0 this round`() {
        val boarCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_ruthless_boar")) // 3|2
        val poroCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_lonely_poro")) // 1|1
        val s3 = vladimirState(
            starLevel = 3,
            playerMana = 10,
            playerNexusHp = 20,
            playerMaxHp = 30
        ).copy(playerHand = listOf(boarCard, poroCard))

        val afterBoar = CombatEngine.playCardFromHand(s3, boarCard.instanceId)
        val boarOnBoard = afterBoar.playerBoard.single()
        // 3|2 -> drained 1 HP (3|1) -> survived player damage -> +2|+0 this round -> 5|1; Nexus healed 20 -> 21
        assertEquals(5, boarOnBoard.power)
        assertEquals(1, boarOnBoard.health)
        assertEquals(21, afterBoar.playerNexusHp)

        // At 3★ (before 4★), playing a 1|1 drains 1 HP (kills it) and heals Nexus 21 -> 22
        val afterPoro3Star = CombatEngine.playCardFromHand(
            afterBoar.copy(priorityHolder = PriorityHolder.PLAYER),
            poroCard.instanceId
        )
        assertEquals(1, afterPoro3Star.playerBoard.size)
        assertEquals(22, afterPoro3Star.playerNexusHp)
    }

    @Test
    fun `vladimir 4 star prevents player-caused damage from dropping allies or player nexus below 1 hp`() {
        val poro = UnitOnBoard("poro1", CardCatalog.getCard("card_lonely_poro"), false, 1, 1, 1, emptySet())
        val bear = UnitOnBoard("bear1", CardCatalog.getCard("card_badgerbear"), false, 4, 3, 4, emptySet())
        val s4 = vladimirState(
            starLevel = 4,
            playerNexusHp = 2,
            playerMaxHp = 30,
            playerBoard = listOf(poro, bear)
        )
        val logs = mutableListOf<String>()

        // Player deals 5 damage to bear (3 HP) -> stops at 1 HP, survives and gets +2|+0!
        val afterBearHit = CombatResolutionEngine.damageUnit(
            state = s4,
            unitId = "bear1",
            isEnemy = false,
            damage = 5,
            isSpell = true,
            fromAllyEffect = true,
            logs = logs
        )
        val liveBear = afterBearHit.playerBoard.first { it.instanceId == "bear1" }
        assertEquals(1, liveBear.health)
        assertEquals(6, liveBear.power)

        // Player plays a 1|1 poro at 4★ -> 3★ drain cannot reduce it below 1 HP
        val poroCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_lonely_poro"))
        val afterPoro4Star = CombatEngine.playCardFromHand(
            afterBearHit.copy(playerHand = listOf(poroCard)),
            poroCard.instanceId
        )
        assertEquals(2, afterPoro4Star.playerBoard.count { it.template.id == "card_lonely_poro" })
        assertEquals(2, afterPoro4Star.playerNexusHp)

        // Player deals 5 damage to own Nexus (at 2 HP) -> stops at 1 HP, game does NOT end!
        val afterSelfNexusHit = CombatResolutionEngine.dealDamageToPlayerNexus(
            state = afterPoro4Star,
            dmg = 5,
            logs = logs,
            fromPlayerSource = true
        )
        assertEquals(1, afterSelfNexusHit.playerNexusHp)
        assertNull(afterSelfNexusHit.playerWon)

        // Enemy damage to ally or Nexus CAN still reduce below 1 HP and kill!
        val afterEnemyKillAlly = CombatResolutionEngine.damageUnit(
            state = afterSelfNexusHit,
            unitId = "poro1",
            isEnemy = false,
            damage = 2,
            isSpell = false,
            fromAllyEffect = false,
            logs = logs
        )
        assertTrue(afterEnemyKillAlly.playerBoard.none { it.instanceId == "poro1" })

        val afterEnemyKillNexus = CombatResolutionEngine.dealDamageToPlayerNexus(
            state = afterEnemyKillAlly,
            dmg = 1,
            logs = logs,
            fromPlayerSource = false
        )
        assertEquals(0, afterEnemyKillNexus.playerNexusHp)
        assertEquals(false, afterEnemyKillNexus.playerWon)

        // Player-cast spells (Kẻ Dự Cuộc Vui, Nợ Máu Trả Máu, Mảnh Băng) cannot drop 1 HP allies below 1 HP, while Mảnh Băng still kills 1 HP enemies
        val fragileAlly = UnitOnBoard("ally_1hp", CardCatalog.getCard("card_lonely_poro"), false, 1, 1, 1, emptySet())
        val fragileEnemy = UnitOnBoard("enemy_1hp", CardCatalog.getCard("card_lonely_poro"), true, 1, 1, 1, emptySet())
        val keDu = RoundEngine.createHandInstance(CardCatalog.getCard("card_ke_du_cuoc_vui"))
        val noMau = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        val manhBang = RoundEngine.createHandInstance(CardCatalog.getCard("card_manh_bang"))
        var spellProtectState = vladimirState(
            starLevel = 4,
            playerMana = 10,
            playerNexusHp = 1,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerBoard = listOf(fragileAlly),
            enemyBoard = listOf(fragileEnemy)
        ).copy(playerHand = listOf(keDu, noMau, manhBang))

        spellProtectState = CombatEngine.playCardFromHand(spellProtectState, keDu.instanceId, targetUnitId = "ally_1hp")
        assertEquals(1, spellProtectState.playerBoard.single { it.instanceId == "ally_1hp" }.health)

        spellProtectState = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(spellProtectState, noMau.instanceId, targetUnitId = "ally_1hp")
        )
        assertEquals(1, spellProtectState.playerBoard.single { it.instanceId == "ally_1hp" }.health)
        assertTrue(spellProtectState.playerHand.any { it.template.id == "card_lonely_poro" && it.isCreated })

        spellProtectState = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(spellProtectState, manhBang.instanceId)
        )
        assertEquals(1, spellProtectState.playerBoard.single { it.instanceId == "ally_1hp" }.health)
        assertTrue(spellProtectState.enemyBoard.none { it.instanceId == "enemy_1hp" })
        assertEquals(1, spellProtectState.playerNexusHp)
        assertNull(spellProtectState.playerWon)
    }

    @Test
    fun `vladimir 6 star reflects self nexus damage onto weakest enemy and drains 1 per attacker`() {
        val weakEnemy = UnitOnBoard("e_weak", CardCatalog.getCard("card_lonely_poro"), true, 1, 2, 2, emptySet())
        val strongEnemy = UnitOnBoard("e_strong", CardCatalog.getCard("card_badgerbear"), true, 4, 4, 4, emptySet())
        val atk1 = UnitOnBoard("a1", CardCatalog.getCard("card_badgerbear"), false, 4, 4, 4, emptySet())
        val atk2 = UnitOnBoard("a2", CardCatalog.getCard("card_ruthless_boar"), false, 5, 4, 4, emptySet())
        val iceShard = RoundEngine.createHandInstance(CardCatalog.getCard("card_manh_bang"))

        // 1. Self-Nexus damage via Ice Shard (1 dmg to all units + both Nexuses)
        // Own Nexus loses 1 HP (20 -> 19) -> 6★ deals 1 extra damage to weakest enemy!
        // Weak enemy (1|2) takes 1 from Ice Shard (down to 1|1) + 1 from Vladimir 6★ -> destroyed!
        // Strong enemy (4|4) takes 1 from Ice Shard -> 4|3.
        val s6 = vladimirState(
            starLevel = 6,
            playerMana = 10,
            playerNexusHp = 20,
            playerMaxHp = 30,
            enemyNexusHp = 25,
            enemyMaxHp = 25,
            playerBoard = listOf(atk1, atk2),
            enemyBoard = listOf(weakEnemy, strongEnemy)
        ).copy(playerHand = listOf(iceShard))

        val afterIceShardCast = CombatEngine.playCardFromHand(s6, iceShard.instanceId)
        val afterIceShard = CombatEngine.resolveSpellStack(afterIceShardCast)
        assertEquals(19, afterIceShard.playerNexusHp)
        // Enemy Nexus took 1 from Ice Shard (25 -> 24)
        assertEquals(24, afterIceShard.enemyNexusHp)
        // Weak enemy died (1 from Ice Shard + 1 from Vladimir 6★ self-Nexus trigger)
        assertTrue(afterIceShard.enemyBoard.none { it.instanceId == "e_weak" })
        assertEquals(3, afterIceShard.enemyBoard.single { it.instanceId == "e_strong" }.health)
        // Both allies survived player Ice Shard -> each got +2|+0 this round!
        assertEquals(6, afterIceShard.playerBoard.first { it.instanceId == "a1" }.power)
        assertEquals(7, afterIceShard.playerBoard.first { it.instanceId == "a2" }.power)

        // 2. Attacking with 2 allies drains 2 HP from Enemy Nexus (24 -> 22) and heals Player Nexus (19 -> 21)
        var attackState = afterIceShard.copy(
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            playerInitiatedCombat = true,
            attackingUnitIds = listOf("a1", "a2")
        )
        attackState = CombatResolutionEngine.commitPlayerAttack(attackState)
        assertEquals(22, attackState.enemyNexusHp)
        assertEquals(21, attackState.playerNexusHp)
    }

    @Test
    fun `vladimir 4 star and 6 star grant +2 +0 to 1 hp allies across all non enemy damage sources`() {
        val logs = mutableListOf<String>()

        // 1. Playing a 1-HP ally (Nhện Cưng 2|1) at 6★:
        // 3★ drain hits it at 1 HP -> 4★ keeps it at 1 HP (Nexus heals 0) AND 1★/3★ STILL grants +2|+0 (2|1 -> 4|1)!
        val nhenHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_nhen_cung"))
        var s = vladimirState(
            starLevel = 6,
            playerMana = 10,
            playerNexusHp = 20,
            playerMaxHp = 30,
            enemyNexusHp = 30,
            enemyMaxHp = 30
        ).copy(playerHand = listOf(nhenHand))
        s = CombatEngine.playCardFromHand(s, nhenHand.instanceId)
        val nhenOnBoard = s.playerBoard.single()
        assertEquals(1, nhenOnBoard.health)
        assertEquals(4, nhenOnBoard.power) // 2 + 2
        assertEquals(2, s.roundTempPowerBuffs[nhenOnBoard.instanceId])
        assertEquals(1, s.playerAlliesSurvivedDamageCount)
        assertEquals(20, s.playerNexusHp)

        // 2. Playing Huyết Minh when board has 1-HP Huyết Đồ, 1-HP Huyết Giám, and 1-HP Tiên Tri Chết Chóc:
        // All 3 stay at 1 HP, ALL 3 get +2|+0, AND trigger their survive effects!
        val huyetDo1Hp = UnitOnBoard("do1", CardCatalog.getCard("card_huyet_do"), false, 2, 1, 3, emptySet())
        val huyetGiam1Hp = UnitOnBoard("giam1", CardCatalog.getCard("card_huyet_giam"), false, 2, 1, 4, emptySet())
        val prophet1Hp = UnitOnBoard("pro1", CardCatalog.getCard("card_mortal_prophet"), false, 1, 1, 2, emptySet())
        val minhHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_huyet_minh"))
        var boardState = vladimirState(
            starLevel = 6,
            playerMana = 10,
            playerNexusHp = 20,
            enemyNexusHp = 30,
            playerBoard = listOf(huyetDo1Hp, huyetGiam1Hp, prophet1Hp)
        ).copy(playerHand = listOf(minhHand))
        boardState = CombatEngine.playCardFromHand(boardState, minhHand.instanceId)

        val doAfter = boardState.playerBoard.first { it.instanceId == "do1" }
        val giamAfter = boardState.playerBoard.first { it.instanceId == "giam1" }
        val proAfter = boardState.playerBoard.first { it.instanceId == "pro1" }
        assertEquals(1, doAfter.health)
        assertEquals(4, doAfter.power) // 2 + 2
        assertEquals(1, giamAfter.health)
        assertEquals(4, giamAfter.power) // 2 + 2
        assertEquals(1, proAfter.health)
        assertEquals(3, proAfter.power) // 1 + 2
        // Huyết Đồ + Tiên Tri Chết Chóc each dealt 1 to Enemy Nexus (30 -> 28)
        assertEquals(28, boardState.enemyNexusHp)
        // Huyết Giám created 1 Crimson card in hand
        assertEquals(1, boardState.playerHand.size)
        // 3 board allies + Huyết Minh itself (drained by 3★ from 4 -> 3 HP) = 4 survive counts
        assertEquals(4, boardState.playerAlliesSurvivedDamageCount)

        // 3. Player spells (Nợ Máu Trả Máu, Kẻ Dự Cuộc Vui, Mảnh Băng) on 1-HP ally still grant +2|+0 each time
        val noMau = RoundEngine.createHandInstance(CardCatalog.getCard("card_no_mau_tra_mau"))
        val keDu = RoundEngine.createHandInstance(CardCatalog.getCard("card_ke_du_cuoc_vui"))
        val manhBang = RoundEngine.createHandInstance(CardCatalog.getCard("card_manh_bang"))
        boardState = boardState.copy(
            playerMana = 10,
            priorityHolder = PriorityHolder.PLAYER,
            playerHand = listOf(noMau, keDu, manhBang)
        )
        boardState = CombatEngine.playCardFromHand(boardState, noMau.instanceId, targetUnitId = "pro1")
        assertEquals(5, boardState.playerBoard.first { it.instanceId == "pro1" }.power) // 3 -> 5

        boardState = CombatEngine.playCardFromHand(
            boardState.copy(priorityHolder = PriorityHolder.PLAYER),
            keDu.instanceId,
            targetUnitId = "pro1"
        )
        assertEquals(7, boardState.playerBoard.first { it.instanceId == "pro1" }.power) // 5 -> 7

        boardState = CombatEngine.resolveSpellStack(
            CombatEngine.playCardFromHand(
                boardState.copy(priorityHolder = PriorityHolder.PLAYER),
                manhBang.instanceId
            )
        )
        assertEquals(9, boardState.playerBoard.first { it.instanceId == "pro1" }.power) // 7 -> 9
        assertEquals(1, boardState.playerBoard.first { it.instanceId == "pro1" }.health)

        // 4. P0035 (Round End player power: 2 dmg to all allies) still buffs 1-HP allies before round cleanup resets temp buffs
        val p0035State = vladimirState(
            starLevel = 6,
            playerBoard = listOf(
                UnitOnBoard("u1", CardCatalog.getCard("card_badgerbear"), false, 4, 1, 4, emptySet())
            )
        ).copy(activePowers = listOf(PowerCatalog.epicPowers.first { it.id == "P0035" }))
        val afterP0035 = PowerResolver.onRoundEndDamageAndKills(p0035State, logs)
        val u1AfterP0035 = afterP0035.playerBoard.single()
        assertEquals(1, u1AfterP0035.health)
        assertEquals(6, u1AfterP0035.power)
        assertEquals(2, afterP0035.roundTempPowerBuffs["u1"])

        // Advancing to next round cleans up the temporary +2|+0
        val nextRoundState = RoundEngine.advanceToNextRound(boardState, logs)
        assertEquals(1, nextRoundState.playerBoard.first { it.instanceId == "pro1" }.power)

        // 5. Enemy-caused damage (fromAllyEffect = false) must NOT trigger +2|+0 and CAN kill 1-HP allies
        val enemyHitTest = vladimirState(
            starLevel = 6,
            playerBoard = listOf(
                UnitOnBoard("bear2hp", CardCatalog.getCard("card_badgerbear"), false, 4, 2, 4, emptySet()),
                UnitOnBoard("poro1hp", CardCatalog.getCard("card_lonely_poro"), false, 1, 1, 1, emptySet())
            )
        )
        val afterEnemy1Dmg = CombatResolutionEngine.damageUnit(
            state = enemyHitTest,
            unitId = "bear2hp",
            isEnemy = false,
            damage = 1,
            isSpell = false,
            fromAllyEffect = false,
            logs = logs
        )
        assertEquals(4, afterEnemy1Dmg.playerBoard.first { it.instanceId == "bear2hp" }.power)
        assertEquals(1, afterEnemy1Dmg.playerBoard.first { it.instanceId == "bear2hp" }.health)

        val afterEnemyKills1Hp = CombatResolutionEngine.damageUnit(
            state = afterEnemy1Dmg,
            unitId = "poro1hp",
            isEnemy = false,
            damage = 1,
            isSpell = true,
            fromAllyEffect = false,
            logs = logs
        )
        assertTrue(afterEnemyKills1Hp.playerBoard.none { it.instanceId == "poro1hp" })
    }

    @Test
    fun `vladimir bonus star 3 heals player nexus by 2 at round start capped at max hp`() {
        val adv = AdventureCatalog.adventures.first()
        val node = adv.mapNodes.first()
        val run = RunState(
            runId = "r_vlad_heal",
            adventureId = adv.id,
            championId = "champ_vladimir",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 20,
            maxNexusHp = 30,
            gold = 0,
            rerollsRemaining = 0,
            revivesRemaining = 0,
            runDeck = CardCatalog.getChampion("champ_vladimir").baseDeck
        )

        // Without vlad_bonus_star_3 -> no round start heal
        val withoutBonus = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout(
                championId = "champ_vladimir",
                isUnlocked = true,
                starLevel = 2,
                championLevel = 30,
                unlockedConstellationNodes = emptyList()
            ),
            adventure = adv,
            node = node,
            rngSeed = 11L
        )
        assertEquals(20, withoutBonus.playerNexusHp)
        val withoutBonusRound2 = RoundEngine.advanceToNextRound(withoutBonus, mutableListOf())
        assertEquals(20, withoutBonusRound2.playerNexusHp)

        // With vlad_bonus_star_3 -> heals 2 at round 1 start (20 -> 22) and 2 at round 2 start (22 -> 24)
        val withBonus = CombatEngine.createEncounter(
            runState = run,
            loadout = ChampionLoadout(
                championId = "champ_vladimir",
                isUnlocked = true,
                starLevel = 2,
                championLevel = 30,
                unlockedConstellationNodes = listOf("vlad_bonus_star_3")
            ),
            adventure = adv,
            node = node,
            rngSeed = 11L
        )
        assertEquals(22, withBonus.playerNexusHp)
        val withBonusRound2 = RoundEngine.advanceToNextRound(withBonus, mutableListOf())
        assertEquals(24, withBonusRound2.playerNexusHp)

        // Capped at playerMaxHp (29 -> 30, not 31)
        val nearFull = withBonusRound2.copy(playerNexusHp = 29, playerMaxHp = 30)
        val cappedRound = RoundEngine.advanceToNextRound(nearFull, mutableListOf())
        assertEquals(30, cappedRound.playerNexusHp)
    }
}
