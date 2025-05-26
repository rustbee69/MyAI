package com.myai.navigation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import cafe.adriel.voyager.core.screen.Screen
import com.myai.ui.voicecall.VoiceCallActions
import com.myai.ui.voicecall.VoiceCallScreen
import com.myai.ui.voicecall.VoiceCallState
import com.myai.ui.voicecall.rememberVoiceCallCoordinator
import kotlinx.coroutines.delay

/**
 * 语音通话界面的导航目标
 */
class VoiceCallDestination : Screen {
    companion object {
        private const val TAG = "VoiceCallPermission"
        
        /**
         * 检查是否有录音权限
         */
        private fun hasRecordPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }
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
        
        // 监听麦克风按钮点击
        // 在Coordinator中的toggleMute被调用时可能需要显示权限对话框
        LaunchedEffect(uiState) {
            // 如果当前状态是静音，检查是否是因为权限原因
            val currentState = coordinator.getCurrentState()
            if (currentState is VoiceCallState.Muted && !hasRecordPermission(context)) {
                // 根据不同情况显示相应的对话框
                val activity = context as? Activity
                if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                        activity, Manifest.permission.RECORD_AUDIO
                    )
                ) {
                    // 用户之前拒绝过，但没有选择"不再询问"
                    if (!showPermissionDialog && !showSettingsDialog) {
                        Log.d(TAG, "检测到麦克风按钮点击，显示权限对话框")
                    }
                } else if (coordinator.hasAskedForPermission) {
                    // 用户之前已经拒绝并选择了"不再询问"
                    if (!showPermissionDialog && !showSettingsDialog) {
                        Log.d(TAG, "检测到麦克风按钮点击，显示设置对话框")
                    }
                }
            }
        }
        
        // 主界面
        VoiceCallScreen(
            uiState = uiState,
            actions = VoiceCallActions(
                onMuteToggle = {
                    // 处理麦克风按钮点击
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context, 
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    
                    if (!hasPermission) {
                        // 没有权限，显示权限对话框
                        val activity = context as? Activity
                        if (activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
                                activity, Manifest.permission.RECORD_AUDIO
                            )
                        ) {
                            // 用户之前拒绝过，但没有选择"不再询问"
                            showPermissionDialog = true
                        } else if (coordinator.hasAskedForPermission) {
                            // 用户选择了"不再询问"
                            showSettingsDialog = true
                        } else {
                            // 首次请求
                            showPermissionDialog = true
                        }
                        coordinator.toggleMute() // 仍然调用toggleMute以确保状态正确
                    } else {
                        // 有权限，正常切换静音状态
                        coordinator.toggleMute()
                    }
                },
                onEndCall = coordinator::endCall,
                onInterrupt = coordinator::interruptAIResponse,
                onStartRecording = coordinator::onStartRecording,
                onStopRecording = coordinator::onStopRecording
            ),
            modifier = Modifier.fillMaxSize()
        )
        
        // 在UI加载完成后检查录音权限
        LaunchedEffect(Unit) {
            // 添加小延迟，确保UI先完全加载
            delay(300)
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
                        // 通知权限被拒绝，并显示错误（因为用户已选择"不再询问"）
                        coordinator.onPermissionResult(false, true)
                    } else {
                        // 首次进入页面，显示我们的权限对话框
                        Log.d(TAG, "首次请求权限，显示权限对话框")
                        showPermissionDialog = true
                    }
                    // 仅在不再询问时调用权限被拒绝的处理
                    // 其他情况下等待用户选择
                }
            }
        }
        
        // 权限请求对话框
        if (showPermissionDialog) {
            Log.d(TAG, "显示权限请求对话框")
            AlertDialog(
                onDismissRequest = { /* 禁止点击外部关闭 */ },
                title = { Text("需要录音权限") },
                text = { Text("为了使用语音通话功能，我们需要访问您的麦克风。请授予麦克风权限以继续。") },
                confirmButton = {
                    TextButton(onClick = {
                        Log.d(TAG, "点击授予权限按钮")
                        showPermissionDialog = false
                        coordinator.setAskedForPermission(true)
                        
                        // 检查当前权限状态
                        val activity = context as? Activity
                        val permissionStatus = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        )
                        
                        if (permissionStatus == PackageManager.PERMISSION_GRANTED) {
                            // 已有权限，直接开始录音
                            Log.d(TAG, "已有权限，直接开始录音")
                            coordinator.onPermissionResult(true)
                        } else if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                                activity, Manifest.permission.RECORD_AUDIO
                            ) && coordinator.hasAskedForPermission
                        ) {
                            // 只有当之前请求过权限且用户选择了"不再询问"才显示设置引导对话框
                            Log.d(TAG, "用户已在设置中拒绝权限，显示设置引导对话框")
                            showSettingsDialog = true  // 显示设置引导对话框
                        } else {
                            // 正常请求权限
                            try {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                Log.d(TAG, "成功调用权限请求")
                            } catch (e: Exception) {
                                Log.e(TAG, "请求权限时出错", e)
                                Toast.makeText(context, "Permission request failed, please try again", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Text("Grant Permission")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        Log.d(TAG, "点击取消按钮")
                        showPermissionDialog = false
                        // 只通知coordinator保持静音状态，使用特殊标记表明这是用户主动拒绝
                        // 但不调用可能触发导航的方法
                        coordinator.setMutedState()
                    }) {
                        Text("Cancel")
                    }
                }
            )
        }
        
        // 前往设置页面的对话框
        if (showSettingsDialog) {
            Log.d(TAG, "显示前往设置对话框")
            AlertDialog(
                onDismissRequest = { /* 禁止点击外部关闭 */ },
                title = { Text("Recording Permission Required") },
                text = { Text("The voice call feature requires recording permission, but you have denied this permission.\n\nPlease go to the settings page to manually enable the permission in order to use the voice call feature.") },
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
                            Toast.makeText(context, "Cannot open settings page", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("Go to Settings")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        Log.d(TAG, "点击取消按钮")
                        showSettingsDialog = false
                        // 使用安全方法设置静音状态，避免触发导航
                        coordinator.setMutedState()
                    }) {
                        Text("Cancel")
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
        
        // UI组件已在上面调用，这里不需要重复调用
    }
}
