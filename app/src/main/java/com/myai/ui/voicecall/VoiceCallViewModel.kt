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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * 语音通话ViewModel
 */
class VoiceCallViewModel(
    private val conversationRepository: ConversationRepository,
    private val speechRepository: SpeechRepository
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
     * 设置录音状态
     */
    fun onStartRecording() {
        if (_callState.value is VoiceCallState.Muted) {
            return
        }
        
        _callState.value = VoiceCallState.UserSpeaking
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
     * 语音转文字
     */
    /**
     * 语音转文字
     */
    suspend fun transcribeSpeech(audioFile: File, prompt: String?): Result<String> {
        Log.d(TAG, "开始语音转文字: ${audioFile.name}")
        return speechRepository.transcribeSpeech(audioFile, prompt)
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
                                
                                // 文字转语音并播放
                                playAIResponse(finalContent)
                                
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
                                onUserSpeaking()
                            }
                        }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "发送消息异常: ${e.message}", e)
                _callState.value = VoiceCallState.Error("获取回复失败，请重试")
                onUserSpeaking() // 切换到用户说话状态
            }
        }
    }
    
    /**
     * 播放AI回复的语音
     */
    private suspend fun playAIResponse(text: String) {
        Log.d(TAG, "开始语音合成并播放: $text")
        
        try {
            // 先只获取音频文件，不播放
            speechRepository.textToSpeech(text, this.appContext, "alloy").fold(
                onSuccess = { audioFile ->
                    // 获取音频文件成功，现在开始播放
                    Log.d(TAG, "语音合成成功，准备播放音频文件: ${audioFile.absolutePath}")
                    
                    // 调用播放方法
                    playAudioFile(audioFile)
                },
                onFailure = { error ->
                    Log.e(TAG, "语音合成失败: ${error.message}")
                    _callState.value = VoiceCallState.Error("语音合成失败，请重试")
                    onUserSpeaking()
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "语音合成过程出错: ${e.message}")
            _callState.value = VoiceCallState.Error("语音合成失败，请重试")
            onUserSpeaking()
        }
    }
    
    /**
     * 播放音频文件
     */
    private fun playAudioFile(audioFile: File) {
        // 采用SpeechRepository的播放方法
        speechRepository.playAudio(
            audioFilePath = audioFile.absolutePath,
            onStart = {
                Log.d(TAG, "开始播放AI回复")
            },
            onComplete = {
                Log.d(TAG, "AI回复播放完成")
                
                // 检查当前状态是否是AIAnswering且用户主动静音
                val isUserMuted = if (_callState.value is VoiceCallState.AIAnswering) {
                    (_callState.value as VoiceCallState.AIAnswering).isUserMuted
                } else {
                    false
                }
                
                if (isUserMuted) {
                    // 如果用户主动静音，保持静音状态
                    Log.d(TAG, "用户主动静音，AI回答后保持静音状态")
                    _callState.value = VoiceCallState.Muted
                } else {
                    // 用户未静音，回到用户说话状态
                    _callState.value = VoiceCallState.UserSpeaking
                    onUserSpeaking()
                }
            },
            onError = { error ->
                Log.e(TAG, "播放AI回复失败: $error")
                _callState.value = VoiceCallState.Error("语音播放失败，请重试")
                onUserSpeaking()
            }
        )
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
                // 录音在Coordinator中停止
            }
        }
    }
    
    /**
     * 中断AI的回答
     */
    fun interruptAIResponse() {
        if (_callState.value is VoiceCallState.AIAnswering) {
            // 停止语音播放
            speechRepository.stopAudio()
            
            // 回到用户说话状态
            _callState.value = VoiceCallState.UserSpeaking
            onUserSpeaking()
        }
    }
    
    /**
     * 清理资源
     */
    fun cleanup() {
        // 停止语音播放
        speechRepository.stopAudio()
        
        // 释放资源
        speechRepository.releaseMediaPlayer()
    }
    
    override fun onCleared() {
        super.onCleared()
        cleanup()
    }
}
