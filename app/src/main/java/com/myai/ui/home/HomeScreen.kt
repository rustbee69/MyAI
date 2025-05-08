package com.myai.ui.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myai.bluetooth.BluetoothViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    bluetoothViewModel: BluetoothViewModel = viewModel(),
) {
    val isConnected by bluetoothViewModel.isConnected.collectAsState()
    var showAlternateMessage by remember { mutableStateOf(false) }
    
    // Timer to switch message after 5 seconds
    LaunchedEffect(Unit) {
        delay(5000)
        showAlternateMessage = true
    }
    
    // 顶部无黑色，背景为浅色
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF5F8FF))) {
        // 背景笑脸
        Image(
            painter = painterResource(id = R.drawable.img_bg_smile),
            contentDescription = "Ella Background",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .align(Alignment.TopCenter),
            alpha = 1f
        )
        // 内容层
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 56.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // AI Name
            Text(
                text = "ELLA",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4A4A89)
            )
            
            // AI Avatar with bubble message
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                // Bubble message
                if (isConnected) {
                    // Connected message 
                    Box(
                        modifier = Modifier
                            .offset(x = (70).dp, y = (-30).dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        this@Column.AnimatedVisibility(
                            visible = !showAlternateMessage,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = "Hello!I'm ELLA , your\nAI Friend",
                                fontSize = 14.sp,
                                color = Color(0xFF333333)
                            )
                        }
                        
                        this@Column.AnimatedVisibility(
                            visible = showAlternateMessage,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = "Is there anything you\nwant to know?",
                                fontSize = 14.sp,
                                color = Color(0xFF333333)
                            )
                        }
                    }
                } else {
                    // Not connected message
                    Box(
                        modifier = Modifier
                            .offset(x = (70).dp, y = (-30).dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        this@Column.AnimatedVisibility(
                            visible = !showAlternateMessage,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = "Hello!I'm ELLA , your\nAI Friend",
                                fontSize = 14.sp,
                                color = Color(0xFF333333)
                            )
                        }
                        
                        this@Column.AnimatedVisibility(
                            visible = showAlternateMessage,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Text(
                                text = "Is there anything you\nwant to know?",
                                fontSize = 14.sp,
                                color = Color(0xFF333333)
                            )
                        }
                    }
                }
                
                // AI Avatar with gradient background
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFBFB1E8),
                                    Color(0xFF9F8CDC)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Two white eyes
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp, 24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp, 24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(40.dp))
            
            // Main Text
            Text(
                text = "Welcome to MyAI",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4A4A89)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Subtitle Text
            Text(
                text = "Listening now!",
                fontSize = 16.sp,
                color = Color(0xFF666666)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Additional Text
            Text(
                text = "you can speak directly to your needs",
                fontSize = 14.sp,
                color = Color(0xFF999999)
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Action Buttons
            Card(
                modifier = Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.dp,
                        color = Color(0xFFDDDDDD),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(Color.White)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mic Button
                    IconButton(
                        onClick = { },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE6E1FF))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Microphone",
                            tint = Color(0xFF8A7FD8)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // Text Button
                    IconButton(
                        onClick = { },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_edit),
                            contentDescription = "Edit",
                            tint = Color(0xFF8A7FD8)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Bottom Text
            Text(
                text = "Click to connect to the Bluetooth device and have a pleasant chat on the device",
                fontSize = 14.sp,
                color = Color(0xFF999999),
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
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
