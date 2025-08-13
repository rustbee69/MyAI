# MyAI Android 项目完整技术交接文档

## 1. 项目概述

### 1.1 项目简介
MyAI 是一个基于 Android 的智能语音助手应用，实现了完整的语音对话功能，允许用户通过自然语音与AI助手进行实时对话。核心价值在于提供流畅、自然的人机语音交互体验。

### 1.2 核心功能
- **实时语音识别 (ASR)** - 使用腾讯云实时ASR，支持中英文识别
- **AI 智能对话** - 集成AI API，提供高质量AI对话能力
- **流式文本转语音 (TTS)** - 采用腾讯云流式TTS，实现自然流畅的语音合成
- **完整对话流程** - 实现从语音输入到语音输出的端到端体验
- **智能语音协调** - ASR与TTS智能切换，避免声音干扰

### 1.3 技术栈概览
- **开发语言**: Kotlin
- **架构模式**: MVVM + Repository Pattern
- **UI框架**: Jetpack Compose
- **异步处理**: Kotlin Coroutines + StateFlow
- **依赖注入**: Koin
- **网络通信**: OkHttp + SSE (Server-Sent Events)
- **第三方SDK**: 腾讯云语音SDK (ASR/TTS)

## 2. 系统架构

### 2.1 架构分层详解

```
┌─────────────────────────────────┐
│ UI Layer (Jetpack Compose)      │ ← 用户界面，对话界面组件
├─────────────────────────────────┤
│ ViewModel Layer (状态管理)       │ ← 业务逻辑和状态控制
├─────────────────────────────────┤
│ Repository Layer (数据仓库)      │ ← 数据访问抽象
├─────────────────────────────────┤
│ Service Layer (业务服务)         │ ← 核心业务实现
├─────────────────────────────────┤
│ Network/SDK Layer (网络和SDK)    │ ← 外部服务集成
└─────────────────────────────────┘
```

### 2.2 关键模块详细说明

#### 2.2.1 语音通话模块
- **VoiceCallViewModel.kt**
    - 控制整个语音对话流程
    - 管理ASR/TTS状态转换
    - 处理用户输入和AI响应
    - 协调各组件之间的通信

- **TencentRealtimeTTSServiceImpl.kt**
    - 实现语音合成服务接口
    - 管理TTS生命周期
    - 处理语音合成回调
    - 实现流式播放控制

- **RealtimeVoiceService.kt**
    - 定义语音服务接口规范
    - 抽象ASR和TTS功能
    - 提供状态监听机制
    - 声明异常处理方法

#### 2.2.2 网络通信模块
- **OkHttpSSEClient.kt**
    - 实现SSE流式响应处理
    - 处理流式数据解析
    - 管理长连接生命周期
    - 提供性能监控功能

- **NetworkClient.kt**
    - 封装HTTP网络请求
    - 处理请求/响应拦截
    - 实现统一错误处理
    - 提供网络状态监测

- **ConversationRepository.kt**
    - 管理对话数据流
    - 协调网络请求和本地缓存
    - 实现对话上下文管理
    - 提供数据层抽象

#### 2.2.3 配置管理模块
- **TencentRealtimeTTSConfig.kt**
    - 集中管理TTS配置参数
    - 定义语音合成质量参数
    - 存储API密钥信息

- **TencentRealtimeASRConfig.kt**
    - 集中管理ASR配置参数
    - 定义语音识别灵敏度
    - 配置静音检测参数

- **AppModule.kt**
    - 配置依赖注入规则
    - 创建单例服务实例
    - 管理模块间依赖关系

## 3. 核心业务流程

