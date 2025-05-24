package com.myai.navigation

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import cafe.adriel.voyager.core.screen.Screen
import com.myai.ui.voicecall.VoiceCallActions
import com.myai.ui.voicecall.VoiceCallScreen
import com.myai.ui.voicecall.rememberVoiceCallCoordinator

/**
 * 语音通话界面的导航目标
 */
class VoiceCallDestination : Screen {
    companion object {
        private const val TAG = "VoiceCallPermission"
    }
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
            Log.d(TAG, "权限请求结果: $isGranted")
            coordinator.onPermissionResult(isGranted)
        }
        
        // 权限请求对话框状态
        var showPermissionDialog by remember { mutableStateOf(false) }
        var showSettingsDialog by remember { mutableStateOf(false) }
        
        // 检查录音权限
        LaunchedEffect(Unit) {
            Log.d(TAG, "检查录音权限")
            when (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)) {
                PackageManager.PERMISSION_GRANTED -> {
                    // 已有权限，直接请求开始录音
                    Log.d(TAG, "已有录音权限，开始录音")
                    coordinator.onPermissionResult(true)
                }
                else -> {
                    // 用户需要授予权限
                    Log.d(TAG, "没有录音权限，需要请求")
                    val activity = context as? Activity
                    if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                            activity, Manifest.permission.RECORD_AUDIO
                        )
                    ) {
                        // 用户之前拒绝过，但没有选择"不再询问"
                        Log.d(TAG, "用户之前拒绝过，显示权限说明对话框")
                        showPermissionDialog = true
                    } else if (coordinator.hasAskedForPermission) {
                        // 用户之前已经拒绝并选择了"不再询问"
                        Log.d(TAG, "用户已选择不再询问，显示设置对话框")
                        showSettingsDialog = true
                        // 通知权限被拒绝
                        coordinator.onPermissionResult(false)
                    } else {
                        // 首次进入页面，显示我们的权限对话框
                        Log.d(TAG, "首次请求权限，显示权限对话框")
                        showPermissionDialog = true
                    }
                    
                    // 如果没有权限，确保设置静音状态
                    coordinator.onPermissionResult(false)
                }
            }
        }
        
        // 权限请求对话框
        if (showPermissionDialog) {
            Log.d(TAG, "显示权限请求对话框")
            AlertDialog(
                onDismissRequest = { 
                    Log.d(TAG, "关闭权限对话框 - 自动取消")
                    showPermissionDialog = false 
                    coordinator.onPermissionResult(false)
                },
                title = { Text("需要录音权限") },
                text = { Text("为了使用语音通话功能，我们需要访问您的麦克风。请授予麦克风权限以继续。") },
                confirmButton = {
                    TextButton(onClick = {
                        Log.d(TAG, "点击授予权限按钮，即将请求系统权限")
                        showPermissionDialog = false
                        coordinator.setAskedForPermission(true)
                        try {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            Log.d(TAG, "成功调用权限请求")
                        } catch (e: Exception) {
                            Log.e(TAG, "请求权限时出错", e)
                            Toast.makeText(context, "请求权限失败，请重试", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("授予权限")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        Log.d(TAG, "点击取消按钮")
                        showPermissionDialog = false
                        coordinator.onPermissionResult(false)
                    }) {
                        Text("取消")
                    }
                }
            )
        }
        
        // 前往设置页面的对话框
        if (showSettingsDialog) {
            Log.d(TAG, "显示前往设置对话框")
            AlertDialog(
                onDismissRequest = { 
                    Log.d(TAG, "关闭设置对话框 - 自动取消")
                    showSettingsDialog = false 
                    coordinator.onPermissionResult(false)
                },
                title = { Text("需要录音权限") },
                text = { Text("语音通话功能需要录音权限，但您已经拒绝了此权限。\n\n请前往设置页面手动开启权限，以便使用语音通话功能。") },
                confirmButton = {
                    TextButton(onClick = {
                        Log.d(TAG, "点击前往设置按钮")
                        showSettingsDialog = false
                        try {
                            // 打开应用设置页面
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                            Log.d(TAG, "成功打开设置页面")
                        } catch (e: Exception) {
                            Log.e(TAG, "打开设置页面失败", e)
                            Toast.makeText(context, "无法打开设置页面", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("前往设置")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        Log.d(TAG, "点击取消按钮")
                        showSettingsDialog = false 
                        coordinator.onPermissionResult(false)
                    }) {
                        Text("取消")
                    }
                }
            )
        }
        
        // 设置ViewModel的Context并在页面销毁时清理资源
        DisposableEffect(Unit) {
            onDispose {
                coordinator.cleanup()
            }
        }
        
        // 调用UI组件
        VoiceCallScreen(
            uiState = coordinator.uiStateFlow.value,
            actions = VoiceCallActions(
                onMuteToggle = { coordinator.toggleMute() },
                onEndCall = { coordinator.endCall() },
                onInterrupt = { coordinator.interruptAIResponse() },
                onStartRecording = { coordinator.onStartRecording() },
                onStopRecording = { coordinator.onStopRecording() }
            )
        )
    }
}
