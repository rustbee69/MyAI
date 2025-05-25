package com.myai.ui.voicecall

/**
 * 语音通话界面UI状态
 * 注意：错误状态通过Toast展示，不再使用单独的Error状态
 */
sealed class VoiceCallUiState {
    /**
     * 加载中状态
     */
    object Loading : VoiceCallUiState()

    /**
     * 主要状态 - 包含所有子状态
     * 当callState是VoiceCallState.Error时，通过Toast展示错误信息
     */
    data class Success(
        val callState: VoiceCallState,
        val error: String? = null
    ) : VoiceCallUiState()

    // 移除了Error状态，所有错误都通过Toast展示
}
