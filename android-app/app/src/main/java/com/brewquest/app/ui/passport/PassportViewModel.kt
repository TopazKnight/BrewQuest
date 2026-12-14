package com.brewquest.app.ui.passport

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.PassportStamp
import com.brewquest.app.data.model.TasteProfile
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

    init {
        refresh()
    }

    fun refresh() {
        val cafes = repository.getAllCafes()
        val unlockedMap = repository.loadStamps().associateBy { it.cafeId }
        val gridItems = cafes.map { cafe ->
            StampGridItem(cafe = cafe, stamp = unlockedMap[cafe.id])
        }
        _stamps.value = gridItems
        _summary.value = PassportSummary(
            unlockedCount = unlockedMap.size,
            totalCount = cafes.size,
            streakDays = repository.getStreakDays(),
            tasteProfile = repository.getTasteProfile(),
            demoModeEnabled = repository.isDemoModeEnabled()
        )
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        repository.setDemoModeEnabled(enabled)
        refresh()
    }

    fun exportVisitLogTxt(): File = repository.exportVisitLogTxt()

    fun clearAllLocalData() {
        repository.clearAllLocalData()
        refresh()
    }
}
