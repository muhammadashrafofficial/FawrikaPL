package com.example.fawrikapl.core.network

import com.example.fawrikapl.core.model.BootstrapResponse
import com.example.fawrikapl.core.model.FixtureDto
import retrofit2.http.GET
import retrofit2.http.Query

interface FplApi {
    // 1. جلب كل بيانات اللعبة الأساسية
    @GET("api/bootstrap-static/")
    suspend fun getBootstrap(): BootstrapResponse

    // 2. جلب حالة مباريات الجولة
    @GET("api/fixtures/")
    suspend fun getFixtures(@Query("event") eventId: Int): List<FixtureDto>
}