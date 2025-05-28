package com.myai.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.data.user.IUserManager
import kotlinx.coroutines.launch

/**
 * 语言选择页面
 */
@Composable
fun LanguageScreen(
    userManager: IUserManager,
    onDismiss: () -> Unit
) {
    // 状态变量
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    
    // 获取当前语言设置
    val currentLanguage by userManager.getLanguageFlow().collectAsState(initial = "en")
    
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xffF7F7FA))
        ) {
            // 顶部导航栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
                    .height(40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    modifier = Modifier.size(24.dp),
                    onClick = onDismiss,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = "back",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Language",
                        fontSize = 16.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            // 语言选项列表
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                // 英文选项
                LanguageItem(
                    language = "English",
                    isSelected = currentLanguage == "en",
                    isLoading = isLoading && currentLanguage != "en",
                    onClick = {
                        if (currentLanguage != "en" && !isLoading) {
                            isLoading = true
                            coroutineScope.launch {
                                userManager.updateLanguage("en")
                                isLoading = false
                            }
                        }
                    }
                )
                
                // 分隔线
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color(0xFFDDDDDD))
                )
                
                // 中文选项
                LanguageItem(
                    language = "中文",
                    isSelected = currentLanguage == "zh",
                    isLoading = isLoading && currentLanguage != "zh",
                    onClick = {
                        if (currentLanguage != "zh" && !isLoading) {
                            isLoading = true
                            coroutineScope.launch {
                                userManager.updateLanguage("zh")
                                isLoading = false
                            }
                        }
                    }
                )
            }
        }
    }
}

/**
 * 语言选项项目
 */
@Composable
private fun LanguageItem(
    language: String,
    isSelected: Boolean,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = language,
            fontSize = 16.sp,
            color = if (isSelected) Color(0xFF3D4A8E) else Color(0xFF333333),
            modifier = Modifier.weight(1f)
        )
        
        if (isLoading) {
            // 显示加载指示器
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color(0xFF5B67CA)
            
            )
        } else if (isSelected) {
            // 显示选中指示器
            Icon(
                painter = painterResource(id = R.drawable.ic_selected),
                contentDescription = "Selected",
                tint = Color(0xFF5B67CA)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LanguageScreenPreview() {
    LanguageScreen(
        userManager = PreviewUserManager(),
        onDismiss = {}
    )
}
