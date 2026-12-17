// ==========================================
//               FplApi.kt
// ==========================================

package com.fawrika.app.core.network

import com.fawrika.app.core.model.BootstrapResponse
import com.fawrika.app.core.model.CupMatchesPageResponse
import com.fawrika.app.core.model.ElementSummaryResponse
import com.fawrika.app.core.model.EventLiveResponse
import com.fawrika.app.core.model.FixtureDto
import com.fawrika.app.core.model.LeagueStandingsResponse
import com.fawrika.app.core.model.ManagerEntryResponse
import com.fawrika.app.core.model.ManagerHistoryResponse
import com.fawrika.app.core.model.ManagerPicksResponse
import com.fawrika.app.core.model.ManagerTransferRawDto
import com.fawrika.app.core.model.SetPieceNotesResponse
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

    @GET("api/entry/{managerId}/transfers/")
    suspend fun getManagerTransfers(@Path("managerId") managerId: Int): List<ManagerTransferRawDto>

    @GET("api/leagues-classic/{leagueId}/standings/")
    suspend fun getLeagueStandings(
        @Path("leagueId") leagueId: Int,
        @Query("page_standings") page: Int = 1,
        @Query("phase") phase: Int = 1
    ): LeagueStandingsResponse

    @GET("api/leagues-h2h-matches/league/{cupLeagueId}/")
    suspend fun getCupMatches(
        @Path("cupLeagueId") cupLeagueId: Int,
        @Query("page") page: Int = 1,
        @Query("event") event: Int? = null
    ): CupMatchesPageResponse

    @GET("api/team/set-piece-notes/")
    suspend fun getSetPieceNotes(): SetPieceNotesResponse
}

