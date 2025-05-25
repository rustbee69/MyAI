package com.myai.navigation

import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.home.HomeScreen
import com.myai.ui.home.HomeScreenViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

class HomeScreenDestination : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val homeViewModel: HomeScreenViewModel = koinViewModel()
        val uiState by homeViewModel.uiState.collectAsState()
        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
        val coroutineScope = rememberCoroutineScope()
        
        // 页面初始化时加载数据
        LaunchedEffect(Unit) {
            homeViewModel.refreshUserProfile()
            homeViewModel.getConversations()
        }
        
        // 侦查登出状态，如果登出成功就导航到登录页面
        LaunchedEffect(uiState.isLogoutSuccess) {
            if (uiState.isLogoutSuccess) {
                homeViewModel.hideProfileSheet()
                navigator.popUntilRoot()
                navigator.replace(LoginScreenDestination())
            }
        }
        
        // 延迟后切换消息显示
        LaunchedEffect(Unit) {
            delay(5000)
            homeViewModel.updateMessageDisplay(true)
        }
        
        // 监听抽屉状态变化
        LaunchedEffect(drawerState.isOpen) {
            homeViewModel.onDrawerStateChanged(drawerState.isOpen, context)
        }
        
        HomeScreen(
            uiState = uiState,
            drawerState = drawerState,
            onKnowledgeBaseClick = {
                coroutineScope.launch {
                    drawerState.close()
                    navigator.push(KnowledgeBaseDestination())
                }
            },
            onConversationClick = { conversationId ->
                coroutineScope.launch {
                    drawerState.close()
                    navigator.push(ConversationDestination(conversationId))
                }
            },
            onCallClick = {
                coroutineScope.launch {
                    drawerState.close()
                    navigator.push(VoiceCallDestination())
                }
            },
            onNewConversationClick = {
                coroutineScope.launch {
                    drawerState.close()
                    navigator.push(ConversationDestination())
                }
            },
            onHardwareSettingsClick = {
                coroutineScope.launch {
                    drawerState.close()
                    navigator.push(MainScreenDestination())
                }
            },
            onLogoutClick = { homeViewModel.logout(context) },
            onEditProfile = {
                coroutineScope.launch {
                    drawerState.close()
                }
                homeViewModel.hideProfileSheet()
                navigator.push(EditProfileDestination())
            },
            onShowProfileSheet = { homeViewModel.showProfileSheet() },
            onHideProfileSheet = { homeViewModel.hideProfileSheet() },
            onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
            onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
        )
    }
}
