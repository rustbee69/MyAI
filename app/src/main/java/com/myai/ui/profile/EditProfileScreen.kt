package com.myai.ui.profile

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import androidx.compose.ui.graphics.SolidColor
import com.myai.R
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
    
    // 图片选择器
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                } else {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    // 解决旧设备上可能的透明度问题
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        // 使用兼容所有Android版本的缩放方式
                        decoder.isMutableRequired = true
                    }
                }
                
                // 调整图片大小
                val resizedBitmap = Bitmap.createScaledBitmap(bitmap, 256, 256, true)
                viewModel.onAvatarChange(resizedBitmap)
                
                // 显示成功提示
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("头像已选择，点击保存应用更改")
                }
            } catch (e: Exception) {
                Log.e("EditProfileScreen", "图片加载失败", e)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("图片加载失败: ${e.message}")
                }
            }
        }
    }
    
    // 请求权限的对话框状态
    var showPermissionDialog by remember { mutableStateOf(false) }
    
    // 请求读取外部存储权限
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // 权限获批，打开图片选择器
            imagePickerLauncher.launch("image/*")
        } else {
            // 权限被拒绝，显示提示
            coroutineScope.launch {
                snackbarHostState.showSnackbar("无法访问相册，请在设置中授予权限")
            }
        }
    }
    
    // 处理成功和错误消息
    LaunchedEffect(key1 = uiState.successMessage, key2 = uiState.errorMessage) {
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetUpdateState()
        }
        
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.resetUpdateState()
        }
    }
    
    // 处理资料更新完成的导航
    LaunchedEffect(key1 = uiState.isProfileUpdated) {
        if (uiState.isProfileUpdated) {
            onDismiss()
            viewModel.resetUpdateState()
        }
    }
    
    // 处理账号删除完成的导航 - 返回登录页面
    LaunchedEffect(key1 = uiState.isAccountDeleted) {
        if (uiState.isAccountDeleted) {
            // 返回登录页面
            onDismiss()
            viewModel.resetUpdateState()
        }
    }
    
    // 删除账号确认对话框
    if (uiState.showDeleteConfirmation) {
        ConfirmationDialog(
            title = "Are you sure you want to delete the account?",
            message = "After cancellation, you will no longer be able to access all services of MYAI. If there is still a recharge balance in your open platform account, cancellation will be regarded as giving up the balance.",
            confirmText = "Delete",
            confirmColor = Color(0xFFFF4D72),
            dismissText = "Cancel",
            onDismiss = { viewModel.hideDeleteAccountConfirmation() },
            onConfirm = { viewModel.deleteAccount() },
            isLoading = uiState.isDeleting
        )
    }
    
    
    Scaffold(
        modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        content = { paddingValues ->
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF7F7FA))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    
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
                                text = "Settings",
                                fontSize = 16.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        // 使用Box和Text替代OutlinedButton实现SAVE按钮
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(60.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(
                                    width = 1.dp,
                                    color = if (!uiState.isLoading && (uiState.hasNicknameChanged || uiState.hasAvatarChanged))
                                        Color(0xFF3D4A8E)
                                    else
                                        Color(0xFFDDDDDD),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .background(
                                    color = Color.White
                                )
                                .clickable(
                                    enabled = !uiState.isLoading && (uiState.hasNicknameChanged || uiState.hasAvatarChanged),
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        viewModel.saveProfile()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "SAVE",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!uiState.isLoading && (uiState.hasNicknameChanged || uiState.hasAvatarChanged))
                                    Color(0xFF3D4A8E)
                                else
                                    Color(0xFFDDDDDD)
                            )
                        }
                    }
                    
                    // 头像选择
                    Box(
                        modifier = Modifier
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // 头像
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(Color.LightGray)
                                .clickable {
                                    // 在Android 13+上使用现代照片选择器API，无需显式权限
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        imagePickerLauncher.launch("image/*")
                                    } else {
                                        // Android 12及以下需要READ_EXTERNAL_STORAGE权限
                                        if (ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.READ_EXTERNAL_STORAGE
                                            ) == PackageManager.PERMISSION_GRANTED
                                        ) {
                                            imagePickerLauncher.launch("image/*")
                                        } else {
                                            requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // 根据是否有新选择的头像或者已有头像来显示
                            when {
                                uiState.avatarBase64 != null -> {
                                    val avatarBase64 = uiState.avatarBase64
                                    val avatarData = remember(avatarBase64) {
                                        try {
                                            if (avatarBase64?.startsWith("data:image") == true) {
                                                // 如果是data URI格式，去除前缀
                                                val base64Data =
                                                    avatarBase64.substringAfter("base64,")
                                                Base64.decode(base64Data, Base64.DEFAULT)
                                            } else if (avatarBase64 != null) {
                                                // 普通Base64字符串
                                                Base64.decode(avatarBase64, Base64.DEFAULT)
                                            } else null
                                        } catch (e: Exception) {
                                            Log.e("EditProfileScreen", "解析头像失败", e)
                                            null
                                        }
                                    }
                                    
                                    if (avatarData != null) {
                                        Image(
                                            painter = rememberAsyncImagePainter(
                                                model = ImageRequest.Builder(context)
                                                    .data(avatarData)
                                                    .crossfade(true)
                                                    .build()
                                            ),
                                            contentDescription = "Selected Avatar",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        // 解析失败时显示错误提示
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Avatar Load Failed",
                                            modifier = Modifier.size(32.dp),
                                            tint = Color.White
                                        )
                                    }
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
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(1.dp, Color.White, CircleShape)
                                .clickable { imagePickerLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit_avatar),
                                contentDescription = "Edit",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    
                    // 昵称输入
                    Text(
                        text = "Edit the nickname",
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xff666666),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 10.dp)
                    )
                    
                    // 自定义输入框容器
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        BasicTextField(
                            value = uiState.nickname,
                            onValueChange = viewModel::onNicknameChange,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .onFocusChanged { onFocusChanged(it.isFocused) },
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                color = Color(0xFF333333),
                                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(Color(0xFF333333)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }),
                            decorationBox = { innerTextField ->
                                Box(Modifier.fillMaxWidth()) {
                                    if (uiState.nickname.isEmpty()) {
                                        Text(
                                            text = "Enter nickname",
                                            fontSize = 13.sp,
                                            color = Color(0xFFAAAAAA)
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 账户信息
                    Text(
                        text = "Account",
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xff666666),
                        modifier = Modifier
                            .align(Alignment.Start)
                            .padding(bottom = 10.dp)
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp) // 圆角大小
                            )
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 使用用户数据中的登录方式标记
                        // 账户类型显示 - 优先使用loginType字段，如果没有则根据邮箱推断
                        val accountType = when {
                            !uiState.user?.loginType.isNullOrEmpty() -> when (uiState.user?.loginType) {
                                "google" -> "Google"
                                else -> "Email"
                            }
                            
                            uiState.user?.email?.contains(
                                "gmail.com",
                                ignoreCase = true
                            ) == true -> "Google"
                            
                            uiState.user?.email?.contains(
                                "icloud.com",
                                ignoreCase = true
                            ) == true -> "Apple ID"
                            
                            else -> "Email"
                        }
                        
                        Text(
                            text = accountType,
                            fontSize = 13.sp,
                            color = Color(0xff333333),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        
                        Text(
                            text = uiState.user?.email.orEmpty(),
                            fontSize = 13.sp,
                            color = Color(0xff666666),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(40.dp))
                    
                    // 删除账户按钮
                    TextButton(
                        onClick = { viewModel.showDeleteAccountConfirmation() },
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = "Delete my account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFF4D72)
                        )
                    }
                }
                if (uiState.isLoading || uiState.isDeleting) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                
            }
        }
    )
}

/**
 * 通用确认对话框组件
 */
@Composable
private fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmColor: Color = Color(0xFF3D4A8E),
    dismissText: String = "Cancel",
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
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF3D4A8E),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = message,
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
                            text = dismissText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    // 垂直分隔线
                    VerticalDivider(color = Color(0xFFDDDDDD), thickness = 0.5.dp)
                    
                    // Confirm Button
                    TextButton(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(0.dp),
                        contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = confirmColor,
                            containerColor = Color.Transparent
                        ),
                        enabled = !isLoading
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = confirmColor,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = confirmText,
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
