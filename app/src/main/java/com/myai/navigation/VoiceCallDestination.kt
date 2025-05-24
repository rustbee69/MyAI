package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.voicecall.VoiceCallScreen
import com.myai.ui.voicecall.VoiceCallViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * 语音通话界面的导航目标
 */
class VoiceCallDestination : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val viewModel = koinViewModel<VoiceCallViewModel>()
        
        VoiceCallScreen(
            viewModel = viewModel,
            onBackClick = { navigator.pop() }
        )
    }
}
