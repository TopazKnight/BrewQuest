package com.brewquest.app.data.local

import android.content.Context
import com.brewquest.app.data.model.Cafe
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class CafeAssetDataSource(private val context: Context) {

    private val gson = Gson()

    @Volatile
    private var cachedCafes: List<Cafe>? = null

    fun loadCafes(): List<Cafe> {
        cachedCafes?.let { return it }
        val json = context.assets.open(SEED_ASSET_PATH).bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val listType = object : TypeToken<List<Cafe>>() {}.type
        val parsed = gson.fromJson<List<Cafe>>(json, listType).orEmpty()
        cachedCafes = parsed
        return parsed
    }

    companion object {
        private const val SEED_ASSET_PATH = "cafes_seed.json"
    }
}
