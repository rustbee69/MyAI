package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.screen.Screen
import com.myai.ui.conversation.ConversationScreen
import com.myai.ui.conversation.rememberConversationActions
import com.myai.ui.conversation.rememberConversationCoordinator


/**
 * 会话界面的导航目标
 */
class ConversationDestination(val conversationId: String? = null) : Screen {
    @Composable
    override fun Content() {
        val coordinator = rememberConversationCoordinator(conversationId)
        
        val uiState by coordinator.uiStateFlow.collectAsStateWithLifecycle()
        
        val actions = rememberConversationActions(coordinator)
        
        ConversationScreen(uiState = uiState, actions = actions)
    }
}