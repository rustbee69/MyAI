package com.myai.ui.profile

import android.util.Log

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height

import androidx.compose.foundation.shape.RoundedCornerShape
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.myai.R
import com.myai.data.model.User
import com.myai.data.user.IUserManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.rememberCoroutineScope

/**
 * 设置页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel? = null,
    onDismiss: () -> Unit,
    onEditProfileClick: () -> Unit,
    onLogoutClick: () -> Unit = {},
    onLanguageClick: () -> Unit = {},
    onVoiceSelectionClick: () -> Unit = {},
    onUserAgreementClick: () -> Unit = {},
    onPrivacyAgreementClick: () -> Unit = {},
    onContactUsClick: () -> Unit = {},
    onBillingClick: () -> Unit = {},
    forceRefresh: Boolean = false
) {
    // 状态变量
    var startKnowledgeBase by remember { mutableStateOf(false) }
    var enableHistoricalConversations by remember { mutableStateOf(false) }
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // 获取UserManager和应用版本号
    val userManager = org.koin.java.KoinJavaComponent.getKoin().get<IUserManager>()
    val packageInfo = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: Exception) {
            null
        }
    }
    val version = remember { "V${packageInfo?.versionName ?: "1.0"}" }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        // 使用koinViewModel获取UserManager
        val userManager = org.koin.java.KoinJavaComponent.getKoin().get<IUserManager>()
        // 获取用户数据流
        val userDataFlow = userManager.getUserFlow()
        // 将数据流转换为状态
        val userData = userDataFlow.collectAsState(initial = User("", "", "")).value
        
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .background(Color(0xFFF7F7FA))
                .verticalScroll(scrollState)
        ) {
            // 用户信息卡片
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditProfileClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 用户头像
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEEEEEE)),
                    contentAlignment = Alignment.Center
                ) {
                    if (userData?.avatar != null) {
                        // 显示用户头像
                        Image(
                            painter = rememberAsyncImagePainter(
                                ImageRequest.Builder(LocalContext.current)
                                    .data(userData.avatar)
                                    .crossfade(true)
                                    .build()
                            ),
                            contentDescription = "User Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // 默认头像
                        Icon(
                            painter = painterResource(id = R.drawable.ic_avatar_default),
                            contentDescription = "User Avatar",
                            tint = Color.Unspecified
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // 用户名
                Text(
                    text = userData?.name.orEmpty(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333),
                    modifier = Modifier.weight(1f)
                )
                
                // 右箭头
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = "Edit Profile",
                    tint = Color(0xFFCCCCCC)
                )
            }
            
            // 硬件类别名
            SectionTitle(text = "Hardware class name")
            
            // 知识库开关
            SwitchItem(
                text = "Start the knowledge base",
                checked = startKnowledgeBase,
                onCheckedChange = { startKnowledgeBase = it }
            )
            
            // 历史对话作为知识库
            SwitchItem(
                text = "Enable historical conversations as the knowledge base",
                checked = enableHistoricalConversations,
                onCheckedChange = { enableHistoricalConversations = it }
            )
            
            // 语言选择
            NavigationItem(
                text = "Language",
                value = "English",
                onClick = onLanguageClick
            )
            
            // 语音选择
            NavigationItem(
                text = "Voice selection",
                value = "amiable",
                onClick = onVoiceSelectionClick
            )
            
            // 服务协议
            SectionTitle(text = "Service agreement")
            
            // 用户协议
            NavigationItem(
                text = "User agreement",
                onClick = onUserAgreementClick
            )
            
            // 隐私协议
            NavigationItem(
                text = "Privacy agreement",
                onClick = onPrivacyAgreementClick
            )
            
            // 关于部分
            SectionTitle(text = "About")
            
            // 联系我们
            NavigationItem(
                text = "Contact us",
                onClick = onContactUsClick
            )
            
            // 计费
            NavigationItem(
                text = "Billing",
                onClick = onBillingClick
            )
            
            // 版本更新
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Version update",
                    fontSize = 16.sp,
                    color = Color(0xFF333333)
                )
                
                Text(
                    text = version,
                    fontSize = 16.sp,
                    color = Color(0xFF999999)
                )
            }
            
            // 退出登录按钮
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log out",
                    color = Color.Red,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier
                        .clickable { showLogoutConfirmation = true }
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                )
            }
            
            // 退出登录确认对话框
            if (showLogoutConfirmation) {
                LogoutConfirmationDialog(
                    onDismiss = { showLogoutConfirmation = false },
                    onConfirm = {
                        // 开始登出过程
                        isLoggingOut = true
                        coroutineScope.launch {
                            try {
                                // 调用UserManager执行登出
                                userManager.logout()
                                    .onSuccess { 
                                        // 登出成功后才关闭对话框
                                        showLogoutConfirmation = false
                                        // 调用外部提供的logout回调
                                        onLogoutClick()
                                    }
                                    .onFailure { error ->
                                        // 处理登出失败
                                        Log.e("SettingsScreen", "退出登录失败", error)
                                    }
                            } finally {
                                isLoggingOut = false
                            }
                        }
                    },
                    isLoading = isLoggingOut
                )
            }
            
            // 底部指示器
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFFDDDDDD))
                )
            }
        }
    }
}

/**
 * 退出登录确认对话框
 */
@Composable
private fun LogoutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isLoading: Boolean = false
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(300.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 内容部分
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Log out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF3D4A8E),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Logging out will not result in the loss of any data. You can still log in to your account.",
                        fontSize = 14.sp,
                        color = Color.Black,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                
                // 水平分隔线
                HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                
                // 按钮行
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    // Cancel Button
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(0.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF666666),
                            containerColor = Color.Transparent
                        )
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    // 垂直分隔线
                    VerticalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                    
                    // Log out Button
                    TextButton(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(0.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF3D4A8E),
                            containerColor = Color.Transparent
                        ),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            // 显示加载指示器
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF3D4A8E),
                                strokeWidth = 2.dp
                            )
                        } else {
                            // 显示文本
                            Text(
                                text = "Log out",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 分区标题
 */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = Color(0xFF999999),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

/**
 * 开关项
 */
@Composable
private fun SwitchItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            color = Color(0xFF333333),
            modifier = Modifier.weight(1f)
        )
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF4A4A89),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFDDDDDD)
            )
        )
    }
}

/**
 * 导航项
 */
@Composable
private fun NavigationItem(
    text: String,
    value: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            color = Color(0xFF333333),
            modifier = Modifier.weight(1f)
        )
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (value != null) {
                Text(
                    text = value,
                    fontSize = 16.sp,
                    color = Color(0xFF999999)
                )
                
                Spacer(modifier = Modifier.width(4.dp))
            }
            
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = "Navigate",
                tint = Color(0xFFCCCCCC)
            )
        }
    }
}
