package com.example

import com.example.data.local.dao.GameDao
import com.example.data.local.entity.ChampionLoadoutEntity
import com.example.data.local.entity.PlayerMetaEntity
import com.example.data.local.entity.SavedRunEntity
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.engine.SpellStackEntry
import com.example.model.AdventureCatalog
import com.example.model.CardTemplate
import com.example.model.HandCardInstance
import com.example.model.UnitOnBoard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeGameDao : GameDao {
    private val loadouts = MutableStateFlow<List<ChampionLoadoutEntity>>(emptyList())
    private val meta = MutableStateFlow<PlayerMetaEntity?>(null)
    private val savedRun = MutableStateFlow<SavedRunEntity?>(null)

    override fun observeChampionLoadouts(): Flow<List<ChampionLoadoutEntity>> = loadouts
    override suspend fun getChampionLoadout(id: String): ChampionLoadoutEntity? =
        loadouts.value.find { it.championId == id }

    override suspend fun upsertChampionLoadout(entity: ChampionLoadoutEntity) {
        loadouts.value = loadouts.value.filterNot { it.championId == entity.championId } + entity
    }

    override suspend fun upsertAllChampionLoadouts(entities: List<ChampionLoadoutEntity>) {
        val ids = entities.map { it.championId }.toSet()
        loadouts.value = loadouts.value.filterNot { ids.contains(it.championId) } + entities
    }

    override fun observePlayerMeta(): Flow<PlayerMetaEntity?> = meta
    override suspend fun getPlayerMeta(): PlayerMetaEntity? = meta.value
    override suspend fun upsertPlayerMeta(entity: PlayerMetaEntity) {
        meta.value = entity
    }

    override suspend fun deleteOtherChampionLoadouts(keepId: String) {
        loadouts.value = loadouts.value.filter { it.championId == keepId }
    }

    override fun observeSavedRun(): Flow<SavedRunEntity?> = savedRun
    override suspend fun getSavedRun(): SavedRunEntity? = savedRun.value
    override suspend fun upsertSavedRun(entity: SavedRunEntity) {
        savedRun.value = entity
    }

    override suspend fun clearSavedRun() {
        savedRun.value = null
    }
}

internal fun testBaseState(
    playerMana: Int = 10,
    enemyMana: Int = 10,
    playerBoard: List<UnitOnBoard> = emptyList(),
    enemyBoard: List<UnitOnBoard> = emptyList(),
    playerHand: List<HandCardInstance> = emptyList(),
    enemyHand: List<CardTemplate> = emptyList(),
    phase: CombatPhase = CombatPhase.MAIN_ACTION_PHASE,
    priorityHolder: PriorityHolder = PriorityHolder.PLAYER,
    playerHasAttackToken: Boolean = true,
    playerInitiatedCombat: Boolean = true,
    blockCommitted: Boolean = false,
    attackingUnitIds: List<String> = emptyList(),
    blockPairings: Map<String, String> = emptyMap(),
    confirmedBlockedAttackerIds: Set<String> = emptySet(),
    spellStack: List<SpellStackEntry> = emptyList(),
    lastStackCaster: PriorityHolder? = null
): CombatState {
    val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
    val node = adv.mapNodes.first { it.id == "d_fight_1a" }
    return CombatState(
        encounterNode = node,
        adventure = adv,
        championId = "champ_anivia",
        starLevel = 1,
        equippedRelics = emptyList(),
        activePowers = emptyList(),
        mutators = emptyList(),
        round = 3,
        playerNexusHp = 30,
        playerMaxHp = 30,
        enemyNexusHp = 20,
        enemyMaxHp = 20,
        playerMana = playerMana,
        playerMaxMana = 10,
        enemyMana = enemyMana,
        enemyMaxMana = 10,
        playerHasAttackToken = playerHasAttackToken,
        enemyHasAttackToken = !playerHasAttackToken,
        playerInitiatedCombat = playerInitiatedCombat,
        blockCommitted = blockCommitted,
        phase = phase,
        priorityHolder = priorityHolder,
        lastStackCaster = lastStackCaster,
        playerBoard = playerBoard,
        enemyBoard = enemyBoard,
        playerHand = playerHand,
        enemyHand = enemyHand,
        attackingUnitIds = attackingUnitIds,
        blockPairings = blockPairings,
        confirmedBlockedAttackerIds = confirmedBlockedAttackerIds,
        spellStack = spellStack
    )
}
