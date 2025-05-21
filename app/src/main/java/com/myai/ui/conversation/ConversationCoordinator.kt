package com.myai.ui.conversation

import android.R.id.message
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * 会话界面的协调器，负责协调UI状态和业务逻辑
 */
class ConversationCoordinator(
    private val context: Context,
    private val viewModel: ConversationViewModel,
    private val navigator: Navigator?,
    private val scope: CoroutineScope
) {
    // 暴露给UI的状态流
    val uiStateFlow = viewModel.uiStateFlow
    
    init {
        // 监听错误状态并显示Toast
        scope.launch {
            uiStateFlow.collectLatest { state ->
                if (state is ConversationUiState.Success && state.error != null) {
                    showToast(state.error)
                } else if (state is ConversationUiState.Error) {
                    showToast(state.message)
                }
            }
        }
    }
    
    // 显示Toast消息
    private fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    
    // 处理UI事件的方法
    fun onBack() {
        navigator?.pop()
    }
    
    // 处理UI事件的方法
    fun onMessageInputChanged(message: String) {
        viewModel.updateMessageInput(message)
    }
    
    fun onSendMessage(message: String) {
        if (message.isNotBlank()) {
            viewModel.sendMessage(message)
            // 清空输入框
            viewModel.updateMessageInput("")
        }
    }
    
    fun onToggleVoiceMode(enabled: Boolean) {
        viewModel.updateVoiceMode(enabled)
        if (enabled) {
            // 协调器处理依赖context的操作
            viewModel.startVoiceRecording(context)
        } else {
            val currentState = uiStateFlow.value
            if (currentState is ConversationUiState.Success && currentState.isRecording) {
                viewModel.stopVoiceRecording()
            }
        }
    }
    
    fun onStopRecording() {
        viewModel.stopVoiceRecording()
    }
    
    fun onToggleThinkDeeply(selected: Boolean) {
        viewModel.updateThinkDeeplyMode(selected)
    }
    
    fun onToggleSearchOnline(selected: Boolean) {
        viewModel.updateSearchOnlineMode(selected)
    }
    
    fun onToggleWorkingMode(selected: Boolean) {
        viewModel.updateWorkingMode(selected)
    }
    
    fun onOpenDrawer() {
        // 协调器处理导航相关逻辑
        // 这里可以实现打开抽屉的逻辑，如果有Navigator的话
        navigator?.let {
            // 实现打开抽屉的逻辑
        }
    }
    
    fun onNewConversation() {
        viewModel.createConversation()
    }
    
    fun onVoiceCall() {
        // 语音通话功能，未实现
        // 这里可以添加语音通话的实现逻辑
        showToast("语音通话功能即将上线")
    }
    
    /**
     * 处理会话点击事件
     * @param conversationId 被点击的会话ID
     */
    fun onConversationClick(conversationId: String) {
        // 加载指定的会话
        viewModel.loadConversation(conversationId)
    }
}

/**
 * 创建并记住ConversationCoordinator实例
 */
@Composable
fun rememberConversationCoordinator(
    conversationId: String? = null,
    viewModel: ConversationViewModel = koinViewModel { parametersOf(conversationId) },
): ConversationCoordinator {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val navigator = LocalNavigator.currentOrThrow
    
    return remember(viewModel) {
        ConversationCoordinator(
            context = context,
            viewModel = viewModel,
            navigator = navigator,
            scope = scope
        )
    }
}
