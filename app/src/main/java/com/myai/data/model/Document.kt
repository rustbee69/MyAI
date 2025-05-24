package com.myai.data.model

import com.google.gson.annotations.SerializedName
import com.myai.ui.knowledge.model.KnowledgeType

data class Document(
    val id: String,
    val filename: String,
    val title: String?,
    val description: String?,
    @SerializedName("mimeType")
    val mimeType: String,
    @SerializedName("contentType")
    val contentType: String? = null,
    val size: Long,
    @SerializedName("createdAt")
    val createdAt: String,
    @SerializedName("updatedAt")
    val updatedAt: String,
    val formatTime: String? = "",
) {
    /**
     * 根据文档MIME类型确定知识库项目类型
     */
    fun toKnowledgeType(): KnowledgeType {
        // 优先使用 contentType 判断，如果存在的话
        if (!contentType.isNullOrEmpty()) {
            return when (contentType.lowercase()) {
                "link" -> KnowledgeType.LINK
                "text" -> KnowledgeType.TEXT
                "image" -> KnowledgeType.IMAGE
                "file" -> KnowledgeType.FILE
                else -> KnowledgeType.FILE
            }
        }
        
        // 后备方案：使用 mimeType 判断
        return when {
            mimeType.startsWith("text/") -> KnowledgeType.TEXT
            mimeType.startsWith("image/") -> KnowledgeType.IMAGE
            mimeType.contains("pdf") || mimeType.contains("document") || mimeType.contains("sheet") -> KnowledgeType.FILE
            mimeType.contains("url") || mimeType.contains("link") -> KnowledgeType.LINK
            else -> KnowledgeType.FILE
        }
    }
}

data class DocumentListResponse(
    val documents: List<Document>
)

data class DocumentDeleteRequest(
    val documentIds: List<String>
)

data class DocumentDeleteResponse(
    val success: Boolean,
    val message: String
)

data class DocumentUploadResponse(
    val success: Boolean,
    val message: String? = null,
    val document: Document? = null
)

data class TextDocumentRequest(
    val contentType: String = "text",
    val title: String,
    val description: String? = null,
    val content: String
)
