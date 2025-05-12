package com.myai.ui.knowledge.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.ui.knowledge.screens.AddTextUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 通用添加内容脚手架，提供通用的顶部栏、背景和标题输入区域
 */
@Composable
fun AddContentScaffold(
    contentType: String,
    title: String,
    onTitleChange: (String) -> Unit,
    isLoading: Boolean,
    isActionEnabled: Boolean,
    onBack: () -> Unit,
    onAction: () -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable () -> Unit,
    actionLabel: String = "OK"
) {
    // 生成一个可组合的loading容器
    val loadingOverlay: @Composable () -> Unit = {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF4A56C8),
                    modifier = Modifier.size(48.dp),
                    strokeWidth = 4.dp
                )
            }
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        // 使用Box将内容和loading叠加
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            // 内容区块
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFE6F0FB), // 顶部颜色 - 浅蓝色
                                Color(0xFFD5E5F6)  // 底部颜色 - 稍深一点的蓝色
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 顶部栏
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 返回按钮
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color(0xFF3D4A8E),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    // 标题
                    Text(
                        text = "Add $contentType",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF000000),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    
                    // 行动按钮(OK或提交)
                    val okColor =
                        if (isActionEnabled) Color(0XFF3D4A8E) else Color(0XFF3D4A8E).copy(alpha = 0.5f)
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(32.dp)
                            .width(if (actionLabel.length > 2) 60.dp else 50.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(BorderStroke(1.dp, okColor), RoundedCornerShape(6.dp))
                            .clickable(
                                enabled = isActionEnabled,
                                onClick = onAction
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = actionLabel,
                            color = okColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                
                // 内容区域
                content()
                
                // 标题区域
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = "Title",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF333333)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // 标题输入框
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // 显示占位符文本，当title为空时
                            if (title.isEmpty()) {
                                Text(
                                    text = "Add title",
                                    fontSize = 14.sp,
                                    color = Color.Black.copy(alpha = 0.5f)
                                )
                            }
                            
                            // 基础TextField没有内置占位符和边框
                            BasicTextField(
                                value = title,
                                onValueChange = onTitleChange,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = Color(0xFF333333)
                                ),
                                singleLine = true,
                                cursorBrush = SolidColor(Color(0xFF5B67CA))
                            )
                        }
                    }
                }
            }
            }
            
            // 显示loading遮罩
            loadingOverlay()
        }
    }
}

/**
 * 生成默认标题：{contentType}{当前时间}
 */
fun generateDefaultTitle(contentType: String): String {
    val timeStamp = SimpleDateFormat("yyyyMMddHHmm", Locale.getDefault()).format(Date())
    return "$contentType$timeStamp"
}
