package com.myai.ui.knowledge

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Document
import com.myai.data.repository.DocumentRepository
import com.myai.ui.knowledge.model.KnowledgeItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class KnowledgeBaseViewModel(private val documentRepository: DocumentRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow<KnowledgeBaseUiState>(KnowledgeBaseUiState.InitialLoading)
    val uiState: StateFlow<KnowledgeBaseUiState> = _uiState.asStateFlow()
    
    private val _documents = MutableStateFlow<List<KnowledgeItem>>(emptyList())
    val documents: StateFlow<List<KnowledgeItem>> = _documents.asStateFlow()
    
    // 初始化加载文档
    init {
        loadDocuments()
    }
    
    // 加载文档列表
    fun loadDocuments(isInitialLoad: Boolean = false) {
        viewModelScope.launch {
            val currentState = _uiState.value
            
            // 根据当前状态决定加载方式
            if (isInitialLoad || currentState !is KnowledgeBaseUiState.Success) {
                // 首次加载或非Success状态，显示全屏加载
                _uiState.value = KnowledgeBaseUiState.InitialLoading
            } else {
                // 已经在Success状态，则保持该状态并显示加载指示器
                _uiState.value = currentState.copy(isLoading = true)
            }
            
            Log.d("KnowledgeBaseViewModel", "Loading documents: isInitialLoad=$isInitialLoad, currentState=$currentState")
            
            try {
                val result = documentRepository.getDocuments()
                result.fold(
                    onSuccess = { documents ->
                        val knowledgeItems = documents.map { it.toKnowledgeItem() }
                        _documents.value = knowledgeItems
                        _uiState.value = if (knowledgeItems.isEmpty()) {
                            KnowledgeBaseUiState.Empty
                        } else {
                            // 初始化Success状态时一定要将isLoading设置为false
                            KnowledgeBaseUiState.Success(
                                items = knowledgeItems, 
                                isLoading = false
                            )
                        }
                        Log.d("KnowledgeBaseViewModel", "Documents loaded successfully: ${knowledgeItems.size} items")
                    },
                    onFailure = { error ->
                        _uiState.value = KnowledgeBaseUiState.Error(error.message ?: "Unknown error")
                        Log.e("KnowledgeBaseViewModel", "Error loading documents: ${error.message}")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = KnowledgeBaseUiState.Error(e.message ?: "Unknown error")
                Log.e("KnowledgeBaseViewModel", "Exception loading documents: ${e.message}")
            }
        }
    }
    
    // 删除文档
    fun deleteDocuments(documentIds: List<String>) {
        viewModelScope.launch {
            // 获取当前状态
            val currentState = _uiState.value
            
            // 当前必须是Success状态才能进行删除
            if (currentState is KnowledgeBaseUiState.Success) {
                // 更新为加载中状态，留住当前页面内容
                _uiState.value = currentState.copy(isLoading = true)
                
                Log.d("KnowledgeBaseViewModel", "Starting document deletion: ${documentIds.size} documents")
                
                try {
                    val result = documentRepository.deleteDocuments(documentIds)
                    result.fold(
                        onSuccess = {
                            Log.d("KnowledgeBaseViewModel", "Document deletion successful, refreshing document list")
                            // 删除成功后，开始刷新文档
                            // 不设置isLoading为false，因为loadDocuments会建立新的Success状态
                            loadDocuments(isInitialLoad = false)
                        },
                        onFailure = { error ->
                            Log.e("KnowledgeBaseViewModel", "Document deletion failed: ${error.message}")
                            // 删除失败，恢复原状态但不展示加载标志
                            _uiState.value = currentState.copy(isLoading = false)
                            // 显示错误消息
                            // TODO: 这里可以改为不跳转到Error状态，而是在UI上显示错误提示
                            _uiState.value = KnowledgeBaseUiState.Error(error.message ?: "Failed to delete documents")
                        }
                    )
                } catch (e: Exception) {
                    Log.e("KnowledgeBaseViewModel", "Exception during document deletion: ${e.message}")
                    // 删除异常，恢复原状态
                    _uiState.value = currentState.copy(isLoading = false)
                    _uiState.value = KnowledgeBaseUiState.Error(e.message ?: "Unknown error")
                }
            } else {
                Log.w("KnowledgeBaseViewModel", "Cannot delete documents: not in Success state")
            }
        }
    }
    
    /**
     * 取消删除操作
     * 当用户按返回键或需要中止删除时调用
     */
    fun cancelDeletion() {
        val currentState = _uiState.value
        
        if (currentState is KnowledgeBaseUiState.Success && currentState.isLoading) {
            Log.d("KnowledgeBaseViewModel", "Canceling operation")
            // 如果当前状态是Success并且正在加载，则取消加载状态
            _uiState.value = currentState.copy(isLoading = false)
        }
    }
    
    // 辅助方法：将后端Document转换为UI组件需要的KnowledgeItem
    private fun Document.toKnowledgeItem(): KnowledgeItem {
        // 格式化时间为相对时间描述
        val timeText = try {
            val instant = Instant.parse(this.createdAt)
            val now = Instant.now()
            val diffMinutes = (now.epochSecond - instant.epochSecond) / 60
            
            when {
                diffMinutes < 60 -> "${diffMinutes.toInt()}m ago"
                diffMinutes < 24 * 60 -> "${(diffMinutes / 60).toInt()}h ago"
                diffMinutes < 30 * 24 * 60 -> "${(diffMinutes / (24 * 60)).toInt()}d ago"
                else -> {
                    val formatter = DateTimeFormatter.ofPattern("yyyy/MM/dd h:mm a")
                    ZonedDateTime.parse(this.createdAt).format(formatter)
                }
            }
        } catch (e: Exception) {
            this.createdAt
        }
        
        return KnowledgeItem(
            id = this.id,
            title = this.title ?: this.filename,
            content = this.description ?: "${this.filename} - ${formatSize(this.size)}",
            type = this.toKnowledgeType(),
            timestamp = System.currentTimeMillis(),  //todo 要转换
            
        )
    }
}

// UI状态封装
sealed class KnowledgeBaseUiState {
    // 初始加载 - 首次进入页面时显示全屏加载
    object InitialLoading : KnowledgeBaseUiState()
    
    // 空状态 - 没有文档
    object Empty : KnowledgeBaseUiState()
    
    // 成功状态 - 有文档列表
    data class Success(
        val items: List<KnowledgeItem>,
        val isLoading: Boolean = false  // 加载状态 - 删除或刷新时为true
    ) : KnowledgeBaseUiState()
    
    // 错误状态
    data class Error(val message: String) : KnowledgeBaseUiState()
}

// 格式化文件大小为可读字符串
private fun formatSize(size: Long): String {
    return when {
        size < 1024 -> "$size B"
        size < 1024 * 1024 -> "${size / 1024} KB"
        size < 1024 * 1024 * 1024 -> "${size / (1024 * 1024)} MB"
        else -> "${size / (1024 * 1024 * 1024)} GB"
    }
}
