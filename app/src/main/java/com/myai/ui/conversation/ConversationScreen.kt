package com.myai.ui.conversation

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.myaiapp.ui.components.ConversationTopBar

/**
 * 纯UI组件，显示会话界面
 */
@Composable
fun ConversationScreen(
    uiState: ConversationUiState,
    actions: ConversationActions,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    // 添加麦克风权限请求逻辑
    var showPermissionDialog by remember { mutableStateOf(false) }
    
    // 监听 UI 事件以显示相应对话框
    LaunchedEffect(uiState) {
        if (uiState is ConversationUiState.Success) {
            when (uiState.uiEvent) {
                ConversationUiEvent.NEED_MIC_PERMISSION -> {
                    // 显示权限请求对话框
                    showPermissionDialog = true
                    // 清除事件状态以避免重复触发
                    actions.onEventHandled()
                }
                
                ConversationUiEvent.RECORDING_ERROR -> {
                    // 在这里处理录音错误
                    Toast.makeText(context, uiState.error ?: "Recording error", Toast.LENGTH_SHORT).show()
                    actions.onEventHandled()
                }
                
                else -> { /* 不处理其他事件 */
                }
            }
        }
    }
    
    // 权限请求启动器
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        showPermissionDialog = false
        if (isGranted) {
            // 权限被授予，更新内部权限状态
            // 这将自动切换到语音模式
            actions.onMicPermissionGranted()
            
            // 显示成功提示
            Toast.makeText(context, "Microphone permission granted", Toast.LENGTH_SHORT).show()
        } else {
            // 权限被拒绝，显示提示
            Toast.makeText(context, "Microphone permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 权限请求对话框
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Microphone Permission Required") },
            text = { Text("To use voice input features, we need access to your microphone. Please grant microphone permission to continue.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) {
                    Text("Grant Permission")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPermissionDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
    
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
                is ConversationUiState.Error -> {
                    ErrorScreen(
                        message = uiState.message,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        onRetry = if (uiState.canRetry) actions.onRetry else null
                    )
                }
                
                is ConversationUiState.Success -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // 显示主要内容
                        ConversationContent(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            uiState = uiState,
                            actions = actions,
                        )
                        
                        // 初始加载状态显示覆盖层
                        if (uiState.isInitialLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .zIndex(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(48.dp),
                                    color = Color(0xFF3D4A8E)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

// 不再需要单独的LoadingScreen，已集成到Success状态中

@Composable
fun ErrorScreen(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(300.dp)
                .wrapContentHeight(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 4.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Error,
                    contentDescription = "Error",
                    tint = Color(0xFFE53935),
                    modifier = Modifier.size(48.dp)
                )
                
                Text(
                    text = "Something went wrong",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
                
                Text(
                    text = message,
                    fontSize = 14.sp,
                    color = Color(0xFF757575),
                    textAlign = TextAlign.Center
                )
                
                if (onRetry != null) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3D4A8E)
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Retry", color = Color.White, fontSize = 16.sp)
                    }
                }
            }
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
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
    ) {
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
                isRecording = uiState.isRecording,
                recordingAmplitude = uiState.voiceAmplitude,
                onMessageInputChanged = actions.onMessageInputChanged,
                onSendMessage = actions.onSendMessage,
                onToggleVoiceMode = actions.onToggleVoiceMode,
                onStartVoiceRecording = actions.onStartRecording,
                onStopVoiceRecording = actions.onStopRecording,
                onToggleThinkDeeply = actions.onToggleThinkDeeply,
                onToggleSearchOnline = actions.onToggleSearchOnline,
                onToggleWorkingMode = actions.onToggleWorkingMode,
                keyboardController = keyboardController
            )
        }
    }
}

