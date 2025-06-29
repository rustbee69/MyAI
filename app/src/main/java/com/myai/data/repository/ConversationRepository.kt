package com.myai.data.repository

import android.util.Log
import com.myai.data.api.ConversationApi
import com.myai.data.model.Conversation
import com.myai.data.model.CreateConversationRequest
import com.myai.data.model.GreetingResponse
import com.myai.data.model.Message
import com.myai.data.model.MessageEvent
import com.myai.data.model.SendMessageRequest
import com.myai.network.OkHttpSSEClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ConversationRepository(
    private val conversationApi: ConversationApi,
    private val okHttpSSEClient: OkHttpSSEClient
) {
    
    private val TAG = "ConversationRepository"
    
    /**
     * 创建新的会话
     *
     * @param title 会话标题
     * @return 创建的会话
     */
    suspend fun createConversation(title: String): Result<Conversation> =
        withContext(Dispatchers.IO) {
            try {
                val request = CreateConversationRequest(title)
                val response = conversationApi.createConversation(request)
                
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        Result.success(body.conversation)
                    } else {
                        Result.failure(Exception("Failed to create conversation: ${response.message()}"))
                    }
                } else {
                    Result.failure(Exception("Failed to create conversation: ${response.code()} ${response.message()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    /**
     * 获取会话列表
     *
     * @param limit 每页数量
     * @param offset 偏移量
     * @return 会话列表
     */
    suspend fun getConversations(limit: Int = 10, offset: Int = 0): Result<List<Conversation>> =
        withContext(Dispatchers.IO) {
            try {
                val response = conversationApi.getConversations(limit, offset)
                
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        Result.success(body.conversations)
                    } else {
                        Result.failure(Exception("Empty response body"))
                    }
                } else {
                    Result.failure(Exception("Failed to get conversations: ${response.code()} ${response.message()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    /**
     * 获取会话消息历史
     *
     * @param conversationId 会话ID
     * @param limit 每页数量
     * @param before 获取指定消息ID之前的消息
     * @return 消息列表和是否还有更多消息
     */
    suspend fun getMessages(
        conversationId: String,
        limit: Int = 50,
        before: String? = null
    ): Result<Pair<List<Message>, Boolean>> = withContext(Dispatchers.IO) {
        try {
            val response = conversationApi.getMessages(conversationId, limit, before)
            
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    // 将API消息转换为应用消息模型
                    val messages = body.messages.map { it.toMessage() }
                    Result.success(Pair(messages, body.hasMore))
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                Result.failure(Exception("Failed to get messages: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 发送消息并获取流式响应（EventSource版本 - 真正的实时SSE）
     * 使用okhttp-eventsource库实现真正的实时SSE，无缓冲延迟
     *
     * @param conversationId 会话ID
     * @param content 消息内容
     * @param contentTypes 内容类型列表
     * @param isWorkingMode 是否工作模式
     * @param isThinkDeepMode 是否深度思考模式
     * @param isSearchMode 是否搜索模式
     * @param streamOutput 是否流式输出
     * @param useFastModel 是否使用快速模型（语音通话场景）
     * @return 消息事件流
     */
    suspend fun sendMessageWithEventSource(
        conversationId: String,
        content: String,
        contentTypes: List<String>? = null,
        isWorkingMode: Boolean = false,
        isThinkDeepMode: Boolean = false,
        isSearchMode: Boolean = false,
        streamOutput: Boolean = true,
        useFastModel: Boolean = false,
    ): Flow<MessageEvent> {
        val request = SendMessageRequest(
            content = content,
            contentTypes = contentTypes,
            isWorkingMode = isWorkingMode,
            isThinkDeepMode = isThinkDeepMode,
            isSearchMode = isSearchMode,
            streamOutput = streamOutput,
            useFastModel = useFastModel,
        )
        
        return okHttpSSEClient.sendMessage(conversationId, request)
    }
    
    /**
     * 获取问候语列表
     *
     * @return 问候语列表
     */
    suspend fun getGreetings(): Result<GreetingResponse> = withContext(Dispatchers.IO) {
        try {
            val response = conversationApi.getGreetings()
            
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Result.success(body)
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                Result.failure(Exception("Failed to get greetings: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * 取消正在生成的AI消息响应
     *
     * @param conversationId 会话 ID
     * @return 取消结果
     */
    suspend fun cancelMessageGeneration(conversationId: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val response = conversationApi.cancelMessageGeneration(conversationId)
                
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        Log.d(TAG, "成功取消消息生成: ${body.message}")
                        Result.success(true)
                    } else {
                        Result.failure(Exception("Failed to cancel message generation: ${response.message()}"))
                    }
                } else {
                    Result.failure(Exception("Failed to cancel message generation: ${response.code()} ${response.message()}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "取消消息生成异常", e)
                Result.failure(e)
            }
        }
}

