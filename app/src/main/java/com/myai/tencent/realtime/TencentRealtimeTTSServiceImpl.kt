package com.myai.tencent.realtime

import android.content.Context
import android.util.Log
import com.tencent.cloud.stream.tts.FlowingSpeechSynthesizer
import com.tencent.cloud.stream.tts.FlowingSpeechSynthesizerListener
import com.tencent.cloud.stream.tts.FlowingSpeechSynthesizerRequest
import com.tencent.cloud.stream.tts.SpeechSynthesizerResponse
import com.tencent.cloud.stream.tts.core.ws.Credential
import com.tencent.cloud.stream.tts.core.ws.SpeechClient
import com.tencent.aai.AAIClient
import com.tencent.aai.audio.data.AudioRecordDataSource
import com.tencent.aai.auth.LocalCredentialProvider
import com.tencent.aai.exception.ClientException
import com.tencent.aai.exception.ServerException
import com.tencent.aai.listener.AudioRecognizeResultListener
import com.tencent.aai.listener.AudioRecognizeStateListener
import com.tencent.aai.model.AudioRecognizeConfiguration
import com.tencent.aai.model.AudioRecognizeRequest
import com.tencent.aai.model.AudioRecognizeResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 腾讯流式TTS和ASR服务实现
 * 
 * 功能状态:
 * - TTS合成: ✅ 已实现 (使用腾讯云流式TTS SDK)
 * - 语音识别: ✅ 已实现 (使用腾讯云实时ASR SDK)
 * 
 * 已完成的功能:
 * - 完整的流式TTS配置和认证
 * - 流式文本处理和音频播放
 * - 完整的ASR配置和认证
 * - 实时语音识别和结果回调
 * - 状态管理和错误处理
 * - 资源管理和清理
 * - 权限管理 (RECORD_AUDIO, INTERNET, ACCESS_NETWORK_STATE)
 * 
 * SDK版本: 
 * - TTS: v2.0.14-20250630-38abef8 (流式TTS)
 * - ASR: realtime-release
 * 
 * 使用说明:
 * 1. 在配置文件中设置正确的腾讯云密钥
 * 2. 确保应用有录音权限
 * 3. 调用 initialize() 初始化服务
 * 4. 使用 startRecognition()/stopRecognition() 进行语音识别
 * 5. 使用 synthesizeAndPlay() 进行语音合成播放
 * 6. 使用 release() 释放资源
 */
