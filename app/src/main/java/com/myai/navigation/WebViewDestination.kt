package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.common.WebViewScreen
import com.myai.utils.Constants

/**
 * WebView页面导航目标
 */
class WebViewDestination(
    private val url: String,
    private val title: String
) : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        
        WebViewScreen(
            url = url,
            title = title,
            onBack = { navigator.pop() }
        )
    }
    
    companion object {
        // 创建用户协议页面
        fun userAgreement() = WebViewDestination(
            url = Constants.USER_AGREEMENT_URL,
            title = "User agreement"
        )
        
        // 创建隐私协议页面
        fun privacyPolicy() = WebViewDestination(
            url = Constants.PRIVACY_POLICY_URL,
            title = "Privacy agreement"
        )
        
        // 创建Contact us页面
        fun contactUs() = WebViewDestination(
            url = Constants.CONTACT_US_URL,
            title = "Contact Us"
        )
    }
}
