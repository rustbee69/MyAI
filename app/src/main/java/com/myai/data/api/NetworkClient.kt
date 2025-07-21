package com.myai.data.api

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import android.util.Log
import com.myai.MyAiApp
import com.myai.data.session.SessionManager
import com.myai.debug.SSEPerformanceAnalyzer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import okio.Buffer

object NetworkClient {
    const val BASE_URL = "https://myai-backend3.vercel.app/api/"
    
    // 网络日志配置
    private const val ENABLE_NETWORK_FILE_LOGGING = true
    private const val NETWORK_LOG_FILE_PATH = "network_debug.log"  // 使用相对路径，存储在应用内部目录
    
    // Cached token (should be set from app after loading from DataStore)
    @Volatile
    var jwtToken: String? = null

    fun setToken(token: String?) {
        jwtToken = token
    }
    
    /**
     * 写入网络日志到文件
     */
    fun writeToNetworkLog(message: String) {
        if (!ENABLE_NETWORK_FILE_LOGGING) return
        
        try {
            // 使用应用内部存储目录
            val context = MyAiApp.instance
            val logFile = File(context.filesDir, NETWORK_LOG_FILE_PATH)
            
            val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            val logEntry = "[$timestamp] $message\n"
            
            logFile.appendText(logEntry)
        } catch (e: Exception) {
            Log.e("NetworkClient", "写入网络日志文件失败", e)
        }
    }
    
    /**
     * 清理网络日志文件
     */
    private fun clearNetworkLog() {
        if (!ENABLE_NETWORK_FILE_LOGGING) return
        
        try {
            val context = MyAiApp.instance
            val logFile = File(context.filesDir, NETWORK_LOG_FILE_PATH)
            if (logFile.exists()) {
                logFile.delete()
            }
        } catch (e: Exception) {
            Log.e("NetworkClient", "清理网络日志文件失败", e)
        }
    }

    private val loggingInterceptor = HttpLoggingInterceptor { message ->
        // 原始HttpLoggingInterceptor输出到logcat
        Log.d("OkHttp", message)
        // 同时写入文件
        writeToNetworkLog("OkHttp: $message")
    }.apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // JWT Interceptor
    val jwtInterceptor = Interceptor { chain ->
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
        .addInterceptor(loggingInterceptor)     // 通用日志拦截器，放在最后
        .connectTimeout(30, TimeUnit.SECONDS)   // 连接超时缩短
        .readTimeout(30, TimeUnit.SECONDS)       // 禁用读取超时，允许无限期等待流式数据
        .writeTimeout(30, TimeUnit.SECONDS)     // 写入超时缩短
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
    
    /**
     * 初始化网络调试，清理历史日志
     */
    fun initNetworkDebugging() {
        clearNetworkLog()
        writeToNetworkLog("=== 网络调试开始 ===")
        writeToNetworkLog("时间: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
        writeToNetworkLog("文件日志: ${if (ENABLE_NETWORK_FILE_LOGGING) "启用($NETWORK_LOG_FILE_PATH)" else "禁用"}")
        writeToNetworkLog("================")
    }
}
