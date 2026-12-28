package com.brewquest.app.data.repository

import com.brewquest.app.data.local.CafeAssetDataSource
import com.brewquest.app.data.local.PassportFileStore
import com.brewquest.app.data.local.TastePrefsManager
import com.brewquest.app.data.model.BaristaRequest
import com.brewquest.app.data.model.BaristaResponse
import com.brewquest.app.data.model.Cafe
import com.brewquest.app.data.model.CafeSummaryDto
import com.brewquest.app.data.model.PassportStamp
import com.brewquest.app.data.model.ReportRequest
import com.brewquest.app.data.model.TasteProfile
import com.brewquest.app.data.model.TasteProfileDto
import com.brewquest.app.data.remote.BaristaApiService
import com.brewquest.app.data.remote.OfflineBaristaRecommender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BaristaQueryResult(
    val response: BaristaResponse,
    val isOfflineFallback: Boolean
)

data class ReportOutcome(
    val sentToServer: Boolean
)

class BrewQuestRepository(
    private val cafeAssetDataSource: CafeAssetDataSource,
    private val tastePrefsManager: TastePrefsManager,
    private val passportFileStore: PassportFileStore,
    private val baristaApiService: BaristaApiService,
    private val offlineRecommender: OfflineBaristaRecommender = OfflineBaristaRecommender()
) {

    fun getAllCafes(): List<Cafe> = cafeAssetDataSource.loadCafes()

    fun getCafeById(cafeId: String): Cafe? = getAllCafes().firstOrNull { it.id == cafeId }

    fun hasCompletedQuiz(): Boolean = tastePrefsManager.hasCompletedQuiz()

    fun getTasteProfile(): TasteProfile = tastePrefsManager.getTasteProfile()

    fun saveTasteProfile(profile: TasteProfile) {
        tastePrefsManager.saveTasteProfile(profile)
    }

    fun getStreakDays(): Int = tastePrefsManager.getStreakDays()

    fun isDemoModeEnabled(): Boolean = tastePrefsManager.isDemoModeEnabled()

    fun setDemoModeEnabled(enabled: Boolean) {
        tastePrefsManager.setDemoModeEnabled(enabled)
    }

    fun loadStamps(): List<PassportStamp> = passportFileStore.loadStamps()

    fun unlockStamp(cafe: Cafe, tastingNote: String): List<PassportStamp> {
        val stamp = PassportStamp(
            cafeId = cafe.id,
            cafeName = cafe.name,
            unlockedAtMillis = System.currentTimeMillis(),
            tastingNote = tastingNote.trim()
        )
        tastePrefsManager.recordCheckInToday()
        return passportFileStore.saveStamp(stamp)
    }

    fun exportVisitLogTxt(): File = passportFileStore.exportVisitLogTxt()

    fun clearAllLocalData() {
        tastePrefsManager.clearAll()
        passportFileStore.clearAll()
    }

    suspend fun askBarista(prompt: String): BaristaQueryResult = withContext(Dispatchers.IO) {
        val cafes = getAllCafes()
        val profile = getTasteProfile()
        val request = BaristaRequest(
            prompt = prompt.trim(),
            tasteProfile = TasteProfileDto(
                preferredDrinks = profile.preferredDrinks,
                sweetnessLevel = profile.sweetnessLevel,
                maxBudgetIdr = profile.maxBudgetIdr,
                vibePreference = profile.vibePreference
            ),
            cafeCatalog = cafes.map {
                CafeSummaryDto(
                    id = it.id,
                    name = it.name,
                    city = it.city,
                    vibeTags = it.vibeTags,
                    priceTier = it.priceTier,
                    signaturePairing = it.signaturePairing
                )
            }
        )

        runCatching {
            val remote = baristaApiService.askBarista(request)
            BaristaQueryResult(response = remote, isOfflineFallback = false)
        }.getOrElse {
            android.util.Log.e("Barista", "Gagal panggil server: $it")
            val fallback = offlineRecommender.recommend(prompt, profile, cafes)
            BaristaQueryResult(response = fallback, isOfflineFallback = true)
        }
    }

    suspend fun reportAiMessage(messageId: String, reason: String): ReportOutcome =
        withContext(Dispatchers.IO) {
            val payload = ReportRequest(
                messageId = messageId,
                reason = reason,
                timestamp = System.currentTimeMillis()
            )
            val sent = runCatching {
                baristaApiService.reportAiSuggestion(payload)
                true
            }.getOrDefault(false)
            ReportOutcome(sentToServer = sent)
        }
}
