package com.myai.data.model

/**
 * AI角色
 */
data class Role(
    val id: String,
    val name: String,
    val description: String,
    val voice: String,
    val prompt: String,  // 直接包含提示词内容，不再是ID
    val isActive: Boolean,
    val isEnabled: Boolean,
    val createdAt: String,
    val updatedAt: String
)

/**
 * 获取角色列表响应
 */
data class RolesResponse(
    val success: Boolean,
    val roles: List<Role>
)

/**
 * 启用角色请求
 */
data class EnableRoleRequest(
    val roleId: String
)

/**
 * 启用角色响应
 */
data class EnableRoleResponse(
    val success: Boolean,
    val message: String,
    val role: RoleInfo
)

/**
 * 角色基本信息
 */
data class RoleInfo(
    val id: String,
    val name: String
)
