package com.brewquest.app

import android.app.Application
import com.brewquest.app.data.local.CafeAssetDataSource
import com.brewquest.app.data.local.PassportFileStore
import com.brewquest.app.data.local.TastePrefsManager
import com.brewquest.app.data.remote.RetrofitClient
import com.brewquest.app.data.repository.BrewQuestRepository
import com.brewquest.app.location.LocationHelper

class BrewQuestApp : Application() {

    lateinit var repository: BrewQuestRepository
        private set

    lateinit var locationHelper: LocationHelper
        private set

    override fun onCreate() {
        super.onCreate()
        repository = BrewQuestRepository(
            cafeAssetDataSource = CafeAssetDataSource(this),
            tastePrefsManager = TastePrefsManager(this),
            passportFileStore = PassportFileStore(this),
            baristaApiService = RetrofitClient.baristaApiService
        )
        locationHelper = LocationHelper(this)
    }
}
