package com.myai.data.user

import com.myai.data.model.LogoutResponse
import com.myai.data.model.User
import kotlinx.coroutines.flow.Flow

/**
 * 用户管理接口，定义用户数据与令牌的操作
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
     * 退出登录
     * 调用退出登录接口并清除本地用户数据
     * @return Result<LogoutResponse> 退出登录结果
     */
    suspend fun logout(): Result<LogoutResponse>
    
    /**
     * 清除本地用户数据和令牌
     */
    suspend fun clearLocalUserData()
}
