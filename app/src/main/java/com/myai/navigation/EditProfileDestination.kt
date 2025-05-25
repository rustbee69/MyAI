package com.myai.navigation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.profile.EditProfileContent
import com.myai.ui.profile.EditProfileViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * 编辑个人资料页面的导航目标
 */
class EditProfileDestination : Screen {
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        // 获取当前导航器
        val navigator = LocalNavigator.currentOrThrow
        val coroutineScope = rememberCoroutineScope()
        
        // 初始化BottomSheet状态
        val sheetState = rememberModalBottomSheetState()
        
        // 直接使用依赖注入获取ViewModel
        val viewModel: EditProfileViewModel = koinViewModel()
        
        // 渲染编辑个人资料底部表单
        ModalBottomSheet(
            onDismissRequest = { navigator.pop() },
            sheetState = sheetState
        ) {
            EditProfileContent(
                viewModel = viewModel,
                onDismiss = { 
                    coroutineScope.launch {
                        sheetState.hide()
                        navigator.pop()
                    }
                }
            )
        }
    }
}
