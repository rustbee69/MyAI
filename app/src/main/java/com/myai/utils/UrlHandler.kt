package com.myai.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri

/**
 * 在非Composable上下文中打开URL的工具类
 */
object UrlHandler {
    /**
     * 打开指定URL
     */
    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开链接: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
