package com.myai.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Image
import com.airbnb.lottie.compose.*

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.airbnb.lottie.RenderMode
import com.myai.R

@Composable
fun LoginScreen(
    onGoogleSignInClick: () -> Unit = {},
    onEmailSignInClick: () -> Unit = {},
    onUserAgreementClick: () -> Unit = {},
    onPrivacyPolicyClick: () -> Unit = {},
    isLoading: Boolean = false // 添加加载状态参数
) {
    val isAgreementChecked = remember { mutableStateOf(false) }
    var showAgreementDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    
    // Privacy policy agreement dialog - 根据图片UI调整样式
    if (showAgreementDialog) {
        Dialog(onDismissRequest = { showAgreementDialog = false }) {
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
                            text = "User Agreement and Privacy Policy",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF3D4A8E),
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "I have read and agreed to the User Agreement and the Privacy Policy.",
                            fontSize = 14.sp,
                            color = Color.Black,
                            lineHeight = 20.sp,
                            modifier = Modifier
                                .fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                    
                    // 水平分隔线
                    HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                    
                    // 按钮行
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        // Cancel Button
                        TextButton(
                            onClick = { showAgreementDialog = false },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            shape = RectangleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color(0xFF666666),
                                containerColor = Color.Transparent
                            )
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        // 垂直分隔线
                        VerticalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        
                        // Agree and Continue Button
                        TextButton(
                            onClick = {
                                isAgreementChecked.value = true
                                showAgreementDialog = false
                                pendingAction?.invoke()
                                pendingAction = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            shape = RectangleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color(0xFF3D4A8E),
                                containerColor = Color.Transparent
                            )
                        ) {
                            Text(
                                text = "Agree and Continue",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Color(0xFFFCFCFC)
            )
            .windowInsetsPadding(WindowInsets.systemBars)
    ) {
        // 加载中的灰色蒙层和居中进度指示器
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .zIndex(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = Color(0xFF3D4A8E),
                    strokeWidth = 4.dp
                )
                
            }
        }
        val composition by rememberLottieComposition(LottieCompositionSpec.Asset("appear.json"))
        val lottieAnimatable by animateLottieCompositionAsState(
            composition = composition,
            isPlaying = true,
            iterations = LottieConstants.IterateForever,
            speed = 1.0f
        )
        
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(240.dp)
        ) {
            LottieAnimation(
                composition = composition,
                progress = { lottieAnimatable },
                renderMode = RenderMode.AUTOMATIC,  // 自动选择最适合的渲染模式
                contentScale = ContentScale.Fit,  // 保持原始比例，显示完整动画
                modifier = Modifier.fillMaxSize()
            )
        }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 228.dp, bottom = 24.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Welcome Text
            Text(
                text = "Hi, Welcome Back!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4A4A89)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Login/Register Text
            Text(
                text = "Login In/Register",
                fontSize = 16.sp,
                color = Color(0xFF3D4A8E)
            )
            
            Spacer(modifier = Modifier.height(136.dp))
            
            // Google Sign-in Button
            Button(
                onClick = {
                    if (!isLoading && isAgreementChecked.value) {
                        onGoogleSignInClick()
                    } else if (!isLoading && !isAgreementChecked.value) {
                        pendingAction = onGoogleSignInClick
                        showAgreementDialog = true
                    }
                },
                enabled = !isLoading,
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(28.dp),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_google),
                        contentDescription = "Google",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(15.dp))
                    Text(
                        text = "Continue with Google",
                        color = Color(0xFF3D4A8E),
                        fontSize = 16.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(36.dp))
            
            // Or continue with
            Row(
                modifier = Modifier
                    .padding(horizontal = 26.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF3D4A8E)
                )
                Text(
                    text = "Or continue with",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = Color(0xFF3D4A8E),
                    fontSize = 14.sp
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF3D4A8E)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Email Button - 圆形白色按钮
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        if (isAgreementChecked.value) {
                            onEmailSignInClick()
                        } else {
                            pendingAction = onEmailSignInClick
                            showAgreementDialog = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_email),
                    contentDescription = "Email",
                    tint = Color(0xFF5A5A8E),
                    modifier = Modifier.size(26.dp)
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Terms and Conditions Checkbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Image(
                    painter = painterResource(
                        id = if (isAgreementChecked.value) 
                            R.drawable.ic_checkbox_checked 
                        else 
                            R.drawable.ic_checkbox_unchecked
                    ),
                    contentDescription = if (isAgreementChecked.value) "Checked" else "Unchecked",
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { isAgreementChecked.value = !isAgreementChecked.value }
                )
                
                // 创建带有超链接的文本
                val annotatedText = buildAnnotatedString {
                    append("I have read and agreed to the ")
                    
                    // 添加User Agreement超链接
                    pushStringAnnotation(
                        tag = "USER_AGREEMENT",
                        annotation = "user_agreement_link"
                    )
                    pushStyle(
                        SpanStyle(
                            color = Color(0xFF5A5A8E),
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    append("User Agreement")
                    pop() // 弹出样式
                    pop() // 弹出注解
                    
                    append(" and the ")
                    
                    // 添加Privacy Policy超链接
                    pushStringAnnotation(
                        tag = "PRIVACY_POLICY",
                        annotation = "privacy_policy_link"
                    )
                    pushStyle(
                        SpanStyle(
                            color = Color(0xFF5A5A8E),
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    append("Privacy Policy")
                    pop() // 弹出样式
                    pop() // 弹出注解
                    
                    append(".")
                }
                
                ClickableText(
                    text = annotatedText,
                    onClick = { offset ->
                        annotatedText.getStringAnnotations(
                            tag = "USER_AGREEMENT",
                            start = offset,
                            end = offset
                        ).firstOrNull()?.let {
                            onUserAgreementClick()
                        }
                        
                        annotatedText.getStringAnnotations(
                            tag = "PRIVACY_POLICY",
                            start = offset,
                            end = offset
                        ).firstOrNull()?.let {
                            onPrivacyPolicyClick()
                        }
                    },
                    modifier = Modifier.padding(start = 4.dp),
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 12.sp,
                        color = Color(0xFF666666)
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LoginScreen()
    }
}
