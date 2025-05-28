package com.myai.data.model

/**
 * 语言设置请求
 */
data class LanguageRequest(
    val language: String // 语言代码，支持的值：zh(中文)、en(英文)
)

/**
 * 语言设置响应
 */
data class LanguageResponse(
    val success: Boolean,
    val language: String, // 语言代码
    val languageName: String, // 语言名称
    val message: String
)
