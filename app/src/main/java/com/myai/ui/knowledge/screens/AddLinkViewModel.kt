package com.myai.ui.knowledge.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Document
import com.myai.data.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 添加链接文档的ViewModel
 */
class AddLinkViewModel(private val repository: DocumentRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AddLinkUiState>(AddLinkUiState.Initial)
    val uiState: StateFlow<AddLinkUiState> = _uiState.asStateFlow()
    
    /**
     * 添加链接文档
     * @param title 文档标题
     * @param url 链接URL
     * @param description 文档描述（可选）
     */
    fun addLinkDocument(title: String, url: String, description: String? = null) {
        if (title.isBlank() || url.isBlank()) {
            _uiState.value = AddLinkUiState.Error("Title and URL cannot be empty")
            return
        }
        
        if (!isValidUrl(url)) {
            _uiState.value = AddLinkUiState.Error("Please enter a valid URL starting with http:// or https://")
            return
        }
        
        _uiState.value = AddLinkUiState.Loading
        
        viewModelScope.launch {
            try {
                val result = repository.addLinkDocument(title, url, description)
                
                result.fold(
                    onSuccess = { document ->
                        _uiState.value = AddLinkUiState.Success(document)
                    },
                    onFailure = { error ->
                        _uiState.value = AddLinkUiState.Error(error.message ?: "Failed to add link document")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = AddLinkUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
    
    /**
     * 验证URL格式
     */
    private fun isValidUrl(url: String): Boolean {
        return url.isNotEmpty() && (url.startsWith("http://") || url.startsWith("https://"))
    }
    
    fun resetState() {
        _uiState.value = AddLinkUiState.Initial
    }
}

/**
 * UI状态
 */
sealed class AddLinkUiState {
    object Initial : AddLinkUiState()
    object Loading : AddLinkUiState()
    data class Success(val document: Document) : AddLinkUiState()
    data class Error(val message: String) : AddLinkUiState()
}
