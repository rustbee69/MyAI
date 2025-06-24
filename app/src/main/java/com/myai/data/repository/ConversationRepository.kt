package com.myai.data.repository

import android.util.Log
import com.google.gson.Gson
import com.myai.data.api.ConversationApi
import com.myai.data.model.Conversation
import com.myai.data.model.CreateConversationRequest
import com.myai.data.model.GreetingResponse
import com.myai.data.model.Message
import com.myai.data.model.MessageEvent
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.model.OpenAIStreamResponse
import com.myai.data.model.SendMessageRequest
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
     * 分段打印长日志，避免被Logcat截断
     * Android Logcat单条日志限制约4000字符，超长内容会被截断
     */
    private fun logLongMessage(tag: String, message: String, maxLength: Int = 3000) {
        if (message.length <= maxLength) {
            Log.d(tag, message)
            return
        }
        
        // 分段打印
        var remaining = message
        var partIndex = 1
        while (remaining.isNotEmpty()) {
            val chunk = if (remaining.length > maxLength) {
                remaining.substring(0, maxLength)
            } else {
                remaining
            }
            
            Log.d(tag, "[$partIndex/${(message.length / maxLength) + 1}] $chunk")
            
            remaining = if (remaining.length > maxLength) {
                remaining.substring(maxLength)
            } else {
                ""
            }
            partIndex++
        }
    }
    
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
                    
                    // 打印原始响应行（分段处理长日志）
                    logLongMessage(TAG, "收到SSE数据: $line")
                    
                    // 检测是否是最后一条数据
                    if (line.trim() == "data: [DONE]") {
                        Log.d(TAG, "收到流式响应结束标记")
                        
                        // 发送助手回复完成事件
                        if (messageId != null && (assistantContent.isNotEmpty() || thinkingContent.isNotEmpty())) {
                            logLongMessage(
                                TAG,
                                "发送ASSISTANT_MESSAGE_COMPLETE事件: 消息ID=$messageId"
                            )
                            logLongMessage(TAG, "回答内容长度=${assistantContent.length}")
                            logLongMessage(TAG, "思考内容长度=${thinkingContent.length}")
                            if (assistantContent.isNotEmpty()) {
                                logLongMessage(TAG, "最终回答内容: \"$assistantContent\"")
                            }
                            if (thinkingContent.isNotEmpty()) {
                                logLongMessage(TAG, "最终思考内容: \"$thinkingContent\"")
                            }
                            emit(
                                MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    content = assistantContent,
                                    thinkingContent = if (thinkingContent.isNotEmpty()) thinkingContent else null
                                )
                            )
                        }
                        
                        // 发送最终完成事件
                        Log.d(TAG, "发送DONE事件，流式响应处理完成")
                        emit(
                            MessageEvent(
                                type = MessageEventType.DONE
                            )
                        )
                        break  // 收到结束标记后退出循环
                    }
                    
                    val jsonData = line.substringAfter("data:").trim()
                    try {
                        // 解析统一的流式响应格式
                        val streamResponse =
                            gson.fromJson(jsonData, OpenAIStreamResponse::class.java)
                        
                        // 打印解析后的关键信息
                        Log.d(
                            TAG,
                            "解析响应: id=${streamResponse.id}, thinking_mode=${streamResponse.thinking_mode?.status}, model=${streamResponse.model}"
                        )
                        
                        // 从首个消息块获取ID
                        if (isFirstChunk) {
                            messageId = streamResponse.id
                            Log.d(TAG, "设置消息ID: $messageId")
                            isFirstChunk = false
                        }
                        
                        // 根据 thinking_mode 字段判断响应类型
                        val thinkingMode = streamResponse.thinking_mode
                        when (thinkingMode?.status) {
                            "thinking" -> {
                                // 思考阶段
                                val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                                if (!contentDelta.isNullOrEmpty()) {
                                    if (thinkingContent.isEmpty()) {
                                        // 第一次接收思考内容，发送思考开始事件
                                        Log.d(TAG, "思考开始")
                                        emit(
                                            MessageEvent(
                                                type = MessageEventType.THINKING_START,
                                                id = messageId,
                                                role = MessageRole.ASSISTANT
                                            )
                                        )
                                    }
                                    
                                    thinkingContent += contentDelta
                                    logLongMessage(
                                        TAG,
                                        "思考内容增量: 长度=${contentDelta.length}, 内容=\"$contentDelta\""
                                    )
                                    logLongMessage(
                                        TAG,
                                        "累计思考内容: 总长度=${thinkingContent.length}"
                                    )
                                    emit(
                                        MessageEvent(
                                            type = MessageEventType.THINKING_DELTA,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT,
                                            thinkingContent = contentDelta
                                        )
                                    )
                                }
                            }
                            
                            "answer" -> {
                                // 回答阶段
                                val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                                if (!contentDelta.isNullOrEmpty()) {
                                    if (assistantContent.isEmpty()) {
                                        // 第一次接收回答内容
                                        if (thinkingContent.isNotEmpty()) {
                                            // 如果之前有思考内容，先发送思考结束事件
                                            Log.d(TAG, "思考结束")
                                            emit(
                                                MessageEvent(
                                                    type = MessageEventType.THINKING_END,
                                                    id = messageId,
                                                    role = MessageRole.ASSISTANT
                                                )
                                            )
                                        }
                                        
                                        // 发送回答开始事件
                                        Log.d(TAG, "开始正常回答")
                                        emit(
                                            MessageEvent(
                                                type = MessageEventType.ASSISTANT_MESSAGE_START,
                                                id = messageId,
                                                role = MessageRole.ASSISTANT
                                            )
                                        )
                                    }
                                    
                                    assistantContent += contentDelta
                                    logLongMessage(
                                        TAG,
                                        "回答内容增量: 长度=${contentDelta.length}, 内容=\"$contentDelta\""
                                    )
                                    logLongMessage(
                                        TAG,
                                        "累计回答内容: 总长度=${assistantContent.length}"
                                    )
                                    emit(
                                        MessageEvent(
                                            type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT,
                                            content = contentDelta
                                        )
                                    )
                                }
                            }
                            
                            null -> {
                                // 处理常规OpenAI响应（没有original_type字段）
                                if (assistantContent.isEmpty()) {
                                    // 发送助手回复开始事件
                                    emit(
                                        MessageEvent(
                                            type = MessageEventType.ASSISTANT_MESSAGE_START,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT
                                        )
                                    )
                                }
                                
                                // 获取内容增量
                                val contentDelta =
                                    streamResponse.choices.firstOrNull()?.delta?.content
                                if (!contentDelta.isNullOrEmpty()) {
                                    assistantContent += contentDelta
                                    // 发送增量更新事件
                                    val deltaEvent = MessageEvent(
                                        type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT,
                                        content = contentDelta
                                    )
                                    logLongMessage(
                                        TAG,
                                        "普通模式内容增量: 长度=${contentDelta.length}, 内容=\"$contentDelta\""
                                    )
                                    logLongMessage(
                                        TAG,
                                        "累计内容: 总长度=${assistantContent.length}"
                                    )
                                    emit(deltaEvent)
                                }
                                
                                // 检查是否完成
                                val finishReason =
                                    streamResponse.choices.firstOrNull()?.finish_reason
                                Log.d(TAG, "finishReason: $finishReason")
                                if (finishReason != null) {
                                    // 发送助手回复完成事件
                                    emit(
                                        MessageEvent(
                                            type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                                            id = messageId,
                                            role = MessageRole.ASSISTANT,
                                            content = assistantContent,
                                            thinkingContent = thinkingContent.ifEmpty { null }
                                        ))
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "解析SSE流式数据异常: $jsonData", e)
                        logLongMessage(TAG, "异常发生时的原始行数据: $line")
                    }
                }
            } else {
                emit(
                    MessageEvent(
                        type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                        content = "发送消息失败：${response.errorBody()?.string() ?: "网络错误"}"
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "发送消息异常", e)
            emit(
                MessageEvent(
                    type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                    content = "发送消息异常：${e.message}"
                )
            )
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

