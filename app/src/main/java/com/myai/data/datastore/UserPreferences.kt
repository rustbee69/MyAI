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
    
    // Save username
    suspend fun saveUsername(context: Context, username: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USERNAME] = username
        }
    }
    
    // Get username flow
    fun getUsernameFlow(context: Context): Flow<String> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_USERNAME] ?: "User"
        }
        
    // 获取名称(同步方法，使用默认值)
    fun getUsername(context: Context): String {
        return "User"  // 因为我们不能同步读取DataStore，所以返回默认值
    }
    
    // Save VIP status
    suspend fun saveVipStatus(context: Context, isVip: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_VIP] = isVip
        }
    }
    
    // Get VIP status flow
    fun getVipStatusFlow(context: Context): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_IS_VIP] ?: false
        }
    
    // 获取VIP状态(同步方法，使用默认值)
    fun getVipStatus(context: Context): Boolean {
        return false  // 默认非贵宾状态
    }
        
    // Save avatar URL
    suspend fun saveAvatarUrl(context: Context, avatarUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AVATAR_URL] = avatarUrl
        }
    }
    
    // Get avatar URL flow
    fun getAvatarUrlFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_AVATAR_URL]
        }
    
    // 获取头像URL(同步方法，使用默认值)
    fun getAvatarUrl(context: Context): String? {
        return null  // 默认无头像
    }
    
    // 清除所有用户数据
    suspend fun clearUserData(context: Context) {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_IS_VIP)
            prefs.remove(KEY_AVATAR_URL)
        }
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
    

}
