package com.myai.ui.conversation

import android.Manifest
import android.util.Log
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.snapshotFlow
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
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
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
    
    // 记录取消录音状态 - 用于控制浮层显示
    var isCancelling by remember { mutableStateOf(false) }
    
    // 添加日志跟踪isCancelling状态变化
    LaunchedEffect(isCancelling) {
        Log.d("ConversationScreen", "isCancelling状态变化: $isCancelling")
    }
    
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
                    Toast.makeText(context, uiState.error ?: "Recording error", Toast.LENGTH_SHORT)
                        .show()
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
            Toast.makeText(
                context,
                "Microphone permission is required for voice input",
                Toast.LENGTH_SHORT
            ).show()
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
    
    // 使用Box包裹Scaffold，这样可以在Scaffold之上放置录音界面
    Box(modifier = Modifier.fillMaxSize()) {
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
            bottomBar = {
                // 只有在Success状态且非初始加载时显示底部输入区域
                if (uiState is ConversationUiState.Success && !uiState.isInitialLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding() // 添加imePadding修饰符，确保输入框可以被键盘顶起
                    ) {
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
                            onCancelVoiceRecording = actions.onCancelRecording,
                            onCancellingChange = { newCancelling -> isCancelling = newCancelling },
                            onToggleThinkDeeply = actions.onToggleThinkDeeply,
                            onToggleSearchOnline = actions.onToggleSearchOnline,
                            onToggleWorkingMode = actions.onToggleWorkingMode,
                            keyboardController = LocalSoftwareKeyboardController.current,
                            // 完整的禁用逻辑：AI响应时或语音处理时都禁用
                            isAIResponding = uiState.isReceivingResponse,
                            isProcessingVoice = uiState.isProcessingVoice,
                            onInterrupt = actions.onInterrupt,
                        )
                    }
                }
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
        
        // Voice Recording Overlay - 移到Scaffold外部，确保能覆盖整个屏幕包括bottomBar
        // 改进显示条件：只要在语音模式下且正在录音就显示，不管取消状态如何
        if (uiState is ConversationUiState.Success && uiState.isVoiceMode && uiState.isRecording) {
            Log.d("ConversationScreen", "=== 显示录音浮层 === isVoiceMode: ${uiState.isVoiceMode}, isRecording: ${uiState.isRecording}, isCancelling: $isCancelling, amplitude: ${uiState.voiceAmplitude}")
            VoiceRecordingOverlay(
                amplitude = uiState.voiceAmplitude,
                isCancelling = isCancelling,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(Float.MAX_VALUE) // 确保在最高层级
            )
        } else {
            Log.d("ConversationScreen", "=== 浮层隐藏 === uiState: ${uiState::class.simpleName}, isVoiceMode: ${if(uiState is ConversationUiState.Success) uiState.isVoiceMode else "N/A"}, isRecording: ${if(uiState is ConversationUiState.Success) uiState.isRecording else "N/A"}, isCancelling: $isCancelling")
        }
    }
}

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
    
    // 记录用户是否正在手动滚动
    var isUserScrolling by remember { mutableStateOf(false) }
    var lastMessageCount by remember { mutableStateOf(0) }
    
    // 监听用户滚动状态
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            isUserScrolling = true
        }
    }
    
    // 智能自动滚动逻辑
    LaunchedEffect(uiState.messages.size, uiState.isReceivingResponse) {
        val currentMessageCount = uiState.messages.size
        val isNewMessage = currentMessageCount > lastMessageCount
        
        // 只在以下情况自动滚动到底部：
        // 1. 有新消息添加（不是内容更新）
        // 2. 用户没有正在手动滚动
        // 3. 用户当前位置接近底部（或者是新消息）
        if (uiState.messages.isNotEmpty() && isNewMessage && !isUserScrolling) {
            try {
                listState.animateScrollToItem(uiState.messages.size - 1)
            } catch (e: Exception) {
                // 如果动画滚动失败，使用普通滚动
                listState.scrollToItem(uiState.messages.size - 1)
            }
        }
        
        // 当AI停止响应时，重置用户滚动状态，允许下次新消息时自动滚动
        if (!uiState.isReceivingResponse) {
            isUserScrolling = false
        }
        
        lastMessageCount = currentMessageCount
    }
    
    // 检测用户是否滚动到接近底部，如果是则重置滚动状态
    LaunchedEffect(listState.firstVisibleItemIndex, listState.layoutInfo.totalItemsCount) {
        if (uiState.messages.isNotEmpty()) {
            val totalItems = listState.layoutInfo.totalItemsCount
            val firstVisible = listState.firstVisibleItemIndex
            val visibleItems = listState.layoutInfo.visibleItemsInfo.size
            
            // 如果用户滚动到最后几条消息，认为用户想要看最新消息，重置滚动状态
            if (firstVisible + visibleItems >= totalItems - 2) {
                isUserScrolling = false
            }
        }
    }
    
    val composition by rememberLottieComposition(
        LottieCompositionSpec.Asset("appear.json")
    )
    
    // 使用Column布局
    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // 在内容区域增加TopBar
        ConversationTopBar(
            showBackButton = true,
            onBackClick = actions.onBack,
            onCallClick = actions.onVoiceCall,
            onNewConversationClick = actions.onNewConversation
        )
        
        // 主要内容区域
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // AI Character Animation - 根据是否有消息记录显示不同大小和位置的AI形象
            if (uiState.messages.isEmpty()) {
                // 无消息时，显示大头像在中央
                LottieAnimation(
                    
                    composition = composition,
                    iterations = LottieConstants.IterateForever,
                    isPlaying = true,  // 始终播放动画
                    modifier = Modifier
                        .size(240.dp)
                        .align(Alignment.Center)
                        .padding(bottom = 80.dp)
                )
            } else {
                // 有消息时，显示小头像在顶部 - 根据设计图调整到和导航栏重叠的位置
                Box(
                    modifier = Modifier
                        .padding(top = 0.dp)  // 移除顶部填充，让头像上移
                        .offset(y = (-40).dp)  // 向上偏移，使其部分与TopBar重叠
                        .align(Alignment.TopCenter),
                    contentAlignment = Alignment.Center
                ) {
                    // 小头像
                    LottieAnimation(
                        composition = composition,
                        iterations = LottieConstants.IterateForever,
                        isPlaying = true,  // 始终播放动画
                        modifier = Modifier.size(90.dp)
                    )
                }
            }
            
            // Message List - 添加顶部填充为AI头像和导航栏留出空间
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                state = listState,
                contentPadding = PaddingValues(
                    top = if (uiState.messages.isNotEmpty()) 60.dp else 16.dp,  // 当有消息时为头像留出更多空间
                    bottom = 16.dp
                )
            ) {
                items(uiState.messages) { message ->
                    // 判断这条消息是否是正在生成中的AI回复
                    val isGeneratingMessage = (
                            // 非用户消息
                            !message.isUserMessage &&
                                    // 是当前正在生成的消息
                                    message.id == uiState.currentGeneratingMessageId
                            )
                    
                    // 判断这条消息是否是被打断的消息
                    val directInterrupted = message.id == uiState.interruptedMessageId
                    
                    // 特别处理：如果有打断消息但当前消息是空的AI消息，则也认为它被打断
                    val forceInterrupted = uiState.interruptedMessageId != null &&
                            !message.isUserMessage &&
                            message.content.isBlank() &&
                            !uiState.isReceivingResponse
                    
                    // 综合打断状态判断
                    val isInterrupted = directInterrupted || forceInterrupted
                    
                    Log.d("ConversationContent", "消息 ${message.id} - 生成中: $isGeneratingMessage, 直接打断: $directInterrupted, 强制打断: $forceInterrupted, 最终打断状态: $isInterrupted")
                    Log.d("ConversationContent", "消息 ${message.id} - 打断状态详情: interruptedMessageId=${uiState.interruptedMessageId}, isReceivingResponse=${uiState.isReceivingResponse}")
                    
                    MessageItem(
                        message = message,
                        isGenerating = isGeneratingMessage && !isInterrupted, // 打断时不生成
                        isInterrupted = isInterrupted // 直接传递综合打断状态
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            
            // 检测滚动到顶部时自动加载更多历史消息
            LaunchedEffect(listState, uiState.messages.size) {
                snapshotFlow { 
                    listState.firstVisibleItemIndex to listState.layoutInfo.totalItemsCount 
                }.collect { (firstVisibleItemIndex, totalItemsCount) ->
                    // 当滚动到前3条消息时，且还有更多消息可加载时，触发加载更多历史消息
                    if (firstVisibleItemIndex <= 2 && 
                        uiState.messages.isNotEmpty() && 
                        totalItemsCount > 0 &&
                        !uiState.isLoading) {
                        Log.d("ConversationScreen", "检测到滚动到顶部，触发加载更多历史消息。firstVisibleItemIndex=$firstVisibleItemIndex, totalItems=$totalItemsCount")
                        actions.onLoadMoreMessages()
                    }
                }
            }
        }
    }
}