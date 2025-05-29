package com.myai.ui.profile

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.myai.R
import com.myai.data.model.EnableRoleResponse
import com.myai.data.model.LanguageResponse
import com.myai.data.model.LogoutResponse
import com.myai.data.model.Role
import com.myai.data.model.RoleInfo
import com.myai.data.model.User
import com.myai.data.user.IUserManager
import com.myai.ui.components.AvatarImageHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * 设置页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userManager: IUserManager,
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
    var showLogoutConfirmation by remember { mutableStateOf(false) }
    var isLoggingOut by remember { mutableStateOf(false) }
    
    // 开关状态加载状态
    var isKnowledgeBaseLoading by remember { mutableStateOf(false) }
    var isHistoryContextLoading by remember { mutableStateOf(false) }
    
    // 获取用户数据流
    val userDataFlow = userManager.getUserFlow()
    // 将数据流转换为状态
    val userData = userDataFlow.collectAsState(initial = User("", "", "")).value
    
    // 根据用户配置初始化开关状态
    var startKnowledgeBase by remember(userData) { mutableStateOf(userData?.enableKnowledgeBase == true) }
    var enableHistoricalConversations by remember(userData) { mutableStateOf(userData?.enableHistoryContext == true) }
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    // 获取应用版本号
    val packageInfo = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: Exception) {
            null
        }
    }
    val version = remember { "V${packageInfo?.versionName ?: "1.0"}" }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7FA))
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState)
    ) {
        // 标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Settings",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            IconButton(
                modifier = Modifier.size(24.dp),
                onClick = onDismiss,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "close bottom sheet",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // 用户信息卡片
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .clickable(onClick = onEditProfileClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 用户头像
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEEEEEE)),
                contentAlignment = Alignment.Center
            ) {
                // 使用AvatarImageHelper显示头像
                AvatarImageHelper.UserAvatar(
                    avatarSource = userData?.avatar,
                    modifier = Modifier.fillMaxSize(),
                    size = 24.dp,
                    contentScale = ContentScale.Crop
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // 用户名
            Text(
                text = userData?.name.orEmpty(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            
            // 右箭头
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = "Edit Profile",
                tint = Color(0xFF999999)
            )
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
        ) {
            // 知识库开关
            SwitchItem(
                text = "Start the knowledge base",
                checked = startKnowledgeBase,
                isLoading = isKnowledgeBaseLoading,
                onCheckedChange = { newValue ->
                    // 这里暂时不更新本地状态，等待API调用成功后更新
                    
                    // 设置加载状态
                    isKnowledgeBaseLoading = true
                    
                    // 调用API更新设置
                    coroutineScope.launch {
                        try {
                            val result = userManager.toggleKnowledgeBase(newValue)
                            result.onSuccess { updatedUser ->
                                // API调用成功，更新本地状态
                                startKnowledgeBase = updatedUser.enableKnowledgeBase == true
                                Log.d("SettingsScreen", "知识库设置已更新为: ${updatedUser.enableKnowledgeBase}")
                            }.onFailure { error ->
                                // API调用失败，保持原来的开关状态
                                Log.e("SettingsScreen", "知识库设置更新失败", error)
                            }
                        } catch (e: Exception) {
                            Log.e("SettingsScreen", "切换知识库设置时发生异常", e)
                        } finally {
                            // 结束加载状态
                            isKnowledgeBaseLoading = false
                        }
                    }
                }
            )
            
            // 历史对话作为知识库
            SwitchItem(
                text = "Enable historical conversations as the knowledge base",
                checked = enableHistoricalConversations,
                isLoading = isHistoryContextLoading,
                onCheckedChange = { newValue ->
                    // 这里暂时不更新本地状态，等待API调用成功后更新
                    
                    // 设置加载状态
                    isHistoryContextLoading = true
                    
                    // 调用API更新设置
                    coroutineScope.launch {
                        try {
                            val result = userManager.toggleHistoryContext(newValue)
                            result.onSuccess { updatedUser ->
                                // API调用成功，更新本地状态
                                enableHistoricalConversations = updatedUser.enableHistoryContext == true
                                Log.d("SettingsScreen", "历史对话作为知识库设置已更新为: ${updatedUser.enableHistoryContext}")
                            }.onFailure { error ->
                                // API调用失败，保持原来的开关状态
                                Log.e("SettingsScreen", "历史对话作为知识库设置更新失败", error)
                            }
                        } catch (e: Exception) {
                            Log.e("SettingsScreen", "切换历史对话作为知识库设置时发生异常", e)
                        } finally {
                            // 结束加载状态
                            isHistoryContextLoading = false
                        }
                    }
                }
            )
            
            // 语言选择
            val currentLanguage by userManager.getLanguageFlow().collectAsState(initial = "en")
            NavigationItem(
                text = "Language",
                value = if (currentLanguage == "zh") "中文" else "English", 
                onClick = onLanguageClick
            )
            
            // 语音选择
            NavigationItem(
                text = "Voice selection",
                value = userManager.getActiveRoleName(),
                onClick = onVoiceSelectionClick,
                showBottomDivider = false
            )
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // 服务协议分组
        SectionTitle(text = "Service agreement")
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
        ) {
            // 用户协议
            NavigationItem(
                text = "User agreement",
                onClick = onUserAgreementClick
            )
            
            // 隐私协议
            NavigationItem(
                text = "Privacy agreement",
                onClick = onPrivacyAgreementClick,
                showBottomDivider = false
            )
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // 关于部分分组
        SectionTitle(text = "About")
        
        Spacer(modifier = Modifier.height(10.dp))
        
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
        ) {
            // 联系我们
            NavigationItem(
                text = "Contact us",
                onClick = onContactUsClick
            )
            
            // 计费 - 只对VIP用户显示
            if (userData?.isVip == true) {
                NavigationItem(
                    text = "Billing",
                    onClick = onBillingClick
                )
            }
            
            // 版本更新
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Version",
                    fontSize = 13.sp,
                    color = Color(0xFF333333)
                )
                
                Text(
                    text = version,
                    fontSize = 13.sp,
                    color = Color(0xFF666666)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 退出登录按钮
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clickable { showLogoutConfirmation = true }
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log out",
                color = Color(0xFFFF4D72),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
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
                                    Log.e("SettingsScreen", "Logout failed", error)
                                }
                        } finally {
                            isLoggingOut = false
                        }
                    }
                },
                isLoading = isLoggingOut
            )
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
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF3D4A8E),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Logging out will not result in the loss of any data. You can still log in to your account.",
                        fontSize = 13.sp,
                        color = Color.Black,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
                
                // 水平分隔线
                HorizontalDivider(color = Color(0xFFDDDDDD), thickness = 0.5.dp)
                
                // 按钮行
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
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
                    VerticalDivider(color = Color(0xFFDDDDDD), thickness = 0.5.dp)
                    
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
        fontSize = 12.sp,
        color = Color(0xFF666666),
    )
}

