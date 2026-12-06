package `in`.satishyadav.ragaradio.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    fun createOkHttpClient(
        mirrorResolver: RadioMirrorResolver = RadioMirrorResolver()
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(RadioBrowserInterceptor(mirrorResolver))
            .addInterceptor(logging)
            .build()
    }

    fun createRadioBrowserApi(
        baseUrl: String = RadioMirrorResolver.FALLBACK_MIRROR,
        mirrorResolver: RadioMirrorResolver = RadioMirrorResolver(),
        okHttpClient: OkHttpClient = createOkHttpClient(mirrorResolver)
    ): RadioBrowserApi {
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(normalizedBase)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(RadioBrowserApi::class.java)
    }
}
