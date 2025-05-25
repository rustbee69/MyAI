package com.myai.ui.knowledge.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myai.R
import com.myai.data.model.Document
import com.myai.ui.knowledge.components.AddContentScaffold
import com.myai.ui.knowledge.components.generateDefaultTitle

/**
 * 添加文件知识页面
 */
@Composable
fun AddFileScreen(
    viewModel: AddFileViewModel,
    onBack: () -> Unit = {},
    onSaveSuccess: (Document) -> Unit = {}
) {
    val context = LocalContext.current
    var selectedFile by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var showErrorDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    
    // 自动生成标题逻辑
    var shouldUseAutoTitle by remember { mutableStateOf(true) }
    
    // 获取键盘控制器
    val keyboardController = LocalSoftwareKeyboardController.current
    
    // 当文件首次选择后自动生成标题
    LaunchedEffect(fileName) {
        if (fileName.isNotEmpty() && title.isEmpty() && shouldUseAutoTitle) {
            title = generateDefaultTitle("File")
        }
    }
    
    // 如果用户手动修改了标题，则不再自动生成
    LaunchedEffect(title) {
        if (title.isNotEmpty() && title != generateDefaultTitle("File")) {
            shouldUseAutoTitle = false
        }
    }
    
    // 从 ViewModel 获取 UI 状态
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // 成功上传后的处理
    LaunchedEffect(uiState) {
        when (uiState) {
            is AddFileUiState.Success -> {
                onSaveSuccess((uiState as AddFileUiState.Success).document)
            }
            
            is AddFileUiState.Error -> {
                errorMessage = (uiState as AddFileUiState.Error).message
                showErrorDialog = true
            }
            
            else -> {}
        }
    }
    
    // 请求存储权限状态
    val storagePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    
    var hasStoragePermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                storagePermission
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    
    // 跟踪权限流程状态
    var showPermissionExplanation by remember { mutableStateOf(false) }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var permissionPermanentlyDenied by remember { mutableStateOf(false) }
    
    // 文件选择器
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedFile = it
            // 获取文件名
            val contentResolver = context.contentResolver
            contentResolver.query(it, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayNameIndex =
                        cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (displayNameIndex != -1) {
                        fileName = cursor.getString(displayNameIndex)
                        // 如果标题为空，自动设置为文件名
                        if (title.isEmpty() && shouldUseAutoTitle) {
                            title = generateDefaultTitle("File")
                        }
                    }
                }
            }
        }
    }
    
    // 权限请求
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasStoragePermission = isGranted
        if (isGranted) {
            // 权限获取后，打开文件选择器
            filePickerLauncher.launch("*/*")
        } else {
            // 检查是否应该显示进一步解释
            if (context is androidx.activity.ComponentActivity && context.shouldShowRequestPermissionRationale(
                    storagePermission
                )
            ) {
                // 用户拒绝了权限，但没有勾选“不再询问”
                showPermissionRationale = true
            } else {
                // 用户可能勾选了“不再询问”，需要引导到设置
                permissionPermanentlyDenied = true
            }
        }
    }
    
    // 按钮启用状态
    val actionEnabled = remember(selectedFile, title, uiState) {
        selectedFile != null && title.isNotEmpty() && uiState !is AddFileUiState.Loading
    }
    
    // 使用通用脚手架
    AddContentScaffold(
        contentType = "file",
        title = title,
        onTitleChange = { title = it },
        isLoading = uiState is AddFileUiState.Loading,
        isActionEnabled = actionEnabled,
        onBack = onBack,
        onAction = {
            // 隐藏键盘
            keyboardController?.hide()
            
            selectedFile?.let { uri ->
                viewModel.uploadFile(
                    context = context,
                    uri = uri,
                    title = title,
                    fileName = fileName,
                    description = null
                )
            }
        },
        snackbarHostState = snackbarHostState,
        actionLabel = "OK",
        content = {
            // 文件选择区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "File",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF333333)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // 文件选择框
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .clickable {
                            if (hasStoragePermission) {
                                filePickerLauncher.launch("*/*")
                            } else {
                                // 首次请求权限，显示解释
                                showPermissionExplanation = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedFile == null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEEF5FD)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add",
                                    tint = Color(0xFF5B67CA),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Text(
                                text = "Click to select a file",
                                color = Color(0xFF5B67CA),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "Supported formats: PDF, DOC, DOCX, TXT, etc.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // 文件内容和删除按钮
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 文件图标 - 与图1保持一致
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                        brush = Brush.linearGradient(colors = listOf(Color(0xFFEF648D), Color(0xFFF79F6F)))
                                    ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_document_file),
                                        contentDescription = "File",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                // 文件名
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                                ) {
                                    Text(
                                        text = fileName,
                                        color = Color(0xFF333333),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    
                                    // 删除按钮
                                    IconButton(
                                        onClick = {
                                            selectedFile = null
                                            fileName = ""
                                        }
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_document_delete),
                                            contentDescription = "Delete",
                                            tint = Color.Unspecified,
                                            modifier = Modifier.size(16.dp)
                                            
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
    
    // 各种权限对话框处理
    if (showErrorDialog) {
        ErrorDialog(
            errorMessage = errorMessage,
            onDismiss = { showErrorDialog = false }
        )
    }
    
    if (showPermissionExplanation) {
        PermissionExplanationDialog(
            onDismiss = { showPermissionExplanation = false },
            onRequestPermission = {
                showPermissionExplanation = false
                permissionLauncher.launch(storagePermission)
            }
        )
    }
    
    if (showPermissionRationale) {
        PermissionRationaleDialog(
            onDismiss = { showPermissionRationale = false },
            onRequestPermission = {
                showPermissionRationale = false
                permissionLauncher.launch(storagePermission)
            }
        )
    }
    
    if (permissionPermanentlyDenied) {
        PermissionSettingsDialog(
            onDismiss = { permissionPermanentlyDenied = false },
            onOpenSettings = {
                permissionPermanentlyDenied = false
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
        )
    }
}


/**
 * 错误对话框
 */
@Composable
fun ErrorDialog(
    errorMessage: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Error") },
        text = { Text(errorMessage) },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5B67CA)
                )
            ) {
                Text("OK")
            }
        }
    )
}

