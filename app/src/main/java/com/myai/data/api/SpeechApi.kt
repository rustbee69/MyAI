package com.myai.data.api

import com.myai.data.model.SpeechTranscriptionResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * 语音相关API接口
 */
interface SpeechApi {
    /**
     * 语音转文字
     * @param file 音频文件
     * @param language 音频语言，默认为中文
     * @param prompt 提示词，帮助模型理解上下文（可选）
     */
    @Multipart
    @POST("speech/transcribe")
    suspend fun transcribeSpeech(
        @Part file: MultipartBody.Part,
        @Part("language") language: RequestBody? = null,
        @Part("prompt") prompt: RequestBody? = null
    ): Response<SpeechTranscriptionResponse>
}
