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
 * 添加文本文档的ViewModel
 */
class AddTextViewModel(private val repository: DocumentRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AddTextUiState>(AddTextUiState.Initial)
    val uiState: StateFlow<AddTextUiState> = _uiState.asStateFlow()
    
    /**
     * 添加文本文档
     * @param title 文档标题
     * @param content 文档内容
     * @param description 文档描述（可选）
     */
    fun addTextDocument(title: String, content: String, description: String? = null) {
        if (title.isBlank() || content.isBlank()) {
            _uiState.value = AddTextUiState.Error("Title and content cannot be empty")
            return
        }
        
        _uiState.value = AddTextUiState.Loading
        
        viewModelScope.launch {
            try {
                val result = repository.addTextDocument(title, content, description)
                
                result.fold(
                    onSuccess = { document ->
                        _uiState.value = AddTextUiState.Success(document)
                    },
                    onFailure = { error ->
                        _uiState.value = AddTextUiState.Error(error.message ?: "Failed to add text document")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = AddTextUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
    
    fun resetState() {
        _uiState.value = AddTextUiState.Initial
    }
}

/**
 * UI状态
 */
sealed class AddTextUiState {
    object Initial : AddTextUiState()
    object Loading : AddTextUiState()
    data class Success(val document: Document) : AddTextUiState()
    data class Error(val message: String) : AddTextUiState()
}
