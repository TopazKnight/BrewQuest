package com.brewquest.app.ui.passport

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.PassportStamp
import com.brewquest.app.data.model.TasteProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StampGridItem(
    val cafe: Cafe,
    val stamp: PassportStamp?
) {
    val isUnlocked: Boolean get() = stamp != null
}

data class PassportSummary(
    val unlockedCount: Int,
    val totalCount: Int,
    val streakDays: Int,
    val tasteProfile: TasteProfile,
    val demoModeEnabled: Boolean
)

class PassportViewModel(app: BrewQuestApp) : ViewModel() {

    private val repository = app.repository

    private val _stamps = MutableLiveData<List<StampGridItem>>(emptyList())
    val stamps: LiveData<List<StampGridItem>> = _stamps

    private val _summary = MutableLiveData<PassportSummary>()
    val summary: LiveData<PassportSummary> = _summary

    private var refreshJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val (gridItems, summary) = withContext(Dispatchers.IO) {
                val cafes = repository.getAllCafes()
                val unlockedMap = repository.loadStamps().associateBy { it.cafeId }
                val items = cafes.map { cafe ->
                    StampGridItem(cafe = cafe, stamp = unlockedMap[cafe.id])
                }
                val passportSummary = PassportSummary(
                    unlockedCount = unlockedMap.size,
                    totalCount = cafes.size,
                    streakDays = repository.getStreakDays(),
                    tasteProfile = repository.getTasteProfile(),
                    demoModeEnabled = repository.isDemoModeEnabled()
                )
                items to passportSummary
            }
            _stamps.value = gridItems
            _summary.value = summary
        }
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        repository.setDemoModeEnabled(enabled)
        refresh()
    }

    suspend fun exportVisitLogTxt(): File = withContext(Dispatchers.IO) {
        repository.exportVisitLogTxt()
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.clearAllLocalData()
            }
            refresh()
        }
    }
}
