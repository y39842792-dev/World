package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SimulationDao {
    @Query("SELECT * FROM simulation_snapshots WHERE id = 1 LIMIT 1")
    fun observeLatestSnapshot(): Flow<SimulationSnapshotEntity?>

    @Query("SELECT * FROM simulation_snapshots WHERE id = 1 LIMIT 1")
    suspend fun getLatestSnapshot(): SimulationSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSnapshot(snapshot: SimulationSnapshotEntity)

    @Query("DELETE FROM simulation_snapshots")
    suspend fun clearSnapshots()
}
