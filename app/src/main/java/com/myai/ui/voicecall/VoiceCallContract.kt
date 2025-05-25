package com.myai.ui.voicecall

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewParameterProvider

/**
 * 语音通话状态
 */
sealed class VoiceCallState {
    /**
     * 用户说话状态 - 聆听用户的输入
     */
    object UserSpeaking : VoiceCallState()
    
    /**
     * 静音状态 - 不接受用户输入
     */
    object Muted : VoiceCallState()
    
    /**
     * AI回答状态 - AI正在说话
     * @param text AI回答的文本
     * @param isUserMuted 用户是否主动静音（保存用户的意图）
     */
    data class AIAnswering(val text: String, val isUserMuted: Boolean = false) : VoiceCallState()
    
    /**
     * 加载状态 - 处理语音转文字或文字转语音过程中
     */
    object Loading : VoiceCallState()
    
    /**
     * 录音状态 - 正在录音中
     */
    object Recording : VoiceCallState()
    
    /**
     * 错误状态
     */
    data class Error(val message: String) : VoiceCallState()
}

/**
 * 点状态指示器的显示模式
 */
enum class IndicatorMode {
    DOTS,      // 三个点
    DOTS_WAVE, // 带波浪动画的三个点
    SQUARE     // 方块（用于打断AI回答）
}

/**
 * 预览参数提供者 - 为Preview提供各种UI状态
 */
class VoiceCallUiStateProvider : PreviewParameterProvider<VoiceCallUiState> {
    override val values: Sequence<VoiceCallUiState> = sequenceOf(
        VoiceCallUiState.Loading,
        VoiceCallUiState.Success(VoiceCallState.UserSpeaking),
        VoiceCallUiState.Success(VoiceCallState.AIAnswering("This is the AI's response, demonstrating how long text will be displayed on the interface. These texts will gradually appear during the call, simulating the process of AI speaking.")),
        VoiceCallUiState.Success(VoiceCallState.Loading),
        VoiceCallUiState.Success(VoiceCallState.Muted),
        VoiceCallUiState.Success(VoiceCallState.Error("Voice recognition failed, please check your network connection and try again."))
    )
}

/**
 * 提供空操作的VoiceCallActions用于预览
 */
@Composable
fun previewVoiceCallActions() = VoiceCallActions(
    onStartRecording = {},
    onStopRecording = {},
    onMuteToggle = {},
    onEndCall = {},
    onInterrupt = {}
)

