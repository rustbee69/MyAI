package com.myai.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.myai.data.model.Conversation
import com.myai.ui.home.AppDrawerContent
import com.myaiapp.ui.components.ConversationTopBar
import kotlinx.coroutines.launch

/**
 * 纯UI组件，显示会话界面
 */
@Composable
fun ConversationScreen(
    uiState: ConversationUiState,
    actions: ConversationActions,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier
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
                showBackButton = true,
                onBackClick = actions.onBack,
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
                        // 判断这条消息是否是正在生成中的AI回复
                        val isGeneratingMessage = (
                            // 非用户消息
                            !message.isUserMessage && 
                            // 正在接收响应
                            uiState.isReceivingResponse && 
                            // 是最后一条AI消息
                            message.id == uiState.messages.lastOrNull { !it.isUserMessage }?.id
                        )
                        
                        MessageItem(
                            message = message,
                            isGenerating = isGeneratingMessage
                        )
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

