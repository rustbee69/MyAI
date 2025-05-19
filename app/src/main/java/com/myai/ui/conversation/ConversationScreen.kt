package com.myai.ui.conversation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import cafe.adriel.voyager.core.lifecycle.DefaultScreenLifecycleOwner.onDispose
import com.myai.R
import com.myai.data.model.Conversation
import com.myai.ui.home.AppDrawerContent
import com.myaiapp.ui.components.ConversationTopBar
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

/**
 * 纯UI组件，显示会话界面
 */
@Composable
fun ConversationScreen(
    uiState: ConversationUiState,
    actions: ConversationActions,
    modifier: Modifier = Modifier
) {
    // 创建抽屉状态
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    
    // 示例会话数据，实际应用中应从ViewModel获取
    val conversations = remember { 
        listOf(
            Conversation(
                id = "1",
                title = "关于AI的讨论",
                createdAt = System.currentTimeMillis().toString(),
                updatedAt = System.currentTimeMillis().toString()
            ),
            Conversation(
                id = "2",
                title = "项目计划讨论",
                createdAt = System.currentTimeMillis().toString(),
                updatedAt = System.currentTimeMillis().toString()
            )
        )
    }
    
    // 处理抽屉打开和关闭
    val onOpenDrawer = {
        scope.launch {
            drawerState.open()
        }
    }
    
    val onCloseDrawer = {
        scope.launch {
            drawerState.close()
        }
    }
    
    // 使用ModalNavigationDrawer包装Scaffold
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                username = "用户",
                isVip = false,
                avatarUrl = null,
                conversations = conversations,
                isConversationsLoading = false,
                onConversationClick = { conversationId ->
                    // 处理会话点击
                    actions.onConversationClick(conversationId)
                    onCloseDrawer()
                },
                onNewConversationClick = {
                    // 处理新建会话
                    actions.onNewConversation()
                    onCloseDrawer()
                },
                onCloseDrawer = {
                    onCloseDrawer()
                }
            )
        },
        content = {
            // 主界面内容
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFEEF5FD),
                                Color(0xFFEAF1F8)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.systemBars),
                containerColor = Color.Transparent,
                topBar = {
                    ConversationTopBar(
                        onMenuClick = { onOpenDrawer() },  // 使用本地定义的onOpenDrawer
                        onCallClick = actions.onVoiceCall,
                        onNewConversationClick = actions.onNewConversation
                    )
                },
                content = { paddingValues ->
                    when (uiState) {
                        is ConversationUiState.Loading -> {
                            LoadingScreen(modifier = Modifier.fillMaxSize())
                        }
                        
                        is ConversationUiState.Error -> {
                            ErrorScreen(message = uiState.message, modifier = Modifier.fillMaxSize())
                        }
                        
                        is ConversationUiState.Success -> {
                            ConversationContent(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(paddingValues),
                                uiState = uiState, 
                                actions = actions,
                            )
                        }
                    }
                }
            )
        }
    )
}

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = Color(0xFF3D4A8E)
        )
    }
}

@Composable
fun ErrorScreen(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "出错了", color = Color.Red)
            Text(text = message, color = Color.Gray)
        }
    }
}

/**
 * 会话内容界面
 */
@Composable
fun ConversationContent(
    modifier: Modifier = Modifier,
    uiState: ConversationUiState.Success,
    actions: ConversationActions,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    
    // 自动滚动到底部
    LaunchedEffect(uiState.messages) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }
    
    Box(modifier = modifier
        .fillMaxSize()
        .background(Color.Transparent)
        .imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // AI Character Animation - 显示AI形象
                if (uiState.showAiCharacter && uiState.messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // AI Character
                        Box(
                            modifier = Modifier
                                .size(180.dp)
                                .background(
                                    color = Color(0x50AA85FB),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // AI眼睛
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color.White, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(Color.White, CircleShape)
                                )
                            }
                        }
                        
                        // Welcome message
                        Card(
                            modifier = Modifier
                                .padding(top = 16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = "Hello! I'm ELLA, your AI Friend",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = Color.Black
                            )
                        }
                    }
                }
                
                // Message List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    state = listState,
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    items(uiState.messages) { message ->
                        MessageItem(message = message)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    
                    if (uiState.isLoading || uiState.isReceivingResponse) {
                        item { LoadingIndicator() }
                    }
                }
                
                // Voice Recording Overlay
                if (uiState.isVoiceMode && uiState.isRecording) {
                    VoiceRecordingView(
                        amplitude = uiState.voiceAmplitude,
                        onStopRecording = actions.onStopRecording
                    )
                }
            }
            
            // Bottom input area
            BottomInputArea(
                messageInput = uiState.messageInput,
                isVoiceMode = uiState.isVoiceMode,
                thinkDeeplySelected = uiState.thinkDeeplySelected,
                searchOnlineSelected = uiState.searchOnlineSelected,
                workingModeSelected = uiState.workingModeSelected,
                onMessageInputChanged = actions.onMessageInputChanged,
                onSendMessage = actions.onSendMessage,
                onToggleVoiceMode = actions.onToggleVoiceMode,
                onToggleThinkDeeply = actions.onToggleThinkDeeply,
                onToggleSearchOnline = actions.onToggleSearchOnline,
                onToggleWorkingMode = actions.onToggleWorkingMode,
                keyboardController = keyboardController
            )
        }
    }
}


