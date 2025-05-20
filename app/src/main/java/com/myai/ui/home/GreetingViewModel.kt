package com.myai.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.repository.ConversationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GreetingViewModel(
    private val repository: ConversationRepository
) : ViewModel() {
    private val _greetings = MutableStateFlow<List<String>>(emptyList())
    val greetings: StateFlow<List<String>> = _greetings.asStateFlow()
    
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    init {
        loadGreetings()
    }
    
    fun loadGreetings() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                val result = repository.getGreetings()
                result.onSuccess { response ->
                    _greetings.value = response.greetings
                }.onFailure { e ->
                    _error.value = e.message ?: "Failed to load greetings"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An unexpected error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
