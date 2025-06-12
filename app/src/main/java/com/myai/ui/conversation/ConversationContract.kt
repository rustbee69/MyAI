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
    data class Success(
        val messages: List<Message> = emptyList(),
        val messageInput: String = "",
        val isVoiceMode: Boolean = false,
        val isRecording: Boolean = false,
        val isLoading: Boolean = false,        // 消息加载中
        val isInitialLoading: Boolean = false, // 首次加载页面内容时的加载状态
        val isReceivingResponse: Boolean = false,
        val isProcessingVoice: Boolean = false, // 语音处理中（转文字+发送消息阶段）
        val voiceAmplitude: Float = 0f,
        val thinkDeeplySelected: Boolean = false,
        val searchOnlineSelected: Boolean = false,
        val workingModeSelected: Boolean = false,
        val error: String? = null,
        val uiEvent: ConversationUiEvent = ConversationUiEvent.NONE, // 新增事件类型字段
        val conversationId: String? = null,
        val interruptedMessageId: String? = null, // 标记被打断的消息 ID
        val currentGeneratingMessageId: String? = null, // 当前正在生成的消息ID
    ) : ConversationUiState
    
    data class Error(val message: String, val canRetry: Boolean = true) : ConversationUiState
}


