package com.myai.network

import android.util.Log
import com.google.gson.Gson
import com.myai.data.api.NetworkClient
import com.myai.data.model.MessageEvent
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.model.OpenAIStreamResponse
import com.myai.data.model.SendMessageRequest
import com.myai.debug.SSEPerformanceAnalyzer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
        // SSE日志文件路径
        private const val SSE_LOG_FILE_PATH = "/sdcard/Download/sse_eventsource_debug.log"
    }
    
    private val gson = Gson()
    
    /**
     * 写入SSE数据到文件
     */
    private fun writeToSseLog(message: String) {
        try {
            val file = File(SSE_LOG_FILE_PATH)
            file.parentFile?.mkdirs()
            
            val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            val logEntry = "[$timestamp] $message\n"
            
            file.appendText(logEntry)
        } catch (e: Exception) {
            Log.e(TAG, "写入SSE日志文件失败", e)
        }
    }
    
    /**
     * 清理SSE日志文件
     */
    private fun clearSseLog() {
        try {
            val file = File(SSE_LOG_FILE_PATH)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "清理SSE日志文件失败", e)
        }
    }
    
    /**
     * 发送消息并接收流式响应
     *
     * @param conversationId 会话ID
     * @param request 发送消息请求
     * @return 消息事件流
     */
    fun sendMessage(
        conversationId: String,
        request: SendMessageRequest
    ): Flow<MessageEvent> = callbackFlow {
        
        // 清理并初始化SSE日志文件
        clearSseLog()
        writeToSseLog("=== OkHttp-SSE流式响应开始 ===")
        writeToSseLog("会话ID: $conversationId")
        writeToSseLog("请求内容: ${request.content}")
        writeToSseLog("深度思考模式: ${request.isThinkDeepMode}")
        writeToSseLog("工作模式: ${request.isWorkingMode}")
        writeToSseLog("搜索模式: ${request.isSearchMode}")
        writeToSseLog("=== 开始接收SSE数据 ===")
        
        // 开始性能分析
        SSEPerformanceAnalyzer.startAnalysis()
        
        var assistantContent = ""
        var thinkingContent = ""
        var messageId: String? = null
        var chunkCount = 0
        val startTime = System.currentTimeMillis()
        
        // 发送用户消息事件
        trySend(MessageEvent(
            type = MessageEventType.USER_MESSAGE,
            role = MessageRole.USER,
            content = request.content
        ))
        
        // 构建HTTP请求
        val jsonBody = gson.toJson(request)
        val requestBody = jsonBody.toRequestBody("application/json".toMediaType())
        
        val httpRequest = Request.Builder()
            .url("${baseUrl}conversations/$conversationId/messages")
            .post(requestBody)
            .build()
        
        writeToSseLog("发送HTTP请求: ${httpRequest.url}")
        writeToSseLog("请求头: ${httpRequest.headers}")
        writeToSseLog("请求体: $jsonBody")
        
        // 创建EventSourceListener
        val eventSourceListener = object : EventSourceListener() {
            override fun onOpen(eventSource: EventSource, response: Response) {
                val responseTime = System.currentTimeMillis() - startTime
                writeToSseLog("SSE连接已打开，响应时间: ${responseTime}ms")
                Log.d(TAG, "SSE连接已打开，响应时间: ${responseTime}ms")
            }
            
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                chunkCount++
                val totalTime = System.currentTimeMillis() - startTime
                writeToSseLog("SSE[$chunkCount] 实时接收 总耗时${totalTime}ms: data=$data")
                Log.d(TAG, "SSE实时[$chunkCount] +${totalTime}ms: ${data.take(100)}${if (data.length > 100) "..." else ""}")
                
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
                        trySend(MessageEvent(
                            type = MessageEventType.ASSISTANT_MESSAGE_COMPLETE,
                            id = messageId,
                            role = MessageRole.ASSISTANT,
                            content = assistantContent,
                            thinkingContent = if (thinkingContent.isNotEmpty()) thinkingContent else null
                        ))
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
                                trySend(MessageEvent(
                                    type = MessageEventType.THINKING_START,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT
                                ))
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                thinkingContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(contentDelta.length, contentDelta)
                                writeToSseLog("思考增量: 长度=${contentDelta.length}, 累计长度=${thinkingContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(MessageEvent(
                                    type = MessageEventType.THINKING_DELTA,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    thinkingContent = contentDelta
                                ))
                            }
                        }
                        
                        "answer" -> {
                            if (assistantContent.isEmpty()) {
                                trySend(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_START,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT
                                ))
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                assistantContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(contentDelta.length, contentDelta)
                                writeToSseLog("回答增量: 长度=${contentDelta.length}, 累计长度=${assistantContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    content = contentDelta
                                ))
                            }
                        }
                        
                        null -> {
                            // 处理常规OpenAI响应
                            if (assistantContent.isEmpty()) {
                                trySend(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_START,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT
                                ))
                            }
                            
                            val contentDelta = streamResponse.choices.firstOrNull()?.delta?.content
                            if (!contentDelta.isNullOrEmpty()) {
                                assistantContent += contentDelta
                                SSEPerformanceAnalyzer.recordChunkProcessed(contentDelta.length, contentDelta)
                                writeToSseLog("普通模式增量: 长度=${contentDelta.length}, 累计长度=${assistantContent.length}, 内容=\"$contentDelta\"")
                                
                                trySend(MessageEvent(
                                    type = MessageEventType.ASSISTANT_MESSAGE_DELTA,
                                    id = messageId,
                                    role = MessageRole.ASSISTANT,
                                    content = contentDelta
                                ))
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
                writeToSseLog("SSE连接失败: ${t?.message}, 响应码: ${response?.code}")
                Log.e(TAG, "SSE连接失败，响应码: ${response?.code}", t)
                
                // 检查是否是401未授权错误
                if (response?.code == 401) {
                    writeToSseLog("检测到401未授权，Session已过期")
                    trySend(MessageEvent(
                        type = MessageEventType.ERROR,
                        content = "session_expired" // 特殊标识用于UI处理
                    ))
                } else {
                    trySend(MessageEvent(
                        type = MessageEventType.ERROR,
                        content = "连接失败: ${t?.message ?: "未知错误"}"
                    ))
                }
                
                SSEPerformanceAnalyzer.finishAnalysis()
                close(t)
            }
        }
        
        // 创建并启动EventSource
        val eventSource = EventSources.createFactory(sseHttpClient).newEventSource(httpRequest, eventSourceListener)
        
        // 等待流关闭
        awaitClose {
            Log.d(TAG, "Flow关闭，取消EventSource")
            eventSource.cancel()
            SSEPerformanceAnalyzer.finishAnalysis()
        }
    }
}