/**
 * 消息输入框组件
 * 支持动态高度调整，并在有文字时显示发送按钮
 */
@Composable
fun MessageInputField(
    messageInput: String,
    isVoiceMode: Boolean,
    onMessageInputChanged: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleVoiceMode: (Boolean) -> Unit,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?
) {
    val focusRequester = remember { FocusRequester() }
    val hasContent = messageInput.isNotBlank()
    // 添加发送按钮显示动画
    val buttonAlpha by animateFloatAsState(
        targetValue = if (hasContent) 1f else 0f,
        animationSpec = tween(150), label = ""
    )
    
    // 计算文本内容高度
    val textLayoutResult = remember { mutableStateOf<TextLayoutResult?>(null) }
    val textHeight = textLayoutResult.value?.size?.height ?: 0
    // 动态计算输入框的高度，基于内容高度
    val inputFieldHeight = max(48.dp.value, min(120.dp.value, with(LocalDensity.current) { textHeight.toDp().value })).dp
    
    // 输入框和发送/语音按钮行
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Bottom // 更改为Bottom对齐，以便于多行时按钮位置正确
    ) {
        // 输入框外层容器
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFF5F8FF))
                .height(inputFieldHeight) // 使用计算出的高度
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = messageInput,
                onValueChange = onMessageInputChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight() // 自适应高度
                    .align(Alignment.CenterStart) // 悬浮位置
                    .focusRequester(focusRequester),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 16.sp,
                    color = Color.Black,
                    lineHeight = 20.sp // 添加行高以便于多行显示
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (hasContent) {
                            onSendMessage(messageInput)
                            keyboardController?.hide()
                        }
                    }
                ),
                maxLines = 5, // 最多显示5行
                onTextLayout = { result -> textLayoutResult.value = result }, // 添加文本布局回调
                decorationBox = { innerTextField ->
                    Box(
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (messageInput.isEmpty()) {
                            Text(
                                text = "Ask me anything...", // 更改提示文字
                                color = Color.Gray,
                                fontSize = 16.sp,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 1
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }
        
        Spacer(modifier = Modifier.width(8.dp))
        
        // 创建一个固定大小的容器，用于放置发送或语音按钮
        Box(modifier = Modifier.size(44.dp)) {
            // 发送按钮 - 当有内容时显示
            this@Row.AnimatedVisibility(
                visible = hasContent,
                enter = fadeIn(animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150))
            ) {
                IconButton(
                    onClick = {
                        onSendMessage(messageInput)
                        keyboardController?.hide()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3479F6))
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_conversation_send_text),
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            
            // 语音按钮 - 当没有内容时显示
            this@Row.AnimatedVisibility(
                visible = !hasContent,
                enter = fadeIn(animationSpec = tween(150)),
                exit = fadeOut(animationSpec = tween(150))
            ) {
                IconButton(
                    onClick = { onToggleVoiceMode(!isVoiceMode) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(
                            BorderStroke(1.dp, Color(0xFFD2D2D2)),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isVoiceMode) R.drawable.ic_conversation_text else R.drawable.ic_conversation_speak
                        ),
                        contentDescription = if (isVoiceMode) "Switch to keyboard" else "Switch to voice",
                        tint = Color.Gray,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
    
    // 消除副作用请求焦点
    DisposableEffect(Unit) {
        onDispose { }
    }
}
