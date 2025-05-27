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
    val name: String? = null,
    val nickname: String? = null, // 添加nickname字段
    val isVip: Boolean = false,
    val avatar: String? = null,
    val vipExpiryDate: Long? = null, // 添加VIP过期时间字段
    val loginType: String? = null, // 添加登录方式字段: google, email
    val enableHistoryContext: Boolean? = false, // 开启历史对话作为知识库
    val enableKnowledgeBase: Boolean? = false // 开启知识库
)

data class VerifyLoginResponse(
    val success: Boolean,
    val message: String,
    val token: String,
    val user: User? = null
)

data class UserProfileResponse(
    val success: Boolean,
    val user: User
)

data class UpdateProfileRequest(
    val nickname: String
)

data class UpdateProfileResponse(
    val success: Boolean,
    val message: String,
    val user: User
)

data class UpdateAvatarRequest(
    val avatar: String // Base64 encoded image data
)

data class UpdateAvatarResponse(
    val success: Boolean,
    val message: String,
    val user: User
)

data class ToggleHistoryContextRequest(
    val enable: Boolean
)

data class ToggleKnowledgeBaseRequest(
    val enable: Boolean
)
