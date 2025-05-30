package com.myai.data.user

import com.myai.data.model.EnableRoleResponse
import com.myai.data.model.LanguageResponse
import com.myai.data.model.LogoutResponse
import com.myai.data.model.Role
import com.myai.data.model.User
import kotlinx.coroutines.flow.Flow

/**
 * 用户管理接口，定义用户数据与令牌的操作
 * 采用观察者模式，作为用户数据的单一数据源
 */
interface IUserManager {
    /**
     * 保存用户数据到持久化存储
     * @param user 用户对象
     */
    suspend fun persistUserData(user: User?)
    
    /**
     * 保存认证令牌
     * @param token JWT令牌
     */
    suspend fun saveToken(token: String)
    
    /**
     * 获取认证令牌流
     * @return Flow<String?> 令牌数据流
     */
    fun getTokenFlow(): Flow<String?>
    
    /**
     * 获取用户数据流
     * @return Flow<User?> 用户数据流
     */
    fun getUserFlow(): Flow<User?>
    
    /**
     * 保存令牌和用户数据
     * @param token JWT令牌
     * @param user 用户对象
     */
    suspend fun saveAuthData(token: String, user: User?)
    
    /**
     * 从服务器获取最新的用户信息
     * @return Result<User> 用户信息结果
     */
    suspend fun fetchUserProfile(): Result<User>
    
    /**
     * 更新用户昵称
     * @param nickname 新的昵称
     * @return Result<User> 更新后的用户信息
     */
    suspend fun updateNickname(nickname: String): Result<User>
    
    /**
     * 更新用户头像
     * @param avatarBase64 Base64编码的头像图片数据
     * @return Result<User> 更新后的用户信息
     */
    suspend fun updateAvatar(avatarBase64: String): Result<User>
    
    /**
     * 退出登录
     * 调用退出登录接口并清除本地用户数据
     * @return Result<LogoutResponse> 退出登录结果
     */
    suspend fun logout(): Result<LogoutResponse>
    
    /**
     * 清除本地用户数据和令牌
     */
    suspend fun clearLocalUserData()
    
    /**
     * 删除账号
     * @return Result<Unit> 删除结果
     */
    suspend fun deleteAccount(): Result<Unit>
    
    /**
     * 切换历史会话上下文功能
     * @param enable 是否启用历史会话上下文
     * @return Result<Boolean> 设置结果，返回true表示开启，false表示关闭
     */
    suspend fun toggleHistoryContext(enable: Boolean): Result<Boolean>
    
    /**
     * 切换知识库功能
     * @param enable 是否启用知识库
     * @return Result<Boolean> 设置结果，返回true表示开启，false表示关闭
     */
    suspend fun toggleKnowledgeBase(enable: Boolean): Result<Boolean>
    
    /**
     * 获取当前语言设置
     * @return Result<LanguageResponse> 语言设置信息
     */
    suspend fun getCurrentLanguage(): Result<LanguageResponse>
    
    /**
     * 获取语言设置流
     * @return Flow<String> 语言代码流
     */
    fun getLanguageFlow(): Flow<String>
    
    /**
     * 更新语言设置
     * @param language 语言代码，支持的值：zh(中文)、en(英文)
     * @return Result<LanguageResponse> 更新后的语言设置
     */
    suspend fun updateLanguage(language: String): Result<LanguageResponse>
    
    /**
     * 获取可用的AI角色列表
     * @return Result<List<Role>> 角色列表
     */
    suspend fun getRoles(): Result<List<Role>>
    
    /**
     * 获取当前启用的角色ID
     * @return Flow<String> 角色ID流
     */
    fun getActiveRoleIdFlow(): Flow<String>
    
    /**
     * 获取当前启用的角色名称
     * @return Flow<String> 角色名称流
     */
    fun getActiveRoleNameFlow(): Flow<String>
    
    /**
     * 获取当前启用的角色名称（同步方法）
     * @return String? 角色名称，如果没有则返回null
     */
    fun getActiveRoleName(): String?
    
    /**
     * 检查用户是否已登录（同步方法）
     * 通过检查令牌是否存在来判断用户登录状态
     * @return Boolean 如果用户已登录返回true，否则返回false
     */
    fun isUserLoggedIn(): Boolean
    
    /**
     * 启用指定角色
     * @param roleId 角色ID
     * @return Result<EnableRoleResponse> 启用结果
     */
    suspend fun enableRole(roleId: String): Result<EnableRoleResponse>
}
