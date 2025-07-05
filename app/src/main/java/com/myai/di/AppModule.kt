package com.myai.di

import android.util.Log
import com.myai.bluetooth.BluetoothViewModel
import com.myai.data.api.NetworkClient
import com.myai.data.repository.AuthRepository
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.DocumentRepository
import com.myai.data.repository.SpeechRepository
import com.myai.data.user.IUserManager
import com.myai.data.user.UserManagerImpl
import com.myai.network.OkHttpSSEClient
import com.myai.tencent.realtime.RealtimeVoiceService
import com.myai.tencent.realtime.RealtimeAudioPlayer
import com.myai.tencent.realtime.TencentRealtimeTTSServiceImpl
import com.myai.ui.auth.AuthViewModel
import com.myai.ui.auth.VerificationCodeViewModel
import com.myai.ui.conversation.ConversationViewModel
import com.myai.ui.home.HomeScreenViewModel
import com.myai.ui.knowledge.KnowledgeBaseViewModel
import com.myai.ui.knowledge.screens.AddFileViewModel
import com.myai.ui.knowledge.screens.AddImageViewModel
import com.myai.ui.knowledge.screens.AddLinkViewModel
import com.myai.ui.knowledge.screens.AddTextViewModel
import com.myai.ui.user.UserProfileViewModel
import com.myai.ui.voicecall.VoiceCallViewModel
import com.myai.ui.profile.EditProfileViewModel
import com.myai.ui.profile.SettingsViewModel
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

// 应用模块定义
val appModule = module {
    
    // SSE专用OkHttp客户端
    single(named("sse")) {
        // 创建SSE专用的轻量级日志拦截器，避免缓冲问题
        val sseRequestLoggingInterceptor = Interceptor { chain ->
            val request = chain.request()
            val startTime = System.nanoTime()
            
            Log.d("OkHttp-SSE", "-> ${request.method} ${request.url}")
            request.headers.forEach { (name, value) ->
                Log.d("OkHttp-SSE", "$name: $value")
            }
            
            val response = chain.proceed(request)
            val tookMs = (System.nanoTime() - startTime) / 1e6
            
            Log.d("OkHttp-SSE", "<- ${response.code} ${response.message} (${tookMs.toInt()}ms)")
            response.headers.forEach { (name, value) ->
                Log.d("OkHttp-SSE", "$name: $value")
            }
            
            // 注意：不记录响应体，避免缓冲流式数据
            response
        }
        
        OkHttpClient.Builder()
            .addInterceptor(sseRequestLoggingInterceptor)
            .addInterceptor(NetworkClient.jwtInterceptor) // 复用JWT拦截器
            .connectTimeout(30, TimeUnit.SECONDS)   
            .readTimeout(0, TimeUnit.SECONDS)       // 禁用读取超时，允许无限期等待流式数据
            .writeTimeout(30, TimeUnit.SECONDS)     
            .retryOnConnectionFailure(true)
            .cache(null)                           // 禁用缓存，避免流式响应被缓存
            .protocols(listOf(Protocol.HTTP_1_1))  // 强制使用HTTP/1.1，避免HTTP/2的多路复用缓冲
            .build()
    }
    
    // OkHttpSSEClient
    single { OkHttpSSEClient(get(named("sse"))) }
    
    // API 相关 - 使用NetworkClient提供的API
    single { NetworkClient.authApi }
    single { NetworkClient.documentApi }
    single { NetworkClient.conversationApi }
    single { NetworkClient.speechApi }
    
    // 仓库
    single { AuthRepository(get()) }
    single { DocumentRepository(get()) }
    single { ConversationRepository(get(), get()) } // 注入 ConversationApi 和 OkHttpSSEClient
    single { SpeechRepository(get()) }
    
    // 用户管理
    single<IUserManager> { UserManagerImpl(get(), get()) }
    
    // ViewModel
    viewModel { AuthViewModel(get(), get()) } // 注入 AuthRepository 和 IUserManager
    viewModel { VerificationCodeViewModel(get(), get()) } // 注入 AuthRepository 和 UserManager
    viewModel { UserProfileViewModel(get()) } // 注入 UserManager
    
    // 知识库相关 ViewModel
    viewModel { KnowledgeBaseViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddTextViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddLinkViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddFileViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddImageViewModel(get()) } // 注入 DocumentRepository
    
    // 对话相关 ViewModel
    viewModel { (conversationId: String) -> ConversationViewModel(conversationId, get(), get()) }
    
    // 首页相关 ViewModel
    viewModel { BluetoothViewModel() }
    viewModel { HomeScreenViewModel(get(), get()) } // 注入 ConversationRepository 和 IUserManager
    
    // 语音通话相关 ViewModel
    viewModel { VoiceCallViewModel(get(), get(), get()) } // 注入 ConversationRepository、SpeechRepository 和 RealtimeVoiceService
    
    // 个人资料相关 ViewModel
    viewModel { EditProfileViewModel(get()) } // 注入 IUserManager
    viewModel { SettingsViewModel(get()) } // 注入 IUserManager
    
    // 腾讯实时TTS服务
    single { RealtimeAudioPlayer(androidContext()) }
    single<RealtimeVoiceService> { TencentRealtimeTTSServiceImpl(androidContext(), get()) }
}
