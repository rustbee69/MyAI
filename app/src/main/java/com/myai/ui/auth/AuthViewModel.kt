package com.myai.ui.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.myai.data.api.NetworkClient
import com.myai.data.datastore.UserPreferences
import com.myai.data.user.IUserManager
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed class AuthUiState {
    object Initial : AuthUiState()
    object Loading : AuthUiState()
    object GoogleSignInLoading : AuthUiState()
    object BackendAuthLoading : AuthUiState() // 向后端发送Firebase ID令牌时的加载状态
    data class CodeSent(val email: String) : AuthUiState()
    data class Authenticated(val token: String, val user: User?) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class AuthViewModel(
    private val repository: AuthRepository,
    private val userManager: IUserManager
) : ViewModel() {
    
    private val TAG = "AuthViewModel"
    private val auth = FirebaseAuth.getInstance()
    
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Initial)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    
    private var currentEmail: String = ""
    
    fun requestVerificationCode(email: String) {
        currentEmail = email
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = repository.requestCode(email)
            
            result.fold(
                onSuccess = { response ->
                    if (response.success) {
                        _uiState.value = AuthUiState.CodeSent(email)
                    } else {
                        _uiState.value = AuthUiState.Error(response.message)
                    }
                },
                onFailure = { exception ->
                    _uiState.value = AuthUiState.Error(
                        exception.message ?: "Failed to send verification code. Please try again."
                    )
                }
            )
        }
    }
    
    fun resetState() {
        _uiState.value = AuthUiState.Initial
    }
    
    /**
     * Authenticates with Firebase using Google Sign In credentials
     */
    fun firebaseAuthWithGoogle(account: GoogleSignInAccount) {
        Log.d(TAG, "Starting Firebase authentication with Google account: ${account.email}")
        
        if (account.idToken == null) {
            Log.e(TAG, "ID Token is null, cannot authenticate with Firebase")
            _uiState.value = AuthUiState.Error("Unable to obtain Google identity token")
            return
        }
        
        _uiState.value = AuthUiState.GoogleSignInLoading
        
        viewModelScope.launch {
            try {
                Log.d(TAG, "Creating Firebase credential from Google ID token")
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                
                Log.d(TAG, "Attempting to sign in with Firebase using credential")
                val authResult = auth.signInWithCredential(credential).await()
                Log.d(TAG, "Firebase sign-in completed")
                
                // Get Firebase user
                val firebaseUser = authResult.user
                
                if (firebaseUser != null) {
                    Log.d(TAG, "Firebase user retrieved: ${firebaseUser.uid}")
                    // Get ID token to send to backend
                    Log.d(TAG, "Requesting fresh ID token from Firebase")
                    val idToken = firebaseUser.getIdToken(true).await().token
                    
                    if (idToken != null) {
                        Log.d(TAG, "Got Firebase ID token, sending to backend")
                        // 设置UI状态为后端认证加载中
                        _uiState.value = AuthUiState.BackendAuthLoading
                        // Call your backend to authenticate and get JWT token
                        sendTokenToBackend(idToken)
                    } else {
                        Log.e(TAG, "Firebase ID token is null")
                        _uiState.value = AuthUiState.Error("Unable to obtain Firebase identity token")
                    }
                } else {
                    Log.e(TAG, "Firebase user is null after authentication")
                    _uiState.value = AuthUiState.Error("Firebase authentication failed")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error during Firebase authentication: ${e.message}", e)
                _uiState.value = AuthUiState.Error(e.message ?: "Google login failed")
            }
        }
    }
    
    /**
     * Sends Firebase ID token to your backend to authenticate
     */
    private suspend fun sendTokenToBackend(idToken: String) {
        Log.d(TAG, "Sending token to backend for authentication")
        try {
            Log.d(TAG, "Calling repository.authenticateWithGoogle")
            val result = repository.authenticateWithGoogle(idToken)
            
            result.fold(
                onSuccess = { response ->
                    Log.d(TAG, "Backend authentication successful: ${response.success}")
                    if (response.success) {
                        Log.d(TAG, "JWT token received, updating UI state to Authenticated")
                        
                        // 获取用户数据并添加登录方式标记
                        val userWithLoginType = response.user?.copy(loginType = "google")
                        
                        // 保存令牌和带有登录方式的用户数据
                        viewModelScope.launch {
                            saveUserData(response.token, userWithLoginType)
                        }
                        
                        _uiState.value = AuthUiState.Authenticated(
                            token = response.token,
                            user = userWithLoginType
                        )
                    } else {
                        Log.e(TAG, "Backend returned success=false: ${response.message}")
                        _uiState.value = AuthUiState.Error(response.message)
                    }
                },
                onFailure = { exception ->
                    Log.e(TAG, "Backend authentication failed with exception: ${exception.message}")
                    _uiState.value = AuthUiState.Error(
                        exception.message ?: "无法连接到服务器进行认证"
                    )
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during backend authentication: ${e.message}", e)
            _uiState.value = AuthUiState.Error(e.message ?: "Backend authentication failed")
        }
    }
    
    /**
     * Saves user data to persistent storage
     */
    private suspend fun saveUserData(token: String, user: User?) {
        Log.d(TAG, "Saving user data to persistent storage")
        
        // 使用IUserManager保存认证数据（令牌和用户信息）
        userManager.saveAuthData(token, user)
        
        Log.d(TAG, "User data successfully saved")
    }
}
