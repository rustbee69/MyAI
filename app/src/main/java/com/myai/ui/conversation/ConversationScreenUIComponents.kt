package com.myai.ui.conversation

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.data.model.Message
import com.myai.data.model.MessageRole
import com.myai.data.user.IUserManager
import kotlinx.coroutines.delay
import org.koin.java.KoinJavaComponent
import kotlin.math.max
import kotlin.math.min

/**
 * 会话按钮类型枚举
 */
enum class ConversationActionType(
    val text: String,
    val selectedIcon: Int,
    val unselectedIcon: Int
) {
    THINK_DEEPLY(
        "Think Deeply",
        R.drawable.ic_conversation_think_deeply_selected,
        R.drawable.ic_conversation_think_deeply_unselected
    ),
    SEARCH_ONLINE(
        "Search Online",
        R.drawable.ic_conversation_search_online_selected,
        R.drawable.ic_conversation_search_online_unselected
    ),
    WORKING_MODE(
        "Working Mode",
        R.drawable.ic_conversation_workink_mode_selected,
        R.drawable.ic_conversation_workink_mode_unselected
    )
}

/**
 * 底部输入区域组件
 * 整合消息输入框和操作按钮
 * 当AI正在回答时，显示打断按钮
 */
@Composable
fun BottomInputArea(
    messageInput: String,
    isVoiceMode: Boolean,
    thinkDeeplySelected: Boolean,
    searchOnlineSelected: Boolean,
    workingModeSelected: Boolean,
    isRecording: Boolean = false,
    recordingAmplitude: Float = 0f,
    onMessageInputChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleVoiceMode: (Boolean) -> Unit,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onCancelVoiceRecording: () -> Unit,
    onCancellingChange: (Boolean) -> Unit = {},
    onToggleThinkDeeply: (Boolean) -> Unit,
    onToggleSearchOnline: (Boolean) -> Unit,
    onToggleWorkingMode: (Boolean) -> Unit,
    keyboardController: SoftwareKeyboardController?,
    isAIResponding: Boolean,
    isProcessingVoice: Boolean = false,  // 新增语音处理状态参数
    onInterrupt: () -> Unit = {}
) {
    // 添加日志跟踪状态
    Log.d("BottomInputArea", "isAIResponding: $isAIResponding, isProcessingVoice: $isProcessingVoice")
    // 底部弹性输入区域容器
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            // 添加底部阴影线
            .drawWithContent {
                drawContent()
                drawLine(
                    color = Color(0xFFEEEEEE),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .animateContentSize() // 添加内容大小变化动画
    ) {
        // 输入框和发送按钮
        MessageInputField(
            messageInput = messageInput,
            isVoiceMode = isVoiceMode,
            isRecording = isRecording,
            recordingAmplitude = recordingAmplitude,
            onMessageInputChanged = onMessageInputChanged,
            onSendMessage = onSendMessage,
            onToggleVoiceMode = onToggleVoiceMode,
            onStartVoiceRecording = onStartVoiceRecording,
            onStopVoiceRecording = onStopVoiceRecording,
            onCancelVoiceRecording = onCancelVoiceRecording,
            onCancellingChange = onCancellingChange,
            keyboardController = keyboardController,
            isAIResponding = isAIResponding,
            isProcessingVoice = isProcessingVoice,  // 传递语音处理状态
            onInterrupt = onInterrupt
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // 功能按钮区域 - 使用动画来展现
        AnimatedVisibility(visible = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                ActionButton(
                    actionType = ConversationActionType.THINK_DEEPLY,
                    selected = thinkDeeplySelected,
                    onClick = { onToggleThinkDeeply(!thinkDeeplySelected) }
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                ActionButton(
                    actionType = ConversationActionType.SEARCH_ONLINE,
                    selected = searchOnlineSelected,
                    onClick = { onToggleSearchOnline(!searchOnlineSelected) }
                )
                
                Spacer(modifier = Modifier.width(8.dp))
                
                ActionButton(
                    actionType = ConversationActionType.WORKING_MODE,
                    selected = workingModeSelected,
                    onClick = { onToggleWorkingMode(!workingModeSelected) }
                )
            }
        }
    }
}

@Composable
fun ActionButton(
    actionType: ConversationActionType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (selected) Color(0x80C3C8FF) else Color(0xFFF5F5F5)
    val textColor = if (selected) Color(0xFF3D4A8E) else Color(0xFF333333)
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .background(backgroundColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // 使用枚举中定义的图标资源
            val iconRes = if (selected) actionType.selectedIcon else actionType.unselectedIcon
            
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = actionType.text,
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            
            Spacer(modifier = Modifier.width(2.dp))
            
            Text(
                text = actionType.text,
                color = textColor,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun ActionButtonPreview() {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .background(Color.White),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Selected state
        ActionButton(
            actionType = ConversationActionType.THINK_DEEPLY,
            selected = true,
            onClick = {}
        )
        
        // Unselected state
        ActionButton(
            actionType = ConversationActionType.SEARCH_ONLINE,
            selected = false,
            onClick = {}
        )
        
        // Another button
        ActionButton(
            actionType = ConversationActionType.WORKING_MODE,
            selected = true,
            onClick = {}
        )
    }
}

/**
 * 思考内容显示组件
 * 用于显示AI的思考过程，带有特殊的样式和动画
 */
@Composable
fun ThinkingContentDisplay(
    thinkingContent: String,
    isGenerating: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 使用Column包装整个思考内容，确保适当的间距
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        // 思考内容区域
        Box(
            modifier = Modifier
                .fillMaxWidth()
                //.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min)
            ) {
                // 左侧装饰线 - 高度自适应内容
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(
                            color = Color(0xFFD9D9D9),
                            //shape = RoundedCornerShape(1.5.dp)
                        )
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // 思考内容
                if (thinkingContent.isNotEmpty()) {
                    Text(
                        text = thinkingContent,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = Color(0x990000000),
                        modifier = Modifier.weight(1f)
                    )
                } else if (isGenerating) {
                    // 显示思考中的动画点
                    Text(
                        text = "...",
                        fontSize = 12.sp,
                        color = Color(0x990000000)
                    )
                }
            }
        }
    }
}

@Composable
fun MessageItem(
    message: Message,
    isGenerating: Boolean = false, // 标识当前消息是否正在生成中
    isInterrupted: Boolean = false // 标识是否已经点击打断按钮
) {
    val isUserMessage = message.isUserMessage
    val alignment = if (isUserMessage) Alignment.CenterEnd else Alignment.CenterStart
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFD49FFF), Color(0xFFC3C8FF)),
        startX = 0f,
        endX = Float.POSITIVE_INFINITY
    )
    
    // 记住该消息是否已经完成了动画展示
    val animationCompleted = remember(message.id) { mutableStateOf(isUserMessage) }
    
    // Track the displayed text for assistant messages
    var displayedText by remember(message.id) { mutableStateOf(if (isUserMessage || !isGenerating) message.content else "") }
    
    // 当AI消息为空时，显示加载点
    var emptyAIResponse = !isUserMessage && message.content.isBlank()
    
    // 当用户消息内容为"..."时，也显示加载点（用于语音录音转写中）
    var userLoadingMessage = isUserMessage && message.content == "..."
    
    // 需要显示加载点的情况：AI消息为空 或 用户消息为"..."
    val shouldShowLoadingDots = emptyAIResponse || userLoadingMessage
    
    // 强制实现: 在打断时绝对使用静态的"..."
    Log.d(
        "MessageItem",
        "消息 ${message.id} - 初始化显示, isUserMessage=$isUserMessage, shouldShowLoadingDots=$shouldShowLoadingDots, isInterrupted=$isInterrupted, isGenerating=$isGenerating"
    )
    
    // 静态显示替代动画显示
    // 如果消息被打断，始终显示固定的"..."
    // 否则根据需要显示不同数量的点
    val dotCount = remember { mutableStateOf(3) } // 默认三个点
    
    // 当有打断状态更新时，确保是固定的三个点
    LaunchedEffect(isInterrupted) {
        Log.d("MessageItem", "消息 ${message.id} - 打断状态更新: isInterrupted=$isInterrupted")
        if (isInterrupted) {
            dotCount.value = 3  // 固定三个点
            Log.d("MessageItem", "消息 ${message.id} - 检测到打断，设置固定的三个点")
        }
    }
    
    // 如果没有打断且需要动画，才使用动画
    if (!isInterrupted && shouldShowLoadingDots) {
        LaunchedEffect(key1 = Unit) {
            try {
                // 检查打断状态
                if (isInterrupted) {
                    dotCount.value = 3
                    Log.d("MessageItem", "消息 ${message.id} - 初始化时检测到打断，设置固定的三个点")
                    return@LaunchedEffect
                }
                
                // 定时更新点的数量
                while (true) {
                    if (isInterrupted) {
                        dotCount.value = 3
                        Log.d("MessageItem", "消息 ${message.id} - 循环中检测到打断，结束动画")
                        break
                    }
                    
                    // 强制自定义固定的数量
                    dotCount.value = if (isInterrupted) 3 else ((dotCount.value % 3) + 1)
                    Log.d(
                        "MessageItem",
                        "消息 ${message.id} - 更新点的数量: ${dotCount.value}, isInterrupted=$isInterrupted"
                    )
                    delay(300)
                }
            } catch (e: Exception) {
                Log.e("MessageItem", "消息 ${message.id} - 动画异常: ${e.message}")
            }
        }
    }
    
    // 确定最终显示的内容
    val dotsContent = when {
        !shouldShowLoadingDots -> "" // 非加载状态不显示点
        isInterrupted -> "..." // 打断状态始终显示三个点
        else -> ".".repeat(dotCount.value) // 非打断状态显示动态点数
    }
    
    Log.d(
        "MessageItem",
        "消息 ${message.id} - 实际显示内容: '$dotsContent', isInterrupted=$isInterrupted, dotCount=${dotCount.value}"
    )
    
    
    Log.d(
        "MessageItem",
        "消息 ${message.id} - 最终显示: dotsContent='$dotsContent', isInterrupted=$isInterrupted"
    )
    
    
    // 特别添加一个额外的副作用来确保在打断时停止动画
    DisposableEffect(isInterrupted) {
        if (isInterrupted) {
            Log.d("MessageItem", "消息 ${message.id} - DisposableEffect 检测到打断状态")
        }
        onDispose {}
    }
    
    // 只有当消息是AI消息且正在生成时才应用打字机效果
    LaunchedEffect(message.id, message.content) {
        // 用户消息无需动画
        if (isUserMessage) {
            displayedText = message.content
            return@LaunchedEffect
        }
        
        // 如果AI消息为空，直接返回，用点点点显示
        if (message.content.isBlank()) {
            return@LaunchedEffect
        }
        
        // 已经完成动画的AI消息无需再次动画
        if (animationCompleted.value && !isGenerating) {
            displayedText = message.content
            return@LaunchedEffect
        }
        
        // 只有AI消息且正在生成时才应用打字机效果
        if (isGenerating) {
            // 从当前显示长度开始，避免已展示的内容重新动画
            val startIndex = displayedText.length
            for (i in startIndex until message.content.length) {
                displayedText = message.content.take(i + 1)
                delay(50) // 调整打字速度 (每字符50ms)
            }
            // 标记为已完成动画
            animationCompleted.value = true
        } else {
            // 非正在生成的消息，直接完整显示
            displayedText = message.content
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth(0.8f)
                .animateContentSize()
                .then(
                    if (isUserMessage) {
                        Modifier.background(
                            brush = gradientBrush,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 4.dp
                            )
                        )
                    } else {
                        Modifier.background(
                            color = Color.White,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = 4.dp,
                                bottomEnd = 16.dp
                            )
                        )
                    }
                )
                .padding(12.dp)
        ) {
            Column {
                // 如果是AI消息且有思考内容，先显示思考内容
                if (!isUserMessage && message.hasThinkingContent) {
                    ThinkingContentDisplay(
                        thinkingContent = message.thinkingContent ?: "",
                        isGenerating = isGenerating && message.content.isBlank(),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                // 根据情况显示不同内容
                if (shouldShowLoadingDots) {
                    // 显示点点点效果
                    Text(
                        text = dotsContent,
                        color = if (isUserMessage) Color.White.copy(alpha = 0.8f) else Color.Gray,
                        fontSize = 16.sp,
                        lineHeight = 16.sp
                    )
                } else {
                    // 显示实际消息内容
                    Text(
                        text = if (isUserMessage) message.content else displayedText,
                        color = if (isUserMessage) Color.White else Color.Black,
                        fontSize = 13.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

/**
 * 消息输入框组件
 * 支持动态高度调整，并在输入框内部显示发送按钮
 * 语音模式下显示语音录制按钮
 * 当AI正在回答时显示打断按钮
 */
@Composable
fun MessageInputField(
    messageInput: String,
    isVoiceMode: Boolean,
    onMessageInputChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleVoiceMode: (Boolean) -> Unit,
    onStartVoiceRecording: () -> Unit,
    onStopVoiceRecording: () -> Unit,
    onCancelVoiceRecording: () -> Unit,
    onCancellingChange: (Boolean) -> Unit = {},
    isRecording: Boolean = false,
    recordingAmplitude: Float = 0f,
    keyboardController: SoftwareKeyboardController?,
    isAIResponding: Boolean,
    isProcessingVoice: Boolean = false,  // 新增语音处理状态参数
    onInterrupt: () -> Unit = {}
) {
    // 添加跟踪日志
    Log.d("MessageInputField", "isAIResponding: $isAIResponding, isProcessingVoice: $isProcessingVoice")
    val focusRequester = remember { FocusRequester() }
    val hasContent = messageInput.isNotBlank()
    val focusManager = LocalFocusManager.current
    
    // 计算文本内容高度和行数
    val textLayoutResult = remember { mutableStateOf<TextLayoutResult?>(null) }
    val textHeight = textLayoutResult.value?.size?.height ?: 0
    val lineCount = textLayoutResult.value?.lineCount ?: 1
    
    // 获取单行高度
    val lineHeight = with(LocalDensity.current) {
        textHeight.toDp() / lineCount
    }
    
    val maxLine = 15
    val textMarginVertical = 8.dp
    val minHeight = 40.dp
    val maxHeight = lineHeight * maxLine + textMarginVertical + textMarginVertical
    val currentTextHeight =
        with(LocalDensity.current) { (textHeight.toDp() + textMarginVertical + textMarginVertical).value }
    
    // 动态计算输入框的高度，基于内容高度，最小高度为40dp
    val inputFieldHeight = max(minHeight.value, min(maxHeight.value, currentTextHeight)).dp
    
    // 判断是否有多行文本
    val hasMultipleLines = lineCount > 1
    
    
    val userManager = KoinJavaComponent.getKoin().get<IUserManager>()
    
    // 输入框和发送/语音按钮行
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        // 根据模式切换显示文本输入框或语音按钮
        if (isVoiceMode) {
            // 语音模式 - 使用新的VoiceRecordButton组件
            VoiceRecordButton(
                modifier = Modifier.weight(1f),
                enabled = !isAIResponding && !isProcessingVoice, // 完整的禁用逻辑：AI响应时或语音处理时都禁用
                isAIResponding = isAIResponding,       // 传递AI响应状态
                isProcessingVoice = isProcessingVoice, // 传递语音处理状态
                onStartRecording = {
                    Log.d("MessageInputField", "开始录音")
                    onStartVoiceRecording()
                },
                onSendRecording = {
                    Log.d("MessageInputField", "发送录音")
                    onStopVoiceRecording()
                },
                onCancelRecording = {
                    Log.d("MessageInputField", "取消录音")
                    // 使用cancelVoiceRecording方法处理取消录音
                    onCancelVoiceRecording()
                },
                onCancellingChange = onCancellingChange
            )
        } else {
            // 文本模式 - 显示输入框
            val cornerRadius = if (lineCount <= 1) 20.dp else 12.dp
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(Color(0xFFFFFFFF))
                    .height(inputFieldHeight)
                    .padding(horizontal = 12.dp, vertical = textMarginVertical),
                contentAlignment = Alignment.BottomEnd
            ) {
                // 输入框
                BasicTextField(
                    value = messageInput,
                    onValueChange = onMessageInputChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .align(Alignment.CenterStart)
                        .focusRequester(focusRequester)
                        .padding(end = if (hasContent) 36.dp else 0.dp), // 为发送按钮留出空间
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = Color.Black,
                        lineHeight = 18.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        // 当AI正在响应时，不显示发送按钮，改为默认的Done
                        imeAction = if (isAIResponding) ImeAction.Done else ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            // 当AI正在响应时，不允许发送
                            if (hasContent && !isAIResponding) {
                                onSendMessage(messageInput)
                                keyboardController?.hide()
                            } else if (isAIResponding) {
                                // AI响应时点击键盘按钮什么都不做
                                Log.d("MessageInputField", "AI正在响应，忽略键盘发送操作")
                            }
                        },
                        onDone = {
                            // 隐藏键盘但不执行发送
                            keyboardController?.hide()
                        }
                    ),
                    maxLines = maxLine,
                    onTextLayout = { result -> textLayoutResult.value = result },
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (messageInput.isEmpty()) {
                                Text(
                                    text = "Send a message to ${userManager.getActiveRoleName()}",
                                    color = Color(0x80000000),
                                    fontSize = 14.sp,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                
                // 根据AI是否正在回答决定显示发送按钮或打断按钮
                Log.d(
                    "MessageInputField",
                    "UI决策点: isAIResponding=$isAIResponding, hasContent=$hasContent"
                )
                if (isAIResponding) {
                    Log.d("MessageInputField", "条件满足，应该显示打断按钮")
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(bottom = if (hasMultipleLines) 8.dp else 0.dp),
                        contentAlignment = if (hasMultipleLines) Alignment.BottomEnd else Alignment.CenterEnd
                    ) {
                        IconButton(
                            onClick = {
                                Log.d("MessageInputField", "打断按钮被点击")
                                onInterrupt()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(24.dp)
                                .background(Color(0xFF252C53))
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_stop),
                                contentDescription = "Interrupt",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(8.dp)
                            )
                        }
                    }
                    Log.d("MessageInputField", "打断按钮已渲染")
                } else if (hasContent) {
                    // 显示发送按钮
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(bottom = if (hasMultipleLines) 8.dp else 0.dp),
                        contentAlignment = if (hasMultipleLines) Alignment.BottomEnd else Alignment.CenterEnd
                    ) {
                        IconButton(
                            onClick = {
                                onSendMessage(messageInput)
                                // 隐藏键盘并清除焦点，确保键盘不会再次自动弹出
                                keyboardController?.hide()
                                // 请求清除当前焦点
                                focusManager.clearFocus()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .size(24.dp)
                                .background(Color(0xFF252C53))
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_conversation_send_text),
                                contentDescription = "Send",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // 语音/文本切换按钮
        IconButton(
            onClick = {
                // 点击时仅切换UI模式，不启动录音
                onToggleVoiceMode(!isVoiceMode)
                // 如果从语音模式切换到文本模式且正在录音，应停止录音
                if (isVoiceMode && isRecording) {
                    onStopVoiceRecording()
                }
                // 切换到文本模式时自动显示键盘
                if (isVoiceMode) {
                    keyboardController?.show()
                } else {
                    keyboardController?.hide()
                }
            },
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
        ) {
            Icon(
                painter = painterResource(
                    id = if (isVoiceMode) R.drawable.ic_conversation_text
                    else R.drawable.ic_conversation_speak
                ),
                contentDescription = if (isVoiceMode) "Switch to keyboard" else "Switch to voice",
                tint = Color.Unspecified,
                modifier = Modifier.size(40.dp)
            )
        }
    }
    
    // 文本模式下请求焦点
    // 更完善的解决方案
    val initialLoad = remember { mutableStateOf(true) }
    
    LaunchedEffect(isVoiceMode) {
        if (!isVoiceMode) {
            // 只在初次加载或从语音模式切换到文本模式时请求焦点
            if (initialLoad.value) {
                // 初次加载
                initialLoad.value = false
                focusRequester.requestFocus()
            } else {
                // 这里可以添加逻辑判断是否是用户主动切换到文本模式
                // 例如通过额外的用户操作标志
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F5F5)
@Composable
fun MessageItemPreviews() {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5)),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User message
        MessageItem(
            message = Message(
                id = "1",
                role = MessageRole.USER,
                content = "Hello, how can I help you today?",
                timestamp = System.currentTimeMillis(),
            )
        )
        
        // AI message
        MessageItem(
            message = Message(
                id = "2",
                role = MessageRole.ASSISTANT,
                content = "I'm here to help! What would you like to know?",
                timestamp = System.currentTimeMillis(),
            )
        )
        
        // Long AI message to test text wrapping
        MessageItem(
            message = Message(
                id = "3",
                role = MessageRole.ASSISTANT,
                content = "This is a longer message that should wrap to multiple lines to test how the UI handles longer content. It's important to ensure that the layout remains clean and readable even with extensive text.",
                timestamp = System.currentTimeMillis(),
            )
        )
        
        // AI message with thinking content
        MessageItem(
            message = Message(
                id = "4",
                role = MessageRole.ASSISTANT,
                content = "Based on my analysis, I believe the best approach would be to implement a gradual transition strategy.",
                timestamp = System.currentTimeMillis(),
                thinkingContent = "Let me think about this carefully. The user is asking about implementation strategies. I need to consider the complexity, timeline, and resources available. A gradual approach would minimize risk while ensuring proper testing at each stage."
            )
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun ThinkingContentDisplayPreviews() {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .background(Color.White),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Thinking with content
        ThinkingContentDisplay(
            thinkingContent = "Let me think about this carefully. The user is asking about implementation strategies. I need to consider the complexity, timeline, and resources available.",
            isGenerating = false
        )
        
        // Thinking in progress (generating)
        ThinkingContentDisplay(
            thinkingContent = "",
            isGenerating = true
        )
        
        // Long thinking content
        ThinkingContentDisplay(
            thinkingContent = "This is a complex problem that requires careful analysis. Let me break it down into several components: first, we need to consider the technical feasibility, second, the resource requirements, and third, the timeline constraints. Each of these factors will influence the final decision.",
            isGenerating = false
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun BottomInputAreaPreviews() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Default state
        BottomInputAreaPreview(
            messageInput = "",
            thinkDeeplySelected = false,
            searchOnlineSelected = false,
            workingModeSelected = false,
            title = "Default State"
        )
        
        // With text input
        BottomInputAreaPreview(
            messageInput = "Hello, how can I help you today?",
            thinkDeeplySelected = false,
            searchOnlineSelected = false,
            workingModeSelected = false,
            title = "With Text Input"
        )
        
        // With long text input
        BottomInputAreaPreview(
            messageInput = "LONG LONG\n" +
                    "This is a longer message that should wrap to multiple lines to test how the UI handles longer content. " +
                    "It's important to ensure that the layout remains clean and readable even with extensive text.",
            thinkDeeplySelected = false,
            searchOnlineSelected = false,
            workingModeSelected = false,
            title = "With Text Input"
        )
        
        // With options selected
        BottomInputAreaPreview(
            messageInput = "",
            thinkDeeplySelected = true,
            searchOnlineSelected = true,
            workingModeSelected = false,
            title = "With Options Selected"
        )
    }
}

@Composable
private fun BottomInputAreaPreview(
    messageInput: String,
    thinkDeeplySelected: Boolean,
    searchOnlineSelected: Boolean,
    workingModeSelected: Boolean,
    title: String
) {
    var currentMessage by remember { mutableStateOf(messageInput) }
    val keyboardController = LocalSoftwareKeyboardController.current
    
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        BottomInputArea(
            messageInput = currentMessage,
            isVoiceMode = false,
            thinkDeeplySelected = thinkDeeplySelected,
            searchOnlineSelected = searchOnlineSelected,
            workingModeSelected = workingModeSelected,
            onMessageInputChanged = { currentMessage = it },
            onSendMessage = { /* Handle send message */ },
            onToggleVoiceMode = { /* Handle voice mode toggle */ },
            onToggleThinkDeeply = { /* Handle think deeply toggle */ },
            onToggleSearchOnline = { /* Handle search online toggle */ },
            onToggleWorkingMode = { /* Handle working mode toggle */ },
            keyboardController = keyboardController,
            onStartVoiceRecording = {},
            onStopVoiceRecording = {},
            onCancelVoiceRecording = {},
            isAIResponding = false,
        )
    }
}
