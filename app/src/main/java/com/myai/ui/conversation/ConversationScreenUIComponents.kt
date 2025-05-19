package com.myai.ui.conversation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.data.model.Message
import com.myai.data.model.MessageRole
import kotlinx.coroutines.delay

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
    val backgroundColor = if (selected) Color(0x80C3C8FF) else Color(0xFFF5F5F5)
    val textColor = if (selected) Color(0xFF3D4A8E) else Color(0xFF333333)
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .background(backgroundColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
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
            
            Spacer(modifier = Modifier.width(6.dp))
            
            Text(
                text = actionType.text,
                color = textColor,
                fontSize = 12.sp,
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

@Preview(showBackground = true, backgroundColor = 0xFFF5F5F5)
@Composable
private fun LoadingIndicatorPreview() {
    Box(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator()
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
    }
}
