package com.myai

import android.R.attr.src
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import com.myai.bluetooth.BluetoothAudioActivity
import com.myai.bluetooth.DualAudioActivity
import com.myai.bluetooth.VoiceRecordingActivity
import com.myai.navigation.LoginScreenDestination
import com.myai.navigation.HomeScreenDestination
import com.myai.ui.theme.MyAITheme
import com.myai.data.user.IUserManager
import org.koin.android.ext.android.inject
import com.myai.data.api.NetworkClient
import com.myai.data.datastore.UserPreferences
import com.myai.data.session.SessionManager
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    private val userManager: IUserManager by inject()
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        
        // 添加系统级返回按钮处理
        val backPressedCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // 允许Voyager处理返回事件
                // 在这里没有特殊逻辑，因为Voyager内部处理返回堆栈
                // 如果在根屏幕，不进行拦截则将退出应用
                if (isTaskRoot) {
                    // 只有在根屏幕时才允许退出应用
                    this@MainActivity.finish()
                }
            }
        }
        
        // 将回调添加到返回按键分发器
        onBackPressedDispatcher.addCallback(this, backPressedCallback)
        
        setContent {
            MyAITheme {
                var initialScreen by remember { mutableStateOf<Screen>(LoginScreenDestination()) }
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var startupComplete by remember { mutableStateOf(false) }
                
                // 全局Session过期监听 - 始终运行，不依赖于startupComplete
                LaunchedEffect(Unit) {
                    SessionManager.sessionExpiredFlow.collect {
                        Log.w("MainActivity", "Session expired detected, logging out user")
                        // 退出登录
                        userManager.logout()
                        // 清除网络客户端token
                        NetworkClient.setToken(null)
                        // 重置session过期状态，防止重复触发
                        SessionManager.resetSessionExpiredState()
                        // Navigate to login screen
                        initialScreen = LoginScreenDestination()
                        Toast.makeText(
                            context,
                            "Session expired. Please log in again.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                
                // 启动时检查token状态
                LaunchedEffect(Unit) {
                    val token = userManager.getTokenFlow().first()
                    if (token.isNullOrBlank()) {
                        userManager.clearLocalUserData()
                        // UserPreferences的清除已经包含在userManager.clearLocalUserData()中
                        NetworkClient.setToken(null)
                        // 重置session过期状态
                        SessionManager.resetSessionExpiredState()
                        initialScreen = LoginScreenDestination()
                    } else {
                        NetworkClient.setToken(token)
                        // 重置session过期状态，因为有有效token
                        SessionManager.resetSessionExpiredState()
                        initialScreen = HomeScreenDestination()
                    }
                    startupComplete = true
                }
                
                if (startupComplete) {
                    Navigator(initialScreen) { navigator ->
                        // 捕获并处理系统返回键
                        BackHandler {
                            if (navigator.canPop) {
                                navigator.pop()
                            } else {
                                this@MainActivity.finish()
                            }
                        }
                        // 使用SlideTransition实现屏幕切换动画
                        SlideTransition(navigator)
                    }
                }
            }
        }
    }
}

// 主页面内容，将由Voyager导航到此页面
@Composable
fun MainScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "MyAI Android App",
            style = MaterialTheme.typography.headlineMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "蓝牙音频功能",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "连接蓝牙耳机并播放音乐",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val intent = Intent(context, BluetoothAudioActivity::class.java)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开蓝牙音频")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    onHomeClick: () -> Unit = {}
) {
    val context = LocalContext.current
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()) // 添加垂直滚动
            .padding(16.dp)
            .windowInsetsPadding(WindowInsets.systemBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "MyAI Android App",
            style = MaterialTheme.typography.headlineMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "蓝牙音频功能",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "连接蓝牙耳机并播放音乐",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val intent = Intent(context, BluetoothAudioActivity::class.java)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开蓝牙音频")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "语音收集功能",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "从蓝牙耳机收集语音输入",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val intent = Intent(context, VoiceRecordingActivity::class.java)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开语音收集")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "同步音频功能",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "同时播放和录制音频",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val intent = Intent(context, DualAudioActivity::class.java)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开同步音频")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Home Button (New Addition)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MyAI 主界面",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "打开MyAI主界面并查看蓝牙连接状态",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = onHomeClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("打开MyAI主界面")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MyAITheme {
        MainScreen(onHomeClick = {})
    }
}
