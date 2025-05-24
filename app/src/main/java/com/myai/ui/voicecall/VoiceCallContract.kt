package com.myai.ui.voicecall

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
     */
    data class AIAnswering(val text: String) : VoiceCallState()
    
    /**
     * 加载状态 - 处理语音转文字或文字转语音过程中
     */
    object Loading : VoiceCallState()
    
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
