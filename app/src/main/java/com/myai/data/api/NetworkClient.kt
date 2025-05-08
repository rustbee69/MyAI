package com.myai.data.api

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import android.util.Log
import com.myai.data.session.SessionManager

object NetworkClient {
    private const val BASE_URL = "https://m1.apifoxmock.com/m1/6353629-6049274-default/api/"
    
    // Cached token (should be set from app after loading from DataStore)
    @Volatile
    var jwtToken: String? = null

    fun setToken(token: String?) {
        jwtToken = token
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // JWT Interceptor
    private val jwtInterceptor = Interceptor { chain ->
        val requestBuilder = chain.request().newBuilder()
        jwtToken?.let { token ->
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }
        val response = chain.proceed(requestBuilder.build())
        // Global 401 error handling
        if (response.code == 401) {
            Log.w("NetworkClient", "Received 401 Unauthorized. Token may be expired.")
            SessionManager.notifySessionExpired()
        }
        response
    }

    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(jwtInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = GsonBuilder()
        .setLenient()
        .create()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    val authApi: AuthApi by lazy {
        retrofit.create(AuthApi::class.java)
    }
}

