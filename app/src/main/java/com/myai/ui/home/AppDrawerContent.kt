package com.myai.ui.home

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.myai.R
import com.myai.data.api.NetworkClient
import com.myai.data.datastore.TokenDataStore
import com.myai.data.datastore.UserPreferences
import com.myai.navigation.KnowledgeBaseDestination
import com.myai.navigation.LoginScreenDestination
import com.myai.navigation.MainScreenDestination
import com.myai.ui.user.UserProfileViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * Drawer content for the app
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerContent(
    hasConversationHistory: Boolean = false,
    onCloseDrawer: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val navigator = LocalNavigator.currentOrThrow
    
    // 使用 Koin 获取 UserProfileViewModel 实例
    val userProfileViewModel: UserProfileViewModel = koinViewModel()
    
    // 获取用户信息状态
    val isLoading by userProfileViewModel.isLoading.collectAsState()
    val error by userProfileViewModel.error.collectAsState()
    
    // 用户数据
    val username by UserPreferences.getUsernameFlow(context).collectAsState(initial = "User")
    val isVip by UserPreferences.getVipStatusFlow(context).collectAsState(initial = false)
    val avatarUrl by UserPreferences.getAvatarUrlFlow(context).collectAsState(initial = null)
    
    // 在组件首次构建时获取最新用户信息
    LaunchedEffect(Unit) {
        userProfileViewModel.fetchUserProfile(context)
    }
    
    // 观察登出状态
    val logoutSuccess by userProfileViewModel.logoutSuccess.collectAsState()
    // 底部表单状态
    var showProfileSheet by remember { mutableStateOf(false) }
    
    // 处理登出成功后的操作
    LaunchedEffect(logoutSuccess) {
        if (logoutSuccess) {
            // 清除网络客户端令牌
            NetworkClient.setToken(null)
            
            // 关闭底部表单和抽屉
            showProfileSheet = false
            onCloseDrawer()
            
            // 导航回登录页面
            navigator.replaceAll(LoginScreenDestination())
        }
    }
    
    // 显示底部表单
    if (showProfileSheet) {
        UserProfileBottomSheet(
            username = username,
            isVip = isVip,
            isLoading = isLoading,
            onDismiss = { 
                // 如果正在加载中，不允许关闭底部表单
                if (!isLoading) {
                    showProfileSheet = false 
                }
            },
            onLogout = {
                // 底部表单点击登出时，只需调用ViewModel的logout方法
                // 其它操作在LaunchedEffect中统一处理
                coroutineScope.launch {
                    userProfileViewModel.logout(context)
                }
            }
        )
    }
    
    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = Color(0xFFF9F9FD),
        drawerContentColor = Color(0xFF333333)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        
        // 用户个人资料头部
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .clickable { showProfileSheet = true },  // 点击打开底部表单
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 头像
            Box {
                Log.d("AppDrawerContent", "avatarUrl = $avatarUrl")
                if (avatarUrl != null) {
                    // 打印头像详细URL
                    Log.d("AppDrawerContent", "Attempting to load avatar from: $avatarUrl")
                    
                    // 构建详细的图片请求
                    val imageRequest = ImageRequest.Builder(context)
                        .data(avatarUrl)
                        // 使用crossfade代替placeholder
                        .crossfade(true)
                        .listener(
                            onStart = {
                                Log.d("AppDrawerContent", "Starting to load avatar")
                            },
                            onSuccess = { _, _ ->
                                Log.d("AppDrawerContent", "Avatar loaded successfully")
                            },
                            onError = { _, throwable ->
                                Log.e("AppDrawerContent", "Avatar load error: ${throwable.throwable.localizedMessage}")
                                Log.e("AppDrawerContent", "Stack trace: ${throwable.throwable.stackTraceToString()}")
                            }
                        )
                        .build()
                    
                    // 加载网络头像
                    SubcomposeAsyncImage(
                        model = imageRequest,
                        contentDescription = "User Avatar",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .align(Alignment.Center),
                        loading = {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                        },
                        error = {
                            Log.e("AppDrawerContent", "SubcomposeAsyncImage error callback triggered")
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF8F93EA)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = username.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                } else {
                    // 显示默认头像
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8F93EA)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = username.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Log.d("AppDrawerContent", "Using default avatar for username: $username")
                }
                
                // VIP皇冠标志
                if (isVip) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_crown),
                        contentDescription = "VIP",
                        tint = Color.Unspecified,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // 用户名
            Text(
                text = username,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            // 知识库
            IconButton(onClick = {
                onCloseDrawer()
                navigator.push(KnowledgeBaseDestination())
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_knowledge_base),
                    contentDescription = "Knowledge Base",
                    tint = Color.Unspecified
                )
            }
            
            // 硬件管理页面
            IconButton(onClick = {
                onCloseDrawer()
                navigator.push(MainScreenDestination())
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hardware_settings),
                    contentDescription = "Hardware Settings",
                    tint = Color.Unspecified
                )
            }
        }
        
        HorizontalDivider(color = Color(0x33000000))
        
        // 会员状态部分
        if (!isVip) {
            // 非VIP用户显示购买提示
            Box(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFACA5FC), // Top color
                                Color(0xFFD5D6FB)  // Bottom color
                            )
                        )
                    )
                    .clickable {
                        // TODO: 跳转到购买页面
                    }
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 皇冠图标
                    Icon(
                        painter = painterResource(id = R.drawable.ic_crown),
                        contentDescription = "VIP Crown",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(32.dp)
                    )
                    
                    // 提示文本
                    Text(
                        text = "Get access to higher-quality services upon purchase.",
                        fontSize = 10.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    
                    // 购买按钮
                    Button(
                        onClick = { /* TODO: 跳转购买页面 */ },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE0DEFB),
                            contentColor = Color(0xFF8142F5)
                        ),
                        border = BorderStroke(1.dp, Color.White),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = "Buy",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        
        
        if (hasConversationHistory) {
            // 对话历史列表
            Column(modifier = Modifier.fillMaxWidth()) {
                // 历史对话项目
                ListItem(
                    headlineContent = {
                        Text(
                            text = "Douyin Entrepreneurial Opportunities",
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_conversation),
                            contentDescription = null,
                            tint = Color(0xFF8F93EA)
                        )
                    },
                    modifier = Modifier.clickable {
                        // 关闭抽屉，打开对话
                        onCloseDrawer()
                        // TODO: 打开对应对话
                    }
                )
                
                ListItem(
                    headlineContent = {
                        Text(
                            text = "Recommendations for Designer Order...",
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_conversation),
                            contentDescription = null,
                            tint = Color(0xFF8F93EA)
                        )
                    },
                    modifier = Modifier.clickable {
                        // 关闭抽屉，打开对话
                        onCloseDrawer()
                        // TODO: 打开对应对话
                    }
                )
            }
        } else {
            // 没有对话历史时的显示
            Box(
                modifier = Modifier
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(top = 120.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 导航标题
                    Text(
                        text = "Conversation History",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF4A4A89)
                    )
                    
                    Text(
                        text = "No conversation",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    
                    Spacer(modifier = Modifier.height(30.dp))
                    
                    Text(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        text = "Your conversation with ELLA will be displayed here",
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp,
                        color = Color(0xFF666666)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = {
                            // 关闭抽屉，开始新对话
                            onCloseDrawer()
                            // TODO: 开始新对话的逻辑
                        },
                        modifier = Modifier
                            .padding(horizontal = 36.dp)
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFCAB5FF)
                        )
                    ) {
                        Text("Start a new conversation")
                    }
                }
            }
        }
    }
}

/**
 * Preview of drawer with no conversation history
 */
@Preview(showBackground = true, widthDp = 300)
@Composable
fun EmptyDrawerPreview() {
    Surface {
        AppDrawerContent(
            hasConversationHistory = false
        )
    }
}

/**
 * Preview of drawer with conversation history
 */
@Preview(showBackground = true, widthDp = 300)
@Composable
fun DrawerWithHistoryPreview() {
    Surface {
        AppDrawerContent(
            hasConversationHistory = true
        )
    }
}
