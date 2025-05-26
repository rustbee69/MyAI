package com.myai.ui.voicecall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import com.myai.ui.conversation.VoiceRecorder
import kotlinx.coroutines.Dispatchers

/**
 * 语音通话界面的协调器，负责协调UI状态和业务逻辑
 */
class VoiceCallCoordinator(
    private val context: Context,
    private val viewModel: VoiceCallViewModel,
    private val navigator: Navigator,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "VoiceCallCoordinator"
        private const val MAX_SILENCE_DURATION = 3000L // 3秒自动停止录音
        private const val SILENCE_THRESHOLD = 5 // 静音检测阈值
    }
    
    // 暴露给UI的状态流
    val uiStateFlow: StateFlow<VoiceCallUiState> = viewModel.uiStateFlow
    
    // 静音记录是否由于权限原因
    private var isMutedDueToPermission = false
    
    // 记录用户是否主动点击静音
    private var _isUserInitiatedMute = false
    
    // 记录是否已经请求过权限，用于判断是否是首次请求
    private var _hasAskedForPermission = false
    val hasAskedForPermission: Boolean get() = _hasAskedForPermission
    
    // 录音任务
    private var recordingJob: Job? = null
    
    // 录音自动停止定时器
    private var silenceDetectionJob: Job? = null
    
    // 语音录制器
    private var voiceRecorder: VoiceRecorder? = null
    
    init {
        // 初始化ViewModel并录音组件
        viewModel.setContext(context)
        
        // 初始化录音组件
        voiceRecorder = VoiceRecorder(context)
        
        // 设置默认为静音状态
        Log.d(TAG, "初始化时设置默认静音状态")
        viewModel.toggleMute(true)
        isMutedDueToPermission = true
        
        // 监听状态变化
        scope.launch {
            viewModel.callState.collectLatest { state ->
                Log.d(TAG, "收到状态变化: $state")
                when (state) {
                    is VoiceCallState.Error -> {
                        Log.d(TAG, "收到错误状态: ${state.message}")
                        Toast.makeText(context, state.message, Toast.LENGTH_SHORT).show()
                    }
                    is VoiceCallState.AIAnswering -> {
                        // 检查用户是否主动静音，如果是，确保AIAnswering中的isUserMuted也设置为true
                        if (_isUserInitiatedMute && !state.isUserMuted) {
                            Log.d(TAG, "收到AIAnswering状态，但isUserMuted不正确，用户已主动静音，更新状态")
                            // 更新状态以反映用户的静音选择
                            viewModel.toggleMute(true, isUserInitiated = true)
                        }
                    }
                    is VoiceCallState.Loading -> {
                        // 检查用户是否主动静音，如果是，切换回静音状态
                        if (_isUserInitiatedMute) {
                            Log.d(TAG, "收到Loading状态，但用户已主动静音，保持静音状态")
                            // 切换回静音状态
                            viewModel.toggleMute(true, isUserInitiated = true)
                        }
                    }
                    is VoiceCallState.UserSpeaking -> {
                        // 当状态变为UserSpeaking时自动开始录音
                        Log.d(TAG, "状态变为UserSpeaking，判断是否开始录音: isUserInitiatedMute=$_isUserInitiatedMute, isMutedDueToPermission=$isMutedDueToPermission")
                        
                        if (_isUserInitiatedMute) {
                            // 用户主动静音，保持静音状态
                            Log.d(TAG, "用户主动静音，保持静音状态")
                            viewModel.toggleMute(true)
                        } else if (!isMutedDueToPermission && hasRecordPermission(context)) {
                            // 如果有权限且不是因为权限问题静音，且不是用户主动静音，则自动开始录音
                            startRecording()
                        }
                    }
                    else -> {}
                }
            }
        }
    }
    
    /**
     * 获取当前状态用于显示
     */
    fun getCurrentState(): VoiceCallState {
        return viewModel.getCurrentState()
    }
    
    /**
     * 设置是否已经请求过权限
     */
    fun setAskedForPermission(asked: Boolean) {
        _hasAskedForPermission = asked
        Log.d(TAG, "设置权限请求状态: $asked")
    }
    
    /**
     * 处理权限结果
     * @param granted 是否授予了权限
     * @param shouldShowError 是否显示错误提示，默认为true，在首次显示权限申请对话框时应为false
     */
    fun onPermissionResult(granted: Boolean, shouldShowError: Boolean = true) {
        Log.d(TAG, "处理权限结果: $granted, 显示错误: $shouldShowError")
        if (granted) {
            // 权限授予，开始录音
            Log.d(TAG, "权限已授予，开始录音")
            isMutedDueToPermission = false
            viewModel.toggleMute(false) // 恢复非静音状态
            startRecording()
        } else {
            // 权限被拒绝，保持静音状态
            Log.d(TAG, "权限被拒绝，保持静音状态")
            
            // 确保在主线程上设置静音状态，确保 UI 更新
            viewModel.toggleMute(true) // 权限被拒绝时强制静音
            isMutedDueToPermission = true
            Log.d(TAG, "已设置静音状态，当前状态: ${viewModel.getCurrentState()}")
            
            // 只在用户确定拒绝权限时显示错误消息
            if (shouldShowError) {
                // 设置错误状态，提示用户权限被拒绝
                viewModel.onRecordingError("Cannot obtain recording permission")
            }
        }
    }
    
    /**
     * 检查录音权限
     */
    private fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * 开始录音
     */
    private fun startRecording() {
        if (!hasRecordPermission()) {
            Log.d(TAG, "没有录音权限，无法开始录音")
            viewModel.onRecordingError("Cannot obtain recording permission")
            return
        }
        
        try {
            Log.d(TAG, "开始录音")
            voiceRecorder?.startRecording()
            // 切换到录音状态
            viewModel.onUserSpeaking() // 改为使用用户说话状态替代录音状态
            
            // 启动自动停止测量
            startSilenceDetection()
        } catch (e: Exception) {
            Log.e(TAG, "录音开始失败: ${e.message}", e)
            viewModel.onRecordingError("Recording failed: ${e.message}")
        }
    }
    
    /**
     * 停止录音
     */
    private fun stopRecording() {
        try {
            Log.d(TAG, "停止录音")
            // 停止静音检测
            stopSilenceDetection()
            
            // 语音文件处理
            val audioFile = voiceRecorder?.stopRecording()
            if (audioFile != null && audioFile.exists() && audioFile.length() > 0) {
                scope.launch {
                    processAudioFile(audioFile)
                }
            } else {
                Log.d(TAG, "音频文件为空或不存在，跳过处理")
                // 只有在用户没有主动静音时才自动开始新的录音
                if (!_isUserInitiatedMute) {
                    Log.d(TAG, "用户没有主动静音，自动开始新的录音")
                    viewModel.onUserSpeaking()
                    onStartRecording()
                } else {
                    Log.d(TAG, "用户已主动静音，不自动开始新的录音")
                    // 用户已主动静音，保持静音状态
                    viewModel.toggleMute(true, isUserInitiated = true)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "停止录音失败: ${e.message}")
            viewModel.onRecordingError("Recording failed, please try again")
            
            // 只有在用户没有主动静音时才自动开始新的录音
            if (!_isUserInitiatedMute) {
                Log.d(TAG, "出错后重新开始录音，因为用户没有主动静音")
                onStartRecording()
            } else {
                Log.d(TAG, "出错后不重新录音，因为用户已主动静音")
                // 用户已主动静音，保持静音状态
                viewModel.toggleMute(true, isUserInitiated = true)
            }
        }
    }
    
    /**
     * 开始静音检测
     */
    private fun startSilenceDetection() {
        // 取消先前的定时器
        silenceDetectionJob?.cancel()
        
        // 启动新的定时器
        silenceDetectionJob = scope.launch {
            // 当前时间
            var lastSoundTime = System.currentTimeMillis()
            // 检测间隔
            val checkInterval = 500L // 毫秒
            
            while (true) {
                delay(checkInterval)
                
                // 获取当前音量
                val amplitude = voiceRecorder?.getMaxAmplitude() ?: 0
                
                // 如果有有效声音，则更新最后声音时间
                if (amplitude > SILENCE_THRESHOLD) {
                    lastSoundTime = System.currentTimeMillis()
                } else {
                    // 如果超过静音阈值时间，则自动停止录音
                    val silenceDuration = System.currentTimeMillis() - lastSoundTime
                    if (silenceDuration > MAX_SILENCE_DURATION) {
                        Log.d(TAG, "检测到静音时间超过 $MAX_SILENCE_DURATION 毫秒，自动停止录音")
                        onStopRecording()
                        break
                    }
                }
            }
        }
    }
    
    /**
     * 停止静音检测
     */
    private fun stopSilenceDetection() {
        silenceDetectionJob?.cancel()
        silenceDetectionJob = null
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
                        viewModel.sendMessage(text)
                    } else {
                        Log.d(TAG, "语音转文字结果为空")
                        viewModel.onUserSpeaking()
                        onStartRecording()
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Speech-to-text failed: ${error.message}")
                    viewModel.onRecordingError("Voice recognition failed, please try again")
                    onStartRecording()
                }
            )
        
        // 删除临时文件
        audioFile.delete()
    }
    
    /**
     * 检查录音权限并自动开始录音
     */
    private fun checkRecordPermissionAndStart() {
        Log.d(TAG, "检查录音权限并尝试开始录音")
        
        if (hasRecordPermission()) {
            // 如果有权限，自动开始录音
            Log.d(TAG, "权限检查通过，开始录音")
            startRecordingWithPermission()
            isMutedDueToPermission = false
            viewModel.toggleMute(false) // 有权限时取消静音
        } else {
            // 没有权限，维持静音状态，但不显示错误，留给对话框处理
            Log.d(TAG, "没有录音权限，维持静音")
            viewModel.toggleMute(true) // 缺少权限时强制静音
            isMutedDueToPermission = true
            // 不再直接显示错误，而是交给视图层处理
            checkRecordPermissionAndTriggerDialog()
        }
    }
    
    /**
     * 检查录音权限并触发权限对话框
     * 这个方法专门用于在没有权限时触发权限对话框流程
     */
    private fun checkRecordPermissionAndTriggerDialog() {
        Log.d(TAG, "检查录音权限并触发对话框")
        // 设置静音状态
        viewModel.toggleMute(true)
        isMutedDueToPermission = true
        
        // 通知UI层显示权限对话框 - 这里不做具体实现
        // UI层(即VoiceCallDestination)会通过监听麦克风按钮点击来发起权限请求
    }
    
    /**
     * 开始录音（有权限的情况下）
     */
    private fun startRecordingWithPermission() {
        if (hasRecordPermission()) {
            isMutedDueToPermission = false
            viewModel.toggleMute(false)
            startRecording()
        } else {
            viewModel.onRecordingError("Recording permission is required for voice calls")
        }
    }
    
    /**
     * 切换静音状态
     */
    fun toggleMute() {
        Log.d(TAG, "切换静音状态，当前状态isMutedDueToPermission = $isMutedDueToPermission, isUserInitiatedMute = $_isUserInitiatedMute")
        if (isMutedDueToPermission) {
            // 如果当前是因为权限导致的静音，需要显示权限对话框
            checkRecordPermissionAndTriggerDialog()
        } else {
            // 正常切换静音状态
            val currentState = viewModel.getCurrentState()
            if (currentState is VoiceCallState.Muted) {
                // 当前是静音，需要取消静音，检查权限
                _isUserInitiatedMute = false  // 用户点击取消静音
                checkRecordPermissionAndStart()
            } else {
                // 当前非静音，用户主动切换为静音
                Log.d(TAG, "用户主动点击静音")
                _isUserInitiatedMute = true  // 记录用户主动静音
                viewModel.toggleMute(true, isUserInitiated = true) 
                stopRecording()
            }
        }
    }
    
    /**
     * UI交互 - 开始录音
     */
    fun onStartRecording() {
        if (!isMutedDueToPermission) {
            startRecording()
        }
    }
    
    /**
     * UI交互 - 停止录音
     */
    fun onStopRecording() {
        stopRecording()
    }
    
    /**
     * UI交互 - 中断AI回复
     */
    fun interruptAIResponse() {
        viewModel.interruptAIResponse()
    }
    
    /**
     * UI交互 - 结束通话
     */
    fun endCall() {
        cleanup()
        navigator.pop()
    }
    
    /**
     * 安全设置静音状态
     * 只设置静音状态，不做其他可能导致导航的操作
     * 主要用于用户点击权限对话框的"取消"按钮时
     */
    fun setMutedState() {
        Log.d(TAG, "安全设置静音状态")
        viewModel.toggleMute(true) // 强制设置为静音状态
        isMutedDueToPermission = true
        _isUserInitiatedMute = true  // 这里也设置为用户主动静音，因为用户点击了取消按钮
        // 不进行其他可能触发导航的操作
    }
    
    /**
     * 检查录音权限
     */
    private fun hasRecordPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        // 取消录音相关任务
        silenceDetectionJob?.cancel()
        recordingJob?.cancel()
        
        // 关闭录音组件
        voiceRecorder?.release()
    }
}

/**
 * 加载通话界面的协调器
 */
@Composable
fun rememberVoiceCallCoordinator(
    conversationId: String? = null,
    viewModel: VoiceCallViewModel = koinViewModel { parametersOf(conversationId) }
): VoiceCallCoordinator {
    val navigator = LocalNavigator.currentOrThrow
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    return remember(conversationId) {
        VoiceCallCoordinator(
            context = context,
            viewModel = viewModel,
            navigator = navigator,
            scope = scope
        )
    }
}