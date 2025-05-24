package com.myai.ui.voicecall

/**
 * 语音通话界面的交互动作
 */
data class VoiceCallActions(
    val onStartRecording: () -> Unit = {},
    val onStopRecording: () -> Unit = {},
    val onMuteToggle: () -> Unit = {},
    val onEndCall: () -> Unit = {},
    val onInterrupt: () -> Unit = {}
)
