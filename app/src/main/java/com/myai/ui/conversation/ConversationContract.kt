package com.myai.ui.conversation

import com.myai.data.model.Message

/**
 * UI事件类型 - 用于标识不同的UI事件，如权限请求
 */
enum class ConversationUiEvent {
    NONE,                // 无事件
    NEED_MIC_PERMISSION, // 需要麦克风权限
    RECORDING_ERROR      // 录音错误
}

/**
 * 表示对话界面的UI状态
 */
sealed interface ConversationUiState {
    object Loading : ConversationUiState
    
    data class Success(
        val messages: List<Message> = emptyList(),
        val messageInput: String = "",
        val isVoiceMode: Boolean = false,
        val isRecording: Boolean = false,
        val isLoading: Boolean = false,
        val isReceivingResponse: Boolean = false,
        val voiceAmplitude: Float = 0f,
        val thinkDeeplySelected: Boolean = false,
        val searchOnlineSelected: Boolean = false,
        val workingModeSelected: Boolean = false,
        val showAiCharacter: Boolean = true,
        val error: String? = null,
        val uiEvent: ConversationUiEvent = ConversationUiEvent.NONE, // 新增事件类型字段
        val conversationId: String? = null
    ) : ConversationUiState
    
    data class Error(val message: String) : ConversationUiState
}


