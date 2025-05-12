package com.myai.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.knowledge.screens.AddFileScreen
import com.myai.ui.knowledge.screens.AddFileViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * 添加文件页面目的地
 */
class AddFileDestination : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val viewModel:AddFileViewModel = koinViewModel()
        val snackbarHostState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        
        AddFileScreen(
            viewModel = viewModel,
            onBack = { navigator.pop() },
            onSaveSuccess = { document -> 
                // 上传成功后返回上一页面并显示成功消息
                navigator.pop()
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("File uploaded successfully: ${document.title}")
                }
            }
        )
    }
}