/**
 * 初始权限解释对话框
 */
@Composable
fun PermissionExplanationDialog(
    onDismiss: () -> Unit,
    onRequestPermission: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Access Permission Required") },
        text = {
            Text(
                "To allow you to select and upload files, the app needs access to files on your device. Please click 'Allow' in the following dialog to grant permission."
            )
        },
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
                Text("Request Permission")
            }
        }
    )
}

/**
 * 当用户拒绝权限但未勾选“不再询问”时显示的对话框
 */
@Composable
fun PermissionRationaleDialog(
    onDismiss: () -> Unit,
    onRequestPermission: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Access Permission Denied") },
        text = {
            Text(
                "You have denied file access permission, which prevents you from selecting files for upload. If you want to use this feature, please grant this permission again."
            )
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.LightGray,
                    contentColor = Color.Black
                )
            ) {
                Text("Continue Without Permission")
            }
        },
        confirmButton = {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5B67CA)
                )
            ) {
                Text("Request Again")
            }
        }
    )
}

/**
 * 当用户勾选了“不再询问”时，需要引导到设置
 */
@Composable
fun PermissionSettingsDialog(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Permission Required") },
        text = {
            Text(
                "You need to manually enable file access permission in Settings to use this feature. Click 'Go to Settings' and enable file access permission in the permissions page."
            )
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.LightGray,
                    contentColor = Color.Black
                )
            ) {
                Text("Not Now")
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenSettings,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF5B67CA)
                )
            ) {
                Text("Go to Settings")
            }
        }
    )
}

@Preview
@Composable
fun AddFileScreenPreview() {
    AddFileScreen(viewModel = viewModel())
}
