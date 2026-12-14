package com.example.data.repository

import android.content.Context
import com.example.data.local.GameDatabase
import com.example.data.local.dao.GameDao
import com.example.data.local.entity.ChampionLoadoutEntity
import com.example.data.local.entity.PlayerMetaEntity
import com.example.data.local.entity.SavedRunEntity
import com.example.model.CardCatalog
import com.example.model.ChampionLoadout
import com.example.model.DeckCardEntry
import com.example.model.LegendProfile
import com.example.model.RunState
import com.example.util.AppLogger
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

class GameRepository(
    private val dao: GameDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val appContext: Context? = null
) {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }
    private val runStateAdapter by lazy {
        moshi.adapter(RunState::class.java)
    }

    val championLoadouts: Flow<Map<String, ChampionLoadout>> =
        dao.observeChampionLoadouts()
            .map { list -> list.associate { it.championId to it.toDomain() } }
            .flowOn(ioDispatcher)

    val legendProfile: Flow<LegendProfile> =
        dao.observePlayerMeta()
            .map { it?.toDomain() ?: LegendProfile() }
            .flowOn(ioDispatcher)

    val activeSavedRun: Flow<RunState?> =
        dao.observeSavedRun()
            .map { entity -> entity?.let { deserializeRunState(it.runJson) } }
            .flowOn(ioDispatcher)

    suspend fun ensureSeeded() = withContext(ioDispatcher) {
        appContext?.let { CardCatalog.ensureLocalized(it) }
        val validRelicSet = CardCatalog.relics.map { it.id }.toSet()
        val seededRelicIds = com.example.model.RelicLoadoutLogic.defaultOwnedRelicIds()
        val existingMeta = dao.getPlayerMeta()
        if (existingMeta == null) {
            dao.upsertPlayerMeta(
                PlayerMetaEntity.fromDomain(
                    LegendProfile(
                        legendLevel = 30,
                        legendPoints = 0,
                        wildFragments = 999_999,
                        starCrystals = 999_999,
                        novaCrystals = 999_999,
                        gemstones = 999_999,
                        ownedRelicIds = seededRelicIds
                    )
                )
            )
        } else {
            val domainMeta = existingMeta.toDomain()
            val currentCounts = domainMeta.ownedRelicIds
                .filter { it in validRelicSet }
                .groupingBy { it }
                .eachCount()
            val cleanedOwned = CardCatalog.relics.flatMap { relic ->
                val minRequired = if (relic.rarity == com.example.model.Rarity.RARE) 3 else 1
                val desiredCount = maxOf(minRequired, currentCounts[relic.id] ?: 0)
                List(desiredCount) { relic.id }
            }
            if (cleanedOwned != domainMeta.ownedRelicIds) {
                dao.upsertPlayerMeta(PlayerMetaEntity.fromDomain(domainMeta.copy(ownedRelicIds = cleanedOwned)))
            }
        }

        val existingSaved = dao.getSavedRun()?.let { deserializeRunState(it.runJson) }
        if (existingSaved != null) {
            if (CardCatalog.findChampionOrNull(existingSaved.championId) == null ||
                com.example.model.AdventureCatalog.findAdventureOrNull(existingSaved.adventureId) == null
            ) {
                dao.clearSavedRun()
            } else {
                val validPowerIds = existingSaved.activePowerIds
                    .map { if (it == "pow_domination") "P0112" else it }
                    .filter { CardCatalog.findPowerOrNull(it) != null }
                if (validPowerIds != existingSaved.activePowerIds) {
                    dao.upsertSavedRun(SavedRunEntity(id = 1, runJson = serializeRunState(existingSaved.copy(activePowerIds = validPowerIds))))
                }
            }
        }

        val defaultAniviaRelics = listOf("R0017", "R0020", "R0052")
        val defaultTryndamereRelics = listOf("R0159", "R0003", "R0001")
        val defaultTahmKenchRelics = listOf("R0020", "R0040", "R0037")
        for (champ in CardCatalog.champions) {
            val existing = dao.getChampionLoadout(champ.id)
            if (existing == null) {
                val initialRelics = when (champ.id) {
                    "champ_anivia" -> defaultAniviaRelics
                    "champ_tryndamere" -> defaultTryndamereRelics
                    "champ_tahm_kench" -> defaultTahmKenchRelics
                    else -> listOf(null, null, null)
                }
                val isFullUnlockChamp = champ.id == "champ_lissandra" ||
                    champ.id == "champ_vladimir" ||
                    champ.id == "champ_mordekaiser"
                val isFeaturedChamp = champ.id == "champ_anivia" || champ.id == "champ_tryndamere" || champ.id == "champ_tahm_kench"
                val hasNoStarsYet = champ.starPowers.isEmpty()
                val loadout = ChampionLoadout(
                    championId = champ.id,
                    isUnlocked = true,
                    starLevel = when {
                        hasNoStarsYet -> 0
                        isFullUnlockChamp -> 6
                        isFeaturedChamp -> 2
                        else -> 1
                    },
                    championLevel = when {
                        hasNoStarsYet -> 1
                        isFeaturedChamp || isFullUnlockChamp -> 30
                        else -> 4
                    },
                    championXp = 0,
                    fragments = 99_999,
                    unlockedConstellationNodes = if (isFullUnlockChamp) champ.constellationNodes.map { it.id } else emptyList(),
                    equippedRelics = initialRelics,
                    unlockedRelicSlots = 3,
                    cosmicForgedSlots = if (isFeaturedChamp || isFullUnlockChamp) 3 else 0
                )
                dao.upsertChampionLoadout(ChampionLoadoutEntity.fromDomain(loadout))
            } else {
                val domainLoadout = existing.toDomain()
                var updatedLoadout = domainLoadout
                var changed = false
                val hasInvalidRelic = domainLoadout.equippedRelics.any { it != null && it !in validRelicSet }
                if (hasInvalidRelic) {
                    val migratedRelics = if (champ.id == "champ_anivia" &&
                        domainLoadout.equippedRelics.all { it != null && it !in validRelicSet }
                    ) {
                        defaultAniviaRelics
                    } else if (champ.id == "champ_tryndamere" &&
                        domainLoadout.equippedRelics.all { it != null && it !in validRelicSet }
                    ) {
                        defaultTryndamereRelics
                    } else if (champ.id == "champ_tahm_kench" &&
                        domainLoadout.equippedRelics.all { it != null && it !in validRelicSet }
                    ) {
                        defaultTahmKenchRelics
                    } else {
                        domainLoadout.equippedRelics.map { id -> if (id != null && id in validRelicSet) id else null }
                    }
                    updatedLoadout = updatedLoadout.copy(equippedRelics = migratedRelics)
                    changed = true
                }
                if (champ.id == "champ_vladimir" &&
                    updatedLoadout.starLevel >= 6 &&
                    updatedLoadout.championLevel >= 30 &&
                    champ.constellationNodes.any { it.id !in updatedLoadout.unlockedConstellationNodes }
                ) {
                    updatedLoadout = updatedLoadout.copy(
                        unlockedConstellationNodes = (updatedLoadout.unlockedConstellationNodes + champ.constellationNodes.map { it.id }).distinct()
                    )
                    changed = true
                }
                if (champ.id == "champ_mordekaiser" &&
                    (updatedLoadout.starLevel < 6 || updatedLoadout.championLevel < 30 || updatedLoadout.unlockedRelicSlots < 3)
                ) {
                    updatedLoadout = updatedLoadout.copy(
                        isUnlocked = true,
                        starLevel = maxOf(6, updatedLoadout.starLevel),
                        championLevel = maxOf(30, updatedLoadout.championLevel),
                        unlockedRelicSlots = maxOf(3, updatedLoadout.unlockedRelicSlots),
                        cosmicForgedSlots = maxOf(3, updatedLoadout.cosmicForgedSlots)
                    )
                    changed = true
                }
                if (changed) {
                    dao.upsertChampionLoadout(ChampionLoadoutEntity.fromDomain(updatedLoadout))
                }
            }
        }
    }

    suspend fun saveChampionLoadout(loadout: ChampionLoadout) = withContext(ioDispatcher) {
        dao.upsertChampionLoadout(ChampionLoadoutEntity.fromDomain(loadout))
    }

    suspend fun saveLegendProfile(profile: LegendProfile) = withContext(ioDispatcher) {
        dao.upsertPlayerMeta(PlayerMetaEntity.fromDomain(profile))
    }

    suspend fun saveActiveRun(runState: RunState) = withContext(ioDispatcher) {
        dao.upsertSavedRun(SavedRunEntity(id = 1, runJson = serializeRunState(runState)))
    }

    suspend fun clearActiveRun() = withContext(ioDispatcher) {
        dao.clearSavedRun()
    }

    private fun serializeRunState(run: RunState): String {
        return runStateAdapter.toJson(run)
    }

    private fun deserializeRunState(raw: String): RunState? {
        return try {
            runStateAdapter.fromJson(raw)
        } catch (e: JsonDataException) {
            AppLogger.e(TAG, "Invalid saved RunState JSON schema; discarding saved run", e)
            null
        } catch (e: JsonEncodingException) {
            AppLogger.e(TAG, "Malformed saved RunState JSON encoding; discarding saved run", e)
            null
        } catch (e: IOException) {
            AppLogger.e(TAG, "Failed to read saved RunState JSON; discarding saved run", e)
            null
        }
    }

    companion object {
        private const val TAG = "GameRepository"
        @Volatile
        private var INSTANCE: GameRepository? = null

        fun getInstance(context: Context): GameRepository {
            val appCtx = context.applicationContext ?: context
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val db = GameDatabase.getDatabase(appCtx)
                    val instance = GameRepository(db.gameDao(), appContext = appCtx)
                    INSTANCE = instance
                    instance
                }
            }
        }
    }
}
