package com.myai.data.repository

import android.util.Log
import com.google.gson.Gson
import com.myai.data.api.ConversationApi
import com.myai.data.model.*
import com.myai.data.model.GreetingResponse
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
     * 
     * @param conversationId 会话 ID
     * @param content 消息内容
     * @param contentTypes 内容类型过滤，可选值：["file", "text", "image"]
     * @param isWorkingMode 工作模式开关
     * @param isThinkDeepMode 深度思考模式开关
     * @param isSearchMode 搜索模式开关
     * @return 消息事件流
     */
    suspend fun sendMessage(
        conversationId: String, 
        content: String,
        contentTypes: List<String>? = null,
        isWorkingMode: Boolean = false,
        isThinkDeepMode: Boolean = false,
        isSearchMode: Boolean = false
    ): Flow<MessageEvent> = flow {
        try {
            // 使用新的API格式请求
            val request = SendMessageRequest(
                content = content,
                contentTypes = contentTypes,
                isWorkingMode = isWorkingMode,
                isThinkDeepMode = isThinkDeepMode,
                isSearchMode = isSearchMode
            )
            val response = conversationApi.sendMessage(conversationId, request)
            
            if (response.isSuccessful && response.body() != null) {
                val responseBody = response.body()!!
                val source = responseBody.byteStream().source().buffer()
                val userMessageEvent = MessageEvent(
                    type = MessageEventType.USER_MESSAGE,
                    role = MessageRole.USER,
                    content = content
                )
                emit(userMessageEvent)
                
                var assistantContent = ""
                var thinkingContent = ""
                var messageId: String? = null
                var isFirstChunk = true
                
                // 处理流式响应
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: continue
                    if (!line.startsWith("data:")) continue
                    
                    // 检测是否是最后一条数据
                    if (line.trim() == "data: [DONE]") {
                        Log.d(TAG, "收到流式响应结束标记: $line")
                        
                        // 发送助手回复完成事件
                        if (messageId != null && (assistantContent.isNotEmpty() || thinkingContent.isNotEmpty())) {
                            emit(MessageEvent(
                                type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                                id = messageId,
                                role = MessageRole.ASSISTANT,
                                content = assistantContent,
                                thinkingContent = if (thinkingContent.isNotEmpty()) thinkingContent else null
                            ))
                        }
                        
                        // 发送最终完成事件
                        emit(MessageEvent(
                            type = MessageEventType.DONE
                        ))
                        break  // 收到结束标记后退出循环
                    }
                    
                    val jsonData = line.substringAfter("data:").trim()
                    try {
                        // 首先尝试解析思考模式响应
                        val thinkingResponse = try {
                            gson.fromJson(jsonData, ThinkingModeStreamResponse::class.java)
                        } catch (e: Exception) {
                            null
                        }
                        
                        if (thinkingResponse?.thinking_mode != null) {
                            // 处理思考模式响应
                            val thinkingMode = thinkingResponse.thinking_mode
                            
                            // 从首个消息块获取ID
                            if (isFirstChunk) {
                                messageId = thinkingResponse.id
                                isFirstChunk = false
                            }
                            
                            when (thinkingMode.status) {
                                "thinking_start" -> {
                                    Log.d(TAG, "思考开始")
                                    emit(MessageEvent(
                                        type = MessageEventType.THINKING_START,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT
                                    ))
                                }
                                "thinking" -> {
                                    val contentDelta = thinkingResponse.choices?.firstOrNull()?.delta?.content
                                    if (!contentDelta.isNullOrEmpty()) {
                                        thinkingContent += contentDelta
                                        Log.d(TAG, "思考内容增量: ${contentDelta.length} 字符")
                                        emit(MessageEvent(
                                            type = MessageEventType.THINKING_DELTA,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT,
                                            thinkingContent = contentDelta
                                        ))
                                    }
                                }
                                "thinking_end" -> {
                                    Log.d(TAG, "思考结束")
                                    emit(MessageEvent(
                                        type = MessageEventType.THINKING_END,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT
                                    ))
                                }
                                "answer" -> {
                                    // 开始正常回答，发送助手回复开始事件
                                    if (assistantContent.isEmpty()) {
                                        emit(MessageEvent(
                                            type = MessageEventType.ASSISTANT_MESSAGE_START,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT
                                        ))
                                    }
                                    
                                    // 如果answer状态下有content delta，也要处理
                                    val contentDelta = thinkingResponse.choices?.firstOrNull()?.delta?.content
                                    if (!contentDelta.isNullOrEmpty()) {
                                        assistantContent += contentDelta
                                        emit(MessageEvent(
                                            type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT,
                                            content = contentDelta
                                        ))
                                    }
                                }
                            }
                        } else {
                            // 处理常规OpenAI响应
                            val streamResponse = gson.fromJson(jsonData, OpenAIStreamResponse::class.java)
                            
                            // 从首个消息块获取ID
                            if (isFirstChunk) {
                                messageId = streamResponse.id
                                // 发送助手回复开始事件
                                emit(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_START,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT
                                ))
                                isFirstChunk = false
                            }
                            
                            // 获取内容增量
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                assistantContent += contentDelta
                                // 发送增量更新事件
                                val deltaEvent = MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    content = contentDelta
                                )
                                Log.d(TAG, "发送增量更新事件: id=$messageId, 内容长度=${contentDelta.length}")
                                emit(deltaEvent)
                            }
                            
                            // 检查是否完成
                            val finishReason = streamResponse.choices.firstOrNull()?.finish_reason
                            if (finishReason != null) {
                                // 发送助手回复完成事件
                                emit(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    content = assistantContent,
                                    thinkingContent = if (thinkingContent.isNotEmpty()) thinkingContent else null
                                ))
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "解析SSE流式数据异常", e)
                    }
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
    suspend fun cancelMessageGeneration(conversationId: String): Result<Boolean> = withContext(Dispatchers.IO) {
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

