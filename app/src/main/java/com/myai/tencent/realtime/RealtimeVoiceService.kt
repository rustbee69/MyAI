package com.myai.tencent.realtime

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 实时语音状态
 */
sealed class RealtimeVoiceState {
    object Idle : RealtimeVoiceState()
    object Recognizing : RealtimeVoiceState()
    data class RecognitionCompleted(val text: String) : RealtimeVoiceState()
    object Synthesizing : RealtimeVoiceState()
    object Playing : RealtimeVoiceState()
    data class Error(val message: String) : RealtimeVoiceState()
}

/**
 * 实时语音事件
 */
sealed class RealtimeVoiceEvent {
    data class AudioData(val data: ByteArray, val isComplete: Boolean = false) : RealtimeVoiceEvent()
    data class RecognitionResult(val text: String, val isFinal: Boolean = false) : RealtimeVoiceEvent()
    data class TTSResult(val audioData: ByteArray, val isComplete: Boolean = false) : RealtimeVoiceEvent()
    data class Error(val message: String, val code: Int? = null) : RealtimeVoiceEvent()
}

/**
 * 实时语音服务接口
 */
interface RealtimeVoiceService {
    
    /**
     * 初始化服务
     */
    suspend fun initialize(): Result<Unit>
    
    /**
     * 开始语音识别
     */
    suspend fun startRecognition(): Result<Unit>
    
    /**
     * 停止语音识别
     */
    suspend fun stopRecognition(): Result<Unit>
    
    /**
     * 启动流式语音合成会话
     */
    suspend fun startStreamingSynthesis(): Result<Unit>
    
    /**
     * 向流式语音合成发送文本
     * @param text 要合成的文字片段
     */
    suspend fun processStreamingText(text: String): Result<Unit>
    
    /**
     * 停止流式语音合成会话
     */
    suspend fun stopStreamingSynthesis(): Result<Unit>
    
    /**
     * 停止语音合成
     */
    suspend fun stopSynthesis(): Result<Unit>
    
    /**
     * 观察状态变化
     */
    fun observeState(): StateFlow<RealtimeVoiceState>
    
    /**
     * 观察事件流
     */
    fun observeEvents(): Flow<RealtimeVoiceEvent>
    
    /**
     * 释放资源
     */
    suspend fun release()
    
    /**
     * 检查是否已初始化
     */
    fun isInitialized(): Boolean
}
