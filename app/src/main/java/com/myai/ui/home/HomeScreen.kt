package com.myai.ui.home

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airbnb.lottie.RenderMode
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.myai.R
import com.myai.bluetooth.BluetoothViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    bluetoothViewModel: BluetoothViewModel = viewModel(),
) {
    val isConnected by bluetoothViewModel.isConnected.collectAsState()
    var showAlternateMessage by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var hasConversationHistory by remember { mutableStateOf(false) } // Demo state - would come from a repository
    val coroutineScope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        delay(5000)
        showAlternateMessage = true
    }
    
    // Handle back button press to close drawer if open
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch {
            drawerState.close()
        }
    }
    
    // Using the drawer with the extracted composable
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                hasConversationHistory = hasConversationHistory,
                onCloseDrawer = {
                    coroutineScope.launch {
                        drawerState.close()
                    }
                }
            )
        },
        content = {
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
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // menu
                    IconButton(
                        modifier = Modifier.align(Alignment.CenterStart),
                        onClick = {
                            coroutineScope.launch {
                                drawerState.open()
                            }
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_menu),
                            contentDescription = "Menu"
                        )
                    }
                    
                    // call and new conversation
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = {}) {
                            Icon(
                                painter = painterResource(R.drawable.ic_call),
                                contentDescription = "call"
                            )
                        }
                        
                        IconButton(onClick = {}) {
                            Icon(
                                painterResource(R.drawable.ic_conversation),
                                contentDescription = "New Conversation"
                            )
                        }
                    }
                }
                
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
                        
                        Box(modifier = Modifier
                            .size(240.dp)
                            .constrainAs(background) {
                                top.linkTo(title.bottom, margin = 32.dp)
                                centerHorizontallyTo(parent)
                            }
                        ) {
                            LottieAnimation(
                                composition = composition,
                                progress = { lottieAnimatable },
                                renderMode = RenderMode.AUTOMATIC,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        
                        // message bubble
                        Box(
                            modifier = Modifier
                                .constrainAs(messageBubble) {
                                    top.linkTo(
                                        background.top, margin = if (!showAlternateMessage) {
                                            12.dp
                                        } else {
                                            178.dp
                                        }
                                    )
                                    start.linkTo(centerGuideline)
                                    end.linkTo(parent.end, margin = 12.dp)
                                    width = Dimension.fillToConstraints
                                }
                                .height(56.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color.White)
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = if (!showAlternateMessage) {
                                    "Hello! I'm ELLA, your AI Friend"
                                } else {
                                    "Is there anything you want to know?"
                                },
                                fontSize = 14.sp,
                                color = Color(0xE5000000),
                                lineHeight = 18.sp,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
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
                                .height(72.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color.White)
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
                                onClick = { /* Handle microphone click */ },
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
                            
                            // Keyboard button
                            IconButton(
                                onClick = { /* Handle text input */ },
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
                            if (!isConnected) {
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
                                    Icon(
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
        HomeScreen()
    }
}
