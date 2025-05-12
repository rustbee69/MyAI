package com.myai.ui.knowledge.model

/**
 * 知识项目类型
 */
enum class KnowledgeType {
    TEXT, LINK, FILE, IMAGE
}

/**
 * 知识项目数据模型
 */
data class KnowledgeItem(
    val id: String,
    val title: String,
    val content: String,
    val type: KnowledgeType,
    val timestamp: Long = System.currentTimeMillis() // 时间戳，用于显示时间和排序
)