/**
 * 开关项
 */
@Composable
private fun SwitchItem(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isLoading: Boolean = false
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = Color(0xFF333333),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 48.dp)
            )
            
            if (isLoading) {
                // 显示加载状态
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .size(20.dp),
                    color = Color(0xFF3D4A8E),
                    strokeWidth = 2.dp
                )
            } else {
                // 显示开关
                Switch(
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .width(32.dp)
                        .height(20.dp),
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF3D4A8E),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFDDDDDD)
                    )
                )
            }
        }
        
        // 添加分隔线
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .padding(horizontal = 16.dp)
                .background(Color(0xFFDDDDDD))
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
    onClick: () -> Unit,
    showBottomDivider: Boolean = true
) {
    Column {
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
                fontSize = 13.sp,
                color = Color(0xFF333333)
            )
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value != null) {
                    Text(
                        text = value,
                        fontSize = 13.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = Color(0xFF999999)
                )
            }
        }
        
        // 只有在需要时才显示分隔线
        if (showBottomDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .padding(horizontal = 16.dp)
                    .background(Color(0xFFDDDDDD))
            )
        }
    }
}


/**
 * 用于预览目的的UserManager实现
 */
class PreviewUserManager : IUserManager {
    private val previewUser = User(
        id = "",
        email = "user@example.com",
        name = "Preview User",
        nickname = "Preview",
        isVip = false,
        avatar = "",
        enableHistoryContext = true,
        enableKnowledgeBase = false
    )
    
    override suspend fun persistUserData(user: User?) {}
    
    override suspend fun saveToken(token: String) {}
    
    override fun getTokenFlow(): Flow<String?> = flowOf("preview-token")
    
    override fun getUserFlow(): Flow<User?> = flowOf(previewUser)
    
    override suspend fun saveAuthData(token: String, user: User?) {}
    
    override suspend fun fetchUserProfile(): Result<User> = Result.success(previewUser)
    
    override suspend fun updateNickname(nickname: String): Result<User> = Result.success(previewUser)
    
