# TTS 无效句子过滤修复

## 问题描述

在流式TTS播放过程中，句子分割逻辑产生了无效的句子（如单独的标点符号"."），导致腾讯TTS返回错误：

```
TTS合成失败: 后台引擎合成失败，请重试(InvalidParameter.InvalidText:Please check your text, which hasn't valid words or has invalid words.)
```

## 根本原因

原有的 `splitIntoSentences()` 函数只检查句子是否为空白（`isNotBlank()`），但没有过滤掉：
1. 只包含标点符号的"句子"（如"."、"！"、"？"等）
2. 内容过短的句子（实际文字内容少于2个字符）

## 解决方案

### 1. 新增句子有效性检查函数

在 `VoiceCallViewModel.kt` 中添加 `isValidSentence()` 函数：

```kotlin
private fun isValidSentence(sentence: String): Boolean {
    if (sentence.isBlank()) {
        return false
    }
    
    // 过滤掉只包含标点符号的"句子"
    val hasActualText = sentence.any { char ->
        !char.isWhitespace() && char !in "。！？.!?,:;、，：；「」『』""''()（）[]【】《》<>\"'"
    }
    
    // 句子至少要有一个实际的字符（非空白、非标点）
    if (!hasActualText) {
        Log.d(TAG, "过滤无效句子（仅包含标点符号）: '$sentence'")
        return false
    }
    
    // 句子长度太短也过滤掉（避免发送单个字符）
    val textContent = sentence.filter { char ->
        !char.isWhitespace() && char !in "。！？.!?,:;、，：；「」『』""''()（）[]【】《》<>\"'"
    }
    
    if (textContent.length < 2) {
        Log.d(TAG, "过滤过短句子: '$sentence' (实际内容长度: ${textContent.length})")
        return false
    }
    
    Log.d(TAG, "有效句子: '$sentence'")
    return true
}
```

### 2. 更新句子分割逻辑

修改 `splitIntoSentences()` 函数，使用新的验证函数：

```kotlin
private fun splitIntoSentences(text: String): List<String> {
    // ... 现有的分割逻辑 ...
    
    if (isEndOfSentence) {
        val sentence = currentSentence.toString().trim()
        if (isValidSentence(sentence)) {  // 使用新的验证函数
            sentences.add(sentence)
        }
        currentSentence.clear()
    }
    
    // ... 处理剩余文本 ...
    val remaining = currentSentence.toString().trim()
    if (isValidSentence(remaining)) {  // 使用新的验证函数
        sentences.add(remaining)
    }
    
    return sentences
}
```

### 3. TTS服务层增强验证

在 `TencentRealtimeTTSServiceImpl.kt` 中添加双重保护：

```kotlin
private fun isValidTtsText(text: String): Boolean {
    if (text.isBlank()) {
        return false
    }
    
    // 过滤掉只包含标点符号的文本
    val hasActualText = text.any { char ->
        !char.isWhitespace() && char !in "。！？.!?,:;、，：；「」『』""''()（）[]【】《》<>\"'"
    }
    
    // 文本至少要有一个实际的字符（非空白、非标点）
    if (!hasActualText) {
        Log.d(TAG, "TTS文本无效（仅包含标点符号）: '$text'")
        return false
    }
    
    // 文本长度太短也过滤掉（避免发送单个字符）
    val textContent = text.filter { char ->
        !char.isWhitespace() && char !in "。！？.!?,:;、，：；「」『』""''()（）[]【】《》<>\"'"
    }
    
    if (textContent.length < 2) {
        Log.d(TAG, "TTS文本过短: '$text' (实际内容长度: ${textContent.length})")
        return false
    }
    
    Log.d(TAG, "TTS文本有效: '$text'")
    return true
}
```

更新 `synthesizeAndPlay()` 方法：

```kotlin
override suspend fun synthesizeAndPlay(text: String): Result<Unit> {
    return try {
        if (isSynthesizing.get()) {
            Log.w(TAG, "语音合成正在进行中，忽略新请求")
            return Result.failure(Exception("语音合成正在进行中"))
        }
        
        // 🔧 增强文本验证：不仅检查空白，还要检查是否包含有效内容
        if (!isValidTtsText(text)) {
            Log.w(TAG, "TTS文本无效，跳过合成: '$text'")
            // 对于无效文本，直接返回成功并触发完成回调
            // 这样可以让流式播放正常继续，而不会因为单个无效句子中断整个流程
            _stateFlow.value = RealtimeVoiceState.Idle
            return Result.success(Unit)
        }
        
        // ... 继续TTS合成 ...
    }
}
```

## 过滤规则

### 1. 标点符号过滤
过滤掉只包含以下字符的句子：
- 中文标点：。！？，：；、「」『』""''（）【】《》
- 英文标点：.!?,:;()[]<>"'
- 空白字符

### 2. 长度过滤
- 实际文字内容（去除标点和空白）必须至少2个字符
- 避免发送单个字符或极短内容到TTS

### 3. 调试日志
- 记录被过滤的无效句子
- 记录通过验证的有效句子
- 便于调试和问题排查

## 效果

1. **避免TTS错误**：不再发送无效内容到腾讯TTS，避免后台引擎错误
2. **提高播放质量**：只播放有意义的句子内容
3. **减少资源浪费**：不消耗TTS配额处理无效句子
4. **更好的调试**：清晰的日志帮助识别问题
5. **双重保护**：ViewModel层和TTS服务层都有验证，防止无效内容进入TTS引擎
6. **流式播放不中断**：无效句子被跳过但不会中断整个流式播放流程

## 测试场景

应该测试以下场景确保过滤正确：
1. 包含单独标点符号的文本："你好。。。世界！"
2. 混合中英文标点的文本："Hello, 世界！How are you？"
3. 极短句子："啊。嗯！好的。"
4. 纯标点符号文本："...！？"
5. 正常完整句子："今天天气很好，适合出门散步。"
6. 流式响应包含无效句子："你好。.！？谢谢你的提问。"

## 相关文件

- `/app/src/main/java/com/myai/ui/voicecall/VoiceCallViewModel.kt`
  - `splitIntoSentences()` 函数
  - `isValidSentence()` 函数（新增）
  - `addToTtsQueue()` 函数
- `/app/src/main/java/com/myai/tencent/realtime/TencentRealtimeTTSServiceImpl.kt`
  - `synthesizeAndPlay()` 函数（增强验证）
  - `isValidTtsText()` 函数（新增）

## 注意事项

1. 标点符号列表可能需要根据实际使用情况调整
2. 最小句子长度（当前为2）可能需要根据用户反馈调整
3. 过滤过于严格可能会误过滤某些有效的短句，需要平衡

---

**修复时间**: 2025-01-27
**相关问题**: 腾讯TTS InvalidParameter.InvalidText 错误
**状态**: 已完成
