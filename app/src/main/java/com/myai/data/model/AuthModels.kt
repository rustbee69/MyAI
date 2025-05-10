package com.myai.data.model

data class RequestCodeRequest(
    val email: String
)

data class RequestCodeResponse(
    val success: Boolean,
    val message: String,
    val code: String? = null // Only returned in test environment
)

data class VerifyLoginRequest(
    val email: String,
    val code: String
)

data class User(
    val id: String,
    val email: String,
    // 用户名 (将name改为username使其一致)
    val username: String?,
    // 旧版本兼容属性
    val name: String? = null,
    // 是否是VIP用户
    val isVip: Boolean? = false,
    // VIP过期时间 (ISO 8601 格式的日期字符串)
    val vipExpiryDate: String? = null,
    // 用户头像URL
    val avatarUrl: String? = null,
    // 手机号码
    val phoneNumber: String? = null,
    // 个人简介
    val bio: String? = null,
    // 创建时间
    val createdAt: String? = null,
    // 最后更新时间
    val updatedAt: String? = null
)

data class VerifyLoginResponse(
    val success: Boolean,
    val message: String,
    val token: String,
    val user: User? = null
)
