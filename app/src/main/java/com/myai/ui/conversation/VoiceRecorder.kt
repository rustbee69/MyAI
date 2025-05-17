package com.myai.ui.conversation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 语音录制器，用于在会话界面中进行语音输入
 */
class VoiceRecorder(private val context: Context) {
    companion object {
        private const val TAG = "VoiceRecorder"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BUFFER_SIZE_FACTOR = 2
    }

    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var bufferSize = AudioRecord.getMinBufferSize(
        SAMPLE_RATE,
        CHANNEL_CONFIG,
        AUDIO_FORMAT
    ) * BUFFER_SIZE_FACTOR

    /**
     * 检查是否有录音权限
     */
    fun hasRecordPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 开始录音，返回一个包含声音强度百分比的Flow
     */
    fun startRecording(): Flow<Int> = flow {
        if (!hasRecordPermission()) {
            Log.e(TAG, "没有录音权限")
            return@flow
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord初始化失败")
                return@flow
            }

            val buffer = ShortArray(bufferSize / 2)
            isRecording = true
            audioRecord?.startRecording()

            while (isRecording) {
                val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (readSize > 0) {
                    // 计算音量强度百分比
                    val amplitude = calculateAmplitude(buffer, readSize)
                    emit(amplitude)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "录音错误: ${e.message}", e)
        } finally {
            stopRecording()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * 停止录音并返回录制的文件
     */
    suspend fun stopRecording(): File? {
        isRecording = false
        
        return withContext(Dispatchers.IO) {
            try {
                audioRecord?.stop()
                audioRecord?.release()
                audioRecord = null
                
                // 在实际应用中，这里应该返回录制的文件
                // 目前我们只返回null，因为我们没有实际写入文件
                null
            } catch (e: Exception) {
                Log.e(TAG, "停止录音错误: ${e.message}", e)
                null
            }
        }
    }

    /**
     * 计算声音强度百分比
     */
    private fun calculateAmplitude(buffer: ShortArray, readSize: Int): Int {
        var sum = 0L
        for (i in 0 until readSize) {
            sum += buffer[i].toInt() * buffer[i].toInt()
        }
        val amplitude = if (readSize > 0) Math.sqrt(sum.toDouble() / readSize) else 0.0
        val maxAmplitude = Short.MAX_VALUE.toDouble()
        
        // 转换为百分比，范围0-100
        return (amplitude / maxAmplitude * 100).toInt().coerceIn(0, 100)
    }
}
