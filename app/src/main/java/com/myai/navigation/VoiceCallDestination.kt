package com.myai.navigation

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import cafe.adriel.voyager.core.screen.Screen
import com.myai.ui.voicecall.VoiceCallScreen
import com.myai.ui.voicecall.rememberVoiceCallCoordinator

/**
 * 语音通话界面的导航目标
 */
class VoiceCallDestination : Screen {
    @Composable
    override fun Content() {
        // 创建协调器
        val coordinator = rememberVoiceCallCoordinator()
        val uiState by coordinator.uiStateFlow.collectAsState()
        val context = LocalContext.current
        
        // 权限请求结果处理
        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            // 将权限结果传递给Coordinator
            coordinator.onPermissionResult(isGranted)
        }
        
        // 检查录音权限并请求
        LaunchedEffect(Unit) {
            when (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)) {
                PackageManager.PERMISSION_GRANTED -> {
                    // 已有权限，直接请求开始录音
                    coordinator.onPermissionResult(true)
                }
                else -> {
                    // 请求录音权限
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
        
        // 设置ViewModel的Context并在页面销毁时清理资源
        DisposableEffect(Unit) {
            onDispose {
                coordinator.cleanup()
            }
        }
        
        // 调用UI组件
        VoiceCallScreen(
            uiState = uiState,
            actions = coordinator.provideVoiceCallActions()
        )
    }
}
