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
    private val KEY_VIP_EXPIRY_DATE = stringPreferencesKey("vip_expiry_date")
    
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
        
    // Save VIP expiry date
    suspend fun saveVipExpiryDate(context: Context, expiryDate: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_VIP_EXPIRY_DATE] = expiryDate
        }
    }
    
    // Get VIP expiry date flow
    fun getVipExpiryDateFlow(context: Context): Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_VIP_EXPIRY_DATE]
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
    
    // Clear user data
    suspend fun clearUserData(context: Context) {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USERNAME)
            prefs.remove(KEY_IS_VIP)
            prefs.remove(KEY_VIP_EXPIRY_DATE)
        }
    }
}
