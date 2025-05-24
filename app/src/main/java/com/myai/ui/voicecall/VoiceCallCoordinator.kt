package com.myai.ui.voicecall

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
import com.myai.ui.conversation.VoiceRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File

/**
 * 语音通话界面的协调器，负责协调UI状态和业务逻辑
 */
class VoiceCallCoordinator(
    private val context: Context,
    private val viewModel: VoiceCallViewModel,
    private val navigator: Navigator?,
    private val scope: CoroutineScope
) {
    // 暴露给UI的状态流
    val uiStateFlow = viewModel.uiStateFlow
    
    init {
        // 监听错误状态并显示Toast
        scope.launch {
            uiStateFlow.collectLatest { state ->
                if (state is VoiceCallUiState.Error) {
                    showToast(state.message)
                }
            }
        }
    }
    
    private val TAG = "VoiceCallCoordinator"
    
    // 语音录制器
    private var voiceRecorder: VoiceRecorder? = null
    
    /**
     * 初始化录音器
     */
    fun setContext(context: Context) {
        if (voiceRecorder == null) {
            voiceRecorder = VoiceRecorder(context)
        }
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        // 停止录音
        scope.launch {
            try {
                voiceRecorder?.stopRecording()
            } catch (e: Exception) {
                Log.e(TAG, "停止录音异常: ${e.message}", e)
            }
        }
        
        // 清理ViewModel资源
        viewModel.cleanup()
    }
    
    // 显示Toast消息
    private fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    
    // 开始录音
    fun onStartRecording() {
        scope.launch {
            try {
                viewModel.onStartRecording() // 通知ViewModel切换到录音状态
                
                voiceRecorder?.startRecording()?.collectLatest { amplitude ->
                    // 录音振幅信息可以在这里处理
                    // 但现在我们只需要收集音频数据
                }
            } catch (e: Exception) {
                Log.e(TAG, "录音异常: ${e.message}", e)
                viewModel.onRecordingError(e.message ?: "录音异常")
            }
        }
    }
    
    // 停止录音并发送
    fun onStopRecording() {
        scope.launch {
            try {
                viewModel.onLoadingState() // 切换到加载状态
                
                val audioFile = voiceRecorder?.stopRecording()
                if (audioFile != null && audioFile.exists()) {
                    processAudioFile(audioFile)
                } else {
                    Log.d(TAG, "录音文件为空")
                    onStartRecording() // 重新开始录音
                }
            } catch (e: Exception) {
                Log.e(TAG, "停止录音异常: ${e.message}", e)
                viewModel.onRecordingError("处理语音输入失败")
                onStartRecording() // 出错后重新开始录音
            }
        }
    }
    
    /**
     * 处理录音文件 - 语音转文字并发送消息
     */
    private suspend fun processAudioFile(audioFile: File) {
        // 提取最近对话作为提示词，帮助语音识别
        val prompt = null // 暂不实现提示词功能
        
        viewModel.transcribeSpeech(audioFile, prompt)
            .fold(
                onSuccess = { text ->
                    if (text.isNotBlank()) {
                        Log.d(TAG, "语音转文字成功: $text")
                        
                        // 发送用户消息
                        viewModel.sendMessage(text, context)
                    } else {
                        Log.d(TAG, "语音转文字结果为空")
                        viewModel.onUserSpeaking()
                        onStartRecording()
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "语音转文字失败: ${error.message}")
                    viewModel.onRecordingError("语音识别失败，请重试")
                    onStartRecording()
                }
            )
        
        // 删除临时文件
        audioFile.delete()
    }
    
    // 切换静音状态
    fun onMuteToggle() {
        viewModel.toggleMute()
    }
    
    // 中断AI回复
    fun onInterrupt() {
        viewModel.interruptAIResponse()
    }
    
    // 结束通话
    fun onEndCall() {
        // 结束语音播放和录音
        cleanup()
        navigator?.pop()
    }
    
    // 生成语音通话相关的动作
    fun provideVoiceCallActions(): VoiceCallActions {
        return VoiceCallActions(
            onStartRecording = { onStartRecording() },
            onStopRecording = { onStopRecording() },
            onMuteToggle = { onMuteToggle() },
            onEndCall = { onEndCall() },
            onInterrupt = { onInterrupt() }
        )
    }
    

}

/**
 * 创建并记住VoiceCallCoordinator实例
 */
@Composable
fun rememberVoiceCallCoordinator(
    conversationId: String? = null,
    viewModel: VoiceCallViewModel = koinViewModel { parametersOf(conversationId) }
): VoiceCallCoordinator {
    val context = LocalContext.current
    val navigator = LocalNavigator.currentOrThrow
    val scope = rememberCoroutineScope()
    
    return remember(viewModel, navigator) {
        VoiceCallCoordinator(
            context = context,
            viewModel = viewModel,
            navigator = navigator,
            scope = scope
        )
    }
}
