package com.myai.tencent.realtime

/**
 * 腾讯实时ASR配置
 * 配置参数说明: https://cloud.tencent.com/document/product/1093/37138
 */
object TencentRealtimeASRConfig {
    // 腾讯云AppID - 需要在腾讯云控制台获取
    const val APP_ID = "1258403567" // 请替换为您的实际AppID
    
    // 腾讯云密钥 - 请在腾讯云控制台获取 (示例密钥，请替换为实际密钥)
    const val SECRET_ID = "AKIDiVDmCTn0Km9KI6h9SYSAfx44tWxDIAsO"  // 请替换为您的实际SecretId
    const val SECRET_KEY = "TlsmUzHOPKOThljhUIxZ4MXXL0YxCF8s" // 请替换为您的实际SecretKey
    const val TOKEN = ""      // 临时token，如不需要可留空
    
    // ASR引擎配置
    const val ENGINE_MODEL_TYPE = "16k_zh"  // 引擎类型: "16k_zh" 中文普通话+英文
    
    // 过滤配置
    const val FILTER_DIRTY = 0      // 0:不过滤脏话, 1:过滤脏话
    const val FILTER_MODAL = 0      // 0:不过滤语气词, 1:过滤部分语气词, 2:严格过滤
    const val FILTER_PUNC = 0       // 0:不过滤句末句号, 1:过滤句末句号
    const val CONVERT_NUM_MODE = 1  // 1:智能转换数字(默认), 0:全部转中文数字
    
    // VAD配置
    const val NEED_VAD = 1          // 0:关闭VAD, 1:开启VAD(推荐)
    const val VAD_SILENCE_TIME = -1 // VAD静音时长阈值，-1使用默认值
    
    // 其他配置
    const val WORD_INFO = 0         // 0:不显示词级别时间戳, 1:显示时间戳(不含标点), 2:显示时间戳(含标点)
    const val NOISE_THRESHOLD = 0.0f // 噪音参数阈值, 取值范围[-1,1]
    const val MAX_SPEAK_TIME = 0    // 强制断句时间(毫秒), 0为不开启, 范围5000-90000
    
    // 音频配置
    const val SLICE_TIME = 40       // 分片时间(ms), 必须是20的整倍数, 范围40-5000
    const val SILENT_DETECT_TIMEOUT = true // 开启静音检测 - 这对自动停止识别很重要
    const val AUDIO_FLOW_SILENCE_TIMEOUT = 4000 // 静音检测超时时间(ms) - 2秒静默后自动停止
    const val MIN_VOLUME_CALLBACK_TIME = 80     // 音量回调时间(ms)
    const val IS_COMPRESS = true    // 是否压缩音频，推荐开启
    const val SAVE_AUDIO_FILES = false // 是否保存音频文件到本地
}
