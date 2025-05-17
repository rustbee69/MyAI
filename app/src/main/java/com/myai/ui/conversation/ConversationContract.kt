package com.myai.ui.conversation

import com.myai.data.model.Message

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
        val conversationId: String? = null
    ) : ConversationUiState
    
    data class Error(val message: String) : ConversationUiState
}


