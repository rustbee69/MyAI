package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 文字转语音请求模型
 */
data class TextToSpeechRequest(
    @SerializedName("text")
    val text: String,
    
    @SerializedName("voice")
    val voice: String = "alloy",
    
    @SerializedName("model")
    val model: String = "tts-1",
    
    @SerializedName("speed")
    val speed: Float = 1.0f,
    
    @SerializedName("format")
    val format: String = "mp3"
)
