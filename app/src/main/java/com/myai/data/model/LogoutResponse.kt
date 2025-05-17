package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 退出登录响应数据类
 */
data class LogoutResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("userId") val userId: String?
)
