package com.myai.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object UserPreferences {
    private const val DATASTORE_NAME = "user_preferences"
    private val Context.dataStore by preferencesDataStore(name = DATASTORE_NAME)
    
    private val KEY_USERNAME = stringPreferencesKey("username")
    private val KEY_IS_VIP = booleanPreferencesKey("is_vip")
    private val KEY_AVATAR_URL = stringPreferencesKey("avatar_url")
    private val KEY_EMAIL = stringPreferencesKey("email")
    private val KEY_ENABLE_HISTORY_CONTEXT = booleanPreferencesKey("enable_history_context")
    private val KEY_ENABLE_KNOWLEDGE_BASE = booleanPreferencesKey("enable_knowledge_base")
    private val KEY_LANGUAGE = stringPreferencesKey("language")
    private val KEY_ACTIVE_ROLE_ID = stringPreferencesKey("active_role_id")
    private val KEY_ACTIVE_ROLE_NAME = stringPreferencesKey("active_role_name")
    
    // Save username
    suspend fun saveUsername(context: Context, username: String) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_USERNAME] = username
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putString(KEY_USERNAME.name, username).apply()
    }
    
    // Get username flow
    fun getUsernameFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_USERNAME] ?: "User"
        }
        
    // 获取名称(同步方法)
    fun getUsername(context: Context): String {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USERNAME.name, "User") ?: "User"
    }
    
    // Save VIP status
    suspend fun saveVipStatus(context: Context, isVip: Boolean) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_VIP] = isVip
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putBoolean(KEY_IS_VIP.name, isVip).apply()
    }
    
    // Get VIP status flow
    fun getVipStatusFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_IS_VIP] ?: false
        }
    
    // 获取VIP状态(同步方法)
    fun getVipStatus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_IS_VIP.name, false)
    }
        
    // Save avatar URL
    suspend fun saveAvatarUrl(context: Context, avatarUrl: String) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_AVATAR_URL] = avatarUrl
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putString(KEY_AVATAR_URL.name, avatarUrl).apply()
    }
    
    // Get avatar URL flow
    fun getAvatarUrlFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_AVATAR_URL]
        }
    
    // 获取头像URL(同步方法)
    fun getAvatarUrl(context: Context): String? {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_AVATAR_URL.name, null)
    }
    
    // 保存邮箱
    suspend fun saveEmail(context: Context, email: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EMAIL] = email
        }
    }
    
    // 获取邮箱Flow
    fun getEmailFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_EMAIL]
        }
        
    // 清除所有用户数据
    suspend fun clearUserData(context: Context) {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_IS_VIP)
            prefs.remove(KEY_AVATAR_URL)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_ENABLE_HISTORY_CONTEXT)
            prefs.remove(KEY_ENABLE_KNOWLEDGE_BASE)
            prefs.remove(KEY_ACTIVE_ROLE_ID)
            prefs.remove(KEY_ACTIVE_ROLE_NAME)
            // Don't remove language preference when logging out
            // prefs.remove(KEY_LANGUAGE)
        }
    }
    
    // 保存是否开启历史对话作为知识库
    suspend fun saveEnableHistoryContext(context: Context, enabled: Boolean) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_HISTORY_CONTEXT] = enabled
        }
    }
    
    // 获取是否开启历史对话作为知识库的流
    fun getEnableHistoryContextFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ENABLE_HISTORY_CONTEXT] ?: false
        }
    
    // 获取是否开启历史对话作为知识库(同步方法)
    fun getEnableHistoryContext(context: Context): Boolean {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLE_HISTORY_CONTEXT.name, false)
    }
    
    // 保存是否开启知识库
    suspend fun saveEnableKnowledgeBase(context: Context, enabled: Boolean) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_KNOWLEDGE_BASE] = enabled
        }
    }
    
    // 获取是否开启知识库的流
    fun getEnableKnowledgeBaseFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ENABLE_KNOWLEDGE_BASE] ?: false
        }
    
    // 获取是否开启知识库(同步方法)
    fun getEnableKnowledgeBase(context: Context): Boolean {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLE_KNOWLEDGE_BASE.name, false)
    }
        
    // Get VIP remaining days 
    fun getVipRemainingDays(expiryDateStr: String?): Int {
        if (expiryDateStr == null) return 0
        
        return try {
            // 解析过期日期字符串
            val formatter = java.time.format.DateTimeFormatter.ISO_DATE_TIME
            val expiryDate = java.time.LocalDateTime.parse(expiryDateStr, formatter)
            val currentDate = java.time.LocalDateTime.now()
            
            // 计算剩余天数
            val days = java.time.Duration.between(currentDate, expiryDate).toDays().toInt()
            if (days < 0) 0 else days
        } catch (e: Exception) {
            // 解析失败返回0
            0
        }
    }
    
    // Check if user is logged in
    fun isUserLoggedIn(context: Context): Flow<Boolean> =
        getUsernameFlow(context).map { username ->
            username.isNotEmpty()
        }
    
    // 保存语言设置
    suspend fun saveLanguage(context: Context, language: String) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putString(KEY_LANGUAGE.name, language).apply()
    }
    
    // 获取语言设置流
    fun getLanguageFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_LANGUAGE] ?: "en" // 默认为英文
        }
    
    // 获取语言设置(同步方法)
    fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE.name, "en") ?: "en" // 默认为英文
    }
    
    // 保存当前启用的角色ID
    suspend fun saveActiveRoleId(context: Context, roleId: String) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_ROLE_ID] = roleId
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putString(KEY_ACTIVE_ROLE_ID.name, roleId).apply()
    }
    
    // 保存当前启用的角色名称
    suspend fun saveActiveRoleName(context: Context, roleName: String) {
        // 保存到DataStore
        context.dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_ROLE_NAME] = roleName
        }
        
        // 同时保存到SharedPreferences
        val sharedPrefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        sharedPrefs.edit().putString(KEY_ACTIVE_ROLE_NAME.name, roleName).apply()
    }
    
    // 获取当前启用的角色ID流
    fun getActiveRoleIdFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ACTIVE_ROLE_ID] ?: "" // 默认为空字符串
        }
    
    // 获取当前启用的角色名称流
    fun getActiveRoleNameFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ACTIVE_ROLE_NAME] ?: "Ella" // 默认为Ella
        }
    
    // 获取当前启用的角色ID(同步方法)
    fun getActiveRoleId(context: Context): String {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ACTIVE_ROLE_ID.name, "") ?: "" // 默认为空字符串
    }
    
    // 获取当前启用的角色名称(同步方法)
    fun getActiveRoleName(context: Context): String {
        val prefs = context.getSharedPreferences(DATASTORE_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ACTIVE_ROLE_NAME.name, "Ella") ?: "Ella" // 默认为Ella
    }
}
