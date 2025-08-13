# 流式TTS简化重构

## 背景

之前的实现假设需要在前端做复杂的句子分割，但实际上服务端已经为我们做好了分句工作，每次 `ASSISTANT_MESSAGE_DELTA` 事件返回的都是一个完整的句子。

## 问题

之前的复杂实现：
1. 使用 `splitIntoSentences()` 函数进行复杂的句子分割
2. 跟踪 `lastSentenceIndex` 来确定已处理的句子位置
3. 区分 `processStreamingContent()` 和 `processFinalContent()` 两种处理方式
4. 在多个地方重复处理相同的逻辑

这导致了：
- 代码复杂度高
- 容易出现分句错误（如单独的标点符号被当作句子）
- 维护困难
- 逻辑重复

## 解决方案

### 1. 简化流式处理逻辑

**之前的复杂处理**：
```kotlin
MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
    event.content?.let { content ->
        assistantContent.append(content)
        processStreamingContent(assistantContent.toString()) // 复杂分句
        // 更新UI...
    }
}

MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
    // ...
    processFinalContent(finalContent) // 再次分句
    markStreamingComplete()
}
```

**简化后的直接处理**：
```kotlin
MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
    event.content?.let { content ->
        assistantContent.append(content)
        processCompleteSentence(content) // 直接处理完整句子
        // 更新UI...
    }
}

MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
    // ...
    markStreamingComplete() // 只标记完成，无需重复处理
}
```

### 2. 新的简化函数

**processCompleteSentence()**：
```kotlin
private fun processCompleteSentence(sentence: String) {
    val trimmedSentence = sentence.trim()
    if (isValidSentence(trimmedSentence)) {
        Log.d(TAG, "检测到完整句子: $trimmedSentence")
        addToTtsQueue(trimmedSentence)
    } else {
        Log.d(TAG, "忽略无效句子: '$trimmedSentence'")
    }
}
```

### 3. 删除不再需要的复杂逻辑

删除了以下函数和变量：
- `splitIntoSentences()` - 复杂的句子分割逻辑
- `processStreamingContent()` - 基于累积内容的增量分句处理
- `processFinalContent()` - 最终内容的分句处理
- `lastSentenceIndex` - 句子位置跟踪变量

保留了：
- `isValidSentence()` - 句子验证逻辑（仍然需要过滤无效内容）
- `addToTtsQueue()` - TTS队列管理
- `markStreamingComplete()` - 流式完成标记

## 流程对比

### 之前的复杂流程
1. 服务端发送完整句子
2. 前端累积内容
3. 前端重新分割整个累积内容
4. 找出新增的句子
5. 验证并加入TTS队列
6. 重复步骤2-5直到完成

### 简化后的直接流程
1. 服务端发送完整句子
2. 前端直接验证句子
3. 加入TTS队列
4. 重复步骤1-3直到完成

## 优势

1. **代码简洁**：减少了50%以上的流式处理代码
2. **逻辑清晰**：直接处理，无需复杂的状态跟踪
3. **性能提升**：避免了重复的字符串分割和处理
4. **减少错误**：简化逻辑降低了出错概率
5. **易于维护**：代码路径更直接，易于理解和调试

## 验证逻辑保留

虽然简化了分句逻辑，但仍然保留了重要的验证：
- `isValidSentence()` 确保只处理有意义的句子
- 过滤空白、纯标点符号、过短的内容
- TTS服务层的双重验证（`isValidTtsText()`）

## 相关文件

- `/app/src/main/java/com/myai/ui/voicecall/VoiceCallViewModel.kt`
  - 简化了流式TTS处理逻辑
  - 新增 `processCompleteSentence()` 函数
  - 删除了复杂的分句相关函数

## 测试建议

需要验证以下场景：
1. 正常的多句子流式响应
2. 包含无效内容（如纯标点）的响应
3. 极短或极长的句子
4. 中英文混合的句子
5. 流式响应中断和恢复

---

**重构时间**: 2025-01-27
**原因**: 服务端已经做好分句，前端复杂分句逻辑冗余
**状态**: 已完成
