package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.HistoryEntity
import com.example.data.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

class CornYieldViewModel(private val repository: HistoryRepository) : ViewModel() {

    // Ad Tracker State
    val testAdsMode = MutableStateFlow(true) // Default true for safe developer preview compilation

    // Method Selection Tab
    private val _currentTab = MutableStateFlow(0) // 0: Kernel Count, 1: Bulk Harvest, 2: Saved Logs
    val currentTab = _currentTab.asStateFlow()

    fun selectTab(index: Int) {
        _currentTab.value = index
    }

    // --- Tab 1: Kernel Count Estimation Inputs ---
    val kcFieldName = MutableStateFlow("North Corner Field")
    val kcRowWidthIndex = MutableStateFlow(1) // 30 inches default
    val kcEarCount = MutableStateFlow("29")
    val kcKernelRows = MutableStateFlow("16")
    val kcKernelsPerRow = MutableStateFlow("35")
    val kcWeightFactorIndex = MutableStateFlow(1) // Medium (85) default
    val kcNotes = MutableStateFlow("")

    // Row widths options
    val rowWidthOptions = listOf(
        RowWidthOption("15 inches", 15.0, "34 ft 10 in"),
        RowWidthOption("30 inches", 30.0, "17 ft 5 in"),
        RowWidthOption("36 inches", 36.0, "14 ft 6 in"),
        RowWidthOption("38 inches", 38.0, "13 ft 10 in")
    )

    // Grain Weights Options
    val weightFactorOptions = listOf(
        WeightOption("Large Kernels (Heavy Test Weight)", 75.0, "Excellent stress-free conditions"),
        WeightOption("Medium Kernels (Standard)", 85.0, "Average growing season conditions"),
        WeightOption("Small Kernels (Light/Stressed)", 95.0, "Drought, heat, or foliar diseases present")
    )

    // Calculated Kernel estimation
    val kernelEstimatedYield = MutableStateFlow(191.0)

    fun calculateKernelEstimation() {
        val rowOpt = rowWidthOptions.getOrNull(kcRowWidthIndex.value) ?: rowWidthOptions[1]
        val ears = kcEarCount.value.toDoubleOrNull() ?: 0.0
        val rows = kcKernelRows.value.toDoubleOrNull() ?: 0.0
        val kernels = kcKernelsPerRow.value.toDoubleOrNull() ?: 0.0
        val divisor = weightFactorOptions.getOrNull(kcWeightFactorIndex.value)?.factor ?: 85.0

        if (ears <= 0.0 || rows <= 0.0 || kernels <= 0.0) {
            kernelEstimatedYield.value = 0.0
            return
        }

        // Formula: Yield = (Ear population per 1/1000th acre) * (Kernel Rows) * (Kernels/Row) / Divisor
        // Note: ears counted in 1/1000th acre already represents ears in 1/1000th acre.
        val yield = (ears * rows * kernels) / divisor
        kernelEstimatedYield.value = round(yield, 1)
    }


    // --- Tab 2: Harvest Weight Adjustment Inputs ---
    val hwFieldName = MutableStateFlow("Flat Bottomlands")
    val hwTotalWeight = MutableStateFlow("55000") // lbs of loaded crop
    val hwMoisture = MutableStateFlow("21.5") // % moisture content
    val hwAcres = MutableStateFlow("12.4")     // harvested acres
    val hwNotes = MutableStateFlow("")

    val harvestEstimatedYield = MutableStateFlow(191.5)
    val harvestTotalBushels = MutableStateFlow(2374.6)

    fun calculateHarvestEstimation() {
        val weight = hwTotalWeight.value.toDoubleOrNull() ?: 0.0
        val moisture = hwMoisture.value.toDoubleOrNull() ?: 0.0
        val acres = hwAcres.value.toDoubleOrNull() ?: 0.0

        if (weight <= 0.0 || moisture <= 0.0 || acres <= 0.0) {
            harvestEstimatedYield.value = 0.0
            harvestTotalBushels.value = 0.0
            return
        }

        // Standard USDA Corn Weight is 56 lbs/bushel at 15.5% moisture
        // Adjusted dry weight = total physical wet weight * (100 - wet_moisture) / (100 - 15.5)
        val dryMatterRatio = (100.0 - moisture) / (100.0 - 15.5)
        val correctedWeight = weight * dryMatterRatio
        val dryBushels = correctedWeight / 56.0
        val yieldPerAcre = dryBushels / acres

        harvestTotalBushels.value = round(dryBushels, 1)
        harvestEstimatedYield.value = round(yieldPerAcre, 1)
    }


    // --- Room Data History ---
    val historyLogs: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun saveCalculation() {
        viewModelScope.launch {
            if (_currentTab.value == 0) {
                // Save Kernel Count Calculation
                calculateKernelEstimation()
                val rowOpt = rowWidthOptions.getOrNull(kcRowWidthIndex.value) ?: rowWidthOptions[1]
                val summary = "Row: ${rowOpt.label} | Ears: ${kcEarCount.value} | Rows: ${kcKernelRows.value} | Kernels: ${kcKernelsPerRow.value}"
                
                val log = HistoryEntity(
                    fieldName = kcFieldName.value.ifBlank { "Unassigned Field" },
                    calculationMethod = "Kernel Count Estimation",
                    summaryInputs = summary,
                    estimatedYield = kernelEstimatedYield.value,
                    notes = kcNotes.value
                )
                repository.insert(log)
                // Switch to History Tab to let them see results saved instantly!
                _currentTab.value = 2
            } else if (_currentTab.value == 1) {
                // Save Bulk Harvest Calculation
                calculateHarvestEstimation()
                val summary = "Weight: ${hwTotalWeight.value} lbs | Moisture: ${hwMoisture.value}% | Acres: ${hwAcres.value} ac"
                
                val log = HistoryEntity(
                    fieldName = hwFieldName.value.ifBlank { "Unassigned Field" },
                    calculationMethod = "Bulk Harvest Weight",
                    summaryInputs = summary,
                    estimatedYield = harvestEstimatedYield.value,
                    moisturePercentage = hwMoisture.value.toDoubleOrNull() ?: 15.5,
                    totalAcres = hwAcres.value.toDoubleOrNull() ?: 0.0,
                    notes = hwNotes.value
                )
                repository.insert(log)
                _currentTab.value = 2
            }
        }
    }

    fun deleteLog(entity: HistoryEntity) {
        viewModelScope.launch {
            repository.delete(entity)
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }


    // --- Tab 3: Advanced Agronomic Report (Locked until Rewarded Video watched) ---
    private val _premiumUnlocked = MutableStateFlow(false)
    val premiumUnlocked = _premiumUnlocked.asStateFlow()

    fun setPremiumUnlocked(unlocked: Boolean) {
        _premiumUnlocked.value = unlocked
    }


    // --- Utility math helper ---
    private fun round(value: Double, places: Int): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return try {
            BigDecimal(value).setScale(places, RoundingMode.HALF_UP).toDouble()
        } catch (e: Exception) {
            value
        }
    }

    data class RowWidthOption(val label: String, val widthInches: Double, val targetDistance: String)
    data class WeightOption(val label: String, val factor: Double, val description: String)
}

class CornYieldViewModelFactory(private val repository: HistoryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CornYieldViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CornYieldViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
