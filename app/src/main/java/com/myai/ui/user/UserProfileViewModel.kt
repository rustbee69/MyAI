package com.myai.ui.user

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.datastore.TokenDataStore
import com.myai.data.user.UserManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class UserProfileViewModel(
    private val userManager: UserManager
) : ViewModel() {
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * 获取用户信息并更新本地存储
     * 在打开侧边抽屉时调用
     */
    fun fetchUserProfile(context: Context) {
        // 检查令牌是否存在
        viewModelScope.launch {
            val token = TokenDataStore.getTokenFlow(context).firstOrNull()
            if (token.isNullOrEmpty()) {
                _error.value = "未登录状态"
                return@launch
            }

            _isLoading.value = true
            _error.value = null
            
            try {
                val result = userManager.fetchUserProfile(context)
                result.onSuccess { user ->
                    // 用户信息已在 UserManager 中保存
                    Log.d("UserProfileViewModel", "用户信息获取成功: ${user.name}")
                }.onFailure { exception ->
                    _error.value = exception.message ?: "获取用户信息失败"
                    Log.e("UserProfileViewModel", "获取用户信息失败", exception)
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "获取用户信息出现异常"
                Log.e("UserProfileViewModel", "获取用户信息异常", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