class TencentRealtimeTTSServiceImpl(
    private val context: Context,
    private val audioPlayer: RealtimeAudioPlayer
) : RealtimeVoiceService {
    
    companion object {
        private const val TAG = "TencentStreamTTS"
        private val speechClient = SpeechClient()
    }
    
    private val _stateFlow = MutableStateFlow<RealtimeVoiceState>(RealtimeVoiceState.Idle)
    private val isInitialized = AtomicBoolean(false)
    private val isSynthesizing = AtomicBoolean(false)
    private val isRecognizing = AtomicBoolean(false)
    private var aaiClient: AAIClient? = null
    
    // 🔧 真正的流式TTS会话管理
    private var streamingSynthesizer: FlowingSpeechSynthesizer? = null
    private val isStreamingSessionActive = AtomicBoolean(false)
    private val activeTtsCount = AtomicBoolean(false)
    
    // 用于保存当前识别的最新文本
    private var currentRecognizedText: String = ""
    
    // 用于跟踪用户是否主动停止了ASR（防止自动重启）
    private val isUserStoppedASR = AtomicBoolean(false)
    
    // 🔧 防止重复处理识别结果的标志
    private val hasProcessedResult = AtomicBoolean(false)
    
    override suspend fun startRecognition(): Result<Unit> {
        return try {
            // 🔧 严格检查：如果已经在识别中，直接返回成功，不重复启动
            if (isRecognizing.get()) {
                Log.w(TAG, "ASR已在运行中，忽略重复启动请求")
                return Result.success(Unit)
            }
            
            Log.d(TAG, "开始实时语音识别")
            isRecognizing.set(true)
            isUserStoppedASR.set(false) // 清除用户停止标志
            hasProcessedResult.set(false) // 🔧 重置处理标志
            currentRecognizedText = "" // 重置当前识别文本
            _stateFlow.value = RealtimeVoiceState.Recognizing
            
            // 检查是否已初始化
            val client = aaiClient
            if (client == null) {
                val error = "ASR客户端未初始化，请先调用initialize()"
                Log.e(TAG, error)
                isRecognizing.set(false)
                _stateFlow.value = RealtimeVoiceState.Error(error)
                return Result.failure(Exception(error))
            }
            
            // 在后台线程中开始识别
            Thread {
                try {
                     //🔧 增加短暂延迟，确保之前的AudioRecord完全释放
                    //Thread.sleep(100)
                    
                    Log.d(TAG, "使用已初始化的AAIClient开始识别")
                    
                    // 构建语音识别请求
                    val audioRecognizeRequest = AudioRecognizeRequest.Builder()
                        .pcmAudioDataSource(AudioRecordDataSource(TencentRealtimeASRConfig.SAVE_AUDIO_FILES))
                        .setEngineModelType(TencentRealtimeASRConfig.ENGINE_MODEL_TYPE)
                        .setFilterDirty(TencentRealtimeASRConfig.FILTER_DIRTY)
                        .setFilterModal(TencentRealtimeASRConfig.FILTER_MODAL)
                        .setFilterPunc(TencentRealtimeASRConfig.FILTER_PUNC)
                        .setConvert_num_mode(TencentRealtimeASRConfig.CONVERT_NUM_MODE)
                        .setNeedvad(TencentRealtimeASRConfig.NEED_VAD)
                        .setWordInfo(TencentRealtimeASRConfig.WORD_INFO)
                        .setNoiseThreshold(TencentRealtimeASRConfig.NOISE_THRESHOLD)
                        .setMaxSpeakTime(TencentRealtimeASRConfig.MAX_SPEAK_TIME)
                        .apply {
                            if (TencentRealtimeASRConfig.VAD_SILENCE_TIME > 0) {
                                setVadSilenceTime(TencentRealtimeASRConfig.VAD_SILENCE_TIME)
                            }
                        }
                        .build()
                    
                    // 创建结果监听器
                    val resultListener = object : AudioRecognizeResultListener {
                        override fun onSliceSuccess(
                            request: AudioRecognizeRequest?,
                            result: AudioRecognizeResult?,
                            seq: Int
                        ) {
                            result?.let {
                                Log.d(TAG, "ASR分片结果: seq=$seq, text=${it.text}")
                                // 分片结果是中间状态，会被持续修正，可用于实时显示
                                // 保存最新的分片结果作为当前文本
                                currentRecognizedText = it.text
                            }
                        }
                        
                        override fun onSegmentSuccess(
                            request: AudioRecognizeRequest?,
                            result: AudioRecognizeResult?,
                            seq: Int
                        ) {
                            result?.let {
                                Log.d(TAG, "ASR段落结果: seq=$seq, text=${it.text}")
                                // 段落结果是稳定状态，保存但不立即处理
                                // 等待最终的onSuccess回调来处理
                                currentRecognizedText = it.text
                                Log.d(TAG, "段落结果已保存，等待最终完成")
                            }
                        }
                        
                        override fun onSuccess(request: AudioRecognizeRequest?, result: String?) {
                            Log.d(TAG, "ASR识别最终完成: $result")
                            isRecognizing.set(false)
                            
                            // 🔧 如果已经处理过结果（比如静音检测触发），则跳过
                            if (hasProcessedResult.get()) {
                                Log.d(TAG, "识别结果已被处理过（静音检测触发），跳过最终处理")
                                currentRecognizedText = ""
                                return
                            }
                            
                            // 如果最终结果有内容，使用最终结果；否则使用保存的当前文本
                            val finalText = if (!result.isNullOrBlank()) {
                                result
                            } else {
                                currentRecognizedText
                            }
                            
                            if (finalText.isNotBlank()) {
                                Log.d(TAG, "最终识别完成，立即停止ASR并发送文本: $finalText")
                                
                                // 最终识别完成后确保ASR已停止
                                try {
                                    aaiClient?.stopAudioRecognize()
                                    isRecognizing.set(false)
                                    Log.d(TAG, "ASR已在最终完成时停止")
                                } catch (e: Exception) {
                                    Log.w(TAG, "停止ASR时出错", e)
                                }
                                
                                // 标记已处理，发送结果
                                hasProcessedResult.set(true)
                                _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(finalText)
                            } else {
                                Log.d(TAG, "识别完成但无有效文本")
                                
                                // 无效文本时也要确保ASR已停止
                                try {
                                    aaiClient?.stopAudioRecognize()
                                    isRecognizing.set(false)
                                    Log.d(TAG, "ASR已在无效文本时停止")
                                } catch (e: Exception) {
                                    Log.w(TAG, "停止ASR时出错", e)
                                }
                                
                                // 🔧 无效文本时发送Idle状态，让ViewModel决定是否重启ASR
                                _stateFlow.value = RealtimeVoiceState.Idle
                                Log.d(TAG, "无效文本，发送Idle状态，由ViewModel决定是否重启ASR")
                            }
                            
                            // 清空当前文本
                            currentRecognizedText = ""
                        }
                        
                        override fun onFailure(
                            request: AudioRecognizeRequest?,
                            clientException: ClientException?,
                            serverException: ServerException?,
                            response: String?
                        ) {
                            val errorMsg = clientException?.message
                                ?: serverException?.message
                                ?: response
                                ?: "ASR识别失败"
                            Log.e(TAG, "ASR识别失败: $errorMsg")
                            isRecognizing.set(false)
                            
                            // 🔧 ASR失败时发送错误状态，让ViewModel处理重启
                            _stateFlow.value = RealtimeVoiceState.Error("语音识别失败: $errorMsg")
                            Log.d(TAG, "ASR失败，发送错误状态，由ViewModel决定是否重启")
                        }
                    }
                    
                    // 创建状态监听器
                    val stateListener = object : AudioRecognizeStateListener {
                        override fun onStartRecord(request: AudioRecognizeRequest?) {
                            Log.d(TAG, "ASR开始录音")
                            _stateFlow.value = RealtimeVoiceState.Recognizing
                        }
                        
                        override fun onStopRecord(request: AudioRecognizeRequest?) {
                            Log.d(TAG, "ASR停止录音")
                            
                            // 🔧 关键修复：如果已经处理过结果，不要再发送状态变化
                            if (hasProcessedResult.get()) {
                                Log.d(TAG, "已处理过识别结果，不发送状态变化")
                                return
                            }
                            
                            // 只有在未处理结果时才设置为Recognizing状态
                            if (isRecognizing.get()) {
                                _stateFlow.value = RealtimeVoiceState.Recognizing
                            }
                        }
                        
                        override fun onVoiceVolume(request: AudioRecognizeRequest?, volume: Int) {
                            // 音量回调（已废弃）
                        }
                        
                        override fun onVoiceDb(volumeDb: Float) {
                            Log.v(TAG, "ASR音量: ${volumeDb}dB")
                        }
                        
                        override fun onNextAudioData(
                            audioDatas: ShortArray?,
                            readBufferLength: Int
                        ) {
                            // 音频数据回调，可用于保存录音文件
                        }
                        
                        override fun onSilentDetectTimeOut() {
                            Log.d(TAG, "ASR静音检测超时 - 当前文本: '$currentRecognizedText'")
                            
                            // 静音检测触发时立即停止ASR
                            try {
                                aaiClient?.stopAudioRecognize()
                                isRecognizing.set(false)
                                Log.d(TAG, "ASR已在静音检测时停止")
                            } catch (e: Exception) {
                                Log.w(TAG, "静音检测时停止ASR出错", e)
                            }
                            
                            // 如果有当前识别的内容，触发识别完成
                            if (currentRecognizedText.isNotBlank()) {
                                Log.d(TAG, "静音检测触发，立即停止ASR并发送当前文本: $currentRecognizedText")
                                
                                // 🔧 关键修复：设置已处理标志，防止onSuccess重复发送
                                hasProcessedResult.set(true)
                                _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(currentRecognizedText)
                                currentRecognizedText = "" // 清空当前文本
                            } else {
                                Log.d(TAG, "静音检测触发，但无有效文本")
                                // 🔧 无有效文本时发送Idle状态，让ViewModel决定是否重启ASR
                                _stateFlow.value = RealtimeVoiceState.Idle
                                currentRecognizedText = "" // 清空当前文本
                                Log.d(TAG, "静音检测无文本，发送Idle状态，由ViewModel决定是否重启ASR")
                            }
                        }
                    }
                    
                    // 构建识别配置
                    val audioRecognizeConfiguration = AudioRecognizeConfiguration.Builder()
                        .sliceTime(TencentRealtimeASRConfig.SLICE_TIME)
                        .setSilentDetectTimeOut(TencentRealtimeASRConfig.SILENT_DETECT_TIMEOUT)
                        .audioFlowSilenceTimeOut(TencentRealtimeASRConfig.AUDIO_FLOW_SILENCE_TIMEOUT)
                        .minVolumeCallbackTime(TencentRealtimeASRConfig.MIN_VOLUME_CALLBACK_TIME)
                        .isCompress(TencentRealtimeASRConfig.IS_COMPRESS)
                        .build()
                    
                    // 启动语音识别
                    Log.d(TAG, "启动ASR识别")
                    aaiClient?.startAudioRecognize(
                        audioRecognizeRequest,
                        resultListener,
                        stateListener,
                        audioRecognizeConfiguration
                    )
                    
                } catch (e: Exception) {
                    Log.e(TAG, "ASR初始化失败", e)
                    isRecognizing.set(false)
                    _stateFlow.value = RealtimeVoiceState.Error("语音识别初始化失败: ${e.message}")
                }
            }.start()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "启动语音识别失败", e)
            isRecognizing.set(false)
            _stateFlow.value = RealtimeVoiceState.Error("语音识别失败: ${e.message}")
            Result.failure(e)
        }
    }
    
    override suspend fun stopRecognition(): Result<Unit> {
        return try {
            Log.d(TAG, "停止语音识别")
            
            // 设置用户主动停止标志，防止自动重启
            isUserStoppedASR.set(true)
            
            if (!isRecognizing.get()) {
                Log.d(TAG, "ASR未在运行，无需停止")
                return Result.success(Unit)
            }
            
            // 🔧 彻底停止ASR识别，释放音频资源
            aaiClient?.let { client ->
                try {
                    // 先尝试正常停止
                    client.stopAudioRecognize()
                    Log.d(TAG, "ASR识别已停止")
                    
                    // 再取消任何剩余的任务
                    client.cancelAudioRecognize()
                    Log.d(TAG, "ASR识别已取消")
                } catch (e: Exception) {
                    Log.e(TAG, "停止ASR识别失败", e)
                    // 即使失败也要清理状态
                }
            }
            
            // 强制重置状态
            isRecognizing.set(false)
            currentRecognizedText = ""
            _stateFlow.value = RealtimeVoiceState.Idle
            
            Log.d(TAG, "ASR状态已重置")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "停止语音识别异常", e)
            // 即使异常也要重置状态
            isRecognizing.set(false)
            currentRecognizedText = ""
            Result.failure(e)
        }
    }
    
    override suspend fun stopSynthesis(): Result<Unit> {
        return try {
            Log.d(TAG, "停止流式语音合成")
            
            // 🔧 修复：同时停止流式TTS合成器
            streamingSynthesizer?.let { synthesizer ->
                try {
                    synthesizer.cancel()
                    Log.d(TAG, "流式TTS合成器已取消")
                } catch (e: Exception) {
                    Log.e(TAG, "取消流式TTS合成器失败", e)
                }
                streamingSynthesizer = null
            }
            
            // 停止音频播放
            audioPlayer.stop()
            
            // 重置所有TTS状态
            isSynthesizing.set(false)
            isStreamingSessionActive.set(false)
            activeTtsCount.set(false)
            _stateFlow.value = RealtimeVoiceState.Idle
            
            // 🔧 手动停止TTS后，不自动重启ASR，让ViewModel控制
            Log.d(TAG, "手动停止流式TTS，等待ViewModel控制ASR重启")
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "停止流式语音合成失败", e)
            Result.failure(e)
        }
    }
    
    override fun observeState(): StateFlow<RealtimeVoiceState> = _stateFlow.asStateFlow()
    
    override fun observeEvents(): Flow<RealtimeVoiceEvent> = callbackFlow<RealtimeVoiceEvent> {
        awaitClose()
    }.flowOn(Dispatchers.IO)
    
    override suspend fun initialize(): Result<Unit> {
        return try {
            Log.d(TAG, "初始化TTS服务")
            
            // 检查腾讯云配置
            if (TencentRealtimeTTSConfig.SECRET_ID.isBlank() || TencentRealtimeTTSConfig.SECRET_KEY.isBlank()) {
                val error = "腾讯云TTS密钥配置不完整，请检查SECRET_ID和SECRET_KEY"
                Log.e(TAG, error)
                return Result.failure(Exception(error))
            }
            
            if (TencentRealtimeASRConfig.SECRET_ID.isBlank() || TencentRealtimeASRConfig.SECRET_KEY.isBlank()) {
                val error = "腾讯云ASR密钥配置不完整，请检查SECRET_ID和SECRET_KEY"
                Log.e(TAG, error)
                return Result.failure(Exception(error))
            }
            
            // 初始化ASR客户端（一次性初始化，避免重复创建）
            try {
                Log.d(TAG, "初始化AAIClient")
                
                val appId = TencentRealtimeASRConfig.APP_ID.toIntOrNull()
                    ?: throw Exception("无效的APP_ID")
                val projectId = 0 // 固定为0
                val secretId = TencentRealtimeASRConfig.SECRET_ID
                val secretKey = TencentRealtimeASRConfig.SECRET_KEY
                
                // 使用本地凭证提供者（生产环境建议使用服务器端签名）
                val credentialProvider = LocalCredentialProvider(secretKey)
                aaiClient = AAIClient(context, appId, projectId, secretId, credentialProvider)
                
                Log.d(TAG, "AAIClient初始化完成")
            } catch (e: Exception) {
                Log.e(TAG, "ASR客户端初始化失败", e)
                return Result.failure(e)
            }
            
            // 初始化音频播放器
            audioPlayer.initialize()
            Log.d(TAG, "音频播放器初始化完成")
            
            // 设置初始状态
            _stateFlow.value = RealtimeVoiceState.Idle
            isInitialized.set(true)
            
            Log.d(TAG, "TTS服务初始化完成")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "TTS服务初始化失败", e)
            isInitialized.set(false)
            Result.failure(e)
        }
    }
    
    override suspend fun release() {
        try {
            Log.d(TAG, "释放TTS服务资源")
            
            // 停止任何正在进行的合成和识别
            if (isSynthesizing.get()) {
                Log.d(TAG, "强制停止TTS合成")
                stopSynthesis()
            }
            
            if (isRecognizing.get()) {
                Log.d(TAG, "强制停止ASR识别")
                forceStopASR()
            } else {
                // 即使没有在识别，也要确保客户端被释放
                aaiClient?.let { client ->
                    try {
                        client.release()
                        Log.d(TAG, "ASR客户端已释放")
                    } catch (e: Exception) {
                        Log.w(TAG, "释放ASR客户端时出错", e)
                    }
                    aaiClient = null
                }
            }
            
            // 重置所有标志
            isInitialized.set(false)
            isSynthesizing.set(false)
            isRecognizing.set(false)
            isUserStoppedASR.set(false)
            
            // 释放音频播放器
            try {
                audioPlayer.release()
                Log.d(TAG, "音频播放器已释放")
            } catch (e: Exception) {
                Log.w(TAG, "释放音频播放器时出错", e)
            }
            
            // 释放流式TTS合成器
            streamingSynthesizer?.let { synthesizer ->
                try {
                    synthesizer.cancel()
                    Log.d(TAG, "流式TTS合成器已释放")
                } catch (e: Exception) {
                    Log.w(TAG, "释放流式TTS合成器时出错", e)
                }
                streamingSynthesizer = null
            }
            
            // SpeechClient 是全局唯一的代理，不需要手动关闭
            // 根据SDK文档，SpeechClient应该在应用生命周期内复用
            
            // 重置所有状态
            isRecognizing.set(false)
            isSynthesizing.set(false)
            isStreamingSessionActive.set(false)
            activeTtsCount.set(false)
            _stateFlow.value = RealtimeVoiceState.Idle
            isInitialized.set(false)
            
            Log.d(TAG, "TTS服务资源释放完成")
        } catch (e: Exception) {
            Log.e(TAG, "释放服务时出错", e)
        }
    }
    
    /**
     * 强制停止并释放ASR资源
     * 用于页面退出时确保立即释放资源
     */
    private suspend fun forceStopASR() {
        try {
            Log.d(TAG, "强制停止ASR资源")
            
            // 设置标志位
            isRecognizing.set(false)
            isUserStoppedASR.set(true) // 设置用户停止标志
            
            // 释放ASR客户端
            aaiClient?.let { client ->
                try {
                    // 在子线程中执行可能阻塞的操作
                    Thread {
                        try {
                            // 使用cancelAudioRecognize取消识别（强制停止场景）
                            client.cancelAudioRecognize()
                            Thread.sleep(50) // 给停止操作一点时间
                            client.release()
                            Log.d(TAG, "ASR强制停止完成")
                        } catch (e: Exception) {
                            Log.w(TAG, "ASR强制停止过程中出错", e)
                        }
                    }.apply {
                        start()
                        // 最多等待500ms
                        join(500)
                        if (isAlive) {
                            interrupt() // 如果超时则中断线程
                            Log.w(TAG, "ASR停止超时，已中断")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "强制停止ASR时出错", e)
                }
                aaiClient = null
            }
            
            // 重置状态
            _stateFlow.value = RealtimeVoiceState.Idle
            
        } catch (e: Exception) {
            Log.e(TAG, "强制停止ASR失败", e)
        }
    }
    
    override fun isInitialized(): Boolean = isInitialized.get()
    
    /**
     * 检查ASR是否正在运行
     */
    fun isASRRunning(): Boolean = isRecognizing.get()
    
    /**
     * 检查TTS是否正在运行
     */
    fun isTTSRunning(): Boolean = isSynthesizing.get()
    
    /**
     * 获取当前ASR客户端状态
     */
    fun getASRClientStatus(): String {
        return when {
            aaiClient == null -> "ASR客户端未初始化"
            isRecognizing.get() -> "ASR正在识别中"
            else -> "ASR客户端已初始化但未运行"
        }
    }
    
    /**
     * 验证TTS文本是否有效
     * 与ViewModel的isValidSentence逻辑保持一致
     */
    private fun isValidTtsText(text: String): Boolean {
        if (text.isBlank()) {
            return false
        }
        
        // 🔧 修复：放宽验证条件，只检查是否包含有意义的字符
        val hasValidContent = text.any { char ->
            char.isLetterOrDigit() || char.code >= 0x4E00 && char.code <= 0x9FFF // 中文字符范围
        }
        
        if (!hasValidContent) {
            Log.d(TAG, "TTS文本无效（仅包含标点符号）: '$text'")
            return false
        }
        
        // 🔧 修复：降低最小长度要求，只要有1个有效字符就播放
        Log.d(TAG, "TTS文本有效: '$text'")
        return true
    }
    
    override suspend fun startStreamingSynthesis(): Result<Unit> {
        return try {
            if (isStreamingSessionActive.get()) {
                Log.w(TAG, "流式TTS会话已在进行中")
                return Result.success(Unit)
            }
            
            Log.d(TAG, "启动流式TTS会话")
            
            // 确保ASR停止
            if (isRecognizing.get()) {
                Log.w(TAG, "启动流式TTS前强制停止ASR")
                stopRecognition()
            }
            
            // 初始化音频播放器
            audioPlayer.start()
            
            return withContext(Dispatchers.IO) {
                try {
                    // 创建腾讯云认证凭据
                    val credential = Credential(
                        TencentRealtimeTTSConfig.APP_ID,
                        TencentRealtimeTTSConfig.SECRET_ID,
                        TencentRealtimeTTSConfig.SECRET_KEY,
                        TencentRealtimeTTSConfig.TOKEN
                    )
                    
                    // 构建流式TTS请求参数
                    val request = FlowingSpeechSynthesizerRequest().apply {
                        volume = TencentRealtimeTTSConfig.VOLUME
                        speed = TencentRealtimeTTSConfig.SPEED
                        codec = TencentRealtimeTTSConfig.CODEC
                        sampleRate = TencentRealtimeTTSConfig.SAMPLE_RATE
                        voiceType = TencentRealtimeTTSConfig.VOICE_TYPE
                        enableSubtitle = TencentRealtimeTTSConfig.ENABLE_SUBTITLE
                        emotionCategory = TencentRealtimeTTSConfig.EMOTION_CATEGORY
                        emotionIntensity = TencentRealtimeTTSConfig.EMOTION_INTENSITY
                        sessionId = UUID.randomUUID().toString()
                    }
                    
                    // 创建流式TTS监听器
                    val listener = object : FlowingSpeechSynthesizerListener() {
                        override fun onSynthesisStart(response: SpeechSynthesizerResponse?) {
                            Log.d(TAG, "🔥 流式TTS会话合成开始")
                            isStreamingSessionActive.set(true)
                            _stateFlow.value = RealtimeVoiceState.Playing
                        }
                        
                        override fun onSynthesisEnd(response: SpeechSynthesizerResponse?) {
                            Log.d(TAG, "🔥 流式TTS会话合成结束")
                            isStreamingSessionActive.set(false)
                            activeTtsCount.set(false)
                            audioPlayer.stop()
                            streamingSynthesizer = null
                            _stateFlow.value = RealtimeVoiceState.Idle
                        }
                        
                        override fun onAudioResult(buffer: ByteBuffer?) {
                            buffer?.let { audioBuffer ->
                                if (audioBuffer.remaining() > 0) {
                                    val audioData = ByteArray(audioBuffer.remaining())
                                    audioBuffer.get(audioData)
                                    audioPlayer.playAudio(audioData)
                                    // 🔥 打印音频播放时对应的文本，用于与SSE数据对比
                                    Log.d(TAG, "🔥 播放音频: ${audioData.size} bytes'")
                                }
                            }
                        }
                        
                        override fun onTextResult(response: SpeechSynthesizerResponse?) {
                            response?.let {
                                Log.d(TAG, "🔥 TTS文本结果: $response")
                                // 从response中提取实际的文本内容用于更精确的对比
                                response.result?.subtitles?.forEach { subtitle ->
                                    Log.d(TAG, "🔥 TTS处理文本片段: '${subtitle.text}' (${subtitle.beginTime}ms-${subtitle.endTime}ms)")
                                }
                            }
                        }
                        
                        override fun onSynthesisCancel() {
                            Log.d(TAG, "流式TTS会话被取消")
                            isStreamingSessionActive.set(false)
                            activeTtsCount.set(false)
                            audioPlayer.stop()
                            streamingSynthesizer = null
                            _stateFlow.value = RealtimeVoiceState.Idle
                        }
                        
                        override fun onSynthesisFail(response: SpeechSynthesizerResponse?) {
                            Log.e(TAG, "流式TTS会话失败: ${response?.getMessage()}")
                            isStreamingSessionActive.set(false)
                            activeTtsCount.set(false)
                            audioPlayer.stop()
                            streamingSynthesizer = null
                            _stateFlow.value = RealtimeVoiceState.Error(response?.getMessage() ?: "流式TTS失败")
                        }
                    }
                    
                    Log.d(TAG, "创建流式TTS会话")
                    streamingSynthesizer = FlowingSpeechSynthesizer(speechClient, credential, request, listener)
                    
                    Log.d(TAG, "启动流式TTS会话")
                    streamingSynthesizer?.start()
                    
                    // 🔧 修复：根据官方文档，不等待回调，直接认为启动成功
                    activeTtsCount.set(true)
                    _stateFlow.value = RealtimeVoiceState.Synthesizing
                    
                    Log.d(TAG, "流式TTS会话启动成功，等待文本输入")
                    
                    Result.success(Unit)
                } catch (e: Exception) {
                    Log.e(TAG, "启动流式TTS会话失败", e)
                    isStreamingSessionActive.set(false)
                    activeTtsCount.set(false)
                    streamingSynthesizer = null
                    _stateFlow.value = RealtimeVoiceState.Error("流式TTS启动失败: ${e.message}")
                    Result.failure(e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "启动流式TTS会话失败", e)
            isStreamingSessionActive.set(false)
            activeTtsCount.set(false)
            streamingSynthesizer = null
            Result.failure(e)
        }
    }
    
    override suspend fun processStreamingText(text: String): Result<Unit> {
        return try {
            if (streamingSynthesizer == null) {
                Log.w(TAG, "流式TTS会话未创建，无法处理文本: $text")
                return Result.failure(Exception("流式TTS会话未创建"))
            }
            
            if (!isValidTtsText(text)) {
                Log.w(TAG, "无效的TTS文本，跳过: '$text'")
                return Result.success(Unit)
            }
            
            Log.d(TAG, "发送文本片段给流式TTS: $text")
            streamingSynthesizer?.process(text)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "处理流式TTS文本失败", e)
            Result.failure(e)
        }
    }
    
    override suspend fun stopStreamingSynthesis(): Result<Unit> {
        return try {
            if (!isStreamingSessionActive.get() || streamingSynthesizer == null) {
                Log.w(TAG, "流式TTS会话未激活")
                activeTtsCount.set(false)
                return Result.success(Unit)
            }
            
            Log.d(TAG, "停止流式TTS会话")
            streamingSynthesizer?.stop()
            
            // 注意：不立即设置为false，等待onSynthesisEnd回调
            Log.d(TAG, "已发送停止信号，等待会话结束")
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "停止流式TTS会话失败", e)
            isStreamingSessionActive.set(false)
            activeTtsCount.set(false)
            streamingSynthesizer = null
            Result.failure(e)
        }
    }
}