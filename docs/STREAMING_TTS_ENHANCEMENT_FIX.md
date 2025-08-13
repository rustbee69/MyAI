# 流式TTS实时播放增强修复

## 修复概述
修复了流式TTS实现中的关键bug，确保AI回复能够真正实现实时逐句播放，而不是等到完整回复后才开始播放。

## 发现的问题

### 1. DELTA事件未处理流式内容
**问题**：在 `ASSISTANT_MESSAGE_DELTA` 事件中，虽然更新了UI显示的文本，但没有调用 `processStreamingContent()`，导致完整句子不会被检测和播放。

**影响**：用户仍需等待AI完整回复后才能听到任何声音，违背了流式播放的初衷。

**原始代码**：
```kotlin
MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
    event.content?.let { content ->
        assistantContent.append(content)
        // 只更新UI，未处理流式播放
        _callState.value = VoiceCallState.AIAnswering(
            text = assistantContent.toString(),
            isUserMuted = userMuted
        )
    }
}
```

### 2. 最后一句未被包含
**问题**：`processStreamingContent()` 函数排除最后一个句子（认为可能不完整），但在流式完成时，最后一句也需要播放。

**影响**：AI回复的最后一句可能不会被播放。

## 解决方案

### 1. 修复DELTA事件处理
在所有 `ASSISTANT_MESSAGE_DELTA` 事件中添加流式内容处理：

```kotlin
MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
    event.content?.let { content ->
        assistantContent.append(content)
        // 更新UI状态显示正在接收的内容
        val userMuted = _callState.value is VoiceCallState.Muted
        _callState.value = VoiceCallState.AIAnswering(
            text = assistantContent.toString(),
            isUserMuted = userMuted
        )
        
        // 🔧 流式TTS：处理增量内容，检测完整句子并播放
        processStreamingContent(assistantContent.toString())
    }
}
```

### 2. 增强START事件初始化
确保在 `ASSISTANT_MESSAGE_START` 事件中初始化流式TTS状态：

```kotlin
MessageEventType.ASSISTANT_MESSAGE_START -> {
    Log.d(TAG, "助手消息开始: ${event.id}")
    
    // 🔧 流式TTS初始化
    initializeStreamingTTS()
    
    if (event.id != null) {
        assistantMessageId = event.id
    }
}
```

### 3. 分离最终内容处理
创建专门的 `processFinalContent()` 函数处理完成时的内容：

```kotlin
/**
 * 处理最终完成的内容，包含所有句子（包括最后一句）
 */
private fun processFinalContent(fullContent: String) {
    val sentences = splitIntoSentences(fullContent)
    
    // 处理所有剩余句子，包括最后一句
    if (sentences.size > lastSentenceIndex) {
        for (i in lastSentenceIndex until sentences.size) { // 包含最后一句
            val sentence = sentences[i].trim()
            if (sentence.isNotBlank()) {
                Log.d(TAG, "检测到最终句子: $sentence")
                addToTtsQueue(sentence)
            }
        }
    }
}
```

### 4. 改进句子分割算法
增强句子分割函数，更好地处理中英文混合场景：

```kotlin
private fun splitIntoSentences(text: String): List<String> {
    val sentences = mutableListOf<String>()
    val currentSentence = StringBuilder()
    
    for (i in text.indices) {
        val char = text[i]
        currentSentence.append(char)
        
        // 检查是否是句子结束符
        if (char in "。！？.!?") {
            // 检查下一个字符是否是空白或结束
            val isEndOfSentence = i == text.length - 1 || 
                                 text[i + 1].isWhitespace() ||
                                 text[i + 1] in "。！？.!?"
            
            if (isEndOfSentence) {
                val sentence = currentSentence.toString().trim()
                if (sentence.isNotBlank()) {
                    sentences.add(sentence)
                }
                currentSentence.clear()
            }
        }
    }
    
    // 添加剩余的不完整句子（如果有的话）
    val remaining = currentSentence.toString().trim()
    if (remaining.isNotBlank()) {
        sentences.add(remaining)
    }
    
    return sentences
}
```

## 流式播放流程

### 修复后的完整流程
```
1. ASR识别完成 → 发送消息
2. 收到ASSISTANT_MESSAGE_START → 初始化流式TTS状态
3. 收到ASSISTANT_MESSAGE_DELTA → 
   - 追加内容到assistantContent
   - 更新UI显示
   - 检测完整句子并加入TTS队列
   - 如果TTS空闲，立即播放下一句
4. 重复步骤3直到收到COMPLETE
5. 收到ASSISTANT_MESSAGE_COMPLETE → 
   - 处理最终内容（包括最后一句）
   - 标记流式完成
   - 等待所有TTS播放完成后重启ASR
```

### TTS队列管理
- **并发安全**：使用synchronized保护队列操作
- **状态跟踪**：isTtsPlaying防止重复播放
- **自动续播**：每句播放完成后自动播放下一句
- **智能重启**：所有句子播放完成且流式结束后重启ASR

## 验证点

### 1. 实时响应测试
- [ ] AI开始回复后，用户应立即听到第一句
- [ ] 后续句子应在前一句播放完成后立即开始
- [ ] 不应出现长时间静默等待

### 2. 完整性测试
- [ ] AI回复的所有句子都应被播放
- [ ] 最后一句不应被遗漏
- [ ] 句子分割应准确（中英文混合）

### 3. 状态管理测试
- [ ] TTS播放完成后ASR应正确重启
- [ ] 用户静音状态应正确保持
- [ ] 错误场景下应正确恢复

### 4. 边界条件测试
- [ ] 极短的AI回复（单句）
- [ ] 极长的AI回复（多段落）
- [ ] 特殊标点符号处理
- [ ] 网络中断场景

## 性能改进

1. **响应延迟**：从完整回复后播放改为逐句实时播放
2. **用户体验**：更自然的对话流，接近真人对话
3. **资源利用**：边接收边播放，更好的并发处理

## 后续优化建议

1. **句子分割优化**：考虑更复杂的语言场景（列表、引用等）
2. **播放策略**：根据句子长度动态调整播放策略
3. **错误恢复**：更精细的错误处理和重试机制
4. **用户控制**：允许用户中断TTS播放并立即重启ASR
