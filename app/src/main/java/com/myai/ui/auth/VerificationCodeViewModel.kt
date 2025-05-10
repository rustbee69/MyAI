package com.myai.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import com.myai.data.datastore.TokenDataStore
import com.myai.data.datastore.UserPreferences
import com.myai.data.api.NetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class VerificationUiState {
    object Initial : VerificationUiState()
    object Loading : VerificationUiState()
    data class Authenticated(val token: String, val user: User?) : VerificationUiState()
    data class Error(val message: String) : VerificationUiState()
}

class VerificationCodeViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<VerificationUiState>(VerificationUiState.Initial)
    val uiState: StateFlow<VerificationUiState> = _uiState.asStateFlow()

    var currentEmail: String = ""
        private set

    fun setEmail(email: String) {
        currentEmail = email
    }

    fun verifyCode(code: String, context: Context? = null) {
        if (currentEmail.isEmpty()) {
            _uiState.value = VerificationUiState.Error("Email is not set. Please go back and try again.")
            return
        }
        _uiState.value = VerificationUiState.Loading
        viewModelScope.launch {
            val result = repository.verifyLogin(currentEmail, code)
            
            result.fold(
                onSuccess = { response ->
                    if (response.success) {
                        // Save token and user data to persistent storage if context is provided
                        context?.let {
                            // Save token to DataStore
                            TokenDataStore.saveToken(it, response.token)
                            // Set token for API requests
                            NetworkClient.setToken(response.token)
                            
                            // Save user data in the coroutine scope
                            viewModelScope.launch {
                                persistUserData(it, response.user)
                            }
                        }
                        
                        _uiState.value = VerificationUiState.Authenticated(
                            token = response.token,
                            user = response.user
                        )
                    } else {
                        _uiState.value = VerificationUiState.Error(response.message)
                    }
                },
                onFailure = { exception ->
                    _uiState.value = VerificationUiState.Error(
                        exception.message ?: "Verification failed. Please try again."
                    )
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = VerificationUiState.Initial
    }
    
    /**
     * 保存用户数据到持久化存储
     * @param context 上下文
     * @param user 用户对象
     */
    private suspend fun persistUserData(context: Context, user: User?) {
        user?.let {
            // 保存用户名 - 解决兼容性问题并增加空检查
            val username = if (it.username != null && it.username.isNotEmpty()) {
                it.username
            } else if (it.name != null && it.name.isNotEmpty()) {
                it.name
            } else {
                "User"
            }
            UserPreferences.saveUsername(context, username)
            
            // 保存VIP状态
            UserPreferences.saveVipStatus(context, it.isVip ?: false)
            
            // 保存VIP过期时间
            it.vipExpiryDate?.let { expiryDate ->
                UserPreferences.saveVipExpiryDate(context, expiryDate)
            }
            
            // 日志记录用户信息保存成功
            android.util.Log.d("VerificationViewModel", "User data saved successfully: $username, VIP: ${it.isVip ?: false}")
        }
    }
}
