package com.myai.ui.voicecall

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresPermission
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Message
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.SpeechRepository
import com.myai.tencent.realtime.RealtimeVoiceService
import com.myai.tencent.realtime.RealtimeVoiceState

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * 语音通话ViewModel - 集成腾讯实时TTS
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
    
    /**
     * 获取当前状态
     */
    fun getCurrentState(): VoiceCallState {
        return _callState.value
    }
    
    
    // 当前会话ID
    private var conversationId: String? = null
    
    // 初始化
    init {
        // 初始化实时TTS服务
        viewModelScope.launch {
            realtimeVoiceService.initialize()
        }
        
        // 监听实时TTS状态
        viewModelScope.launch {
            realtimeVoiceService.observeState().collectLatest { ttsState ->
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
                                // AI播放完成，根据用户静音状态决定下一步
                                val isUserMuted = currentState.isUserMuted
                                
                                if (isUserMuted) {
                                    _callState.value = VoiceCallState.Muted
                                } else {
                                    // TTS播放完成，重新启动用户说话状态
                                    Log.d(TAG, "TTS播放完成，切换到用户说话状态")
                                    _callState.value = VoiceCallState.UserSpeaking
                                    // 注意：不在这里直接启动ASR，让Coordinator处理
                                }
                            }
                            is VoiceCallState.UserSpeaking -> {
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
        
        createConversation()
        
        // 监听通话状态变化并更新UI状态
        viewModelScope.launch {
            callState.collectLatest { state ->
                // 无论什么状态，都使用Success包装，不再使用Error状态
                _uiState.value = VoiceCallUiState.Success(state)
                
                // 对于Error状态，显示Toast提示
                if (state is VoiceCallState.Error) {
                    Toast.makeText(appContext, state.message, Toast.LENGTH_SHORT).show()
                }
            }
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
                
                val convId = conversationId
                if (convId == null) {
                    Log.e(TAG, "❌ conversationId为空，无法发送消息")
                    return@launch
                }
                
                Log.d(TAG, "✅ conversationId: $convId，准备发送消息给AI接口")
                
                // 切换到加载状态
                _callState.value = VoiceCallState.Loading
                
                // 用于收集助手的回复内容
                val assistantContent = StringBuilder()
                var assistantMessageId: String? = null
                
                Log.d(TAG, "🚀 调用 conversationRepository.sendMessageWithEventSource")
                // 发送消息并收集流式响应
                conversationRepository.sendMessageWithEventSource(
                    convId,
                    content = recognizedText,
                    streamOutput = false,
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
                                // 更新助手消息ID
                                if (event.id != null) {
                                    assistantMessageId = event.id
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                                // 收到内容片段
                                event.content?.let { content ->
                                    assistantContent.append(content)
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
                                
                                // 使用实时TTS合成并播放
                                viewModelScope.launch {
                                    playAIResponseWithRealtimeTTS(finalContent, userMuted)
                                }
                                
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
     * 创建新的会话
     */
    private fun createConversation() {
        viewModelScope.launch {
            _uiState.value = VoiceCallUiState.Loading
            
            val result = conversationRepository.createConversation(
                "Voice Chat ${
                    UUID.randomUUID().toString().substring(0, 8)
                }"
            )
            if (result.isSuccess) {
                conversationId = result.getOrNull()?.id
                // 不自动切换状态，保持当前状态
                // 只有在权限被授予时才会通过Coordinator切换到UserSpeaking
                _uiState.value = VoiceCallUiState.Success(_callState.value)
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Failed to create conversation"
                // 显示Toast提示错误
                Toast.makeText(appContext, errorMsg, Toast.LENGTH_SHORT).show()
                // 仍然使用Success状态，不再使用Error状态
                _uiState.value = VoiceCallUiState.Success(_callState.value)
            }
        }
    }
    
    /**
     * 开始语音识别
     */
    fun onStartRecording() {
        if (_callState.value is VoiceCallState.Muted) {
            Log.d(TAG, "当前处于静音状态，不启动ASR")
            return
        }
        
        viewModelScope.launch {
            Log.d(TAG, "ViewModel请求启动ASR")
            val result = realtimeVoiceService.startRecognition()
            if (result.isFailure) {
                Log.e(TAG, "ViewModel启动ASR失败: ${result.exceptionOrNull()?.message}")
                _callState.value = VoiceCallState.Error("开始录音失败: ${result.exceptionOrNull()?.message}")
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
    @Deprecated("使用实时ASR代替文件上传方式", ReplaceWith("realtimeVoiceService.startRecognition()"))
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
                    streamOutput = false,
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
                                // 更新助手消息ID
                                if (event.id != null) {
                                    assistantMessageId = event.id
                                }
                            }
                            
                            MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                                // 收到内容片段
                                event.content?.let { content ->
                                    assistantContent.append(content)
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
                                
                                // 使用实时TTS合成并播放
                                viewModelScope.launch {
                                    playAIResponseWithRealtimeTTS(finalContent, userMuted)
                                }
                                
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
     * 使用实时TTS播放AI回复
     */
    private suspend fun playAIResponseWithRealtimeTTS(text: String, isUserMuted: Boolean) {
        Log.d(TAG, "使用实时TTS合成并播放: $text")
        
        try {
            // 🔧 确保ASR已停止（识别完成时应该已经停止了）
            Log.d(TAG, "TTS开始前确认ASR停止状态")
            onStopRecording()
            
            Log.d(TAG, "开始TTS播放")
            
            // 使用实时TTS服务合成并播放
            val result = realtimeVoiceService.synthesizeAndPlay(text)
            
            result.fold(
                onSuccess = {
                    Log.d(TAG, "实时TTS开始成功")
                    // TTS状态监听会自动处理状态变化
                },
                onFailure = { error ->
                    Log.e(TAG, "实时TTS失败: ${error.message}")
                    _callState.value = VoiceCallState.Error("语音合成失败，请重试")
                    
                    // 根据用户静音状态决定下一步
                    if (isUserMuted) {
                        _callState.value = VoiceCallState.Muted
                    } else {
                        onUserSpeaking()
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "实时TTS过程出错: ${e.message}")
            _callState.value = VoiceCallState.Error("语音合成失败，请重试")
            
            // 根据用户静音状态决定下一步
            if (isUserMuted) {
                _callState.value = VoiceCallState.Muted
            } else {
                onUserSpeaking()
            }
        }
    }

    /**
     * 播放AI回复的语音 - 已废弃，现在使用实时TTS
     * @deprecated 使用 playAIResponseWithRealtimeTTS() 代替
     */
    @Deprecated("使用实时TTS代替文件生成方式", ReplaceWith("playAIResponseWithRealtimeTTS()"))
    private suspend fun playAIResponse(text: String) {
        Log.w(TAG, "playAIResponse方法已废弃，应使用实时TTS服务")
        
        // 为了向后兼容，暂时调用实时TTS
        playAIResponseWithRealtimeTTS(text, false)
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
                _callState.value = VoiceCallState.Muted
            }
            // 强制设置为非静音
            forceMute == false -> {
                _callState.value = VoiceCallState.UserSpeaking
                onUserSpeaking()
            }
            // 普通切换
            _callState.value is VoiceCallState.Muted -> {
                // 取消静音
                _callState.value = VoiceCallState.UserSpeaking
                onUserSpeaking()
            }
            
            else -> {
                // 设置静音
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
}
