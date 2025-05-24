package com.myai.ui.voicecall

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Message
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.SpeechRepository
import com.myai.ui.conversation.VoiceRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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
    
    private val TAG = "VoiceCallViewModel"
    
    // 通话状态
    private val _callState = MutableStateFlow<VoiceCallState>(VoiceCallState.UserSpeaking)
    val callState: StateFlow<VoiceCallState> = _callState.asStateFlow()
    
    // 当前会话ID
    private var conversationId: String? = null
    
    // 语音录制器
    private var voiceRecorder: VoiceRecorder? = null
    
    // 当前动画状态
    private val _indicatorMode = MutableStateFlow(IndicatorMode.DOTS)
    val indicatorMode: StateFlow<IndicatorMode> = _indicatorMode.asStateFlow()
    
    // 初始化
    init {
        createConversation()
    }
    
    /**
     * 设置ViewModel的Context
     */
    fun setViewModelContext(context: Context) {
        if (voiceRecorder == null) {
            voiceRecorder = VoiceRecorder(context)
        }
    }
    
    /**
     * 创建新会话
     */
    private fun createConversation() {
        viewModelScope.launch {
            conversationRepository.createConversation("语音通话").fold(
                onSuccess = { conversation ->
                    conversationId = conversation.id
                    Log.d(TAG, "创建会话成功，ID: $conversationId")
                },
                onFailure = { e ->
                    Log.e(TAG, "创建会话失败: ${e.message}", e)
                    _callState.value = VoiceCallState.Error("创建会话失败，请重试")
                }
            )
        }
    }
    
    /**
     * 开始录音并监听用户语音输入
     */
    fun startListening() {
        if (_callState.value is VoiceCallState.Muted) {
            return
        }
        
        _callState.value = VoiceCallState.UserSpeaking
        _indicatorMode.value = IndicatorMode.DOTS
        
        viewModelScope.launch {
            try {
                voiceRecorder?.startRecording()?.collectLatest { amplitude ->
                    // 当振幅超过阈值时，显示波浪动画
                    if (amplitude > 10) {
                        _indicatorMode.value = IndicatorMode.DOTS_WAVE
                    } else {
                        _indicatorMode.value = IndicatorMode.DOTS
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "录音异常: ${e.message}", e)
                _callState.value = VoiceCallState.Error("录音异常: ${e.message}")
            }
        }
    }
    
    /**
     * 停止录音并处理语音输入
     */
    fun stopListening(context: Context) {
        viewModelScope.launch {
            _callState.value = VoiceCallState.Loading
            
            try {
                val audioFile = voiceRecorder?.stopRecording()
                if (audioFile != null && audioFile.exists()) {
                    // 语音转文字
                    processAudioFile(audioFile, context)
                } else {
                    Log.d(TAG, "录音文件为空")
                    startListening() // 重新开始监听
                }
            } catch (e: Exception) {
                Log.e(TAG, "停止录音异常: ${e.message}", e)
                _callState.value = VoiceCallState.Error("处理语音输入失败")
                startListening() // 出错后重新开始监听
            }
        }
    }
    
    /**
     * 处理录音文件 - 语音转文字并发送消息
     */
    private suspend fun processAudioFile(audioFile: File, context: Context) {
        // 提取最近对话作为提示词，帮助语音识别
        val prompt = null // 暂不实现提示词功能
        
        speechRepository.transcribeSpeech(audioFile, prompt = prompt)
            .fold(
                onSuccess = { text ->
                    if (text.isNotBlank()) {
                        Log.d(TAG, "语音转文字成功: $text")
                        
                        // 发送用户消息
                        sendUserMessage(text, context)
                    } else {
                        Log.d(TAG, "语音转文字结果为空")
                        _callState.value = VoiceCallState.UserSpeaking
                        startListening()
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "语音转文字失败: ${error.message}")
                    _callState.value = VoiceCallState.Error("语音识别失败，请重试")
                    startListening()
                }
            )
        
        // 删除临时文件
        audioFile.delete()
    }
    
    /**
     * 发送用户消息并获取AI回复
     */
    private fun sendUserMessage(content: String, context: Context) {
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
                conversationRepository.sendMessage(convId, content)
                    .collect { event ->
                        when (event.type) {
                            MessageEventType.USER_MESSAGE -> {
                                // 用户消息确认，不需要特殊处理
                                Log.d(TAG, "用户消息确认: ${event.id}")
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
                                    _callState.value = VoiceCallState.AIAnswering(assistantContent.toString())
                                }
                            }
                            MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
                                // 助手消息完成
                                val finalContent = event.content ?: assistantContent.toString()
                                
                                // 更新最终消息内容
                                _callState.value = VoiceCallState.AIAnswering(finalContent)
                                
                                // 文字转语音并播放
                                playAIResponse(finalContent, context)
                                
                                // 重置状态
                                assistantContent.clear()
                                assistantMessageId = null
                                
                                Log.d(TAG, "消息发送成功并接收到完整响应")
                            }
                            MessageEventType.DONE -> {
                                // 响应结束事件
                                Log.d(TAG, "收到DONE事件，消息流结束")
                            }
                            //MessageEventType.ERROR -> {
                            //    // 错误事件
                            //    val errorMessage = event.content ?: "发生错误，请重试"
                            //    Log.e(TAG, "消息事件错误: $errorMessage")
                            //    _callState.value = VoiceCallState.Error(errorMessage)
                            //    startListening()
                            //}
                        }
                    }
            } catch (e: Exception) {
                Log.e(TAG, "发送消息异常: ${e.message}", e)
                _callState.value = VoiceCallState.Error("获取回复失败，请重试")
                startListening()
            }
        }
    }
    
    /**
     * 播放AI回复的语音
     */
    private suspend fun playAIResponse(text: String, context: Context) {
        speechRepository.textToSpeechAndPlay(
            text = text,
            context = context,
            voice = "alloy", // 默认使用alloy语音
            onStart = {
                Log.d(TAG, "开始播放AI回复")
            },
            onComplete = {
                Log.d(TAG, "AI回复播放完成")
                // 回到用户说话状态
                _callState.value = VoiceCallState.UserSpeaking
                startListening()
            },
            onError = { error ->
                Log.e(TAG, "播放AI回复失败: $error")
                _callState.value = VoiceCallState.Error("语音播放失败，请重试")
                startListening()
            }
        )
    }
    
    /**
     * 切换静音状态
     */
    fun toggleMute() {
        if (_callState.value is VoiceCallState.AIAnswering) {
            return // AI回答时不允许切换静音
        }
        
        if (_callState.value is VoiceCallState.Muted) {
            // 取消静音
            _callState.value = VoiceCallState.UserSpeaking
            startListening()
        } else {
            // 设置静音
            _callState.value = VoiceCallState.Muted
            
            // 停止录音
            viewModelScope.launch {
                try {
                    voiceRecorder?.stopRecording()
                } catch (e: Exception) {
                    Log.e(TAG, "停止录音异常: ${e.message}", e)
                }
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
            startListening()
        }
    }
    
    /**
     * 结束通话
     */
    fun endCall() {
        // 停止录音
        viewModelScope.launch {
            try {
                voiceRecorder?.stopRecording()
            } catch (e: Exception) {
                Log.e(TAG, "停止录音异常: ${e.message}", e)
            }
        }
        
        // 停止语音播放
        speechRepository.stopAudio()
        
        // 释放资源
        speechRepository.releaseMediaPlayer()
    }
    
    override fun onCleared() {
        super.onCleared()
        endCall()
    }
}
