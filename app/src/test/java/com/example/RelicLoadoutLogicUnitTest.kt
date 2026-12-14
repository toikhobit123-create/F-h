package com.example

import com.example.model.CardCatalog
import com.example.model.Rarity
import com.example.model.RelicLoadoutLogic
import com.example.model.RelicStatusFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelicLoadoutLogicUnitTest {

    @Test
    fun `equipInDraft swaps duplicate relic cleanly and respects unlocked slots`() {
        val initial = listOf("R0017", null, null)

        // Move R0017 from slot 0 to slot 1 -> clears slot 0
        val moved = RelicLoadoutLogic.equipInDraft(
            draftSlots = initial,
            slotIndex = 1,
            relicId = "R0017",
            unlockedSlots = 2
        )
        assertEquals(listOf(null, "R0017", null), moved)

        // Locked slot 2 cannot be modified when unlockedSlots == 2
        val lockedAttempt = RelicLoadoutLogic.equipInDraft(
            draftSlots = moved,
            slotIndex = 2,
            relicId = "R0013",
            unlockedSlots = 2
        )
        assertEquals(moved, lockedAttempt)

        // Unequip slot 1
        val unequipped = RelicLoadoutLogic.equipInDraft(
            draftSlots = moved,
            slotIndex = 1,
            relicId = null,
            unlockedSlots = 2
        )
        assertEquals(listOf(null, null, null), unequipped)
    }

    @Test
    fun `nextAutoSlotAfterEquip picks next empty unlocked slot`() {
        val afterFirst = listOf("R0017", null, null)
        assertEquals(1, RelicLoadoutLogic.nextAutoSlotAfterEquip(0, afterFirst, unlockedSlots = 3))

        val afterSecond = listOf("R0017", "R0159", null)
        assertEquals(2, RelicLoadoutLogic.nextAutoSlotAfterEquip(1, afterSecond, unlockedSlots = 3))

        val full = listOf("R0017", "R0159", "R0013")
        assertEquals(2, RelicLoadoutLogic.nextAutoSlotAfterEquip(2, full, unlockedSlots = 3))
    }

    @Test
    fun `filterRelics filters by equippable ownership rarity status and query`() {
        val ownedCounts = mapOf("R0017" to 1, "R0003" to 2, "R0159" to 1)
        val draftSlots = listOf("R0017", null, null)

        // Equippable only hides unowned relics
        val equippableOnly = RelicLoadoutLogic.filterRelics(
            allRelics = CardCatalog.relics,
            ownedCounts = ownedCounts,
            draftSlots = draftSlots,
            showEquippableOnly = true,
            selectedRarity = null,
            statusFilter = RelicStatusFilter.ALL,
            searchQuery = ""
        )
        assertEquals(3, equippableOnly.size)
        // Equipped relic comes first
        assertEquals("R0017", equippableOnly.first().id)

        // Unchecking equippable reveals full catalog
        val allRelics = RelicLoadoutLogic.filterRelics(
            allRelics = CardCatalog.relics,
            ownedCounts = ownedCounts,
            draftSlots = draftSlots,
            showEquippableOnly = false,
            selectedRarity = null,
            statusFilter = RelicStatusFilter.ALL,
            searchQuery = ""
        )
        assertEquals(CardCatalog.relics.size, allRelics.size)

        // Filter by Rarity + Status
        val epicEquippedOrUnequipped = RelicLoadoutLogic.filterRelics(
            allRelics = CardCatalog.relics,
            ownedCounts = ownedCounts,
            draftSlots = draftSlots,
            showEquippableOnly = true,
            selectedRarity = Rarity.EPIC,
            statusFilter = RelicStatusFilter.UNEQUIPPED,
            searchQuery = "Vệ Binh"
        )
        assertEquals(listOf("R0159"), epicEquippedOrUnequipped.map { it.id })

        val equippedOnly = RelicLoadoutLogic.filterRelics(
            allRelics = CardCatalog.relics,
            ownedCounts = ownedCounts,
            draftSlots = draftSlots,
            showEquippableOnly = true,
            selectedRarity = null,
            statusFilter = RelicStatusFilter.EQUIPPED,
            searchQuery = ""
        )
        assertEquals(listOf("R0017"), equippedOnly.map { it.id })
        assertFalse(equippedOnly.any { it.id == "R0003" })
        assertTrue(RelicLoadoutLogic.requiredLevelForSlot(1) == 3)
        assertTrue(RelicLoadoutLogic.requiredLevelForSlot(2) == 8)
        assertNull(RelicLoadoutLogic.normalizeDraftSlots(listOf("R0017", "R0013", "R0159"), 2)[2])
    }

    @Test
    fun `equipInDraft allows equipping up to 3 copies across all 3 slots when ownedCount is 3`() {
        var slots: List<String?> = listOf(null, null, null)
        slots = RelicLoadoutLogic.equipInDraft(slots, slotIndex = 0, relicId = "R0017", unlockedSlots = 3, maxCopies = 3)
        slots = RelicLoadoutLogic.equipInDraft(slots, slotIndex = 1, relicId = "R0017", unlockedSlots = 3, maxCopies = 3)
        slots = RelicLoadoutLogic.equipInDraft(slots, slotIndex = 2, relicId = "R0017", unlockedSlots = 3, maxCopies = 3)
        assertEquals(listOf("R0017", "R0017", "R0017"), slots)
    }
}
