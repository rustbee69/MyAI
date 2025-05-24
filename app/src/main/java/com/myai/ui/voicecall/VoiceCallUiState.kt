package com.myai.ui.voicecall

/**
 * 语音通话界面UI状态
 */
sealed class VoiceCallUiState {
    /**
     * 加载中状态
     */
    object Loading : VoiceCallUiState()

    /**
     * 加载成功状态
     */
    data class Success(
        val callState: VoiceCallState,
        val error: String? = null
    ) : VoiceCallUiState()

    /**
     * 错误状态
     */
    data class Error(
        val message: String
    ) : VoiceCallUiState()
}
