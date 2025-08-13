# TTS播放问题修复

## 问题描述

1. **TTS播放半句问题**：播报的时候有时候完整的一句话会只播一半，然后等待好一会才播后半段
2. **ASR未重启问题**：全部播报结束后，没有回到用户说话状态，也就是没有开启ASR的状态

## 根本原因分析

### 问题1：TTS播放半句
- **原因**：过于复杂的句子处理逻辑，包括：
  - 句子完整性检查（检查是否以句号等结尾）
  - 句子片段缓冲机制（200ms延迟处理）
  - 过于严格的句子验证（要求至少2个有效字符）
- **影响**：导致一些本应播放的内容被错误地当作片段处理或被过滤掉

### 问题2：ASR未重启
- **原因**：TTS播放完成后的ASR重启逻辑存在时机问题：
  - 缺少延迟确保TTS完全停止
  - 状态检查逻辑可能不够明确

## 修复方案

### 修复1：简化TTS句子处理逻辑

1. **移除复杂的句子片段处理**：
   ```kotlin
   // 修复前：复杂的完整性检查和缓冲逻辑
   val isCompleteSentence = trimmedSentence.endsWith("。") || ...
   if (isCompleteSentence) {
       // 处理完整句子
   } else {
       // 缓冲片段，延迟处理
       currentSentenceBuffer.append(trimmedSentence)
       viewModelScope.launch {
           kotlinx.coroutines.delay(sentenceCompleteDelayMs)
           checkAndProcessBufferedSentence()
       }
   }
   
   // 修复后：直接处理所有非空内容
   if (isValidSentence(trimmedSentence)) {
       addToTtsQueue(trimmedSentence)
   }
   ```

2. **放宽句子验证条件**：
   ```kotlin
   // 修复前：要求至少2个有效字符
   if (contentLength < 2) {
       return false
   }
   
   // 修复后：只要有有效字符就播放
   return true  // 只检查是否包含有意义的字符
   ```

3. **删除不必要的缓冲变量**：
   - 移除 `currentSentenceBuffer`
   - 移除 `lastContentProcessTime`
   - 移除 `sentenceCompleteDelayMs`
   - 删除 `checkAndProcessBufferedSentence()` 方法

### 修复2：增强ASR重启逻辑

1. **添加延迟确保TTS完全停止**：
   ```kotlin
   if (!userMuted) {
       Log.d(TAG, "用户未静音，重启ASR到用户说话状态")
       // 延迟一下确保TTS完全停止
       viewModelScope.launch {
           kotlinx.coroutines.delay(300)
           Log.d(TAG, "延迟后重启ASR")
           onUserSpeaking()
       }
   }
   ```

2. **统一TTS服务的验证逻辑**：
   - 将 `TencentRealtimeTTSServiceImpl` 中的文本验证逻辑与 `VoiceCallViewModel` 保持一致
   - 放宽验证条件，避免过度过滤

## 修改的文件

1. **VoiceCallViewModel.kt**：
   - 简化 `processCompleteSentence()` 方法
   - 放宽 `isValidSentence()` 验证条件
   - 增强 `onTtsPlaybackComplete()` ASR重启逻辑
   - 简化 `initializeStreamingTTS()` 和 `markStreamingComplete()` 方法
   - 删除句子缓冲相关变量和方法

2. **TencentRealtimeTTSServiceImpl.kt**：
   - 放宽 `isValidTtsText()` 验证条件，与ViewModel保持一致

## 预期效果

1. **TTS播放更顺畅**：
   - 不再有半句播放的问题
   - 所有有意义的内容都会被播放
   - 消除不必要的延迟和缓冲

2. **ASR重启更可靠**：
   - TTS播放完成后，ASR会可靠地重启
   - 用户可以立即开始下一轮对话
   - 状态转换更加明确

## 测试要点

1. **TTS播放测试**：
   - 验证长句子能完整播放，不会被截断
   - 验证短句子也能正常播放
   - 验证包含标点符号的句子能正常处理

2. **ASR重启测试**：
   - 验证TTS播放完成后，ASR自动重启
   - 验证用户可以立即开始下一轮对话
   - 验证静音状态下不会错误重启ASR

3. **边界情况测试**：
   - 快速连续的TTS播放
   - 中断TTS播放后的状态恢复
   - 页面切换时的资源清理

## 日志关键字

监控以下日志来验证修复效果：
- `"添加句子到TTS队列"`：确认句子正确添加
- `"TTS播放完成"`：确认TTS正确完成
- `"延迟后重启ASR"`：确认ASR正确重启
- `"用户未静音，重启ASR到用户说话状态"`：确认状态判断正确

## 兼容性

此修复保持了与现有架构的兼容性：
- 流式TTS队列机制保持不变
- TTS状态管理保持不变
- ASR状态机逻辑保持不变
- 只是简化了句子处理和增强了重启逻辑
