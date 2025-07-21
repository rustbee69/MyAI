package com.myai.tencent.realtime

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 实时音频播放器
 * 用于播放TTS生成的音频流
 */
class RealtimeAudioPlayer(private val context: Context) {
    
    companion object {
        private const val TAG = "RealtimeAudioPlayer"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }
    
    private var audioTrack: AudioTrack? = null
    private val isPlaying = AtomicBoolean(false)
    private val isPrepared = AtomicBoolean(false)
    
    /**
     * 初始化音频播放器
     */
    fun initialize(): Result<Unit> {
        return try {
            val bufferSize = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT
            )
            
            if (bufferSize == AudioTrack.ERROR || bufferSize == AudioTrack.ERROR_BAD_VALUE) {
                return Result.failure(Exception("无法获取音频缓冲区大小"))
            }
            
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            
            val audioFormat = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(CHANNEL_CONFIG)
                .setEncoding(AUDIO_FORMAT)
                .build()
            
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(bufferSize * 2) // 使用更大的缓冲区
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            
            isPrepared.set(true)
            Log.d(TAG, "音频播放器初始化成功")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "音频播放器初始化失败", e)
            Result.failure(e)
        }
    }
    
    /**
     * 开始播放
     */
    fun start(): Result<Unit> {
        return try {
            val track = audioTrack ?: return Result.failure(Exception("AudioTrack未初始化"))
            
            if (!isPrepared.get()) {
                return Result.failure(Exception("播放器未准备就绪"))
            }
            
            if (isPlaying.get()) {
                return Result.success(Unit) // 已经在播放
            }
            
            track.play()
            isPlaying.set(true)
            Log.d(TAG, "开始音频播放")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "开始播放失败", e)
            Result.failure(e)
        }
    }
    
    /**
     * 播放音频数据
     */
    fun playAudio(audioData: ByteArray): Result<Unit> {
        return try {
            val track = audioTrack ?: return Result.failure(Exception("AudioTrack未初始化"))
            
            if (!isPlaying.get()) {
                Log.e(TAG, "未在播放 -> 开始播放")
                start()
            }
            
            val bytesWritten = track.write(audioData, 0, audioData.size)
            
            if (bytesWritten < 0) {
                Log.e(TAG, "写入音频数据失败: $bytesWritten")
                return Result.failure(Exception("写入音频数据失败"))
            }
            
            Log.d(TAG, "播放音频数据: ${audioData.size} 字节")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "播放音频数据失败", e)
            Result.failure(e)
        }
    }
    
    /**
     * 停止播放
     */
    fun stop(): Result<Unit> {
        return try {
            val track = audioTrack
            
            if (track != null && isPlaying.get()) {
                track.pause()
                track.flush()
                isPlaying.set(false)
                Log.d(TAG, "停止音频播放")
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "停止播放失败", e)
            Result.failure(e)
        }
    }
    
    /**
     * 释放资源
     */
    fun release() {
        try {
            // 同步停止播放（不使用suspend）
            val track = audioTrack
            
            if (track != null && isPlaying.get()) {
                track.pause()
                track.flush()
                isPlaying.set(false)
                Log.d(TAG, "停止音频播放")
            }
            
            audioTrack?.let { track ->
                if (track.state != AudioTrack.STATE_UNINITIALIZED) {
                    track.release()
                }
            }
            
            audioTrack = null
            isPrepared.set(false)
            isPlaying.set(false)
            
            Log.d(TAG, "音频播放器资源已释放")
            
        } catch (e: Exception) {
            Log.e(TAG, "释放音频播放器资源失败", e)
        }
    }
    
    /**
     * 获取播放状态
     */
    fun isCurrentlyPlaying(): Boolean = isPlaying.get()
}
