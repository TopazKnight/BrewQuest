package com.brewquest.app.data.model

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.parcelize.Parcelize

@Parcelize
data class Cafe(
    @SerializedName("id")
    val id: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("city")
    val city: String,
    @SerializedName("address")
    val address: String,
    @SerializedName("latitude")
    val latitude: Double,
    @SerializedName("longitude")
    val longitude: Double,
    @SerializedName("vibeTags")
    val vibeTags: List<String>,
    @SerializedName("priceTier")
    val priceTier: Int,
    @SerializedName("wfcRating")
    val wfcRating: Double,
    @SerializedName("signaturePairing")
    val signaturePairing: String,
    @SerializedName("matchaSpecialty")
    val matchaSpecialty: Boolean,
    @SerializedName("description")
    val description: String
) : Parcelable
