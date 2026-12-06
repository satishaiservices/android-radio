package `in`.satishyadav.ragaradio.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * OkHttp interceptor that:
 * 1) Injects the mandatory descriptive User-Agent header.
 * 2) Retries failed requests (IOException or HTTP 5xx) across resolved Radio Browser mirrors.
 */
class RadioBrowserInterceptor(
    private val mirrorResolver: RadioMirrorResolver
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val mirrors = mirrorResolver.getOrderedMirrorsBlocking()
            .ifEmpty { listOf(RadioMirrorResolver.FALLBACK_MIRROR) }

        var lastException: IOException? = null

        for (index in mirrors.indices) {
            val mirrorUrl = mirrors[index]
            val targetBase = mirrorUrl.toHttpUrlOrNull()
            val targetUrl = if (targetBase != null) {
                originalRequest.url.newBuilder()
                    .scheme(targetBase.scheme)
                    .host(targetBase.host)
                    .port(targetBase.port)
                    .build()
            } else {
                originalRequest.url
            }

            val request = originalRequest.newBuilder()
                .url(targetUrl)
                .header("User-Agent", USER_AGENT)
                .build()

            val isLastAttempt = index == mirrors.lastIndex
            try {
                val response = chain.proceed(request)
                if (response.code in 500..599 && !isLastAttempt) {
                    response.close()
                    continue
                }
                if (response.code !in 500..599) {
                    mirrorResolver.markHealthy(mirrorUrl)
                }
                return response
            } catch (ioe: IOException) {
                lastException = ioe
                if (isLastAttempt) {
                    throw ioe
                }
            }
        }

        throw lastException ?: IOException("All Radio Browser mirrors failed")
    }

    companion object {
        const val USER_AGENT = "RagaRadio/1.0.0 (Android; +https://www.satishyadav.in)"
    }
}
