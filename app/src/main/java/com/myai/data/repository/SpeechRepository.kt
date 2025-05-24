package com.myai.data.repository

import android.util.Log
import com.myai.data.api.SpeechApi
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * 语音处理相关的Repository
 */
class SpeechRepository(private val speechApi: SpeechApi) {

    private val TAG = "SpeechRepository"
    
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
}
