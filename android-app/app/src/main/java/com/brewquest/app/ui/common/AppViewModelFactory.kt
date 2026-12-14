package com.brewquest.app.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.brewquest.app.BrewQuestApp

class AppViewModelFactory(
    private val app: BrewQuestApp
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return modelClass.getConstructor(BrewQuestApp::class.java).newInstance(app)
    }
}
