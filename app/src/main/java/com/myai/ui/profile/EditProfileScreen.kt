package com.myai.ui.profile

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import com.myai.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import kotlinx.coroutines.launch

/**
 * 编辑个人资料的内容组件
 * 可以被嵌入到BottomSheet或其他容器中
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileContent(
    viewModel: EditProfileViewModel,
    onDismiss: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    
    // 使用简单的键盘状态当做参考值
    var isKeyboardVisible by remember { mutableStateOf(false) }
    
    // 注册一个键盘行为监听器
    val onFocusChanged: (Boolean) -> Unit = { focused ->
        if (focused) {
            isKeyboardVisible = true
        }
    }
    
    // 处理图片选择
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                } else {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                }
                viewModel.onAvatarChange(bitmap)
                // 显示成功提示
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("头像已选择，点击保存应用更改")
                }
            } catch (e: Exception) {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("图片加载失败: ${e.message}")
                }
            }
        }
    }
    
    // 处理成功和错误消息
    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetState()
        }
        
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetState()
        }
    }
    
    // 处理资料更新完成的导航
    LaunchedEffect(uiState.isProfileUpdated) {
        if (uiState.isProfileUpdated) {
            onDismiss()
        }
    }
    
    // 处理账号删除完成的导航 - 返回登录页面
    LaunchedEffect(uiState.isAccountDeleted) {
        if (uiState.isAccountDeleted) {
            // 返回登录页面
            onDismiss()
        }
    }
    
    // 删除账号确认对话框
    if (uiState.showDeleteConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.hideDeleteAccountConfirmation() },
            title = { Text("确认删除账号?") },
            text = {
                Text(
                    "删除后，您将无法再访问所有MYAI服务。如果您的开放平台账户中还有余额，取消将被视为放弃该余额。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteAccount() }
                ) {
                    Text("删除", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.hideDeleteAccountConfirmation() }
                ) {
                    Text("取消")
                }
            }
        )
    }
    
    // 删除中的加载器
    if (uiState.isDeleting) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { },
            title = { Text("正在删除账号...") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                }
            },
            confirmButton = { },
            dismissButton = { }
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                actions = {
                    TextButton(
                        onClick = {
                            // 隐藏键盘
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            // 保存资料
                            viewModel.saveProfile()
                        },
                        enabled = !uiState.isLoading && (uiState.hasNicknameChanged || uiState.hasAvatarChanged)
                    ) {
                        Text(
                            text = "SAVE",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (!uiState.isLoading && (uiState.hasNicknameChanged || uiState.hasAvatarChanged))
                                    MaterialTheme.colorScheme.primary
                                else
                                    Color.Gray
                            )
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        content = { paddingValues ->
                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFF7F7FA))
                                .padding(paddingValues)
                                .padding(16.dp)
                                .padding(bottom = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 头像选择
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // 头像
                                Box(
                                    modifier = Modifier
                                        .size(120.dp)
                                        .clip(CircleShape)
                                        .background(Color.LightGray)
                                        .clickable { imagePickerLauncher.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // 根据是否有新选择的头像或者已有头像来显示
                                    when {
                                        uiState.avatarBase64 != null -> {
                                            // 如果有新选择的头像，使用它
                                            Image(
                                                painter = rememberAsyncImagePainter(
                                                    model = ImageRequest.Builder(context)
                                                        .data(uiState.avatarBase64)
                                                        .crossfade(true)
                                                        .build()
                                                ),
                                                contentDescription = "Selected Avatar",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        
                                        uiState.user?.avatar != null -> {
                                            // 如果有现有的头像，显示它
                                            Image(
                                                painter = rememberAsyncImagePainter(
                                                    model = ImageRequest.Builder(context)
                                                        .data(uiState.user?.avatar)
                                                        .crossfade(true)
                                                        .build()
                                                ),
                                                contentDescription = "Current Avatar",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        
                                        else -> {
                                            // 默认头像
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Avatar",
                                                modifier = Modifier
                                                    .size(32.dp),
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                                
                                // 编辑图标
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .border(1.dp, Color.White, CircleShape)
                                        .clickable { imagePickerLauncher.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            
                            // 昵称输入
                            Text(
                                text = "Edit the nickname",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .padding(bottom = 8.dp)
                            )
                            
                            OutlinedTextField(
                                value = uiState.nickname,
                                onValueChange = { viewModel.onNicknameChange(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { onFocusChanged(it.isFocused) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        isKeyboardVisible = false
                                    }
                                )
                            )
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            // 账户信息
                            Text(
                                text = "Account",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                modifier = Modifier
                                    .align(Alignment.Start)
                                    .padding(bottom = 8.dp)
                            )
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Apple ID",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                
                                Text(
                                    text = uiState.user?.email ?: "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.Gray
                                )
                            }
                            
                            Spacer(modifier = Modifier.weight(1f))
                            
                            // 删除账户按钮
                            TextButton(
                                onClick = { viewModel.showDeleteAccountConfirmation() },
                                modifier = Modifier.padding(bottom = 16.dp)
                            ) {
                                Text(
                                    text = "Delete my account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Red
                                )
                            }
                        }
                    }
                }
            )
}
