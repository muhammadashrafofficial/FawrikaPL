package com.example.fawrikapl.core.network

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://fantasy.premierleague.com/"

    @Volatile
    private var okHttpClient: OkHttpClient? = null

    fun init(context: Context) {
        if (okHttpClient != null) return
        val cacheDir = File(context.applicationContext.cacheDir, "http_fpl_cache")
        okHttpClient = OkHttpClient.Builder()
            .cache(Cache(cacheDir, 15L * 1024L * 1024L))
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    val api: FplApi by lazy {
        val client = okHttpClient ?: OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client) // ربط OkHttpClient المزوّد بالكاش مع Retrofit
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FplApi::class.java)
    }
}