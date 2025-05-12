package com.myai.di

import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import com.myai.data.api.NetworkClient
import com.myai.data.repository.AuthRepository
import com.myai.data.repository.DocumentRepository
import com.myai.data.user.UserManager
import com.myai.ui.auth.AuthViewModel
import com.myai.ui.auth.VerificationCodeViewModel
import com.myai.ui.knowledge.KnowledgeBaseViewModel
import com.myai.ui.knowledge.screens.AddFileViewModel
import com.myai.ui.knowledge.screens.AddImageViewModel
import com.myai.ui.knowledge.screens.AddLinkViewModel
import com.myai.ui.knowledge.screens.AddTextViewModel
import com.myai.ui.user.UserProfileViewModel

// 应用模块定义
val appModule = module {
    // API 相关
    single { NetworkClient.authApi }
    single { NetworkClient.documentApi }
    
    // 仓库
    single { AuthRepository(get()) }
    single { DocumentRepository(get()) }
    
    // 用户管理
    single { UserManager(get()) }
    
    // ViewModel
    viewModel { AuthViewModel(get()) } // 注入 AuthRepository
    viewModel { VerificationCodeViewModel(get(), get()) } // 注入 AuthRepository 和 UserManager
    viewModel { UserProfileViewModel(get()) } // 注入 UserManager
    
    // 知识库相关 ViewModel
    viewModel { KnowledgeBaseViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddTextViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddLinkViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddFileViewModel(get()) } // 注入 DocumentRepository
    viewModel { AddImageViewModel(get()) } // 注入 DocumentRepository
}
