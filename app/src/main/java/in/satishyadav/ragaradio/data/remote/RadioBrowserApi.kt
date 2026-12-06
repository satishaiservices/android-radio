package `in`.satishyadav.ragaradio.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit service matching the official Radio Browser OpenAPI specification.
 */
interface RadioBrowserApi {

    @GET("json/stations/topclick/{count}")
    suspend fun getTopClickedStations(
        @Path("count") count: Int = 50,
        @Query("hidebroken") hideBroken: Boolean = true
    ): List<RadioStationDto>

    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("name") name: String? = null,
        @Query("countrycode") countryCode: String? = null,
        @Query("tag") tag: String? = null,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 60,
        @Query("offset") offset: Int? = null
    ): List<RadioStationDto>

    @GET("json/countries")
    suspend fun getCountries(
        @Query("order") order: String = "stationcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true
    ): List<CountryDto>

    @GET("json/tags")
    suspend fun getTags(
        @Query("order") order: String = "stationcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("limit") limit: Int = 50
    ): List<TagDto>

    @GET("json/url/{stationuuid}")
    suspend fun registerStationClick(
        @Path("stationuuid") stationUuid: String
    ): Response<Unit>
}
