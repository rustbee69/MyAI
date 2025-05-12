package com.myai.ui.knowledge.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Document
import com.myai.data.repository.DocumentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 添加文件的ViewModel
 */
class AddFileViewModel(private val repository: DocumentRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AddFileUiState>(AddFileUiState.Initial)
    val uiState: StateFlow<AddFileUiState> = _uiState.asStateFlow()
    
    /**
     * 上传文件
     * @param context 上下文
     * @param uri 文件Uri
     * @param title 文件标题
     * @param fileName 文件名
     * @param description 文件描述（可选）
     */
    fun uploadFile(
        context: Context,
        uri: Uri,
        title: String,
        fileName: String,
        description: String? = null
    ) {
        if (uri == Uri.EMPTY || title.isBlank()) {
            _uiState.value = AddFileUiState.Error("File and title are required")
            return
        }
        
        _uiState.value = AddFileUiState.Loading
        
        viewModelScope.launch {
            try {
                val result = repository.uploadFileFromUri(
                    context = context,
                    uri = uri,
                    title = title,
                    fileName = fileName,
                    contentType = "file",
                    description = description
                )
                
                result.fold(
                    onSuccess = { document ->
                        _uiState.value = AddFileUiState.Success(document)
                    },
                    onFailure = { error ->
                        _uiState.value = AddFileUiState.Error(error.message ?: "Failed to upload file")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = AddFileUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
    
    fun resetState() {
        _uiState.value = AddFileUiState.Initial
    }
}

/**
 * UI状态
 */
sealed class AddFileUiState {
    object Initial : AddFileUiState()
    object Loading : AddFileUiState()
    data class Success(val document: Document) : AddFileUiState()
    data class Error(val message: String) : AddFileUiState()
}
