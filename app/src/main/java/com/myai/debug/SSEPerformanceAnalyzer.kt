package com.myai.debug

import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * SSE流式响应性能分析工具
 * 用于对比App端与Postman等工具的响应时间差异
 */
object SSEPerformanceAnalyzer {
    private const val TAG = "SSEPerformanceAnalyzer"
    private const val ANALYSIS_LOG_PATH = "sse_performance_analysis.log"
    
    // 性能指标计数器
    private val totalBytesReceived = AtomicLong(0)
    private val totalChunksProcessed = AtomicLong(0)
    private var sessionStartTime: Long = 0
    private var firstDataTime: Long = 0
    private var lastDataTime: Long = 0
    private val chunkTimestamps = mutableListOf<Long>()
    
    /**
     * 开始新的分析会话
     */
    fun startAnalysis() {
        sessionStartTime = System.currentTimeMillis()
        firstDataTime = 0
        lastDataTime = 0
        totalBytesReceived.set(0)
        totalChunksProcessed.set(0)
        chunkTimestamps.clear()
        
        clearAnalysisLog()
        writeAnalysisLog("=== SSE性能分析开始 ===")
        writeAnalysisLog("会话开始时间: ${formatTime(sessionStartTime)}")
        writeAnalysisLog("分析目标: 对比App端与Postman的SSE响应时间")
        writeAnalysisLog("====================")
    }
    
    /**
     * 记录网络层接收到数据
     */
    fun recordNetworkData(bytesReceived: Long) {
        val currentTime = System.currentTimeMillis()
        if (firstDataTime == 0L) {
            firstDataTime = currentTime
            val firstByteLatency = currentTime - sessionStartTime
            writeAnalysisLog("⭐ 首字节延迟: ${firstByteLatency}ms (关键指标)")
            Log.w(TAG, "首字节延迟: ${firstByteLatency}ms")
        }
        
        lastDataTime = currentTime
        totalBytesReceived.addAndGet(bytesReceived)
        
        val timeSinceStart = currentTime - sessionStartTime
        writeAnalysisLog("网络数据: +${bytesReceived}字节, 累计${totalBytesReceived.get()}字节, 时间+${timeSinceStart}ms")
    }
    
    /**
     * 记录应用层处理数据块
     */
    fun recordChunkProcessed(chunkSize: Int, content: String) {
        val currentTime = System.currentTimeMillis()
        val chunkIndex = totalChunksProcessed.incrementAndGet()
        chunkTimestamps.add(currentTime)
        
        val timeSinceStart = currentTime - sessionStartTime
        val timeSinceFirstData = if (firstDataTime > 0) currentTime - firstDataTime else 0
        
        writeAnalysisLog("应用处理第${chunkIndex}块: ${chunkSize}字符, 启动后+${timeSinceStart}ms, 首数据后+${timeSinceFirstData}ms")
        
        // 如果内容较短，记录前50个字符用于调试
        if (content.length <= 50) {
            writeAnalysisLog("    内容: \"$content\"")
        } else {
            writeAnalysisLog("    内容: \"${content.take(50)}...\" (${content.length}字符)")
        }
        
        // 检测异常延迟
        if (chunkIndex > 1) {
            val prevTimestamp = chunkTimestamps[chunkTimestamps.size - 2]
            val gapTime = currentTime - prevTimestamp
            if (gapTime > 5000) { // 5秒以上间隔
                writeAnalysisLog("⚠️ 异常延迟检测: 块间隔${gapTime}ms (可能存在缓冲)")
                Log.w(TAG, "检测到异常延迟: ${gapTime}ms 在第${chunkIndex}块")
            }
        }
    }
    
    /**
     * 完成分析并生成报告
     */
    fun finishAnalysis() {
        if (sessionStartTime == 0L) return
        
        val endTime = System.currentTimeMillis()
        val totalDuration = endTime - sessionStartTime
        val responseDuration = if (firstDataTime > 0 && lastDataTime > 0) lastDataTime - firstDataTime else 0
        
        writeAnalysisLog("=== 分析完成 ===")
        writeAnalysisLog("会话结束时间: ${formatTime(endTime)}")
        writeAnalysisLog("🕒 总耗时: ${totalDuration}ms")
        writeAnalysisLog("🚀 首字节延迟: ${if (firstDataTime > 0) firstDataTime - sessionStartTime else -1}ms")
        writeAnalysisLog("📊 响应持续时间: ${responseDuration}ms")
        writeAnalysisLog("📦 总数据量: ${totalBytesReceived.get()}字节")
        writeAnalysisLog("🔢 处理块数: ${totalChunksProcessed.get()}")
        
        if (totalChunksProcessed.get() > 0) {
            val avgChunkInterval = responseDuration / totalChunksProcessed.get().toDouble()
            writeAnalysisLog("⏱️ 平均块间隔: ${String.format("%.2f", avgChunkInterval)}ms")
        }
        
        // 分析块间隔分布
        analyzeChunkIntervals()
        
        // 性能评估
        evaluatePerformance(totalDuration, firstDataTime - sessionStartTime, responseDuration)
        
        writeAnalysisLog("=================")
        Log.i(TAG, "性能分析完成，详细报告已保存到: $ANALYSIS_LOG_PATH")
    }
    
