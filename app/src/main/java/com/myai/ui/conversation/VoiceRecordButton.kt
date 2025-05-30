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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 上划取消录音按钮组件
 * 处理按住开始录音、上划取消录音的手势
 */
@Composable
fun VoiceRecordButton(
    onStartRecording: () -> Unit,
    onSendRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 状态管理
    var isRecording by remember { mutableStateOf(false) }
    var isCancelling by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    // 上滑取消阈值（超过此值视为取消录音）
    val cancelThresholdPx = with(density) { 80.dp.toPx() }
    
    // 根据取消状态动画过渡颜色
    val backgroundColor by animateFloatAsState(
        targetValue = if (isCancelling) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 200,
            easing = FastOutSlowInEasing
        ),
        label = "backgroundColorAnimation"
    )
    
    // 混合颜色：从紫色到红色
    val currentBgColor = androidx.compose.ui.graphics.lerp(
        Color(0xFFEEF0FF), // 紫色
        Color(0xFFFEE6E6), // 红色
        backgroundColor
    )
    
    // 文本颜色
    val textColor = if (isCancelling) Color(0xFFF44336) else Color(0xFF000000)
    
    // 当前显示的文本
    val buttonText = if (!isRecording) {
        "Press and hold to speak"
    } else if (isCancelling) {
        "Release to cancel"
    } else {
        "Slide up to cancel"
    }

    // 按钮容器
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(45.dp)
            .clip(RoundedCornerShape(22.5.dp))
            .background(
                if (isRecording) currentBgColor else Color(0xFFFFFFFF)
            )
            // 使用pointerInput处理按压和拖动
            .pointerInput(Unit) {
                coroutineScope {
                    var wasRecordingOnPress = false
                    
                    // 监听按下和松开事件
                    while (true) {
                        // 等待按下事件
                        val downEvent = awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                        }
                        
                        // 记录按下时刻是否已在录音
                        wasRecordingOnPress = isRecording
                        
                        // 按下时开始录音（如果尚未开始）
                        if (!isRecording) {
                            isRecording = true
                            onStartRecording()
                            Log.d("VoiceRecordButton", "开始录音")
                        }
                        
                        // 重置拖动状态
                        dragOffsetY = 0f
                        isCancelling = false
                        
                        // 启动拖动检测协程
                        launch {
                            // 检测拖动
                            var currentPosition = downEvent.position
                            awaitPointerEventScope {
                                // 持续检测手指移动
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val dragEvent = event.changes.firstOrNull()
                                    
                                    if (dragEvent != null && dragEvent.pressed) {
                                        // 计算垂直拖动距离
                                        val newY = dragEvent.position.y
                                        val deltaY = currentPosition.y - newY // 向上为正
                                        
                                        dragOffsetY += deltaY
                                        currentPosition = dragEvent.position
                                        
                                        // 判断是否达到取消阈值
                                        isCancelling = dragOffsetY > cancelThresholdPx
                                        
                                        // 记录日志
                                        Log.d(
                                            "VoiceRecordButton",
                                            "拖动：deltaY=$deltaY, 总偏移=$dragOffsetY, 阈值=$cancelThresholdPx, 取消=$isCancelling"
                                        )
                                        
                                        dragEvent.consume()
                                    } else {
                                        // 手指抬起或取消，退出循环
                                        break
                                    }
                                }
                            }
                        }
                        
                        // 等待手指抬起
                        awaitPointerEventScope {
                            waitForUpOrCancellation()
                        }
                        
                        // 手指抬起时处理录音结果
                        if (isRecording) {
                            isRecording = false
                            
                            if (isCancelling) {
                                // 取消录音
                                Log.d("VoiceRecordButton", "取消录音")
                                onCancelRecording()
                            } else {
                                // 发送录音
                                Log.d("VoiceRecordButton", "发送录音")
                                onSendRecording()
                            }
                            
                            // 重置状态
                            dragOffsetY = 0f
                            isCancelling = false
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // 按钮文本
        Text(
            text = buttonText,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = if (isCancelling) FontWeight.Bold else FontWeight.Normal
        )
    }
}
