package com.myai.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.user.IUserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 设置页面的UI状态
 */
data class SettingsUiState(
    val username: String = "",
    val isVip: Boolean = false,
    val avatarUrl: String? = null,
    val email: String? = null,
    val isLoading: Boolean = false,
    val enableKnowledgeBase: Boolean = false,
    val enableHistoricalConversations: Boolean = false,
    val currentLanguage: String = "English",
    val currentVoice: String = "amiable"
)

/**
 * 设置页面的ViewModel
 */
class SettingsViewModel(
    private val userManager: IUserManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()
    
    init {
        viewModelScope.launch {
            userManager.getUserFlow().collect { user ->
                if (user != null) {
                    _uiState.update { state -> 
                        state.copy(
                            username = user.name ?: state.username,
                            isVip = user.isVip,
                            avatarUrl = user.avatar ?: state.avatarUrl,
                            email = user.email ?: state.email
                        )
                    }
                }
            }
        }
    }
    
    /**
     * 更新知识库开关状态
     */
    fun updateKnowledgeBaseEnabled(enabled: Boolean) {
        _uiState.update { state -> state.copy(enableKnowledgeBase = enabled) }
    }
    
    /**
     * 更新历史对话作为知识库开关状态
     */
    fun updateHistoricalConversationsEnabled(enabled: Boolean) {
        _uiState.update { state -> state.copy(enableHistoricalConversations = enabled) }
    }
    
    /**
     * 更新语言设置
     */
    fun updateLanguage(language: String) {
        _uiState.update { state -> state.copy(currentLanguage = language) }
    }
    
    /**
     * 更新语音设置
     */
    fun updateVoice(voice: String) {
        _uiState.update { state -> state.copy(currentVoice = voice) }
    }
    
    /**
     * 登出
     */
    fun logout() {
        viewModelScope.launch {
            _uiState.update { state -> state.copy(isLoading = true) }
            
            try {
                val result = userManager.logout()
                result.onSuccess { 
                    // 登出成功，状态更新由HomeScreenViewModel处理
                }
                result.onFailure { 
                    // 登出失败，可以添加错误处理
                }
            } finally {
                _uiState.update { state -> state.copy(isLoading = false) }
            }
        }
    }
}
