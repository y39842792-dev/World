package com.example.data.local

import com.example.model.WorldState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SimulationRepository(private val dao: SimulationDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(WorldState::class.java)

    val hasSavedSnapshot: Flow<Boolean> = dao.observeLatestSnapshot().map { it != null }

    suspend fun saveWorld(state: WorldState) = withContext(Dispatchers.IO) {
        val cleanState = state.copy(
            activeEffects = emptyList(), // don't persist ephemeral explosions
            hasSavedGame = true,
            lastSavedTimestamp = System.currentTimeMillis()
        )
        val json = adapter.toJson(cleanState)
        dao.saveSnapshot(
            SimulationSnapshotEntity(
                id = 1,
                savedAtMs = cleanState.lastSavedTimestamp,
                simYear = cleanState.currentDate.year,
                simMonth = cleanState.currentDate.month,
                simDay = cleanState.currentDate.day,
                payloadJson = json
            )
        )
    }

    suspend fun loadWorld(): WorldState? = withContext(Dispatchers.IO) {
        val entity = dao.getLatestSnapshot() ?: return@withContext null
        runCatching {
            val loaded = adapter.fromJson(entity.payloadJson)
            if (loaded != null && loaded.countries.size >= 190 && loaded.countries.first().originalName.isNotBlank() && loaded.globalTempC in -80f..80f) {
                loaded.copy(hasSavedGame = true, lastSavedTimestamp = entity.savedAtMs)
            } else {
                null // force fresh 195-country world if upgrading from older save schema
            }
        }.getOrNull()
    }

    suspend fun clearSavedWorld() = withContext(Dispatchers.IO) {
        dao.clearSnapshots()
    }
}
