package com.brewquest.app.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.BuildConfig
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.PassportStamp
import com.brewquest.app.location.DistanceCalculator
import com.brewquest.app.location.StampUnlockRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CafeDetailViewModel(app: BrewQuestApp) : ViewModel() {

    private val repository = app.repository
    private val locationHelper = app.locationHelper

    private val _distanceMeters = MutableLiveData<Double?>(null)
    val distanceMeters: LiveData<Double?> = _distanceMeters

    private val _stamp = MutableLiveData<PassportStamp?>(null)
    val stamp: LiveData<PassportStamp?> = _stamp

    fun loadCafeState(cafe: Cafe) {
        viewModelScope.launch {
            _stamp.value = withContext(Dispatchers.IO) {
                repository.loadStamps().firstOrNull { it.cafeId == cafe.id }
            }
        }
        refreshDistance(cafe)
    }

    fun refreshDistance(cafe: Cafe) {
        if (!locationHelper.hasForegroundLocationPermission()) {
            _distanceMeters.value = null
            return
        }
        viewModelScope.launch {
            val loc = locationHelper.getCurrentOrLastLocation()
            _distanceMeters.value = loc?.let {
                DistanceCalculator.haversineMeters(
                    it.latitude,
                    it.longitude,
                    cafe.latitude,
                    cafe.longitude
                )
            }
        }
    }

    fun evaluateCheckIn(): StampUnlockRule.Evaluation {
        return StampUnlockRule.evaluate(
            distanceMeters = _distanceMeters.value,
            isDebugBuild = BuildConfig.DEBUG,
            demoModeEnabled = repository.isDemoModeEnabled()
        )
    }

    fun unlockStamp(cafe: Cafe, note: String) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                repository.unlockStamp(cafe, note)
            }
            _stamp.value = updated.firstOrNull { it.cafeId == cafe.id }
        }
    }
}
