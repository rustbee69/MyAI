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
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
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
        targetValue = 1f,  // 始终保持原始大小，不再需要Error状态下的缩放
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
    // 应用渐变背景
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE6EEFF), // 浅蓝色渐变开始
                        Color(0xFFF2F5FC)  // 浅白色渐变结束
                    )
                )
            )
    ) {
        // 主要内容布局
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 上部空白区域
            Spacer(modifier = Modifier.height(32.dp))
            
            // AI头像和状态 - 中间区域
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // AI头像
                    AiAvatar(callState)
                    
                    Spacer(modifier = Modifier.height(48.dp))
                    
                    // 状态指示
                    when (callState) {
                        is VoiceCallState.Loading -> {
                            StatusIndicator(IndicatorMode.DOTS)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Processing...", color = Color.Gray)
                        }
                        
                        is VoiceCallState.UserSpeaking -> {
                            StatusIndicator(IndicatorMode.DOTS_WAVE)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Is there anything you want to know?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                        
                        is VoiceCallState.Recording -> {
                            StatusIndicator(IndicatorMode.DOTS_WAVE)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Recording your voice...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                        
                        is VoiceCallState.AIAnswering -> {
                            // AI回答时显示文本
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                callState.text,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                        
                        is VoiceCallState.Muted -> {
                            StatusIndicator(IndicatorMode.DOTS)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "Microphone is muted",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                        
                        is VoiceCallState.Error -> {
                            Text(
                                callState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                            )
                        }
                    }
                }
            }
            
            // 底部控制区域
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
}

/**
 * AI头像动画组件
 */
@Composable
fun AiAvatar(callState: VoiceCallState) {
    // 根据状态选择对应动画
    val assetName = when (callState) {
        is VoiceCallState.AIAnswering -> "response.json"
        is VoiceCallState.UserSpeaking, VoiceCallState.Recording -> "think.json"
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
    // 显示中断按钮 - 当AI正在回答时
    if (callState is VoiceCallState.AIAnswering) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            InterruptButton(onClick = onInterrupt)
        }
    }
    
    // 底部控制按钮
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 记录前一个状态的静音状态以便在转换时保持一致性
        // 使用remember保存用户的静音选择
        val userMuteChoice = remember { mutableStateOf(false) }
        
        // 静音按钮状态
        val isMuted = when (callState) {
            // 明确的静音状态
            is VoiceCallState.Muted -> {
                // 在转到静音状态时记录用户选择
                userMuteChoice.value = true
                true
            }
            // AI回答时，使用状态中保存的用户静音意图
            is VoiceCallState.AIAnswering -> {
                // 在AIAnswering状态中已经有isUserMuted字段
                userMuteChoice.value = callState.isUserMuted
                callState.isUserMuted
            }
            // 加载状态时保持与前一个状态相同的静音样式
            is VoiceCallState.Loading -> {
                // 保持用户先前的静音选择
                userMuteChoice.value
            }
            // 其他状态下重置用户选择
            else -> {
                userMuteChoice.value = false
                false
            }
        }
        
        // 检查是否有权限错误
        val permissionError = when {
            callState is VoiceCallState.Error &&
                    callState.message.contains("permission", ignoreCase = true) -> true
            
            else -> false
        }
        
        // 麦克风按钮
        MuteButton(
            isMuted = isMuted,
            onClick = onMuteToggle,
            // 当AI回答或加载时按钮仍然禁用，但保留用户选择的视觉样式
            enabled = callState !is VoiceCallState.AIAnswering &&
                    callState !is VoiceCallState.Loading &&
                    !permissionError, // 权限被拒绝时禁用按钮
            isRecording = callState is VoiceCallState.UserSpeaking
        )
        
        // 结束通话按钮
        EndCallButton(onClick = onEndCall)
    }
}

/**
 * 静音按钮
 */
/**
 * 通用圆形图标按钮组件，用于语音通话各种控制按钮
 */
@Composable
fun CircleIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 60.dp,
    iconSize: Dp = 28.dp,
    iconPainter: Painter,
    contentDescription: String? = null,
    tint: Color = Color.Unspecified,
    backgroundColor: Color = Color(0xFFF1F4F9),
    pressedColor: Color = Color(0xFFC0C3C7),
    showBorder: Boolean = true,
    borderColor: Color = Color.White,
    borderWidth: Dp = 1.dp
) {
    // 使用一个InteractionSource来协调所有交互
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    
    // 监听点击状态变化
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> isPressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> isPressed = false
            }
        }
    }
    
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (isPressed || !enabled) {
                    // 点击状态或禁用状态：灰色背景
                    Modifier.background(pressedColor)
                } else {
                    // 正常状态：背景色+可选边框
                    Modifier
                        .background(backgroundColor)
                        .then(
                            if (showBorder) {
                                Modifier.border(
                                    width = borderWidth,
                                    color = borderColor,
                                    shape = CircleShape
                                )
                            } else {
                                Modifier
                            }
                        )
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null, // 我们自己处理点击反馈，所以不需要系统的indication
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = iconPainter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun MuteButton(
    isMuted: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    isRecording: Boolean = false
) {
    CircleIconButton(
        onClick = onClick,
        enabled = enabled,
        iconPainter = painterResource(id = if (isMuted) R.drawable.ic_call_muted else R.drawable.ic_call_to_mute),
        contentDescription = if (isMuted) "Unmute" else "Mute"
    )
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
 * 中断按钮 - 在AI回答时在文字上方显示
 */
@Composable
fun InterruptButton(onClick: () -> Unit) {
    var isPressed by remember { mutableStateOf(false) }
    
    // 中断按钮使用更明显的按钮样式
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = "Tap to interrupt",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

/**
 * 结束通话按钮
 */
@Composable
fun EndCallButton(onClick: () -> Unit) {
    CircleIconButton(
        onClick = onClick,
        iconPainter = painterResource(id = R.drawable.ic_call_to_end),
        contentDescription = "结束通话"
    )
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
 * 错误状态预览 - 使用Success状态包装Error VoiceCallState
 */
@Preview(showBackground = true, group = "VoiceCall-States")
@Composable
fun VoiceCallStateErrorPreview() {
    MyAITheme {
        VoiceCallScreen(
            uiState = VoiceCallUiState.Success(VoiceCallState.Error("网络连接错误，请检查网络后重试")),
            actions = previewVoiceCallActions()
        )
    }
}
