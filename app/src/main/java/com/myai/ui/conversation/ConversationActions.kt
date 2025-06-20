package com.myai.ui.conversation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * 封装对话界面的所有用户交互动作
 */
data class ConversationActions(
    val onBack: () -> Unit = {},
    val onMessageInputChanged: (String) -> Unit = {},
    val onSendMessage: (String) -> Unit = {},
    val onToggleVoiceMode: (Boolean) -> Unit = {},
    val onStartRecording: () -> Unit = {},  // 添加开始录音回调
    val onStopRecording: () -> Unit = {},
    val onCancelRecording: () -> Unit = {}, // 添加上划取消录音回调
    val onMicPermissionGranted: () -> Unit = {},  // 添加麦克风权限授予回调
    val onEventHandled: () -> Unit = {},  // 添加事件处理完成回调
    val onToggleThinkDeeply: (Boolean) -> Unit = {},
    val onToggleSearchOnline: (Boolean) -> Unit = {},
    val onToggleWorkingMode: (Boolean) -> Unit = {},
    val onNewConversation: () -> Unit = {},
    val onVoiceCall: () -> Unit = {},
    val onConversationClick: (String) -> Unit = {},  // 添加会话点击回调
    val onRetry: () -> Unit = {}, // 添加重试操作回调
    val onInterrupt: () -> Unit = {},
    val onLoadMoreMessages: () -> Unit = {}, // 添加加载更多历史消息回调
)

/**
 * 创建并记住ConversationActions实例
 */
@Composable
fun rememberConversationActions(coordinator: ConversationCoordinator): ConversationActions {
    return remember(coordinator) {
        ConversationActions(
            onBack = coordinator::onBack,
            onMessageInputChanged = coordinator::onMessageInputChanged,
            onSendMessage = coordinator::onSendMessage,
            onToggleVoiceMode = coordinator::onToggleVoiceMode,
            onStartRecording = coordinator::onStartRecording,
            onStopRecording = coordinator::onStopRecording,
            onCancelRecording = coordinator::onCancelRecording,
            onMicPermissionGranted = coordinator::onMicPermissionGranted,
            onEventHandled = coordinator::onEventHandled,
            onToggleThinkDeeply = coordinator::onToggleThinkDeeply,
            onToggleSearchOnline = coordinator::onToggleSearchOnline,
            onToggleWorkingMode = coordinator::onToggleWorkingMode,
            onNewConversation = coordinator::onNewConversation,
            onVoiceCall = coordinator::onVoiceCall,
            onConversationClick = coordinator::onConversationClick,
            onRetry = coordinator::onRetry,
            onInterrupt = coordinator::onInterrupt,
            onLoadMoreMessages = coordinator::onLoadMoreMessages
        )
    }
}