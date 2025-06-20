package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.auth.VerificationCodeViewModel
import com.myai.ui.auth.VerificationCodeScreen
import com.myai.ui.auth.VerificationUiState
import com.myai.data.session.SessionManager
import org.koin.androidx.compose.koinViewModel

class VerificationCodeScreenDestination(val email: String) : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val verificationCodeViewModel: VerificationCodeViewModel = koinViewModel()
        val context = LocalContext.current
        
        // Set email in ViewModel when screen is launched
        LaunchedEffect(Unit) {
            if (email.isNotEmpty()) {
                verificationCodeViewModel.setEmail(email)
            }
        }
        
        // Observe ViewModel state
        val uiState by verificationCodeViewModel.uiState.collectAsState()
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var isLoading by remember { mutableStateOf(false) }
        
        // Handle UI state changes from ViewModel
        LaunchedEffect(uiState) {
            when (val state = uiState) {
                is VerificationUiState.Loading -> {
                    isLoading = true
                    errorMessage = null
                }
                is VerificationUiState.Authenticated -> {
                    isLoading = false
                    errorMessage = null
                    // 重置session过期状态
                    SessionManager.resetSessionExpiredState()
                    // Navigate to home screen
                    navigator.replaceAll(HomeScreenDestination())
                }
                is VerificationUiState.Error -> {
                    isLoading = false
                    errorMessage = state.message
                }
                else -> {
                    isLoading = false
                    errorMessage = null
                }
            }
        }
        
        // Render the pure UI component
        VerificationCodeScreen(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onBackClick = {
                navigator.pop()
            },
            onVerifyCode = { code ->
                verificationCodeViewModel.verifyCode(code, context)
            },
        )
    }
}
