package com.myai.ui.conversation

import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.myai.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.io.path.ExperimentalPathApi

// ArchShape for the bottom recording UI - 更大、更饱满的弧形
@ExperimentalPathApi
private val ArchShapeNew = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    val arcHeight = height * 0.85f // Arc takes 85% of the height for a more pronounced curve
    
    // 绘制更饱满的弧形
    moveTo(0f, height)
    lineTo(0f, height - arcHeight)
    // 使用三次贝塞尔曲线绘制弧形
    cubicTo(
        x1 = width * 0.25f, y1 = height * 0.05f, // 上移控制点使弧形更饱满
        x2 = width * 0.75f, y2 = height * 0.05f,
        x3 = width, y3 = height - arcHeight
    )
    lineTo(width, height)
    close()
}

private val ArchShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    // 创建弧形顶部
    moveTo(0f, height)
    lineTo(0f, height * 0.2f)
    quadraticTo(width * 0.5f, -height * 0.1f, width, height * 0.2f)
    lineTo(width, height)
    close()
}


@OptIn(ExperimentalPathApi::class)
@Composable
fun VoiceRecordingView(
    amplitude: Float,
    onStopRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 状态管理
    var isCancelling by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    
    // 上滑取消阈值
    val cancelThreshold = 100.dp
    val cancelThresholdPx = with(density) { cancelThreshold.toPx() }
    
    // 根据状态计算颜色
    val bgColor = if (isCancelling) {
        Color(0xFFF44336) // 红色表示取消
    } else {
        Color(0xFF8376FF) // 紫色背景 - 与设计稿一致的紫色
    }
    
    // 添加动画效果
    val infiniteTransition = rememberInfiniteTransition(label = "waveAnimation")
    val waveAnimationValue = infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveAmplitude"
    ).value
    
    // 整个全屏容器 - 确保录音UI在最上层，完全遮挡底部内容
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x80000000)) // 半透明灰色蒙层
            .pointerInput(Unit) {
                coroutineScope {
                    // 检测上滑手势
                    launch {
                        detectDragGestures(
                            onDragStart = { _ ->
                                dragOffset = 0f
                                isCancelling = false
                            },
                            onDragEnd = {
                                // 检测是否需要取消录音
                                // 只有在上滑到阈值状态下（界面变红）松手才取消录音
                                if (isCancelling) {
                                    Log.d("VoiceRecordingView", "上滑状态下松手，取消录音")
                                    onStopRecording()
                                } else {
                                    // 正常松手，发送录音
                                    Log.d("VoiceRecordingView", "正常松手，发送录音")
                                    onStopRecording()
                                }
                                // 重置状态
                                dragOffset = 0f
                                isCancelling = false
                            },
                            onDragCancel = {
                                dragOffset = 0f
                                isCancelling = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                // 计算垂直拖动的距离
                                dragOffset -= dragAmount.y // 向上拖动时y为负值，所以要取反
                                
                                // 根据拖动距离判断是否达到取消阈值
                                isCancelling = dragOffset > cancelThresholdPx
                                
                                Log.d(
                                    "VoiceRecordingView",
                                    "拖动状态: 偏移=$dragOffset, 阈值=$cancelThresholdPx, 是否取消=$isCancelling"
                                )
                            }
                        )
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        // 录音界面布局
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Bottom
        ) {
            // 1. 顶部提示文本
            Box(
                modifier = Modifier
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isCancelling) "Release to cancel" else "Release to send. Slide up to cancel",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            // 2. 弧形区域与波形 - 增大高度并优化波形显示
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp) // 增加高度使弧形更饱满
                    .clip(ArchShape)
                    .background(bgColor),// 根据取消状态变化颜色
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 波纹状声波指示器 - 使用更紧凑的波形设计
                    // 用更紧凑的波形设计，完全符合设计稿
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.8f) // 根据设计稿调整宽度
                            .height(30.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 使用符合设计稿的波形效果 - 紧凑均匀的线条
                        for (i in 0 until 32) {
                            // 应用波形动画和真实振幅数据
                            val animatedAmplitude = amplitude * waveAnimationValue
                            
                            // 计算每个线条的高度，设计稿中的波形是均匀分布的
                            val percent = if (i % 2 == 0) {
                                (0.4f + (animatedAmplitude / 100f) * 0.6f).coerceIn(0.4f, 1.0f)
                            } else {
                                (0.3f + (animatedAmplitude / 100f) * 0.4f).coerceIn(0.3f, 0.7f)
                            }
                            
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp) // 均匀间距
                                    .width(1.dp) // 更紧凑的线条
                                    .height((20 * percent).dp) // 调整高度
                                    .background(
                                        if (isCancelling) Color.Red.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.7f),
                                        RoundedCornerShape(0.5.dp)
                                    ) // 根据取消状态改变颜色
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(30.dp))
                    
                    // 3. 底部麦克风按钮 - 使用圆角矩形并将其放在紫色区域内
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        // 圆角矩形按钮
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth()
                                .height(48.dp)
                                .shadow(4.dp, RoundedCornerShape(25.dp))
                                .clip(RoundedCornerShape(25.dp))
                                .background(if (isCancelling) Color(0xFFFEE6E6) else Color.White.copy(alpha = 0.9f))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 声波图标
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_call),
                                    contentDescription = "Sound Wave",
                                    tint = if (isCancelling) Color(0xFFF44336) else Color(0xFF8376FF),
                                    modifier = Modifier.size(24.dp)
                                )
                                
                                // 文本
                                Text(
                                    text = if (isCancelling) "Release to cancel" else "Release to send. Slide up to cancel",
                                    color = if (isCancelling) Color(0xFFF44336) else Color.Black.copy(alpha = 0.7f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
            
        }
    }
}


@Preview
@Composable
fun VoiceRecordingViewPreview() {
    VoiceRecordingView(1f, onStopRecording = {})
}