### 3.1 完整语音对话链路
![语音对话流程](file:///Users/bill/workspace/_android/_private/2_myai/docs/voice_flow.png)

1. **启动对话** → 用户点击麦克风按钮
2. **ASR启动** → 腾讯云实时语音识别开始
3. **用户说话** → ASR实时识别文本
4. **检测停止** → 系统检测到2秒静默，判定用户说话结束
5. **停止ASR** → 立即停止语音识别，防止干扰
6. **文本处理** → 获取完整识别文本
7. **AI请求** → 将文本发送至Moonshot Kimi API
8. **流式响应** → SSE方式接收AI回复
9. **TTS合成** → 将AI回复逐句转换为语音
10. **语音播放** → 实时播放合成的语音
11. **完成播放** → TTS播放结束
12. **重启ASR** → 自动激活下一轮语音识别
13. **循环继续** → 回到步骤3，继续新的对话轮次

### 3.2 状态转换流程

```
┌──────────┐      ┌──────────────┐      ┌─────────────────────┐
│   Idle   │─────▶│ Recognizing  │─────▶│ RecognitionCompleted │
└──────────┘      └──────────────┘      └─────────────────────┘
     ▲                                            │
     │                                            ▼
┌──────────┐      ┌──────────────┐      ┌─────────────────────┐
│  Playing │◀─────│ Synthesizing │◀─────│ Processing AI Query  │
└──────────┘      └──────────────┘      └─────────────────────┘
```

## 4. 关键技术实现详解

### 4.1 ASR/TTS智能协调机制

核心问题：避免TTS播放时干扰ASR识别。

实现方案：
1. 使用状态机控制ASR与TTS的切换
2. 利用VAD（Voice Activity Detection）检测用户语音结束
3. 在检测到静默2秒后立即停止ASR
4. 确保TTS播放完成后再启动下一轮ASR

关键代码：
```kotlin
override fun onSegmentRecognize(result: AudioRecognizeResult?) {
    result?.let {
        if (it.text.isNotBlank()) {
            // 核心优化：识别完成立即停止ASR
            aaiClient?.stopAudioRecognize()
            _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(it.text)
        }
    }
}

override fun onAudioRecognizeEnd(reason: Int) {
    // 识别结束后处理
    if (reason == END_REASON_VAD_TIMEOUT) {
        // VAD超时停止，表示用户停止说话
        Log.d(TAG, "ASR stopped due to VAD timeout")
    }
    
    // 处理识别结果并进入下一状态
    processRecognitionResult()
}
```

### 4.2 流式TTS实时播放优化

优化前：
- 等待AI完整回复 → 一次性合成语音 → 播放
- 用户体验：长时间等待后才能听到回复
- 平均响应时间：10-15秒

优化后：
- AI逐句回复 → 实时合成语音 → 立即播放
- 用户体验：几乎实时听到AI开始回复
- 平均响应时间：降低70%以上（3-4秒即可听到首句回复）

关键实现：
```kotlin
private fun handleMessageDelta(content: String) {
    // 累积内容
    assistantContent += content
    
    // 提取完整句子
    val sentences = extractCompleteSentences(assistantContent)
    
    // 逐句处理未播放的内容
    sentences.forEach { sentence ->
        if (!playedSentences.contains(sentence)) {
            // 关键优化：收到完整句子立即合成并播放
            processCompleteSentence(sentence)
            playedSentences.add(sentence)
        }
    }
}

private fun extractCompleteSentences(text: String): List<String> {
    // 使用正则表达式提取完整句子
    // 中文：以。！？结尾
    // 英文：以.!?结尾
    val pattern = "([^.。!！?？]+[.。!！?？])"
    val matcher = Pattern.compile(pattern).matcher(text)
    
    val sentences = mutableListOf<String>()
    while (matcher.find()) {
        sentences.add(matcher.group())
    }
    
    return sentences
}
```

### 4.3 状态管理实现

使用密封类(Sealed Class) + StateFlow实现响应式状态管理：

```kotlin
sealed class RealtimeVoiceState {
    object Idle : RealtimeVoiceState()
    object Recognizing : RealtimeVoiceState()
    data class RecognitionCompleted(val text: String) : RealtimeVoiceState()
    object Processing : RealtimeVoiceState()
    object Synthesizing : RealtimeVoiceState()
    object Playing : RealtimeVoiceState()
    data class Error(val message: String) : RealtimeVoiceState()
}

// ViewModel中使用StateFlow管理状态
private val _stateFlow = MutableStateFlow<RealtimeVoiceState>(RealtimeVoiceState.Idle)
val stateFlow: StateFlow<RealtimeVoiceState> = _stateFlow
```

UI层通过collect观察状态变化：
```kotlin
LaunchedEffect(Unit) {
    viewModel.stateFlow.collect { state ->
        when(state) {
            is RealtimeVoiceState.Idle -> {
                // 显示待机状态UI
            }
            is RealtimeVoiceState.Recognizing -> {
                // 显示正在识别UI
            }
            is RealtimeVoiceState.Playing -> {
                // 显示正在播放UI
            }
            // 处理其他状态...
        }
    }
}
```

### 4.4 SSE性能优化与监控

SSE客户端优化配置：
```kotlin
single(named("sse")) {
    OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.SECONDS)     // 禁用读取超时
        .connectTimeout(30, TimeUnit.SECONDS) // 连接超时设置
        .cache(null)                          // 禁用缓存
        .protocols(listOf(Protocol.HTTP_1_1)) // 强制HTTP/1.1
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()
}
```

性能监控实现：
```kotlin
class SSEPerformanceAnalyzer(private val context: Context) {
    private var requestStartTime: Long = 0
    private var firstByteTime: Long = 0
    private var lastChunkTime: Long = 0
    
    fun startRequest() {
        requestStartTime = System.currentTimeMillis()
    }
    
    fun recordFirstByte() {
        firstByteTime = System.currentTimeMillis()
        val ttfb = firstByteTime - requestStartTime
        Log.d(TAG, "Time to first byte: $ttfb ms")
        
        // 记录首字节响应时间到文件
        writeToLog("TTFB: $ttfb ms")
    }
    
    fun recordChunk() {
        lastChunkTime = System.currentTimeMillis()
    }
    
    fun endRequest() {
        val totalTime = System.currentTimeMillis() - requestStartTime
        Log.d(TAG, "Total request time: $totalTime ms")
        
        // 记录总响应时间到文件
        writeToLog("Total time: $totalTime ms")
    }
    
    private fun writeToLog(message: String) {
        try {
            // 使用应用私有目录存储日志
            val file = File(context.filesDir, "sse_performance.log")
            file.appendText("${getCurrentTimeString()} - $message\n")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write log: ${e.message}")
        }
    }
}
```

## 5. API集成详情

### 5.1 腾讯云服务集成

#### 5.1.1 TTS语音合成服务

**SDK版本**: stream_tts-release-v2.0.14-20250630-38abef8.aar

配置参数:
```kotlin
object TencentRealtimeTTSConfig {
    const val SECRET_ID = "您的SecretId"
    const val SECRET_KEY = "您的SecretKey"
    const val VOICE_TYPE = 1001    // 智瑜音色
    const val SPEED = 0f          // 正常语速
    const val VOLUME = 0f         // 正常音量
    const val CODEC = "mp3"
    const val SAMPLE_RATE = 16000
}
```

初始化流程:
```kotlin
private fun initTTS() {
    val config = TTSConfig().apply {
        // 设置语音合成配置
        secretId = TencentRealtimeTTSConfig.SECRET_ID
        secretKey = TencentRealtimeTTSConfig.SECRET_KEY
        codec = TencentRealtimeTTSConfig.CODEC
        voiceType = TencentRealtimeTTSConfig.VOICE_TYPE
        volume = TencentRealtimeTTSConfig.VOLUME
        speed = TencentRealtimeTTSConfig.SPEED
    }
    
    ttsClient = TTSClient(applicationContext, config)
    ttsClient?.setTTSCallback(ttsCallback)
}
```

#### 5.1.2 ASR语音识别服务

**SDK版本**: asr-realtime-release.aar

配置参数:
```kotlin
object TencentRealtimeASRConfig {
    const val APP_ID = "1258403567"
    const val SECRET_ID = "您的SecretId"
    const val SECRET_KEY = "您的SecretKey"
    const val ENGINE_MODEL_TYPE = "16k_zh"  // 中文+英文
    const val AUDIO_FLOW_SILENCE_TIMEOUT = 2000 // 2秒静音超时
    const val SLICE_TIME = 40    // 40ms分片
}
```

初始化流程:
```kotlin
private fun initASR() {
    val config = AudioRecognizeConfiguration.Builder()
        .appId(TencentRealtimeASRConfig.APP_ID)
        .secretId(TencentRealtimeASRConfig.SECRET_ID)
        .secretKey(TencentRealtimeASRConfig.SECRET_KEY)
        .engineModelType(TencentRealtimeASRConfig.ENGINE_MODEL_TYPE)
        .sliceTime(TencentRealtimeASRConfig.SLICE_TIME)
        .voiceSilenceTime(TencentRealtimeASRConfig.AUDIO_FLOW_SILENCE_TIMEOUT)
        .build()
    
    aaiClient = AAIClient(applicationContext)
    aaiClient?.init(config)
    aaiClient?.setCallback(asrCallback)
}
```

## 6. 重要技术决策与解决方案

### 6.1 调试日志私有化

**问题**: Android 11+设备上，应用无法写入外部存储`/sdcard/Download/`目录

**解决方案**: 迁移到应用私有目录`context.filesDir`

实现:
```kotlin
fun logDebugInfo(message: String) {
    try {
        // 使用应用私有目录
        val logFile = File(context.filesDir, "myai_debug.log")
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        logFile.appendText("$timestamp - $message\n")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to write debug log: ${e.message}")
    }
}
```

### 6.2 SSE流式响应稳定性

**问题**: SSE连接不稳定，导致响应中断或超时

**解决方案**:
1. 强制使用HTTP/1.1协议
2. 禁用读取超时
3. 实现自动重连机制
4. 增加错误处理和性能监控

实现:
```kotlin
class OkHttpSSEClient(private val client: OkHttpClient) {
    private var eventSource: EventSource? = null
    private var analyzer: SSEPerformanceAnalyzer? = null
    
    fun connect(request: Request, onEvent: (ServerSentEvent) -> Unit, onComplete: () -> Unit) {
        analyzer?.startRequest()
        
        val listener = object : EventSourceListener() {
            var isFirstChunk = true
            
            override fun onOpen(eventSource: EventSource, response: Response) {
                Log.d(TAG, "SSE connection opened")
            }
            
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (isFirstChunk) {
                    analyzer?.recordFirstByte()
                    isFirstChunk = false
                }
                
                analyzer?.recordChunk()
                onEvent(ServerSentEvent(id, type, data))
            }
            
            override fun onClosed(eventSource: EventSource) {
                analyzer?.endRequest()
                onComplete()
                Log.d(TAG, "SSE connection closed normally")
            }
            
            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                Log.e(TAG, "SSE failure: ${t?.message}")
                // 实现重连逻辑
                if (shouldRetry(t)) {
                    retryConnection(request, onEvent, onComplete)
                } else {
                    onComplete()
                }
            }
        }
        
        eventSource = EventSources.createFactory(client).newEventSource(request, listener)
    }
    
    private fun shouldRetry(t: Throwable?): Boolean {
        // 根据错误类型决定是否重试
        return when(t) {
            is SocketTimeoutException, is IOException -> true
            else -> false
        }
    }
    
    private fun retryConnection(request: Request, onEvent: (ServerSentEvent) -> Unit, onComplete: () -> Unit) {
        // 实现指数退避重试
        // 省略实现细节...
    }
}
```

### 6.3 语音合成流畅性优化

**问题**: TTS语音合成时存在明显延迟和停顿

**解决方案**:
1. 采用流式TTS而非批量合成
2. 实现句子级缓冲和预加载
3. 优化音频播放队列管理

实现:
```kotlin
class EnhancedTTSPlayer(private val ttsClient: TTSClient) {
    private val audioQueue = ConcurrentLinkedQueue<ByteArray>()
    private val mediaPlayer = MediaPlayer()
    private var isPlaying = false
    
    fun speak(text: String, onComplete: () -> Unit) {
        // 分句处理
        val sentences = splitIntoSentences(text)
        
        // 预先合成前两句
        if (sentences.isNotEmpty()) {
            synthesizeSentence(sentences[0])
        }
        
        if (sentences.size > 1) {
            synthesizeSentence(sentences[1])
        }
        
        // 启动播放
        startPlaying()
        
        // 后台继续合成剩余句子
        launchSynthesisJob(sentences.drop(2), onComplete)
    }
    
    private fun synthesizeSentence(sentence: String) {
        ttsClient.startTTS(sentence)
        // 在TTSCallback中处理音频数据并添加到队列
    }
    
    private fun startPlaying() {
        if (!isPlaying && audioQueue.isNotEmpty()) {
            playNextAudio()
        }
    }
    
    private fun playNextAudio() {
        // 播放队列中的下一段音频
        // 省略实现细节...
    }
}
```

## 7. 环境配置与密钥管理

### 7.1 API密钥配置

**重要提示**: 生产环境部署前，必须将以下密钥替换为正式密钥，并采用安全存储方式。

#### 腾讯云TTS配置
```kotlin
object TencentRealtimeTTSConfig {
    const val SECRET_ID = "您的SecretId"    // 替换为实际ID
    const val SECRET_KEY = "您的SecretKey"  // 替换为实际Key
    const val VOICE_TYPE = 1001    // 智瑜音色
    const val SPEED = 0f          // 正常语速
    const val VOLUME = 0f         // 正常音量
    const val CODEC = "mp3"
    const val SAMPLE_RATE = 16000
}
```

#### 腾讯云ASR配置
```kotlin
object TencentRealtimeASRConfig {
    const val APP_ID = "xxx"
    const val SECRET_ID = "您的SecretId"     // 替换为实际ID
    const val SECRET_KEY = "您的SecretKey"   // 替换为实际Key
    const val ENGINE_MODEL_TYPE = "16k_zh"  // 中文+英文
    const val AUDIO_FLOW_SILENCE_TIMEOUT = 2000 // 2秒静音超时
    const val SLICE_TIME = 40    // 40ms分片
}
```

### 7.2 安全建议

生产环境密钥管理建议:
1. 使用Android KeyStore存储敏感信息
2. 实现API密钥的运行时获取（不要硬编码）
3. 考虑使用服务端代理API请求，避免客户端暴露密钥
4. 实现密钥轮换机制
5. 监控API使用情况，设置使用限额

## 8. 已完成功能与优化

### 8.1 核心功能
✅ 实时语音识别 - 腾讯云ASR完全集成
✅ 流式文本转语音 - 逐句实时播放
✅ AI智能对话 - Moonshot API集成
✅ ASR/TTS智能协调 - 避免声音干扰
✅ 响应式状态管理 - StateFlow实现
✅ 完整性能监控 - 调试和分析系统

### 8.2 重要优化
✅ TTS播放升级 - 响应延迟降低70%+
✅ 权限问题修复 - 调试日志私有化
✅ 网络层优化 - SSE连接稳定性提升
✅ 错误处理完善 - 自动重试和恢复机制
✅ API集成标准化 - 统一网络请求封装

## 9. 故障排除指南

### 9.1 常见问题与解决方案

#### 9.1.1 ASR识别不启动
- **检查RECORD_AUDIO权限**
    - 确保清单文件中声明了权限
    - 检查运行时权限是否获取成功
    - 验证权限回调是否正确处理

- **验证腾讯云密钥配置**
    - 确认SECRET_ID和SECRET_KEY正确
    - 验证账户余额和服务状态

- **确认AAIClient初始化**
    - 检查初始化代码是否正确执行
    - 验证回调是否正确设置
    - 调试日志中确认初始化成功

#### 9.1.2 TTS播放无声音
- **检查系统音量设置**
    - 确认设备不处于静音状态
    - 验证应用音量级别设置

- **确认TTS合成成功**
    - 检查TTS回调是否正常触发
    - 验证合成的音频数据不为空
    - 确认音频格式参数正确

- **验证音频播放器状态**
    - 检查MediaPlayer初始化是否成功
    - 验证音频数据是否正确加载
    - 确认播放器生命周期管理正确

#### 9.1.3 网络请求失败
- **确认网络连接状态**
    - 检查设备是否联网
    - 验证网络权限是否获取

- **验证API密钥有效性**
    - 确认API密钥未过期
    - 检查账户余额状态
    - 验证请求参数格式正确

- **测试服务器可达性**
    - 使用ping/curl测试API服务器连通性
    - 检查DNS解析是否正确
    - 排除网络防火墙干扰

#### 9.1.4 权限被拒绝错误
- **确认使用私有目录**
    - 使用`context.filesDir`替代外部存储
    - 检查文件操作代码是否正确
    - 验证异常处理是否完善

### 9.2 错误日志分析

日志文件位置:
- 应用私有目录: `/data/data/com.myai/files/myai_debug.log`
- 性能分析日志: `/data/data/com.myai/files/sse_performance.log`

常见错误代码解析:
- `ASR_ERROR_10001`: 腾讯云ASR授权失败，检查密钥
- `TTS_ERROR_20002`: TTS引擎初始化失败，检查配置
- `API_ERROR_40001`: Moonshot API认证失败，验证API密钥
- `NETWORK_ERROR_50001`: 网络连接失败，检查网络状态

## 10. 核心文件结构

```
app/src/main/java/com/myai/
├── ui/
│   └── voicecall/
│       ├── VoiceCallScreen.kt          # 语音对话UI
│       ├── VoiceCallViewModel.kt       # 语音对话控制器
│       └── components/                 # UI组件
├── tencent/
│   └── realtime/
│       ├── TencentRealtimeTTSServiceImpl.kt  # TTS实现
│       ├── TencentRealtimeASRServiceImpl.kt  # ASR实现
│       ├── TencentRealtimeTTSConfig.kt       # TTS配置
│       └── TencentRealtimeASRConfig.kt       # ASR配置
├── service/
│   ├── RealtimeVoiceService.kt         # 语音服务接口
│   └── VoiceStateManager.kt            # 状态管理器
├── network/
│   ├── OkHttpSSEClient.kt              # SSE客户端
│   ├── ServerSentEvent.kt              # SSE事件模型
│   └── ApiService.kt                   # API服务接口
├── data/
│   ├── api/
│   │   ├── NetworkClient.kt            # 网络客户端
│   │   └── MoonshotApiClient.kt        # Moonshot API客户端
│   ├── repository/
│   │   └── ConversationRepository.kt   # 对话数据仓库
│   └── model/
│       ├── Message.kt                  # 消息模型
│       └── Conversation.kt             # 对话模型
├── debug/
│   ├── SSEPerformanceAnalyzer.kt       # 性能分析器
│   └── DebugLogger.kt                  # 调试日志
└── di/
    └── AppModule.kt                    # 依赖注入
```

SDK文件:
```
app/libs/
├── stream_tts-release-v2.0.14-20250630-38abef8.aar
└── asr-realtime-release.aar
```

---

**文档版本**: v1.2  
**创建时间**: 2025年8月15日   
**项目状态**: 核心功能完成，持续优化中  
