package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 语音转文字的API响应模型
 */
data class SpeechTranscriptionResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("text")
    val text: String
)
