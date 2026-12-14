package com.brewquest.app.data.model

import com.google.gson.annotations.SerializedName

data class PassportStamp(
    @SerializedName("cafeId")
    val cafeId: String,
    @SerializedName("cafeName")
    val cafeName: String,
    @SerializedName("unlockedAtMillis")
    val unlockedAtMillis: Long,
    @SerializedName("tastingNote")
    val tastingNote: String
)
