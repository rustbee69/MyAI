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
}
