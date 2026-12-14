package com.example.viewmodel

import android.app.Application
import android.database.SQLException
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GameRepository
import com.example.util.AppLogger
import kotlinx.coroutines.CancellationException
import java.io.IOException
import com.example.engine.CombatEngine
import com.example.engine.CombatState
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.DeckCardEntry
import com.example.model.ItemTemplate
import com.example.model.LegendProfile
import com.example.model.MapNode
import com.example.model.NodeType
import com.example.model.PowerTemplate
import com.example.model.Rarity
import com.example.model.RarityOdds
import com.example.model.RunState
import com.example.model.rarityOddsForLevel
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@Immutable
sealed interface AppScreen {
    data object HomeHub : AppScreen
    @Immutable
    data class ChampionDetail(val championId: String) : AppScreen
    data object AdventureSelect : AppScreen
    data object AdventureMap : AppScreen
    data object Combat : AppScreen
    data object CardDraft : AppScreen
    data object PowerDraft : AppScreen
    data object Shop : AppScreen
    data object Healer : AppScreen
    data object Reinforcement : AppScreen
    data object ItemChest : AppScreen
    data object NarrativeEvent : AppScreen
    data object SandboxItemLab : AppScreen
    data object RunSummary : AppScreen
}

@Immutable
data class CardRewardOffer(
    val card: CardTemplate,
    val attachedItem: ItemTemplate? = null
)

@Immutable
data class ShopCardOffer(
    val card: CardTemplate,
    val attachedItem: ItemTemplate? = null,
    val goldCost: Int,
    val purchased: Boolean = false
)

@Immutable
data class ShopItemOffer(
    val item: ItemTemplate,
    val goldCost: Int,
    val purchased: Boolean = false
)

@Immutable
data class ShopPowerOffer(
    val power: PowerTemplate,
    val goldCost: Int,
    val purchased: Boolean = false
)

@Immutable
data class NarrativeOption(
    val id: String,
    val title: String,
    val description: String
)

@Immutable
data class NarrativeEventData(
    val title: String,
    val flavor: String,
    val options: List<NarrativeOption>
)

@Immutable
data class RunRewardsSummary(
    val isVictory: Boolean,
    val championName: String,
    val adventureName: String,
    val xpGained: Int,
    val fragmentsGained: Int,
    val legendPointsGained: Int,
    val wildFragmentsGained: Int,
    val battlesWon: Int,
    val leveledUpTo: Int?
)

@Immutable
data class GameUiState(
    val screen: AppScreen = AppScreen.HomeHub,
    val selectedChampionId: String = "champ_anivia",
    val legendProfile: LegendProfile = LegendProfile(),
    val championLoadouts: Map<String, ChampionLoadout> = emptyMap(),
    val savedRun: RunState? = null,
    val activeRun: RunState? = null,
    val combatState: CombatState? = null,
    val cardDraftOptions: List<CardRewardOffer> = emptyList(),
    val powerDraftOptions: List<PowerTemplate> = emptyList(),
    val shopCards: List<ShopCardOffer> = emptyList(),
    val shopItems: List<ShopItemOffer> = emptyList(),
    val shopPower: ShopPowerOffer? = null,
    val pendingShopItemIndex: Int? = null,
    val reinforcementOptions: List<CardCatalog.ReinforcementPackage> = emptyList(),
    val chestOfferedItem: ItemTemplate? = null,
    val chestChampionItemOptions: List<ItemTemplate> = emptyList(),
    val narrativeEvent: NarrativeEventData? = null,
    val runRewardsSummary: RunRewardsSummary? = null,
    val pendingPostCombatNode: MapNode? = null,
    val activeNodeIdInProgress: String? = null,
    val bannerMessage: String? = null
)

