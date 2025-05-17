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
    @SerializedName("documentIds") val documentIds: List<String>? = null
)

/**
 * 消息事件类型
 */
enum class MessageEventType {
    USER_MESSAGE,
    ASSISTANT_MESSAGE_START,
    ASSISTANT_MESSAGE_DELTA,
    ASSISTANT_MESSAGE_COMPLETE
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
    val timestamp: Long = System.currentTimeMillis()
) {
    val isUserMessage = role == MessageRole.USER
}

/**
 * 助手消息流式响应事件
 */
data class MessageEvent(
    val type: MessageEventType,
    val id: String? = null,
    val role: MessageRole? = null,
    val content: String? = null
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
    @SerializedName("createdAt") val createdAt: String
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
            }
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
