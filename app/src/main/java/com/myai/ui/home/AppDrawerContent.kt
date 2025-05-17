package com.myai.ui.home

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.myai.R
import com.myai.data.model.Conversation

/**
 * Drawer content for the app
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerContent(
    // UI 数据
    username: String,
    isVip: Boolean,
    avatarUrl: String?,
    conversations: List<Conversation>,
    isConversationsLoading: Boolean,
    // 是否为首次加载
    isFirstLoading: Boolean = false,
    // 事件处理
    onProfileClick: () -> Unit = {},
    onKnowledgeBaseClick: () -> Unit = {},
    onHardwareSettingsClick: () -> Unit = {},
    onConversationClick: (String) -> Unit = {},
    onNewConversationClick: () -> Unit = {},
    onCloseDrawer: () -> Unit = {}
) {
    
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
                .clickable { onProfileClick() },  // 使用回调处理个人资料点击
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 头像
            Box {
                Log.d("AppDrawerContent", "avatarUrl = $avatarUrl")
                if (avatarUrl != null) {
                    // 构建详细的图片请求
                    val context = LocalContext.current
                    val imageRequest = ImageRequest.Builder(context)
                        .data(avatarUrl)
                        .crossfade(true)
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
                onKnowledgeBaseClick()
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
                onHardwareSettingsClick()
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
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFACA5FC),
                                Color(0xFFD5D6FB)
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
        
        
        if (isConversationsLoading) {
            // 显示加载中状态，区分首次加载和刷新加载
            if (isFirstLoading) {
                // 首次加载，显示全屏加载
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            } else {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 仍然显示会话列表
                        Text(
                            text = "30 days",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF4A4A89)
                        )
                        
                        // 显示当前会话列表
                        if (conversations.isNotEmpty()) {
                            renderConversationList(conversations, onConversationClick, onCloseDrawer)
                        }
                    }
                    // 已有数据的情况下刷新，显示现有数据的同时在顶部显示小型加载指示器
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                
            }
        } else if (conversations.isNotEmpty()) {
            // 有对话历史时，显示对话列表
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "30 days",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF4A4A89)
                )
                
                // 使用可滚动区域包裹对话列表
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f) // 让会话列表填充剩余空间
                ) {
                    // 使用LazyColumn来高效渲染列表，支持滚动
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(conversations) { conversation ->
                            ConversationListItem(
                                conversation = conversation,
                                onClick = { 
                                    onCloseDrawer()
                                    onConversationClick(conversation.id)
                                }
                            )
                            
                            // 添加水平分隔线
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 0.dp),
                                thickness = 0.5.dp,
                                color = Color(0xFFEEEEEE)
                            )
                        }
                    }
                }
            }
        }
        else {
            // 没有对话历史时的显示
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(top = 170.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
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
                    
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 36.dp)
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(44.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFD49FFF),
                                        Color(0xFF5E5FD6)
                                    )
                                )
                            )
                            .clickable {
                                onCloseDrawer()
                                onNewConversationClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Start a new conversation", 
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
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
            username = "User",
            isVip = false,
            avatarUrl = null,
            conversations = emptyList(),
            isConversationsLoading = false,
            onProfileClick = {},
            onKnowledgeBaseClick = {},
            onHardwareSettingsClick = {},
            onConversationClick = {},
            onNewConversationClick = {}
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
            username = "Rust",
            isVip = true,
            avatarUrl = null,
            conversations = listOf(
                Conversation(
                    "1",
                    "Douyin Entrepreneurial Opportunities",
                    System.currentTimeMillis().toString(),
                    System.currentTimeMillis().toString()
                ),
                Conversation(
                    "2",
                    "Recommendations for Designer Order...",
                    System.currentTimeMillis().toString(),
                    System.currentTimeMillis().toString()
                )
            ),
            isConversationsLoading = false,
            onProfileClick = {},
            onKnowledgeBaseClick = {},
            onHardwareSettingsClick = {},
            onConversationClick = {},
            onNewConversationClick = {}
        )
    }
}

/**
 * Preview of drawer with loading state
 */
@Preview(showBackground = true, widthDp = 300)
@Composable
fun LoadingDrawerPreview() {
    Surface {
        AppDrawerContent(
            username = "User",
            isVip = false,
            avatarUrl = null,
            conversations = emptyList(),
            isConversationsLoading = true,
            isFirstLoading = true, // 首次加载状态
            onProfileClick = {},
            onKnowledgeBaseClick = {},
            onHardwareSettingsClick = {},
            onConversationClick = {},
            onNewConversationClick = {}
        )
    }
}

/**
 * Preview of drawer with refresh loading state
 */
@Preview(showBackground = true, widthDp = 300)
@Composable
fun RefreshLoadingDrawerPreview() {
    Surface {
        AppDrawerContent(
            username = "User",
            isVip = false,
            avatarUrl = null,
            conversations = listOf(
                Conversation(
                    "1",
                    "Douyin Entrepreneurial Opportunities",
                    System.currentTimeMillis().toString(),
                    System.currentTimeMillis().toString()
                ),
                Conversation(
                    "2",
                    "Recommendations for Designer Order...",
                    System.currentTimeMillis().toString(),
                    System.currentTimeMillis().toString()
                )
            ),
            isConversationsLoading = true,
            isFirstLoading = false, // 非首次加载，显示刷新状态
            onProfileClick = {},
            onKnowledgeBaseClick = {},
            onHardwareSettingsClick = {},
            onConversationClick = {},
            onNewConversationClick = {}
        )
    }
}

/**
 * 渲染会话列表
 */
@Composable
private fun renderConversationList(
    conversations: List<Conversation>,
    onConversationClick: (String) -> Unit,
    onCloseDrawer: () -> Unit
) {
    
    conversations.forEachIndexed { index, conversation ->
        // 对每个项目创建独立的interaction source来监听按下状态
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        
        // 按下时的颜色和样式
        val textColor = if (isPressed) Color(0xFF3D4A8E) else Color(0xFF333333)
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp) // 外部边距
                .clip(RoundedCornerShape(8.dp)) // 添加圆角
                .background(if (isPressed) Color.White else Color.Transparent) // 按下时显示白色背景
                .clickable(
                    interactionSource = interactionSource,
                    indication = null // 去除默认的波纹效果
                ) {
                    onCloseDrawer()
                    onConversationClick(conversation.id)
                }
                .padding(horizontal = 12.dp, vertical = 12.dp), // 内部内边距
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = conversation.title,
                fontSize = 14.sp,
                color = textColor,
                fontWeight = if (isPressed) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        
        // 添加水平分隔线
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 0.dp),
            thickness = 0.5.dp,
            color = Color(0xFFEEEEEE)
        )
    }
}

/**
 * 会话列表项
 */
@Composable
private fun ConversationListItem(
    conversation: Conversation,
    onClick: () -> Unit
) {
    // 创建独立的interaction source来监听按下状态
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    // 按下时的颜色和样式
    val textColor = if (isPressed) Color(0xFF3D4A8E) else Color(0xFF333333)
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp) // 外部边距
            .clip(RoundedCornerShape(8.dp)) // 添加圆角
            .background(if (isPressed) Color.White else Color.Transparent) // 按下时显示白色背景
            .clickable(
                interactionSource = interactionSource,
                indication = null // 去除默认的波纹效果
            ) {
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 12.dp), // 内部内边距
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = conversation.title,
            fontSize = 14.sp,
            color = textColor,
            fontWeight = if (isPressed) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
