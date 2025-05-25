package com.myai.ui.auth

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.RenderMode
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.myai.R

/**
 * Pure UI implementation with no ViewModel dependencies, only using callbacks
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailInputScreen(
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBackClick: () -> Unit = {},
    onRequestCode: (String) -> Unit = {},
) {
    var email by remember { mutableStateOf("") }
    val isEmailValid = email.contains("@") && email.contains(".")
    
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    
    // Show error toast if error message is provided
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
        }
    }
    
    // 使用Scaffold来帮助处理空间和键盘
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(), // 这会让内容在键盘出现时自动上移
        containerColor = Color(0xFFF5F8FF),
    ) { innerPadding ->
        // 使用Box包装所有内容，以便可以放置Lottie动画和内容
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // 应用Scaffold的内边距
        ) {
            // Lottie 动画替代静态图片
            val composition by rememberLottieComposition(LottieCompositionSpec.Asset("appear.json"))
            val lottieAnimatable by animateLottieCompositionAsState(
                composition = composition,
                isPlaying = true,
                iterations = LottieConstants.IterateForever,
                speed = 1.0f
            )
            
            LottieAnimation(
                composition = composition,
                progress = { lottieAnimatable },
                renderMode = RenderMode.AUTOMATIC,  // 自动选择最适合的渲染模式
                contentScale = ContentScale.Fit,  // 保持原始比例，显示完整动画
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(240.dp) // 增大尺寸以显示周边元素
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Back button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onBackClick()
                    }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_back),
                            contentDescription = "Back",
                            tint = Color(0xFF4A4A89)
                        )
                    }
                }
                
                // Sign In Text
                Text(
                    modifier = Modifier.padding(top = 200.dp),
                    text = "Sign In to MyAi",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF3D4A8E)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Login/Register Text
                Text(
                    text = "Login In/Register",
                    fontSize = 16.sp,
                    color = Color(0xFF3D4A8E)
                )
                
                Spacer(modifier = Modifier.height(60.dp))
                
                // Email Label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Email",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0x8A000000)
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Email Input Field
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 34.dp),
                    placeholder = {
                        Text(
                            text = "Email Address",
                            color = Color(0x4D000000),
                            fontSize = 13.sp,
                        )
                    },
                    textStyle = LocalTextStyle.current.copy(color = Color.Black),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            if (isEmailValid) {
                                keyboardController?.hide()
                                onRequestCode(email)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(28.dp),
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_email),
                            contentDescription = "Email",
                            tint = Color(0xFF9DA3AF),
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF3D4A8E),
                        unfocusedBorderColor = Color(0xFF3D4A8E),
                        disabledBorderColor = Color(0xFF3D4A8E),
                        errorBorderColor = Color(0xFF3D4A8E),
                    ),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(30.dp))
                
                // Next Button
                Button(
                    onClick = {
                        if (isEmailValid) {
                            keyboardController?.hide()
                            onRequestCode(email)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp)
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Black,
                        disabledContainerColor = Color(0x4D000000),
                        contentColor = Color.White,
                        disabledContentColor = Color.White
                    ),
                    shape = RoundedCornerShape(28.dp),
                    enabled = isEmailValid && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Next",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Preview composable for email input screen
 */
@Preview(showBackground = true)
@Composable
fun EmailInputScreenPreview() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        EmailInputScreen(
            isLoading = false,
            errorMessage = null,
            onBackClick = {},
            onRequestCode = {},
        )
    }
}
