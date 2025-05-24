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
}
