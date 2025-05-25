package com.myai.ui.components

import android.util.Base64
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.myai.R

/**
 * 头像处理工具类
 * 用于处理头像显示，支持HTTP URL和Base64格式
 */
object AvatarImageHelper {
    private const val TAG = "AvatarImageHelper"
    
    /**
     * 检查字符串是否为Base64编码的图片
     */
    fun isBase64Image(avatarString: String?): Boolean {
        if (avatarString == null) return false
        return avatarString.startsWith("data:image")
    }
    
    /**
     * 从Base64字符串中提取图片数据
     */
    fun getBase64ImageData(base64String: String): ByteArray? {
        return try {
            val base64Data = base64String.substringAfter("base64,")
            Base64.decode(base64Data, Base64.DEFAULT)
        } catch (e: Exception) {
            Log.e(TAG, "解析Base64图片数据失败", e)
            null
        }
    }
    
    /**
     * 通用头像显示组件
     * 支持HTTP URL和Base64格式，自动识别并正确显示
     */
    @Composable
    fun UserAvatar(
        avatarSource: String?,
        modifier: Modifier = Modifier,
        size: Dp = 40.dp,
        contentScale: ContentScale = ContentScale.Crop
    ) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        ) {
            if (avatarSource == null) {
                // 显示默认头像
                DefaultAvatar(modifier = Modifier.fillMaxSize())
            } else if (isBase64Image(avatarSource)) {
                // 显示Base64编码的头像
                val imageData = remember(avatarSource) { getBase64ImageData(avatarSource) }
                
                if (imageData != null) {
                    Image(
                        painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(imageData)
                                .crossfade(true)
                                .build()
                        ),
                        contentDescription = "User Avatar",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale
                    )
                } else {
                    // Base64解析失败，显示默认头像
                    DefaultAvatar(modifier = Modifier.fillMaxSize())
                }
            } else {
                // 显示网络头像URL
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(avatarSource)
                        .crossfade(true)
                        .build(),
                    contentDescription = "User Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                    loading = {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(size / 2),
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp
                            )
                        }
                    },
                    error = {
                        Log.e(TAG, "加载头像失败: $avatarSource")
                        DefaultAvatar(modifier = Modifier.fillMaxSize())
                    }
                )
            }
        }
    }
    
    /**
     * 默认头像组件
     */
    @Composable
    private fun DefaultAvatar(modifier: Modifier = Modifier) {
        Icon(
            painter = painterResource(id = R.drawable.ic_avatar_default),
            contentDescription = "Default Avatar",
            modifier = modifier,
            tint = Color.Unspecified
        )
    }
}
