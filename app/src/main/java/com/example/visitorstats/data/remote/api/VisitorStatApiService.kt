package com.example.visitorstats.data.remote.api

import com.example.visitorstats.data.remote.dto.VisitorStatResponseDto
import retrofit2.http.GET

interface VisitorStatApiService {

    @GET("static-sbf/test.json")
    suspend fun getVisitorStats(): VisitorStatResponseDto

    companion object {
        const val BASE_URL = "https://storage.googleapis.com/"
    }
}
