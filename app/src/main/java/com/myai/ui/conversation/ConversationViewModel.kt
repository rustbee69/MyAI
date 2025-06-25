package com.myai.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.myai.data.model.Conversation
import com.myai.data.model.Message
import com.myai.data.model.MessageEventType
import com.myai.data.model.MessageRole
import com.myai.data.repository.ConversationRepository
import com.myai.data.repository.SpeechRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

class ConversationViewModel(
    private val conversationId: String? = null,
    private val conversationRepository: ConversationRepository,
    private val speechRepository: SpeechRepository
) : ViewModel() {    
    // 标记用户是否已手动打断，避免重新渲染后续消息
    private var isManuallyInterrupted = false
    
    private val TAG = "ConversationViewModel"
    
    private val _uiStateFlow = MutableStateFlow<ConversationUiState>(ConversationUiState.Success(
        isInitialLoading = true,
    ))
    val uiStateFlow = _uiStateFlow.asStateFlow()
    
    // 会话列表 - 保留为单独状态，因为它不属于当前对话UI状态
    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()
    
    private var viewModelContext: Context? = null
    private var voiceRecorder: VoiceRecorder? = null
    private var hasRecordingPermission = false // 缓存权限状态
    
    // 初始化时检查权限状态，确保在切换屏幕后不会丢失权限状态
    init {
        // 在初始化时更新录音状态，以防录音模式切换时重复请求权限
        viewModelScope.launch {
            viewModelContext?.let { context ->
                hasRecordingPermission = ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                Log.d(TAG, "初始化时权限状态: $hasRecordingPermission")
            }
        }
    }
    
    // 分页参数
    private var currentOffset = 0
    private val pageSize = 10
    private var lastMessageId: String? = null
    private val _isLoadingMore = MutableStateFlow(false)
    private var hasMoreMessages = false
    
    // 当前正在构建的助手消息
    private var currentAssistantMessageId: String? = null
    private val currentAssistantContent = StringBuilder()
    private val currentThinkingContent = StringBuilder()
    
    init {
        viewModelScope.launch {
            if (conversationId != null) {
                loadConversation(conversationId)
            } else {
                createConversation()
            }
        }
    }
    
    /**
     * 创建新会话
     */
    fun createConversation() {
        viewModelScope.launch {
            _uiStateFlow.value = ConversationUiState.Success(isInitialLoading = true,)
            
            try {
                val title = "New Conversation" // 默认标题
                val result = conversationRepository.createConversation(title)
                
                result.onSuccess { conversation ->
                    Log.d(TAG, "创建会话成功: ${conversation.id}")
                    
                    // 更新会话列表
                    _conversations.value = listOf(conversation) + _conversations.value
                    
                    // 新创建的会话直接设置为空消息列表，不需要加载历史消息
                    _uiStateFlow.value = ConversationUiState.Success(
                        messages = emptyList(),
                        conversationId = conversation.id,
                        isLoading = false
                    )
                    
                    // 重置分页状态
                    currentOffset = 0
                    lastMessageId = null
                    hasMoreMessages = false
                    
                    Log.d(TAG, "新会话创建完成，设置空消息列表")
                }.onFailure { exception ->
                    Log.e(TAG, "创建会话失败", exception)
                    _uiStateFlow.value = ConversationUiState.Error("Failed to create conversation: ${exception.message}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "创建会话异常", e)
                _uiStateFlow.value = ConversationUiState.Error("Exception creating conversation: ${e.message}")
            }
        }
    }
    
    /**
     * 加载指定会话
     * 
     * @param conversationId 会话ID
     */
    fun loadConversation(conversationId: String) {
        viewModelScope.launch {
            _uiStateFlow.value = ConversationUiState.Success(isInitialLoading = true,)
            
            try {
                // 直接加载消息，因为我们已经有会话ID
                Log.d(TAG, "开始加载会话: $conversationId")
                loadMessages(conversationId)
            } catch (e: Exception) {
                Log.e(TAG, "加载会话异常", e)
                _uiStateFlow.value = ConversationUiState.Error("Exception loading conversation: ${e.message}")
            }
        }
    }
    
    /**
     * 加载当前会话的消息（只加载一页）
     */
    private fun loadMessages(conversationId: String) {
        viewModelScope.launch {
            try {
                // 获取当前状态
                val currentState = _uiStateFlow.value
                
                // 如果当前是成功状态，则更新为加载中
                if (currentState is ConversationUiState.Success) {
                    _uiStateFlow.value = currentState.copy(isLoading = true)
                }
                
                // 只加载第一页消息
                val result = conversationRepository.getMessages(conversationId, pageSize, null)
                
                result.onSuccess { pair ->
                    val messages = pair.first
                    val hasMore = pair.second
                    
                    Log.d(TAG, "加载历史消息: ${messages.size}条, 还有更多: $hasMore")
                    
                    // 设置分页状态
                    currentOffset = messages.size
                    lastMessageId = messages.minByOrNull { it.timestamp }?.id  // 最早的消息ID用于分页，空列表时为null
                    hasMoreMessages = hasMore
                    
                    // 更新UI状态
                    _uiStateFlow.value = ConversationUiState.Success(
                        messages = messages,
                        conversationId = conversationId,
                        isLoading = false
                    )
                    
                    Log.d(TAG, "完成加载消息: 总共${messages.size}条消息，hasMore=$hasMore")
                    
                }.onFailure { exception ->
                    Log.e(TAG, "加载消息失败", exception)
                    _uiStateFlow.value = ConversationUiState.Error("Failed to load messages: ${exception.message}")
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "加载消息异常", e)
                _uiStateFlow.value = ConversationUiState.Error("Exception loading messages: ${e.message}")
            }
        }
    }
    
    /**
     * 加载更多历史消息
     */
    fun loadMoreMessages() {
        if (_isLoadingMore.value || !hasMoreMessages || lastMessageId == null) return
        
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        val conversationId = currentState.conversationId ?: return
        
        viewModelScope.launch {
            _isLoadingMore.value = true
            
            try {
                val result = conversationRepository.getMessages(conversationId, pageSize, lastMessageId)
                
                result.onSuccess { pair ->
                    val messages = pair.first
                    val hasMore = pair.second
                    
                    if (messages.isNotEmpty()) {
                        // 将较早的消息添加到消息列表的前面
                        _uiStateFlow.value = currentState.copy(
                            messages = messages + currentState.messages,
                        )
                        
                        // 更新最后一条消息ID和是否有更多消息
                        lastMessageId = messages.minByOrNull { it.timestamp }?.id
                        hasMoreMessages = hasMore
                        
                        Log.d(TAG, "加载更多历史消息成功: ${messages.size} 条, 是否有更多: $hasMore")
                    } else {
                        hasMoreMessages = false
                        Log.d(TAG, "没有更多历史消息了")
                    }
                }.onFailure { exception ->
                    Log.e(TAG, "加载更多历史消息失败", exception)
                    _uiStateFlow.value = ConversationUiState.Error("Failed to load more history messages: ${exception.message}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载更多历史消息异常", e)
                _uiStateFlow.value = ConversationUiState.Error("Exception loading more history messages: ${e.message}")
            } finally {
                _isLoadingMore.value = false
            }
        }
    }
    
    /**
     * 切换工作模式 (Working Mode)
     * 1. 如果关闭，同时关闭 Think Deeply 和 Search Online
     * 2. 如果开启，仅开启工作模式
     */
    fun toggleWorkingMode() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        
        if (currentState.workingModeSelected) {
            // 如果当前已经开启，则关闭所有模式
            _uiStateFlow.value = currentState.copy(
                workingModeSelected = false,
                thinkDeeplySelected = false,
                searchOnlineSelected = false
            )
            Log.d(TAG, "关闭工作模式及相关模式")
        } else {
            // 如果当前关闭，则只开启工作模式
            _uiStateFlow.value = currentState.copy(workingModeSelected = true)
            Log.d(TAG, "开启工作模式")
        }
    }
    
    /**
     * 切换深度思考模式 (Think Deeply)
     * 1. 如果开启，同时开启 Working Mode
     * 2. 如果关闭，仅关闭 Think Deeply，保持 Working Mode 开启
     */
    fun toggleThinkDeeply() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        
        if (currentState.thinkDeeplySelected) {
            // 如果当前已经开启，则只关闭深度思考模式
            _uiStateFlow.value = currentState.copy(thinkDeeplySelected = false)
            Log.d(TAG, "关闭深度思考模式")
        } else {
            // 如果当前关闭，则开启深度思考模式和工作模式
            _uiStateFlow.value = currentState.copy(
                thinkDeeplySelected = true,
                workingModeSelected = true
            )
            Log.d(TAG, "开启深度思考模式和工作模式")
        }
    }
    
    /**
     * 切换搜索模式 (Search Online)
     * 1. 如果开启，同时开启 Working Mode
     * 2. 如果关闭，仅关闭 Search Online，保持 Working Mode 开启
     */
    fun toggleSearchOnline() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        
        if (currentState.searchOnlineSelected) {
            // 如果当前已经开启，则只关闭搜索模式
            _uiStateFlow.value = currentState.copy(searchOnlineSelected = false)
            Log.d(TAG, "关闭搜索模式")
        } else {
            // 如果当前关闭，则开启搜索模式和工作模式
            _uiStateFlow.value = currentState.copy(
                searchOnlineSelected = true,
                workingModeSelected = true
            )
            Log.d(TAG, "开启搜索模式和工作模式")
        }
    }
    
    /**
     * 发送消息
     * 
     * @param content 消息内容
     * @param contentTypes 内容类型过滤，可选值：["file", "text", "image"]
     * @param fromVoiceRecording 是否来自语音录音（如果是，则不重复添加用户消息）
     */
    fun sendMessage(content: String, contentTypes: List<String>? = null, fromVoiceRecording: Boolean = false) {
        if (content.isBlank()) return
        
        viewModelScope.launch {
            try {
                // 获取当前状态
                val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return@launch
                val conversationId = currentState.conversationId ?: return@launch
                
                val updatedMessages = if (fromVoiceRecording && temporaryUserMessageId != null) {
                    // 如果是语音录音且存在临时消息，直接使用当前消息列表（临时消息已经被更新）
                    currentState.messages.toMutableList()
                } else {
                    // 普通文本输入，创建新的用户消息
                    val userMessage = Message(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.USER,
                        content = content,
                        timestamp = System.currentTimeMillis()
                    )
                    
                    currentState.messages.toMutableList().apply {
                        add(userMessage)
                    }
                }
                
                // 创建初始的助手消息
                currentAssistantMessageId = "temp_${UUID.randomUUID()}"
                currentAssistantContent.clear()
                
                val assistantMessage = Message(
                    id = currentAssistantMessageId!!,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    timestamp = System.currentTimeMillis()
                )
                
                // 添加助手消息到消息列表
                updatedMessages.add(assistantMessage)
                
                // 更新UI状态，立即设置为正在接收响应
                Log.d(TAG, "设置isReceivingResponse=true, 开始接收AI响应")
                _uiStateFlow.value = currentState.copy(
                    messageInput = "",
                    messages = updatedMessages,
                    isReceivingResponse = true,
                    currentGeneratingMessageId = currentAssistantMessageId, // 设置当前正在生成的消息ID
                    error = null // 清除错误
                )
                
                Log.d(TAG, "消息已发送，立即设置isReceivingResponse=true, 初始助手消息已创建")
                
                // 清理临时消息ID（如果存在）
                temporaryUserMessageId = null
                
                // 发送消息到服务器，并传递三个模式状态
                try {
                    // 使用EventSource流式响应处理（真正实时SSE）
                    Log.d(TAG, "开始收集消息事件流...")
                    Log.d(TAG, "发送模式状态: workingMode=${currentState.workingModeSelected}, 思考模式=${currentState.thinkDeeplySelected}, 搜索模式=${currentState.searchOnlineSelected}")
                    conversationRepository.sendMessageWithEventSource(
                        conversationId = conversationId,
                        content = content,
                        contentTypes = contentTypes,
                        isWorkingMode = currentState.workingModeSelected,
                        isThinkDeepMode = currentState.thinkDeeplySelected,
                        isSearchMode = currentState.searchOnlineSelected
                    ).collect { event ->
                        Log.d(TAG, "收到消息事件: type=${event.type}, id=${event.id}, content_length=${event.content?.length ?: 0}")
                        when (event.type) {
                            MessageEventType.USER_MESSAGE -> {
                                // 用户消息确认，不需要特殊处理
                                Log.d(TAG, "用户消息确认: ${event.id}")
                            }
                            MessageEventType.THINKING_START -> {
                                // 思考开始
                                Log.d(TAG, "思考开始: ${event.id}")
                                currentThinkingContent.clear()
                                
                                // 更新UI状态以显示思考开始
                                val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return@collect
                                if (!currentState.isReceivingResponse) {
                                    _uiStateFlow.value = currentState.copy(isReceivingResponse = true)
                                }
                            }
                            MessageEventType.THINKING_DELTA -> {
                                // 思考内容增量更新
                                Log.d(TAG, "思考内容增量: ${event.thinkingContent?.length ?: 0} 字符")
                                
                                event.thinkingContent?.let { thinkingDelta ->
                                    currentThinkingContent.append(thinkingDelta)
                                    updateCurrentAssistantMessageWithThinking()
                                }
                            }
                            MessageEventType.THINKING_END -> {
                                // 思考结束
                                Log.d(TAG, "思考结束: ${event.id}")
                                // 思考内容保留在消息中，等待后续的答案内容
                            }
                            MessageEventType.ASSISTANT_MESSAGE_START -> {
                                // 助手消息开始
                                Log.d(TAG, "助手消息开始: ${event.id}")
                                // 更新助手消息ID并更新消息列表
                                if (event.id != null) {
                                    val oldId = currentAssistantMessageId
                                    currentAssistantMessageId = event.id
                                    
                                    // 更新消息列表中的消息ID
                                    val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return@collect
                                    val messages = currentState.messages.toMutableList()
                                    val assistantIndex = messages.indexOfFirst { it.id == oldId }
                                    
                                    if (assistantIndex != -1) {
                                        val assistantMessage = messages[assistantIndex]
                                        messages[assistantIndex] = assistantMessage.copy(id = event.id)
                                        _uiStateFlow.value = currentState.copy(messages = messages,)
                                        Log.d(TAG, "已更新助手消息ID: $oldId -> ${event.id}")
                                    } else {
                                        Log.e(TAG, "未找到要更新的助手消息，ID: $oldId")
                                    }
                                }
                            }
                            MessageEventType.ASSISTANT_MESSAGE_DELTA -> {
                                // 收到内容片段
                                Log.d(TAG, "处理 ASSISTANT_MESSAGE_DELTA 事件, id: ${event.id}")
                                
                                // 如果当前没有活跃的助手消息且已请求停止生成，则忽略后续消息
                                if (currentAssistantMessageId == null) {
                                    Log.d(TAG, "已打断消息生成，忽略后续 DELTA 事件")
                                    return@collect
                                }
                                
                                event.content?.let { content ->
                                    Log.d(TAG, "追加内容: ${content.length} 字符")
                                    currentAssistantContent.append(content)
                                    Log.d(TAG, "当前 currentAssistantContent 长度: ${currentAssistantContent.length}")
                                    
                                    // 检查当前状态
                                    val currentState = _uiStateFlow.value as? ConversationUiState.Success
                                    Log.d(TAG, "当前状态 - isReceivingResponse: ${currentState?.isReceivingResponse}")
                                    if (currentState != null && !currentState.isReceivingResponse) {
                                        Log.d(TAG, "状态不正确，重新设置isReceivingResponse=true")
                                        _uiStateFlow.value = currentState.copy(isReceivingResponse = true)
                                    }
                                    
                                    // 更新当前助手消息内容
                                    updateCurrentAssistantMessage()
                                } ?: Log.d(TAG, "ASSISTANT_MESSAGE_DELTA 事件内容为空")
                            }
                            MessageEventType.ASSISTANT_MESSAGE_COMPLETE -> {
                                // 助手消息完成
                                Log.d(TAG, "收到 ASSISTANT_MESSAGE_COMPLETE 事件")
                                val successState = _uiStateFlow.value as? ConversationUiState.Success
                                Log.d(TAG, "当前 isReceivingResponse 状态: ${successState?.isReceivingResponse}")
                                
                                // 更新最终消息内容
                                event.content?.let { finalContent ->
                                    Log.d(TAG, "助手消息完成，最终内容长度: ${finalContent.length}")
                                    val messages = (_uiStateFlow.value as? ConversationUiState.Success)?.messages?.toMutableList() ?: return@let
                                    val assistantIndex = messages.indexOfLast { it.id == currentAssistantMessageId }
                                    
                                    if (assistantIndex != -1) {
                                        val finalThinkingContent = if (currentThinkingContent.isNotEmpty()) currentThinkingContent.toString() else event.thinkingContent
                                        messages[assistantIndex] = messages[assistantIndex].copy(
                                            content = finalContent,
                                            thinkingContent = finalThinkingContent
                                        )
                                        (_uiStateFlow.value as? ConversationUiState.Success)?.let { state ->
                                            _uiStateFlow.value = state.copy(messages = messages)
                                            Log.d(TAG, "更新助手消息最终内容成功，思考内容: ${finalThinkingContent?.length ?: 0} 字符")
                                        }
                                    } else {
                                        Log.e(TAG, "未找到要更新的助手消息，ID: $currentAssistantMessageId")
                                    }
                                }
                                
                                // 标记响应接收完成并重置语音处理状态
                                successState?.let {
                                    _uiStateFlow.value = it.copy(
                                        isReceivingResponse = false,
                                        isProcessingVoice = false,  // 重置语音处理状态
                                        currentGeneratingMessageId = null // 清除当前生成消息ID
                                    )
                                    Log.d(TAG, "设置 isReceivingResponse = false, isProcessingVoice = false, currentGeneratingMessageId = null")
                                }
                                
                                // 重置助手消息状态
                                currentAssistantMessageId = null
                                currentAssistantContent.clear()
                                currentThinkingContent.clear()
                                Log.d(TAG, "重置助手消息状态")
                            }
                            MessageEventType.DONE -> {
                                // 响应结束事件
                                Log.d(TAG, "收到 DONE 事件，消息流结束")
                                
                                // 如果当前有活跃的助手消息但内容为空，说明接口直接返回了DONE而没有实际内容
                                // 这种情况下需要移除这个空的助手消息
                                currentAssistantMessageId?.let { assistantId ->
                                    val currentState = _uiStateFlow.value as? ConversationUiState.Success
                                    currentState?.let { state ->
                                        val messages = state.messages.toMutableList()
                                        val assistantIndex = messages.indexOfLast { it.id == assistantId }
                                        
                                        if (assistantIndex != -1) {
                                            val assistantMessage = messages[assistantIndex]
                                            if (assistantMessage.content.isBlank() && assistantMessage.thinkingContent.isNullOrBlank()) {
                                                // 移除空的助手消息
                                                messages.removeAt(assistantIndex)
                                                Log.d(TAG, "移除空的助手消息: $assistantId")
                                                
                                                _uiStateFlow.value = state.copy(messages = messages)
                                            }
                                        }
                                    }
                                }
                                
                                // 标记响应接收完成并重置语音处理状态
                                val successState = _uiStateFlow.value as? ConversationUiState.Success
                                Log.d(TAG, "DONE事件处理前 isReceivingResponse: ${successState?.isReceivingResponse}, isProcessingVoice: ${successState?.isProcessingVoice}")
                                successState?.let {
                                    _uiStateFlow.value = it.copy(
                                        isReceivingResponse = false,
                                        isProcessingVoice = false,  // 重置语音处理状态
                                        currentGeneratingMessageId = null // 清除当前生成消息ID
                                    )
                                    Log.d(TAG, "DONE事件后设置 isReceivingResponse = false, isProcessingVoice = false, currentGeneratingMessageId = null")
                                }
                                
                                // 重置助手消息状态
                                currentAssistantMessageId = null
                                currentAssistantContent.clear()
                                currentThinkingContent.clear()
                                Log.d(TAG, "DONE事件重置助手消息状态")
                            }
                            MessageEventType.ERROR -> {
                                // 错误事件处理
                                Log.e(TAG, "收到错误事件: ${event.content}")
                                
                                val errorState = _uiStateFlow.value as? ConversationUiState.Success
                                errorState?.let {
                                    _uiStateFlow.value = it.copy(
                                        error = event.content ?: "未知错误",
                                        isReceivingResponse = false,
                                        isProcessingVoice = false,
                                        currentGeneratingMessageId = null
                                    )
                                }
                                
                                // 重置助手消息状态
                                currentAssistantMessageId = null
                                currentAssistantContent.clear()
                                currentThinkingContent.clear()
                                Log.d(TAG, "错误事件重置助手消息状态")
                            }
                        }
                    }
                } catch (e: Exception) {
                    // 发送消息失败
                    val errorState = _uiStateFlow.value as? ConversationUiState.Success
                    errorState?.let {
                        _uiStateFlow.value = it.copy(
                            error = "Failed to send message: ${e.message}",
                        )
                    }
                    
                    Log.e(TAG, "发送消息失败", e)
                }
            } catch (e: Exception) {
                // 处理异常
                val errorState = _uiStateFlow.value as? ConversationUiState.Success
                errorState?.let {
                    _uiStateFlow.value = it.copy(
                        error = "Exception sending message: ${e.message}",
                    )
                }
                
                Log.e(TAG, "发送消息异常", e)
            }
        }
    }
    
    /**
     */
    fun clearError() {
        val currentState = _uiStateFlow.value
        if (currentState is ConversationUiState.Success) {
            _uiStateFlow.value = currentState.copy()
        }
    }
    
    // 此方法已不再需要，状态直接通过_uiStateFlow更新
    
    /**
     * 更新消息输入
     */
    fun updateMessageInput(input: String) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(messageInput = input,)
    }
    
    /**
     * 更新语音模式
     * 只切换UI状态，不检查权限或开始录音
     */
    fun updateVoiceMode(enabled: Boolean) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(isVoiceMode = enabled,)
    }
    
    /**
     * 检查是否有录音权限
     */
    fun hasRecordPermission(context: Context): Boolean {
        // 如果已经缓存了权限状态，直接返回
        if (hasRecordingPermission) {
            return true
        }
        
        // 否则检查实际权限状态
        if (voiceRecorder == null) {
            voiceRecorder = VoiceRecorder(context)
        }
        return voiceRecorder?.hasRecordPermission() == true
    }
    
    /**
     * 请求录音权限
     * 触发权限请求对话框
     */
    fun requestRecordingPermission() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(
            uiEvent = ConversationUiEvent.NEED_MIC_PERMISSION,
        )
    }
    
    /**
     * 更新录音权限状态
     * 当用户授予麦克风权限后调用
     */
    fun updateRecordingPermissionStatus(granted: Boolean) {
        hasRecordingPermission = granted
        Log.d(TAG, "录音权限状态已更新: $granted")
        
        // 如果授予了权限，自动切换到语音模式
        if (granted) {
            val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
            // 切换到语音模式并清除事件
            _uiStateFlow.value = currentState.copy(
                isVoiceMode = true,
                // 确保清除事件
            )
        }
    }
    
    /**
     * 清除当前的UI事件
     * 用于避免事件被重复处理
     */
    fun clearUiEvent() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        if (currentState.uiEvent != ConversationUiEvent.NONE) {
            _uiStateFlow.value = currentState.copy(
                uiEvent = ConversationUiEvent.NONE
            )
        }
    }
    
    /**
     * 清除错误状态
     */
    fun clearErrorState() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        if (currentState.error != null) {
            _uiStateFlow.value = currentState.copy(
                error = null
            )
        }
    }
    
    /**
     * 更新深度思考模式
     */
    fun updateThinkDeeplyMode(selected: Boolean) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(thinkDeeplySelected = selected,)
    }
    
    /**
     * 更新在线搜索模式
     */
    fun updateSearchOnlineMode(selected: Boolean) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(searchOnlineSelected = selected,)
    }
    
    /**
     * 更新工作模式
     */
    fun updateWorkingMode(selected: Boolean) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        _uiStateFlow.value = currentState.copy(workingModeSelected = selected,)
    }
    
    /**
     * 开始语音录制
     * 只有在实际开始录音时才检查权限
     * 如果没有权限，将设置error状态来触发权限请求
     */
    fun startVoiceRecording(context: Context) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        if (currentState.isRecording) return
        
        // 保存上下文以便后续使用
        viewModelContext = context
        
        // 初始化录音器
        if (voiceRecorder == null) {
            voiceRecorder = VoiceRecorder(context)
        }
        
        // 如果已经获得过权限，直接开始录音
        if (hasRecordingPermission) {
            startRecordingWithPermission(currentState)
            return
        }
        
        // 首次使用时检查权限
        if (voiceRecorder?.hasRecordPermission() == true) {
            // 有权限，记录权限状态并开始录音
            hasRecordingPermission = true
            startRecordingWithPermission(currentState)
        } else {
            // 没有权限，设置error状态触发权限请求对话框
            _uiStateFlow.value = currentState.copy(error = "Microphone permission required",)
        }
    }
    
    /**
     * 在有权限的情况下开始录音
     */
    private fun startRecordingWithPermission(currentState: ConversationUiState.Success) {
        viewModelScope.launch {
            // 更新为录音状态
            _uiStateFlow.value = currentState.copy(isRecording = true,)
            
            try {
                // 使用返回数据流的方法
                voiceRecorder?.startRecordingWithFlow()?.collectLatest { amplitude ->
                    val recordingState = _uiStateFlow.value as? ConversationUiState.Success
                    recordingState?.let {
                        _uiStateFlow.value = it.copy(voiceAmplitude = amplitude.toFloat(),)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "语音录制异常: ${e.message}", e)
                val errorState = _uiStateFlow.value as? ConversationUiState.Success
                errorState?.let {
                    _uiStateFlow.value = it.copy(
                        error = "Voice recording exception: ${e.message}",
                    )
                }
            } finally {
                val finalState = _uiStateFlow.value as? ConversationUiState.Success
                finalState?.let {
                    _uiStateFlow.value = it.copy()
                }
            }
        }
    }
    
    /**
     * 取消语音录制
     * 在用户上划取消录音时调用此方法
     */
    fun cancelVoiceRecording() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        if (!currentState.isRecording) return
        
        // 立即更新UI状态，将isRecording设置为false，确保录音界面立即消失
        _uiStateFlow.value = currentState.copy(
            isRecording = false,  // 录音状态关闭，立即隐藏录音界面
            voiceAmplitude = 0f    // 重置振幅值
        )
        
        Log.d(TAG, "取消录音: 用户上划取消录音")
        
        viewModelScope.launch {
            try {
                // 停止录音但不处理录音文件
                val audioFile = voiceRecorder?.stopRecording()
                
                // 删除临时文件（如果存在）
                audioFile?.let {
                    if (it.exists()) {
                        it.delete()
                        Log.d(TAG, "已删除取消的录音文件: ${it.absolutePath}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "取消录音异常: ${e.message}", e)
            }
        }
    }
    
    // 保存临时用户消息的ID，用于后续更新
    private var temporaryUserMessageId: String? = null
    
    /**
     * 停止语音录制并处理录音
     */
    fun stopVoiceRecording() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        if (!currentState.isRecording) return
        
        // 立即更新UI状态，将isRecording设置为false，确保录音界面立即消失
        // 同时设置isProcessingVoice为true，开始语音处理流程
        _uiStateFlow.value = currentState.copy(
            isRecording = false,       // 录音状态关闭，立即隐藏录音界面
            voiceAmplitude = 0f,      // 重置振幅值
            isProcessingVoice = true  // 开始语音处理流程（转录+发送消息）
        )
        
        Log.d(TAG, "停止录音: 已立即隐藏录音界面，开始语音处理流程")
        
        // 1. 立即显示一条带有加载状态的用户消息（三个点）
        addTemporaryUserMessage("...")
        
        viewModelScope.launch {
            try {
                // 停止录音
                val audioFile = voiceRecorder?.stopRecording()
                
                // 如果没有录音文件，直接返回
                if (audioFile == null || !audioFile.exists()) {
                    Log.e(TAG, "录音文件不存在")
                    // 删除临时消息并显示错误
                    removeTemporaryUserMessage()
                    _uiStateFlow.value = (_uiStateFlow.value as? ConversationUiState.Success)?.copy(
                        error = "Recording time too short or file lost",
                    ) ?: return@launch
                    return@launch
                }
                
                // 将录音文件发送给服务器进行转写
                Log.d(TAG, "开始转写语音，文件大小: ${audioFile.length()} 字节")
                
                // 新增提示词，帮助模型理解上下文
                val prompt = if (currentState.messages.isNotEmpty()) {
                    // 拿最近几条消息作为提示词
                    currentState.messages.takeLast(3).joinToString("\n") { "${if (it.isUserMessage) "User" else "AI"}: ${it.content}" }
                } else null
                
                val result = speechRepository.transcribeSpeech(
                    audioFile = audioFile,
                    prompt = prompt
                )
                
                // 删除临时文件
                audioFile.delete()
                
                result.fold(
                    onSuccess = { transcribedText ->
                        if (transcribedText.isNotBlank()) {
                            // 2. 当转写完成后，更新临时消息内容
                            updateTemporaryUserMessage(transcribedText)
                            
                            // 3. 转录成功，重置语音处理状态（因为即将开始AI响应阶段）
                            val currentState = _uiStateFlow.value as? ConversationUiState.Success
                            currentState?.let {
                                _uiStateFlow.value = it.copy(isProcessingVoice = false)
                                Log.d(TAG, "转录成功，重置isProcessingVoice状态")
                            }
                            
                            // 4. 自动发送转写的消息（标记为来自语音录音）
                            sendMessage(transcribedText, fromVoiceRecording = true)
                        } else {
                            // 转写结果为空，删除临时消息并重置语音处理状态
                            removeTemporaryUserMessage()
                            _uiStateFlow.value = (_uiStateFlow.value as? ConversationUiState.Success)?.copy(
                                error = "Could not recognize voice content, please try again",
                                isProcessingVoice = false  // 重置语音处理状态
                            ) ?: return@fold
                        }
                    },
                    onFailure = { error ->
                        Log.e(TAG, "Voice transcription failed: ${error.message}")
                        // 删除临时消息并显示错误，重置语音处理状态
                        removeTemporaryUserMessage()
                        _uiStateFlow.value = (_uiStateFlow.value as? ConversationUiState.Success)?.copy(
                            error = "Voice transcription failed: ${error.message}",
                            isProcessingVoice = false  // 重置语音处理状态
                        ) ?: return@fold
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "停止录音异常: ${e.message}", e)
                // 删除临时消息并重置语音处理状态
                removeTemporaryUserMessage()
                val errorState = _uiStateFlow.value as? ConversationUiState.Success
                errorState?.let {
                    _uiStateFlow.value = it.copy(
                        error = "Exception stopping recording: ${e.message}",
                        isProcessingVoice = false  // 重置语音处理状态
                    )
                }
            }
        }
    }
    
    /**
     * 添加临时用户消息（显示加载状态）
     */
    fun addTemporaryUserMessage(content: String) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        
        // 创建临时用户消息
        temporaryUserMessageId = "temp_user_${UUID.randomUUID()}"
        val temporaryMessage = Message(
            id = temporaryUserMessageId!!,
            role = MessageRole.USER,
            content = content,
            timestamp = System.currentTimeMillis()
        )
        
        // 将临时消息添加到消息列表
        val updatedMessages = currentState.messages.toMutableList().apply {
            add(temporaryMessage)
        }
        
        _uiStateFlow.value = currentState.copy(messages = updatedMessages)
        
        Log.d(TAG, "添加临时用户消息: $content, ID: $temporaryUserMessageId")
    }
    
    /**
     * 更新临时用户消息的内容
     */
    fun updateTemporaryUserMessage(newContent: String) {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        val tempId = temporaryUserMessageId ?: return
        
        // 找到并更新临时消息
        val updatedMessages = currentState.messages.map { message ->
            if (message.id == tempId) {
                message.copy(content = newContent)
            } else {
                message
            }
        }
        
        _uiStateFlow.value = currentState.copy(messages = updatedMessages)
        
        Log.d(TAG, "更新临时用户消息: $newContent, ID: $tempId")
        
        // 注意：不在这里清理临时消息ID，要在sendMessage中清理，避免重复消息问题
    }
    
    /**
     * 删除临时用户消息
     */
    private fun removeTemporaryUserMessage() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        val tempId = temporaryUserMessageId ?: return
        
        // 从消息列表中删除临时消息
        val updatedMessages = currentState.messages.filter { it.id != tempId }
        
        _uiStateFlow.value = currentState.copy(messages = updatedMessages)
        
        Log.d(TAG, "删除临时用户消息, ID: $tempId")
        
        // 清理临时消息ID
        temporaryUserMessageId = null
    }
    
    /**
     * 设置ViewModel的Context
     * 用于需要Context的操作，如语音录制
     */
    fun setViewModelContext(context: Context) {
        this.viewModelContext = context
    }
    
    /**
     * 更新当前正在构建的助手消息内容
     * 这个方法会在收到新的内容片段时被调用，用于增量更新UI
     */
    private fun updateCurrentAssistantMessage() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        val messageId = currentAssistantMessageId ?: return
        val currentContent = currentAssistantContent.toString()
        
        // 创建新的消息列表
        val updatedMessages = currentState.messages.map { message ->
            if (message.id == messageId) {
                message.copy(content = currentContent)
            } else {
                message
            }
        }
        
        // 更新UI状态
        _uiStateFlow.value = currentState.copy(messages = updatedMessages,)
        
        Log.d(TAG, "更新助手消息成功，当前长度: ${currentContent.length}")
    }
    
    /**
     * 更新当前正在构建的助手消息内容（包含思考内容）
     */
    private fun updateCurrentAssistantMessageWithThinking() {
        val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return
        val messageId = currentAssistantMessageId ?: return
        val currentContent = currentAssistantContent.toString()
        val thinkingContent = if (currentThinkingContent.isNotEmpty()) currentThinkingContent.toString() else null
        
        // 创建新的消息列表
        val updatedMessages = currentState.messages.map { message ->
            if (message.id == messageId) {
                message.copy(
                    content = currentContent,
                    thinkingContent = thinkingContent
                )
            } else {
                message
            }
        }
        
        // 更新UI状态
        _uiStateFlow.value = currentState.copy(messages = updatedMessages,)
        
        Log.d(TAG, "更新助手消息（含思考）成功，内容长度: ${currentContent.length}，思考长度: ${thinkingContent?.length ?: 0}")
    }
    
    /**
     * 取消正在生成的AI消息响应
     * 在用户点击打断按钮时调用
     */
    fun onInterrupt() {
        viewModelScope.launch {
            try {
                val currentState = _uiStateFlow.value as? ConversationUiState.Success ?: return@launch
                val conversationId = currentState.conversationId ?: return@launch
                
                Log.d(TAG, "发送取消生成请求: $conversationId")
                
                // 获取当前的助手消息 ID
                val messageToInterrupt = currentAssistantMessageId
                Log.d(TAG, "准备打断消息 ID: $messageToInterrupt")
                
                // 立即更新UI状态，停止接收响应并记录被打断消息
                _uiStateFlow.value = currentState.copy(
                    isReceivingResponse = false,
                    interruptedMessageId = messageToInterrupt // 记录被打断消息的ID
                )
                
                // 立即清理当前助手消息状态，这样后续的消息事件将被忽略
                Log.d(TAG, "立即清除currentAssistantMessageId: $currentAssistantMessageId")
                currentAssistantMessageId = null
                currentAssistantContent.clear()
                currentThinkingContent.clear()
                
                // 调用API取消消息生成
                conversationRepository.cancelMessageGeneration(conversationId).onSuccess {
                    Log.d(TAG, "取消生成成功")
                }.onFailure { error ->
                    Log.e(TAG, "取消生成失败: ${error.message}")
                    _uiStateFlow.value = currentState.copy(
                        error = "取消消息生成失败: ${error.message}",
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "取消生成异常", e)
                val currentState = _uiStateFlow.value as? ConversationUiState.Success
                currentState?.let {
                    _uiStateFlow.value = it.copy(
                        error = "取消生成异常: ${e.message}",
                    )
                }
            }
        }
    }
}
