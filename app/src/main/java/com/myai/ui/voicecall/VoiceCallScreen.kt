package com.myai.ui.voicecall

import android.util.Log
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.myai.R

/**
 * 语音通话界面
 */
@Composable
fun VoiceCallScreen(
    viewModel: VoiceCallViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val callState by viewModel.callState.collectAsState()
    val indicatorMode by viewModel.indicatorMode.collectAsState()
    
    // 初始化ViewModel的Context
    LaunchedEffect(Unit) {
        viewModel.setViewModelContext(context)
        viewModel.startListening()
    }
    
    // 确保在离开页面时释放资源
    DisposableEffect(Unit) {
        onDispose {
            viewModel.endCall()
        }
    }
    
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 顶部区域：返回按钮
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                CallControlButton(
                    icon = Icons.Filled.Close,
                    tint = Color.Gray,
                    size = 36.dp,
                    onClick = onBackClick
                )
            }
            
            // 中间区域：AI头像和状态
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // AI头像动画
                    AiAvatar(callState)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 状态指示器
                    when (callState) {
                        is VoiceCallState.UserSpeaking -> {
                            StatusIndicator(indicatorMode)
                        }
                        is VoiceCallState.AIAnswering -> {
                            // 显示AI回复文本
                            Text(
                                text = (callState as VoiceCallState.AIAnswering).text,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                        is VoiceCallState.Loading -> {
                            Text("处理中...", color = Color.Gray)
                        }
                        is VoiceCallState.Error -> {
                            Text(
                                text = (callState as VoiceCallState.Error).message,
                                color = Color.Red,
                                textAlign = TextAlign.Center
                            )
                        }
                        is VoiceCallState.Muted -> {
                            Text("已静音", color = Color.Gray)
                        }
                    }
                }
            }
            
            // 底部区域：控制按钮
            CallControls(
                callState = callState,
                onMuteToggle = { viewModel.toggleMute() },
                onEndCall = onBackClick,
                onInterrupt = { 
                    if (callState is VoiceCallState.AIAnswering) {
                        viewModel.interruptAIResponse()
                    }
                },
                onStartRecording = {
                    viewModel.startListening()
                },
                onStopRecording = {
                    viewModel.stopListening(context)
                }
            )
        }
    }
}

/**
 * AI头像动画组件
 */
@Composable
fun AiAvatar(callState: VoiceCallState) {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.ai_avatar_animation)
    )
    
    // 动画缩放效果
    val scale by animateFloatAsState(
        targetValue = if (callState is VoiceCallState.AIAnswering) 1.1f else 1.0f,
        animationSpec = tween(durationMillis = 300),
        label = "AvatarScale"
    )
    
    Box(
        modifier = Modifier
            .size(180.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        LottieAnimation(
            composition = composition,
            iterations = LottieConstants.IterateForever,
            isPlaying = callState is VoiceCallState.AIAnswering,
            modifier = Modifier.fillMaxSize(0.8f)
        )
    }
}

/**
 * 状态指示器组件
 */
@Composable
fun StatusIndicator(mode: IndicatorMode) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        when (mode) {
            IndicatorMode.DOTS -> {
                // 静态三点
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    )
                }
            }
            IndicatorMode.DOTS_WAVE -> {
                // 带动画效果的三点
                val infiniteTransition = rememberInfiniteTransition(label = "DotWaveTransition")
                val dots = listOf(
                    infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(500),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot1Animation"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(500, delayMillis = 150),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot2Animation"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(500, delayMillis = 300),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot3Animation"
                    )
                )
                
                dots.forEachIndexed { index, animation ->
                    val scale = animation.value
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(8.dp * scale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            IndicatorMode.SQUARE -> {
                // 方块（中断AI回答）
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(12.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Red)
                )
            }
        }
    }
}

/**
 * 通话控制按钮组
 */
@Composable
fun CallControls(
    callState: VoiceCallState,
    onMuteToggle: () -> Unit,
    onEndCall: () -> Unit,
    onInterrupt: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 静音按钮
        val isMuted = callState is VoiceCallState.Muted
        MuteButton(
            isMuted = isMuted,
            onClick = onMuteToggle,
            enabled = callState !is VoiceCallState.AIAnswering && callState !is VoiceCallState.Loading
        )
        
        // 主要按钮（录音/停止）
        when {
            callState is VoiceCallState.AIAnswering -> {
                // 中断按钮
                InterruptButton(onClick = onInterrupt)
            }
            callState is VoiceCallState.UserSpeaking -> {
                // 按住说话按钮
                RecordButton(
                    onStartRecording = onStartRecording,
                    onStopRecording = onStopRecording
                )
            }
            callState is VoiceCallState.Muted -> {
                // 静音状态下禁用录音按钮
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Gray.copy(alpha = 0.3f))
                )
            }
            else -> {
                // 其他状态（加载或错误）下的占位
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Gray.copy(alpha = 0.3f))
                )
            }
        }
        
        // 结束通话按钮
        EndCallButton(onClick = onEndCall)
    }
}

/**
 * 静音按钮
 */
@Composable
fun MuteButton(
    isMuted: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isMuted) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.2f))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
            contentDescription = if (isMuted) "取消静音" else "静音",
            tint = if (isMuted) Color.White else Color.Gray,
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * 录音按钮
 */
@Composable
fun RecordButton(
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                )
            )
            .clickable(
                onClick = { /* 点击不触发任何操作 */ },
                enabled = false
            )
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // 注意：为了在代码中展示，这里使用了简化的触摸处理
        // 在实际应用中，应使用pointerInput和detectTapGestures进行处理
        
        // 临时模拟：使用普通点击触发开始/停止录音
        if (isPressed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        isPressed = false
                        onStopRecording()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("松开结束", color = Color.White, fontSize = 12.sp)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        isPressed = true
                        onStartRecording()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("按住说话", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

/**
 * 中断按钮
 */
@Composable
fun InterruptButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color.Red)
            .clickable { onClick() }
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = "中断",
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

/**
 * 结束通话按钮
 */
@Composable
fun EndCallButton(onClick: () -> Unit) {
    CallControlButton(
        icon = Icons.Filled.Close,
        backgroundColor = Color.Red,
        tint = Color.White,
        size = 48.dp,
        onClick = onClick
    )
}

/**
 * 通用控制按钮
 */
@Composable
fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    backgroundColor: Color = Color.Gray.copy(alpha = 0.2f),
    tint: Color = Color.Gray,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size / 2)
        )
    }
}
