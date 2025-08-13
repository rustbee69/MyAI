# TTS播放期间ASR停止功能实现 (已优化)

## 问题描述
在打电话功能中，当接口返回文字后开始TTS播放时，ASR（语音识别）仍然在运行，这会导致TTS播放的声音被ASR误识别，产生干扰。

## 解决方案优化历程
**第一版**：在TTS开始时停止ASR → TTS结束后重启ASR
**优化版**：在ASR识别完成时立即停止ASR → TTS结束后重启ASR ✅

**优化原因**：避免ASR在等待AI响应期间继续运行，更加高效和准确。

## 当前实现 (优化版)

### 1. ASR识别完成时立即停止 ⭐ 核心优化
ASR在以下情况立即停止，不等待TTS开始：

#### 段落识别完成时
```kotlin
override fun onSegmentSuccess(request: AudioRecognizeRequest?, result: AudioRecognizeResult?, seq: Int) {
    result?.let {
        if (it.text.isNotBlank()) {
            Log.d(TAG, "段落识别完成，立即停止ASR并发送文本: ${it.text}")
            
            // 段落识别完成后立即停止ASR，避免继续识别
            try {
                aaiClient?.stopAudioRecognize()
                isRecognizing.set(false)
                Log.d(TAG, "ASR已在段落完成时停止")
            } catch (e: Exception) {
                Log.w(TAG, "停止ASR时出错", e)
            }
            
            _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(it.text)
        }
    }
}
```

#### 最终识别完成时
```kotlin
override fun onSuccess(request: AudioRecognizeRequest?, result: String?) {
    val finalText = if (!result.isNullOrBlank()) result else currentRecognizedText
    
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
        
        _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(finalText)
    }
}
```

#### 静音检测超时时
```kotlin
override fun onSilentDetectTimeOut() {
    // 静音检测触发时立即停止ASR
    try {
        aaiClient?.stopAudioRecognize()
        isRecognizing.set(false)
        Log.d(TAG, "ASR已在静音检测时停止")
    } catch (e: Exception) {
        Log.w(TAG, "静音检测时停止ASR出错", e)
    }
    
    if (currentRecognizedText.isNotBlank()) {
        Log.d(TAG, "静音检测触发，立即停止ASR并发送当前文本: $currentRecognizedText")
        _stateFlow.value = RealtimeVoiceState.RecognitionCompleted(currentRecognizedText)
    }
}
```

### 2. TTS开始时的状态检查
现在TTS开始时只做状态检查，而不是主动停止ASR：

```kotlin
// ASR应该在识别完成时就已经停止了，这里只需要确认状态
if (isRecognizing.get()) {
    Log.w(TAG, "TTS开始时ASR仍在运行，这不应该发生。强制停止ASR")
    stopRecognition()
}
```

### 3. TTS结束后自动重启ASR (保持不变)
在TTS监听器的各种结束事件中，自动重新启动ASR：

```kotlin
override fun onSynthesisEnd(response: SpeechSynthesizerResponse?) {
    Log.d(TAG, "TTS合成完成")
    isSynthesizing.set(false)
    audioPlayer.stop()
    _stateFlow.value = RealtimeVoiceState.Idle
    
    // TTS播放完成后，自动重新启动ASR进行下一轮语音识别
    Log.d(TAG, "TTS完成，准备重新启动ASR")
    Thread {
        try {
            Thread.sleep(200) // 稍等一下确保TTS完全结束
            kotlinx.coroutines.runBlocking {
                startRecognition()
            }
        } catch (e: Exception) {
            Log.w(TAG, "TTS完成后重启ASR失败", e)
        }
    }.start()
}
```

## 优化后的工作流程

### 语音通话完整流程 (优化版)
1. **用户说话** → ASR开始识别
2. **ASR识别到完整内容** → **立即停止ASR** ← 关键优化点
3. **AI处理** → 接口返回文字 (此时ASR已停止)
4. **TTS开始** → 播放AI回复语音 (确认ASR已停止)
5. **TTS完成** → **自动重启ASR** ← 准备下一轮对话
6. **循环** → 回到步骤1

### 优化优势对比
| 时机 | 优化前 | 优化后 |
|------|--------|--------|
| ASR停止时机 | TTS开始时 | ASR识别完成时 ⭐ |
| 等待AI响应期间 | ASR继续运行 | ASR已停止 ✅ |
| 资源利用率 | 较低 | 更高 ✅ |
| 响应准确性 | 可能误识别 | 避免误识别 ✅ |

## 技术优势
1. **更早停止**：识别完成就停止，不等待TTS
2. **避免误识别**：AI处理期间ASR不运行
3. **资源优化**：减少不必要的ASR处理
4. **时序清晰**：ASR→停止→AI处理→TTS→重启ASR
5. **状态明确**：每个阶段的ASR状态都很清楚

## 异常情况处理
- **TTS取消**：自动重启ASR
- **TTS失败**：自动重启ASR
- **手动停止TTS**：自动重启ASR
- **页面退出**：完全释放所有资源
- **ASR提前停止失败**：TTS开始时强制停止

这个优化确保了语音通话功能中ASR的运行更加精确和高效，避免了不必要的资源占用和误识别问题。
