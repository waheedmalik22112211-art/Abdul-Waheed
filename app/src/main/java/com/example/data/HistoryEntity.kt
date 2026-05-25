package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "yield_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fieldName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val calculationMethod: String, // "Kernel Count Estimation" or "Bulk Harvest Weight"
    val summaryInputs: String,     // E.g., "Row: 30\" | Ears: 29 | Rows: 16 | Kernels: 35"
    val estimatedYield: Double,    // Raw yield value in Bushels per Acre
    val densityAdjustmentApplied: Boolean = false,
    val moisturePercentage: Double = 15.5,
    val totalAcres: Double = 0.0,
    val notes: String = ""
)
