package com.myai.data.repository

import com.myai.data.api.AuthApi
import com.myai.data.model.GoogleAuthRequest
import com.myai.data.model.LogoutResponse
import com.myai.data.model.RequestCodeRequest
import com.myai.data.model.RequestCodeResponse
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
}
