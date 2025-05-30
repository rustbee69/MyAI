package com.myai.data.api

import com.myai.data.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    @POST("auth/request-code")
    suspend fun requestCode(
        @Body request: RequestCodeRequest
    ): Response<RequestCodeResponse>

    @POST("auth/verify-login")
    suspend fun verifyLogin(
        @Body request: VerifyLoginRequest
    ): Response<VerifyLoginResponse>
    
    @POST("auth/firebase-login")
    suspend fun authenticateWithGoogle(
        @Body request: GoogleAuthRequest
    ): Response<VerifyLoginResponse>
    
    @GET("protected/user")
    suspend fun getUserProfile(): Response<UserProfileResponse>
    
    @POST("auth/logout")
    suspend fun logout(): Response<LogoutResponse>
    
    /**
     * 获取当前语言设置
     */
    @GET("protected/user/language")
    suspend fun getCurrentLanguage(): Response<LanguageResponse>
    
    /**
     * 更新语言设置
     */
    @POST("protected/user/language")
    suspend fun updateLanguage(
        @Body request: LanguageRequest
    ): Response<LanguageResponse>
    
    /**
     * 获取所有可用的AI角色列表
     */
    @GET("protected/roles")
    suspend fun getRoles(): Response<RolesResponse>
    
    /**
     * 切换用户默认角色
     */
    @POST("protected/user/enable-role")
    suspend fun enableRole(
        @Body request: EnableRoleRequest
    ): Response<EnableRoleResponse>
    
    /**
     * 更新用户昵称
     */
    @POST("protected/user/update-profile")
    suspend fun updateProfile(
        @Body request: UpdateProfileRequest
    ): Response<UpdateProfileResponse>
    
    /**
     * 更新用户头像
     */
    @POST("protected/user/update-avatar")
    suspend fun updateAvatar(
        @Body request: UpdateAvatarRequest
    ): Response<UpdateAvatarResponse>
    
    /**
     * 删除账户
     */
    @POST("protected/user/delete-account")
    suspend fun deleteAccount(): Response<DeleteAccountResponse>
    
    /**
     * 切换历史会话上下文功能
     */
    @POST("protected/user/toggle-history-context")
    suspend fun toggleHistoryContext(
        @Body request: ToggleHistoryContextRequest
    ): Response<ToggleHistoryContextResponse>
    
    /**
     * 切换知识库功能
     */
    @POST("protected/user/toggle-knowledge-base")
    suspend fun toggleKnowledgeBase(
        @Body request: ToggleKnowledgeBaseRequest
    ): Response<ToggleKnowledgeBaseResponse>
}
