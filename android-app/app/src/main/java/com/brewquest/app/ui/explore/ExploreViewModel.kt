package com.brewquest.app.ui.explore

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.location.DistanceCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CafeListItem(
    val cafe: Cafe,
    val distanceMeters: Double?,
    val isStamped: Boolean = false
)

class ExploreViewModel(app: BrewQuestApp) : ViewModel() {

    private val repository = app.repository
    private val locationHelper = app.locationHelper

    private val _items = MutableLiveData<List<CafeListItem>>(emptyList())
    val items: LiveData<List<CafeListItem>> = _items

    private val _hasLocationPermission = MutableLiveData(locationHelper.hasForegroundLocationPermission())
    val hasLocationPermission: LiveData<Boolean> = _hasLocationPermission

    private var currentFilter: String = "All"
    private var lastLatLon: Pair<Double, Double>? = null
    private var publishJob: Job? = null

    init {
        refresh()
    }

    fun setFilter(filter: String) {
        currentFilter = filter
        publishFilteredList()
    }

    fun refresh() {
        val permitted = locationHelper.hasForegroundLocationPermission()
        _hasLocationPermission.value = permitted
        publishFilteredList()

        if (permitted) {
            viewModelScope.launch {
                val loc = locationHelper.getCurrentOrLastLocation()
                if (loc != null) {
                    lastLatLon = loc.latitude to loc.longitude
                    publishFilteredList()
                }
            }
        }
    }

    private fun publishFilteredList() {
        val filter = currentFilter
        val coords = lastLatLon
        publishJob?.cancel()
        publishJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val allCafes = repository.getAllCafes()
                val filtered = when (filter) {
                    "All" -> allCafes
                    "Budget" -> allCafes.filter { it.priceTier == 1 }
                    else -> allCafes.filter { cafe ->
                        cafe.vibeTags.any { it.equals(filter, ignoreCase = true) }
                    }
                }

                val stampedIds = repository.loadStamps().map { it.cafeId }.toSet()
                val mapped = filtered.map { cafe ->
                    val distance = coords?.let { (lat, lon) ->
                        DistanceCalculator.haversineMeters(lat, lon, cafe.latitude, cafe.longitude)
                    }
                    CafeListItem(
                        cafe = cafe,
                        distanceMeters = distance,
                        isStamped = cafe.id in stampedIds
                    )
                }

                if (coords != null) {
                    mapped.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
                } else {
                    mapped.sortedByDescending { it.cafe.wfcRating }
                }
            }
            _items.value = result
        }
    }
}
