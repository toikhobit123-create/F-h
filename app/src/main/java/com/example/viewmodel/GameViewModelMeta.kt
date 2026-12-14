package com.example.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.model.CardCatalog
import com.example.model.ChampionLoadout
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

// --- TIẾN TRÌNH NGOÀI TRẬN (META & TƯỚNG) ---

fun GameViewModel.unlockChampion(championId: String) {
    val state = _uiState.value
    val template = CardCatalog.findChampionOrNull(championId) ?: return
    val loadout = state.championLoadouts[championId] ?: return
    if (loadout.isUnlocked) return

    val cost = template.unlockFragmentCost
    val totalAvailable = loadout.fragments + state.legendProfile.wildFragments
    if (totalAvailable < cost) {
        _uiState.update { it.copy(bannerMessage = "Cần $cost Mảnh Tướng (thiếu ${cost - totalAvailable}).") }
        return
    }

    val champSpent = minOf(loadout.fragments, cost)
    val wildSpent = cost - champSpent

    val updatedLoadout = loadout.copy(
        isUnlocked = true,
        starLevel = 1,
        fragments = loadout.fragments - champSpent
    )
    val updatedMeta = state.legendProfile.copy(
        wildFragments = state.legendProfile.wildFragments - wildSpent
    )

    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(updatedLoadout)
            repository.saveLegendProfile(updatedMeta)
        }
    }
    _uiState.update {
        it.copy(
            selectedChampionId = championId,
            bannerMessage = "Đã mở khóa ${template.name} ở mốc 1★!"
        )
    }
}

fun GameViewModel.upgradeStarPower(championId: String, targetStar: Int) {
    val state = _uiState.value
    val template = CardCatalog.findChampionOrNull(championId) ?: return
    val loadout = state.championLoadouts[championId] ?: return
    val expectedNext = template.nextStarPower(loadout.starLevel)?.starLevel ?: return
    if (!loadout.isUnlocked || targetStar != expectedNext) return

    val spec = template.starPowers.find { it.starLevel == targetStar } ?: return
    val meta = state.legendProfile
    val totalFragments = loadout.fragments + meta.wildFragments

    if (totalFragments < spec.fragmentCost) {
        _uiState.update { it.copy(bannerMessage = "Cần ${spec.fragmentCost} Mảnh Tướng để nâng lên ${targetStar}★.") }
        return
    }
    if (meta.starCrystals < spec.starCrystalCost) {
        _uiState.update { it.copy(bannerMessage = "Cần ${spec.starCrystalCost} Pha Lê Sao.") }
        return
    }
    if (meta.novaCrystals < spec.novaCrystalCost) {
        _uiState.update { it.copy(bannerMessage = "Cần ${spec.novaCrystalCost} Pha Lê Tinh Vân.") }
        return
    }

    val champSpent = minOf(loadout.fragments, spec.fragmentCost)
    val wildSpent = spec.fragmentCost - champSpent

    val updatedLoadout = loadout.copy(
        starLevel = targetStar,
        fragments = loadout.fragments - champSpent
    )
    val updatedMeta = meta.copy(
        wildFragments = meta.wildFragments - wildSpent,
        starCrystals = meta.starCrystals - spec.starCrystalCost,
        novaCrystals = meta.novaCrystals - spec.novaCrystalCost
    )

    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(updatedLoadout)
            repository.saveLegendProfile(updatedMeta)
        }
    }
    _uiState.update { it.copy(bannerMessage = "${template.name} đã thăng cấp ${targetStar}★ (${spec.title})!") }
}

fun GameViewModel.unlockConstellationNode(championId: String, nodeId: String) {
    val state = _uiState.value
    val template = CardCatalog.findChampionOrNull(championId) ?: return
    val loadout = state.championLoadouts[championId] ?: return
    if (loadout.unlockedConstellationNodes.contains(nodeId)) return

    val node = template.constellationNodes.find { it.id == nodeId } ?: return
    val meta = state.legendProfile
    val totalFrags = loadout.fragments + meta.wildFragments

    if (totalFrags < node.fragmentCost || meta.gemstones < node.gemstoneCost) {
        val reqMsg = if (node.gemstoneCost > 0) {
            "Cần ${node.fragmentCost} Mảnh Tướng & ${node.gemstoneCost} Đá Quý."
        } else {
            "Cần ${node.fragmentCost} Mảnh Tướng."
        }
        _uiState.update {
            it.copy(bannerMessage = reqMsg)
        }
        return
    }

    val champSpent = minOf(loadout.fragments, node.fragmentCost)
    val wildSpent = node.fragmentCost - champSpent

    val updatedLoadout = loadout.copy(
        fragments = loadout.fragments - champSpent,
        unlockedConstellationNodes = loadout.unlockedConstellationNodes + nodeId
    )
    val updatedMeta = meta.copy(
        wildFragments = meta.wildFragments - wildSpent,
        gemstones = meta.gemstones - node.gemstoneCost
    )

    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(updatedLoadout)
            repository.saveLegendProfile(updatedMeta)
        }
    }
    _uiState.update { it.copy(bannerMessage = "Đã mở khóa Chòm Sao: ${node.title}!") }
}

