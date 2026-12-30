package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "simulation_snapshots")
data class SimulationSnapshotEntity(
    @PrimaryKey val id: Int = 1,
    val savedAtMs: Long,
    val simYear: Int,
    val simMonth: Int,
    val simDay: Int,
    val payloadJson: String
)
