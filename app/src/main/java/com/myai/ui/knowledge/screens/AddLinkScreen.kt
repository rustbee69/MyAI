package com.myai.ui.knowledge.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myai.data.model.Document
import com.myai.ui.knowledge.components.AddContentScaffold
import com.myai.ui.knowledge.components.generateDefaultTitle
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * 添加链接知识页面
 */
@Composable
fun AddLinkScreen(
    viewModel: AddLinkViewModel = koinViewModel(),
    onBack: () -> Unit = {},
    onSaveSuccess: (Document) -> Unit = {}
) {
    var link by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    
    // 自动生成标题逻辑
    var shouldUseAutoTitle by remember { mutableStateOf(true) }
    
    // 获取键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current
    
    // 当链接内容首次有值时自动生成标题
    LaunchedEffect(link) {
        if (link.isNotEmpty() && title.isEmpty() && shouldUseAutoTitle) {
            title = generateDefaultTitle("Link")
        }
    }
    
    // 如果用户手动修改了标题，则不再自动生成
    LaunchedEffect(title) {
        if (title.isNotEmpty() && title != generateDefaultTitle("Link")) {
            shouldUseAutoTitle = false
        }
    }
    
    // 状态监听
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    // 错误处理
    LaunchedEffect(uiState) {
        if (uiState is AddLinkUiState.Error) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = (uiState as AddLinkUiState.Error).message
                )
            }
        } else if (uiState is AddLinkUiState.Success) {
            onSaveSuccess((uiState as AddLinkUiState.Success).document)
        }
    }
    
    // 按钮启用状态
    val actionEnabled = remember(title, link, uiState) {
        title.isNotEmpty() && isValidUrl(link) && uiState !is AddLinkUiState.Loading
    }
    
    // 使用通用脚手架
    AddContentScaffold(
        contentType = "link",
        title = title,
        onTitleChange = { title = it },
        isLoading = uiState is AddLinkUiState.Loading,
        isActionEnabled = actionEnabled,
        onBack = onBack,
        onAction = {
            // 隐藏键盘
            keyboardController?.hide()
            
            if (title.isNotEmpty() && isValidUrl(link)) {
                viewModel.addLinkDocument(title, link)
            }
        },
        snackbarHostState = snackbarHostState,
        actionLabel = "OK",
        content = {
            // 链接输入区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Link",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 链接输入框
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                ) {
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp, horizontal = 8.dp),
                        placeholder = {
                            Text(
                                text = "Enter URL (e.g. https://example.com)",
                                color = Color.Black.copy(alpha = 0.5f)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        ),
                        enabled = uiState !is AddLinkUiState.Loading
                    )
                }
                
                // 链接验证提示
                if (link.isNotEmpty() && !isValidUrl(link)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Please enter a valid URL starting with http:// or https://",
                        color = Color.Red,
                        fontSize = 12.sp
                    )
                }
            }
        }
    )
}

/**
 * 简单的URL校验函数
 */
private fun isValidUrl(url: String): Boolean {
    return url.isNotEmpty() && (url.startsWith("http://") || url.startsWith("https://"))
}

@Preview
@Composable
fun AddLinkScreenPreview() {
    AddLinkScreen()
}