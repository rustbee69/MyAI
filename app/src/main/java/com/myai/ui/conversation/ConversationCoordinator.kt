package com.myai.ui.conversation

import android.R.id.message
import android.content.Context
import android.util.Log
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
                    // 显示Toast后立即清除错误状态，防止重复显示
                    viewModel.clearErrorState()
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
    
    // 处理重试操作
    fun onRetry() {
        // 获取当前的conversationId（如果有）
        val currentConversationId = (uiStateFlow.value as? ConversationUiState.Success)?.conversationId
        
        if (currentConversationId != null) {
            // 如果有会话ID，重新加载该会话
            viewModel.loadConversation(currentConversationId)
        } else {
            // 如果没有会话ID，创建新会话
            viewModel.createConversation()
        }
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
    
    /**
     * 切换语音模式
     * 当切换到语音模式时检查权限
     */
    fun onToggleVoiceMode(enabled: Boolean) {
        // 如果要切换到语音模式，先检查权限
        if (enabled) {
            // 检查是否有麦克风权限
            if (!viewModel.hasRecordPermission(context)) {
                // 没有权限，触发权限请求对话框
                viewModel.requestRecordingPermission()
                // 不切换模式，等待权限授予后再切换
                return
            }
            // 有权限，更新权限状态并切换到语音模式
            viewModel.updateRecordingPermissionStatus(true)
        } else {
            // 如果从语音模式切换到文本模式且正在录音，停止录音
            val currentState = uiStateFlow.value
            if (currentState is ConversationUiState.Success && currentState.isRecording) {
                viewModel.stopVoiceRecording()
            }
        }
        
        // 更新UI状态
        viewModel.updateVoiceMode(enabled)
    }
    
    /**
     * 开始录音
     * 只在用户按住语音按钮时调用
     */
    fun onStartRecording() {
        viewModel.startVoiceRecording(context)
    }
    
    /**
     * 当麦克风权限被授予时调用
     * 通知ViewModel权限已被授予
     */
    fun onMicPermissionGranted() {
        // 先验证权限是否真的已经授予
        if (viewModel.hasRecordPermission(context)) {
            // 如果权限真的已经授予，更新状态
            viewModel.updateRecordingPermissionStatus(true)
            Log.d("ConversationCoordinator", "麦克风权限已被授予，状态已更新")
        } else {
            // 此时权限实际上并未授予，这种情况很罕见，但为了安全起见，我们需要再次请求权限
            Log.e("ConversationCoordinator", "权限回调显示授予，但实际检查显示未授予")
            viewModel.requestRecordingPermission()
        }
    }
    
    /**
     * 处理UI事件完成后调用
     * 清除当前的UI事件以避免重复触发
     */
    fun onEventHandled() {
        viewModel.clearUiEvent()
    }
    
    fun onStopRecording() {
        viewModel.stopVoiceRecording()
    }
    
    /**
     * 取消录音（上划取消）
     * 当用户上划取消录音时调用
     */
    fun onCancelRecording() {
        viewModel.cancelVoiceRecording()
    }
    
    fun onToggleThinkDeeply(selected: Boolean) {
        // 调用ViewModel中实现特定逻辑的toggleThinkDeeply方法
        viewModel.toggleThinkDeeply()
    }
    
    fun onToggleSearchOnline(selected: Boolean) {
        // 调用ViewModel中实现特定逻辑的toggleSearchOnline方法
        viewModel.toggleSearchOnline()
    }
    
    fun onToggleWorkingMode(selected: Boolean) {
        // 调用ViewModel中实现特定逻辑的toggleWorkingMode方法
        viewModel.toggleWorkingMode()
    }
    
    fun onNewConversation() {
        viewModel.createConversation()
    }
    
    fun onVoiceCall() {
        // 导航到语音通话页面
        navigator?.push(com.myai.navigation.VoiceCallDestination())
    }
    
    /**
     * 处理会话点击事件
     * @param conversationId 被点击的会话ID
     */
    fun onConversationClick(conversationId: String) {
        // 加载指定的会话
        viewModel.loadConversation(conversationId)
    }
    
    fun onInterrupt() {
        viewModel.onInterrupt()
    }
    
    fun onLoadMoreMessages() {
        viewModel.loadMoreMessages()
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
