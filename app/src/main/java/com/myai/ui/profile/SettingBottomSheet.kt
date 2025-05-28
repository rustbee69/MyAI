package com.myai.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.data.user.IUserManager
import com.myai.navigation.WebViewDestination
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.java.KoinJavaComponent

/**
 * 个人资料底部表单页面类型
 */
enum class SettingBottomSheetPage {
    SETTINGS, // 设置页面
    EDIT_PROFILE, // 编辑个人资料页面
    LANGUAGE, // 切换语言
    VOICE_SETTING, //角色切换
    VIP
}

/**
 * 个人资料底部表单
 * 作为容器，可以显示不同的内容页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingBottomSheet(
    onDismiss: () -> Unit,
    viewModel: EditProfileViewModel = koinViewModel()
) {
    // 获取导航器
    val navigator = LocalNavigator.currentOrThrow
    
    // 状态初始化
    
    
    // 用户数据更新标记
    var userDataUpdated by rememberSaveable { mutableStateOf(false) }
    
    // 底部表单状态 - 禁用滑动和滑动关闭
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { newValue ->
            // 只允许完全展开状态，禁止其他状态转换
            newValue == SheetValue.Expanded
        }
    )
    val coroutineScope = rememberCoroutineScope()
    
    // 获取屏幕高度的90%
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val sheetHeight = screenHeight * 0.9f
    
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
    
    // 导航到切换语言
    val navigateToLanguageProfile = {
        currentPage = SettingBottomSheetPage.LANGUAGE
    }
    
    // 导航到切换语言
    val navigateToVoiceSetting = {
        currentPage = SettingBottomSheetPage.VOICE_SETTING
    }
    
    // 导航到vip
    val navigateToBillingPage = {
        currentPage = SettingBottomSheetPage.VIP
    }
    
    // 返回设置页面
    val navigateToSettings = {
        currentPage = SettingBottomSheetPage.SETTINGS
        // 标记用户数据已更新，触发设置页面刷新
        userDataUpdated = true
    }
    
    // 使用koinViewModel获取UserManager
    val userManager = KoinJavaComponent.getKoin().get<IUserManager>()
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight)
                .background(Color(0xFFF7F7FA))
                .padding(bottom = 24.dp)
        ) {
            // 根据当前页面显示不同内容
            when (currentPage) {
                SettingBottomSheetPage.SETTINGS -> {
                    SettingsScreen(
                        userManager = userManager,
                        onDismiss = onDismiss,
                        onEditProfileClick = navigateToEditProfile,
                        onLogoutClick = { /* do nothing*/ },
                        onLanguageClick = navigateToLanguageProfile,
                        onVoiceSelectionClick = navigateToVoiceSetting,
                        onUserAgreementClick = {
                            // 导航到用户协议页面
                            navigator.push(WebViewDestination.userAgreement())
                        },
                        onPrivacyAgreementClick = {
                            // 导航到隐私协议页面
                            navigator.push(WebViewDestination.privacyPolicy())
                        },
                        onContactUsClick = {
                            // 导航到Contact us页面
                            navigator.push(WebViewDestination.contactUs())
                        },
                        onBillingClick = navigateToBillingPage,
                        forceRefresh = userDataUpdated
                    )
                }
                
                SettingBottomSheetPage.EDIT_PROFILE -> {
                    // 在切换到编辑页面时重新加载用户信息
                    LaunchedEffect(key1 = Unit) {
                        viewModel.reloadUserInfo()
                    }
                    
                    // 监听编辑完成状态
                    val profileUiState by viewModel.uiState.collectAsState()
                    
                    // 当保存成功后返回设置页面
                    LaunchedEffect(key1 = profileUiState.isProfileUpdated) {
                        if (profileUiState.isProfileUpdated) {
                            // 返回设置页面并重置状态
                            currentPage = SettingBottomSheetPage.SETTINGS
                            userDataUpdated = true
                            viewModel.resetUpdateState()
                        }
                    }
                    
                    EditProfileContent(
                        viewModel = viewModel,
                        onDismiss = navigateToSettings
                    )
                }
                
                SettingBottomSheetPage.LANGUAGE -> {
                    LanguageScreen(
                        userManager = userManager,
                        onDismiss = navigateToSettings
                    )
                }
                
                SettingBottomSheetPage.VOICE_SETTING -> {
                    VoiceSelectionScreen(
                        userManager = userManager,
                        onDismiss = navigateToSettings
                    )
                }
                
                SettingBottomSheetPage.VIP -> {
                    LanguageScreen(
                        userManager = userManager,
                        onDismiss = navigateToSettings
                    )
                }
            }
        }
    }
}

/**
 * SettingBottomSheet的预览函数
 */
@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun SettingBottomSheetPreview() {
    SettingBottomSheet(
        onDismiss = {}
    )
}
