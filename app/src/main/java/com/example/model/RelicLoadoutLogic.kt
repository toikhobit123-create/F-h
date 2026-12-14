package com.example.model

enum class RelicStatusFilter(val label: String) {
    ALL("Tất cả"),
    EQUIPPED("Đang trang bị"),
    UNEQUIPPED("Chưa trang bị")
}

object RelicLoadoutLogic {

    fun requiredLevelForSlot(slotIndex: Int): Int = when (slotIndex) {
        0 -> 1
        1 -> 3
        2 -> 8
        else -> 8
    }

    fun normalizeDraftSlots(equippedRelics: List<String?>, unlockedSlots: Int): List<String?> {
        return List(3) { idx ->
            if (idx < unlockedSlots) equippedRelics.getOrNull(idx) else null
        }
    }

    fun defaultOwnedRelicIds(relics: List<RelicTemplate> = CardCatalog.relics): List<String> =
        relics.flatMap { relic ->
            if (relic.rarity == Rarity.RARE) List(3) { relic.id } else listOf(relic.id)
        }

    fun equipInDraft(
        draftSlots: List<String?>,
        slotIndex: Int,
        relicId: String?,
        unlockedSlots: Int,
        maxCopies: Int = 1
    ): List<String?> {
        if (slotIndex !in 0..2 || slotIndex >= unlockedSlots) return draftSlots
        val updated = MutableList(3) { idx -> draftSlots.getOrNull(idx) }
        if (relicId != null) {
            val allowedCopies = maxOf(0, maxCopies)
            if (allowedCopies == 0) return draftSlots
            val otherIndices = updated.indices.filter { it != slotIndex && updated[it] == relicId }
            val excessCount = (otherIndices.size + 1) - allowedCopies
            if (excessCount > 0) {
                for (i in 0 until excessCount) {
                    updated[otherIndices[i]] = null
                }
            }
        }
        updated[slotIndex] = relicId
        return updated
    }

    fun firstAvailableOrSelectedSlot(
        currentSelectedSlot: Int,
        draftSlots: List<String?>,
        unlockedSlots: Int
    ): Int {
        if (unlockedSlots <= 0) return 0
        if (currentSelectedSlot in 0 until unlockedSlots) return currentSelectedSlot
        val firstEmpty = (0 until unlockedSlots).firstOrNull { draftSlots.getOrNull(it) == null }
        return firstEmpty ?: 0
    }

    fun nextAutoSlotAfterEquip(
        equippedSlot: Int,
        updatedDraftSlots: List<String?>,
        unlockedSlots: Int
    ): Int {
        if (unlockedSlots <= 1) return 0
        val nextEmpty = (0 until unlockedSlots).firstOrNull { idx ->
            idx != equippedSlot && updatedDraftSlots.getOrNull(idx) == null
        }
        return nextEmpty ?: equippedSlot
    }

    fun filterRelics(
        allRelics: List<RelicTemplate>,
        ownedCounts: Map<String, Int>,
        draftSlots: List<String?>,
        showEquippableOnly: Boolean,
        selectedRarity: Rarity?,
        statusFilter: RelicStatusFilter,
        searchQuery: String
    ): List<RelicTemplate> {
        val q = searchQuery.trim()
        val equippedSet = draftSlots.filterNotNull().toSet()

        return allRelics.filter { relic ->
            val owned = (ownedCounts[relic.id] ?: 0) > 0
            val matchesEquippable = !showEquippableOnly || owned
            val matchesRarity = selectedRarity == null || relic.rarity == selectedRarity
            val isEquipped = relic.id in equippedSet
            val matchesStatus = when (statusFilter) {
                RelicStatusFilter.ALL -> true
                RelicStatusFilter.EQUIPPED -> isEquipped
                RelicStatusFilter.UNEQUIPPED -> !isEquipped
            }
            val matchesQuery = q.isEmpty() ||
                relic.name.contains(q, ignoreCase = true) ||
                relic.description.contains(q, ignoreCase = true) ||
                relic.id.contains(q, ignoreCase = true) ||
                relic.rarity.displayName.contains(q, ignoreCase = true)

            matchesEquippable && matchesRarity && matchesStatus && matchesQuery
        }.sortedWith(
            compareByDescending<RelicTemplate> { it.id in equippedSet }
                .thenByDescending { it.rarity.ordinal }
                .thenBy { it.name.lowercase() }
        )
    }
}
