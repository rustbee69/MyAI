package com.myai.navigation

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.profile.EditProfileScreen
import com.myai.ui.profile.EditProfileViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * 编辑个人资料页面的导航目标
 */
class EditProfileDestination : Screen {
    
    @Composable
    override fun Content() {
        // 获取当前导航器
        val navigator = LocalNavigator.currentOrThrow
        
        // 直接使用依赖注入获取ViewModel
        val viewModel: EditProfileViewModel = koinViewModel()
        
        // 渲染编辑个人资料界面
        EditProfileScreen(
            viewModel = viewModel,
            onNavigateBack = { navigator.pop() }
        )
    }
}
