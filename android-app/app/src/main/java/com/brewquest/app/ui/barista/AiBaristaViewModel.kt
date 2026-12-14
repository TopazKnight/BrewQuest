package com.brewquest.app.ui.barista

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brewquest.app.BrewQuestApp
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.ChatMessage
import kotlinx.coroutines.launch

class AiBaristaViewModel(app: BrewQuestApp) : ViewModel() {

    private val repository = app.repository

    private val _messages = MutableLiveData<List<ChatMessage>>(
        listOf(
            ChatMessage(
                isUser = false,
                text = "Hi! Ask me for a matcha or coffee spot, WFC recommendation, or drink pairing."
            )
        )
    )
    val messages: LiveData<List<ChatMessage>> = _messages

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _reportFeedback = MutableLiveData<Boolean?>(null)
    val reportFeedback: LiveData<Boolean?> = _reportFeedback

    fun findCafeById(cafeId: String): Cafe? = repository.getCafeById(cafeId)

    fun sendPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isLoading.value == true) return

        val userMsg = ChatMessage(isUser = true, text = prompt)
        _messages.value = _messages.value.orEmpty() + userMsg
        _isLoading.value = true

        viewModelScope.launch {
            val result = repository.askBarista(prompt)
            val aiMsg = ChatMessage(
                isUser = false,
                text = result.response.reply,
                recommendedDrink = result.response.recommendedDrink,
                matchedCafeIds = result.response.matchedCafeIds,
                isOfflineFallback = result.isOfflineFallback
            )
            _messages.value = _messages.value.orEmpty() + aiMsg
            _isLoading.value = false
        }
    }

    fun reportMessage(message: ChatMessage, reason: String) {
        viewModelScope.launch {
            val outcome = repository.reportAiMessage(message.id, reason)
            _messages.value = _messages.value.orEmpty().map { current ->
                if (current.id == message.id) current.copy(isReported = true) else current
            }
            _reportFeedback.value = outcome.sentToServer
        }
    }

    fun clearReportFeedback() {
        _reportFeedback.value = null
    }
}
