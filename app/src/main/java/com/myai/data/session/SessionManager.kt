package com.myai.data.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.atomic.AtomicBoolean

object SessionManager {
    private val _sessionExpiredFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredFlow = _sessionExpiredFlow.asSharedFlow()
    
    // 防止重复触发session过期
    private val sessionExpiredNotified = AtomicBoolean(false)

    fun notifySessionExpired() {
        // 使用原子操作确保只触发一次
        if (sessionExpiredNotified.compareAndSet(false, true)) {
            _sessionExpiredFlow.tryEmit(Unit)
        }
    }
    
    fun resetSessionExpiredState() {
        sessionExpiredNotified.set(false)
    }
}
