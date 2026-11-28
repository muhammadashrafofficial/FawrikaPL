// ==========================================
// File: RetrofitClient.kt
// ==========================================

package com.example.fawrikapl.core.network

import android.os.SystemClock
import android.util.Log
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://fantasy.premierleague.com/"

    @Volatile
    var httpLoggingEnabled: Boolean = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "FawrikaPL/1.0 (Android)")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(RetryInterceptor(maxRetries = 2))
            // بعد الـ retry عشان يسجّل كل محاولة لوحدها
            .addInterceptor(LoggingInterceptor { httpLoggingEnabled })
            .build()
    }

    val api: FplApiCallable by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FplApiCallable::class.java)
    }
}

/**
 * إعادة محاولة لطلبات GET بس (آمنة) مع backoff:
 * - 429 / 502 / 503 / 504 (وFPL بيرجّع 503 وقت تحديث اللعبة)
 * - أخطاء الاتصال المؤقتة (من غير UnknownHostException عشان مفيش نت أصلاً)
 * الإجمالي محكوم بـ callTimeout (30 ثانية) فمش هتعلّق.
 */
private class RetryInterceptor(private val maxRetries: Int) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val canRetry = request.method == "GET"
        var attempt = 0

        while (true) {
            val response = try {
                chain.proceed(request)
            } catch (e: IOException) {
                val retryable = canRetry && e !is UnknownHostException &&
                        attempt < maxRetries && !chain.call().isCanceled()
                if (!retryable) throw e
                pause(attempt++, retryAfter = null, chain = chain)
                continue
            }

            if (!canRetry || attempt >= maxRetries || response.code !in RETRYABLE_CODES) {
                return response
            }

            val retryAfter = response.header("Retry-After")
            response.close()
            pause(attempt++, retryAfter, chain)
        }
    }

    private fun pause(attempt: Int, retryAfter: String?, chain: Interceptor.Chain) {
        val backoffMs = BASE_DELAY_MS * (1L shl attempt) // 600ms, 1200ms, ...
        val serverMs = retryAfter?.trim()?.toLongOrNull()?.times(1000L)
        val delayMs = (serverMs ?: backoffMs).coerceIn(0L, MAX_DELAY_MS)
        try {
            Thread.sleep(delayMs)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Interrupted while waiting to retry")
        }
        if (chain.call().isCanceled()) throw IOException("Canceled")
    }

    private companion object {
        val RETRYABLE_CODES = setOf(429, 502, 503, 504)
        const val BASE_DELAY_MS = 600L
        const val MAX_DELAY_MS = 5_000L
    }
}

/** لوج خفيف (الطريقة + المسار + الكود + الزمن). من غير dependency إضافية ومن غير body. */
private class LoggingInterceptor(private val enabled: () -> Boolean) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!enabled()) return chain.proceed(request)

        val start = SystemClock.elapsedRealtime()
        return try {
            val response = chain.proceed(request)
            val took = SystemClock.elapsedRealtime() - start
            Log.d(TAG, "${request.method} ${request.url} -> ${response.code} (${took}ms)")
            response
        } catch (e: IOException) {
            val took = SystemClock.elapsedRealtime() - start
            Log.w(TAG, "${request.method} ${request.url} failed after ${took}ms: ${e.javaClass.simpleName}")
            throw e
        }
    }

    private companion object {
        const val TAG = "FplHttp"
    }
}
