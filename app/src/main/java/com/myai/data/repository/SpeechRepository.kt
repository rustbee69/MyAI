package com.myai.data.repository

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.myai.data.api.SpeechApi
import com.myai.data.model.TextToSpeechRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 语音处理相关的Repository
 */
class SpeechRepository(private val speechApi: SpeechApi) {

    private val TAG = "SpeechRepository"
    private var mediaPlayer: MediaPlayer? = null
    
    /**
     * 将语音转换为文字
     * @param audioFile 音频文件
     * @param language 语言代码，默认为中文"zh"
     * @param prompt 提示词，帮助模型理解上下文
     * @return 成功则返回转录的文本，失败则返回null
     */
    /**
     * 将语音转换为文字
     * @param audioFile 音频文件
     * @param language 语言代码，默认为中文"zh"
     * @param prompt 提示词，帮助模型理解上下文
     * @return 成功则返回转录的文本，失败则返回null
     */
    suspend fun transcribeSpeech(
        audioFile: File,
        language: String? = null,
        prompt: String? = null
    ): Result<String> {
        return try {
            // 创建音频文件的请求体
            val audioRequestBody = audioFile.asRequestBody("audio/wav".toMediaTypeOrNull())
            val audioPart =
                MultipartBody.Part.createFormData("file", audioFile.name, audioRequestBody)
            
            // 创建语言参数的请求体
            val languageRequestBody = language?.toRequestBody("text/plain".toMediaTypeOrNull())
            
            // 如果有提示词，创建提示词的请求体
            val promptRequestBody = prompt?.toRequestBody("text/plain".toMediaTypeOrNull())
            
            // 发送请求
            val response = speechApi.transcribeSpeech(
                file = audioPart,
                language = languageRequestBody,
                prompt = promptRequestBody
            )
            
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success) {
                    Result.success(body.text)
                } else {
                    Log.e(TAG, "转录失败: ${response.code()} - ${response.message()}")
                    Result.failure(Exception("转录失败，请稍后重试"))
                }
            } else {
                Log.e(TAG, "转录请求失败: ${response.code()} - ${response.message()}")
                when (response.code()) {
                    400 -> Result.failure(Exception("音频格式不支持或文件错误"))
                    401 -> Result.failure(Exception("未授权，请重新登录"))
                    else -> Result.failure(Exception("服务器错误，请稍后重试"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "转录异常: ${e.message}", e)
            Result.failure(Exception("网络连接错误，请检查网络后重试"))
        }
    }
    
    /**
     * 文字转语音并播放
     * @param text 要转换为语音的文本
     * @param context 用于创建临时文件和播放语音
     * @param voice 语音类型，默认为"alloy"
     * @param onStart 开始播放时的回调
     * @param onComplete 播放完成时的回调
     * @param onError 错误时的回调
     */
    suspend fun textToSpeechAndPlay(
        text: String,
        context: Context,
        voice: String = "alloy",
        onStart: () -> Unit = {},
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (text.isBlank()) {
            onError("文本不能为空")
            return
        }
        
        try {
            // 释放之前的MediaPlayer
            releaseMediaPlayer()
            
            // 创建请求
            val request = TextToSpeechRequest(
                text = text,
                voice = voice,
                model = "tts-1", // 使用标准模型，高质量模型可以用tts-1-hd
                speed = 1.0f,
                format = "mp3"
            )
            
            // 发送请求
            val response = speechApi.textToSpeech(request)
            
            if (response.isSuccessful) {
                val responseBody = response.body()
                if (responseBody != null) {
                    // 将音频数据保存到临时文件
                    val audioFile = saveTtsResponseToFile(responseBody, context)
                    
                    // 播放音频
                    playAudio(audioFile.absolutePath, onStart, onComplete, onError)
                } else {
                    onError("获取语音数据失败")
                }
            } else {
                when (response.code()) {
                    400 -> onError("请求参数错误")
                    401 -> onError("未授权，请重新登录")
                    else -> onError("服务器错误，请稍后重试")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "文字转语音异常: ${e.message}", e)
            onError("网络连接错误，请检查网络后重试")
        }
    }
    
    /**
     * 将TTS响应保存为临时文件
     */
    private suspend fun saveTtsResponseToFile(responseBody: ResponseBody, context: Context): File = withContext(Dispatchers.IO) {
        val audioFile = File(context.cacheDir, "tts_${System.currentTimeMillis()}.mp3")
        var outputStream: FileOutputStream? = null
        
        try {
            outputStream = FileOutputStream(audioFile)
            val buffer = ByteArray(4096)
            var bytesRead: Int
            val inputStream = responseBody.byteStream()
            
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
            }
            
            outputStream.flush()
            return@withContext audioFile
        } catch (e: IOException) {
            Log.e(TAG, "保存TTS数据到文件失败: ${e.message}", e)
            throw e
        } finally {
            outputStream?.close()
        }
    }
    
    /**
     * 播放音频文件
     */
    private fun playAudio(
        audioFilePath: String,
        onStart: () -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(audioFilePath)
                setOnPreparedListener { 
                    onStart()
                    start() 
                }
                setOnCompletionListener { onComplete() }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "音频播放错误: $what, $extra")
                    onError("音频播放错误")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "初始化音频播放器失败: ${e.message}", e)
            onError("初始化音频播放器失败")
        }
    }
    
    /**
     * 停止当前音频播放
     */
    fun stopAudio() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "停止音频播放失败: ${e.message}", e)
        }
    }
    
    /**
     * 释放MediaPlayer资源
     */
    fun releaseMediaPlayer() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
                mediaPlayer = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "释放音频播放器失败: ${e.message}", e)
        }
    }
}
