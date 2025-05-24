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
    private const val BASE_URL = "https://myai-backend3.vercel.app/api/"
    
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
            val url = chain.request().url.toString()
            // 不对登录相关的 API 调用触发会话过期
            if (!url.contains("/auth/firebase-login") && !url.contains("/auth/google")) {
                Log.w("NetworkClient", "Received 401 Unauthorized. Token may be expired.")
                SessionManager.notifySessionExpired()
            } else {
                Log.d("NetworkClient", "Ignoring 401 for authentication endpoint: $url")
            }
        }
        response
    }
    
    private val headerInterceptor = Interceptor { chain ->
        val request = chain.request()
        val url = request.url
        val host = url.host
        
        val requestBuilder = request.newBuilder()
        requestBuilder.addHeader("Host", host)
        chain.proceed(requestBuilder.build())
    }
    
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(headerInterceptor)
        .addInterceptor(jwtInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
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
    
    val documentApi: DocumentApi by lazy {
        retrofit.create(DocumentApi::class.java)
    }
    
    val conversationApi: ConversationApi by lazy {
        retrofit.create(ConversationApi::class.java)
    }
    
    val speechApi: SpeechApi by lazy {
        retrofit.create(SpeechApi::class.java)
    }
    
    /**
     * 获取OkHttpClient用于直接的网络请求
     * 主要用于GCS上传等非Retrofit场景
     */
    fun getHttpClient(): OkHttpClient {
        return httpClient
    }
}
