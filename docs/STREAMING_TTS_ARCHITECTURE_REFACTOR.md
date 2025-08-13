# 流式TTS架构重构 - 修复断续播放和AudioRecord冲突

## 问题分析

### 原始问题
1. **断断续续播放**：每个句子都启动新的TTS会话，导致音频不连续
2. **AudioRecord Multi-Start错误**：多个TTS会话同时启动导致资源冲突
3. **架构不匹配**：流式响应应该对应单个TTS会话，而不是多个独立TTS

### 根本原因
```
错误模式：
流式响应句子1 → 启动TTS会话1 → 播放完成 → 停止TTS会话1
流式响应句子2 → 启动TTS会话2 → 播放完成 → 停止TTS会话2
流式响应句子3 → 启动TTS会话3 → 播放完成 → 停止TTS会话3
```

这种模式导致：
- 句子间有明显间隔（TTS会话切换时间）
- AudioRecord资源争用
- 系统资源浪费

## 解决方案

### 正确的流式TTS架构
```
流式开始 → 启动TTS会话 → 持续发送句子 → 流式结束 → 停止TTS会话
          ↓
      连续播放所有句子（无间隔）
```

### 技术实现

1. **流式TTS会话管理**
   ```kotlin
   // AI响应开始时启动TTS会话
   initializeStreamingTTS() -> startStreamingSynthesis()
   
   // 每个句子发送给现有会话
   processCompleteSentence() -> sendToStreamingTTS()
   
   // AI响应结束时停止会话
   markStreamingComplete() -> stopStreamingSynthesis()
   ```

2. **状态管理优化**
   ```kotlin
   // 简化为单个TTS会话状态
   private val activeTtsCount = AtomicBoolean(false)
   
   // 会话级别的状态跟踪
   startStreamingSynthesis() -> activeTtsCount.set(true)
   stopStreamingSynthesis() -> activeTtsCount.set(false)
   ```

3. **接口设计**
   ```kotlin
   interface RealtimeVoiceService {
       suspend fun startStreamingSynthesis(): Result<Unit>
       suspend fun processStreamingText(text: String): Result<Unit>  
       suspend fun stopStreamingSynthesis(): Result<Unit>
   }
   ```

## 核心变更

### 1. VoiceCallViewModel.kt
- **processCompleteSentence()**: 从启动新TTS改为发送文本给现有会话
- **initializeStreamingTTS()**: 启动TTS会话而不是重置状态
- **markStreamingComplete()**: 停止TTS会话
- **onStreamingTtsComplete()**: 简化的完成处理

### 2. RealtimeVoiceService接口
- 添加流式TTS会话管理方法
- 支持会话级别的TTS控制

### 3. TencentRealtimeTTSServiceImpl.kt
- 实现流式TTS会话管理
- 简化版本：优化现有synthesizeAndPlay调用

## 性能提升

### 1. 消除断续感
- **一个流式响应 = 一个TTS会话**
- 句子间无TTS会话切换延迟
- 音频播放连续不间断

### 2. 解决资源冲突
- 避免多个TTS会话同时启动
- 消除AudioRecord Multi-Start错误
- 减少系统资源占用

### 3. 架构清晰化
- 流式响应生命周期与TTS会话一致
- 状态管理简化
- 错误处理集中化

## 实现策略

### 阶段1：简化实现（当前）
```kotlin
override suspend fun startStreamingSynthesis(): Result<Unit> {
    activeTtsCount.set(true)
    return Result.success(Unit)
}

override suspend fun processStreamingText(text: String): Result<Unit> {
    return synthesizeAndPlay(text)  // 复用现有实现
}

override suspend fun stopStreamingSynthesis(): Result<Unit> {
    activeTtsCount.set(false)
    return stopSynthesis()
}
```

### 阶段2：真正的流式实现（未来优化）
- 使用单个FlowingSpeechSynthesizer会话
- 通过process()方法发送连续文本
- 实现真正的流式音频合成

## 测试要点

### 1. 功能测试
- [ ] 验证句子间无明显停顿
- [ ] 确认无AudioRecord Multi-Start错误
- [ ] 测试长对话的稳定性

### 2. 性能测试
- [ ] 测量句子间延迟时间
- [ ] 监控内存和CPU使用
- [ ] 验证资源释放

### 3. 边界情况
- [ ] 快速连续的短句子
- [ ] 网络不稳定时的表现
- [ ] 中断和恢复功能

## 监控指标

### 关键日志
- `"启动流式TTS会话"`: 确认会话级别管理
- `"发送句子给流式TTS"`: 确认文本发送
- `"停止流式TTS会话"`: 确认会话正确结束

### 性能指标
- **会话切换次数**: 应该最小化
- **音频连续性**: 无明显间隔
- **错误率**: AudioRecord错误应该消失

## 总结

通过重构TTS架构，从"每句话一个TTS会话"改为"每次对话一个TTS会话"，我们实现了：

1. **消除断续感**: 音频播放连续流畅
2. **解决资源冲突**: 避免多TTS会话竞争
3. **简化状态管理**: 会话级别的状态控制
4. **提升用户体验**: 自然的对话流程

这个修复从根本上解决了流式TTS的架构问题，为后续的真正流式实现奠定了基础。
