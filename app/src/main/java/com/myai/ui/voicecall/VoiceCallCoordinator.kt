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
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * 语音通话界面的协调器，负责协调UI状态和业务逻辑
 * 使用实时ASR和TTS服务，不再使用录音文件上传的方式
 */
class VoiceCallCoordinator(
    private val context: Context,
    private val viewModel: VoiceCallViewModel,
    private val navigator: Navigator,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "VoiceCallCoordinator"
        private const val ASR_RESTART_DELAY = 500L
    }

    // 暴露给UI的状态流
    val uiStateFlow: StateFlow<VoiceCallUiState> = viewModel.uiStateFlow

    // 防止重复初始化
    private var isInitialized = false
    private var isStarting = false

    // 静音记录是否由于权限原因
    private var isMutedDueToPermission = false

    // 记录用户是否主动点击静音
    private var _isUserInitiatedMute = false

    // 记录是否已经请求过权限，用于判断是否是首次请求
    private var _hasAskedForPermission = false
    val hasAskedForPermission: Boolean get() = _hasAskedForPermission

    // 应用生命周期状态监控
    private var isAppInForeground = true
    private var shouldRestartAsrOnResume = false

    init {
        // 初始化ViewModel
        viewModel.setContext(context)
    }
    
    /**
     * 权限检查通过，创建会话
     */
    fun onPermissionGranted() {
        Log.d(TAG, "权限检查通过，通知ViewModel创建会话")
        // 🚀 重要：权限通过后，重置权限相关标志
        isMutedDueToPermission = false
        _isUserInitiatedMute = false
        Log.d(TAG, "重置权限标志：isMutedDueToPermission=false, isUserInitiatedMute=false")
        viewModel.onPermissionGranted()
    }
    
    /**
     * 权限被拒绝，显示错误状态
     */
    fun onPermissionDenied(isNeverAskAgain: Boolean) {
        Log.d(TAG, "权限被拒绝，isNeverAskAgain: $isNeverAskAgain")
        isMutedDueToPermission = true
        viewModel.onPermissionDenied(isNeverAskAgain)
    }
    
    /**
     * 设置权限检查回调（会话准备好后调用）
     */
    fun setPermissionCheckCallback(callback: () -> Unit) {
        viewModel.setPermissionCheckCallback(callback)
    }

    /**
     * 初始化协调器，应在UI准备好后调用
     */
    fun initialize() {
        if (isInitialized) return
        isInitialized = true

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
                        // 错误状态后，延迟重启ASR（如果用户未主动静音且有权限）
                        handleErrorStateRecovery()
                    }
                    is VoiceCallState.AIAnswering -> {
                        // AI回答时必须停止ASR识别，避免AI的语音被识别成用户输入
                        Log.d(TAG, "收到AIAnswering状态，强制停止ASR并防止自动重启")
                        
                        // 强制停止ASR，确保AI语音不被识别
                        stopRecording()
                        // 额外的强制停止，确保万无一失
                        scope.launch {
                            viewModel.forceStopASR()
                        }
                        
                        // 检查用户是否主动静音，如果是，确保AIAnswering中的isUserMuted也设置为true
                        if (_isUserInitiatedMute && !state.isUserMuted) {
                            Log.d(TAG, "用户已主动静音，更新状态")
                            viewModel.toggleMute(true, isUserInitiated = true)
                        }
                    }
                    is VoiceCallState.Loading -> {
                        // Loading状态时也要停止ASR，避免干扰
                        Log.d(TAG, "收到Loading状态，停止ASR识别")
                        stopRecording()
                        
                        // 检查用户是否主动静音，如果是，切换回静音状态
                        if (_isUserInitiatedMute) {
                            Log.d(TAG, "用户已主动静音，保持静音状态")
                            viewModel.toggleMute(true, isUserInitiated = true)
                        }
                    }
                    is VoiceCallState.UserSpeaking -> {
                        // 当状态变为UserSpeaking时自动开始录音
                        Log.d(TAG, "状态变为UserSpeaking，判断是否开始录音: isUserInitiatedMute=$_isUserInitiatedMute, isMutedDueToPermission=$isMutedDueToPermission")

                        if (_isUserInitiatedMute) {
                            // 用户主动静音，保持静音状态并停止ASR
                            Log.d(TAG, "用户主动静音，保持静音状态并停止ASR")
                            stopRecording() // 确保停止ASR
                            viewModel.toggleMute(true)
                        } else if (!isMutedDueToPermission && hasRecordPermission()) {
                            // 如果有权限且不是因为权限问题静音，且不是用户主动静音，则自动开始录音
                            startRecording()
                        }
                    }
                    is VoiceCallState.Muted -> {
                        // 静音状态，确保ASR已停止
                        Log.d(TAG, "状态变为Muted，确保ASR已停止")
                        stopRecording()
                    }
                    else -> {}
                }
            }
        }

        // 🚀 新流程：不再自动检查权限状态，由ViewModel的权限流程控制
        // checkInitialPermissionState() // 移除自动权限检查
    }

    /**
     * 检查初始权限状态
     */
    private fun checkInitialPermissionState() {
        Log.d(TAG, "检查初始权限状态")
        val hasPermission = hasRecordPermission()
        
        if (hasPermission) {
            Log.d(TAG, "初始权限检查通过，设置为非静音状态并开始录音")
            isMutedDueToPermission = false
            viewModel.toggleMute(false)
            // 有权限时自动开始录音
            viewModel.onUserSpeaking()
        } else {
            Log.d(TAG, "初始权限检查失败，保持静音状态")
            isMutedDueToPermission = true
            viewModel.toggleMute(true)
        }
    }

    /**
     * 处理错误状态后的恢复逻辑
     */
    private fun handleErrorStateRecovery() {
        // 🔧 移除延迟，直接检查状态
        // 如果用户未主动静音且有权限，尝试恢复到用户说话状态
        if (!_isUserInitiatedMute && !isMutedDueToPermission && hasRecordPermission()) {
            Log.d(TAG, "错误状态恢复：尝试重启ASR")
            viewModel.onUserSpeaking()
        }
    }

    /**
     * 处理应用生命周期事件
     */
    fun handleLifecycleEvent(event: Lifecycle.Event) {
        when (event) {
            Lifecycle.Event.ON_PAUSE -> {
                Log.d(TAG, "应用进入后台")
                isAppInForeground = false

                // 记录当前是否需要在恢复时重启ASR
                val currentState = viewModel.getCurrentState()
                shouldRestartAsrOnResume = currentState is VoiceCallState.UserSpeaking &&
                                          !_isUserInitiatedMute &&
                                          hasRecordPermission()

                // 应用进入后台时总是停止ASR
                Log.d(TAG, "应用后台，强制停止ASR")
                stopRecording()
            }

            Lifecycle.Event.ON_RESUME -> {
                Log.d(TAG, "应用恢复前台")
                isAppInForeground = true

                // 🔧 移除延迟，直接检查是否需要重启ASR
                if (shouldRestartAsrOnResume && !_isUserInitiatedMute && hasRecordPermission()) {
                    Log.d(TAG, "应用恢复，重启ASR")
                    viewModel.onUserSpeaking()
                    shouldRestartAsrOnResume = false
                }
            }

            else -> {}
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
            // 权限授予后自动开始用户说话状态
            viewModel.onUserSpeaking()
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
        if (isStarting) {
            Log.d(TAG, "正在启动中，忽略本次启动请求")
            return
        }
        if (!hasRecordPermission()) {
            Log.d(TAG, "没有录音权限，无法开始语音识别")
            viewModel.onRecordingError("无法获取录音权限")
            return
        }

        isStarting = true
        try {
            Log.d(TAG, "开始实时语音识别")

            // 使用实时ASR开始识别
            viewModel.onStartRecording()

            // 切换到录音状态
            viewModel.onUserSpeaking()

        } catch (e: Exception) {
            Log.e(TAG, "开始语音识别失败: ${e.message}", e)
            viewModel.onRecordingError("语音识别失败: ${e.message}")
        } finally {
            isStarting = false
        }
    }

    /**
     * 停止录音 - 现在使用实时ASR
     */
    private fun stopRecording() {
        Log.d(TAG, "停止录音")

        // 调用ViewModel的停止录音方法
        viewModel.onStopRecording()
    }

    /**
     * 检查录音权限并自动开始录音
     */
    private fun checkRecordPermissionAndStart() {
        Log.d(TAG, "检查录音权限并尝试开始录音")

        val hasPermission = hasRecordPermission()
        if (hasPermission) {
            // 如果有权限，自动开始录音
            Log.d(TAG, "权限检查通过，开始录音")
            isMutedDueToPermission = false
            viewModel.toggleMute(false) // 有权限时取消静音
            // 切换到用户说话状态，触发ASR
            viewModel.onUserSpeaking()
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
     * 标记为已初始化
     */
    fun setInitialized() {
        if (!isInitialized) {
            isInitialized = true
            Log.d(TAG, "Coordinator is initialized.")
        }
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

    // 防抖处理
    private var lastMuteToggleTime = 0L
    private val muteToggleDebounceMs = 500L

    /**
     * 切换静音状态（带防抖）
     */
    fun toggleMute() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastMuteToggleTime < muteToggleDebounceMs) {
            Log.d(TAG, "切换静音太频繁，忽略请求")
            return
        }
        lastMuteToggleTime = currentTime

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

                // 立即停止ASR，然后设置静音状态
                stopRecording()
                viewModel.toggleMute(true, isUserInitiated = true)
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

        // 先停止ASR
        stopRecording()

        viewModel.toggleMute(true) // 强制设置为静音状态
        isMutedDueToPermission = true
        _isUserInitiatedMute = true  // 这里也设置为用户主动静音，因为用户点击了取消按钮
        // 不进行其他可能触发导航的操作
    }

    /**
     * 清理资源
     */
    fun cleanup() {
        Log.d(TAG, "开始清理VoiceCallCoordinator资源")

        // 强制停止ASR
        stopRecording()

        // 确保ViewModel清理资源
        viewModel.cleanup()

        Log.d(TAG, "VoiceCallCoordinator清理完成")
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
    val lifecycleOwner = LocalLifecycleOwner.current

    val coordinator = remember(conversationId) {
        VoiceCallCoordinator(
            context = context,
            viewModel = viewModel,
            navigator = navigator,
            scope = scope
        )
    }

    // 初始化
    DisposableEffect(Unit) {
        coordinator.initialize()
        onDispose { }
    }

    // 监听应用生命周期
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            coordinator.handleLifecycleEvent(event)
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return coordinator
}