package com.example

import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.DeckCardEntry
import com.example.model.HandCardInstance
import com.example.model.UnitOnBoard
import com.example.ui.components.CardInspectionHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardInspectionHelperUnitTest {

    @Test
    fun `fromBoardUnit does not emit damage taken modifier row for damaged unit`() {
        val bear = CardCatalog.getCard("card_badgerbear")
        val damagedUnit = UnitOnBoard(
            instanceId = "u_bear",
            template = bear,
            ownerIsPlayer = true,
            power = 4,
            health = 2,
            maxHealth = 4,
            keywords = emptySet()
        )

        val model = CardInspectionHelper.fromBoardUnit(
            unit = damagedUnit,
            combat = null
        )

        assertEquals(2, model.effectiveHealth)
        assertEquals(4, model.maxHealth)
        assertFalse(model.modifiers.any { it.title == "Sát thương đã nhận" })
    }

    @Test
    fun `inspection models populate attached items gear and equipped relics separately from modifiers`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val zedRelic = CardCatalog.getRelic("R0191")
        val buaGo = CardCatalog.getItem("item_phage")
        val pickaxe = CardCatalog.getItem("item_pickaxe")
        val zedCard = CardCatalog.getCard("card_zed")
        val artisanCard = CardCatalog.getCard("card_nghe_nhan")
        val baseDeck = listOf(DeckCardEntry("card_nghe_nhan", 2, listOf("item_phage")))

        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_zed",
            starLevel = 3,
            equippedRelics = listOf(zedRelic),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        // Player champion in hand carries equippedRelics and attachedItems
        val zedHand = HandCardInstance(
            instanceId = "hc_zed",
            template = zedCard,
            attachedItems = listOf(buaGo, buaGo),
            effectiveCost = zedCard.cost,
            bonusPower = buaGo.bonusPower * 2,
            bonusHealth = buaGo.bonusHealth * 2
        )
        val handModel = CardInspectionHelper.fromHandCard(zedHand, state, baseDeck)
        assertEquals(listOf(zedRelic), handModel.equippedRelics)
        assertEquals(1, handModel.attachedItems.size)
        assertEquals("item_phage", handModel.attachedItems[0].item.id)
        assertEquals(2, handModel.attachedItems[0].count)
        assertFalse(handModel.modifiers.any { it.title.contains("Búa Gỗ") })

        // Follower on board distinguishes deck item vs new in-run item, plus equippedGear
        val gearCard = CardCatalog.findCardOrNull(CardCatalog.improvisedWeaponIds.first())!!
        val playerBoardUnit = UnitOnBoard(
            instanceId = "u_artisan",
            template = artisanCard,
            ownerIsPlayer = true,
            power = artisanCard.basePower + buaGo.bonusPower + pickaxe.bonusPower + gearCard.basePower + 1,
            health = artisanCard.baseHealth + buaGo.bonusHealth + gearCard.baseHealth + 1,
            maxHealth = artisanCard.baseHealth + buaGo.bonusHealth + gearCard.baseHealth + 1,
            keywords = emptySet(),
            attachedItems = listOf(buaGo, pickaxe),
            equippedGear = gearCard,
            equippedGearForgeBonus = 1
        )
        val boardModel = CardInspectionHelper.fromBoardUnit(playerBoardUnit, state, baseDeck)
        assertTrue(boardModel.equippedRelics.isEmpty())
        assertEquals(2, boardModel.attachedItems.size)
        assertFalse(boardModel.attachedItems.first { it.item.id == "item_phage" }.isNewInRun)
        assertTrue(boardModel.attachedItems.first { it.item.id == "item_pickaxe" }.isNewInRun)
        assertNotNull(boardModel.equippedGear)
        assertEquals(gearCard.id, boardModel.equippedGear!!.card.id)
        assertEquals(1, boardModel.equippedGear!!.forgeBonus)

        // Enemy champion on board does NOT display player's equipped relics
        val enemyChamp = UnitOnBoard(
            instanceId = "e_zed",
            template = zedCard,
            ownerIsPlayer = false,
            power = zedCard.basePower,
            health = zedCard.baseHealth,
            maxHealth = zedCard.baseHealth,
            keywords = zedCard.keywords
        )
        val enemyModel = CardInspectionHelper.fromBoardUnit(enemyChamp, state, baseDeck)
        assertTrue(enemyModel.equippedRelics.isEmpty())

        // Deck entry preview carries equipped relics & items
        val deckModel = CardInspectionHelper.fromDeckEntry(
            card = zedCard,
            attachedItems = listOf(pickaxe),
            baseDeck = baseDeck,
            equippedRelics = listOf(zedRelic)
        )
        assertEquals(listOf(zedRelic), deckModel.equippedRelics)
        assertEquals(listOf("item_pickaxe"), deckModel.attachedItems.map { it.item.id })

        // Spell stack entry carries attached items
        val spellCard = CardCatalog.getCard("card_dau_an_tu_than")
        val stackModel = CardInspectionHelper.fromSpellStackEntry(
            SpellStackEntry(
                id = "sp_1",
                sourceIsPlayer = true,
                card = spellCard,
                attachedItems = listOf(pickaxe)
            )
        )
        assertEquals(listOf("item_pickaxe"), stackModel.attachedItems.map { it.item.id })
    }
}
