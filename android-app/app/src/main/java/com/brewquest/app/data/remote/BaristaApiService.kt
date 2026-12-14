package com.brewquest.app.data.remote

import com.brewquest.app.data.model.BaristaRequest
import com.brewquest.app.data.model.BaristaResponse
import com.brewquest.app.data.model.ReportRequest
import com.brewquest.app.data.model.ReportResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface BaristaApiService {
    @POST("api/barista")
    suspend fun askBarista(@Body request: BaristaRequest): BaristaResponse

    @POST("api/report")
    suspend fun reportAiSuggestion(@Body request: ReportRequest): ReportResponse
}
