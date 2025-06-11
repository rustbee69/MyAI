package com.myai.ui.conversation

import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import kotlin.io.path.ExperimentalPathApi

// 弧形形状 - 根据设计稿调整
private val ArchShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    
    // 创建弧形顶部，更符合设计稿
    moveTo(0f, height)
    lineTo(0f, height * 0.3f) // 降低弧形起点
    
    // 使用三次贝塞尔曲线创建更自然的弧形
    cubicTo(
        x1 = width * 0.15f, y1 = height * 0.05f, // 第一个控制点
        x2 = width * 0.85f, y2 = height * 0.05f, // 第二个控制点
        x3 = width, y3 = height * 0.3f           // 终点
    )
    
    lineTo(width, height)
    close()
}

/**
 * 录音浮层UI - 重新设计以完全符合设计稿需求
 * @param amplitude 音频振幅，用于驱动波形动画
 * @param isCancelling 是否处于取消状态（上划红色状态）
 * @param onRecordingComplete 录音完成回调，用于立即显示占位消息
 * @param modifier 修饰符
 */
@Composable
fun VoiceRecordingOverlay(
    amplitude: Float,
    isCancelling: Boolean = false,
    onRecordingComplete: (Boolean) -> Unit = { _ -> }, // 添加录音完成回调，参数表示是否取消
    modifier: Modifier = Modifier
) {
    // 添加状态变化日志
    LaunchedEffect(isCancelling) {
        Log.d("VoiceRecordingOverlay", "=== 浮层取消状态变化: isCancelling = $isCancelling ===")
    }
    
    LaunchedEffect(amplitude) {
        if (amplitude > 3f) {
            Log.d("VoiceRecordingOverlay", "说话状态: amplitude = $amplitude")
        } else if (amplitude == 0f) {
            Log.d("VoiceRecordingOverlay", "静音状态: amplitude = $amplitude")
        }
    }
    
    // 根据取消状态选择主题颜色 - 增强对比度
    val primaryColor = if (isCancelling) {
        Color(0xFFDC2626) // 取消状态：更鲜艳的红色
    } else {
        Color(0xFF8376FF) // 正常状态：紫色
    }
    
    val waveColor = if (isCancelling) {
        Color( 0xFFFF4D72) // 取消状态：红色波形，更明显
    } else {
        Color.Black // 正常状态：深色波形
    }
    
    val backgroundColor = Color(0xFFF0F5FA) // 紫色背景
    
    Log.d("VoiceRecordingOverlay", "=== 渲染浮层 - isCancelling: $isCancelling, primaryColor: $primaryColor ===")
    
    // 波形动画 - 优化动画参数
    val infiniteTransition = rememberInfiniteTransition(label = "waveAnimation")
    val waveAnimationValue by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing), // 稍微减慢动画
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveAnimation"
    )
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)), // Add semi-transparent background scrim
        contentAlignment = Alignment.BottomCenter
    ) {
        // 顶部提示文本 - 在拱形外部显示
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 180.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = if (isCancelling) "Release to cancel" else "Release to send. Slide up to cancel",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        
        // 弧形背景容器 - 调整高度到160dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp) // 根据设计稿调整为160dp
                .clip(ArchShape)
                .background(backgroundColor),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp), // 减少底部间距
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp) // 减少间距
            ) {
                // 声纹波浪显示区域
                WaveformDisplay(
                    amplitude = amplitude,
                    animationValue = waveAnimationValue,
                    waveColor = waveColor,
                    modifier = Modifier
                        .fillMaxWidth(0.7f) // 减少宽度让波形更集中
                        .height(12.dp) // 调整高度适应新的容器
                )
                
                // 底部提示按钮
                RecordingIndicatorButton(
                    isCancelling = isCancelling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
            }
        }
    }
}

/**
 * 波形显示组件 - 优化为两种状态：静音状态（均匀高度）和说话状态（变化高度）
 */
@Composable
private fun WaveformDisplay(
    amplitude: Float,
    animationValue: Float,
    waveColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 判断是否在说话（振幅大于阈值）
        val isSpeaking = amplitude > 3f
        
        // 生成波形线条 - 30条线条更符合设计稿
        repeat(30) { index ->
            val heightPercent = if (isSpeaking) {
                // 说话状态：创建更自然的波形模式
                val wavePattern = listOf(
                    0.3f, 0.5f, 0.8f, 0.9f, 0.7f, 0.4f, 0.2f, 0.6f, 0.85f, 0.75f,
                    0.4f, 0.3f, 0.7f, 0.95f, 0.8f, 0.5f, 0.25f, 0.6f, 0.8f, 0.7f,
                    0.45f, 0.3f, 0.65f, 0.9f, 0.75f, 0.5f, 0.3f, 0.55f, 0.8f, 0.6f
                )
                
                val baseHeight = wavePattern[index % wavePattern.size]
                
                // 应用振幅变化和动画
                val amplitudeMultiplier = (amplitude / 50f).coerceIn(0.5f, 1.2f)
                val animatedHeight = baseHeight * amplitudeMultiplier * animationValue
                
                animatedHeight.coerceIn(0.25f, 1.0f)
            } else {
                // 静音状态：所有线条都是相同的低高度，模拟平静状态
                0.25f
            }
            
            Box(
                modifier = Modifier
                    .padding(horizontal = 1.dp)
                    .width(3.dp) // 稍微加宽线条
                    .height((32 * heightPercent).dp) // 调整最大高度适应新容器
                    .background(
                        color = waveColor,
                        shape = RoundedCornerShape(1.5.dp) // 更圆润的线条
                    )
            )
        }
    }
}

/**
 * 录音指示按钮
 */
@Composable
private fun RecordingIndicatorButton(
    isCancelling: Boolean,
    modifier: Modifier = Modifier
) {
    val contentColor = if (isCancelling) {
        Color(0xFFDC2626) // 红色内容 - 更鲜艳，与主色调一致
    } else {
        Color(0xFF8376FF) // 紫色内容
    }
    
    val text = if (isCancelling) {
        "Release to cancel"
    } else {
        "Release to send"
    }
    
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(8.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .then(
                if (isCancelling) {
                    Modifier.background(Color(0xFFFF4D72))
                } else {
                    Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFD49FFF),
                                Color(0xFFC3C8FF)
                            )
                        )
                    )
                }
            
            ),
        contentAlignment = Alignment.Center
    ) {
        // 声波图标
        Icon(
            painter = painterResource(id = R.drawable.ic_recording),
            contentDescription = "Recording",
            tint = Color.Unspecified,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * 在ConversationScreen中使用的示例:
 * 
 * VoiceRecordingOverlay(
 *     amplitude = amplitude,
 *     isCancelling = isCancelling,
 *     onRecordingComplete = { isCancelled ->
 *         if (!isCancelled) {
 *             // 录音完成后的处理已在ConversationViewModel.stopVoiceRecording()中实现：
 *             // 1. 立即显示一条带有加载状态的用户消息（三个点）
 *             // 2. 发送录音到后端进行转写
 *             // 3. 当转写完成后，更新消息内容并自动发送
 *         }
 *     }
 * )
 */

// 预览
@Preview(showBackground = true)
@Composable
private fun VoiceRecordingOverlayPreview() {
    Column {
        // 正常状态
        Box(modifier = Modifier.height(300.dp)) {
            VoiceRecordingOverlay(
                amplitude = 50f,
                isCancelling = false
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 取消状态
        Box(modifier = Modifier.height(300.dp)) {
            VoiceRecordingOverlay(
                amplitude = 75f,
                isCancelling = true
            )
        }
    }
}
