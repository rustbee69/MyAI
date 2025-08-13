# TTS播放期间ASR停止功能实现

## 问题描述
在打电话功能中，当接口返回文字后开始TTS播放时，ASR（语音识别）仍然在运行，这会导致T### 4. 新增ASR控制方法 - 已移除
~~添加了专门的ASR控制方法，用于更精细的控制~~

**注意：** 经过代码审查发现，新增的`pauseASR()`和`resumeASR()`方法没有被使用，因为当前实现已经通过`stopRecognition()`和`startRecognition()`直接处理了ASR的协调。这些未使用的方法已被移除，保持代码的简洁性。

实际实现使用的是：
- `stopRecognition()` - 完全停止ASR识别
- `startRecognition()` - 重新启动ASR识别生干扰。

## 解决方案
在`TencentRealtimeTTSServiceImpl.kt`中实现了TTS播放期间自动停止和恢复ASR的功能。

## 主要改动

### 1. TTS开始前停止ASR
在`synthesizeAndPlay()`方法中，TTS开始前自动停止正在运行的ASR：

```kotlin
// 在开始TTS前停止ASR，避免TTS播放的声音被ASR误识别
if (isRecognizing.get()) {
    Log.d(TAG, "TTS开始前停止ASR响应，避免声音干扰")
    stopRecognition()
}
```

### 2. TTS结束后自动重启ASR
在TTS监听器的各种结束事件中，自动重新启动ASR：

#### TTS正常结束
```kotlin
override fun onSynthesisEnd(response: SpeechSynthesizerResponse?) {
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

#### TTS取消时
```kotlin
override fun onSynthesisCancel() {
    // TTS取消后，也要重新启动ASR
    Log.d(TAG, "TTS取消，准备重新启动ASR")
    // ... 重启ASR逻辑
}
```

#### TTS失败时
```kotlin
override fun onSynthesisFail(response: SpeechSynthesizerResponse?) {
    // TTS失败后，也要重新启动ASR
    Log.d(TAG, "TTS失败，准备重新启动ASR")
    // ... 重启ASR逻辑
}
```

### 3. 手动停止TTS后重启ASR
在`stopSynthesis()`方法中，手动停止TTS后也会重启ASR：

```kotlin
// 手动停止TTS后，重新启动ASR
Log.d(TAG, "手动停止TTS，准备重新启动ASR")
try {
    startRecognition()
} catch (e: Exception) {
    Log.w(TAG, "停止TTS后重启ASR失败", e)
}
```

### 4. 新增ASR暂停和恢复方法
添加了专门的ASR控制方法，用于更精细的控制：

```kotlin
/**
 * 暂停ASR识别（用于TTS播放期间）
 * 与stopRecognition不同，这个方法不会完全释放ASR资源，只是暂停识别
 */
suspend fun pauseASR(): Result<Unit>

/**
 * 恢复ASR识别（TTS播放完成后）
 * 重新启动ASR识别
 */
suspend fun resumeASR(): Result<Unit>
```

## 工作流程

### 语音通话完整流程
1. **用户说话** → ASR识别 → 识别结果
2. **AI处理** → 接口返回文字
3. **TTS开始** → **自动停止ASR** ← 避免声音干扰
4. **TTS播放** → 播放AI回复语音
5. **TTS完成** → **自动重启ASR** ← 准备下一轮对话
6. **循环** → 回到步骤1

### 异常情况处理
- **TTS取消**：自动重启ASR
- **TTS失败**：自动重启ASR
- **手动停止TTS**：自动重启ASR
- **页面退出**：完全释放所有资源

## 技术细节

### 线程安全
- 使用`AtomicBoolean`确保状态标志的线程安全
- ASR重启在后台线程中执行，避免阻塞主线程
- 添加适当的延迟确保TTS完全结束

### 状态管理
- `isRecognizing`：ASR运行状态
- `isSynthesizing`：TTS运行状态
- `_stateFlow`：整体服务状态流

### 错误处理
- 所有ASR重启操作都有try-catch保护
- 失败时记录警告日志，不影响主流程
- 确保即使重启失败也不会导致应用崩溃

## 优势
1. **避免声音干扰**：TTS播放期间ASR不会误识别
2. **自动化管理**：无需手动控制ASR状态
3. **鲁棒性强**：各种异常情况都能正确处理
4. **无缝体验**：用户感受不到ASR的停止和重启
5. **资源优化**：避免不必要的ASR处理

## 测试建议
1. 测试正常对话流程：用户说话 → AI回复 → 用户再次说话
2. 测试TTS中断：播放过程中手动停止
3. 测试网络异常：TTS失败时的恢复
4. 测试快速切换：连续快速对话
5. 测试页面退出：确保资源正确释放

这个实现确保了打电话功能中TTS和ASR的协调工作，避免了声音干扰问题，提供了流畅的语音对话体验。
