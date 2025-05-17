package com.myai.data.user

import android.content.Context
import android.util.Log
import com.myai.data.datastore.TokenDataStore
import com.myai.data.datastore.UserPreferences
import com.myai.data.model.LogoutResponse
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 用户信息管理工具类
 * 负责用户信息的获取和本地持久化
 */
class UserManager(private val authRepository: AuthRepository) {
    companion object {
        private const val TAG = "UserManager"
    }
    
    /**
     * 保存用户数据到持久化存储
     * @param context 上下文
     * @param user 用户对象
     */
    suspend fun persistUserData(context: Context, user: User?) = withContext(Dispatchers.IO) {
        Log.d(TAG, "保存用户信息: $user")
        
        user?.let {
            // 保存用户名
            it.name?.let { name -> 
                UserPreferences.saveUsername(context, name)
            }
            
            // 保存VIP状态
            UserPreferences.saveVipStatus(context, it.isVip)
            
            // 保存头像URL
            it.avatar?.let { avatarUrl ->
                UserPreferences.saveAvatarUrl(context, avatarUrl)
                Log.d(TAG, "保存头像URL: $avatarUrl")
            }
            
            Log.d(TAG, "用户数据保存成功")
        }
    }

    /**
     * 从服务器获取最新的用户信息
     * @param context 上下文
     * @return Result<User> 用户信息结果
     */
    suspend fun fetchUserProfile(context: Context): Result<User> = withContext(Dispatchers.IO) {
        try {
            val result = authRepository.getUserProfile()
            result.onSuccess { user ->
                // 获取成功后保存到本地
                persistUserData(context, user)
                Log.d(TAG, "用户信息获取并保存成功: ${user.name}")
            }.onFailure { exception ->
                Log.e(TAG, "获取用户信息失败", exception)
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "获取用户信息出现异常", e)
            Result.failure(e)
        }
    }
    
    /**
     * 退出登录
     * 调用退出登录接口并清除本地用户数据
     * @param context 上下文
     * @return Result<LogoutResponse> 退出登录结果
     */
    suspend fun logout(context: Context): Result<LogoutResponse> = withContext(Dispatchers.IO) {
        try {
            // 调用登出API
            val result = authRepository.logout()
            
            // 无论API调用成功与否，都清除本地数据
            clearLocalUserData(context)
            
            result.onSuccess { response ->
                Log.d(TAG, "登出成功: ${response.message}")
            }.onFailure { exception ->
                Log.e(TAG, "登出API调用失败", exception)
            }
            
            result
        } catch (e: Exception) {
            // 发生异常时也清除本地数据
            clearLocalUserData(context)
            Log.e(TAG, "登出过程发生异常", e)
            Result.failure(e)
        }
    }
    
    /**
     * 清除本地用户数据
     * @param context 上下文
     */
    private suspend fun clearLocalUserData(context: Context) = withContext(Dispatchers.IO) {
        try {
            // 清除用户偏好设置
            UserPreferences.clearUserData(context)
            
            // 清除token
            TokenDataStore.clearToken(context)
            
            Log.d(TAG, "本地用户数据已清除")
        } catch (e: Exception) {
            Log.e(TAG, "清除本地用户数据失败", e)
        }
    }
}
