package com.brewquest.app.data.model

import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val recommendedDrink: String? = null,
    val matchedCafeIds: List<String> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val isOfflineFallback: Boolean = false,
    val isReported: Boolean = false
)
