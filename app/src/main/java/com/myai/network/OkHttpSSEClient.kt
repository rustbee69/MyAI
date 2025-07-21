package com.myai.network

import android.R.attr.data
import android.util.Log
import android.util.Log.e
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.myai.data.api.NetworkClient
import com.myai.data.model.MessageEvent
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.model.OpenAIStreamResponse
import com.myai.data.model.SendMessageRequest
import com.myai.debug.SSEPerformanceAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 使用okhttp-sse的SSE客户端
 * 专门用于处理OpenAI流式响应，确保真正的实时性
 */
class OkHttpSSEClient(
    private val sseHttpClient: OkHttpClient,
    private val baseUrl: String = NetworkClient.BASE_URL
) {
    companion object {
        private const val TAG = "OkHttpSSEClient"
        
        // SSE日志文件路径 - 使用应用内部存储
        private const val SSE_LOG_FILE_PATH = "sse_eventsource_debug.log"
    }
    
    private val gson = Gson()
    
    /**
     * 写入SSE数据到文件
     */
    private fun writeToSseLog(message: String) {
        try {
            val context = com.myai.MyAiApp.instance
            val logFile = File(context.filesDir, SSE_LOG_FILE_PATH)
            
            val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            val logEntry = "[$timestamp] $message\n"
            
            logFile.appendText(logEntry)
        } catch (e: Exception) {
            Log.e(TAG, "写入SSE日志文件失败", e)
        }
    }
    
    /**
     * 清理SSE日志文件
     */
    private fun clearSseLog() {
        try {
            val context = com.myai.MyAiApp.instance
            val logFile = File(context.filesDir, SSE_LOG_FILE_PATH)
            if (logFile.exists()) {
                logFile.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "清理SSE日志文件失败", e)
        }
    }
    
    /**
     * 发送消息并接收响应（自适应SSE/JSON）
     *
     * @param conversationId 会话ID
     * @param request 发送消息请求
     * @return 消息事件流
     */
    fun sendMessage(
        conversationId: String,
        request: SendMessageRequest
    ): Flow<MessageEvent> = callbackFlow {
        clearSseLog()
        writeToSseLog("=== 响应处理开始 ===")
        writeToSseLog("会话ID: $conversationId")
        writeToSseLog("请求内容: ${request.content}")
        writeToSseLog("深度思考模式: ${request.isThinkDeepMode}")
        writeToSseLog("工作模式: ${request.isWorkingMode}")
        writeToSseLog("搜索模式: ${request.isSearchMode}")
        writeToSseLog("流式输出: ${request.streamOutput}")
        writeToSseLog("快速模型: ${request.useFastModel}")
        
        // Enhanced console logging for message sending
        Log.i(TAG, "=== MESSAGE API REQUEST START ===")
        Log.i(TAG, "Conversation ID: $conversationId")
        Log.i(TAG, "Message Content: ${request.content}")
        Log.i(TAG, "Stream Output: ${request.streamOutput}")
        Log.i(TAG, "Use Fast Model: ${request.useFastModel}")
        Log.i(TAG, "=== MESSAGE API REQUEST END ===")
        
        SSEPerformanceAnalyzer.startAnalysis()
        trySend(
            MessageEvent(
                type = MessageEventType.USER_MESSAGE,
                role = MessageRole.USER,
                content = request.content
            )
        )
        val jsonBody = gson.toJson(request)
        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())
        val httpRequest = Request.Builder()
            .url("${baseUrl}conversations/$conversationId/messages")
            .post(requestBody)
            .build()
        writeToSseLog("发送HTTP请求: ${httpRequest.url}")
        writeToSseLog("请求头: ${httpRequest.headers}")
        writeToSseLog("请求体: $jsonBody")
        
        // Enhanced console logging for HTTP request
        Log.i(TAG, "=== HTTP REQUEST DETAILS ===")
        Log.i(TAG, "URL: ${httpRequest.url}")
        Log.i(TAG, "Method: ${httpRequest.method}")
        Log.i(TAG, "Headers: ${httpRequest.headers}")
        Log.i(TAG, "Request Body: $jsonBody")
        Log.i(TAG, "=== END HTTP REQUEST DETAILS ===")
        
        if (request.streamOutput) {
            // 直接SSE
            handleSseResponse(httpRequest)
        } else {
            // 直接普通JSON
            try {
                val response = withContext(Dispatchers.IO) {
                    sseHttpClient.newCall(httpRequest).execute()
                }
                handleJsonResponse(response)
            } catch (e: Exception) {
                writeToSseLog("请求异常: ${e.message}")
                Log.e(TAG, "发送消息请求异常", e)
                trySend(
                    MessageEvent(
                        type = MessageEventType.ERROR,
                        content = "请求异常: ${e.message}"
                    )
                )
                close(e)
            }
        }
    }.flowOn(Dispatchers.IO)
    
    /**
     * 处理SSE流式响应 - 使用原生OkHttp SSE
     */
    private suspend fun ProducerScope<MessageEvent>.handleSseResponse(httpRequest: Request) {
        writeToSseLog("=== 开始SSE流式处理（原生OkHttp SSE）===")
        
        var assistantContent = ""
        var thinkingContent = ""
        var messageId: String? = null
        var chunkCount = 0
        val startTime = System.currentTimeMillis()
        
        // 创建EventSourceListener
        val eventSourceListener = object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                val responseTime = System.currentTimeMillis() - startTime
                writeToSseLog("SSE连接已打开，响应时间: ${responseTime}ms")
                Log.d(TAG, "SSE连接已打开，响应时间: ${responseTime}ms")
            }
            
            override fun onEvent(
                eventSource: EventSource,
                id: String?,
                type: String?,
                data: String
            ) {
                chunkCount++
                val totalTime = System.currentTimeMillis() - startTime
                writeToSseLog("SSE[$chunkCount] 实时接收 总耗时${totalTime}ms: data=$data")
                Log.d(TAG, "SSE实时[$chunkCount] +${totalTime}ms: $data")
                // Additional console logging for debugging SSE response body
                Log.i(TAG, "=== SSE RAW RESPONSE BODY ===")
                Log.i(TAG, "SSE Chunk #$chunkCount: $data")
                Log.i(TAG, "=== END SSE RAW RESPONSE ===")
                
                // 检测是否是结束标记
                if (data.trim() == "[DONE]") {
                    writeToSseLog("=== SSE流式响应结束 ===")
                    writeToSseLog("总共处理了 $chunkCount 条SSE数据")
                    writeToSseLog("回答内容长度: ${assistantContent.length}")
                    writeToSseLog("思考内容长度: ${thinkingContent.length}")
                    writeToSseLog("=== 处理完成 ===")
                    
                    Log.d(TAG, "收到SSE结束标记，总共处理了 $chunkCount 条SSE数据")
                    
                    // 发送助手回复完成事件
                    if (messageId != null && (assistantContent.isNotEmpty() || thinkingContent.isNotEmpty())) {
                        trySend(
                            MessageEvent(
                                type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                                id = messageId,
                                role = MessageRole.ASSISTANT,
                                content = assistantContent,
                                thinkingContent = if (thinkingContent.isNotEmpty()) thinkingContent else null
                            )
                        )
                    }
                    
                    // 发送完成事件
                    SSEPerformanceAnalyzer.finishAnalysis()
                    trySend(MessageEvent(type = MessageEventType.DONE))
                    
                    // 关闭流
                    close()
                    return
                }
                
                // 处理SSE数据
                try {
                    val streamResponse = gson.fromJson(data, OpenAIStreamResponse::class.java)
                    
                    // Enhanced console logging for parsed response
                    Log.d(TAG, "=== SSE PARSED RESPONSE ===")
                    Log.d(TAG, "Response ID: ${streamResponse.id}")
                    Log.d(TAG, "Model: ${streamResponse.model}")
                    Log.d(TAG, "Thinking Mode Status: ${streamResponse.thinking_mode?.status}")
                    Log.d(TAG, "Choices Count: ${streamResponse.choices.size}")
                    streamResponse.choices.firstOrNull()?.delta?.content?.let { content ->
                        Log.d(TAG, "Delta Content: $content")
                    }
                    Log.d(TAG, "=== END SSE PARSED RESPONSE ===")
                    
                    // 从首个消息块获取ID
                    if (messageId == null) {
                        messageId = streamResponse.id
                        Log.d(TAG, "设置消息ID: $messageId")
                    }
                    
                    writeToSseLog("解析[$chunkCount]: id=${streamResponse.id}, thinking_mode=${streamResponse.thinking_mode?.status}, model=${streamResponse.model}")
                    
                    // 根据状态处理不同阶段的内容
                    when (streamResponse.thinking_mode?.status) {
                        "thinking" -> {
                            if (thinkingContent.isEmpty()) {
                                trySend(
                                    MessageEvent(
                                        type = MessageEventType.THINKING_START,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT
                                    )
                                )
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                thinkingContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(
                                    contentDelta.length,
                                    contentDelta
                                )
                                writeToSseLog("思考增量: 长度=${contentDelta.length}, 累计长度=${thinkingContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(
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
                            if (assistantContent.isEmpty()) {
                                trySend(
                                    MessageEvent(
                                        type = MessageEventType.ASSISTANT_MESSAGE_START,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT
                                    )
                                )
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                assistantContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(
                                    contentDelta.length,
                                    contentDelta
                                )
                                writeToSseLog("回答增量: 长度=${contentDelta.length}, 累计长度=${assistantContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(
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
                            // 处理常规OpenAI响应
                            if (assistantContent.isEmpty()) {
                                trySend(
                                    MessageEvent(
                                        type = MessageEventType.ASSISTANT_MESSAGE_START,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT
                                    )
                                )
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                assistantContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(
                                    contentDelta.length,
                                    contentDelta
                                )
                                writeToSseLog("普通模式增量: 长度=${contentDelta.length}, 累计长度=${assistantContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(
                                    MessageEvent(
                                        type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                        id = messageId,
                                        role = MessageRole.ASSISTANT,
                                        content = contentDelta
                                    )
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    writeToSseLog("JSON解析异常: $data")
                    writeToSseLog("异常信息: ${e.message}")
                    Log.e(TAG, "解析SSE数据异常: $data", e)
                }
            }
            
            override fun onClosed(eventSource: EventSource) {
                writeToSseLog("SSE连接已关闭")
                Log.d(TAG, "SSE连接已关闭")
                SSEPerformanceAnalyzer.finishAnalysis()
                close()
            }
            
            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                writeToSseLog("SSE连接失败: ${t?.message}")
                Log.e(TAG, "SSE连接失败", t)
                response?.close()
                        
                        trySend(
                            MessageEvent(
                                type = MessageEventType.ERROR,
                                content = "连接失败: ${t?.message ?: "未知错误"}"
                            )
                        )
                
                SSEPerformanceAnalyzer.finishAnalysis()
                close(t)
            }
        }
        
        // 创建并启动原生OkHttp EventSource
        val eventSource = EventSources.createFactory(sseHttpClient)
            .newEventSource(httpRequest, eventSourceListener)
        
        // 等待EventSource关闭
        awaitClose {
            Log.d(TAG, "SSE Flow关闭，取消EventSource")
            eventSource.cancel()
            SSEPerformanceAnalyzer.finishAnalysis()
        }
    }
    
    /**
     * 处理普通JSON响应
     */
    private suspend fun ProducerScope<MessageEvent>.handleJsonResponse(response: Response) {
        writeToSseLog("=== 开始JSON响应处理 ===")
        
        try {
            val responseBody = response.body?.string()
            writeToSseLog("JSON响应体: $responseBody")
            // Additional console logging for debugging JSON response body
            Log.i(TAG, "=== JSON RAW RESPONSE BODY ===")
            Log.i(TAG, "JSON Response: $responseBody")
            Log.i(TAG, "=== END JSON RAW RESPONSE ===")
            
            
            if (responseBody.isNullOrEmpty()) {
                writeToSseLog("JSON响应体为空")
                trySend(
                    MessageEvent(
                        type = MessageEventType.ERROR,
                        content = "响应体为空"
                    )
                )
                close()
                return
            }
            
            // 解析JSON响应
            val jsonResponse = gson.fromJson(responseBody, JsonObject::class.java)
            
            // 根据实际返回格式解析消息内容
            var messageContent = ""
            var thinkingContent: String? = null
            var messageId: String? = null
            
            // 检查是否有message字段（新格式）
            if (jsonResponse.has("message")) {
                val messageObj = jsonResponse.getAsJsonObject("message")
                messageContent =
                    messageObj.get("content")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                thinkingContent =
                    messageObj.get("thinkingContent")?.takeIf { !it.isJsonNull }?.asString
                messageId = messageObj.get("id")?.takeIf { !it.isJsonNull }?.asString
                
                writeToSseLog("解析新格式: content=$messageContent, thinkingContent=$thinkingContent, id=$messageId")
            }
            
            // 如果有思考内容，先发送思考事件
            if (!thinkingContent.isNullOrEmpty()) {
                trySend(
                    MessageEvent(
                        type = MessageEventType.THINKING_START,
                        id = messageId,
                        role = MessageRole.ASSISTANT
                    )
                )
                
                trySend(
                    MessageEvent(
                        type = MessageEventType.THINKING_DELTA,
                        id = messageId,
                        role = MessageRole.ASSISTANT,
                        thinkingContent = thinkingContent
                    )
                )
                
                trySend(
                    MessageEvent(
                        type = MessageEventType.THINKING_END,
                        id = messageId,
                        role = MessageRole.ASSISTANT,
                        thinkingContent = thinkingContent
                    )
                )
            }
            
            // 发送助手消息事件序列
            trySend(
                MessageEvent(
                    type = MessageEventType.ASSISTANT_MESSAGE_START,
                    id = messageId,
                    role = MessageRole.ASSISTANT
                )
            )
            
            if (messageContent.isNotEmpty()) {
                // 发送内容增量事件（一次性发送全部内容）
                trySend(
                    MessageEvent(
                        type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                        id = messageId,
                        role = MessageRole.ASSISTANT,
                        content = messageContent
                    )
                )
                
                // 发送完成事件
                trySend(
                    MessageEvent(
                        type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                        id = messageId,
                        role = MessageRole.ASSISTANT,
                        content = messageContent,
                        thinkingContent = thinkingContent
                    )
                )
            }
            
            // 发送结束事件
            trySend(MessageEvent(type = MessageEventType.DONE))
            
            writeToSseLog("=== JSON响应处理完成 ===")
            SSEPerformanceAnalyzer.finishAnalysis()
            close()
            
        } catch (e: Exception) {
            writeToSseLog("JSON响应解析异常: ${e.message}")
            Log.e(TAG, "JSON响应解析异常", e)
            trySend(
                MessageEvent(
                    type = MessageEventType.ERROR,
                    content = "响应解析失败: ${e.message}"
                )
            )
            close(e)
        } finally {
            response.close()
        }
    }
}
