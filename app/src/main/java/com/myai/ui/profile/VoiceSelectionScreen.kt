package com.myai.ui.profile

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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myai.R
import com.myai.data.model.Role
import com.myai.data.user.IUserManager
import kotlinx.coroutines.launch

/**
 * 角色/声音选择页面
 */
@Composable
fun VoiceSelectionScreen(
    userManager: IUserManager,
    onDismiss: () -> Unit
) {
    // 状态
    var isLoading by remember { mutableStateOf(false) }
    var roles by remember { mutableStateOf<List<Role>>(emptyList()) }
    var isChangingRole by remember { mutableStateOf(false) }
    
    // 当前激活的角色ID
    val activeRoleId by userManager.getActiveRoleIdFlow().collectAsState(initial = "")
    val coroutineScope = rememberCoroutineScope()
    
    // 初始化分页状态
    val pagerState = rememberPagerState(initialPage = 0) { roles.size.coerceAtLeast(1) }
    
    // 加载角色列表
    LaunchedEffect(Unit) {
        isLoading = true
        userManager.getRoles().onSuccess { roleList ->
            roles = roleList
            isLoading = false
            
            // 找到激活的角色并设置当前页面
            val activeIndex = roleList.indexOfFirst { it.id == activeRoleId }.takeIf { it != -1 } ?: 0
            pagerState.animateScrollToPage(activeIndex)
        }.onFailure {
            isLoading = false
        }
    }
    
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
                        text = "Select the sound",
                        fontSize = 16.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            if (isLoading) {
                // 加载中状态
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF5B67CA)
                    )
                }
            } else {
                // 内容区域 - 使用HorizontalPager实现左右滑动切换
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (roles.isNotEmpty()) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 48.dp)
                        ) { page ->
                            // 单个角色页面
                            CharacterPage(
                                role = roles.getOrNull(page),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        // 没有角色数据时显示默认角色
                        CharacterPage(
                            role = null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    // 分页指示器
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(roles.size.coerceAtLeast(1)) { i ->
                            val isSelected = pagerState.currentPage == i
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(if (isSelected) 12.dp else 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) Color(0xFF9747FF)
                                        else Color(0xFFE0E0E0)
                                    )
                            )
                        }
                    }
                }
            }
            
            // 底部按钮
            Button(
                onClick = {
                    if (roles.isNotEmpty() && pagerState.currentPage < roles.size) {
                        val selectedRole = roles[pagerState.currentPage]
                        if (selectedRole.id != activeRoleId) {
                            coroutineScope.launch {
                                isChangingRole = true
                                userManager.enableRole(selectedRole.id).onSuccess {
                                    // 成功切换角色
                                    isChangingRole = false
                                    onDismiss()
                                }.onFailure {
                                    isChangingRole = false
                                }
                            }
                        } else {
                            // 已经是当前角色，直接返回
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF282F6C),
                    contentColor = Color.White
                ),
                enabled = !isLoading && !isChangingRole && roles.isNotEmpty()
            ) {
                if (isChangingRole) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = "OK",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * 单个角色页面
 */
@Composable
private fun CharacterPage(
    role: Role?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(50.dp))
        
        // AI形象
        Box(
            modifier = Modifier
                .size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            // 渐变背景
            Image(
                painter = painterResource(id = R.drawable.ic_ai_logo_bg),
                contentDescription = "AI Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            
            // AI形象
            Image(
                painter = painterResource(id = R.drawable.ic_ai_logo),
                contentDescription = "AI Logo",
                modifier = Modifier.size(120.dp),
                contentScale = ContentScale.Fit
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // 角色名称
        Text(
            text = role?.name ?: "Ella",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // 角色描述
        Text(
            text = role?.description ?: "Calm and firm",
            fontSize = 14.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun VoiceSelectionScreenPreview() {
    VoiceSelectionScreen(
        userManager = PreviewUserManager(),
        onDismiss = {}
    )
}
