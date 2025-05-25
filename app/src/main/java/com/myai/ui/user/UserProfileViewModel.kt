package com.myai.ui.user

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.User
import com.myai.data.user.IUserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class UserProfileViewModel(
    private val userManager: IUserManager
) : ViewModel() {
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _logoutSuccess = MutableStateFlow(false)
    val logoutSuccess: StateFlow<Boolean> = _logoutSuccess.asStateFlow()
    
    // 用户数据流，可被其他ViewModel观察
    private val _userData = MutableStateFlow<User?>(null)
    val userData: StateFlow<User?> = _userData.asStateFlow()

    /**
     * 获取用户信息并更新本地存储
     * 在打开侧边抽屉时调用
     */
    fun fetchUserProfile() {
        // 检查令牌是否存在
        viewModelScope.launch {
            val token = userManager.getTokenFlow().firstOrNull()
            if (token.isNullOrEmpty()) {
                _error.value = "Not logged in"
                return@launch
            }

            _isLoading.value = true
            _error.value = null
            
            try {
                val result = userManager.fetchUserProfile()
                result.onSuccess { user ->
                    // 更新用户数据流
                    _userData.value = user
                    
                    // 持久化存储用户数据
                    userManager.persistUserData(user)
                    Log.d("UserProfileViewModel", "用户信息获取成功: ${user.name}, 头像: ${user.avatar}")
                }.onFailure { exception ->
                    _error.value = exception.message ?: "Failed to get user information"
                    Log.e("UserProfileViewModel", "获取用户信息失败", exception)
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Exception when getting user information"
                Log.e("UserProfileViewModel", "获取用户信息异常", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 退出登录
     * 调用退出登录接口并清除本地用户数据
     * @param context 上下文
     */
    fun logout(context: Context) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _logoutSuccess.value = false
            
            try {
                val result = userManager.logout()
                result.onSuccess { response ->
                    _logoutSuccess.value = true
                    Log.d("UserProfileViewModel", "登出成功: ${response.message}")
                }.onFailure { exception ->
                    // 即使登出API调用失败，也认为基本成功，因为本地数据已清除
                    _logoutSuccess.value = true
                    _error.value = "Logout API call failed, but local data has been cleared"
                    Log.e("UserProfileViewModel", "登出接口调用失败", exception)
                }
            } catch (e: Exception) {
                // 即使发生异常，也认为基本成功，因为本地数据已清除
                _logoutSuccess.value = true
                _error.value = e.message ?: "Exception during logout process, but local data has been cleared"
                Log.e("UserProfileViewModel", "登出过程发生异常", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