class GameViewModel(
    internal val repository: GameRepository,
    internal val aiStepDelayMs: Long = 560L
) : ViewModel() {

    internal val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    internal var aiTurnJob: Job? = null
    internal val persistenceMutex = Mutex()

    init {
        viewModelScope.launch {
            try {
                repository.ensureSeeded()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SQLException) {
                AppLogger.e("GameViewModel", "Database seed failed", e)
            } catch (e: IOException) {
                AppLogger.e("GameViewModel", "IO error while seeding repository", e)
            } catch (e: IllegalStateException) {
                AppLogger.e("GameViewModel", "Invalid state while seeding repository", e)
            }
            combine(
                repository.legendProfile,
                repository.championLoadouts,
                repository.activeSavedRun
            ) { profile, loadouts, savedRun ->
                Triple(profile, loadouts, savedRun)
            }.collect { (profile, loadouts, savedRun) ->
                _uiState.update { current ->
                    val filteredLoadouts = loadouts.filterKeys { CardCatalog.findChampionOrNull(it) != null }
                    val validChampId = CardCatalog.findChampionOrNull(current.selectedChampionId)?.id
                        ?: CardCatalog.champions.firstOrNull()?.id
                        ?: current.selectedChampionId
                    current.copy(
                        selectedChampionId = validChampId,
                        legendProfile = profile,
                        championLoadouts = filteredLoadouts,
                        savedRun = savedRun
                    )
                }
            }
        }
        viewModelScope.launch {
            _uiState
                .map { it.activeRun }
                .distinctUntilChanged()
                .drop(1)
                .collectLatest { run ->
                    if (run != null) {
                        persistenceMutex.withLock {
                            val latestRun = _uiState.value.activeRun
                            if (latestRun != null) {
                                repository.saveActiveRun(latestRun)
                            }
                        }
                    }
                }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun navigateHome() {
        _uiState.update { it.copy(screen = AppScreen.HomeHub) }
    }

    fun selectChampion(championId: String) {
        val validChamp = CardCatalog.findChampionOrNull(championId) ?: return
        _uiState.update { it.copy(selectedChampionId = validChamp.id) }
    }

    fun openChampionDetail(championId: String) {
        val validChamp = CardCatalog.findChampionOrNull(championId) ?: return
        _uiState.update {
            it.copy(
                selectedChampionId = validChamp.id,
                screen = AppScreen.ChampionDetail(validChamp.id)
            )
        }
    }

    fun openAdventureSelect() {
        val loadout = _uiState.value.championLoadouts[_uiState.value.selectedChampionId]
        if (loadout == null || !loadout.isUnlocked) {
            _uiState.update { it.copy(bannerMessage = "Hãy mở khóa Tướng này trước khi lên đường.") }
            return
        }
        _uiState.update { it.copy(screen = AppScreen.AdventureSelect) }
    }

    // --- ADVENTURE & DAG MAP ---

    fun startAdventure(adventureId: String) {
        val state = _uiState.value
        val champId = state.selectedChampionId
        val loadout = state.championLoadouts[champId] ?: return
        if (!loadout.isUnlocked) return

        val champion = CardCatalog.findChampionOrNull(champId) ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(adventureId) ?: return
        val startNode = adventure.mapNodes.firstOrNull() ?: return

        val baseInitialDeck = applyLevelDeckItems(
            champion.baseDeck,
            loadout.championLevel,
            champId,
            loadout.unlockedConstellationNodes
        )
        val initialDeck = if (adventure.id == "adv_baron_nashor") {
            baseInitialDeck.map { entry -> entry.copy(copies = entry.copies + 2) }
        } else {
            baseInitialDeck
        }

        val run = RunState(
            runId = UUID.randomUUID().toString().take(8),
            championId = champId,
            adventureId = adventure.id,
            currentNodeId = startNode.id,
            completedNodeIds = listOf(startNode.id),
            currentNexusHp = loadout.maxNexusHp,
            maxNexusHp = loadout.maxNexusHp,
            gold = if (adventure.isSandbox) 9999 else loadout.startingGold,
            rerollsRemaining = if (adventure.isSandbox) 99 else loadout.startingRerolls,
            revivesRemaining = if (adventure.isSandbox) 99 else loadout.startingRevives,
            activePowerIds = emptyList(),
            runDeck = initialDeck,
            battlesWon = 0
        )

        aiTurnJob?.cancel()
        _uiState.update {
            it.copy(
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = null,
                chestOfferedItem = null,
                chestChampionItemOptions = emptyList()
            )
        }
        val startBanner = if (adventure.isSandbox) {
            "Vào Phòng Tập Custom! Mở Xưởng Item để gắn mọi vật phẩm lên bài và đấu thử."
        } else {
            "Khởi hành ${adventure.name} cùng ${champion.name}!"
        }
        persistAndShowMap(run, startBanner)
    }

    internal fun applyLevelDeckItems(
        baseDeck: List<DeckCardEntry>,
        championLevel: Int,
        championId: String = "",
        unlockedConstellationNodes: Collection<String> = emptySet()
    ): List<DeckCardEntry> =
        CardCatalog.applyLevelDeckItems(championId, baseDeck, championLevel, unlockedConstellationNodes)

    fun resumeSavedRun() {
        val saved = _uiState.value.savedRun ?: return
        val validChamp = CardCatalog.findChampionOrNull(saved.championId)
        val validAdv = AdventureCatalog.findAdventureOrNull(saved.adventureId)
        if (validChamp == null || validAdv == null) {
            abandonSavedRun()
            return
        }
        aiTurnJob?.cancel()
        _uiState.update {
            it.copy(
                selectedChampionId = validChamp.id,
                activeRun = saved,
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = null,
                screen = AppScreen.AdventureMap,
                bannerMessage = "Đã tiếp tục hành trình."
            )
        }
    }

    fun abandonSavedRun() {
        aiTurnJob?.cancel()
        _uiState.update {
            it.copy(
                activeRun = null,
                combatState = null,
                screen = AppScreen.HomeHub,
                bannerMessage = "Đã hủy bỏ chuyến phiêu lưu hiện tại."
            )
        }
        viewModelScope.launch {
            persistenceMutex.withLock {
                repository.clearActiveRun()
            }
        }
    }

    fun isNodeAvailable(run: RunState, node: MapNode): Boolean {
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return false
        if (adventure.isSandbox) return node.type != NodeType.START
        if (run.completedNodeIds.contains(node.id)) return false
        val current = adventure.mapNodes.find { it.id == run.currentNodeId } ?: return false
        return run.completedNodeIds.contains(current.id) && current.nextNodeIds.contains(node.id)
    }

    fun selectMapNode(nodeId: String) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        val node = adventure.mapNodes.find { it.id == nodeId } ?: return
        if (!isNodeAvailable(run, node)) return

        when (node.type) {
            NodeType.COMBAT, NodeType.ELITE_COMBAT, NodeType.MID_BOSS, NodeType.FINAL_BOSS -> {
                val loadout = state.championLoadouts[run.championId] ?: return
                val combat = CombatEngine.createEncounter(
                    run,
                    loadout,
                    adventure,
                    node,
                    rngSeed = kotlin.random.Random.nextLong()
                )
                _uiState.update {
                    it.copy(
                        combatState = combat,
                        activeNodeIdInProgress = node.id,
                        pendingPostCombatNode = node,
                        screen = AppScreen.Combat
                    )
                }
                scheduleAiTurnIfNeeded(combat)
            }
            NodeType.POWER_NODE -> {
                val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
                val pool = rollPowerOptions(
                    ownedPowerIds = run.activePowerIds,
                    championLevel = champLevel,
                    customPowerPoolIds = adventure.customPowerPoolIds
                )
                _uiState.update {
                    it.copy(
                        powerDraftOptions = pool,
                        activeNodeIdInProgress = node.id,
                        screen = AppScreen.PowerDraft
                    )
                }
            }
            NodeType.SHOP_NODE -> {
                val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
                val shopCards = rollCardOffers(3, champLevel).map { offer ->
                    val cost = 75 + offer.card.cost * 15
                    ShopCardOffer(offer.card, offer.attachedItem, cost)
                }
                val itemPool = CardCatalog.mapItems.filter { item ->
                    run.runDeck.any { entry ->
                        CardCatalog.findCardOrNull(entry.cardId)?.let { card ->
                            isItemCompatibleWithCard(item, card)
                        } == true
                    }
                }
                val shopItems = if (itemPool.isEmpty()) {
                    emptyList()
                } else {
                    List(3) {
                        val targetRarity = rollRarity(rarityOddsForLevel(champLevel))
                        pickItemForRarityWithFallback(itemPool, targetRarity) ?: itemPool.random()
                    }.distinctBy { it.id }.ifEmpty { itemPool.shuffled().take(3) }
                        .let { base ->
                            if (base.size < 3) (base + itemPool.shuffled()).distinctBy { it.id }.take(3) else base
                        }
                        .map { item -> ShopItemOffer(item, item.rarity.shopCostGold) }
                }
                val availablePowers = CardCatalog.powers.filterNot { run.activePowerIds.contains(it.id) }
                val shopPower = pickPowerByOdds(availablePowers, champLevel)?.let { pow ->
                    ShopPowerOffer(pow, pow.rarity.shopCostGold + 75)
                }
                _uiState.update {
                    it.copy(
                        shopCards = shopCards,
                        shopItems = shopItems,
                        shopPower = shopPower,
                        pendingShopItemIndex = null,
                        activeNodeIdInProgress = node.id,
                        screen = AppScreen.Shop
                    )
                }
            }
            NodeType.HEALER_NODE -> {
                _uiState.update {
                    it.copy(
                        activeNodeIdInProgress = node.id,
                        screen = AppScreen.Healer
                    )
                }
            }
            NodeType.REINFORCEMENT_NODE -> {
                val packages = CardCatalog.reinforcementPackages.shuffled().take(3)
                _uiState.update {
                    it.copy(
                        reinforcementOptions = packages,
                        activeNodeIdInProgress = node.id,
                        screen = AppScreen.Reinforcement
                    )
                }
            }
            NodeType.ITEM_CHEST -> {
                if (adventure.isSandbox) {
                    _uiState.update {
                        it.copy(
                            activeNodeIdInProgress = node.id,
                            screen = AppScreen.SandboxItemLab
                        )
                    }
                } else if (node.isChampionItemNode) {
                    val champItems = CardCatalog.mapChampionChestItemIds.mapNotNull { CardCatalog.findItemOrNull(it) }
                    _uiState.update {
                        it.copy(
                            chestOfferedItem = champItems.firstOrNull(),
                            chestChampionItemOptions = champItems,
                            activeNodeIdInProgress = node.id,
                            screen = AppScreen.ItemChest
                        )
                    }
                } else {
                    val itemPool = CardCatalog.mapItems.filter { item ->
                        run.runDeck.any { entry ->
                            CardCatalog.findCardOrNull(entry.cardId)?.let { card ->
                                isItemCompatibleWithCard(item, card)
                            } == true
                        }
                    }
                    val item = itemPool.filter { it.rarity != Rarity.COMMON }.randomOrNull()
                        ?: itemPool.randomOrNull()
                    _uiState.update {
                        it.copy(
                            chestOfferedItem = item,
                            chestChampionItemOptions = emptyList(),
                            activeNodeIdInProgress = node.id,
                            screen = AppScreen.ItemChest
                        )
                    }
                }
            }
            NodeType.NARRATIVE_EVENT -> {
                val event = buildNarrativeEvent(node)
                _uiState.update {
                    it.copy(
                        narrativeEvent = event,
                        activeNodeIdInProgress = node.id,
                        screen = AppScreen.NarrativeEvent
                    )
                }
            }
            NodeType.START -> {
                completeNodeAndReturnToMap(run, node.id)
            }
        }
    }

    // --- CUSTOM SANDBOX ITEM LAB ---

    fun openSandboxItemLab() {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        _uiState.update {
            it.copy(
                activeNodeIdInProgress = null,
                screen = AppScreen.SandboxItemLab
            )
        }
    }

    fun closeSandboxItemLab() {
        val run = _uiState.value.activeRun ?: return
        _uiState.update {
            it.copy(
                activeNodeIdInProgress = null,
                screen = AppScreen.AdventureMap,
                activeRun = run
            )
        }
    }

    fun sandboxAttachItemToCard(cardId: String, itemId: String) {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        val card = CardCatalog.findCardOrNull(cardId) ?: return
        val item = CardCatalog.findItemOrNull(itemId) ?: return
        if (!isItemCompatibleWithCard(item, card)) {
            _uiState.update {
                it.copy(bannerMessage = "${item.name} không tương thích với ${card.name}!")
            }
            return
        }
        val updatedDeck = if (run.runDeck.any { it.cardId == cardId }) {
            attachItemToCardInDeck(run.runDeck, cardId, itemId)
        } else {
            addCardWithItemToDeck(run.runDeck, cardId, itemId)
        }
        _uiState.update {
            it.copy(
                activeRun = run.copy(runDeck = updatedDeck),
                bannerMessage = "Đã gắn ${item.name} lên ${card.name}."
            )
        }
    }

    fun sandboxRemoveItemAtIndex(cardId: String, itemIndex: Int) {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        val updatedDeck = run.runDeck.map { entry ->
            if (entry.cardId == cardId && itemIndex in entry.attachedItemIds.indices) {
                val mutable = entry.attachedItemIds.toMutableList()
                mutable.removeAt(itemIndex)
                entry.copy(attachedItemIds = mutable)
            } else entry
        }
        _uiState.update {
            it.copy(activeRun = run.copy(runDeck = updatedDeck))
        }
    }

    fun sandboxClearCardItems(cardId: String) {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        val updatedDeck = run.runDeck.map { entry ->
            if (entry.cardId == cardId) entry.copy(attachedItemIds = emptyList()) else entry
        }
        _uiState.update {
            it.copy(
                activeRun = run.copy(runDeck = updatedDeck),
                bannerMessage = "Đã gỡ toàn bộ vật phẩm trên ${CardCatalog.getCard(cardId).name}."
            )
        }
    }

    fun sandboxAddCardToDeck(cardId: String, copies: Int = 2) {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        val card = CardCatalog.findCardOrNull(cardId) ?: return
        val existing = run.runDeck.find { it.cardId == cardId }
        val updatedDeck = if (existing != null) {
            run.runDeck.map { entry ->
                if (entry.cardId == cardId) entry.copy(copies = (entry.copies + 1).coerceAtMost(6)) else entry
            }
        } else {
            run.runDeck + DeckCardEntry(cardId = cardId, copies = copies.coerceIn(1, 6))
        }
        _uiState.update {
            it.copy(
                activeRun = run.copy(runDeck = updatedDeck),
                bannerMessage = "Đã thêm ${card.name} vào bộ bài test."
            )
        }
    }

    fun sandboxRemoveCardFromDeck(cardId: String) {
        val run = _uiState.value.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        if (run.runDeck.size <= 1) {
            _uiState.update { it.copy(bannerMessage = "Bộ bài test cần ít nhất 1 lá bài.") }
            return
        }
        val updatedDeck = run.runDeck.filterNot { it.cardId == cardId }
        _uiState.update {
            it.copy(activeRun = run.copy(runDeck = updatedDeck))
        }
    }

    fun sandboxLaunchTestCombat(nodeId: String = "sb_dummy_basic") {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId) ?: return
        if (!adventure.isSandbox) return
        val loadout = state.championLoadouts[run.championId] ?: return
        val node = adventure.mapNodes.find { it.id == nodeId }
            ?: adventure.mapNodes.firstOrNull {
                it.type == NodeType.COMBAT || it.type == NodeType.ELITE_COMBAT || it.type == NodeType.MID_BOSS
            }
            ?: return
        val combat = CombatEngine.createEncounter(
            run,
            loadout,
            adventure,
            node,
            rngSeed = kotlin.random.Random.nextLong()
        )
        _uiState.update {
            it.copy(
                combatState = combat,
                activeNodeIdInProgress = node.id,
                pendingPostCombatNode = node,
                screen = AppScreen.Combat
            )
        }
        scheduleAiTurnIfNeeded(combat)
    }

    // --- DRAFT & ENCOUNTER ACTIONS ---

    private fun rollRarity(odds: RarityOdds): Rarity {
        val roll = Random.nextDouble()
        return when {
            roll < odds.legendary -> Rarity.LEGENDARY
            roll < odds.legendary + odds.epic -> Rarity.EPIC
            roll < odds.legendary + odds.epic + odds.rare -> Rarity.RARE
            else -> Rarity.COMMON
        }
    }

    internal fun pickPowerForRarityWithFallback(
        pool: List<PowerTemplate>,
        targetRarity: Rarity,
        random: Random = Random.Default
    ): PowerTemplate? {
        if (pool.isEmpty()) return null
        val fallbackOrder = when (targetRarity) {
            Rarity.COMMON -> listOf(Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)
            Rarity.RARE -> listOf(Rarity.RARE, Rarity.COMMON, Rarity.EPIC, Rarity.LEGENDARY)
            Rarity.EPIC -> listOf(Rarity.EPIC, Rarity.RARE, Rarity.LEGENDARY, Rarity.COMMON)
            Rarity.LEGENDARY -> listOf(Rarity.LEGENDARY, Rarity.EPIC, Rarity.RARE, Rarity.COMMON)
        }
        for (candidateRarity in fallbackOrder) {
            val match = pool.filter { it.rarity == candidateRarity }
            if (match.isNotEmpty()) return match[random.nextInt(match.size)]
        }
        return pool[random.nextInt(pool.size)]
    }

    private fun pickPowerByOdds(pool: List<PowerTemplate>, championLevel: Int): PowerTemplate? {
        if (pool.isEmpty()) return null
        val rarity = rollRarity(rarityOddsForLevel(championLevel))
        return pickPowerForRarityWithFallback(pool, rarity)
    }

    internal fun isItemCompatibleWithCard(item: ItemTemplate, card: CardTemplate): Boolean =
        com.example.engine.PowerResolver.isItemCompatibleWithCard(item, card)

    internal fun pickItemForRarityWithFallback(
        pool: List<ItemTemplate>,
        targetRarity: Rarity,
        random: Random = Random.Default
    ): ItemTemplate? {
        if (pool.isEmpty()) return null
        val fallbackOrder = when (targetRarity) {
            Rarity.COMMON -> listOf(Rarity.COMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)
            Rarity.RARE -> listOf(Rarity.RARE, Rarity.COMMON, Rarity.EPIC, Rarity.LEGENDARY)
            Rarity.EPIC -> listOf(Rarity.EPIC, Rarity.RARE, Rarity.LEGENDARY, Rarity.COMMON)
            Rarity.LEGENDARY -> listOf(Rarity.LEGENDARY, Rarity.EPIC, Rarity.RARE, Rarity.COMMON)
        }
        for (candidateRarity in fallbackOrder) {
            val match = pool.filter { it.rarity == candidateRarity }
            if (match.isNotEmpty()) return match[random.nextInt(match.size)]
        }
        return pool[random.nextInt(pool.size)]
    }

    internal fun rollCardOffers(
        count: Int = 3,
        championLevel: Int = 1,
        excludedCardIds: Set<String> = emptySet()
    ): List<CardRewardOffer> {
        val odds = rarityOddsForLevel(championLevel)
        val pickedCards = mutableListOf<CardTemplate>()
        val pool = CardCatalog.collectibleRewardPool
        val nonExcludedPool = pool.filterNot { excludedCardIds.contains(it.id) }
        val primaryPool = if (nonExcludedPool.size >= count) nonExcludedPool else pool
        repeat(count) {
            val targetRarity = rollRarity(odds)
            val candidates = primaryPool.filter { it.rarity == targetRarity && !pickedCards.contains(it) }
                .ifEmpty { primaryPool.filterNot { pickedCards.contains(it) } }
                .ifEmpty { pool.filterNot { pickedCards.contains(it) } }
                .ifEmpty { pool }
            pickedCards.add(candidates.random())
        }
        return pickedCards.map { card ->
            val itemPool = CardCatalog.mapItems
            val chosenItem = if (itemPool.isEmpty()) {
                null
            } else {
                val validItems = itemPool.filter { isItemCompatibleWithCard(it, card) }.ifEmpty { itemPool }
                val itemRarity = rollRarity(odds)
                pickItemForRarityWithFallback(validItems, itemRarity) ?: validItems.random()
            }
            CardRewardOffer(card, chosenItem)
        }
    }

    internal fun rollPowerOptions(
        ownedPowerIds: List<String>,
        championLevel: Int = 1,
        excludedPowerIds: Set<String> = emptySet(),
        customPowerPoolIds: List<String> = emptyList()
    ): List<PowerTemplate> {
        val basePool = if (customPowerPoolIds.isNotEmpty()) {
            customPowerPoolIds.mapNotNull { CardCatalog.findPowerOrNull(it) }.distinctBy { it.id }
        } else {
            CardCatalog.powers
        }
        val unowned = basePool.filterNot { ownedPowerIds.contains(it.id) }
        val nonExcludedUnowned = unowned.filterNot { excludedPowerIds.contains(it.id) }
        val pool = when {
            nonExcludedUnowned.size >= 3 -> nonExcludedUnowned
            unowned.size >= 3 -> unowned
            nonExcludedUnowned.isNotEmpty() -> nonExcludedUnowned
            unowned.isNotEmpty() -> unowned
            else -> basePool.filterNot { excludedPowerIds.contains(it.id) }
                .let { if (it.size >= 3) it else basePool }
        }.toMutableList()
        val picked = mutableListOf<PowerTemplate>()
        repeat(minOf(3, pool.size)) {
            val chosen = pickPowerByOdds(pool, championLevel) ?: pool.first()
            picked.add(chosen)
            pool.remove(chosen)
        }
        return picked
    }

    fun pickCardReward(offer: CardRewardOffer) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val updatedDeck = addCardWithItemToDeck(run.runDeck, offer.card.id, offer.attachedItem?.id)
        val updatedRun = run.copy(runDeck = updatedDeck)
        val itemSuffix = offer.attachedItem?.let { " [${it.name}]" } ?: ""

        val wasMidBoss = state.pendingPostCombatNode?.type == NodeType.MID_BOSS
        if (wasMidBoss) {
            val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
            val customPool = AdventureCatalog.findAdventureOrNull(updatedRun.adventureId)?.customPowerPoolIds.orEmpty()
            val powerOffers = rollPowerOptions(updatedRun.activePowerIds, champLevel, customPowerPoolIds = customPool)
            _uiState.update {
                it.copy(
                    activeRun = updatedRun,
                    powerDraftOptions = powerOffers,
                    pendingPostCombatNode = null,
                    activeNodeIdInProgress = null,
                    screen = AppScreen.PowerDraft,
                    bannerMessage = "Vượt ải Trùm Giữa Chặng! Chọn 1 Sức Mạnh thưởng."
                )
            }
        } else {
            _uiState.update { it.copy(pendingPostCombatNode = null) }
            persistAndShowMap(updatedRun, "Đã thêm ${offer.card.name}$itemSuffix vào bộ bài.")
        }
    }

    fun skipCardDraft() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val wasMidBoss = state.pendingPostCombatNode?.type == NodeType.MID_BOSS
        if (wasMidBoss) {
            val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
            val customPool = AdventureCatalog.findAdventureOrNull(run.adventureId)?.customPowerPoolIds.orEmpty()
            _uiState.update {
                it.copy(
                    powerDraftOptions = rollPowerOptions(run.activePowerIds, champLevel, customPowerPoolIds = customPool),
                    pendingPostCombatNode = null,
                    activeNodeIdInProgress = null,
                    screen = AppScreen.PowerDraft
                )
            }
        } else {
            _uiState.update { it.copy(pendingPostCombatNode = null) }
            persistAndShowMap(run)
        }
    }

    fun rerollCardDraft() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        if (run.rerollsRemaining <= 0) return
        val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
        val excludedIds = state.cardDraftOptions.map { it.card.id }.toSet()
        val updated = run.copy(rerollsRemaining = run.rerollsRemaining - 1)
        _uiState.update {
            it.copy(
                activeRun = updated,
                cardDraftOptions = rollCardOffers(3, champLevel, excludedIds),
                bannerMessage = "Đã đổi lại danh sách lá bài."
            )
        }
    }

    fun pickPowerReward(power: PowerTemplate) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress
        val updatedRun = run.copy(
            activePowerIds = run.activePowerIds + power.id,
            currentNodeId = nodeId ?: run.currentNodeId,
            completedNodeIds = if (nodeId != null) (run.completedNodeIds + nodeId).distinct() else run.completedNodeIds
        )
        _uiState.update { it.copy(activeNodeIdInProgress = null) }
        persistAndShowMap(updatedRun, "Đã nhận Sức Mạnh: ${power.name}!")
    }

    fun rerollPowerDraft() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        if (run.rerollsRemaining <= 0) return
        val champLevel = state.championLoadouts[run.championId]?.championLevel ?: 1
        val excludedIds = state.powerDraftOptions.map { it.id }.toSet()
        val customPool = AdventureCatalog.findAdventureOrNull(run.adventureId)?.customPowerPoolIds.orEmpty()
        val updated = run.copy(rerollsRemaining = run.rerollsRemaining - 1)
        _uiState.update {
            it.copy(
                activeRun = updated,
                powerDraftOptions = rollPowerOptions(updated.activePowerIds, champLevel, excludedIds, customPool),
                bannerMessage = "Đã đổi lại danh sách Sức Mạnh."
            )
        }
    }

    // --- CỬA HÀNG ---

    fun buyShopCard(index: Int) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val offer = state.shopCards.getOrNull(index) ?: return
        if (offer.purchased || run.gold < offer.goldCost) return

        val updatedDeck = addCardWithItemToDeck(run.runDeck, offer.card.id, offer.attachedItem?.id)
        val updatedRun = run.copy(gold = run.gold - offer.goldCost, runDeck = updatedDeck)
        val updatedOffers = state.shopCards.mapIndexed { idx, item ->
            if (idx == index) item.copy(purchased = true) else item
        }
        val itemSuffix = offer.attachedItem?.let { " [${it.name}]" } ?: ""
        _uiState.update {
            it.copy(
                activeRun = updatedRun,
                shopCards = updatedOffers,
                bannerMessage = "Đã mua ${offer.card.name}$itemSuffix!"
            )
        }
    }

    fun selectShopItemToAttach(index: Int?) {
        val state = _uiState.value
        if (index != null) {
            val offer = state.shopItems.getOrNull(index) ?: return
            val run = state.activeRun ?: return
            if (offer.purchased || run.gold < offer.goldCost) return
        }
        _uiState.update { it.copy(pendingShopItemIndex = index) }
    }

    fun attachPendingShopItemToDeckCard(cardId: String) {
        val state = _uiState.value
        val idx = state.pendingShopItemIndex ?: return
        val offer = state.shopItems.getOrNull(idx) ?: return
        val run = state.activeRun ?: return
        if (offer.purchased || run.gold < offer.goldCost) return
        val targetCard = CardCatalog.findCardOrNull(cardId) ?: return
        if (!isItemCompatibleWithCard(offer.item, targetCard)) {
            _uiState.update {
                it.copy(bannerMessage = "${offer.item.name} yêu cầu đơn vị có chi phí gốc phù hợp!")
            }
            return
        }

        val updatedDeck = attachItemToCardInDeck(run.runDeck, cardId, offer.item.id)
        val updatedRun = run.copy(gold = run.gold - offer.goldCost, runDeck = updatedDeck)
        val updatedItems = state.shopItems.mapIndexed { i, it -> if (i == idx) it.copy(purchased = true) else it }
        _uiState.update {
            it.copy(
                activeRun = updatedRun,
                shopItems = updatedItems,
                pendingShopItemIndex = null,
                bannerMessage = "Đã gắn ${offer.item.name} vào ${CardCatalog.getCard(cardId).name}!"
            )
        }
    }

    fun buyShopPower() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val offer = state.shopPower ?: return
        if (offer.purchased || run.gold < offer.goldCost) return

        val updatedRun = run.copy(
            gold = run.gold - offer.goldCost,
            activePowerIds = run.activePowerIds + offer.power.id
        )
        _uiState.update {
            it.copy(
                activeRun = updatedRun,
                shopPower = offer.copy(purchased = true),
                bannerMessage = "Đã mua Sức Mạnh: ${offer.power.name}!"
            )
        }
    }

    fun leaveShop() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        completeNodeAndReturnToMap(run, nodeId)
    }

    // --- HEALER, REINFORCEMENT, CHEST, EVENT ---

    fun healAtHealer() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        val node = AdventureCatalog.findAdventureOrNull(run.adventureId)?.mapNodes?.find { it.id == nodeId }
        val healedHp = when {
            node?.isFullHeal == true -> run.maxNexusHp
            (node?.healAmount ?: 0) > 0 -> minOf(run.maxNexusHp, run.currentNexusHp + node!!.healAmount)
            else -> minOf(run.maxNexusHp, run.currentNexusHp + maxOf(6, (run.maxNexusHp * 0.4f).toInt()))
        }
        val updated = run.copy(currentNexusHp = healedHp)
        completeNodeAndReturnToMap(updated, nodeId, "Đã hồi phục Nhà Chính lên $healedHp/${run.maxNexusHp} Máu.")
    }

    fun cutCardAtHealer(cardId: String) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        if (run.runDeck.sumOf { it.copies } <= 6) {
            _uiState.update { it.copy(bannerMessage = "Bộ bài không thể ít hơn 6 lá.") }
            return
        }
        val updatedDeck = run.runDeck.mapNotNull { entry ->
            if (entry.cardId == cardId) {
                if (entry.copies > 1) entry.copy(copies = entry.copies - 1) else null
            } else entry
        }
        val updated = run.copy(runDeck = updatedDeck)
        completeNodeAndReturnToMap(updated, nodeId, "Đã xóa 1 bản sao ${CardCatalog.getCard(cardId).name} khỏi bộ bài.")
    }

    fun pickReinforcementPackage(pkg: CardCatalog.ReinforcementPackage) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        var deck = run.runDeck
        pkg.cardIds.forEach { cardId ->
            deck = addCardWithItemToDeck(deck, cardId, null)
        }
        val updated = run.copy(runDeck = deck)
        completeNodeAndReturnToMap(updated, nodeId, "Đã chiêu mộ ${pkg.title}!")
    }

    fun applyChestItemToCard(cardId: String) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        val item = state.chestOfferedItem ?: return
        val targetCard = CardCatalog.findCardOrNull(cardId) ?: return
        if (!isItemCompatibleWithCard(item, targetCard)) {
            _uiState.update {
                it.copy(bannerMessage = "${item.name} yêu cầu đơn vị có chi phí gốc phù hợp!")
            }
            return
        }
        val updatedDeck = attachItemToCardInDeck(run.runDeck, cardId, item.id)
        val updated = run.copy(runDeck = updatedDeck)
        completeNodeAndReturnToMap(updated, nodeId, "Đã gắn ${item.name} cho ${CardCatalog.getCard(cardId).name}!")
    }

    fun applyChampionChestItem(itemId: String) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        val champCardId = CardCatalog.findChampionOrNull(run.championId)?.cardId
            ?: run.runDeck.firstOrNull { CardCatalog.findCardOrNull(it.cardId)?.isChampion == true }?.cardId
            ?: run.runDeck.firstOrNull()?.cardId
            ?: return
        val item = CardCatalog.getItem(itemId)
        val updatedDeck = attachItemToCardInDeck(run.runDeck, champCardId, item.id)
        val updated = run.copy(runDeck = updatedDeck)
        completeNodeAndReturnToMap(updated, nodeId, "Đã gắn ${item.name} cho ${CardCatalog.getCard(champCardId).name}!")
    }

    fun skipEmptyItemChest() {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return
        completeNodeAndReturnToMap(run, nodeId, "Kho vật phẩm hiện đang trống.")
    }

    fun chooseNarrativeOption(optionId: String) {
        val state = _uiState.value
        val run = state.activeRun ?: return
        val nodeId = state.activeNodeIdInProgress ?: return

        var updated = run
        val msg: String
        when (optionId) {
            "opt_blood_power" -> {
                val hpCost = minOf(run.currentNexusHp - 1, 6)
                val epicPower = CardCatalog.powers.filter {
                    it.rarity == Rarity.EPIC && !run.activePowerIds.contains(it.id)
                }.randomOrNull() ?: CardCatalog.powers.random()
                updated = run.copy(
                    currentNexusHp = maxOf(1, run.currentNexusHp - hpCost),
                    activePowerIds = run.activePowerIds + epicPower.id
                )
                msg = "Đã hiến tế $hpCost Máu để nhận ${epicPower.name}!"
            }
            "opt_gold" -> {
                updated = run.copy(gold = run.gold + 130)
                msg = "Tìm thấy kho báu bí mật: +130 Vàng!"
            }
            else -> {
                val healed = minOf(run.maxNexusHp, run.currentNexusHp + 6)
                updated = run.copy(currentNexusHp = healed, rerollsRemaining = run.rerollsRemaining + 1)
                msg = "Đã hồi +6 Máu và nhận +1 Lượt Đổi!"
            }
        }
        completeNodeAndReturnToMap(updated, nodeId, msg)
    }

    private fun buildNarrativeEvent(node: MapNode): NarrativeEventData {
        return NarrativeEventData(
            title = node.title,
            flavor = "Bạn phát hiện một ngôi đền cổ Runeterra đang phát sáng với những ký tự cổ ngữ huyền bí. Hãy chọn cách tiếp nhận ban phước.",
            options = listOf(
                NarrativeOption("opt_blood_power", "Huyết Thệ Đổi Sức Mạnh", "Mất 6 Máu Nhà Chính để nhận ngẫu nhiên 1 Sức Mạnh Sử Thi."),
                NarrativeOption("opt_gold", "Thu Thập Kho Báu Buôn Lậu", "Nhận +130 Vàng để mua sắm tại các Cửa Hàng."),
                NarrativeOption("opt_meditate", "Thiền Định Trước Bệ Thờ", "Hồi +6 Máu Nhà Chính và nhận +1 Lượt Đổi Lại.")
            )
        )
    }

    internal fun finishRunWithRewards(run: RunState, isVictory: Boolean) {
        val state = _uiState.value
        val adventure = AdventureCatalog.findAdventureOrNull(run.adventureId)
            ?: AdventureCatalog.getAdventure(run.adventureId)
        val champion = CardCatalog.findChampionOrNull(run.championId)
            ?: CardCatalog.getChampion(run.championId)
        val loadout = state.championLoadouts[run.championId] ?: return
        val meta = state.legendProfile

        val progressFactor = if (isVictory) 1f else maxOf(0.25f, run.battlesWon / 4f)
        val xpGained = (adventure.rewardXp * progressFactor).toInt()
        val fragGained = if (isVictory) adventure.rewardFragments else maxOf(5, adventure.rewardFragments / 3)
        val wildGained = if (isVictory) 5 else 2
        val legendGained = if (isVictory) (100 * adventure.starRating).toInt().coerceAtLeast(50) else 25

        var newXp = loadout.championXp + xpGained
        var newLevel = loadout.championLevel
        while (newXp >= newLevel * 200 && newLevel < 30) {
            newXp -= newLevel * 200
            newLevel++
        }
        val leveledUpTo = if (newLevel > loadout.championLevel) newLevel else null
        val newSlots = maxOf(loadout.unlockedRelicSlots, if (newLevel >= 8) 3 else if (newLevel >= 3) 2 else 1)

        val updatedLoadout = loadout.copy(
            championLevel = newLevel,
            championXp = newXp,
            fragments = loadout.fragments + fragGained,
            unlockedRelicSlots = newSlots
        )

        var newLegendPts = meta.legendPoints + legendGained
        var newLegendLvl = meta.legendLevel
        while (newLegendPts >= newLegendLvl * 100) {
            newLegendPts -= newLegendLvl * 100
            newLegendLvl++
        }
        val updatedMeta = meta.copy(
            legendLevel = newLegendLvl,
            legendPoints = newLegendPts,
            wildFragments = meta.wildFragments + wildGained,
            starCrystals = meta.starCrystals + (if (isVictory) 2 else 0),
            gemstones = meta.gemstones + (if (isVictory) 10 else 3),
            completedAdventureIds = if (isVictory) (meta.completedAdventureIds + adventure.id).distinct() else meta.completedAdventureIds,
            totalRunsWon = meta.totalRunsWon + (if (isVictory) 1 else 0)
        )

        _uiState.update {
            it.copy(
                activeRun = null,
                combatState = null,
                activeNodeIdInProgress = null,
                pendingPostCombatNode = null,
                runRewardsSummary = RunRewardsSummary(
                    isVictory = isVictory,
                    championName = champion.name,
                    adventureName = adventure.name,
                    xpGained = xpGained,
                    fragmentsGained = fragGained,
                    legendPointsGained = legendGained,
                    wildFragmentsGained = wildGained,
                    battlesWon = run.battlesWon,
                    leveledUpTo = leveledUpTo
                ),
                screen = AppScreen.RunSummary
            )
        }

        viewModelScope.launch {
            persistenceMutex.withLock {
                repository.saveChampionLoadout(updatedLoadout)
                repository.saveLegendProfile(updatedMeta)
                repository.clearActiveRun()
            }
        }
    }

    // --- HELPERS ---

    private fun completeNodeAndReturnToMap(run: RunState, nodeId: String, message: String? = null) {
        val updated = run.copy(
            currentNodeId = nodeId,
            completedNodeIds = (run.completedNodeIds + nodeId).distinct()
        )
        _uiState.update {
            it.copy(
                activeNodeIdInProgress = null,
                pendingShopItemIndex = null,
                chestOfferedItem = null,
                chestChampionItemOptions = emptyList()
            )
        }
        persistAndShowMap(updated, message)
    }

    private fun persistAndShowMap(run: RunState, message: String? = null) {
        _uiState.update {
            it.copy(
                activeRun = run,
                screen = AppScreen.AdventureMap,
                bannerMessage = message
            )
        }
    }

    private fun addCardWithItemToDeck(
        deck: List<DeckCardEntry>,
        cardId: String,
        itemId: String?
    ): List<DeckCardEntry> {
        val existing = deck.find { it.cardId == cardId }
        return if (existing != null) {
            deck.map { entry ->
                if (entry.cardId == cardId) {
                    entry.copy(
                        copies = entry.copies + 1,
                        attachedItemIds = if (itemId != null) entry.attachedItemIds + itemId else entry.attachedItemIds
                    )
                } else entry
            }
        } else {
            deck + DeckCardEntry(
                cardId = cardId,
                copies = 2,
                attachedItemIds = if (itemId != null) listOf(itemId) else emptyList()
            )
        }
    }

    private fun attachItemToCardInDeck(
        deck: List<DeckCardEntry>,
        cardId: String,
        itemId: String
    ): List<DeckCardEntry> {
        return deck.map { entry ->
            if (entry.cardId == cardId) {
                entry.copy(attachedItemIds = entry.attachedItemIds + itemId)
            } else entry
        }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(GameRepository.getInstance(application)) as T
                }
            }
        }
    }
}
