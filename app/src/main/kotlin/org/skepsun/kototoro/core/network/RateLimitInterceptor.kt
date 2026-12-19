// Shiori change (Kototoro devel fork): share Retry-After parsing with downloads using custom source clients.
package org.skepsun.kototoro.core.network

import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.internal.closeQuietly
import org.skepsun.kototoro.parsers.exception.TooManyRequestExceptions
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class RateLimitInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.code == 429) {
            val request = response.request
            response.closeQuietly()
            throw TooManyRequestExceptions(
                url = request.url.toString(),
                retryAfter = response.header(CommonHeaders.RETRY_AFTER)?.parseRetryAfterMillis() ?: 0L,
            )
        }
        return response
    }

}

internal fun String.parseRetryAfterMillis(): Long? =
    toLongOrNull()?.let { TimeUnit.SECONDS.toMillis(it) }
        ?: runCatching {
            Duration.between(
                Instant.now(),
                ZonedDateTime.parse(this, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant(),
            ).toMillis().coerceAtLeast(0L)
        }.getOrNull()
