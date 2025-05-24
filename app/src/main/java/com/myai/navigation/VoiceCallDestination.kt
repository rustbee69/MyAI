package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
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
        
        // 设置ViewModel的Context并在页面销毁时清理资源
        DisposableEffect(Unit) {
            coordinator.setContext(context)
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
