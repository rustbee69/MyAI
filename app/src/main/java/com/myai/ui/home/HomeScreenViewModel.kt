package com.myai.ui.home

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Conversation
import com.myai.data.repository.ConversationRepository
import com.myai.data.user.IUserManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val showBottomSheet: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val showAlternateMessage: Boolean = false,
    val bluetoothBatteryLevel: Int? = null,
    
    // 问候语相关状态
    val greetings: List<String> = emptyList(),
    
    // 当前激活的AI角色名称
    val activeRoleName: String = ""
)

/**
 * HomeScreenViewModel 负责管理 HomeScreen 相关的业务逻辑和状态
 * 包括侧边抽屉中显示的会话列表和用户资料等
 */
class HomeScreenViewModel(
    private val conversationRepository: ConversationRepository,
    private val userManager: IUserManager
) : ViewModel() {
    
    private val TAG = "HomeScreenViewModel"
    
    // 使用单一的UI状态
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    
    // 蓝牙相关状态
    private val _isBluetoothConnected = MutableStateFlow(false)
    private val _bluetoothBatteryLevel = MutableStateFlow<Int?>(null)
    private val _showAlternateMessage = MutableStateFlow(false)
    
    // 初始化
    init {
        // 监听用户数据变化，直接从UserManager获取
        viewModelScope.launch {
            // 增加延迟，等待UserManager的初始化完成
            delay(300)
            
            // 先检查令牌是否存在，确认用户登录状态
            val isLoggedIn = userManager.isUserLoggedIn()
            Log.d(TAG, "检查用户登录状态: $isLoggedIn")
            
            if (!isLoggedIn) {
                // 确认用户确实未登录
                _uiState.update { it.copy(isLogoutSuccess = true) }
                Log.d(TAG, "确认用户未登录：无令牌")
                return@launch
            }
            
            userManager.getUserFlow().collect { user ->
                user?.let { userData ->
                    _uiState.update {
                        it.copy(
                            username = userData.name ?: it.username,
                            isVip = userData.isVip,
                            avatarUrl = userData.avatar ?: it.avatarUrl,
                            vipExpiryDate = userData.vipExpiryDate,
                            // 当用户信息更新时，我们不视为登出成功
                            isLogoutSuccess = false
                        )
                    }
                    Log.d(
                        TAG,
                        "从UserManager更新了用户数据: 用户名=${userData.name}, 头像=${userData.avatar}"
                    )
                } ?: run {
                    // 如果有令牌但用户数据为null，可能是数据尚未加载完成
                    Log.d(TAG, "用户数据为空但令牌存在，尝试刷新用户资料")
                    refreshUserProfile()
                }
            }
        }
        
        // 监听活跃角色名称的变化
        viewModelScope.launch {
            userManager.getActiveRoleNameFlow().collect { roleName ->
                _uiState.update { currentState ->
                    currentState.copy(activeRoleName = roleName)
                }
                Log.d(TAG, "从UserManager更新了活跃角色名称: $roleName")
            }
        }
        
        // 加载角色信息
        loadRoles()
        
        // 加载问候语
        loadGreetings()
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
    fun refreshUserProfile() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "开始从服务器获取用户信息")
                _uiState.update { it.copy(isProfileLoading = true) }
                
                userManager.fetchUserProfile()
                    .onSuccess { user ->
                        Log.d(TAG, "用户信息获取成功: 用户名=${user.name}, 头像=${user.avatar}")
                    }
                    .onFailure { error ->
                        Log.e(TAG, "用户信息获取失败", error)
                    }
            } finally {
                _uiState.update { it.copy(isProfileLoading = false) }
            }
        }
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
        _uiState.update { it.copy(showBottomSheet = true) }
    }
    
    /**
     * 隐藏用户资料底部表单
     */
    fun hideProfileSheet() {
        _uiState.update { it.copy(showBottomSheet = false) }
    }
    
    /**
     * 切换抽屉状态
     */
    fun onDrawerStateChanged(isOpen: Boolean, context: Context? = null) {
        if (isOpen) {
            // 当抽屉打开时刷新会话列表、用户资料和角色信息
            viewModelScope.launch {
                getConversations()
                refreshUserProfile()
            }
        }
        loadRoles()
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
     * 加载角色信息
     */
    fun loadRoles() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "开始获取角色列表")
                val result = userManager.getRoles()
                
                result.onSuccess { roles ->
                    Log.d(TAG, "加载角色列表成功: ${roles.size} 个角色")
                    // 角色列表已经在UserManager中处理，这里只需更新activeRoleName
                    val activeRoleName = userManager.getActiveRoleName()
                    if (activeRoleName != null) {
                        _uiState.update { it.copy(activeRoleName = activeRoleName) }
                        Log.d(TAG, "当前激活角色: $activeRoleName")
                        
                        // 当角色名称变化时，需要刷新问候语，因为问候语中可能包含角色名称
                        loadGreetings()
                    }
                }.onFailure { exception ->
                    Log.e(TAG, "加载角色列表失败", exception)
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载角色列表异常", e)
            }
        }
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
