package com.myai.navigation

import android.app.Activity
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.google.android.gms.common.api.ApiException
import com.myai.ui.auth.AuthUiState
import com.myai.ui.auth.AuthViewModel
import com.myai.ui.auth.GoogleAuthHelper
import com.myai.ui.auth.LoginScreen
import com.myai.utils.Constants
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.navigation.WebViewDestination
import org.koin.androidx.compose.koinViewModel

class LoginScreenDestination : Screen {
    private val TAG = "LoginScreenDestination"
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val authViewModel: AuthViewModel = koinViewModel()
        val uiState by authViewModel.uiState.collectAsState()
        
        // Initialize Google Sign-In helper
        val googleAuthHelper = remember { GoogleAuthHelper(context) }.apply {
            initGoogleSignIn()
        }
        
        // Create activity result launcher for Google Sign-In
        val googleSignInLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            Log.d(TAG, "Google Sign-In result received: resultCode=${result.resultCode}")
            if (result.resultCode == Activity.RESULT_OK) {
                try {
                    Log.d(TAG, "Attempting to get Google Sign-In result")
                    val task = googleAuthHelper.handleSignInResult(result.data)
                    val account = task.getResult(ApiException::class.java)
                    Log.d(TAG, "Successfully got Google account: ${account.email}, ID: ${account.id}")
                    // Verify we have the ID token
                    if (account.idToken != null) {
                        Log.d(TAG, "ID token available, authenticating with Firebase")
                        // Handle successful sign-in
                        authViewModel.firebaseAuthWithGoogle(account)
                    } else {
                        Log.e(TAG, "ID token is null from Google Sign-In")
                        Toast.makeText(context, "无法获取Google身份令牌，请重试", Toast.LENGTH_LONG).show()
                    }
                } catch (e: ApiException) {
                    // Handle sign-in failure
                    Log.e(TAG, "Google sign-in failed with ApiException: ${e.message}", e)
                    Toast.makeText(context, "Google登录失败: ${e.message}", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    // Catch any other exceptions
                    Log.e(TAG, "Unexpected error during Google sign-in: ${e.message}", e)
                    Toast.makeText(context, "登录过程中发生错误: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
                Log.d(TAG, "Google Sign-In was cancelled or failed with resultCode: ${result.resultCode}")
            }
        }
        
        // Handle UI state changes
        when (val state = uiState) {
            is AuthUiState.Authenticated -> {
                Log.d(TAG, "UI State: Authenticated - Navigating to Home")
                LaunchedEffect(state) {
                    navigator.replaceAll(HomeScreenDestination())
                }
            }
            is AuthUiState.Error -> {
                Log.e(TAG, "UI State: Error - ${state.message}")
                LaunchedEffect(state) {
                    Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
                    authViewModel.resetState()
                }
            }
            is AuthUiState.GoogleSignInLoading -> {
                Log.d(TAG, "UI State: GoogleSignInLoading - Showing loading indicator")
                // Show loading indicator in the UI
            }
            is AuthUiState.BackendAuthLoading -> {
                Log.d(TAG, "UI State: BackendAuthLoading - Showing loading for backend authentication")
                // Show loading indicator for backend authentication
            }
            is AuthUiState.Initial -> {
                Log.d(TAG, "UI State: Initial")
            }
            is AuthUiState.Loading -> {
                Log.d(TAG, "UI State: Loading")
            }
            is AuthUiState.CodeSent -> {
                Log.d(TAG, "UI State: CodeSent")
            }
        }
        
        // 确定当前是否处于加载状态
        val isLoading = uiState is AuthUiState.GoogleSignInLoading || uiState is AuthUiState.BackendAuthLoading || uiState is AuthUiState.Loading
        
        LoginScreen(
            onGoogleSignInClick = {
                Log.d(TAG, "Google Sign-In button clicked, launching sign-in flow")
                googleAuthHelper.signIn(googleSignInLauncher)
            },
            onEmailSignInClick = {
                navigator.push(EmailInputScreenDestination())
            },
            onUserAgreementClick = {
                // 打开用户协议
                navigator.push(WebViewDestination.userAgreement())
            },
            onPrivacyPolicyClick = {
                // 打开隐私政策
                navigator.push(WebViewDestination.privacyPolicy())
            },
            isLoading = isLoading
        )
    }
}
