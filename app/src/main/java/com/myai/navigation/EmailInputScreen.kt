package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.auth.AuthUiState
import com.myai.ui.auth.AuthViewModel
import com.myai.ui.auth.EmailInputScreen
import org.koin.androidx.compose.koinViewModel

class EmailInputScreenDestination : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val authViewModel: AuthViewModel = koinViewModel()
        
        // Reset state when screen is first launched
        LaunchedEffect(Unit) {
            authViewModel.resetState()
        }
        
        // Observe ViewModel state
        val uiState by authViewModel.uiState.collectAsState()
        var errorMessage by remember { mutableStateOf<String?>(null) }
        var isLoading by remember { mutableStateOf(false) }
        
        // Handle UI state changes from ViewModel
        LaunchedEffect(uiState) {
            when (val state = uiState) {
                is AuthUiState.Loading -> {
                    isLoading = true
                    errorMessage = null
                }
                is AuthUiState.CodeSent -> {
                    isLoading = false
                    errorMessage = null
                    // Navigate to verification code screen
                    navigator.push(VerificationCodeScreenDestination(state.email))
                    // Reset state to prevent navigation loop when returning
                    authViewModel.resetState()
                }
                is AuthUiState.Error -> {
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
        EmailInputScreen(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onBackClick = {
                navigator.pop()
            },
            onRequestCode = { email ->
                authViewModel.requestVerificationCode(email)
            },
        )
    }
}