fun GameViewModel.equipRelic(championId: String, slotIndex: Int, relicId: String?) {
    val state = _uiState.value
    val loadout = state.championLoadouts[championId] ?: return
    if (slotIndex !in 0..2 || slotIndex >= loadout.unlockedRelicSlots) return

    val maxCopies = if (relicId == null) {
        1
    } else {
        val relic = com.example.model.CardCatalog.findRelicOrNull(relicId) ?: return
        val ownedCount = state.legendProfile.ownedRelicIds.count { it == relicId }
        maxOf(ownedCount, if (relic.rarity == com.example.model.Rarity.RARE) 3 else 1)
    }
    val updated = com.example.model.RelicLoadoutLogic.equipInDraft(
        draftSlots = loadout.equippedRelics,
        slotIndex = slotIndex,
        relicId = relicId,
        unlockedSlots = loadout.unlockedRelicSlots,
        maxCopies = maxCopies
    )

    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(loadout.copy(equippedRelics = updated))
        }
    }
}

fun GameViewModel.saveEquippedRelics(championId: String, equippedRelics: List<String?>) {
    val state = _uiState.value
    val loadout = state.championLoadouts[championId] ?: return
    val ownedCounts = state.legendProfile.ownedRelicIds.groupingBy { it }.eachCount()
    val usedCounts = mutableMapOf<String, Int>()
    val normalized = List(3) { idx ->
        if (idx >= loadout.unlockedRelicSlots) {
            null
        } else {
            val candidate = equippedRelics.getOrNull(idx)
            val relic = candidate?.let { CardCatalog.findRelicOrNull(it) }
            if (candidate != null && relic != null) {
                val maxAllowed = maxOf(
                    ownedCounts[candidate] ?: 0,
                    if (relic.rarity == com.example.model.Rarity.RARE) 3 else 1
                )
                val used = usedCounts[candidate] ?: 0
                if (used < maxAllowed) {
                    usedCounts[candidate] = used + 1
                    candidate
                } else {
                    null
                }
            } else {
                null
            }
        }
    }

    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(loadout.copy(equippedRelics = normalized))
        }
    }
}

fun GameViewModel.cosmicForgeSlot(championId: String) {
    val state = _uiState.value
    val loadout = state.championLoadouts[championId] ?: return
    val meta = state.legendProfile
    if (loadout.unlockedRelicSlots >= 3 && loadout.cosmicForgedSlots >= 3) {
        _uiState.update { it.copy(bannerMessage = "Tất cả ô Cổ Vật đã đạt bậc Sử Thi!") }
        return
    }
    val gemstoneCost = 15
    if (meta.gemstones < gemstoneCost) {
        _uiState.update { it.copy(bannerMessage = "Lò Rèn Vũ Trụ cần $gemstoneCost Đá Quý.") }
        return
    }

    val newUnlocked = minOf(3, maxOf(loadout.unlockedRelicSlots + 1, 3))
    val newForged = minOf(3, loadout.cosmicForgedSlots + 1)
    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(
                loadout.copy(unlockedRelicSlots = newUnlocked, cosmicForgedSlots = newForged)
            )
            repository.saveLegendProfile(meta.copy(gemstones = meta.gemstones - gemstoneCost))
        }
    }
    _uiState.update { it.copy(bannerMessage = "Lò Rèn Vũ Trụ đã nâng cấp ô Cổ Vật lên bậc Sử Thi!") }
}

fun GameViewModel.grantUnlimitedTestResources() {
    val state = _uiState.value
    val allRelicIds = com.example.model.RelicLoadoutLogic.defaultOwnedRelicIds()
    val updatedMeta = state.legendProfile.copy(
        legendLevel = maxOf(30, state.legendProfile.legendLevel),
        wildFragments = 999_999,
        starCrystals = 999_999,
        novaCrystals = 999_999,
        gemstones = 999_999,
        ownedRelicIds = allRelicIds
    )
    val updatedLoadouts = CardCatalog.champions.map { champ ->
        val current = state.championLoadouts[champ.id] ?: ChampionLoadout(champ.id)
        current.copy(
            isUnlocked = true,
            fragments = 99_999,
            unlockedRelicSlots = 3,
            cosmicForgedSlots = 3
        )
    }
    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveLegendProfile(updatedMeta)
            updatedLoadouts.forEach { repository.saveChampionLoadout(it) }
        }
    }
    _uiState.update {
        it.copy(bannerMessage = "Chế Độ Thử Nghiệm: Đã cấp 999.999 tài nguyên, toàn bộ Cổ Vật & Tướng!")
    }
}

fun GameViewModel.maxChampionForTesting(championId: String) {
    val state = _uiState.value
    val template = CardCatalog.findChampionOrNull(championId) ?: return
    val current = state.championLoadouts[championId] ?: return
    val maxStar = template.starPowers.maxOfOrNull { it.starLevel } ?: 0
    val updatedLoadout = current.copy(
        isUnlocked = true,
        championLevel = 30,
        starLevel = maxStar,
        fragments = maxOf(99_999, current.fragments),
        unlockedConstellationNodes = template.constellationNodes.map { it.id },
        unlockedRelicSlots = 3,
        cosmicForgedSlots = 3
    )
    viewModelScope.launch {
        persistenceMutex.withLock {
            repository.saveChampionLoadout(updatedLoadout)
        }
    }
    _uiState.update {
        it.copy(bannerMessage = "${template.name} đã đạt tối đa Cấp 30 • Chòm Sao ${maxStar}★!")
    }
}
