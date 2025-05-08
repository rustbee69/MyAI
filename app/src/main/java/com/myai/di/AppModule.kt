package com.myai.di

import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module
import com.myai.ui.auth.AuthViewModel
import com.myai.data.repository.AuthRepository
import com.myai.ui.auth.VerificationCodeViewModel

val appModule = module {
    single { AuthRepository() }
    viewModel { AuthViewModel() }
    viewModel { VerificationCodeViewModel(get()) }
}
