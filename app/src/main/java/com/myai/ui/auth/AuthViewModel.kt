package com.myai.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import android.content.Context

sealed class AuthUiState {
    object Initial : AuthUiState()
    object Loading : AuthUiState()
    data class CodeSent(val email: String) : AuthUiState()
    data class Authenticated(val token: String, val user: User?) : AuthUiState()
    data class Error(val message: String) : AuthUiState()
}

class AuthViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Initial)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    
    private var currentEmail: String = ""
    
    fun requestVerificationCode(email: String) {
        currentEmail = email
        _uiState.value = AuthUiState.Loading
        viewModelScope.launch {
            val result = repository.requestCode(email)
            
            result.fold(
                onSuccess = { response ->
                    if (response.success) {
                        _uiState.value = AuthUiState.CodeSent(email)
                    } else {
                        _uiState.value = AuthUiState.Error(response.message)
                    }
                },
                onFailure = { exception ->
                    _uiState.value = AuthUiState.Error(
                        exception.message ?: "Failed to send verification code. Please try again."
                    )
                }
            )
        }
    }
    
    fun resetState() {
        _uiState.value = AuthUiState.Initial
    }

}
