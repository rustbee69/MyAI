package com.myai.ui.knowledge

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myai.R
import com.myai.ui.knowledge.components.AddMenuPopup
import com.myai.ui.knowledge.components.DeleteConfirmationDialog
import com.myai.ui.knowledge.components.EmptyKnowledgeContent
import com.myai.ui.knowledge.components.KnowledgeItemCard
import com.myai.ui.knowledge.model.KnowledgeItem
import com.myai.ui.knowledge.model.KnowledgeType

/**
 * 知识库主页面
 */
@Composable
fun KnowledgeBaseScreen(
    viewModel: KnowledgeBaseViewModel,
    onBackClick: () -> Unit = {},
    onNavigateToAddText: () -> Unit = {},
    onNavigateToAddLink: () -> Unit = {},
    onNavigateToAddFile: () -> Unit = {},
    onNavigateToAddImage: () -> Unit = {},
    onError: (String) -> Unit = {}
) {
    // 状态
    var selectedTabIndex by remember { mutableStateOf(0) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    // isDeleting标志现在直接从ViewModel的Success状态中获取
    
    // 从ViewModel获取UI状态
    val uiState by viewModel.uiState.collectAsState()
    
    // 从ViewModel获取文档列表
    val allDocuments by viewModel.documents.collectAsState()
    
    // 选中的项目
    val selectedItems = remember { mutableStateListOf<KnowledgeItem>() }
    
    // 选项卡标题
    val tabs = listOf("All", "Text", "Link", "File", "Image")
    
    // 初始加载文档
    LaunchedEffect(Unit) {
        viewModel.loadDocuments(isInitialLoad = true)
    }
    
    // 处理返回手势
    BackHandler {
        // 检查当前状态
        val currentState = viewModel.uiState.value
        
        when {
            // 如果在多选模式中，则退出多选模式
            isMultiSelectMode -> {
                isMultiSelectMode = false
                selectedItems.clear()
                Log.d("KnowledgeBaseScreen", "Back pressed: exiting multi-select mode")
            }
            // 如果在加载状态中，则取消操作
            currentState is KnowledgeBaseUiState.Success && currentState.isLoading -> {
                // 让ViewModel取消删除状态
                viewModel.cancelDeletion()
                Log.d("KnowledgeBaseScreen", "Back pressed: canceling deletion operation")
            }
            // 其他情况，正常返回
            else -> {
                onBackClick()
                Log.d("KnowledgeBaseScreen", "Back pressed: navigating back")
            }
        }
    }
    
    // 根据选项卡过滤项目
    val filteredItems = when (selectedTabIndex) {
        0 -> allDocuments
        1 -> allDocuments.filter { it.type == KnowledgeType.TEXT }
        2 -> allDocuments.filter { it.type == KnowledgeType.LINK }
        3 -> allDocuments.filter { it.type == KnowledgeType.FILE }
        4 -> allDocuments.filter { it.type == KnowledgeType.IMAGE }
        else -> allDocuments
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEEF5FD), // 顶部颜色
                        Color(0xFFD9E5F3)  // 底部颜色
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部应用栏
            // 标题栏
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp)
            ) {
                // 返回按钮
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(20.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = "Back",
                        tint = Color(0xFF3D4A8E)
                    )
                }
                
                // 标题
                Text(
                    text = "Knowledge base",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333),
                    modifier = Modifier.align(Alignment.Center)
                )
                
                // 多选按钮 - 在多选模式下隐藏且只有文档存在时才显示
                if (!isMultiSelectMode && filteredItems.isNotEmpty()) {
                    IconButton(
                        onClick = { isMultiSelectMode = true },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(20.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_select),
                            contentDescription = "Select",
                            tint = Color(0xFF3D4A8E),
                        )
                    }
                }
            }
            
            // 自定义紧凑式标签栏
            Box(modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)) {
                // 标签行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    // 标签按钮
                    tabs.forEachIndexed { index, title ->
                        // 自定义按钮
                        Column(
                            modifier = Modifier
                                .clickable { selectedTabIndex = index }
                                .padding(end = 20.dp, top = 8.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 文本
                            Text(
                                text = title,
                                fontSize = 16.sp,
                                fontWeight = if (selectedTabIndex == index) FontWeight.Medium else FontWeight.Normal,
                                color = if (selectedTabIndex == index) Color(0xFF3D4A8E) else Color(
                                    0xFF666666
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            
                            // 选中指示器
                            if (selectedTabIndex == index) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(2.dp)
                                        .background(Color(0xFF3D4A8E))
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
                
                // 底部分割线
                HorizontalDivider(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    thickness = 1.dp,
                    color = Color(0xFFEEEEEE)
                )
            }
            
            // 内容区域 - 主要列表
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp)// 让内容区域填充中间空间
            ) {
                when (uiState) {
                    KnowledgeBaseUiState.InitialLoading -> {
                        // 初始加载状态 - 全屏加载
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            //CircularProgressIndicator()
                            CircularProgressIndicator(
                                modifier = Modifier.size(48.dp),
                                color = Color(0xFF3D4A8E)
                            )
                        }
                    }
                    
                    KnowledgeBaseUiState.Empty -> {
                        // 空状态
                        EmptyKnowledgeContent()
                    }
                    
                    is KnowledgeBaseUiState.Success -> {
                        if (filteredItems.isEmpty()) {
                            // 空状态
                            EmptyKnowledgeContent()
                        } else {
                            // 使用提取的函数显示列表
                            KnowledgeItemsList(
                                filteredItems = filteredItems,
                                selectedItems = selectedItems,
                                isMultiSelectMode = isMultiSelectMode,
                                onItemSelected = { item ->
                                    if (isMultiSelectMode) {
                                        if (item in selectedItems) {
                                            selectedItems.remove(item)
                                        } else {
                                            selectedItems.add(item)
                                        }
                                    } else {
                                        // 单击项目的操作，例如查看详情
                                    }
                                }
                            )
                        }
                        
                    }
                    
                    is KnowledgeBaseUiState.Error -> {
                        // 显示错误信息作为Toast，并展示空状态
                        LaunchedEffect(uiState) {
                            onError((uiState as KnowledgeBaseUiState.Error).message)
                        }
                        // 错误时展示空页面
                        EmptyKnowledgeContent()
                    }
                }
            }
            
            // 底部按钮区域
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                if (isMultiSelectMode) {
                    // 多选模式下显示取消和删除按钮
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .background(Color(0xFFF0F5FA))
                            .padding(top = 20.dp, bottom = 32.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 取消按钮
                        Button(
                            onClick = {
                                isMultiSelectMode = false
                                selectedItems.clear()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color(0xFF3D4A8E)
                            ),
                            modifier = Modifier
                                .weight(1f)
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(16.dp))
                        
                        // 注意：在加载状态下不禁用按钮，只是在非加载状态下检查是否有内容可删除
                        Box(modifier = Modifier.weight(1f)) {
                            // 显示正常按钮
                            Button(
                                onClick = { showDeleteConfirmDialog = true },
                                enabled = selectedItems.isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color(0xFFFF4D72),
                                    disabledContainerColor = Color.Transparent,
                                    disabledContentColor = Color(0xFFCCCCCC)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (selectedItems.isNotEmpty()) "Delete (${selectedItems.size})" else "Delete",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    // 显示添加按钮 - 渐变色椭圆形按钮
                    Box(modifier = Modifier.align(Alignment.Center)) {
                        Button(
                            onClick = { showAddMenu = true },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .padding(bottom = 32.dp)
                                .width(220.dp)
                                .height(50.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFD49FFF),  // 左侧颜色
                                            Color(0xFFC3C8FF)   // 右侧颜色
                                        )
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                        ) {
                            Text(
                                text = "+",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        
                        // 弹出菜单 - 只有在showAddMenu为true时才显示
                        // 在按钮上方展示
                        if (showAddMenu) {
                            AddMenuPopup(
                                onDismiss = { showAddMenu = false },
                                onAddText = {
                                    showAddMenu = false
                                    onNavigateToAddText()
                                },
                                onAddLink = {
                                    showAddMenu = false
                                    onNavigateToAddLink()
                                },
                                onAddFile = {
                                    showAddMenu = false
                                    onNavigateToAddFile()
                                },
                                onAddImage = {
                                    showAddMenu = false
                                    onNavigateToAddImage()
                                }
                            )
                        }
                    }
                }
            }
        }
        
        // 如果正在加载，显示半透明的中央加载指示器
        if ((uiState as? KnowledgeBaseUiState.Success)?.isLoading ==true) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x80000000)) // 半透明黑色遮罩
                    .clickable(enabled = false) { /* 阻止点击穿透到底层 */ },
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = Color(0xFF3D4A8E)
                )
            }
        }
    }
    
    // 删除确认对话框
    if (showDeleteConfirmDialog) {
        // 在确认删除前保存当前文档列表和选中项数据
        val documentIdsToDelete = selectedItems.map { it.id }
        
        DeleteConfirmationDialog(
            onDismiss = { showDeleteConfirmDialog = false },
            onConfirm = {
                // 关闭确认对话框
                showDeleteConfirmDialog = false
                
                // 执行删除操作 - ViewModel会更新isDeleting状态
                Log.d("KnowledgeBaseScreen", "Delete confirmed, executing deleteDocuments")
                viewModel.deleteDocuments(documentIdsToDelete)
                
                // 清除选中项并退出多选模式
                selectedItems.clear()
                isMultiSelectMode = false
            }
        )
    }
}


