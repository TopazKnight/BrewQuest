package com.brewquest.app.data.remote

import com.brewquest.app.data.model.BaristaResponse
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.TasteProfile
import java.util.Locale

class OfflineBaristaRecommender {

    fun recommend(
        prompt: String,
        tasteProfile: TasteProfile,
        cafes: List<Cafe>
    ): BaristaResponse {
        val q = prompt.lowercase(Locale.US)
        val asksCoffee = q.contains("coffee") || q.contains("espresso") || q.contains("kopi") ||
            q.contains("pour-over") || q.contains("v60") || q.contains("americano")
        val asksMatcha = q.contains("matcha") || q.contains("hojicha") || q.contains("tea") || q.contains("teh")
        val prefersMatcha = asksMatcha ||
            (!asksCoffee && tasteProfile.preferredDrinks.any { it.contains("Matcha", ignoreCase = true) })

        val ranked = cafes.sortedByDescending { cafe ->
            var score = cafe.wfcRating * 2.0
            if (asksCoffee && !cafe.matchaSpecialty) score += 6.0
            if (asksCoffee && cafe.vibeTags.any { it.equals("Coffee", ignoreCase = true) }) score += 2.0
            if (prefersMatcha && cafe.matchaSpecialty) score += if (asksMatcha) 6.0 else 4.0
            if (q.contains("quiet") || q.contains("wfc") || q.contains("work")) {
                if (cafe.vibeTags.any { it.contains("WFC", ignoreCase = true) }) score += 4.0
            }
            if (q.contains("budget") || q.contains("cheap") || tasteProfile.maxBudgetIdr <= 40_000) {
                if (cafe.priceTier == 1) score += 3.5
            }
            if (q.contains("jakarta") && cafe.city.contains("Jakarta", ignoreCase = true)) score += 6.0
            if (q.contains("bandung") && cafe.city.contains("Bandung", ignoreCase = true)) score += 6.0
            if (q.contains("yogya") && cafe.city.contains("Yogyakarta", ignoreCase = true)) score += 6.0
            if (q.contains("bali") && cafe.city.contains("Bali", ignoreCase = true)) score += 6.0
            if (q.contains("surabaya") && cafe.city.contains("Surabaya", ignoreCase = true)) score += 6.0
            if (cafe.vibeTags.any { it.equals(tasteProfile.vibePreference, ignoreCase = true) }) score += 2.0
            score
        }

        val topMatches = ranked.take(2)
        val primary = topMatches.firstOrNull()
        val recommendedDrink = when {
            primary != null -> primary.signaturePairing
            tasteProfile.sweetnessLevel <= 25 -> "Unsweetened Iced Usucha Matcha"
            else -> "Oat Milk Matcha Latte"
        }

        val reply = if (primary != null) {
            "Offline guide pick: ${primary.name} in ${primary.city} (${primary.vibeTags.joinToString(", ")}). " +
                "Try the ${primary.signaturePairing} (WFC rating ${primary.wfcRating}/5)."
        } else {
            "Try an oat milk matcha or single-origin pour-over at your nearest quiet WFC spot."
        }

        return BaristaResponse(
            reply = reply,
            recommendedDrink = recommendedDrink,
            matchedCafeIds = topMatches.map { it.id }
        )
    }
}
