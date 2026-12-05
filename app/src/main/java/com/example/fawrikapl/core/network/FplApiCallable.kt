// ==========================================
//               FplApi.kt
// ==========================================

package com.example.fawrikapl.core.network

import com.example.fawrikapl.core.model.BootstrapResponse
import com.example.fawrikapl.core.model.ElementSummaryResponse
import com.example.fawrikapl.core.model.EventLiveResponse
import com.example.fawrikapl.core.model.FixtureDto
import com.example.fawrikapl.core.model.LeagueStandingsResponse
import com.example.fawrikapl.core.model.ManagerEntryResponse
import com.example.fawrikapl.core.model.ManagerHistoryResponse
import com.example.fawrikapl.core.model.ManagerPicksBankResponse
import com.example.fawrikapl.core.model.ManagerPicksResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface FplApiCallable {
    @GET("api/bootstrap-static/")
    suspend fun getBootstrap(): BootstrapResponse

    @GET("api/element-summary/{playerId}/")
    suspend fun getPlayerSummary(@Path("playerId") playerId: Int): ElementSummaryResponse

    @GET("api/event/{eventId}/live/")
    suspend fun getEventLive(@Path("eventId") eventId: Int): EventLiveResponse

    @GET("api/fixtures/")
    suspend fun getFixtures(@Query("event") eventId: Int? = null): List<FixtureDto>

    @GET("api/entry/{managerId}/")
    suspend fun getManagerEntry(@Path("managerId") managerId: Int): ManagerEntryResponse

    @GET("api/entry/{managerId}/event/{eventId}/picks/")
    suspend fun getManagerPicks(
        @Path("managerId") managerId: Int,
        @Path("eventId") eventId: Int
    ): ManagerPicksResponse

    @GET("api/entry/{managerId}/history/")
    suspend fun getManagerHistory(@Path("managerId") managerId: Int): ManagerHistoryResponse

    @GET("api/entry/{managerId}/event/{eventId}/picks/")
    suspend fun getManagerPicksBank(
        @Path("managerId") managerId: Int,
        @Path("eventId") eventId: Int
    ): ManagerPicksBankResponse

    @GET("api/leagues-classic/{leagueId}/standings/")
    suspend fun getLeagueStandings(
        @Path("leagueId") leagueId: Int,
        @Query("page_standings") page: Int = 1,
        @Query("phase") phase: Int = 1
    ): LeagueStandingsResponse
}