@Preview(showBackground = true)
@Composable
fun KnowledgeBaseScreenPreview() {
    KnowledgeBaseScreen(
        viewModel = viewModel(),
        onError = {}
    )
}

/**
 * 知识项目列表
 */
@Composable
private fun KnowledgeItemsList(
    filteredItems: List<KnowledgeItem>,
    selectedItems: List<KnowledgeItem>,
    isMultiSelectMode: Boolean,
    onItemSelected: (KnowledgeItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp),
    ) {
        items(filteredItems) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 多选模式下的选择指示器 - 外部布局
                if (isMultiSelectMode) {
                    val isSelected = item in selectedItems
                    Box(
                        modifier = Modifier
                            .padding(start = 16.dp, end = 8.dp)
                            .clickable {
                                // 点击RadioButton切换选中状态
                                onItemSelected(item)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isSelected) R.drawable.ic_radio_selected
                                else R.drawable.ic_radio_unselected
                            ),
                            contentDescription = if (isSelected) "Selected" else "Unselected",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                // 卡片内容
                Box(
                    modifier = Modifier
                        .weight(1f) // 满宽剩余空间
                        .clickable { onItemSelected(item) }
                ) {
                    KnowledgeItemCard(
                        item = item,
                        isSelected = item in selectedItems,
                        onClick = {} // 点击处理已经移到外部容器
                    )
                }
            }
        }
    }
}
