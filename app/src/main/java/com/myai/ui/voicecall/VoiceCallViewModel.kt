package com.myai.ui.voicecall

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.MessageEventType
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.SpeechRepository
import com.myai.tencent.realtime.RealtimeVoiceService
import com.myai.tencent.realtime.RealtimeVoiceState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 语音通话ViewModel - 集成腾讯流式TTS
 */
class VoiceCallViewModel(
    private val conversationRepository: ConversationRepository,
    private val speechRepository: SpeechRepository,
    private val realtimeVoiceService: RealtimeVoiceService
) : ViewModel() {
    
    private val TAG = "VoiceCallPermission"
    
    // 全局Context实例
    lateinit var appContext: Context
    
    /**
     * 设置Context
     */
    fun setContext(context: Context) {
        this.appContext = context
        Log.d(TAG, "设置ViewModel的Context")
    }
    
    // UI状态
    private val _uiState = MutableStateFlow<VoiceCallUiState>(VoiceCallUiState.Loading)
    val uiStateFlow: StateFlow<VoiceCallUiState> = _uiState.asStateFlow()
    
    // 通话状态
    private val _callState = MutableStateFlow<VoiceCallState>(VoiceCallState.Muted) // 默认为静音状态
    val callState: StateFlow<VoiceCallState> = _callState.asStateFlow()
    
    // 🔧 防止重复处理同一条识别文本
    private var lastProcessedText: String = ""
    private var lastProcessedTime: Long = 0L
    
    // 🔧 流式TTS状态管理（移除队列机制，改为并发播放）
    private var activeTtsCount = AtomicBoolean(false) // 简化为单个活跃状态标记
    private var isStreamingComplete = AtomicBoolean(false)
    
    /**
     * 获取当前状态
     */
    fun getCurrentState(): VoiceCallState {
        return _callState.value
    }
    
    
    // 当前会话ID
    private var conversationId: String? = null
    
    // 🚀 权限检查回调 - 简化版本
    private var permissionCheckCallback: (() -> Unit)? = null
    
    /**
     * 设置权限检查回调（页面初始化时调用）
     */
    fun setPermissionCheckCallback(callback: () -> Unit) {
        permissionCheckCallback = callback
        Log.d(TAG, "设置权限检查回调")
    }
    
    // 初始化
    init {
        // 保持Loading状态，准备检查权限
        _uiState.value = VoiceCallUiState.Loading
        Log.d(TAG, "页面初始化，保持Loading状态等待权限检查")
        
        viewModelScope.launch {
            realtimeVoiceService.initialize()
            Log.d(TAG, "初始化语音服务完成")
        }
        
        // 监听实时TTS状态
        viewModelScope.launch {
            realtimeVoiceService.observeState().collectLatest { ttsState ->
                // 🔧 只有在会话准备好后才响应ASR状态变化，避免初始化时的误触发
                if (conversationId == null && ttsState !is RealtimeVoiceState.Idle &&
                    ttsState !is RealtimeVoiceState.Error
                ) {
                    Log.d(TAG, "会话未准备好，忽略ASR状态变化: $ttsState")
                    return@collectLatest
                }
                
                when (ttsState) {
                    is RealtimeVoiceState.Idle -> {
                        // ASR变为Idle状态的处理逻辑
                        val currentState = _callState.value
                        Log.d(TAG, "ASR状态变为Idle，当前UI状态: $currentState")
                        
                        when (currentState) {
                            is VoiceCallState.Loading -> {
                                // 🔧 如果当前是Loading状态（正在处理AI请求），保持Loading状态
                                Log.d(TAG, "当前是Loading状态，保持不变，等待AI回复")
                                // 不做任何状态变更，避免干扰AI处理流程
                            }
                            
                            is VoiceCallState.AIAnswering -> {
                                // 🔧 流式TTS：AI播放完成，调用TTS完成回调
                                Log.d(TAG, "流式TTS播放完成，触发完成回调")
                                onStreamingTtsComplete()
                            }
                            
                            is VoiceCallState.UserSpeaking -> {
                                // 🔧 检查是否处于打断状态，如果是则不自动重启ASR
                                if (isInterrupted.get()) {
                                    Log.d(TAG, "检测到打断状态，不自动重启ASR")
                                    return@collectLatest
                                }
                                
                                // 🔧 如果当前是用户说话状态，ASR变为Idle，说明识别完成但可能无有效文本
                                // 这种情况下应该重新启动ASR，让用户继续说话
                                Log.d(TAG, "ASR变为Idle，当前为用户说话状态，延迟重启ASR")
                                viewModelScope.launch {
                                    kotlinx.coroutines.delay(500) // 短暂延迟后重启
                                    if (_callState.value is VoiceCallState.UserSpeaking) {
                                        Log.d(TAG, "延迟重启ASR")
                                        onStartRecording()
                                    }
                                }
                            }
                            
                            is VoiceCallState.Muted -> {
                                // 如果当前是静音状态，保持静音
                                Log.d(TAG, "当前是静音状态，保持静音")
                            }
                            
                            else -> {
                                Log.d(TAG, "其他状态($currentState)，不处理ASR Idle事件")
                            }
                        }
                    }
                    
                    is RealtimeVoiceState.Recognizing -> {
                        _callState.value = VoiceCallState.UserSpeaking
                    }
                    
                    is RealtimeVoiceState.RecognitionCompleted -> {
                        // 🔧 关键：识别完成时不调用stopRecording，因为ASR服务已经在内部停止了
                        Log.d(TAG, "ASR识别完成，识别文本: '${ttsState.text}'")
                        _callState.value = VoiceCallState.Loading
                        // 处理识别到的文本
                        if (ttsState.text.isNotBlank()) {
                            Log.d(TAG, "开始处理非空识别文本，长度: ${ttsState.text.length}")
                            handleRecognizedText(ttsState.text)
                        } else {
                            Log.w(TAG, "识别文本为空，跳过处理")
                        }
                    }
                    
                    is RealtimeVoiceState.Synthesizing -> {
                        _callState.value = VoiceCallState.Loading
                    }
                    
                    is RealtimeVoiceState.Playing -> {
                        // 获取当前是否用户静音状态
                        val isUserMuted = if (_callState.value is VoiceCallState.AIAnswering) {
                            (_callState.value as VoiceCallState.AIAnswering).isUserMuted
                        } else {
                            false
                        }
                        _callState.value = VoiceCallState.AIAnswering("", isUserMuted)
                    }
                    
                    is RealtimeVoiceState.Error -> {
                        _callState.value = VoiceCallState.Error(ttsState.message)
                    }
                }
            }
        }
        
        // 监听通话状态变化并更新UI状态
        viewModelScope.launch {
            callState.collectLatest { state ->
                Log.d(TAG, "状态变化: $state")
                
                // 🔧 只有在非Loading的UiState下才更新为Success，保持Loading优先级
                val currentUiState = _uiState.value
                if (currentUiState !is VoiceCallUiState.Loading || state is VoiceCallState.Error) {
                    Log.d(TAG, "更新UI状态为Success: $state")
                    _uiState.value = VoiceCallUiState.Success(state)
                } else {
                    Log.d(TAG, "保持Loading状态，当前callState: $state")
                }
                
                // 对于Error状态，显示Toast提示
                if (state is VoiceCallState.Error) {
                    Toast.makeText(appContext, state.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        // 🚀 延迟一下再开始权限检查流程，让UI先初始化完成
        viewModelScope.launch {
            kotlinx.coroutines.delay(100)
            startPermissionCheckFlow()
        }
    }
    
    /**
     * 处理语音识别结果
     */
    private fun handleRecognizedText(recognizedText: String) {
        viewModelScope.launch {
            try {
                Log.d(TAG, "🔥 开始处理识别文本: '$recognizedText'，长度: ${recognizedText.length}")
                
                // 🔧 防重复处理：检查是否是相同文本在短时间内重复调用
                val currentTime = System.currentTimeMillis()
                if (recognizedText == lastProcessedText && currentTime - lastProcessedTime < 2000) {
                    Log.w(TAG, "⚠️ 检测到重复处理同一文本: '$recognizedText'，忽略重复调用")
                    return@launch
                }
                
                // 更新最后处理的文本和时间
                lastProcessedText = recognizedText
                lastProcessedTime = currentTime
                
                // 🔧 修复：conversationId应该在页面加载完成时就准备好了
                val convId = conversationId
                if (convId == null) {
                    Log.e(TAG, "❌ conversationId为空，这不应该发生（页面应该在Loading状态）")
                    _callState.value = VoiceCallState.Error("会话未准备好，请重新进入")
                    return@launch
                }
                
                Log.d(TAG, "✅ conversationId: $convId，准备发送消息给AI接口")
                
                // 切换到加载状态
                _callState.value = VoiceCallState.Loading
                
                // 🔧 混合策略：发送消息时预启动TTS，与API请求并行
                Log.d(TAG, "🚀 混合策略：发送消息时预启动TTS")
                startStreamingTTS()
                
                // 用于收集助手的回复内容
                val assistantContent = StringBuilder()
                var assistantMessageId: String? = null
                
                Log.d(TAG, "🚀 调用 conversationRepository.sendMessageWithEventSource")
                // 发送消息并收集流式响应
                conversationRepository.sendMessageWithEventSource(
                    convId,
                    content = recognizedText,
                    streamOutput = true,  // 🔧 改为流式输出
                    useFastModel = true  // 语音通话场景使用快速模型
                )
                    .collect { event ->
                        when (event.type) {
                            MessageEventType.USER_MESSAGE -> {
                                // 用户消息确认，不需要特殊处理
                                Log.d(TAG, "用户消息确认: ${event.id}")
                            }
                            
                            MessageEventType.THINKING_START -> {
                                // 思考开始 - 在语音通话中可以显示思考状态
                                Log.d(TAG, "AI开始思考: ${event.id}")
                                // 在语音通话中，思考过程不需要特殊处理，继续等待最终回答
                            }
                            
                            MessageEventType.THINKING_DELTA -> {
                                // 思考内容增量 - 在语音通话中不需要显示思考内容
                                Log.d(TAG, "AI思考中...")
                            }
                            
                            MessageEventType.THINKING_END -> {
                                // 思考结束 - 准备接收答案
                                Log.d(TAG, "AI思考结束，准备回答")
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_START -> {
                                // 助手消息开始
                                Log.d(TAG, "助手消息开始: ${event.id}")
                                
                                // 🔧 混合策略：TTS已预启动，准备接收文本
                                Log.d(TAG, "TTS已预启动，准备接收文本")
                                
                                // 更新助手消息ID
                                if (event.id != null) {
                                    assistantMessageId = event.id
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                                // 收到内容片段 - 服务端已经分好句，每次返回一个完整句子
                                event.content?.let { content ->
                                    assistantContent.append(content)
                                    // 更新UI状态显示正在接收的内容
                                    // 保留用户的静音状态
                                    val userMuted = _callState.value is VoiceCallState.Muted
                                    _callState.value = VoiceCallState.AIAnswering(
                                        text = assistantContent.toString(),
                                        isUserMuted = userMuted
                                    )
                                    
                                    // 🔧 流式TTS：直接处理完整句子，无需分句
                                    processCompleteSentence(content)
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
                                // 助手消息完成
                                val finalContent = event.content ?: assistantContent.toString()
                                
                                // 更新最终消息内容
                                // 保留用户的静音状态
                                val userMuted =
                                    if (_callState.value is VoiceCallState.AIAnswering) {
                                        (_callState.value as VoiceCallState.AIAnswering).isUserMuted
                                    } else {
                                        _callState.value is VoiceCallState.Muted
                                    }
                                _callState.value = VoiceCallState.AIAnswering(
                                    text = finalContent,
                                    isUserMuted = userMuted
                                )
                                
                                // 🔧 流式TTS：标记完成，让TTS队列播放完后重启ASR
                                markStreamingComplete()
                                
                                // 重置状态
                                assistantContent.clear()
                                assistantMessageId = null
                                
                                Log.d(TAG, "语音识别消息发送成功并接收到完整响应")
                            }
                            
                            MessageEventType.DONE -> {
                                // 响应结束事件
                                Log.d(TAG, "收到DONE事件，消息流结束")
                            }
                            
                            MessageEventType.ERROR -> {
                                // 错误事件
                                val errorMessage = event.content ?: "AI回复失败"
                                Log.e(TAG, "消息事件错误: $errorMessage")
                                _callState.value = VoiceCallState.Error(errorMessage)
                                
                                // 延迟后自动恢复到用户说话状态（确保ASR重启）
                                viewModelScope.launch {
                                    kotlinx.coroutines.delay(1000) // 给用户时间看到错误信息
                                    if (_callState.value is VoiceCallState.Error) {
                                        Log.d(TAG, "错误状态自动恢复到用户说话状态")
                                        onUserSpeaking()
                                    }
                                }
                            }
                        }
                    }
                
            } catch (e: Exception) {
                Log.e(TAG, "处理识别文本失败", e)
                _callState.value = VoiceCallState.Error("处理失败: ${e.message}")
                
                // 延迟后自动恢复到用户说话状态（确保ASR重启）
                viewModelScope.launch {
                    kotlinx.coroutines.delay(1000) // 给用户时间看到错误信息
                    if (_callState.value is VoiceCallState.Error) {
                        Log.d(TAG, "异常处理后自动恢复到用户说话状态")
                        onUserSpeaking()
                    }
                }
            }
        }
    }
    
    /**
     * 🚀 方案2：开始权限检查流程
     */
    private fun startPermissionCheckFlow() {
        Log.d(TAG, "开始权限检查流程，保持Loading状态")
        // 确保保持Loading状态
        _uiState.value = VoiceCallUiState.Loading
        // 通知UI层进行权限检查
        permissionCheckCallback?.invoke()
    }
    
    /**
     * 🚀 权限检查通过后，创建会话并开始使用
     */
    fun onPermissionGranted() {
        Log.d(TAG, "权限检查通过，开始创建会话")
        // 保持Loading状态直到会话创建完成
        _uiState.value = VoiceCallUiState.Loading
        createConversation()
    }
    
    /**
     * 🚀 权限被拒绝，显示错误状态
     */
    fun onPermissionDenied(isNeverAskAgain: Boolean = false) {
        Log.d(TAG, "权限被拒绝，isNeverAskAgain: $isNeverAskAgain")
        val errorMessage = if (isNeverAskAgain) {
            "语音通话需要麦克风权限，请在设置中手动开启"
        } else {
            "语音通话需要麦克风权限才能使用"
        }
        _callState.value = VoiceCallState.Error(errorMessage)
        _uiState.value = VoiceCallUiState.Success(_callState.value)
    }
    
    /**
     * 创建新的会话
     */
    private fun createConversation() {
        viewModelScope.launch {
            Log.d(TAG, "开始创建会话")
            
            val result = conversationRepository.createConversation(
                "Voice Chat ${
                    UUID.randomUUID().toString().substring(0, 8)
                }"
            )
            if (result.isSuccess) {
                conversationId = result.getOrNull()?.id
                Log.d(TAG, "✅ 会话创建成功，conversationId: $conversationId")
                
                // � 会话创建成功后，自动进入用户说话状态开始录音
                Log.d(TAG, "会话准备完成，自动进入UserSpeaking状态开始录音")
                _callState.value = VoiceCallState.UserSpeaking
                // 🚀 明确更新UI状态为Success，结束Loading状态
                _uiState.value = VoiceCallUiState.Success(_callState.value)
                Log.d(TAG, "UI状态更新为Success，开始录音")
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Failed to create conversation"
                Log.e(TAG, "❌ 会话创建失败: $errorMsg")
                
                // 显示Toast提示错误
                Toast.makeText(appContext, errorMsg, Toast.LENGTH_SHORT).show()
                
                // 🔧 失败时设置为错误状态
                _callState.value = VoiceCallState.Error("会话创建失败: $errorMsg")
                _uiState.value = VoiceCallUiState.Success(_callState.value)
            }
        }
    }
    
    /**
     * 开始语音识别
     */
    fun onStartRecording() {
        // 🔧 修复：检查会话是否准备好
        if (conversationId == null) {
            Log.w(TAG, "会话未准备好，无法启动ASR")
            return
        }
        
        if (_callState.value is VoiceCallState.Muted) {
            Log.d(TAG, "当前处于静音状态，不启动ASR")
            return
        }
        
        viewModelScope.launch {
            Log.d(TAG, "ViewModel请求启动ASR")
            val result = realtimeVoiceService.startRecognition()
            if (result.isFailure) {
                Log.e(TAG, "ViewModel启动ASR失败: ${result.exceptionOrNull()?.message}")
                _callState.value =
                    VoiceCallState.Error("开始录音失败: ${result.exceptionOrNull()?.message}")
            } else {
                Log.d(TAG, "ViewModel启动ASR成功")
            }
        }
    }
    
    /**
     * 停止语音识别
     */
    fun onStopRecording() {
        viewModelScope.launch {
            realtimeVoiceService.stopRecognition()
        }
    }
    
    /**
     * 强制停止ASR - 用于确保ASR完全停止
     */
    fun forceStopASR() {
        viewModelScope.launch {
            Log.d(TAG, "强制停止ASR")
            try {
                realtimeVoiceService.stopRecognition()
                // 确保状态不是UserSpeaking
                if (_callState.value is VoiceCallState.UserSpeaking) {
                    _callState.value = VoiceCallState.Muted
                }
            } catch (e: Exception) {
                Log.e(TAG, "强制停止ASR失败: ${e.message}", e)
            }
        }
    }
    
    /**
     * 设置加载状态
     */
    fun onLoadingState() {
        if (_callState.value !is VoiceCallState.UserSpeaking) {
            return
        }
        
        _callState.value = VoiceCallState.Loading
    }
    
    /**
     * 设置用户说话状态
     */
    fun onUserSpeaking() {
        Log.d(TAG, "🔧 onUserSpeaking调用，conversationId: $conversationId")
        // 🔧 修复：检查会话是否准备好
        if (conversationId == null) {
            Log.w(TAG, "会话未准备好，无法切换到用户说话状态")
            return
        }
        
        // 🔧 重置打断状态，允许ASR正常启动
        isInterrupted.set(false)
        
        Log.d(TAG, "🔧 设置状态为UserSpeaking")
        _callState.value = VoiceCallState.UserSpeaking
    }
    
    /**
     * 检查当前是否处于用户说话状态
     * @return true 如果当前是用户说话状态
     */
    fun isUserSpeaking(): Boolean {
        return _callState.value is VoiceCallState.UserSpeaking
    }
    
    /**
     * 处理录音错误
     * 显示Toast提示，不再使用Error状态
     */
    fun onRecordingError(errorMsg: String) {
        // 显示Toast提示错误
        Toast.makeText(appContext, errorMsg, Toast.LENGTH_SHORT).show()
        
        // 保持静音状态，不使用Error状态
        _callState.value = VoiceCallState.Muted
    }
    
    /**
     * 语音转文字 - 已废弃，现在使用实时ASR
     * @deprecated 使用 realtimeVoiceService.startRecognition() 代替
     */
    @Deprecated(
        "使用实时ASR代替文件上传方式",
        ReplaceWith("realtimeVoiceService.startRecognition()")
    )
    suspend fun transcribeSpeech(audioFile: File, prompt: String?): Result<String> {
        Log.w(TAG, "transcribeSpeech方法已废弃，应使用实时ASR服务")
        return Result.failure(Exception("请使用实时ASR服务"))
    }
    
    /**
     * 发送用户消息并获取AI回复
     */
    fun sendMessage(content: String) {
        if (content.isBlank()) return
        val convId = conversationId ?: return
        
        // 🔧 重置打断状态
        isInterrupted.set(false)
        
        // 切换到加载状态
        _callState.value = VoiceCallState.Loading
        
        // 用于收集助手的回复内容
        val assistantContent = StringBuilder()
        var assistantMessageId: String? = null
        
        viewModelScope.launch {
            try {
                // 发送消息并收集流式响应
                conversationRepository.sendMessageWithEventSource(
                    convId,
                    content = content,
                    streamOutput = true,  // 🔧 改为流式输出
                    useFastModel = true  // 语音通话场景使用快速模型
                )
                    .collect { event ->
                        when (event.type) {
                            MessageEventType.USER_MESSAGE -> {
                                // 用户消息确认，不需要特殊处理
                                Log.d(TAG, "用户消息确认: ${event.id}")
                            }
                            
                            MessageEventType.THINKING_START -> {
                                // 思考开始 - 在语音通话中可以显示思考状态
                                Log.d(TAG, "AI开始思考: ${event.id}")
                                // 在语音通话中，思考过程不需要特殊处理，继续等待最终回答
                            }
                            
                            MessageEventType.THINKING_DELTA -> {
                                // 思考内容增量 - 在语音通话中不需要显示思考内容
                                Log.d(TAG, "AI思考中...")
                            }
                            
                            MessageEventType.THINKING_END -> {
                                // 思考结束 - 准备接收答案
                                Log.d(TAG, "AI思考结束，准备回答")
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_START -> {
                                // 助手消息开始
                                Log.d(TAG, "助手消息开始: ${event.id}")
                                
                                // 🔧 混合策略：TTS已预启动，准备接收文本
                                Log.d(TAG, "TTS已预启动，准备接收文本")
                                
                                // 更新助手消息ID
                                if (event.id != null) {
                                    assistantMessageId = event.id
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                                // 🔧 检查是否已被打断
                                if (isInterrupted.get()) {
                                    Log.d(TAG, "🔥 检测到打断状态，忽略SSE数据: '${event.content}'")
                                    return@collect
                                }
                                
                                // 收到内容片段 - 服务端已经分好句，每次返回一个完整句子
                                event.content?.let { content ->
                                    assistantContent.append(content)
                                    
                                    // 🔥 增强日志：记录SSE数据接收时间和内容
                                    Log.d(TAG, "🔥 收到SSE数据: '$content' (长度: ${content.length})")
                                    
                                    // 🔧 流式TTS：直接处理完整句子，无需分句
                                    processCompleteSentence(content)
                                    
                                    // 更新UI状态显示正在接收的内容
                                    // 保留用户的静音状态
                                    val userMuted = _callState.value is VoiceCallState.Muted
                                    _callState.value = VoiceCallState.AIAnswering(
                                        text = assistantContent.toString(),
                                        isUserMuted = userMuted
                                    )
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
                                // 助手消息完成
                                val finalContent = event.content ?: assistantContent.toString()
                                
                                // 🔧 发送缓冲区中剩余的文本
                                viewModelScope.launch {
                                    bufferLock.withLock {
                                        if (textBuffer.isNotEmpty()) {
                                            val remainingText = textBuffer.toString()
                                            Log.d(TAG, "🔥 发送剩余缓冲文本给TTS: '$remainingText'")
                                            sendToStreamingTTS(remainingText)
                                            textBuffer.clear()
                                        }
                                    }
                                }
                                
                                // 更新最终消息内容
                                // 保留用户的静音状态
                                val userMuted =
                                    if (_callState.value is VoiceCallState.AIAnswering) {
                                        (_callState.value as VoiceCallState.AIAnswering).isUserMuted
                                    } else {
                                        _callState.value is VoiceCallState.Muted
                                    }
                                _callState.value = VoiceCallState.AIAnswering(
                                    text = finalContent,
                                    isUserMuted = userMuted
                                )
                                
                                // 🔧 流式TTS：标记完成，让TTS队列播放完后重启ASR
                                markStreamingComplete()
                                
                                // 重置状态
                                assistantContent.clear()
                                assistantMessageId = null
                                
                                Log.d(TAG, "消息发送成功并接收到完整响应")
                            }
                            
                            MessageEventType.DONE -> {
                                // 响应结束事件
                                Log.d(TAG, "收到DONE事件，消息流结束")
                            }
                            
                            MessageEventType.ERROR -> {
                                // 错误事件
                                val errorMessage = event.content ?: "发生错误，请重试"
                                Log.e(TAG, "消息事件错误: $errorMessage")
                                _callState.value = VoiceCallState.Error(errorMessage)
                                
                                // 延迟后自动恢复到用户说话状态（确保ASR重启）
                                viewModelScope.launch {
                                    kotlinx.coroutines.delay(1000) // 给用户时间看到错误信息
                                    if (_callState.value is VoiceCallState.Error) {
                                        Log.d(TAG, "sendMessage错误状态自动恢复到用户说话状态")
                                        onUserSpeaking()
                                    }
                                }
                            }
                        }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "发送消息异常: ${e.message}", e)
                _callState.value = VoiceCallState.Error("获取回复失败，请重试")
                
                // 延迟后自动恢复到用户说话状态（确保ASR重启）
                viewModelScope.launch {
                    kotlinx.coroutines.delay(1000) // 给用户时间看到错误信息
                    if (_callState.value is VoiceCallState.Error) {
                        Log.d(TAG, "sendMessage异常处理后自动恢复到用户说话状态")
                        onUserSpeaking()
                    }
                }
            }
        }
    }
    
    /**
     * 播放音频文件 - 已废弃，现在使用实时TTS
     * @deprecated 使用实时TTS服务代替文件播放方式
     */
    @Deprecated("使用实时TTS代替文件播放方式")
    private fun playAudioFile(audioFile: File) {
        Log.w(TAG, "playAudioFile方法已废弃，应使用实时TTS服务")
        // 该方法已不再使用，保留仅为兼容性
    }
    
    /**
     * 切换静音状态
     * @param forceMute 可选参数，如果提供，则强制设置为指定的静音状态：true=静音，false=非静音
     * @param isUserInitiated 是否是用户主动静音，默认为false
     */
    fun toggleMute(forceMute: Boolean? = null, isUserInitiated: Boolean = false) {
        Log.d(
            TAG,
            "🔧 toggleMute调用: forceMute=$forceMute, isUserInitiated=$isUserInitiated, 当前状态=${_callState.value}"
        )
        
        // 如果在AI回答中且不是强制设置，则特殊处理
        if (_callState.value is VoiceCallState.AIAnswering) {
            if (forceMute == null && !isUserInitiated) {
                return // AI回答时不允许非用户主动切换静音
            }
            // 用户在AI回答时点击静音按钮，更新isUserMuted状态
            val aiState = _callState.value as VoiceCallState.AIAnswering
            val newMuteState = forceMute ?: !aiState.isUserMuted
            _callState.value = VoiceCallState.AIAnswering(aiState.text, isUserMuted = newMuteState)
            
            // 如果设置为静音，确保停止ASR
            if (newMuteState) {
                viewModelScope.launch {
                    Log.d(TAG, "AI回答期间用户静音，停止ASR")
                    realtimeVoiceService.stopRecognition()
                }
            }
            return
        }
        
        when {
            // 强制设置为静音
            forceMute == true -> {
                Log.d(TAG, "🔧 强制设置为静音")
                _callState.value = VoiceCallState.Muted
            }
            // 强制设置为非静音
            forceMute == false -> {
                Log.d(TAG, "🔧 强制设置为非静音，切换到UserSpeaking")
                _callState.value = VoiceCallState.UserSpeaking
                onUserSpeaking()
            }
            // 普通切换
            _callState.value is VoiceCallState.Muted -> {
                // 取消静音
                Log.d(TAG, "🔧 从静音切换到UserSpeaking")
                _callState.value = VoiceCallState.UserSpeaking
                onUserSpeaking()
            }
            
            else -> {
                // 设置静音
                Log.d(TAG, "🔧 设置为静音")
                _callState.value = VoiceCallState.Muted
                // 停止ASR
                viewModelScope.launch {
                    Log.d(TAG, "用户静音，停止ASR")
                    realtimeVoiceService.stopRecognition()
                }
            }
        }
    }
    
    /**
     * 中断AI的回答
     */
    fun interruptAIResponse() {
        viewModelScope.launch {
            Log.d(TAG, "🔥 用户点击打断按钮，立即停止TTS")
            
            // 🔧 设置打断状态
            isInterrupted.set(true)
            
            // 🔧 清空文本缓冲区，停止累积文本
            bufferLock.withLock {
                textBuffer.clear()
                Log.d(TAG, "🔥 清空文本缓冲区")
            }
            
            // 停止当前的TTS合成和播放
            realtimeVoiceService.stopSynthesis()
            
            // 立即回到用户说话状态，确保ASR重启
            _callState.value = VoiceCallState.UserSpeaking
            
            // 延迟后再次确认状态（防止状态竞争）
            kotlinx.coroutines.delay(200)
            if (_callState.value is VoiceCallState.UserSpeaking) {
                Log.d(TAG, "中断AI回答后确认ASR状态")
                onUserSpeaking()
            }
        }
    }
    
    /**
     * 中断处理（用于按钮回调）
     */
    fun onInterrupt() {
        interruptAIResponse()
    }
    
    /**
     * 结束通话
     */
    fun onEndCall() {
        viewModelScope.launch {
            // 停止所有TTS相关操作
            realtimeVoiceService.stopRecognition()
            realtimeVoiceService.stopSynthesis()
            
            // 设置为静音状态
            _callState.value = VoiceCallState.Muted
        }
    }
    
    /**
     * 静音/取消静音
     */
    fun onMuteToggle() {
        when (_callState.value) {
            is VoiceCallState.Muted -> {
                _callState.value = VoiceCallState.UserSpeaking
            }
            
            else -> {
                viewModelScope.launch {
                    // 停止当前操作
                    realtimeVoiceService.stopRecognition()
                    realtimeVoiceService.stopSynthesis()
                    _callState.value = VoiceCallState.Muted
                }
            }
        }
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        viewModelScope.launch {
            // 强制停止ASR和TTS
            Log.d(TAG, "强制停止ASR和TTS服务")
            realtimeVoiceService.stopRecognition()
            realtimeVoiceService.stopSynthesis()
            
            // 释放实时TTS服务
            realtimeVoiceService.release()
        }
        
        // 停止传统语音播放（兼容性）
        speechRepository.stopAudio()
        speechRepository.releaseMediaPlayer()
    }
    
    override fun onCleared() {
        super.onCleared()
        cleanup()
    }
    
    // 🔧 流式TTS相关方法
    
    // 🔧 新增：文本累积缓冲区，避免单字符发送导致TTS延迟
    private val textBuffer = StringBuilder()
    private val bufferLock = Mutex()
    
    // 🔧 新增：打断状态标志
    private val isInterrupted = AtomicBoolean(false)
    
    /**
     * 处理完整句子 - 流式TTS，累积文本后发送
     */
    private fun processCompleteSentence(sentence: String) {
        // 🔧 检查是否已被打断
        if (isInterrupted.get()) {
            Log.d(TAG, "🔥 检测到打断状态，忽略文本处理: '$sentence'")
            return
        }
        
        val trimmedSentence = sentence.trim()
        Log.d(TAG, "🔥 收到文本片段: '$trimmedSentence' (长度: ${trimmedSentence.length})")
        
        if (trimmedSentence.isEmpty()) {
            Log.d(TAG, "忽略空内容")
            return
        }
        
        // 🔧 累积文本策略：将文本累积到缓冲区
        viewModelScope.launch {
            bufferLock.withLock {
                // 🔧 再次检查打断状态（双重保险）
                if (isInterrupted.get()) {
                    Log.d(TAG, "🔥 缓冲区检查：检测到打断状态，忽略文本累积")
                    return@withLock
                }
                
                textBuffer.append(trimmedSentence)
                
                // 当累积的文本达到一定长度或包含句号时，发送给TTS
                val currentText = textBuffer.toString()
                val shouldSend = currentText.length >= 3 || // 至少3个字符
                                currentText.contains("。") || // 包含句号
                                currentText.contains("！") || // 包含感叹号
                                currentText.contains("？") || // 包含问号
                                currentText.contains("，")    // 包含逗号
                
                if (shouldSend) {
                    Log.d(TAG, "🔥 发送累积文本给TTS: '$currentText' (长度: ${currentText.length})")
                    sendToStreamingTTS(currentText)
                    textBuffer.clear() // 清空缓冲区
                } else {
                    Log.d(TAG, "文本累积中: '$currentText' (长度: ${currentText.length})")
                }
            }
        }
    }
    
    /**
     * 发送文本给流式TTS会话
     */
    private fun sendToStreamingTTS(text: String) {
        viewModelScope.launch {
            try {
                Log.d(TAG, "发送文本给流式TTS: $text")
                
                // 🔧 混合策略：直接发送文本，TTS会话应该在收到第一条数据时已启动
                val result = realtimeVoiceService.processStreamingText(text)
                
                result.fold(
                    onSuccess = {
                        Log.d(TAG, "流式TTS处理文本成功")
                    },
                    onFailure = { error ->
                        Log.e(TAG, "流式TTS处理文本失败: ${error.message}")
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "发送文本给流式TTS出错: ${e.message}", e)
            }
        }
    }
    
    /**
     * 启动流式TTS会话
     */
    private fun startStreamingTTS() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "启动流式TTS会话")
                activeTtsCount.set(true)
                
                val result = realtimeVoiceService.startStreamingSynthesis()
                
                result.fold(
                    onSuccess = {
                        Log.d(TAG, "流式TTS会话启动成功，等待文本输入")
                    },
                    onFailure = { error ->
                        Log.e(TAG, "启动流式TTS会话失败: ${error.message}")
                        activeTtsCount.set(false)
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "启动流式TTS会话出错: ${e.message}", e)
                activeTtsCount.set(false)
            }
        }
    }
    
    /**
     * 停止流式TTS会话
     */
    private fun stopStreamingTTS() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "停止流式TTS会话")
                val result = realtimeVoiceService.stopStreamingSynthesis()
                
                result.fold(
                    onSuccess = {
                        Log.d(TAG, "流式TTS会话停止成功")
                        activeTtsCount.set(false)
                    },
                    onFailure = { error ->
                        Log.e(TAG, "停止流式TTS会话失败: ${error.message}")
                        activeTtsCount.set(false)
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "停止流式TTS会话出错: ${e.message}", e)
                activeTtsCount.set(false)
            }
        }
    }
    
    /**
     * 检查是否是有效的句子（用于TTS播放）
     */
    private fun isValidSentence(sentence: String): Boolean {
        if (sentence.isBlank()) {
            return false
        }
        
        // 🔧 修复：放宽验证条件，只检查是否包含有意义的字符
        val hasValidContent = sentence.any { char ->
            char.isLetterOrDigit() || char.code >= 0x4E00 && char.code <= 0x9FFF // 中文字符范围
        }
        
        if (!hasValidContent) {
            Log.d(TAG, "过滤无效句子（仅包含标点符号）: '$sentence'")
            return false
        }
        
        // 🔧 修复：降低最小长度要求，只要有1个有效字符就播放
        Log.d(TAG, "有效句子: '$sentence'")
        return true
    }
    
    /**
     * 流式TTS播放完成回调
     */
    private fun onStreamingTtsComplete() {
        Log.d(TAG, "流式TTS播放完成，准备重启ASR")
        activeTtsCount.set(false)
        
        // 检查用户静音状态
        val currentState = _callState.value
        val userMuted = when (currentState) {
            is VoiceCallState.Muted -> true
            is VoiceCallState.AIAnswering -> currentState.isUserMuted
            else -> false
        }
        
        Log.d(TAG, "当前状态: $currentState, 用户静音: $userMuted")
        
        // 根据用户静音状态决定下一步
        if (!userMuted) {
            Log.d(TAG, "用户未静音，重启ASR到用户说话状态")
            // 延迟一下确保TTS完全停止
            viewModelScope.launch {
                kotlinx.coroutines.delay(300)
                Log.d(TAG, "延迟后重启ASR")
                onUserSpeaking()
            }
        } else {
            Log.d(TAG, "用户已静音，设置为静音状态")
            _callState.value = VoiceCallState.Muted
        }
    }
    
    /**
     * 标记流式响应完成
     */
    private fun markStreamingComplete() {
        Log.d(TAG, "标记流式响应完成，停止流式TTS会话")
        isStreamingComplete.set(true)
        stopStreamingTTS()
    }


}