    override suspend fun updateAvatar(avatarBase64: String): Result<User> = Result.success(previewUser)
    
    override suspend fun logout(): Result<LogoutResponse> = Result.success(
        LogoutResponse(success = true, message = "Logged out", userId = "")
    )
    
    override suspend fun clearLocalUserData() {}
    
    override suspend fun deleteAccount(): Result<Unit> = Result.success(Unit)
    
    override suspend fun toggleHistoryContext(enable: Boolean): Result<User> = 
        Result.success(previewUser.copy(enableHistoryContext = enable))
    
    override suspend fun toggleKnowledgeBase(enable: Boolean): Result<User> = 
        Result.success(previewUser.copy(enableKnowledgeBase = enable))
    
    // 语言相关方法
    override suspend fun getCurrentLanguage(): Result<LanguageResponse> = Result.success(
        LanguageResponse(
            success = true,
            language = "en",
            languageName = "English",
            message = "Language is set to English"
        )
    )
    
    override fun getLanguageFlow(): Flow<String> = flowOf("en")
    
    override suspend fun updateLanguage(language: String): Result<LanguageResponse> = Result.success(
        LanguageResponse(
            success = true,
            language = language,
            languageName = if (language == "zh") "中文" else "English",
            message = if (language == "zh") "语言已切换为中文" else "Language changed to English"
        )
    )
    
    // 角色相关方法
    override suspend fun getRoles(): Result<List<Role>> = Result.success(
        listOf(
            Role(
                id = "role1",
                name = "mock role",
                description = "Calm and firm",
                voice = "alloy",
                promptId = "prompt1",
                isActive = true,
                isEnabled = true,
                createdAt = "2023-01-01T00:00:00.000Z",
                updatedAt = "2023-01-01T00:00:00.000Z",
                prompt = com.myai.data.model.Prompt(
                    id = "prompt1",
                    name = "mock role prompt",
                    content = "You are mock role..."
                )
            ),
            Role(
                id = "role2",
                name = "Nova",
                description = "Energetic and cheerful",
                voice = "nova",
                promptId = "prompt2",
                isActive = true,
                isEnabled = false,
                createdAt = "2023-01-01T00:00:00.000Z",
                updatedAt = "2023-01-01T00:00:00.000Z",
                prompt = com.myai.data.model.Prompt(
                    id = "prompt2",
                    name = "Nova prompt",
                    content = "You are Nova..."
                )
            ),
            Role(
                id = "role3",
                name = "Max",
                description = "Analytical and precise",
                voice = "onyx",
                promptId = "prompt3",
                isActive = true,
                isEnabled = false,
                createdAt = "2023-01-01T00:00:00.000Z",
                updatedAt = "2023-01-01T00:00:00.000Z",
                prompt = com.myai.data.model.Prompt(
                    id = "prompt3",
                    name = "Max prompt",
                    content = "You are Max..."
                )
            ),
            Role(
                id = "role4",
                name = "Echo",
                description = "Kind and helpful",
                voice = "shimmer",
                promptId = "prompt4",
                isActive = true,
                isEnabled = false,
                createdAt = "2023-01-01T00:00:00.000Z",
                updatedAt = "2023-01-01T00:00:00.000Z",
                prompt = com.myai.data.model.Prompt(
                    id = "prompt4",
                    name = "Echo prompt",
                    content = "You are Echo..."
                )
            )
        )
    )
    
    override fun getActiveRoleIdFlow(): Flow<String> = flowOf("role1")
    
    override fun getActiveRoleNameFlow(): Flow<String> = flowOf("Est")
    override fun getActiveRoleName(): String? =null
    
    override suspend fun enableRole(roleId: String): Result<EnableRoleResponse> = Result.success(
        EnableRoleResponse(
            success = true,
            message = "Role changed successfully",
            role = RoleInfo(
                id = roleId,
                name = when (roleId) {
                    "role1" -> "Est"
                    "role2" -> "Nova"
                    "role3" -> "Max"
                    "role4" -> "Echo"
                    else -> "Unknown"
                }
            )
        )
    )
}

/**
 * SettingBottomSheet的预览函数
 */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun SettingScreenPreview() {
    SettingsScreen(
        userManager = PreviewUserManager(),
        onDismiss = {},
        onEditProfileClick = { },
        onLogoutClick = { },
        onLanguageClick = { },
        onVoiceSelectionClick = { },
        onUserAgreementClick = { },
        onPrivacyAgreementClick = { },
        onContactUsClick = { },
        onBillingClick = { },
    )
}