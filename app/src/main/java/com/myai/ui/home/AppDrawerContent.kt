package com.myai.ui.home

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
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.myai.R
import com.myai.data.datastore.UserPreferences
import kotlinx.coroutines.launch
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.data.datastore.TokenDataStore
import com.myai.data.api.NetworkClient
import com.myai.navigation.LoginScreenDestination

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
    
    // 用户数据
    val username by UserPreferences.getUsernameFlow(context).collectAsState(initial = "User")
    val isVip by UserPreferences.getVipStatusFlow(context).collectAsState(initial = false)
    val avatarUrl by UserPreferences.getAvatarUrlFlow(context).collectAsState(initial = null)
    
    // 底部表单状态
    var showProfileSheet by remember { mutableStateOf(false) }
    val bottomSheetState = rememberModalBottomSheetState()
    
    // 显示底部表单
    if (showProfileSheet) {
        UserProfileBottomSheet(
            username = username,
            isVip = isVip,
            onDismiss = { showProfileSheet = false },
            onLogout = {
                // 真正的登出逻辑：清除所有用户数据并返回登录页面
                coroutineScope.launch {
                    // 清除用户偏好数据
                    UserPreferences.clearUserData(context)
                    // 清除令牌
                    TokenDataStore.clearToken(context)
                    // 清除网络客户端令牌
                    NetworkClient.setToken(null)
                    
                    // 关闭底部表单和抽屉
                    showProfileSheet = false
                    onCloseDrawer()
                    
                    // 导航回登录页面
                    navigator.replaceAll(LoginScreenDestination())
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
                if (avatarUrl != null) {
                    // 加载网络头像
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(avatarUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "User Avatar",
                        modifier = Modifier.size(40.dp).clip(CircleShape).align(Alignment.Center),
                        error = {
                            Box(modifier = Modifier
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
                }
                
                // VIP皇冠标志
                if (isVip) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_crown),
                        contentDescription = "VIP",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(16.dp).align(Alignment.BottomEnd)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // 用户名
            Text(
                text = username,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            // 右上角按钮：知识库和硬件设置
            IconButton(onClick = {
                // 点击进入知识库页面
                // TODO: 实现知识库页面跳转
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_knowledge_base),
                    contentDescription = "Knowledge Base",
                    tint = Color(0xFF4A4A89)
                )
            }
            
            IconButton(onClick = {
                // 点击进入硬件管理页面
                // TODO: 实现硬件管理页面跳转
            }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hardware_settings),
                    contentDescription = "Hardware Settings",
                    tint = Color(0xFF4A4A89)
                )
            }
        }
        
        // 会员状态部分
        if (isVip) {
            // VIP用户显示剩余天数
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFCAB5FF),
                                Color(0xFF4A4A89)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_crown),
                        contentDescription = "VIP",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(16.dp)
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Text(
                        text = "30 days remaining",
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }
        } else {
            // 普通用户显示购买提示
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF2F2F7))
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
                    Text(
                        text = "Get access to higher-quality services upon purchase",
                        fontSize = 12.sp,
                        color = Color(0xFF333333),
                        modifier = Modifier.weight(1f)
                    )
                    
                    Button(
                        onClick = { /* TODO: 跳转购买页面 */ },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF8F93EA)
                        )
                    ) {
                        Text(
                            text = "Buy",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
        
        HorizontalDivider(color = Color(0xFFEAEAEA))
        
        // 导航标题
        Text(
            text = "Conversation History",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF4A4A89)
        )
        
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
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No conversation",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF333333)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Your conversation with ELLA will be displayed here",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = Color(0xFF666666)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = {
                            // 关闭抽屉，开始新对话
                            onCloseDrawer()
                            // TODO: 开始新对话的逻辑
                        },
                        modifier = Modifier.fillMaxWidth(0.8f),
                        shape = RoundedCornerShape(24.dp),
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
