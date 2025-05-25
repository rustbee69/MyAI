package com.myai.di

import com.myai.bluetooth.BluetoothViewModel
import com.myai.data.api.NetworkClient
import com.myai.data.repository.AuthRepository
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.DocumentRepository
import com.myai.data.repository.SpeechRepository
import com.myai.data.user.IUserManager
import com.myai.data.user.UserManagerImpl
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
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module


// 应用模块定义
val appModule = module {
    // API 相关
    single { NetworkClient.authApi }
    single { NetworkClient.documentApi }
    single { NetworkClient.conversationApi }
    single { NetworkClient.speechApi }
    
    // 仓库
    single { AuthRepository(get()) }
    single { DocumentRepository(get()) }
    single { ConversationRepository(get()) }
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
    viewModel { VoiceCallViewModel(get(), get()) } // 注入 ConversationRepository 和 UserProfileViewModel
    
    // 个人资料相关 ViewModel
    viewModel { EditProfileViewModel(get()) } // 注入 IUserManager
    viewModel { SettingsViewModel(get()) } // 注入 IUserManager
}
