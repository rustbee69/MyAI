package com.myai.data.repository

import com.myai.data.api.AuthApi
import com.myai.data.model.DeleteAccountResponse
import com.myai.data.model.EnableRoleRequest
import com.myai.data.model.EnableRoleResponse
import com.myai.data.model.GoogleAuthRequest
import com.myai.data.model.LanguageRequest
import com.myai.data.model.LanguageResponse
import com.myai.data.model.LogoutResponse
import com.myai.data.model.Role
import com.myai.data.model.RequestCodeRequest
import com.myai.data.model.RequestCodeResponse
import com.myai.data.model.ToggleHistoryContextRequest
import com.myai.data.model.ToggleHistoryContextResponse
import com.myai.data.model.ToggleKnowledgeBaseRequest
import com.myai.data.model.ToggleKnowledgeBaseResponse
import com.myai.data.model.UpdateAvatarRequest
import com.myai.data.model.UpdateProfileRequest
import com.myai.data.model.User
import com.myai.data.model.VerifyLoginRequest
import com.myai.data.model.VerifyLoginResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepository(private val authApi: AuthApi) {
    
    suspend fun requestCode(email: String): Result<RequestCodeResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.requestCode(RequestCodeRequest(email))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun verifyLogin(email: String, code: String): Result<VerifyLoginResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.verifyLogin(VerifyLoginRequest(email, code))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getUserProfile(): Result<User> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.getUserProfile()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.user)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 使用Google ID Token进行身份验证
     * @param idToken Firebase ID Token
     * @return Result<VerifyLoginResponse> 登录结果
     */
    suspend fun authenticateWithGoogle(idToken: String): Result<VerifyLoginResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.authenticateWithGoogle(GoogleAuthRequest(idToken))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 退出登录
     * @return Result<LogoutResponse> 登出结果
     */
    suspend fun logout(): Result<LogoutResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.logout()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 更新用户昵称
     * @param nickname 新的昵称
     * @return Result<User> 更新后的用户信息
     */
    suspend fun updateProfile(nickname: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.updateProfile(UpdateProfileRequest(nickname))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.user)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 更新用户头像
     * @param avatarBase64 Base64编码的头像图片数据
     * @return Result<User> 更新后的用户信息
     */
    suspend fun updateAvatar(avatarBase64: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.updateAvatar(UpdateAvatarRequest(avatarBase64))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.user)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 删除当前用户账户
     * @return Result<DeleteAccountResponse> 删除账户的结果
     */
    suspend fun deleteAccount(): Result<DeleteAccountResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.deleteAccount()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 切换历史会话上下文功能
     * @param enable 是否启用历史会话上下文
     * @return Result<ToggleHistoryContextResponse> 开关状态响应
     */
    suspend fun toggleHistoryContext(enable: Boolean): Result<ToggleHistoryContextResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.toggleHistoryContext(ToggleHistoryContextRequest(enable))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 切换知识库功能
     * @param enable 是否启用知识库
     * @return Result<ToggleKnowledgeBaseResponse> 开关状态响应
     */
    suspend fun toggleKnowledgeBase(enable: Boolean): Result<ToggleKnowledgeBaseResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.toggleKnowledgeBase(ToggleKnowledgeBaseRequest(enable))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 获取当前语言设置
     * @return Result<LanguageResponse> 语言设置信息
     */
    suspend fun getCurrentLanguage(): Result<LanguageResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.getCurrentLanguage()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 更新语言设置
     * @param language 语言代码，支持的值：zh(中文)、en(英文)
     * @return Result<LanguageResponse> 更新后的语言设置
     */
    suspend fun updateLanguage(language: String): Result<LanguageResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.updateLanguage(LanguageRequest(language))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 获取所有可用的AI角色列表
     * @return Result<List<Role>> 角色列表
     */
    suspend fun getRoles(): Result<List<Role>> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.getRoles()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.roles)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 切换用户默认角色
     * @param roleId 角色ID
     * @return Result<EnableRoleResponse> 切换结果
     */
    suspend fun enableRole(roleId: String): Result<EnableRoleResponse> = withContext(Dispatchers.IO) {
        try {
            val response = authApi.enableRole(EnableRoleRequest(roleId))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Unknown error"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
