package com.brewquest.app.ui.quiz

import androidx.lifecycle.ViewModel
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.data.model.TasteProfile

class TasteQuizViewModel(app: BrewQuestApp) : ViewModel() {
    private val repository = app.repository

    fun loadExistingProfile(): TasteProfile = repository.getTasteProfile()

    fun saveProfile(
        preferredDrinks: List<String>,
        vibePreference: String,
        sweetnessLevel: Int,
        maxBudgetIdr: Int
    ) {
        repository.saveTasteProfile(
            TasteProfile(
                preferredDrinks = preferredDrinks,
                sweetnessLevel = sweetnessLevel,
                maxBudgetIdr = maxBudgetIdr,
                vibePreference = vibePreference
            )
        )
    }
}
