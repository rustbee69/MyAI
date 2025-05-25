package com.myai.ui.profile

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.User
import com.myai.data.user.IUserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

/**
 * UI state for profile editing
 */
data class EditProfileUiState(
    val isLoading: Boolean = false,
    val isDeleting: Boolean = false,
    val user: User? = null,
    val nickname: String = "",
    val avatarBase64: String? = null,
    val hasNicknameChanged: Boolean = false,
    val hasAvatarChanged: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isProfileUpdated: Boolean = false,
    val isAccountDeleted: Boolean = false,
    val showDeleteConfirmation: Boolean = false
)

/**
 * ViewModel for the profile editing screen
 */
class EditProfileViewModel(
    private val userManager: IUserManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()
    
    private val TAG = "EditProfileViewModel"

    init {
        // 订阅UserManager的用户数据流
        viewModelScope.launch {
            userManager.getUserFlow().collect { user ->
                user?.let { userData ->
                    _uiState.update { 
                        it.copy(
                            user = userData,
                            nickname = userData.nickname ?: userData.name ?: "",
                            // 保持其他字段不变
                            isLoading = false
                        )
                    }
                    Log.d(TAG, "Updated user data from UserManager: username=${userData.name}, avatar=${userData.avatar}")
                }
            }
        }
    }



    /**
     * Update nickname input
     */
    fun onNicknameChange(newNickname: String) {
        val currentState = _uiState.value
        val hasChanged = newNickname != (currentState.user?.nickname ?: currentState.user?.name ?: "")
        
        _uiState.update { 
            it.copy(
                nickname = newNickname,
                hasNicknameChanged = hasChanged,
                errorMessage = null
            ) 
        }
    }

    /**
     * 更新头像
     */
    fun onAvatarChange(bitmap: Bitmap) {
        val base64String = convertBitmapToBase64(bitmap)
        _uiState.update { 
            it.copy(
                avatarBase64 = base64String,
                hasAvatarChanged = true,
                errorMessage = null
            ) 
        }
    }

    /**
     * Save profile updates
     */
    fun saveProfile() {
        val currentState = _uiState.value
        
        if (!currentState.hasNicknameChanged && !currentState.hasAvatarChanged) {
            // If no changes, return success directly
            _uiState.update { it.copy(isProfileUpdated = true) }
            return
        }
        
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        
        viewModelScope.launch {
            try {
                // Handle nickname and avatar updates separately
                if (currentState.hasNicknameChanged) {
                    updateNickname(currentState.nickname)
                }
                
                if (currentState.hasAvatarChanged && currentState.avatarBase64 != null) {
                    updateAvatar(currentState.avatarBase64)
                }
                
                // Get the latest user profile
                refreshUserProfile()
                
                // Reset edit state and mark as updated
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        isProfileUpdated = true,
                        hasNicknameChanged = false,
                        hasAvatarChanged = false,
                        avatarBase64 = null,
                        successMessage = "Saved successfully"
                    ) 
                }
                
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "Save failed: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Update nickname
     */
    private suspend fun updateNickname(nickname: String) {
        if (nickname.isBlank()) {
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "Nickname cannot be empty"
                ) 
            }
            return
        }
        
        try {
            // 直接使用UserManager更新昵称
            val result = userManager.updateNickname(nickname)
            result.onSuccess { user ->
                _uiState.update { 
                    it.copy(
                        user = user,
                        successMessage = "Nickname updated"
                    ) 
                }
                Log.d(TAG, "Nickname updated successfully: $nickname")
            }.onFailure { error ->
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to update nickname: ${error.message}"
                    ) 
                }
                Log.e(TAG, "Failed to update nickname", error)
                throw error  // 向上传递异常，阻止后续操作
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update nickname", e)
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "Failed to update nickname: ${e.message}"
                ) 
            }
            throw e
        }
    }
    
    /**
     * 更新头像
     */
    private suspend fun updateAvatar(avatarBase64: String) {
        try {
            // Use UserManager directly to update avatar
            val result = userManager.updateAvatar(avatarBase64)
            result.onSuccess { user ->
                _uiState.update { 
                    it.copy(
                        user = user,
                        successMessage = "Avatar updated"
                    ) 
                }
                Log.d(TAG, "Avatar updated successfully")
            }.onFailure { error ->
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "Failed to update avatar: ${error.message}"
                    ) 
                }
                Log.e(TAG, "Failed to update avatar", error)
                throw error  // 向上传递异常，阻止后续操作
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update avatar", e)
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "Failed to update avatar: ${e.message}"
                ) 
            }
            throw e
        }
    }
    
    /**
     * Get the latest user profile and complete the update process
     */
    private suspend fun refreshUserProfile() {
        try {
            // Use UserManager to get the latest user data from the server
            userManager.fetchUserProfile()
                .onSuccess { user ->
                    // User data is automatically updated to UserManager's data flow
                    // We only need to update the current UI state
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            // user field will be automatically updated through listening to UserManager data flow
                            avatarBase64 = null,
                            hasNicknameChanged = false,
                            hasAvatarChanged = false,
                            successMessage = "Profile updated",
                            isProfileUpdated = true
                        ) 
                    }
                    Log.d(TAG, "Successfully retrieved latest user profile: username=${user.name}, avatar=${user.avatar}")
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to get latest user profile: ${error.message}"
                        ) 
                    }
                    Log.e(TAG, "Failed to get latest user profile", error)
                }
        } catch (e: Exception) {
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "Exception getting latest user profile: ${e.message}"
                ) 
            }
            Log.e(TAG, "Exception getting latest user profile", e)
        }
    }
    
    /**
     * Reset all update states
     */
    fun resetUpdateState() {
        _uiState.update { 
            it.copy(
                isProfileUpdated = false,
                errorMessage = null,
                successMessage = null,
                isAccountDeleted = false
            ) 
        }
    }

    /**
     * Reload user information
     * This method should be called when entering the edit page to load the latest user data
     */
    fun reloadUserInfo() {
        viewModelScope.launch {
            // Reset all edit states
            _uiState.update { 
                it.copy(
                    hasNicknameChanged = false,
                    hasAvatarChanged = false,
                    avatarBase64 = null,
                    isProfileUpdated = false,
                    errorMessage = null,
                    successMessage = null
                ) 
            }
            
            // Get the latest data from user manager
            try {
                val result = userManager.fetchUserProfile()
                result.onSuccess { user ->
                    _uiState.update { 
                        it.copy(
                            user = user,
                            nickname = user.nickname ?: user.name ?: ""
                        ) 
                    }
                    Log.d(TAG, "Successfully loaded latest user data")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load user data", e)
            }
        }
    }
    
    /**
     * Show delete account confirmation dialog
     */
    fun showDeleteAccountConfirmation() {
        _uiState.update {
            it.copy(showDeleteConfirmation = true)
        }
    }
    
    /**
     * Hide delete account confirmation dialog
     */
    fun hideDeleteAccountConfirmation() {
        _uiState.update {
            it.copy(showDeleteConfirmation = false)
        }
    }
    
    /**
     * Delete account
     */
    fun deleteAccount() {
        _uiState.update { 
            it.copy(
                isDeleting = true,
                showDeleteConfirmation = false
            ) 
        }
        
        viewModelScope.launch {
            try {
                val result = userManager.deleteAccount()
                result.onSuccess {
                    _uiState.update { 
                        it.copy(
                            isDeleting = false,
                            isAccountDeleted = true
                        ) 
                    }
                    Log.d(TAG, "Account deleted successfully")
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isDeleting = false,
                            errorMessage = "Failed to delete account: ${error.message}"
                        ) 
                    }
                    Log.e(TAG, "Failed to delete account", error)
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isDeleting = false,
                        errorMessage = "Failed to delete account: ${e.message}"
                    ) 
                }
                Log.e(TAG, "Exception occurred during account deletion", e)
            }
        }
    }
    
    /**
     * Convert Bitmap to Base64 string
     * Add base64 prefix as required by the server
     */
    private fun convertBitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        // Use JPEG format, 85% quality to reduce data size
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val byteArray = outputStream.toByteArray()
        // Return Base64 string in data URI format, as required by the server
        return "data:image/jpeg;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
