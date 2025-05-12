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
 * 添加图片的ViewModel
 */
class AddImageViewModel(private val repository: DocumentRepository) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AddImageUiState>(AddImageUiState.Initial)
    val uiState: StateFlow<AddImageUiState> = _uiState.asStateFlow()
    
    /**
     * 上传图片
     * @param context 上下文
     * @param uri 图片Uri
     * @param title 图片标题
     * @param fileName 文件名
     * @param description 图片描述（可选）
     */
    fun uploadImage(
        context: Context,
        uri: Uri,
        title: String,
        fileName: String,
        description: String? = null
    ) {
        if (uri == Uri.EMPTY || title.isBlank()) {
            _uiState.value = AddImageUiState.Error("Image and title are required")
            return
        }
        
        _uiState.value = AddImageUiState.Loading
        
        viewModelScope.launch {
            try {
                val result = repository.uploadFileFromUri(
                    context = context,
                    uri = uri,
                    title = title,
                    fileName = fileName,
                    contentType = "image",
                    description = description
                )
                
                result.fold(
                    onSuccess = { document ->
                        _uiState.value = AddImageUiState.Success(document)
                    },
                    onFailure = { error ->
                        _uiState.value = AddImageUiState.Error(error.message ?: "Failed to upload image")
                    }
                )
            } catch (e: Exception) {
                _uiState.value = AddImageUiState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }
    
    fun resetState() {
        _uiState.value = AddImageUiState.Initial
    }
    
    /**
     * 设置错误状态
     * @param message 错误信息
     */
    fun setError(message: String) {
        _uiState.value = AddImageUiState.Error(message)
    }
}

/**
 * UI状态
 */
sealed class AddImageUiState {
    object Initial : AddImageUiState()
    object Loading : AddImageUiState()
    data class Success(val document: Document) : AddImageUiState()
    data class Error(val message: String) : AddImageUiState()
}
