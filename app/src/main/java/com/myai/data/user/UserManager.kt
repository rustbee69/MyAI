package com.myai.data.user

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myai.data.api.NetworkClient
import com.myai.data.datastore.UserPreferences
import com.myai.data.model.LogoutResponse
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * 用户信息管理实现类
 * 负责用户信息和令牌的获取与持久化
 */
class UserManagerImpl(
    private val authRepository: AuthRepository,
    private val context: Context
) : IUserManager {
    
    private val Context.dataStore by preferencesDataStore(name = DATASTORE_NAME)
    private val KEY_TOKEN = stringPreferencesKey("jwt_token")
    companion object {
        private const val TAG = "UserManager"
        private const val DATASTORE_NAME = "user_prefs"
    }
    
    /**
     * 保存用户数据到持久化存储
     * @param user 用户对象
     */
    override suspend fun persistUserData(user: User?): Unit = withContext(Dispatchers.IO) {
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
     * 保存认证令牌
     * @param token JWT令牌
     */
    override suspend fun saveToken(token: String): Unit = withContext(Dispatchers.IO) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_TOKEN] = token
            }
            // 更新NetworkClient中的令牌以用于后续请求
            NetworkClient.setToken(token)
            Log.d(TAG, "令牌保存成功")
        } catch (e: Exception) {
            Log.e(TAG, "保存令牌失败", e)
        }
    }
    
    /**
     * 获取认证令牌流
     * @return Flow<String?> 令牌数据流
     */
    override fun getTokenFlow(): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_TOKEN]
        }
        
    /**
     * 保存令牌和用户数据
     * @param token JWT令牌
     * @param user 用户对象
     */
    override suspend fun saveAuthData(token: String, user: User?): Unit = withContext(Dispatchers.IO) {
        try {
            // 保存令牌
            saveToken(token)
            
            // 保存用户数据
            persistUserData(user)
            
            Log.d(TAG, "用户认证数据保存成功")
        } catch (e: Exception) {
            Log.e(TAG, "保存用户认证数据失败", e)
        }
    }
    
    /**
     * 从服务器获取最新的用户信息
     * @return Result<User> 用户信息结果
     */
    override suspend fun fetchUserProfile(): Result<User> = withContext(Dispatchers.IO) {
        try {
            val result = authRepository.getUserProfile()
            result.onSuccess { user ->
                // 获取成功后保存到本地
                persistUserData(user)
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
     * @return Result<LogoutResponse> 退出登录结果
     */
    override suspend fun logout(): Result<LogoutResponse> = withContext(Dispatchers.IO) {
        try {
            // 调用登出API
            val result = authRepository.logout()
            
            // 无论API调用成功与否，都清除本地数据
            clearLocalUserData()
            
            result.onSuccess { response ->
                Log.d(TAG, "登出成功: ${response.message}")
            }.onFailure { exception ->
                Log.e(TAG, "登出API调用失败", exception)
            }
            
            result
        } catch (e: Exception) {
            // 发生异常时也清除本地数据
            clearLocalUserData()
            Log.e(TAG, "登出过程发生异常", e)
            Result.failure(e)
        }
    }
    
    /**
     * 清除本地用户数据和令牌
     */
    override suspend fun clearLocalUserData(): Unit = withContext(Dispatchers.IO) {
        try {
            // 清除用户偏好设置
            UserPreferences.clearUserData(context)
            
            // 清除token
            context.dataStore.edit { prefs ->
                prefs.remove(KEY_TOKEN)
            }
            
            // 清除NetworkClient中的令牌
            NetworkClient.setToken(null)
            
            Log.d(TAG, "本地用户数据已清除")
        } catch (e: Exception) {
            Log.e(TAG, "清除本地用户数据失败", e)
        }
    }
}
