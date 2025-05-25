package com.myai.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * 个人资料底部表单页面类型
 */
enum class SettingBottomSheetPage {
    SETTINGS, // 设置页面
    EDIT_PROFILE // 编辑个人资料页面
}

/**
 * 个人资料底部表单
 * 作为容器，可以显示不同的内容页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingBottomSheet(
    isVisible: Boolean = false,
    onDismiss: () -> Unit = {}
) {
    // 仅在可见时显示BottomSheet
    if (!isVisible) return
    
    // 初始化ViewModel
    val editProfileViewModel = koinViewModel<EditProfileViewModel>()
    
    // 用户数据更新标记
    var userDataUpdated by rememberSaveable { mutableStateOf(false) }
    
    // 底部表单状态
    val sheetState = rememberModalBottomSheetState()
    val coroutineScope = rememberCoroutineScope()
    
    // 当前显示的页面
    var currentPage by rememberSaveable { mutableStateOf(SettingBottomSheetPage.SETTINGS) }
    
    // 关闭底部表单
    val hideSheet = {
        coroutineScope.launch {
            sheetState.hide()
            onDismiss()
        }
        Unit
    }
    
    // 导航到编辑个人资料页面
    val navigateToEditProfile = {
        currentPage = SettingBottomSheetPage.EDIT_PROFILE
    }
    
    // 返回设置页面
    val navigateToSettings = {
        currentPage = SettingBottomSheetPage.SETTINGS
        // 标记用户数据已更新，触发设置页面刷新
        userDataUpdated = true
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF7F7FA))
                .padding(bottom = 24.dp)
        ) {
            // 根据当前页面显示不同内容
            when (currentPage) {
                SettingBottomSheetPage.SETTINGS -> {
                    SettingsScreen(
                        onDismiss = onDismiss,
                        onEditProfileClick = { currentPage = SettingBottomSheetPage.EDIT_PROFILE },
                        onLogoutClick = { /* do nothing*/ },
                        onLanguageClick = { currentPage = SettingBottomSheetPage.EDIT_PROFILE },
                        onVoiceSelectionClick = {
                            currentPage = SettingBottomSheetPage.EDIT_PROFILE
                        },
                        onUserAgreementClick = {
                            currentPage = SettingBottomSheetPage.EDIT_PROFILE
                        },
                        onPrivacyAgreementClick = {
                            currentPage = SettingBottomSheetPage.EDIT_PROFILE
                        },
                        onContactUsClick = { currentPage = SettingBottomSheetPage.EDIT_PROFILE },
                        onBillingClick = { currentPage = SettingBottomSheetPage.EDIT_PROFILE },
                        forceRefresh = userDataUpdated
                    )
                }
                
                SettingBottomSheetPage.EDIT_PROFILE -> {
                    // 编辑个人资料页面
                    EditProfileContent(
                        viewModel = editProfileViewModel,
                        onDismiss = navigateToSettings
                    )
                }
            }
        }
    }
}
