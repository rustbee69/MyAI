package com.myai.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.auth.LoginScreen
import com.myai.utils.Constants
import com.myai.utils.UrlHandler

class LoginScreenDestination : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        
        LoginScreen(
            onGoogleSignInClick = {
                Toast.makeText(context, "sorry, not ready", Toast.LENGTH_SHORT).show()
            },
            onEmailSignInClick = {
                navigator.push(EmailInputScreenDestination())
            },
            onUserAgreementClick = {
                // 使用非Composable上下文中的URL处理工具
                UrlHandler.openUrl(context, Constants.USER_AGREEMENT_URL)
            },
            onPrivacyPolicyClick = {
                // 使用非Composable上下文中的URL处理工具
                UrlHandler.openUrl(context, Constants.PRIVACY_POLICY_URL)
            }
        )
    }
}
