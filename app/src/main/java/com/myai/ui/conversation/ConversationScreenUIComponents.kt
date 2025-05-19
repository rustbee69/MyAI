package com.myai.ui.conversation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.data.model.Message
import com.myai.data.model.MessageRole

/**
 * 会话按钮类型枚举
 */
enum class ConversationActionType(val text: String, val selectedIcon: Int, val unselectedIcon: Int) {
    THINK_DEEPLY("Think Deeply", R.drawable.ic_conversation_think_deeply_selected, R.drawable.ic_conversation_think_deeply_unselected),
    SEARCH_ONLINE("Search Online", R.drawable.ic_conversation_search_online_selected, R.drawable.ic_conversation_search_online_unselected),
    WORKING_MODE("Working Mode", R.drawable.ic_conversation_workink_mode_selected, R.drawable.ic_conversation_workink_mode_unselected)
}


/**
 * 底部输入区域组件
 * 整合消息输入框和操作按钮
 */
@Composable
fun BottomInputArea(
    messageInput: String,
    isVoiceMode: Boolean,
    thinkDeeplySelected: Boolean,
    searchOnlineSelected: Boolean,
    workingModeSelected: Boolean,
    onMessageInputChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleVoiceMode: (Boolean) -> Unit,
    onToggleThinkDeeply: (Boolean) -> Unit,
    onToggleSearchOnline: (Boolean) -> Unit,
    onToggleWorkingMode: (Boolean) -> Unit,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?
) {
    // 底部弹性输入区域容器
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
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
            onMessageInputChanged = onMessageInputChanged,
            onSendMessage = onSendMessage,
            onToggleVoiceMode = onToggleVoiceMode,
            keyboardController = keyboardController
        )
        
        // 功能按钮区域 - 使用动画来展现
        AnimatedVisibility(visible = true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                
                ActionButton(
                    actionType = ConversationActionType.THINK_DEEPLY,
                    selected = thinkDeeplySelected,
                    onClick = { onToggleThinkDeeply(!thinkDeeplySelected) }
                )
                
                Spacer(modifier = Modifier.width(24.dp))
                
                ActionButton(
                    actionType = ConversationActionType.SEARCH_ONLINE,
                    selected = searchOnlineSelected,
                    onClick = { onToggleSearchOnline(!searchOnlineSelected) }
                )
                
                Spacer(modifier = Modifier.width(24.dp))
                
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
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
                tint = Color.Unspecified,  // 使用图标原色
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = actionType.text,
                color = if (selected) Color(0xFF3D4A8E) else Color(0xFF333333),
                fontSize = 10.sp
            )
        }
    }
}

/**
 * 加载指示器组件
 */
@Composable
fun LoadingIndicator() {
    // 简单的加载指示器实现
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // 这里可以实现一个自定义的加载动画
        Text(text = "Loading...")
    }
}

@Composable
fun LoadingIndicatorback() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFD49FFF),
                            Color(0xFFC3C8FF)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "AI",
                color = Color.White,
                fontSize = 14.sp
            )
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        Box(
            modifier = Modifier
                .padding(start = 4.dp, top = 8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = Color(0xFF8F93EA),
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
fun MessageItemold(message: Message) {
    val isUser = message.role == MessageRole.USER
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            // AI头像（只在助手消息显示）
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFD49FFF),
                                Color(0xFFC3C8FF)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 根据截图中AI头像是一个渐变圆形
                Text(
                    text = "AI",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
        }
        
        // 消息气泡
        Box(
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (isUser) {
                // 用户消息 - 紫色渐变背景
                Box(
                    modifier = Modifier
                        .clip(
                            RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 4.dp
                            )
                        )
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFCAB5FF),
                                    Color(0xFF8F93EA)
                                )
                            )
                        )
                ) {
                    Text(
                        text = message.content,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                // 助手消息 - 白色背景
                Box(
                    modifier = Modifier
                        .clip(
                            RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 16.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp
                            )
                        )
                        .background(Color.White)
                ) {
                    Text(
                        text = message.content,
                        color = Color(0xFF333333),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        
        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            
            // 用户头像位置 (现在我们不显示用户头像)
            Spacer(modifier = Modifier.size(36.dp))
        }
    }
}


@Composable
fun MessageItem(message: Message) {
    val isUserMessage = message.isUserMessage
    val backgroundColor = if (isUserMessage) Color(0xFF4B7BEC) else Color.White
    val textColor = if (isUserMessage) Color.White else Color.Black
    val alignment = if (isUserMessage) Alignment.CenterEnd else Alignment.CenterStart
    
    // Track the displayed text for assistant messages
    var displayedText by remember { mutableStateOf("") }
    
    // Update the displayed text with animation when message content changes
    LaunchedEffect(message.id, message.content) {
        if (isUserMessage) {
            // For user messages, show immediately
            displayedText = message.content
        } else {
            // For assistant messages, animate the text character by character
            displayedText = ""
            message.content.forEachIndexed { index, _ ->
                displayedText = message.content.take(index + 1)
                delay(20) // Adjust typing speed here (20ms per character)
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Card(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth(0.8f)
                .animateContentSize(),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUserMessage) 16.dp else 4.dp,
                bottomEnd = if (isUserMessage) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = backgroundColor
            )
        ) {
            Text(
                text = if (isUserMessage) message.content else displayedText,
                color = textColor,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
