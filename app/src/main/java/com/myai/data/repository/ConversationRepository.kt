package com.myai.data.repository

import android.util.Log
import com.google.gson.Gson
import com.myai.data.api.ConversationApi
import com.myai.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import okio.buffer
import okio.source

class ConversationRepository(private val conversationApi: ConversationApi) {
    
    private val TAG = "ConversationRepository"
    private val gson = Gson()
    
    /**
     * 创建新的会话
     * 
     * @param title 会话标题
     * @return 创建的会话
     */
    suspend fun createConversation(title: String): Result<Conversation> = withContext(Dispatchers.IO) {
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
    suspend fun getConversations(limit: Int = 10, offset: Int = 0): Result<List<Conversation>> = withContext(Dispatchers.IO) {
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
    suspend fun getMessages(conversationId: String, limit: Int = 50, before: String? = null): Result<Pair<List<Message>, Boolean>> = withContext(Dispatchers.IO) {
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
     * 发送消息并接收流式响应
     */
    suspend fun sendMessage(
        conversationId: String, 
        content: String,
        documentIds: List<String>? = null
    ): Flow<MessageEvent> = flow {
        try {
            val request = SendMessageRequest(content, documentIds)
            val response = conversationApi.sendMessage(conversationId, request)
            
            if (response.isSuccessful && response.body() != null) {
                val responseBody = response.body()!!
                val source = responseBody.byteStream().source().buffer()
                
                // 处理流式响应
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: continue
                    if (!line.startsWith("data:")) continue
                    
                    val eventType = when {
                        line.contains("user_message") -> MessageEventType.USER_MESSAGE
                        line.contains("assistant_message_start") -> MessageEventType.ASSISTANT_MESSAGE_START
                        line.contains("assistant_message_delta") -> MessageEventType.ASSISTANT_MESSAGE_DELTA
                        line.contains("assistant_message_complete") -> MessageEventType.ASSISTANT_MESSAGE_COMPLETE
                        else -> null
                    } ?: continue
                    
                    val jsonData = line.substringAfter("data:").trim()
                    val event = parseEventData(eventType, jsonData)
                    emit(event)
                }
            } else {
                emit(MessageEvent(
                    type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                    content = "发送消息失败：${response.errorBody()?.string() ?: "网络错误"}"
                ))
            }
        } catch (e: Exception) {
            Log.e(TAG, "发送消息异常", e)
            emit(MessageEvent(
                type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                content = "发送消息异常：${e.message}"
            ))
        }
    }
    
    private fun parseEventData(type: MessageEventType, jsonData: String): MessageEvent {
        return try {
            when (type) {
                MessageEventType.USER_MESSAGE -> {
                    val data = gson.fromJson(jsonData, UserMessageData::class.java)
                    MessageEvent(
                        type = type,
                        id = data.id,
                        role = MessageRole.USER,
                        content = data.content
                    )
                }
                MessageEventType.ASSISTANT_MESSAGE_START -> {
                    val data = gson.fromJson(jsonData, AssistantMessageStartData::class.java)
                    MessageEvent(
                        type = type,
                        id = data.id,
                        role = MessageRole.ASSISTANT
                    )
                }
                MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                    val data = gson.fromJson(jsonData, AssistantMessageDeltaData::class.java)
                    MessageEvent(
                        type = type,
                        content = data.content
                    )
                }
                MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
                    val data = gson.fromJson(jsonData, AssistantMessageCompleteData::class.java)
                    MessageEvent(
                        type = type,
                        id = data.id,
                        role = MessageRole.ASSISTANT,
                        content = data.content
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "解析事件数据异常", e)
            MessageEvent(type = type)
        }
    }
}

// 为解析事件数据定义的内部类
private data class UserMessageData(val id: String, val role: String, val content: String)
private data class AssistantMessageStartData(val id: String, val role: String)
private data class AssistantMessageDeltaData(val content: String)
private data class AssistantMessageCompleteData(val id: String, val role: String, val content: String)
