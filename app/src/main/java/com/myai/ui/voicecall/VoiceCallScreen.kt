package com.myai.ui.voicecall

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.myai.R
import com.myai.ui.theme.MyAITheme

/**
 * 语音通话界面
 */
@Composable
fun VoiceCallScreen(
    uiState: VoiceCallUiState,
    actions: VoiceCallActions,
    modifier: Modifier = Modifier
) {
    // 在通话中不显示状态栏
    val context = LocalContext.current
    
    // 自定义过渡效果
    val scale = animateFloatAsState(
        targetValue = if (uiState is VoiceCallUiState.Error) 0.9f else 1f,
        label = "scale"
    )
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .scale(scale.value),
        contentAlignment = Alignment.Center
    ) {
        when (uiState) {
            is VoiceCallUiState.Loading -> {
                // 加载中界面
                Column(
                    modifier = Modifier
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Initializing voice call...")
                }
            }
            
            is VoiceCallUiState.Error -> {
                // 显示错误状态
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = uiState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { actions.onEndCall() }
                    ) {
                        Text("Return")
                    }
                }
            }
            
            is VoiceCallUiState.Success -> {
                // 正常通话内容
                VoiceCallContent(
                    callState = uiState.callState,
                    actions = actions,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * 语音通话界面内容
 */
@Composable
fun VoiceCallContent(
    callState: VoiceCallState,
    actions: VoiceCallActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // AI头像和状态
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // AI头像
                AiAvatar(callState)
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // 状态指示
                when (callState) {
                    is VoiceCallState.Loading -> {
                        StatusIndicator(IndicatorMode.DOTS)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Processing...", color = Color.Gray)
                    }
                    
                    is VoiceCallState.UserSpeaking -> {
                        StatusIndicator(IndicatorMode.DOTS_WAVE)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Is there anything you want to know?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    
                    is VoiceCallState.AIAnswering -> {
                        // 显示AI回复文本
                        Text(
                            text = callState.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                    
                    is VoiceCallState.Error -> {
                        Text(
                            text = callState.message,
                            color = Color.Red,
                            textAlign = TextAlign.Center
                        )
                    }
                    
                    is VoiceCallState.Muted -> {
                        Text("Muted", color = Color.Gray)
                    }
                }
            }
        }
        
        // 控制按钮
        CallControls(
            callState = callState,
            onMuteToggle = actions.onMuteToggle,
            onEndCall = actions.onEndCall,
            onInterrupt = actions.onInterrupt,
            onStartRecording = actions.onStartRecording,
            onStopRecording = actions.onStopRecording
        )
    }
}

/**
 * AI头像动画组件
 */
@Composable
fun AiAvatar(callState: VoiceCallState) {
    // 根据状态选择对应动画
    val assetName = when (callState) {
        is VoiceCallState.AIAnswering -> "response.json"
        is VoiceCallState.UserSpeaking -> "think.json"
        else -> "appear.json"
    }
    
    val composition by rememberLottieComposition(
        LottieCompositionSpec.Asset(assetName)
    )
    
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = true,  // 始终播放动画
        modifier = Modifier.size(240.dp)
    )
}

/**
 * 状态指示器组件 - 支持波浪动画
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
                // 增强版波浪动画的三点
                val infiniteTransition = rememberInfiniteTransition(label = "WaveTransition")
                
                // 每个点有两个动画：缩放和上下移动
                val dotsScale = listOf(
                    infiniteTransition.animateFloat(
                        initialValue = 0.8f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot1Scale"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 0.8f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                delayMillis = 200,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot2Scale"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 0.8f,
                        targetValue = 1.5f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                delayMillis = 400,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot3Scale"
                    )
                )
                
                // 上下移动的动画
                val dotsOffset = listOf(
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = -6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot1Offset"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = -6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                delayMillis = 200,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot2Offset"
                    ),
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = -6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                600,
                                delayMillis = 400,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "Dot3Offset"
                    )
                )
                
                dotsScale.forEachIndexed { index, scaleAnim ->
                    val scale = scaleAnim.value
                    val offset = dotsOffset[index].value
                    
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .offset(y = offset.dp)
                            .size(8.dp * scale)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    )
                                )
                            )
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
            .size(60.dp)
            .clip(CircleShape)
            .then(
                if (isMuted) {
                    // 静音状态：完整的灰色背景
                    Modifier.background(Color(0xFFC0C3C7))
                } else {
                    // 正常状态：浅色背景+白色边框
                    Modifier
                        .background(Color(0xFFF1F4F9))
                        .border(width = 1.dp, color = Color.White, shape = CircleShape)
                }
            )
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_call_to_mute),
            contentDescription = if (isMuted) "cancel mute" else "mute",
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun RecordButton(
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit
) {
    // 默认已在录音状态，所以初始值设为true
    var isRecording by remember { mutableStateOf(true) }
    var isPressed by remember { mutableStateOf(false) }
    
    // 默认自动开始录音
    LaunchedEffect(Unit) {
        if (isRecording) {
            onStartRecording()
        }
    }
    
    // 麦克风图标的动画效果（呼吸效果）
    val infiniteTransition = rememberInfiniteTransition(label = "MicPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                700,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "MicScale"
    )
    
    // 录音按钮使用更大的尺寸
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .then(
                if (isPressed || isRecording) {
                    // 录音中或按下状态：完整的灰色背景
                    Modifier.background(Color(0xFFC0C3C7))
                } else {
                    // 正常状态：浅色背景+白色边框
                    Modifier
                        .background(Color(0xFFF1F4F9))
                        .border(width = 1.dp, color = Color.White, shape = CircleShape)
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        // 等待手指松开
                        tryAwaitRelease()
                        
                        // 手指松开后切换录音状态
                        isPressed = false
                        isRecording = !isRecording
                        
                        if (isRecording) {
                            onStartRecording()
                        } else {
                            onStopRecording()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 录音图标
        Icon(
            painter = painterResource(id = R.drawable.ic_call_to_mute),
            contentDescription = if (isRecording) "停止录音" else "开始录音",
            tint = Color.Unspecified,
            modifier = Modifier
                .size(48.dp)
                .scale(if (isRecording) scale else 1f) // 录音时使用缩放动画
        )
    }
}

/**
 * 中断按钮
 */
@Composable
fun InterruptButton(onClick: () -> Unit) {
    var isPressed by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .then(
                if (isPressed) {
                    // 点击状态：完整的灰色背景
                    Modifier.background(Color(0xFFC0C3C7))
                } else {
                    // 正常状态：浅色背景+白色边框
                    Modifier
                        .background(Color(0xFFF1F4F9))
                        .border(width = 1.dp, color = Color.White, shape = CircleShape)
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        // 点击时立即触发中断
                        onClick()
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = "中断",
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * 结束通话按钮
 */
@Composable
fun EndCallButton(onClick: () -> Unit) {
    var isPressed by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(CircleShape)
            .then(
                if (isPressed) {
                    // 点击状态：完整的灰色背景
                    Modifier.background(Color(0xFFC0C3C7))
                } else {
                    // 正常状态：浅色背景+白色边框
                    Modifier
                        .background(Color(0xFFF1F4F9))
                        .border(width = 1.dp, color = Color.White, shape = CircleShape)
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_call_to_end),
            contentDescription = "结束通话",
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * 语音通话界面的全状态预览
 */
@Preview(showBackground = true, group = "VoiceCall")
@Composable
fun VoiceCallPreview(
    @PreviewParameter(VoiceCallUiStateProvider::class) uiState: VoiceCallUiState
) {
    MyAITheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            VoiceCallScreen(
                uiState = uiState,
                actions = previewVoiceCallActions()
            )
        }
    }
}

/**
 * 加载状态预览
 */
@Preview(showBackground = true, group = "VoiceCall-States")
@Composable
fun VoiceCallLoadingPreview() {
    MyAITheme {
        VoiceCallScreen(
            uiState = VoiceCallUiState.Loading,
            actions = previewVoiceCallActions()
        )
    }
}

/**
 * 用户说话状态预览
 */
@Preview(showBackground = true, group = "VoiceCall-States")
@Composable
fun VoiceCallUserSpeakingPreview() {
    MyAITheme {
        VoiceCallScreen(
            uiState = VoiceCallUiState.Success(VoiceCallState.UserSpeaking),
            actions = previewVoiceCallActions()
        )
    }
}

/**
 * AI回答状态预览
 */
@Preview(showBackground = true, group = "VoiceCall-States")
@Composable
fun VoiceCallAIAnsweringPreview() {
    MyAITheme {
        VoiceCallScreen(
            uiState = VoiceCallUiState.Success(VoiceCallState.AIAnswering("我是AI助手，很高兴为您服务。有什么我可以帮助您的吗？")),
            actions = previewVoiceCallActions()
        )
    }
}

/**
 * 错误状态预览
 */
@Preview(showBackground = true, group = "VoiceCall-States")
@Composable
fun VoiceCallErrorPreview() {
    MyAITheme {
        VoiceCallScreen(
            uiState = VoiceCallUiState.Error("网络连接错误，请检查网络后重试"),
            actions = previewVoiceCallActions()
        )
    }
}
