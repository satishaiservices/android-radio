package `in`.satishyadav.ragaradio.data.remote

import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RadioBrowserApi {

    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("name") name: String? = null,
        @Query("tag") tag: String? = null,
        @Query("countrycode") countryCode: String? = null,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 60
    ): List<RadioStationDto>

    @GET("json/stations/topclick/{limit}")
    suspend fun getTopClickedStations(
        @Path("limit") limit: Int = 40
    ): List<RadioStationDto>

    @POST("json/url/{stationuuid}")
    suspend fun registerStationClick(
        @Path("stationuuid") stationUuid: String
    )
}
