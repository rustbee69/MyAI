package com.myai.ui.home

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.airbnb.lottie.RenderMode
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.myai.R
import com.myai.data.model.Conversation
import com.myai.ui.components.GreetingMessage
import com.myaiapp.ui.components.ConversationTopBar
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    // UI状态
    uiState: HomeUiState,
    // 抽屉状态
    drawerState: DrawerState,
    // 回调函数
    onKnowledgeBaseClick: () -> Unit,
    onConversationClick: (String) -> Unit,
    onCallClick: () -> Unit,
    onNewConversationClick: () -> Unit,
    onHardwareSettingsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onEditProfile: () -> Unit,
    onShowProfileSheet: () -> Unit,
    onHideProfileSheet: () -> Unit,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
) {
    // 屏蔽了Android的返回按钮，改为关闭抽屉
    BackHandler(enabled = drawerState.isOpen) {
        onCloseDrawer()
    }
    
    // 用户资料底部表单
    if (uiState.showProfileSheet) {
        UserProfileBottomSheet(
            username = uiState.username,
            isVip = uiState.isVip,
            avatarUrl = uiState.avatarUrl,
            isLoading = uiState.isProfileLoading,
            onDismiss = onHideProfileSheet,
            onLogout = onLogoutClick,
            onEditProfile = onEditProfile,
        )
    }
    
    // 抽屉状态由外部容器组件管理
    
    // 是否为首次加载状态
    val isFirstLoading = uiState.isConversationsLoading && uiState.conversations.isEmpty()
    
    // Using the drawer with the extracted composable
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            // 抽屉内容
            AppDrawerContent(
                username = uiState.username,
                isVip = uiState.isVip,
                avatarUrl = uiState.avatarUrl,
                conversations = uiState.conversations,
                isConversationsLoading = uiState.isConversationsLoading,
                isFirstLoading = isFirstLoading,
                onProfileClick = onShowProfileSheet,
                onKnowledgeBaseClick = onKnowledgeBaseClick,
                onHardwareSettingsClick = onHardwareSettingsClick,
                onConversationClick = onConversationClick,
                onNewConversationClick = onNewConversationClick,
                onCloseDrawer = onCloseDrawer
            )
        },
        content = {
            // 从 uiState 中获取问候语列表，其他状态在组件内部管理
            val greetings = uiState.greetings
            
            // 使用组件内部状态管理当前问候语索引
            var displayGreetingsCount by remember { mutableIntStateOf(0) }
            
            // 使用rememberUpdatedState捕获最新的问候语数据，确保LaunchedEffect可以访问到最新状态
            val latestGreetings = rememberUpdatedState(greetings)
            
            val angle by animateFloatAsState(
                targetValue = -60f + (displayGreetingsCount * 60) % 360,
                label = "greetingAngle"
            )
            
            // 安全地计算positionIndex，确保不会因为greetings为空而崩溃
            val positionIndex = if (latestGreetings.value.isNotEmpty()) {
                displayGreetingsCount % greetings.size
            } else {
                0 // 当没有问候语时使用默认索引
            }
            
            // 仅在组件首次加载时启动定时器
            LaunchedEffect(Unit) {
                while (true) {
                    delay(5000) // 等待5秒
                    if (latestGreetings.value.isNotEmpty()) {
                        displayGreetingsCount++
                    }
                }
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFEEF5FD), // Top color
                                Color(0xFFD9E5F3)  // Bottom color
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.systemBars)
            ) {
                ConversationTopBar(
                    showBackButton = false,
                    onMenuClick = onOpenDrawer,
                    onCallClick = onCallClick,
                    onNewConversationClick = onNewConversationClick
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                ) {
                    ConstraintLayout(modifier = Modifier.fillMaxSize()) {
                        val (background, title, messageBubble, welcomeText,
                            subtitleText, buttonRow, statusRow, bottomDivider) = createRefs()
                        val centerGuideline = createGuidelineFromStart(fraction = 0.5f)
                        
                        // Top title - ELLA
                        Text(
                            text = "ELLA",
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3D4A8E),
                            modifier = Modifier.constrainAs(title) {
                                top.linkTo(parent.top, margin = 24.dp)
                                centerHorizontallyTo(parent)
                            }
                        )
                        
                        // AI 动画
                        val composition by rememberLottieComposition(LottieCompositionSpec.Asset("appear.json"))
                        val lottieAnimatable by animateLottieCompositionAsState(
                            composition = composition,
                            isPlaying = true,
                            iterations = LottieConstants.IterateForever,
                            speed = 1.0f
                        )
                        
                        
                        Box(
                            modifier = Modifier
                                .size(240.dp)
                                .constrainAs(background) {
                                    top.linkTo(title.bottom, margin = 32.dp)
                                    centerHorizontallyTo(parent)
                                }
                        ) {
                            // AI动画
                            LottieAnimation(
                                composition = composition,
                                progress = { lottieAnimatable },
                                renderMode = RenderMode.AUTOMATIC,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            
                            // 问候语消息
                            if (greetings.isNotEmpty()) {
                                // 正确地使用当前的greetings和positionIndex显示问候语
                                // 确保安全访问
                                val safeIndex = positionIndex.coerceIn(0, greetings.size - 1)
                                val textToShow = greetings[safeIndex]
                                
                                Log.d(
                                    "HomeScreen",
                                    "Displaying greeting: $textToShow and angle = $angle (index=$safeIndex, total=${greetings.size})"
                                )
                                GreetingMessage(
                                    text = textToShow,
                                    angle = angle,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                Log.d("HomeScreen", "No greetings to display in UI")
                            }
                        }
                        
                        // Welcome text
                        Text(
                            text = "Welcome to MyAI",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3D4A8E),
                            modifier = Modifier.constrainAs(welcomeText) {
                                bottom.linkTo(subtitleText.top, margin = 12.dp)
                                centerHorizontallyTo(parent)
                            }
                        )
                        
                        // Subtitle text
                        Text(
                            text = "Listening now!\nyou can speak directly to your needs",
                            fontSize = 12.sp,
                            color = Color(0xFF3D4A8E),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.constrainAs(subtitleText) {
                                bottom.linkTo(buttonRow.top, margin = 24.dp)
                                centerHorizontallyTo(parent)
                                width = Dimension.fillToConstraints
                            }
                        )
                        
                        // Button row with microphone and keyboard
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .constrainAs(buttonRow) {
                                    bottom.linkTo(statusRow.top, margin = 30.dp)
                                    centerHorizontallyTo(parent)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Microphone button
                            IconButton(
                                onClick = onCallClick,
                                modifier = Modifier
                                    .size(80.dp, 40.dp)
                                    .clip(RoundedCornerShape(40.dp))
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_call_bottom),
                                    contentDescription = "call",
                                    tint = Color.Unspecified
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            // new conversation button
                            IconButton(
                                onClick = onNewConversationClick,
                                modifier = Modifier
                                    .size(80.dp, 40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_chat),
                                    contentDescription = "Text Input",
                                )
                            }
                        }
                        
                        // Status row (either connection text or connected status)
                        Box(
                            modifier = Modifier.constrainAs(statusRow) {
                                bottom.linkTo(bottomDivider.top, margin = 16.dp)
                                centerHorizontallyTo(parent)
                                width = Dimension.fillToConstraints
                                start.linkTo(parent.start, margin = 36.dp)
                                end.linkTo(parent.end, margin = 36.dp)
                                bottom.linkTo(parent.bottom, margin = 54.dp)
                            }
                        ) {
                            if (!uiState.isBluetoothConnected) {
                                //TODO() 可以点击链接蓝牙
                                Text(
                                    text = "Click to connect to the Bluetooth device and have a pleasant chat on the device",
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Smart Speaker",
                                        color = Color(0xFF43C690),
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    //TODO()显示设备的电量
                                    uiState.bluetoothBatteryLevel?.let { batteryLevel ->
                                        Text(
                                            text = "$batteryLevel%",
                                            color = Color(0xFF43C690),
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    } ?: Icon(
                                        painter = painterResource(id = R.drawable.ic_email),
                                        contentDescription = "Bluetooth Connected",
                                        tint = Color(0xFF4CD964),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    
                                }
                            }
                        }
                        
                        // Bottom divider
                        Box(
                            modifier = Modifier
                                .width(100.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White)
                                .constrainAs(bottomDivider) {
                                    bottom.linkTo(parent.bottom, margin = 32.dp)
                                    centerHorizontallyTo(parent)
                                }
                        )
                    }
                }
                
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // 为Preview创建模拟数据和回调
        // 创建模拟的问候语数据
        val mockGreetings = listOf(
            "How can I assist you today?",
            "Ask me anything you'd like to know",
            "I can help with information and tasks",
            "What would you like to explore?",
            "Let me know how I can be of service"
        )
        
        val mockUiState = HomeUiState(
            username = "Preview User",
            isVip = true,
            conversations = listOf(
                Conversation(
                    id = "1",
                    title = "Sample Conversation",
                    createdAt = "2023-01-01",
                    updatedAt = "2023-01-01",
                )
            ),
            greetings = mockGreetings,
        )
        val mockDrawerState = DrawerState(DrawerValue.Closed)
        
        HomeScreen(
            uiState = mockUiState,
            drawerState = mockDrawerState,
            onKnowledgeBaseClick = {},
            onConversationClick = {},
            onCallClick = {},
            onNewConversationClick = {},
            onHardwareSettingsClick = {},
            onLogoutClick = {},
            onEditProfile = {},
            onShowProfileSheet = {},
            onHideProfileSheet = {},
            onOpenDrawer = {},
            onCloseDrawer = {},
        )
    }
}
