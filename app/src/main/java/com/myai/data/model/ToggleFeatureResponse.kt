package com.myai.data.model

import com.google.gson.annotations.SerializedName

/**
 * 功能开关切换响应
 */
data class ToggleHistoryContextResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("enableHistoryContext")
    val enableHistoryContext: Boolean,
    
    @SerializedName("message")
    val message: String?
)

/**
 * 知识库开关切换响应
 */
data class ToggleKnowledgeBaseResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("enableKnowledgeBase")
    val enableKnowledgeBase: Boolean,
    
    @SerializedName("message")
    val message: String?
)
