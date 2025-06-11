package com.myai.ui.conversation

import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 语音录制按钮组件 - 重新设计
 * 功能：
 * 1. 显示"Press and hold to speak"文本
 * 2. 长按开始录音并显示浮层
 * 3. 上划到阈值变红表示取消，下划回来恢复
 * 4. 在红色状态抬起手指取消录音，否则发送录音
 */
@Composable
fun VoiceRecordButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAIResponding: Boolean = false,     // 添加AI响应状态参数
    isProcessingVoice: Boolean = false,  // 添加语音处理状态参数
    onStartRecording: () -> Unit,
    onSendRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onCancellingChange: (Boolean) -> Unit = {}
) {
    // 状态管理
    var isPressed by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isCancelling by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    // 上滑取消阈值 - 设置合适的阈值
    val cancelThresholdPx = with(density) { 80.dp.toPx() }
    
    // 通知外部取消状态变化
    LaunchedEffect(isCancelling) {
        Log.d("VoiceRecordButton", "=== 取消状态变化通知外部: $isCancelling ===")
        onCancellingChange(isCancelling)
    }
    
    // 重置状态的函数
    fun resetState() {
        Log.d("VoiceRecordButton", "=== 重置状态开始 ===")
        isPressed = false
        dragOffsetY = 0f
        isCancelling = false
        Log.d("VoiceRecordButton", "=== 重置状态完成 ===")
    }

    // 按钮背景颜色 - 根据状态变化
    val buttonColor = when {
        !enabled -> Color(0xFFE5E5E5) // 禁用状态灰色
        !isPressed -> Color(0xFFFFFFFF) // 未按下时白色
        isCancelling -> Color(0xFFFFEBEB) // 取消状态红色背景
        else -> Color(0xFFEEF0FF) // 正常录音状态紫色背景
    }
    
    // 文本颜色
    val textColor = when {
        !enabled -> Color(0xFFAAAAAA) // 禁用状态更浅的灰色
        !isPressed -> Color(0xFF666666) // 未按下时灰色
        isCancelling -> Color(0xFFDC2626) // 取消状态红色文字
        else -> Color(0xFF333333) // 正常录音状态深色文字
    }

    // 按钮容器
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(45.dp)
            .clip(RoundedCornerShape(22.5.dp))
            .background(buttonColor)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput // 禁用状态下不处理手势
                
                coroutineScope {
                    while (true) {
                        // 等待按下事件
                        val downEvent = awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                        }
                        
                        Log.d("VoiceRecordButton", "=== 按下检测到，初始位置: ${downEvent.position} ===")
                        
                        // 按下时开始录音
                        isPressed = true
                        onStartRecording()
                        Log.d("VoiceRecordButton", "=== 开始录音 ===")
                        
                        val initialY = downEvent.position.y
                        
                        // 统一的手势检测逻辑
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull()
                                
                                if (change != null) {
                                    if (change.pressed) {
                                        // 手指按住状态，继续跟踪拖动
                                        val currentY = change.position.y
                                        val upwardDrag = initialY - currentY // 向上拖动为正值
                                        
                                        Log.d("VoiceRecordButton", "拖动跟踪: 初始Y=$initialY, 当前Y=$currentY, 向上拖动距离=${upwardDrag}px, 阈值=${cancelThresholdPx}px")
                                        
                                        // 根据向上拖动距离判断是否进入取消状态
                                        val shouldCancel = upwardDrag > cancelThresholdPx
                                        
                                        // 状态变化时更新
                                        if (shouldCancel != isCancelling) {
                                            isCancelling = shouldCancel
                                            Log.d("VoiceRecordButton", "=== 取消状态变更: $isCancelling, 向上拖动距离: ${upwardDrag}px ===")
                                        }
                                        
                                        change.consume()
                                    } else {
                                        // 手指抬起，退出循环
                                        Log.d("VoiceRecordButton", "=== 检测到手指抬起 ===")
                                        break
                                    }
                                }
                            }
                        }
                        
                        Log.d("VoiceRecordButton", "=== 手指抬起，当前状态 - isPressed: $isPressed, isCancelling: $isCancelling ===")
                        
                        // 处理录音结果
                        if (isPressed) {
                            if (isCancelling) {
                                // 在取消状态下抬起手指 - 取消录音
                                Log.d("VoiceRecordButton", "=== 执行取消录音 ===")
                                onCancelRecording()
                            } else {
                                // 正常状态下抬起手指 - 发送录音
                                Log.d("VoiceRecordButton", "=== 执行发送录音 ===")
                                onSendRecording()
                            }
                        }
                        
                        // 重置所有状态
                        resetState()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 按钮文本
        val buttonText = when {
            !enabled && isProcessingVoice -> "Processing voice..."
            !enabled && isAIResponding -> "AI is responding..."
            !enabled -> "Disabled"
            else -> "Press and hold to speak"
        }
        
        Text(
            text = buttonText,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )
    }
}
