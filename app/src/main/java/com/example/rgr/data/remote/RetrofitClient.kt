package com.example.rgr.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    @Volatile
    private var cachedUrl: String? = null

    @Volatile
    private var cachedApi: TelemetryApi? = null

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .build()
    }

    fun getApi(baseUrl: String): TelemetryApi {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val current = cachedApi
        if (current != null && cachedUrl == normalized) {
            return current
        }
        return synchronized(this) {
            val again = cachedApi
            if (again != null && cachedUrl == normalized) {
                again
            } else {
                val api = Retrofit.Builder()
                    .baseUrl(normalized)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(TelemetryApi::class.java)
                cachedUrl = normalized
                cachedApi = api
                api
            }
        }
    }
}
