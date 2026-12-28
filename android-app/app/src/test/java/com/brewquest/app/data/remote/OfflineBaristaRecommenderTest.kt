package com.brewquest.app.data.remote

import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.TasteProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineBaristaRecommenderTest {

    private val recommender = OfflineBaristaRecommender()

    @Test
    fun emptyCatalogReturnsSafeFallbackWithNoMatchedIds() {
        val result = recommender.recommend(
            prompt = "Matcha spot",
            tasteProfile = TasteProfile(sweetnessLevel = 20),
            cafes = emptyList()
        )

        assertTrue(result.reply.isNotBlank())
        assertEquals("Unsweetened Iced Usucha Matcha", result.recommendedDrink)
        assertTrue(result.matchedCafeIds.isEmpty())
    }

    @Test
    fun ranksMatchingCityAndMatchaSpecialtyFirst() {
        val cafes = listOf(
            Cafe(
                id = "jkt-coffee",
                name = "Jakarta Espresso",
                city = "Jakarta Pusat",
                address = "Jl. Menteng",
                latitude = -6.18,
                longitude = 106.83,
                vibeTags = listOf("Coffee", "Quiet WFC"),
                priceTier = 2,
                wfcRating = 4.9,
                signaturePairing = "V60 Pour Over",
                matchaSpecialty = false,
                description = "Coffee roastery"
            ),
            Cafe(
                id = "bdg-matcha",
                name = "Bandung Matcha House",
                city = "Bandung",
                address = "Jl. Dago",
                latitude = -6.87,
                longitude = 107.61,
                vibeTags = listOf("Matcha", "Quiet WFC"),
                priceTier = 1,
                wfcRating = 4.5,
                signaturePairing = "Hot Usucha Matcha",
                matchaSpecialty = true,
                description = "Stone-ground matcha"
            )
        )

        val result = recommender.recommend(
            prompt = "Quiet matcha cafe in Bandung",
            tasteProfile = TasteProfile(preferredDrinks = listOf("Ceremonial Matcha")),
            cafes = cafes
        )

        assertEquals("bdg-matcha", result.matchedCafeIds.first())
        assertEquals("Hot Usucha Matcha", result.recommendedDrink)
        assertTrue(result.reply.contains("Bandung Matcha House"))
    }

    @Test
    fun explicitKopiPromptOverridesSavedMatchaTasteProfile() {
        val cafes = listOf(
            Cafe(
                id = "jkt-matcha",
                name = "Uji & Co. Senopati",
                city = "Jakarta Selatan",
                address = "Jl. Senopati",
                latitude = -6.23,
                longitude = 106.80,
                vibeTags = listOf("Matcha", "Aesthetic"),
                priceTier = 2,
                wfcRating = 4.9,
                signaturePairing = "Ceremonial Oat Matcha",
                matchaSpecialty = true,
                description = "Matcha bar"
            ),
            Cafe(
                id = "jkt-coffee",
                name = "Kopi Aksara Menteng",
                city = "Jakarta Pusat",
                address = "Jl. Cut Meutia",
                latitude = -6.18,
                longitude = 106.83,
                vibeTags = listOf("Coffee", "Heritage"),
                priceTier = 2,
                wfcRating = 4.5,
                signaturePairing = "Gayo Manual Brew V60",
                matchaSpecialty = false,
                description = "Specialty coffee roastery"
            )
        )

        val result = recommender.recommend(
            prompt = "Kopi",
            tasteProfile = TasteProfile(
                preferredDrinks = listOf("Ceremonial Matcha"),
                vibePreference = "Aesthetic"
            ),
            cafes = cafes
        )

        assertEquals("jkt-coffee", result.matchedCafeIds.first())
        assertEquals("Gayo Manual Brew V60", result.recommendedDrink)
    }
}
