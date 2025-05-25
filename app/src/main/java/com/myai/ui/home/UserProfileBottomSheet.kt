package com.myai.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.myai.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileBottomSheet(
    username: String,
    isVip: Boolean,
    avatarUrl: String? = null,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
    onEditProfile: () -> Unit, // 添加编辑个人资料的回调
    isLoading: Boolean = false,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    // 获取上下文
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // 状态变量
    var startKnowledgeBase by remember { mutableStateOf(false) }
    var enableHistoricalConversations by remember { mutableStateOf(false) }
    val currentLanguage = "English"
    val currentVoice = "amiable"
    val scrollState = rememberScrollState()
    
    // 登出确认对话框状态
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    
    // 使用外部传入的加载状态
    
    // 监听加载状态变化，用于处理登出成功/失败的关闭选项
    LaunchedEffect(isLoading) {
        // 如果已经切换这isLoading为false，并且登出确认对话框正在显示
        // 说明登出过程已经完成，关闭对话框
        if (!isLoading && showLogoutConfirmation) {
            showLogoutConfirmation = false
        }
    }
    
    // 获取真实的应用版本号
    val packageInfo = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: Exception) {
            null
        }
    }
    val version = remember { "V${packageInfo?.versionName ?: "1.0"}" }
    
    // 使用默认展开状态创建ModalBottomSheet
    LaunchedEffect(sheetState) {
        // 让底部表单默认展开到最大值
        sheetState.expand()
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        //windowInsets = WindowInsets(0, 0, 0, 0),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 0.dp)
                .verticalScroll(scrollState)
        ) {
            // 顶部标题栏
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Settings",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
                
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = Color.Unspecified
                    )
                }
            }
            
            // 用户资料部分 - 使用卡片样式
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clickable { 
                        // 关闭当前底部表单并跳转到编辑个人资料页面
                        onDismiss()
                        onEditProfile() 
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF9F9F9)
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 0.dp
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 用户头像 - 使用Coil加载头像或显示默认头像
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUrl != null) {
                            // 使用Coil加载头像
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(avatarUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "User Avatar",
                                modifier = Modifier.fillMaxSize(),
                                loading = {
                                    // 加载时显示默认头像图标
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_avatar_default),
                                        contentDescription = "Default Avatar",
                                        modifier = Modifier.fillMaxSize(),
                                        tint = Color.Unspecified
                                    )
                                },
                                error = {
                                    // 错误时显示默认头像图标
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_avatar_default),
                                        contentDescription = "Default Avatar",
                                        modifier = Modifier.fillMaxSize(),
                                        tint = Color.Unspecified
                                    )
                                }
                            )
                        } else {
                            // 如果没有头像链接，则显示默认头像图标
                            Icon(
                                painter = painterResource(id = R.drawable.ic_avatar_default),
                                contentDescription = "Default Avatar",
                                modifier = Modifier.fillMaxSize(),
                                tint = Color.Unspecified
                            )
                        }
                        
                        // VIP皇冠标志
                        if (isVip) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_crown),
                                    contentDescription = "VIP",
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Text(
                        text = username,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF333333)
                    )
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chevron_right),
                        contentDescription = "Edit Profile",
                        tint = Color(0xFFCCCCCC),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                // 硬件类名分组标题
                Text(
                    text = "Hardware class name",
                    fontSize = 14.sp,
                    color = Color(0xFF666666),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                
                // 设置卡片 - 包含所有开关和选项
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF9F9F9)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 0.dp
                    )
                ) {
                    // 知识库开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Start the knowledge base",
                            fontSize = 16.sp,
                            color = Color(0xFF333333)
                        )
                        
                        Switch(
                            checked = startKnowledgeBase,
                            onCheckedChange = { startKnowledgeBase = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF4A4A89),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFDDDDDD)
                            )
                        )
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFEEEEEE),
                        thickness = 0.5.dp
                    )
                    
                    // 历史对话作为知识库开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Enable historical conversations as the knowledge base",
                            fontSize = 16.sp,
                            color = Color(0xFF333333),
                            modifier = Modifier.weight(1f)
                        )
                        
                        Switch(
                            checked = enableHistoricalConversations,
                            onCheckedChange = { enableHistoricalConversations = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF4A4A89),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFDDDDDD)
                            )
                        )
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFEEEEEE),
                        thickness = 0.5.dp
                    )
                    
                    // 语言选择
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .clickable { /* 打开语言选择 */ },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Language",
                            fontSize = 16.sp,
                            color = Color(0xFF333333)
                        )
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentLanguage,
                                fontSize = 16.sp,
                                color = Color(0xFF999999)
                            )
                            
                            Spacer(modifier = Modifier.width(4.dp))
                            
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = "Select Language",
                                tint = Color(0xFFCCCCCC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFEEEEEE),
                        thickness = 0.5.dp
                    )
                    
                    // 语音选择
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .clickable { /* 打开语音选择 */ },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Voice selection",
                            fontSize = 16.sp,
                            color = Color(0xFF333333)
                        )
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = currentVoice,
                                fontSize = 16.sp,
                                color = Color(0xFF999999)
                            )
                            
                            Spacer(modifier = Modifier.width(4.dp))
                            
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = "Select Voice",
                                tint = Color(0xFFCCCCCC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                
                // 服务协议分区
                Text(
                    text = "Service agreement",
                    fontSize = 14.sp,
                    color = Color(0xFF666666),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 8.dp
                    )
                )
                
                // 服务协议卡片
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF9F9F9)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 0.dp
                    )
                ) {
                    // 用户协议
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .clickable { /* 打开用户协议 */ },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "User agreement",
                            fontSize = 16.sp,
                            color = Color(0xFF333333)
                        )
                        
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_right),
                            contentDescription = "User Agreement",
                            tint = Color(0xFFCCCCCC),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFEEEEEE),
                        thickness = 0.5.dp
                    )
                    
                    // 隐私协议
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .clickable { /* 打开隐私协议 */ },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Privacy agreement",
                            fontSize = 16.sp,
                            color = Color(0xFF333333)
                        )
                        
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_right),
                            contentDescription = "Privacy Policy",
                            tint = Color(0xFFCCCCCC),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    // 关于分区
                    Text(
                        text = "About",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 8.dp
                        )
                    )
                    
                    // 关于卡片
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFF9F9F9)
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 0.dp
                        )
                    ) {
                        // 联系我们
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .clickable { /* 打开联系我们 */ },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Contact us",
                                fontSize = 16.sp,
                                color = Color(0xFF333333)
                            )
                            
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = "Contact Us",
                                tint = Color(0xFFCCCCCC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = Color(0xFFEEEEEE),
                            thickness = 0.5.dp
                        )
                        
                        // 计费
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .clickable { /* 打开计费页面 */ },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Billing",
                                fontSize = 16.sp,
                                color = Color(0xFF333333)
                            )
                            
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = "Billing",
                                tint = Color(0xFFCCCCCC),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = Color(0xFFEEEEEE),
                            thickness = 0.5.dp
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
                    }
                    
                    // 添加更多底部空间
                    Spacer(modifier = Modifier.weight(1f))
                    
                    // 登出按钮 - 简洁的文本式样式
                    Text(
                        text = "Log out",
                        fontSize = 16.sp,
                        color = Color(0xFFFF5252),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // 显示登出确认对话框
                                showLogoutConfirmation = true
                            }
                            .padding(vertical = 20.dp)
                    )
                    
                    // 底部滑动手柄指示器
                    Box(
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .size(width = 32.dp, height = 4.dp)
                            .background(Color(0xFFDDDDDD), RoundedCornerShape(2.dp))
                            .align(Alignment.CenterHorizontally)
                    )
                }
                
                // 登出确认对话框
                if (showLogoutConfirmation) {
                    LogoutConfirmationDialog(
                        onDismiss = { showLogoutConfirmation = false },
                        onConfirm = {
                            // 先调用登出方法，触发加载状态
                            // 对话框等加载完成后自动关闭
                            onLogout()
                            // 不在这里关闭对话框，而是依靠isLoading状态来控制
                        },
                        isLoading = isLoading
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun UserProfileBottomSheetPreview() {
    UserProfileBottomSheet(
        username = "Thomas Jordan",
        isVip = true,
        avatarUrl = "https://randomuser.me/api/portraits/men/32.jpg", // Example avatar URL for preview
        onDismiss = {},
        onLogout = {},
        onEditProfile = {}, // 新增编辑个人资料回调
        isLoading = false
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
fun UserProfileBottomSheetNonVipPreview() {
    UserProfileBottomSheet(
        username = "kenui",
        isVip = false,
        avatarUrl = null, // No avatar for non-VIP preview
        onEditProfile = {}, // 新增编辑个人资料回调
        onDismiss = {},
        onLogout = {},
        isLoading = false
    )
}

/**
 * 登出确认对话框
 */
@Composable
fun LogoutConfirmationDialog(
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
                        shape = RectangleShape,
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
                        shape = RectangleShape,
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color(0xFF3D4A8E),
                            containerColor = Color.Transparent
                        ),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            // 显示加载指示器
                            androidx.compose.material3.CircularProgressIndicator(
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

@Preview(showBackground = true)
@Composable
fun LogoutConfirmationDialogPreview() {
    LogoutConfirmationDialog(
        onDismiss = {},
        onConfirm = {},
        isLoading = false
    )
}
