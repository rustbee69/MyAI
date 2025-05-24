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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.UUID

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
        private const val WAV_CHANNEL_COUNT = 1 // Mono
        private const val WAV_BITS_PER_SAMPLE = 16 // 16-bit audio
        private const val PCM_FILE_EXTENSION = ".pcm"
        private const val WAV_FILE_EXTENSION = ".wav"
    }
    
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var tempPcmFile: File? = null
    private var fileOutputStream: FileOutputStream? = null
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
     * 创建临时PCM文件
     */
    private fun createTempPcmFile(): File {
        val fileName = "audio_${UUID.randomUUID()}$PCM_FILE_EXTENSION"
        val file = File(context.cacheDir, fileName)
        if (file.exists()) {
            file.delete()
        }
        file.createNewFile()
        return file
    }
    
    /**
     * 开始录音并返回数据流 - 这个方法目前不再使用
     * @deprecated 请使用无返回值的startRecording()方法
     */
    @Deprecated("Use startRecording() without return value instead", ReplaceWith("startRecording()"))
    fun startRecordingWithFlow(): Flow<Int> = flow {
        if (!hasRecordPermission()) {
            Log.e(TAG, "没有录音权限")
            return@flow
        }
        
        try {
            // 创建临时PCM文件
            tempPcmFile = createTempPcmFile()
            fileOutputStream = FileOutputStream(tempPcmFile)
            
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
                    // 将录音数据写入文件
                    writeAudioDataToFile(buffer, readSize)
                    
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
     * 将音频数据写入文件
     */
    private fun writeAudioDataToFile(buffer: ShortArray, readSize: Int) {
        try {
            // 转换short数组为byte数组
            val bytes = ByteArray(readSize * 2)
            for (i in 0 until readSize) {
                val sample = buffer[i]
                bytes[i * 2] = (sample.toInt() and 0xff).toByte() // 低字节
                bytes[i * 2 + 1] = (sample.toInt() shr 8).toByte() // 高字节
            }
            
            // 写入文件
            fileOutputStream?.write(bytes)
        } catch (e: IOException) {
            Log.e(TAG, "写入音频数据失败: ${e.message}", e)
        }
    }
    
    /**
     * 录音时的最大振幅，用于检测声音活动
     */
    private var maxAmplitude: Int = 0
    
    /**
     * 开始录音 - 同步方法，不返回数据流，为了便于非Flow式使用
     */
    fun startRecording() {
        if (!hasRecordPermission()) {
            Log.e(TAG, "没有录音权限")
            return
        }
        
        try {
            // 创建临时PCM文件
            tempPcmFile = createTempPcmFile()
            fileOutputStream = FileOutputStream(tempPcmFile)
            
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord初始化失败")
                return
            }
            
            val buffer = ShortArray(bufferSize / 2)
            isRecording = true
            maxAmplitude = 0
            audioRecord?.startRecording()
            
            // 启动一个线程来读取数据
            Thread {
                while (isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        // 将录音数据写入文件
                        writeAudioDataToFile(buffer, readSize)
                        
                        // 计算音量强度百分比并存储
                        maxAmplitude = calculateAmplitude(buffer, readSize)
                    }
                }
            }.start()
        } catch (e: Exception) {
            Log.e(TAG, "录音错误: ${e.message}", e)
        }
    }
    
    /**
     * 获取当前声音振幅，用于静音检测
     */
    fun getMaxAmplitude(): Int {
        return maxAmplitude
    }
    
    /**
     * 释放资源
     */
    fun release() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        
        try {
            fileOutputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "关闭文件流错误: ${e.message}")
        }
        fileOutputStream = null
        
        // 删除临时文件
        tempPcmFile?.delete()
        tempPcmFile = null
    }
    
    /**
     * 停止录音并返回录制的WAV文件
     */
    fun stopRecording(): File? {
        if (!isRecording) {
            return null
        }
        
        isRecording = false
        
        try {
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
            
            // 关闭文件输出流
            fileOutputStream?.close()
            fileOutputStream = null
            
            // 将PCM转换为WAV格式
            val pcmFile = tempPcmFile
            if (pcmFile != null && pcmFile.exists()) {
                val wavFile = convertPcmToWav(pcmFile)
                // 删除临时PCM文件
                pcmFile.delete()
                tempPcmFile = null
                
                return wavFile
            }
            
            return null
        } catch (e: Exception) {
            Log.e(TAG, "停止录音错误: ${e.message}", e)
            return null
        }
    }
    
    /**
     * 将PCM格式转换为WAV格式
     */
    private fun convertPcmToWav(pcmFile: File): File {
        val wavFile = File(context.cacheDir, pcmFile.nameWithoutExtension + WAV_FILE_EXTENSION)
        if (wavFile.exists()) {
            wavFile.delete()
        }
        
        try {
            val fileSize = pcmFile.length()
            val dataSize = fileSize
            val totalSize = dataSize + 36 // 加上头部信息大小
            
            // 创建WAV文件
            val randomAccessFile = RandomAccessFile(wavFile, "rw")
            
            // 写入WAV头部
            // RIFF头部
            randomAccessFile.writeBytes("RIFF") // ChunkID
            randomAccessFile.write(intToByteArray(totalSize.toInt()), 0, 4) // ChunkSize
            randomAccessFile.writeBytes("WAVE") // Format
            
            // fmt子块
            randomAccessFile.writeBytes("fmt ") // Subchunk1ID
            randomAccessFile.write(intToByteArray(16), 0, 4) // Subchunk1Size (16 for PCM)
            randomAccessFile.write(shortToByteArray(1), 0, 2) // AudioFormat (1 for PCM)
            randomAccessFile.write(shortToByteArray(WAV_CHANNEL_COUNT), 0, 2) // NumChannels
            randomAccessFile.write(intToByteArray(SAMPLE_RATE), 0, 4) // SampleRate
            randomAccessFile.write(
                intToByteArray(SAMPLE_RATE * WAV_CHANNEL_COUNT * WAV_BITS_PER_SAMPLE / 8),
                0,
                4
            ) // ByteRate
            randomAccessFile.write(
                shortToByteArray(WAV_CHANNEL_COUNT * WAV_BITS_PER_SAMPLE / 8),
                0,
                2
            ) // BlockAlign
            randomAccessFile.write(shortToByteArray(WAV_BITS_PER_SAMPLE), 0, 2) // BitsPerSample
            
            // data子块
            randomAccessFile.writeBytes("data") // Subchunk2ID
            randomAccessFile.write(intToByteArray(dataSize.toInt()), 0, 4) // Subchunk2Size
            
            // 写入PCM数据
            val inputStream = FileInputStream(pcmFile)
            val buffer = ByteArray(1024)
            var count: Int
            while (inputStream.read(buffer).also { count = it } != -1) {
                randomAccessFile.write(buffer, 0, count)
            }
            
            inputStream.close()
            randomAccessFile.close()
            
            return wavFile
        } catch (e: Exception) {
            Log.e(TAG, "PCM转换为WAV失败: ${e.message}", e)
            return pcmFile // 如果转换失败，返回PCM文件
        }
    }
    
    /**
     * 将int转换为小端字节数组
     */
    private fun intToByteArray(data: Int): ByteArray {
        return byteArrayOf(
            (data and 0xff).toByte(),
            (data shr 8 and 0xff).toByte(),
            (data shr 16 and 0xff).toByte(),
            (data shr 24 and 0xff).toByte()
        )
    }
    
    /**
     * 将short转换为小端字节数组
     */
    private fun shortToByteArray(data: Int): ByteArray {
        return byteArrayOf(
            (data and 0xff).toByte(),
            (data shr 8 and 0xff).toByte()
        )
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
