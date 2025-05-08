package com.myai.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.User
import com.myai.data.repository.AuthRepository
import com.myai.data.datastore.TokenDataStore
import com.myai.data.api.NetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class VerificationUiState {
    object Initial : VerificationUiState()
    object Loading : VerificationUiState()
    data class Authenticated(val token: String, val user: User?) : VerificationUiState()
    data class Error(val message: String) : VerificationUiState()
}

class VerificationCodeViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<VerificationUiState>(VerificationUiState.Initial)
    val uiState: StateFlow<VerificationUiState> = _uiState.asStateFlow()

    var currentEmail: String = ""
        private set

    fun setEmail(email: String) {
        currentEmail = email
    }

    fun verifyCode(code: String, context: Context? = null) {
        if (currentEmail.isEmpty()) {
            _uiState.value = VerificationUiState.Error("Email is not set. Please go back and try again.")
            return
        }
        _uiState.value = VerificationUiState.Loading
        viewModelScope.launch {
            val result = repository.verifyLogin(currentEmail, code)
            
            result.fold(
                onSuccess = { response ->
                    if (response.success) {
                        // Save token to persistent storage if context is provided
                        context?.let {
                            // Save token to DataStore
                            TokenDataStore.saveToken(it, response.token)
                            // Set token for API requests
                            NetworkClient.setToken(response.token)
                        }
                        
                        _uiState.value = VerificationUiState.Authenticated(
                            token = response.token,
                            user = response.user
                        )
                    } else {
                        _uiState.value = VerificationUiState.Error(response.message)
                    }
                },
                onFailure = { exception ->
                    _uiState.value = VerificationUiState.Error(
                        exception.message ?: "Verification failed. Please try again."
                    )
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = VerificationUiState.Initial
    }
}
