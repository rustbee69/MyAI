package com.myai.ui.home

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.datastore.UserPreferences
import com.myai.data.model.Conversation
import com.myai.data.repository.ConversationRepository
import com.myai.ui.user.UserProfileViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * HomeScreen的UI状态类，包含HomeScreen所需的所有UI状态
 */
data class HomeUiState(
    val conversations: List<Conversation> = emptyList(),
    val isConversationsLoading: Boolean = false,
    val username: String = "User",
    val isVip: Boolean = false,
    val avatarUrl: String? = null,
    val vipExpiryDate: Long? = null,
    val isLogoutSuccess: Boolean = false,
    val isProfileLoading: Boolean = false,
    val showProfileSheet: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val showAlternateMessage: Boolean = false,
    val bluetoothBatteryLevel: Int? = null,
    
    // 问候语相关状态
    val greetings: List<String> = emptyList()
)

/**
 * HomeScreenViewModel 负责管理 HomeScreen 相关的业务逻辑和状态
 * 包括侧边抽屉中显示的会话列表和用户资料等
 */
class HomeScreenViewModel(
    private val conversationRepository: ConversationRepository,
    private val userProfileViewModel: UserProfileViewModel
) : ViewModel() {
    
    private val TAG = "HomeScreenViewModel"
    
    // 使用单一的UI状态
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    // 蓝牙相关状态
    private val _isBluetoothConnected = MutableStateFlow(false)
    private val _bluetoothBatteryLevel = MutableStateFlow<Int?>(null)
    private val _showAlternateMessage = MutableStateFlow(false)
    
    // 其他ViewModel的状态观察
    init {
        // 监听用户资料加载状态
        viewModelScope.launch {
            userProfileViewModel.isLoading.collect { isLoading ->
                _uiState.update { it.copy(isProfileLoading = isLoading) }
            }
        }
        
        // 监听登出状态
        viewModelScope.launch {
            userProfileViewModel.logoutSuccess.collect { success ->
                _uiState.update { it.copy(isLogoutSuccess = success) }
            }
        }
        
        // 加载问候语
        loadGreetings()
    }
    
    // ViewModel 初始化时尝试从 Android 上下文获取数据
    init {
        // 如果使用 Koin 初始化时没有上下文，这将在第一次调用 refreshUserProfile 时加载
        // 留空不做初始化，避免在无上下文时引发异常
    }
    
    /**
     * 从 UserPreferences 获取用户数据并更新到状态流
     * 使用 first() 只获取每个 Flow 的第一个值
     */
    private fun updateUserDataFromPreferences(context: Context) {
        viewModelScope.launch {
            try {
                // 获取当前状态的副本
                val currentState = _uiState.value
                var updatedState = currentState
                
                // 使用 try-catch 分别处理每个属性，确保一个属性的失败不影响其他属性
                try {
                    val username = UserPreferences.getUsernameFlow(context).first()
                    updatedState = updatedState.copy(username = username)
                    Log.d(TAG, "更新用户名成功: $username")
                } catch (e: Exception) {
                    Log.e(TAG, "获取用户名失败", e)
                }
                
                try {
                    val isVip = UserPreferences.getVipStatusFlow(context).first()
                    updatedState = updatedState.copy(isVip = isVip)
                    Log.d(TAG, "更新VIP状态成功: $isVip")
                } catch (e: Exception) {
                    Log.e(TAG, "获取VIP状态失败", e)
                }
                
                try {
                    val avatarUrl = UserPreferences.getAvatarUrlFlow(context).first()
                    updatedState = updatedState.copy(avatarUrl = avatarUrl)
                    Log.d(TAG, "更新头像成功: $avatarUrl")
                } catch (e: Exception) {
                    Log.e(TAG, "获取头像失败", e)
                }
                
                //try {
                //    val vipExpiryDate = UserPreferences.getVipExpiryDateFlow(context).first()
                //    updatedState = updatedState.copy(vipExpiryDate = vipExpiryDate)
                //    Log.d(TAG, "更新VIP过期时间成功: $vipExpiryDate")
                //} catch (e: Exception) {
                //    Log.e(TAG, "获取VIP过期时间失败", e)
                //}
                
                // 更新状态
                _uiState.value = updatedState
                
                Log.d(TAG, "从 UserPreferences 更新用户数据完成")
            } catch (e: Exception) {
                Log.e(TAG, "更新用户数据过程中发生异常", e)
            }
        }
    }
    
    /**
     * 获取会话列表
     */
    fun getConversations() {
        viewModelScope.launch {
            // 将加载状态更新为true
            _uiState.update { it.copy(isConversationsLoading = true) }
            
            try {
                val result = conversationRepository.getConversations()
                
                result.onSuccess { conversations ->
                    // 成功获取会话，更新UI状态
                    _uiState.update { it.copy(conversations = conversations) }
                    Log.d(TAG, "加载会话列表成功: ${conversations.size} 条")
                }.onFailure { exception ->
                    Log.e(TAG, "加载会话列表失败", exception)
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载会话列表异常", e)
            } finally {
                // 无论成功与否都将加载状态设置为false
                _uiState.update { it.copy(isConversationsLoading = false) }
            }
        }
    }
    
    /**
     * 刷新用户资料
     */
    fun refreshUserProfile(context: Context) {
        // 调用 UserProfileViewModel 从服务器获取最新的用户信息
        userProfileViewModel.fetchUserProfile(context)
        
        // 然后从 UserPreferences 更新到本地状态
        updateUserDataFromPreferences(context)
    }
    
    /**
     * 执行登出操作
     */
    fun logout(context: Context) {
        userProfileViewModel.logout(context)
    }
    
    /**
     * 重置页面状态
     */
    fun resetState() {
        _uiState.value = HomeUiState()
    }
    
    /**
     * 加载问候语列表
     */
    fun loadGreetings() {
        viewModelScope.launch {
            // 直接加载问候语，无需设置加载状态
            try {
                val result = conversationRepository.getGreetings()
                result.onSuccess { response ->
                    Log.d(TAG, "加载问候语成功: ${response.greetings.size} 条")
                    _uiState.update {
                        it.copy(greetings = response.greetings)
                    }
                }.onFailure { e ->
                    Log.e(TAG, "加载问候语失败", e)
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载问候语异常", e)
            }
        }
    }
    
    /**
     * 显示用户资料底部表单
     */
    fun showProfileSheet() {
        _uiState.update { it.copy(showProfileSheet = true) }
    }
    
    /**
     * 隐藏用户资料底部表单
     */
    fun hideProfileSheet() {
        _uiState.update { it.copy(showProfileSheet = false) }
    }
    
    /**
     * 切换抽屉状态
     */
    fun onDrawerStateChanged(isOpen: Boolean) {
        if (isOpen) {
            // 当抽屉打开时刷新会话列表和用户资料
            viewModelScope.launch {
                getConversations()
            }
        }
    }
    
    /**
     * 更新蓝牙连接状态
     */
    fun updateBluetoothConnection(isConnected: Boolean) {
        _isBluetoothConnected.value = isConnected
        _uiState.update { it.copy(isBluetoothConnected = isConnected) }
    }
    
    /**
     * 更新蓝牙设备电量
     */
    fun updateBluetoothBatteryLevel(batteryLevel: Int?) {
        _bluetoothBatteryLevel.value = batteryLevel
        _uiState.update { it.copy(bluetoothBatteryLevel = batteryLevel) }
    }
    
    /**
     * 切换消息显示
     */
    fun updateMessageDisplay(showAlternate: Boolean) {
        _showAlternateMessage.value = showAlternate
        _uiState.update { it.copy(showAlternateMessage = showAlternate) }
    }
    
    /**
     * 更新整体UI状态
     */
    private fun updateUiState() {
        _uiState.update { currentState ->
            currentState.copy(
                isBluetoothConnected = _isBluetoothConnected.value,
                bluetoothBatteryLevel = _bluetoothBatteryLevel.value,
                showAlternateMessage = _showAlternateMessage.value
            )
        }
    }
}
