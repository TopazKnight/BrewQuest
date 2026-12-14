package com.brewquest.app.data.model

import com.google.gson.annotations.SerializedName

data class CafeSummaryDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("city")
    val city: String,
    @SerializedName("vibeTags")
    val vibeTags: List<String>,
    @SerializedName("priceTier")
    val priceTier: Int,
    @SerializedName("signaturePairing")
    val signaturePairing: String
)

data class TasteProfileDto(
    @SerializedName("preferredDrinks")
    val preferredDrinks: List<String>,
    @SerializedName("sweetnessLevel")
    val sweetnessLevel: Int,
    @SerializedName("maxBudgetIdr")
    val maxBudgetIdr: Int,
    @SerializedName("vibePreference")
    val vibePreference: String
)

data class BaristaRequest(
    @SerializedName("prompt")
    val prompt: String,
    @SerializedName("tasteProfile")
    val tasteProfile: TasteProfileDto,
    @SerializedName("cafeCatalog")
    val cafeCatalog: List<CafeSummaryDto>
)

data class BaristaResponse(
    @SerializedName("reply")
    val reply: String,
    @SerializedName("recommendedDrink")
    val recommendedDrink: String,
    @SerializedName("matchedCafeIds")
    val matchedCafeIds: List<String>
)

data class ReportRequest(
    @SerializedName("messageId")
    val messageId: String,
    @SerializedName("reason")
    val reason: String,
    @SerializedName("timestamp")
    val timestamp: Long
)

data class ReportResponse(
    @SerializedName("status")
    val status: String,
    @SerializedName("reportId")
    val reportId: String? = null
)
