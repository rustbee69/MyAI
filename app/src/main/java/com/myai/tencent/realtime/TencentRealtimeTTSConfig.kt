package com.myai.tencent.realtime

/**
 * 腾讯实时TTS配置
 */
object TencentRealtimeTTSConfig {
    // 腾讯云API密钥配置
    // TODO: 请替换为你的实际腾讯云密钥
    const val APP_ID = "1258403567"  // 你的AppId - 请替换为实际值
    const val SECRET_ID = "AKIDiVDmCTn0Km9KI6h9SYSAfx44tWxDIAsO"  // 你的SecretId
    const val SECRET_KEY = "TlsmUzHOPKOThljhUIxZ4MXXL0YxCF8s"  // 你的SecretKey
    const val TOKEN = ""  // 临时密钥token，可为空
    
    // 音频参数
    const val CODEC = "pcm"  // 音频格式：pcm或mp3
    const val SAMPLE_RATE = 16000  // 采样率：8000/16000/24000
    const val VOICE_TYPE = 502001  // 音色ID：1001=智瑜，1002=智聆，1003=智美等  502001=智小柔
    const val SPEED = 0f  // 语速 (-2到6)：-2=0.6倍，0=1.0倍，2=1.5倍
    const val VOLUME = 0f  // 音量 (-10到10)：0=正常音量
    const val ENABLE_SUBTITLE = true  // 是否开启时间戳功能
    const val EMOTION_CATEGORY = "neutral"  // 情感类别：neutral等
    const val EMOTION_INTENSITY = 100  // 情感强度：50-200
}
