package com.myai.data.model

import android.R.id.message
import com.google.gson.annotations.SerializedName
import java.util.Date

/**
 * 创建会话请求
 */
data class CreateConversationRequest(
    @SerializedName("title") val title: String
)

/**
 * 创建会话响应
 */
data class CreateConversationResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("conversation") val conversation: Conversation
)

/**
 * 会话模型
 */
data class Conversation(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String,
    @SerializedName("lastMessage") val lastMessage: String? = null
)

/**
 * 发送消息请求
 */
data class SendMessageRequest(
    @SerializedName("content") val content: String,
    @SerializedName("contentTypes") val contentTypes: List<String>? = null, // 新格式使用contentTypes而非documentIds
    @SerializedName("isWorkingMode") val isWorkingMode: Boolean = false,
    @SerializedName("isThinkDeepMode") val isThinkDeepMode: Boolean = false,
    @SerializedName("isSearchMode") val isSearchMode: Boolean = false
)

/**
 * 消息事件类型
 */
enum class MessageEventType {
    USER_MESSAGE,          // 用户消息
    ASSISTANT_MESSAGE_START,  // 助手回复开始
    ASSISTANT_MESSAGE_DELTA,  // 助手回复增量更新
    ASSISTANT_MESSAGE_COMPLETE, // 助手回复完成
    THINKING_START,        // 思考开始
    THINKING_DELTA,        // 思考内容增量更新
    THINKING_END,          // 思考结束
    DONE                   // 响应结束
}

/**
 * 消息角色
 */
enum class MessageRole {
    USER,
    ASSISTANT
}

/**
 * 消息模型
 */
data class Message(
    val id: String,
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val thinkingContent: String? = null  // 思考内容
) {
    val isUserMessage = role == MessageRole.USER
    val hasThinkingContent = !thinkingContent.isNullOrEmpty()
}

/**
 * 助手消息流式响应事件
 */
data class MessageEvent(
    val type: MessageEventType,
    val id: String? = null,
    val role: MessageRole? = null,
    val content: String? = null,
    val thinkingContent: String? = null  // 思考内容
)

/**
 * 会话列表响应
 */
data class ConversationListResponse(
    @SerializedName("conversations") val conversations: List<Conversation>
)

/**
 * API返回的消息模型
 */
data class ApiMessage(
    @SerializedName("id") val id: String,
    @SerializedName("conversationId") val conversationId: String,
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("thinkingContent") val thinkingContent: String? = null
) {
    fun toMessage(): Message {
        return Message(
            id = id,
            role = if (role == "assistant") MessageRole.ASSISTANT else MessageRole.USER,
            content = content,
            timestamp = try {
                // 尝试解析ISO 8601格式的日期
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.getDefault())
                    .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                    .parse(createdAt)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            },
            thinkingContent = thinkingContent
        )
    }
}

/**
 * 消息列表响应
 */
data class MessageListResponse(
    @SerializedName("messages") val messages: List<ApiMessage>,
    @SerializedName("hasMore") val hasMore: Boolean
)

/**
 * OpenAI 格式的流式响应数据模型
 */
data class OpenAIStreamResponse(
    val id: String,
    @SerializedName("object") val `object`: String,
    val created: Long,
    val model: String,
    val choices: List<OpenAIChoice>,
    val original_type: String? = null  // 新增字段，用于区分思考模式的不同状态
)

data class OpenAIChoice(
    val index: Int,
    val delta: OpenAIDelta,
    val finish_reason: String?
)

data class OpenAIDelta(
    val content: String?
)

/**
 * 思考模式响应数据模型
 */
data class ThinkingModeStreamResponse(
    val id: String,
    @SerializedName("object") val `object`: String,
    val created: Long,
    val model: String,
    val choices: List<ThinkingModeChoice>?,
    val thinking_mode: ThinkingModeNode?
)

data class ThinkingModeChoice(
    val index: Int,
    val delta: OpenAIDelta,
    val finish_reason: String?
)

data class ThinkingModeNode(
    val status: String  // "thinking_start", "thinking", "thinking_end", "answer"
)
