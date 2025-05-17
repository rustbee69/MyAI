package com.myai.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.data.model.Message
import com.myai.data.model.MessageRole


/**
 * 底部输入区域组件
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
    // 底部输入区域的实现
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // 功能按钮区域
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ActionButton(
                selected = thinkDeeplySelected,
                onClick = { onToggleThinkDeeply(!thinkDeeplySelected) },
                text = "Think Deeply"
            )
            
            ActionButton(
                selected = searchOnlineSelected,
                onClick = { onToggleSearchOnline(!searchOnlineSelected) },
                text = "Search Online"
            )
            
            ActionButton(
                selected = workingModeSelected,
                onClick = { onToggleWorkingMode(!workingModeSelected) },
                text = "Working Mode"
            )
        }
        
        // 输入框和发送按钮
        MessageInputField(
            messageInput = messageInput,
            isVoiceMode = isVoiceMode,
            onMessageInputChanged = onMessageInputChanged,
            onSendMessage = onSendMessage,
            onToggleVoiceMode = onToggleVoiceMode,
            keyboardController = keyboardController
        )
    }
}

/**
 * 动作按钮组件
 */
@Composable
fun ActionButton(
    selected: Boolean,
    onClick: () -> Unit,
    text: String
) {
    val backgroundColor = if (selected) Color(0xFF4B7BEC) else Color(0xFFF0F3F8)
    val textColor = if (selected) Color.White else Color.Black
    
    Card(
        modifier = Modifier
            .padding(horizontal = 4.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        onClick = onClick
    ) {
        Text(
            text = text,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ActionButtonold(
    icon: Int,
    text: String,
    isSelected: Boolean,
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
            Icon(
                painter = painterResource(id = icon),
                contentDescription = text,
                tint = Color.Unspecified,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                color = if (isSelected) Color(0xFF5E5FD6) else Color.Gray,
                fontSize = 12.sp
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
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Card(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth(0.8f),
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
                text = message.content,
                color = textColor,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
