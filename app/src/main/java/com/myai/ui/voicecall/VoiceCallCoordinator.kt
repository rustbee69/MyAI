package com.myai.ui.voicecall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.conversation.VoiceRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    companion object {
        private const val RECORD_AUDIO_PERMISSION_CODE = 1001
    }
    // 暴露给UI的状态流
    val uiStateFlow = viewModel.uiStateFlow
    
    // 静音记录是否由于权限原因
    private var isMutedDueToPermission = false
    
    // 录音任务
    private var recordingJob: Job? = null
    
    // 录音自动停止定时器
    private var silenceDetectionJob: Job? = null
    
    // 静音检测阈值（指止分贝）
    private val SILENCE_THRESHOLD = 5 // 需要根据实际测试调整
    
    // 自动停止录音的最大静音持续时间（毫秒）
    private val MAX_SILENCE_DURATION = 3000L
    
    // 语音录制器
    private var voiceRecorder: VoiceRecorder? = null
    
    init {
        // 监听错误状态并显示Toast
        scope.launch {
            uiStateFlow.collectLatest { state ->
                if (state is VoiceCallUiState.Error) {
                    showToast(state.message)
                }
            }
        }
        
        if (voiceRecorder == null) {
            voiceRecorder = VoiceRecorder(context)
        }
        
        // 检查录音权限并开始录音
        checkRecordPermissionAndStart()
    }
    
    private val TAG = "VoiceCallCoordinator"
    
    
    /**
     * 检查录音权限并自动开始录音
     */
    private fun checkRecordPermissionAndStart() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        if (hasPermission) {
            // 如果有权限，自动开始录音
            startRecordingWithPermission()
            isMutedDueToPermission = false
        } else {
            // 没有权限，请求权限
            ActivityCompat.requestPermissions(
                context as androidx.activity.ComponentActivity,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                RECORD_AUDIO_PERMISSION_CODE
            )
            
            // 暂时设置为静音状态，并记录这是由于权限原因
            viewModel.onRecordingError("需要录音权限才能继续")
            viewModel.toggleMute(true) // 缺少权限时强制静音
            isMutedDueToPermission = true
        }
    }
    
    /**
     * 处理权限结果
     */
    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            // 权限授予，开始录音
            startRecordingWithPermission()
            isMutedDueToPermission = false
            viewModel.toggleMute(false) // 恢复非静音状态
        } else {
            // 权限被拒绝，保持静音状态
            viewModel.onRecordingError("无法获取录音权限")
            viewModel.toggleMute(true) // 权限被拒绝时强制静音
            isMutedDueToPermission = true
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
    
    // 开始录音（有权限的情况下）
    private fun startRecordingWithPermission() {
        // 取消之前的录音任务
        recordingJob?.cancel()
        silenceDetectionJob?.cancel()
        
        recordingJob = scope.launch {
            try {
                viewModel.onStartRecording() // 通知ViewModel切换到录音状态
                
                var silenceCounter = 0
                var lastAmplitude = 0
                
                voiceRecorder?.startRecording()?.collectLatest { amplitude ->
                    // 录音振幅信息可以在这里处理
                    lastAmplitude = amplitude
                    
                    // 重置静音计数器，因为收到了音频数据
                    silenceCounter = 0
                }
            } catch (e: Exception) {
                Log.e(TAG, "录音异常: ${e.message}", e)
                viewModel.onRecordingError(e.message ?: "录音异常")
            }
        }
        
        // 启动静音检测定时器
        startSilenceDetection()
    }
    
    /**
     * 启动静音检测定时器，自动停止录音
     */
    private fun startSilenceDetection() {
        silenceDetectionJob?.cancel()
        
        // 记录开始时间
        val startTime = System.currentTimeMillis()
        var silenceDuration = 0L
        
        silenceDetectionJob = scope.launch {
            delay(1000) // 等待初始化
            
            // 当用户说话时，自动检测静音时间
            while (true) {
                delay(500) // 每半秒检测一次
                
                // 当前状态是用户说话时才进行检测
                if (viewModel.isUserSpeaking()) {
                    silenceDuration += 500
                    
                    // 如果静音时间超过阈值，自动停止录音
                    if (silenceDuration >= MAX_SILENCE_DURATION) {
                        Log.d(TAG, "检测到静音时间超过${MAX_SILENCE_DURATION}ms，自动停止录音")
                        onStopRecording()
                        break
                    }
                } else {
                    // 在非用户说话状态下，重置静音计时
                    silenceDuration = 0
                }
                
                // 如果总时间超过10秒，也自动停止录音
                if (System.currentTimeMillis() - startTime > 10000) {
                    Log.d(TAG, "录音超过10秒，自动停止")
                    onStopRecording()
                    break
                }
            }
        }
    }
    
    // 对外暂时保留这个方法接口，但不会被使用（因为已经自动开始录音）
    fun onStartRecording() {
        // 等权限被授予后自动调用startRecordingWithPermission()
        if (!isMutedDueToPermission) {
            startRecordingWithPermission()
        } else {
            // 如果因权限原因静音，再次请求权限
            checkRecordPermissionAndStart()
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
