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
 * 编辑个人资料的UI状态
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
 * 编辑个人资料页面的ViewModel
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
                    Log.d(TAG, "从UserManager更新用户数据: 用户名=${userData.name}, 头像=${userData.avatar}")
                }
            }
        }
    }



    /**
     * 更新昵称输入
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
     * 保存个人资料更新
     */
    fun saveProfile() {
        val currentState = _uiState.value
        
        if (!currentState.hasNicknameChanged && !currentState.hasAvatarChanged) {
            // 如果没有任何更改，直接返回成功
            _uiState.update { it.copy(isProfileUpdated = true) }
            return
        }
        
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        
        viewModelScope.launch {
            try {
                // 分别处理昵称和头像更新
                if (currentState.hasNicknameChanged) {
                    updateNickname(currentState.nickname)
                }
                
                if (currentState.hasAvatarChanged && currentState.avatarBase64 != null) {
                    updateAvatar(currentState.avatarBase64)
                }
                
                // 获取最新的用户资料
                refreshUserProfile()
                
                // 重置编辑状态并标记为已更新
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        isProfileUpdated = true,
                        hasNicknameChanged = false,
                        hasAvatarChanged = false,
                        avatarBase64 = null,
                        successMessage = "保存成功"
                    ) 
                }
                
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "保存失败: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * 更新昵称
     */
    private suspend fun updateNickname(nickname: String) {
        if (nickname.isBlank()) {
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "昵称不能为空"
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
                        successMessage = "昵称已更新"
                    ) 
                }
                Log.d(TAG, "昵称更新成功: $nickname")
            }.onFailure { error ->
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "更新昵称失败: ${error.message}"
                    ) 
                }
                Log.e(TAG, "更新昵称失败", error)
                throw error  // 向上传递异常，阻止后续操作
            }
        } catch (e: Exception) {
            Log.e(TAG, "更新昵称失败", e)
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "更新昵称失败: ${e.message}"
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
            // 直接使用UserManager更新头像
            val result = userManager.updateAvatar(avatarBase64)
            result.onSuccess { user ->
                _uiState.update { 
                    it.copy(
                        user = user,
                        successMessage = "头像已更新"
                    ) 
                }
                Log.d(TAG, "头像更新成功")
            }.onFailure { error ->
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        errorMessage = "更新头像失败: ${error.message}"
                    ) 
                }
                Log.e(TAG, "更新头像失败", error)
                throw error  // 向上传递异常，阻止后续操作
            }
        } catch (e: Exception) {
            Log.e(TAG, "更新头像失败", e)
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "更新头像失败: ${e.message}"
                ) 
            }
            throw e
        }
    }
    
    /**
     * 获取最新的用户资料并完成更新流程
     */
    private suspend fun refreshUserProfile() {
        try {
            // 使用UserManager从服务器获取最新的用户数据
            userManager.fetchUserProfile()
                .onSuccess { user ->
                    // 用户数据已自动更新到UserManager的数据流
                    // 我们仅需更新当前UI状态
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            // user字段会通过UserManager数据流的监听自动更新
                            avatarBase64 = null,
                            hasNicknameChanged = false,
                            hasAvatarChanged = false,
                            successMessage = "个人资料已更新",
                            isProfileUpdated = true
                        ) 
                    }
                    Log.d(TAG, "获取最新用户资料成功: 用户名=${user.name}, 头像=${user.avatar}")
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            errorMessage = "获取最新用户资料失败: ${error.message}"
                        ) 
                    }
                    Log.e(TAG, "获取最新用户资料失败", error)
                }
        } catch (e: Exception) {
            _uiState.update { 
                it.copy(
                    isLoading = false,
                    errorMessage = "获取最新用户资料异常: ${e.message}"
                ) 
            }
            Log.e(TAG, "获取最新用户资料异常", e)
        }
    }
    
    /**
     * 重置所有更新状态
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
     * 重新加载用户信息
     * 当进入编辑页面时应调用此方法加载最新用户数据
     */
    fun reloadUserInfo() {
        viewModelScope.launch {
            // 重置所有编辑状态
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
            
            // 从用户管理器获取最新数据
            try {
                val result = userManager.fetchUserProfile()
                result.onSuccess { user ->
                    _uiState.update { 
                        it.copy(
                            user = user,
                            nickname = user.nickname ?: user.name ?: ""
                        ) 
                    }
                    Log.d(TAG, "成功加载最新用户数据")
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载用户数据失败", e)
            }
        }
    }
    
    /**
     * 显示删除账号确认对话框
     */
    fun showDeleteAccountConfirmation() {
        _uiState.update {
            it.copy(showDeleteConfirmation = true)
        }
    }
    
    /**
     * 隐藏删除账号确认对话框
     */
    fun hideDeleteAccountConfirmation() {
        _uiState.update {
            it.copy(showDeleteConfirmation = false)
        }
    }
    
    /**
     * 删除账号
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
                    Log.d(TAG, "账号删除成功")
                }.onFailure { error ->
                    _uiState.update { 
                        it.copy(
                            isDeleting = false,
                            errorMessage = "删除账号失败: ${error.message}"
                        ) 
                    }
                    Log.e(TAG, "删除账号失败", error)
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isDeleting = false,
                        errorMessage = "删除账号失败: ${e.message}"
                    ) 
                }
                Log.e(TAG, "删除账号过程中发生异常", e)
            }
        }
    }
    
    /**
     * 将Bitmap转换为Base64字符串
     * 按照服务器要求加上base64前缀
     */
    private fun convertBitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        // 使用JPEG格式，85%质量以减少数据量
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val byteArray = outputStream.toByteArray()
        // 返回data URI格式的Base64字符串，符合服务器要求
        return "data:image/jpeg;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
