package com.myai.data.user

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.myai.data.api.NetworkClient
import com.myai.data.datastore.UserPreferences
import com.myai.data.model.EnableRoleResponse
import com.myai.data.model.LanguageResponse
import com.myai.data.model.LogoutResponse
import com.myai.data.model.Role
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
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
    
    // 用户数据流，作为观察者模式的数据源
    private val _userData = MutableStateFlow<User?>(null)
    private val userData: StateFlow<User?> = _userData.asStateFlow()
    
    companion object {
        private const val TAG = "UserManager"
        private const val DATASTORE_NAME = "user_prefs"
    }
    
    init {
        // 在初始化时尝试从本地读取用户数据
        initUserFromPreferences()
    }
    
    /**
     * 启动时从本地偏好设置初始化用户数据对象
     * 在初始化时调用，启动协程从 DataStore 读取数据
     */
    private fun initUserFromPreferences() {
        GlobalScope.launch {
            try {
                buildUserFromPreferences()
            } catch (e: Exception) {
                Log.e(TAG, "从本地偏好设置加载用户数据失败", e)
            }
        }
    }
    
    /**
     * 从本地DataStore中读取用户数据并构建用户对象
     */
    private suspend fun buildUserFromPreferences() {
        try {
            // 使用流式数据从 DataStore 读取值
            val username = UserPreferences.getUsernameFlow(context).first()
            val isVip = UserPreferences.getVipStatusFlow(context).first()
            val avatarUrl = UserPreferences.getAvatarUrlFlow(context).first()
            val email = UserPreferences.getEmailFlow(context).first() ?: ""
            val enableHistoryContext = UserPreferences.getEnableHistoryContextFlow(context).first()
            val enableKnowledgeBase = UserPreferences.getEnableKnowledgeBaseFlow(context).first()
            
            // 使用从 DataStore 获取的值创建用户对象
            val user = User(
                id = "",  // 我们无法从本地存储中获取ID，但这通常不是问题
                name = username,
                email = email,  // 从 DataStore 获取邮箱
                nickname = null, // 没有存储昵称，使用默认值
                avatar = avatarUrl,
                isVip = isVip,
                vipExpiryDate = null,  // 如果你在UserPreferences中有存储这个值，则可以获取
                enableHistoryContext = enableHistoryContext,
                enableKnowledgeBase = enableKnowledgeBase
            )
            
            // 更新用户数据流
            _userData.value = user
            Log.d(TAG, "从 DataStore 加载用户数据成功: 用户名=$username, 头像=$avatarUrl, VIP=$isVip, 邮箱=$email, "
                + "开启历史对话作为知识库=$enableHistoryContext, 开启知识库=$enableKnowledgeBase")
        } catch (e: Exception) {
            Log.e(TAG, "从 DataStore 加载用户数据失败", e)
        }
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
            
            // 保存邮箱
            UserPreferences.saveEmail(context, it.email)
            Log.d(TAG, "保存邮箱: ${it.email}")
            
            // 保存知识库设置
            UserPreferences.saveEnableKnowledgeBase(context, it.enableKnowledgeBase == true)
            Log.d(TAG, "保存开启知识库设置: ${it.enableKnowledgeBase}")
            
            // 保存历史对话作为知识库设置
            UserPreferences.saveEnableHistoryContext(context, it.enableHistoryContext == true)
            Log.d(TAG, "保存开启历史对话作为知识库设置: ${it.enableHistoryContext}")
            
            // 更新内存中的用户数据流
            _userData.value = it
            Log.d(TAG, "更新了用户数据流: 用户名=${it.name}, 头像=${it.avatar}")
            
            Log.d(TAG, "用户数据保存成功")
        }
    }
    
    /**
     * 获取用户数据流
     * @return Flow<User?> 用户数据流
     */
    override fun getUserFlow(): Flow<User?> = userData
    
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
     * 更新用户昵称
     * @param nickname 新的昵称
     * @return Result<User> 更新后的用户信息
     */
    override suspend fun updateNickname(nickname: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val result = authRepository.updateProfile(nickname)
            result.onSuccess { user ->
                // 获取成功后保存到本地
                persistUserData(user)
                Log.d(TAG, "昵称更新成功: $nickname")
            }.onFailure { exception ->
                Log.e(TAG, "更新昵称失败", exception)
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "更新昵称出现异常", e)
            Result.failure(e)
        }
    }
    
    /**
     * 更新用户头像
     * @param avatarBase64 Base64编码的头像图片数据
     * @return Result<User> 更新后的用户信息
     */
    override suspend fun updateAvatar(avatarBase64: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val result = authRepository.updateAvatar(avatarBase64)
            result.onSuccess { user ->
                // 获取成功后保存到本地
                persistUserData(user)
                Log.d(TAG, "头像更新成功")
            }.onFailure { exception ->
                Log.e(TAG, "更新头像失败", exception)
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "更新头像出现异常", e)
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
            
            // 清除内存中的用户数据
            _userData.value = null
            
            Log.d(TAG, "本地用户数据已清除")
        } catch (e: Exception) {
            Log.e(TAG, "清除本地用户数据失败", e)
        }
    }
    
    /**
     * 删除账号
     * @return Result<Unit> 删除结果
     */
    override suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用删除账号API")
            val result = authRepository.deleteAccount()
            
            result.onSuccess { response -> 
                if (response.success) {
                    // 删除成功后清除本地数据
                    clearLocalUserData()
                    Log.d(TAG, "账号删除成功: ${response.message}")
                    return@withContext Result.success(Unit)
                } else {
                    // 返回成功但API操作失败
                    Log.e(TAG, "账号删除失败: ${response.message}")
                    return@withContext Result.failure(Exception(response.message))
                }
            }.onFailure { exception ->
                Log.e(TAG, "删除账号API调用失败", exception)
                return@withContext Result.failure(exception)
            }
            
            // 如果上面的onSuccess或onFailure没有返回，这里提供默认返回值
            Result.failure(Exception("delete account error"))
        } catch (e: Exception) {
            Log.e(TAG, "删除账号出现异常", e)
            Result.failure(e)
        }
    }
    
    /**
     * 切换历史会话上下文功能
     * @param enable 是否启用历史会话上下文
     * @return Result<Boolean> 设置结果，返回true表示开启，false表示关闭
     */
    override suspend fun toggleHistoryContext(enable: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用切换历史会话上下文API: enable=$enable")
            val result = authRepository.toggleHistoryContext(enable)
            
            result.onSuccess { response ->
                // 获取成功后更新本地用户数据
                val currentUser = _userData.value
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(enableHistoryContext = response.enableHistoryContext)
                    persistUserData(updatedUser)
                    Log.d(TAG, "历史会话上下文功能更新成功: ${response.enableHistoryContext}")
                }
                // 返回开关状态
                return@withContext Result.success(response.enableHistoryContext)
            }.onFailure { exception ->
                Log.e(TAG, "切换历史会话上下文失败", exception)
            }
            
            return@withContext Result.failure(Exception("切换历史会话上下文失败"))
        } catch (e: Exception) {
            Log.e(TAG, "切换历史会话上下文出现异常", e)
            return@withContext Result.failure(e)
        }
    }
    
    /**
     * 切换知识库功能
     * @param enable 是否启用知识库
     * @return Result<Boolean> 设置结果，返回true表示开启，false表示关闭
     */
    override suspend fun toggleKnowledgeBase(enable: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用切换知识库API: enable=$enable")
            val result = authRepository.toggleKnowledgeBase(enable)
            
            result.onSuccess { response ->
                // 获取成功后更新本地用户数据
                val currentUser = _userData.value
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(enableKnowledgeBase = response.enableKnowledgeBase)
                    persistUserData(updatedUser)
                    Log.d(TAG, "知识库功能更新成功: ${response.enableKnowledgeBase}")
                }
                // 返回开关状态
                return@withContext Result.success(response.enableKnowledgeBase)
            }.onFailure { exception ->
                Log.e(TAG, "切换知识库失败", exception)
            }
            
            return@withContext Result.failure(Exception("切换知识库失败"))
        } catch (e: Exception) {
            Log.e(TAG, "切换知识库出现异常", e)
            return@withContext Result.failure(e)
        }
    }
    
    /**
     * 获取当前语言设置
     * @return Result<LanguageResponse> 语言设置信息
     */
    override suspend fun getCurrentLanguage(): Result<LanguageResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用获取语言设置API")
            val result = authRepository.getCurrentLanguage()
            
            result.onSuccess { langResponse ->
                // 将语言设置保存到本地
                UserPreferences.saveLanguage(context, langResponse.language)
                Log.d(TAG, "获取语言设置成功: ${langResponse.language}")
            }.onFailure { exception ->
                Log.e(TAG, "获取语言设置失败", exception)
            }
            
            return@withContext result
        } catch (e: Exception) {
            Log.e(TAG, "获取语言设置出现异常", e)
            return@withContext Result.failure(e)
        }
    }
    
    /**
     * 获取语言设置流
     * @return Flow<String> 语言代码流
     */
    override fun getLanguageFlow(): Flow<String> = UserPreferences.getLanguageFlow(context)
    
    /**
     * 更新语言设置
     * @param language 语言代码，支持的值：zh(中文)、en(英文)
     * @return Result<LanguageResponse> 更新后的语言设置
     */
    override suspend fun updateLanguage(language: String): Result<LanguageResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用更新语言设置API: language=$language")
            val result = authRepository.updateLanguage(language)
            
            result.onSuccess { langResponse ->
                // 语言设置更新成功后保存到本地
                UserPreferences.saveLanguage(context, langResponse.language)
                Log.d(TAG, "语言设置更新成功: ${langResponse.language}")
            }.onFailure { exception ->
                Log.e(TAG, "更新语言设置失败", exception)
            }
            
            return@withContext result
        } catch (e: Exception) {
            Log.e(TAG, "更新语言设置出现异常", e)
            return@withContext Result.failure(e)
        }
    }
    
    /**
     * 获取可用的AI角色列表
     * @return Result<List<Role>> 角色列表
     */
    override suspend fun getRoles(): Result<List<Role>> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用获取角色列表API")
            val result = authRepository.getRoles()
            
            result.onSuccess { roles ->
                Log.d(TAG, "获取角色列表成功，共 ${roles.size} 个角色")
                
                // 检查当前激活角色
                val activeRole = roles.find { it.isEnabled }
                activeRole?.let {
                    UserPreferences.saveActiveRoleId(context, it.id)
                    UserPreferences.saveActiveRoleName(context, it.name)
                    Log.d(TAG, "当前激活角色: ${it.name}")
                }
            }.onFailure { exception ->
                Log.e(TAG, "获取角色列表失败", exception)
            }
            
            return@withContext result
        } catch (e: Exception) {
            Log.e(TAG, "获取角色列表出现异常", e)
            return@withContext Result.failure(e)
        }
    }
    
    /**
     * 获取当前启用的角色ID
     * @return Flow<String> 角色ID流
     */
    override fun getActiveRoleIdFlow(): Flow<String> = UserPreferences.getActiveRoleIdFlow(context)
    
    /**
     * 获取当前启用的角色名称
     * @return Flow<String> 角色名称流
     */
    override fun getActiveRoleNameFlow(): Flow<String> = UserPreferences.getActiveRoleNameFlow(context)
    
    /**
     * 获取当前启用的角色名称（同步方法）
     * @return String? 角色名称，如果没有则返回null
     */
    override fun getActiveRoleName(): String? {
        return runBlocking {
            try {
                val roleName = UserPreferences.getActiveRoleNameFlow(context).first()
                roleName.ifEmpty { "" }
            } catch (e: Exception) {
                Log.e(TAG, "获取当前激活角色名称失败", e)
                ""
            }
        }
    }
    
    /**
     * 检查用户是否已登录（同步方法）
     * 通过检查令牌是否存在来判断用户登录状态
     * @return Boolean 如果用户已登录返回true，否则返回false
     */
    override fun isUserLoggedIn(): Boolean {
        return runBlocking {
            try {
                val token = getTokenFlow().first()
                // 如果令牌存在且非空，则认为用户已登录
                !token.isNullOrEmpty()
            } catch (e: Exception) {
                Log.e(TAG, "检查用户登录状态失败", e)
                false // 出现异常时安全返回false
            }
        }
    }
    
    /**
     * 启用指定角色
     * @param roleId 角色ID
     * @return Result<EnableRoleResponse> 启用结果
     */
    override suspend fun enableRole(roleId: String): Result<EnableRoleResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "调用启用角色API: roleId=$roleId")
            val result = authRepository.enableRole(roleId)
            
            result.onSuccess { response ->
                // 成功切换角色后保存到本地
                UserPreferences.saveActiveRoleId(context, response.role.id)
                UserPreferences.saveActiveRoleName(context, response.role.name)
                Log.d(TAG, "角色启用成功: ${response.role.name}")
            }.onFailure { exception ->
                Log.e(TAG, "启用角色失败", exception)
            }
            
            return@withContext result
        } catch (e: Exception) {
            Log.e(TAG, "启用角色出现异常", e)
            return@withContext Result.failure(e)
        }
    }
}
