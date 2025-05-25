@file:OptIn(ExperimentalMaterial3Api::class)

package com.myai.ui.knowledge.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.rememberAsyncImagePainter
import com.myai.ui.knowledge.components.AddContentScaffold
import com.myai.ui.knowledge.components.ImagePickerBottomSheet
import com.myai.ui.knowledge.components.generateDefaultTitle
import com.myai.ui.knowledge.model.KnowledgeItem
import com.myai.ui.knowledge.model.KnowledgeType
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 添加图片知识页面
 */
@Composable
fun AddImageScreen(
    onBack: () -> Unit = {},
    onSave: (KnowledgeItem) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var showImagePickerOptions by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    
    // 使用 Koin 获取 ViewModel
    val viewModel: AddImageViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsState()
    var isLoading by remember { mutableStateOf(false) }
    
    // 自动生成标题逻辑
    var shouldUseAutoTitle by remember { mutableStateOf(true) }
    
    // 获取键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current
    
    // 当图片首次选择后自动生成标题
    LaunchedEffect(selectedImage) {
        if (selectedImage !=null && title.isEmpty() && shouldUseAutoTitle) {
            title = generateDefaultTitle("Image")
        }
    }
    
    // 如果用户手动修改了标题，则不再自动生成
    LaunchedEffect(title) {
        if (title.isNotEmpty() && title != generateDefaultTitle("Image")) {
            shouldUseAutoTitle = false
        }
    }
    
    // 处理 UI 状态变化
    when (val currentState = uiState) {
        is AddImageUiState.Initial -> {
            // 初始状态，不做特殊处理
        }
        is AddImageUiState.Loading -> {
            // 显示加载中
            isLoading = true
        }
        is AddImageUiState.Success -> {
            // 上传成功
            LaunchedEffect(currentState) {
                isLoading = false
                // 创建知识条目并回调
                val item = KnowledgeItem(
                    id = currentState.document.id,
                    title = currentState.document.title ?: title,
                    content = description.ifEmpty { "Uploaded image" },
                    type = KnowledgeType.IMAGE,
                    formatTime = currentState.document.formatTime.orEmpty()
                )
                onSave(item)
                viewModel.resetState() // 重置状态
            }
        }
        is AddImageUiState.Error -> {
            // 显示错误
            LaunchedEffect(currentState) {
                isLoading = false
                snackbarHostState.showSnackbar(currentState.message)
                viewModel.resetState() // 重置状态
            }
        }
    }
    
    // 临时文件用于保存相机拍摄的照片
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val imageFileName = "JPEG_${timeStamp}_"
    
    // 创建文件和获取Uri
    val tempImageUri = remember {
        val tempFile = File.createTempFile(
            imageFileName,
            ".jpg",
            context.cacheDir
        ).apply {
            deleteOnExit()
        }
        
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",  // 使用应用程序包名构建完整authority
            tempFile
        )
    }
    
    // 检查相册权限 - 对Android 13+使用READ_MEDIA_IMAGES权限
    val galleryPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    
    var hasGalleryPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                galleryPermission
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    
    // 检查相机权限
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    
    // 权限状态
    var showGalleryPermissionDialog by remember { mutableStateOf(false) }
    var showCameraPermissionDialog by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }
    var permissionDeniedMessage by remember { mutableStateOf("") }
    
    // 从相册选择图片
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImage = it
            showImagePickerOptions = false
        }
    }
    
    // 拍照
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            // 拍照成功
            selectedImage = tempImageUri
            showImagePickerOptions = false
            // 测试输出
            println("Camera capture success: $tempImageUri")
        } else {
            // 拍照失败
            println("Camera capture failed")
        }
    }
    
    
    // 权限请求启动器
    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasGalleryPermission = isGranted
        if (isGranted) {
            galleryLauncher.launch("image/*")
        } else {
            // 如果权限被拒绝
            permissionDeniedMessage =
                "Without gallery access permission, you cannot select images from your device."
            showPermissionDeniedDialog = true
        }
    }
    
    // 相机权限请求启动器
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (isGranted) {
            cameraLauncher.launch(tempImageUri)
        } else {
            // 如果权限被拒绝
            permissionDeniedMessage = "Without camera permission, you cannot take photos."
            showPermissionDeniedDialog = true
        }
    }
    
    // 使用AddContentScaffold
    AddContentScaffold(
        contentType = "Image",
        title = title,
        onTitleChange = { title = it },
        isLoading = isLoading,
        isActionEnabled = selectedImage != null,
        onBack = onBack,
        onAction = {
            // 隐藏键盘
            keyboardController?.hide()
            
            selectedImage?.let { uri ->
                // 获取文件名
                val fileName = uri.toString().substringAfterLast("/")
                
                // 调用 ViewModel 上传图片
                viewModel.uploadImage(
                    context = context,
                    uri = uri,
                    title = title.ifBlank { generateDefaultTitle("Image") },
                    fileName = fileName,
                    description = description
                )
            } ?: run {
                // 未选择图片时显示提示
                viewModel.setError("Please select an image first")
            }
        },
        snackbarHostState = snackbarHostState,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Image",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 图片选择框
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFDDDDDD), RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable {
                            showImagePickerOptions = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedImage == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEEF5FD)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add",
                                    tint = Color(0xFF5B67CA)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "Add an image",
                                color = Color(0xFF5B67CA),
                                fontSize = 16.sp
                            )
                        }
                    } else {
                        // 显示已选择的图片
                        Image(
                            painter = rememberAsyncImagePainter(selectedImage),
                            contentDescription = "Selected Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }
            
            // 图片选择底部表单
            if (showImagePickerOptions) {
                ImagePickerBottomSheet(
                    onDismiss = { showImagePickerOptions = false },
                    onSelectFromGallery = {
                        if (hasGalleryPermission) {
                            galleryLauncher.launch("image/*")
                        } else {
                            showGalleryPermissionDialog = true
                        }
                    },
                    onTakePhoto = {
                        Log.d("AddImageScreen", "拍照按钮被点击")
                        if (hasCameraPermission) {
                            try {
                                Log.d("AddImageScreen", "准备启动相机: $tempImageUri")
                                cameraLauncher.launch(tempImageUri)
                            } catch (e: Exception) {
                                Log.e("AddImageScreen", "启动相机异常: ${e.message}")
                                e.printStackTrace()
                                // 显示错误提示
                                permissionDeniedMessage = "Unable to launch camera: ${e.message}"
                                showPermissionDeniedDialog = true
                            }
                        } else {
                            Log.d("AddImageScreen", "没有相机权限，显示权限请求对话框")
                            showCameraPermissionDialog = true
                        }
                    }
                )
            }
            
            
            // 权限提示对话框 - 相册
            if (showGalleryPermissionDialog) {
                PermissionExplanationDialog(
                    title = "Need access to photos",
                    message = "To select photos from your device, the app needs permission to access your photos. Please tap 'Continue' to proceed.",
                    onDismiss = { showGalleryPermissionDialog = false },
                    onRequestPermission = {
                        showGalleryPermissionDialog = false
                        galleryPermissionLauncher.launch(galleryPermission)
                    }
                )
            }
            
            // 权限提示对话框 - 相机
            if (showCameraPermissionDialog) {
                PermissionExplanationDialog(
                    title = "Need camera access",
                    message = "To take photos, the app needs permission to access your camera. Please tap 'Continue' to proceed.",
                    onDismiss = { showCameraPermissionDialog = false },
                    onRequestPermission = {
                        showCameraPermissionDialog = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                )
            }
            
            // 权限被拒绝对话框
            if (showPermissionDeniedDialog) {
                AlertDialog(
                    onDismissRequest = { showPermissionDeniedDialog = false },
                    title = { Text("Permission Denied") },
                    text = { Text(permissionDeniedMessage) },
                    confirmButton = {
                        Button(
                            onClick = { showPermissionDeniedDialog = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF5B67CA)
                            )
                        ) {
                            Text("OK")
                        }
                    }
                )
            }
        })
}

@Preview
@Composable
fun AddImageScreenPreview() {
    AddImageScreen()
}

/**
 * 权限解释对话框
 */
@Composable
fun PermissionExplanationDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onRequestPermission: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.LightGray,
                    contentColor = Color.Black
                )
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5B67CA)
                )
            ) {
                Text("Continue")
            }
        }
    )
}
