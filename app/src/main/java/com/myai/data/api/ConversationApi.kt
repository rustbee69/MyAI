package com.myai.data.api

import com.myai.data.model.CancelMessageResponse
import com.myai.data.model.ConversationListResponse
import com.myai.data.model.CreateConversationRequest
import com.myai.data.model.CreateConversationResponse
import com.myai.data.model.GreetingResponse
import com.myai.data.model.MessageListResponse
import com.myai.data.model.SendMessageRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ConversationApi {
    /**
     * 创建新会话
     */
    @POST("conversations")
    suspend fun createConversation(
        @Body request: CreateConversationRequest
    ): Response<CreateConversationResponse>

    /**
     * 发送消息（流式响应）
     */
    @Streaming
    @POST("conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body request: SendMessageRequest
    ): Response<ResponseBody>
    
    /**
     * 获取会话列表
     */
    @GET("conversations")
    suspend fun getConversations(
        @Query("limit") limit: Int? = 10,
        @Query("offset") offset: Int? = 0
    ): Response<ConversationListResponse>
    
    /**
     * 获取会话消息历史
     */
    @GET("conversations/{id}/messages")
    suspend fun getMessages(
        @Path("id") conversationId: String,
        @Query("limit") limit: Int? = 50,
        @Query("before") before: String? = null
    ): Response<MessageListResponse>
    
    /**
     * 获取问候语列表
     */
    @GET("greetings")
    suspend fun getGreetings(): Response<GreetingResponse>
    
    /**
     * 取消正在生成的AI消息响应
     */
    @POST("conversations/{id}/messages/cancel")
    suspend fun cancelMessageGeneration(
        @Path("id") conversationId: String
    ): Response<CancelMessageResponse>
}