    /**
     * 分析块间隔分布
     */
    private fun analyzeChunkIntervals() {
        if (chunkTimestamps.size < 2) return
        
        val intervals = mutableListOf<Long>()
        for (i in 1 until chunkTimestamps.size) {
            intervals.add(chunkTimestamps[i] - chunkTimestamps[i - 1])
        }
        
        val sortedIntervals = intervals.sorted()
        val minInterval = sortedIntervals.first()
        val maxInterval = sortedIntervals.last()
        val medianInterval = sortedIntervals[sortedIntervals.size / 2]
        
        writeAnalysisLog("📈 块间隔分析:")
        writeAnalysisLog("    最小间隔: ${minInterval}ms")
        writeAnalysisLog("    最大间隔: ${maxInterval}ms")
        writeAnalysisLog("    中位间隔: ${medianInterval}ms")
        
        // 统计异常间隔
        val longIntervals = intervals.filter { it > 1000 } // 超过1秒的间隔
        if (longIntervals.isNotEmpty()) {
            writeAnalysisLog("⚠️ 发现${longIntervals.size}个长间隔(>1s): ${longIntervals}")
        }
    }
    
    /**
     * 性能评估
     */
    private fun evaluatePerformance(totalTime: Long, firstByteLatency: Long, responseTime: Long) {
        writeAnalysisLog("🎯 性能评估:")
        
        // 首字节延迟评估
        when {
            firstByteLatency < 5000 -> writeAnalysisLog("    首字节延迟: 优秀 (${firstByteLatency}ms < 5s)")
            firstByteLatency < 15000 -> writeAnalysisLog("    首字节延迟: 良好 (${firstByteLatency}ms < 15s)")
            firstByteLatency < 30000 -> writeAnalysisLog("    首字节延迟: 一般 (${firstByteLatency}ms < 30s)")
            else -> writeAnalysisLog("    首字节延迟: 较慢 (${firstByteLatency}ms >= 30s)")
        }
        
        // 响应持续时间评估
        when {
            responseTime < 10000 -> writeAnalysisLog("    响应持续时间: 优秀 (${responseTime}ms < 10s)")
            responseTime < 30000 -> writeAnalysisLog("    响应持续时间: 良好 (${responseTime}ms < 30s)")
            else -> writeAnalysisLog("    响应持续时间: 较长 (${responseTime}ms >= 30s)")
        }
        
        // 与Postman理想值对比
        writeAnalysisLog("🆚 与Postman理想值对比:")
        writeAnalysisLog("    理想首字节延迟: ~15s")
        writeAnalysisLog("    理想响应持续时间: ~3-4s")
        writeAnalysisLog("    当前首字节延迟: ${firstByteLatency}ms (${if (firstByteLatency > 20000) "偏慢" else "正常"})")
        writeAnalysisLog("    当前响应持续时间: ${responseTime}ms (${if (responseTime > 8000) "偏长" else "正常"})")
    }
    
    private fun formatTime(timeMillis: Long): String {
        return SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date(timeMillis))
    }
    
    private fun writeAnalysisLog(message: String) {
        try {
            val context = com.myai.MyAiApp.instance
            val logFile = File(context.filesDir, ANALYSIS_LOG_PATH)
            
            val timestamp = formatTime(System.currentTimeMillis())
            val logEntry = "[$timestamp] $message\n"
            
            logFile.appendText(logEntry)
        } catch (e: Exception) {
            Log.e(TAG, "写入分析日志失败", e)
        }
    }
    
    private fun clearAnalysisLog() {
        try {
            val context = com.myai.MyAiApp.instance
            val logFile = File(context.filesDir, ANALYSIS_LOG_PATH)
            if (logFile.exists()) {
                logFile.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "清理分析日志失败", e)
        }
    }
}
