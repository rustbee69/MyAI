package com.myai.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRouting
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class VoiceRecordingActivity : ComponentActivity() {
    private lateinit var bluetoothAdapter: BluetoothAdapter
    private lateinit var audioManager: AudioManager
    private var connectedDevice: BluetoothDevice? = null
    private var isRecording = false
    private var recordingThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var outputFile: File? = null
    private var outputStream: FileOutputStream? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentAudioSource = "手机麦克风" // 默认为手机麦克风
    private var audioFocusRequest: AudioFocusRequest? = null
    
    // 音频焦点变化监听器
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // 完全失去音频焦点，停止播放
                stopPlayback()
                Log.d("VoiceRecording", "失去音频焦点，停止播放")
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // 暂时失去音频焦点，暂停播放
                mediaPlayer?.pause()
                Log.d("VoiceRecording", "暂时失去音频焦点，暂停播放")
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                // 重新获得音频焦点，继续播放
                mediaPlayer?.let {
                    if (!it.isPlaying) {
                        it.start()
                        Log.d("VoiceRecording", "重新获得音频焦点，继续播放")
                    }
                }
            }
        }
    }
    
    // Audio recording parameters
    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
    
    // 必要权限（必须授权才能使用功能）
    private val essentialPermissions = arrayOf(
        Manifest.permission.RECORD_AUDIO
    )
    
    // 蓝牙相关权限（可选，但影响功能完整性）
    private val bluetoothPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
    } else {
        arrayOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN
        )
    }
    
    // 存储权限（仅在Android 10以下版本需要）
    private val storagePermissions = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    } else {
        arrayOf() // Android 10及以上版本不需要存储权限
    }
    
    // 所有权限
    private val allPermissions = essentialPermissions + bluetoothPermissions + storagePermissions
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // 检查必要权限是否都已授权
        val essentialGranted = essentialPermissions.all { 
            permissions[it] == true || ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED 
        }
        
        if (essentialGranted) {
            // 必要权限已授权，可以继续使用功能
            initBluetooth()
            
            // 检查蓝牙权限
            val bluetoothGranted = bluetoothPermissions.all { 
                permissions[it] == true || ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED 
            }
            if (!bluetoothGranted) {
                Toast.makeText(
                    this,
                    "蓝牙权限未授权，部分功能可能受限",
                    Toast.LENGTH_LONG
                ).show()
            }
            
            // 检查存储权限（仅在Android 10以下版本需要）
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && storagePermissions.isNotEmpty()) {
                val storageGranted = storagePermissions.all { 
                    permissions[it] == true || ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED 
                }
                if (!storageGranted) {
                    Toast.makeText(
                        this,
                        "存储权限未授权，录音将仅保存在应用内部存储中",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else {
            // 必要权限未授权，无法使用功能
            Toast.makeText(
                this,
                "必须授予录音权限才能使用此功能",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        // 检查权限
        if (hasRequiredPermissions()) {
            // 必要权限已授权，检查其他权限
            val missingPermissions = allPermissions.filter {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }.toTypedArray()
            
            if (missingPermissions.isNotEmpty()) {
                // 有其他权限未授权，请求这些权限
                permissionLauncher.launch(missingPermissions)
            } else {
                // 所有权限都已授权
                initBluetooth()
            }
        } else {
            // 必要权限未授权，请求所有权限
            permissionLauncher.launch(allPermissions)
        }
        
        setContent {
            VoiceRecordingScreen()
        }
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun VoiceRecordingScreen() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var recordingState by remember { mutableStateOf(isRecording) }
        var recordingTimeSeconds by remember { mutableStateOf(0) }
        var recordedFiles by remember { mutableStateOf(listOf<File>()) }
        
        LaunchedEffect(Unit) {
            // Load existing recordings
            withContext(Dispatchers.IO) {
                val recordings = getRecordingsDirectory().listFiles()?.filter { 
                    it.extension == "wav" || it.extension == "pcm" 
                }?.sortedByDescending { it.lastModified() } ?: emptyList()
                recordedFiles = recordings
            }
        }
        
        MaterialTheme {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("语音收集") },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Bluetooth Status
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "蓝牙状态",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = "Bluetooth",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (::bluetoothAdapter.isInitialized && bluetoothAdapter.isEnabled)
                                        "蓝牙已开启" else "蓝牙已关闭",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "已连接设备: ",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (ActivityCompat.checkSelfPermission(
                                        this@VoiceRecordingActivity,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    ) == PackageManager.PERMISSION_GRANTED) {
                                    connectedDevice?.name ?: "无"
                                } else {
                                    "无"
                                },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (connectedDevice != null)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    
                    // Recording Controls
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "语音录制",
                                style = MaterialTheme.typography.titleMedium
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 显示当前音频源
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "音频源",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "当前音频源: $currentAudioSource",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Recording time
                            if (recordingState) {
                                LaunchedEffect(recordingState) {
                                    while (recordingState) {
                                        kotlinx.coroutines.delay(1000)
                                        recordingTimeSeconds++
                                    }
                                }
                                
                                Text(
                                    text = "录制时间: ${formatTime(recordingTimeSeconds)}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Button(
                                    onClick = {
                                        if (!recordingState) {
                                            scope.launch {
                                                val success = startRecording(context)
                                                if (success) {
                                                    recordingState = true
                                                    recordingTimeSeconds = 0
                                                }
                                            }
                                        } else {
                                            scope.launch {
                                                stopRecording()
                                                recordingState = false
                                                // Refresh the list of recordings
                                                val recordings = getRecordingsDirectory().listFiles()?.filter { 
                                                    it.extension == "wav" || it.extension == "pcm" 
                                                }?.sortedByDescending { it.lastModified() } ?: emptyList()
                                                recordedFiles = recordings
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (recordingState) 
                                            MaterialTheme.colorScheme.error 
                                        else 
                                            MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (recordingState) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = if (recordingState) "停止录制" else "开始录制"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = if (recordingState) "停止录制" else "开始录制")
                                }
                            }
                        }
                    }
                    
                    // Recorded Files
                    if (recordedFiles.isNotEmpty()) {
                        Text(
                            text = "录音文件",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxSize()
                            ) {
                                recordedFiles.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AudioFile,
                                            contentDescription = "Audio File",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = file.name,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "大小: ${formatFileSize(file.length())} • ${formatDate(file.lastModified())}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { playRecording(file) }) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "播放录音",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            
                                            // 添加测试蓝牙音频的单独按钮
                                            IconButton(
                                                onClick = { testBluetoothAudio() },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Bluetooth,
                                                    contentDescription = "测试蓝牙音频",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "暂无录音文件",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
    
    private fun hasRequiredPermissions(): Boolean {
        // 只检查必要权限
        return essentialPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    private fun initBluetooth() {
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        
        if (!bluetoothAdapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                startActivity(enableBtIntent)
            }
        } else {
            checkConnectedBluetoothDevice()
        }
    }
    
    private fun checkConnectedBluetoothDevice() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        
        bluetoothAdapter.getProfileProxy(
            this,
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (profile == BluetoothProfile.HEADSET || profile == BluetoothProfile.A2DP) {
                        val connectedDevices = proxy.connectedDevices
                        if (connectedDevices.isNotEmpty()) {
                            connectedDevice = connectedDevices[0]
                            runOnUiThread {
                                Toast.makeText(
                                    this@VoiceRecordingActivity,
                                    "已连接到 ${if (ActivityCompat.checkSelfPermission(
                                            this@VoiceRecordingActivity,
                                            Manifest.permission.BLUETOOTH_CONNECT
                                        ) == PackageManager.PERMISSION_GRANTED) {
                                        connectedDevice?.name ?: "未知设备"
                                    } else {
                                        "未知设备"
                                    }}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        bluetoothAdapter.closeProfileProxy(profile, proxy)
                    }
                }
                
                override fun onServiceDisconnected(profile: Int) {
                    // Do nothing
                }
            },
            BluetoothProfile.HEADSET
        )
    }
    
    private fun getRecordingsDirectory(): File {
        // 在Android 10及以上版本中，我们始终使用应用专属存储目录
        // 在较旧版本中，如果有存储权限，可以使用外部存储
        val dir = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && 
                   ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == 
                   PackageManager.PERMISSION_GRANTED) {
            // 使用外部存储（适用于较旧版本）
            val externalDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            File(externalDir, "MyAI/VoiceRecordings")
        } else {
            // 使用应用专属存储（适用于所有版本）
            File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "VoiceRecordings")
        }
        
        if (!dir.exists()) {
            dir.mkdirs()
        }
        
        Log.d("VoiceRecording", "录音存储目录: ${dir.absolutePath}")
        return dir
    }
    
    private fun startRecording(context: Context): Boolean {
        if (isRecording) {
            return false
        }
        
        try {
            // Create output file
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            outputFile = File(getRecordingsDirectory(), "recording_$timestamp.wav")
            outputStream = FileOutputStream(outputFile)
            
            // 写入WAV文件头（预留位置）
            writeWavHeader(outputStream!!, 0) // 初始长度为0，录音结束后会更新
            
            // Initialize AudioRecord
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Toast.makeText(context, "Recording permission required", Toast.LENGTH_SHORT).show()
                return false
            }
            
            // Force audio source to Bluetooth microphone if connected
            val audioSource = if (connectedDevice != null && audioManager.isBluetoothScoOn) {
                currentAudioSource = "蓝牙耳机麦克风"
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                currentAudioSource = "手机麦克风"
                MediaRecorder.AudioSource.MIC
            }
            
            // Start Bluetooth SCO if available
            if (connectedDevice != null) {
                audioManager.startBluetoothSco()
                audioManager.isBluetoothScoOn = true
                Log.d("VoiceRecording", "Started Bluetooth SCO")
            }
            
            audioRecord = AudioRecord(
                audioSource,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )
            
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Toast.makeText(context, "Unable to initialize recording", Toast.LENGTH_SHORT).show()
                return false
            }
            
            audioRecord?.startRecording()
            isRecording = true
            
            // Start recording thread
            val buffer = ByteArray(bufferSize)
            recordingThread = thread(start = true) {
                while (isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        try {
                            outputStream?.write(buffer, 0, readSize)
                        } catch (e: Exception) {
                            Log.e("VoiceRecording", "Error writing to file: ${e.message}")
                            break
                        }
                    }
                }
            }
            
            Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
            return true
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error starting recording: ${e.message}")
            Toast.makeText(context, "Failed to start recording: ${e.message}", Toast.LENGTH_SHORT).show()
            stopRecording()
            return false
        }
    }
    
    private fun stopRecording() {
        if (!isRecording) {
            return
        }
        
        isRecording = false
        recordingThread?.join(1000)
        recordingThread = null
        
        try {
            audioRecord?.stop()
            audioRecord?.release()
            audioRecord = null
            
            // 更新WAV文件头
            val fileSize = outputFile?.length() ?: 0
            if (fileSize > 44) { // 确保文件大小大于WAV头
                outputStream?.close()
                outputStream = null
                
                // 计算实际PCM数据大小（总文件大小减去WAV头大小）
                val dataSize = fileSize - 44 // 44字节是WAV头大小
                Log.d("VoiceRecording", "Total file size: $fileSize bytes, PCM data size: $dataSize bytes")
                
                // 重新打开文件并更新WAV头
                val randomAccessFile = RandomAccessFile(outputFile, "rw")
                updateWavHeader(randomAccessFile, dataSize.toInt())
                randomAccessFile.close()
                
                // 验证文件是否是有效的WAV文件
                val isValidWav = validateWavFile(outputFile!!)
                if (isValidWav) {
                    Toast.makeText(this, "Recording saved in WAV format: ${outputFile?.name}", Toast.LENGTH_SHORT).show()
                    Log.d("VoiceRecording", "Recording saved as WAV: ${outputFile?.absolutePath}")
                } else {
                    Log.e("VoiceRecording", "Generated WAV file validation failed")
                    Toast.makeText(this, "WAV file format may be incorrect", Toast.LENGTH_SHORT).show()
                }
            } else {
                outputStream?.close()
                outputStream = null
                Toast.makeText(this, "Recording too short, cannot save", Toast.LENGTH_SHORT).show()
            }
            
            // Stop Bluetooth SCO
            if (audioManager.isBluetoothScoOn) {
                audioManager.stopBluetoothSco()
                audioManager.isBluetoothScoOn = false
                Log.d("VoiceRecording", "Stopped Bluetooth SCO")
            }
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error stopping recording: ${e.message}")
        }
    }
    
    private fun formatTime(seconds: Int): String {
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d", minutes, remainingSeconds)
    }
    
    private fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${size / 1024} KB"
            else -> "${size / (1024 * 1024)} MB"
        }
    }
    
    private fun formatDate(timestamp: Long): String {
        val date = Date(timestamp)
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(date)
    }
    
    // 播放录音文件
    private fun playRecording(file: File) {
        try {
            // 停止当前播放
            stopPlayback()
            
            // 输出当前音频状态信息
            logAudioState("Before playback")
            
            // 检查文件是否存在且可读
            if (!file.exists() || !file.canRead()) {
                Toast.makeText(this, "文件不存在或无法读取", Toast.LENGTH_SHORT).show()
                Log.e("VoiceRecording", "File does not exist or cannot be read: ${file.absolutePath}")
                return
            }
            
            Log.d("VoiceRecording", "Attempting to play file: ${file.absolutePath}, size: ${file.length()}, extension: ${file.extension}")
            
            // 确保音频输出到蓝牙设备（如果连接了蓝牙设备）
            if (connectedDevice != null) {
                // 尝试切换到A2DP模式用于音频播放
                audioManager.stopBluetoothSco() // 停止SCO，因为它主要用于录音
                audioManager.isBluetoothScoOn = false
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = false
                
                // 确保蓝牙音频开启
                if (audioManager.isBluetoothA2dpOn) {
                    Log.d("VoiceRecording", "Bluetooth A2DP is active for playback")
                } else {
                    Log.d("VoiceRecording", "Attempting to enable Bluetooth A2DP for playback")
                    // 尝试强制使用蓝牙音频
                    audioManager.startBluetoothSco()
                    audioManager.stopBluetoothSco()
                }
            }
            
            // 如果是PCM文件，尝试转换为WAV
            if (file.extension.equals("pcm", ignoreCase = true)) {
                Log.d("VoiceRecording", "Converting PCM file to WAV for playback")
                val wavFile = convertPcmToWav(file)
                if (wavFile != null) {
                    playWavFile(wavFile)
                    return
                } else {
                    // PCM转换失败，尝试直接播放PCM
                    playRawAudio(file)
                    return
                }
            }
            
            // 如果是WAV文件，直接播放
            if (file.extension.equals("wav", ignoreCase = true)) {
                // 检查WAV文件大小
                if (file.length() < 44) { // WAV头至少44字节
                    Toast.makeText(this, "WAV file format error or file too small", Toast.LENGTH_SHORT).show()
                    Log.e("VoiceRecording", "WAV file too small: ${file.length()} bytes")
                    return
                }
                playWavFile(file)
                return
            }
            
            // 如果是其他格式，尝试直接播放
            Toast.makeText(this, "Attempting to play file: ${file.name}", Toast.LENGTH_SHORT).show()
            playWavFile(file)
            
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error playing recording: ${e.message}")
            Toast.makeText(this, "播放失败: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
            stopPlayback()
        }
    }
    
    // 播放WAV文件
    private fun playWavFile(file: File) {
        try {
            // 停止当前播放（如果有）
            stopPlayback()
            
            Log.d("VoiceRecording", "Playing WAV file: ${file.absolutePath}")
            
            // 检查文件是否存在且可读
            if (!file.exists() || !file.canRead()) {
                Toast.makeText(this, "文件不存在或无法读取", Toast.LENGTH_SHORT).show()
                Log.e("VoiceRecording", "File does not exist or cannot be read: ${file.absolutePath}")
                return
            }
            
            // 检查文件大小
            if (file.length() == 0L) {
                Toast.makeText(this, "File is empty", Toast.LENGTH_SHORT).show()
                Log.e("VoiceRecording", "File is empty: ${file.absolutePath}")
                return
            }
            
            // 请求音频焦点 - 参考BluetoothAudioActivity的实现
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()

                audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(audioAttributes)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()

                val result = audioManager.requestAudioFocus(audioFocusRequest!!)
                if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    Toast.makeText(this, "无法获取音频焦点", Toast.LENGTH_SHORT).show()
                    Log.e("VoiceRecording", "Failed to get audio focus")
                    return
                }
            } else {
                @Suppress("DEPRECATION")
                val result = audioManager.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
                if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    Toast.makeText(this, "无法获取音频焦点", Toast.LENGTH_SHORT).show()
                    Log.e("VoiceRecording", "Failed to get audio focus")
                    return
                }
            }
            
            // 在创建MediaPlayer前输出音频状态
            logAudioState("Before creating MediaPlayer")
            
            // 确保音频输出到蓝牙设备（如果连接了蓝牙设备）
            ensureBluetoothAudioRouting()
            
            // 创建新的MediaPlayer
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                
                setDataSource(file.absolutePath)
                
                // 使用异步准备避免阻塞主线程
                prepareAsync()
                
                setOnPreparedListener { 
                    Log.d("VoiceRecording", "MediaPlayer prepared, starting playback")
                    // 再次确认音频输出设置
                    logAudioState("Just before starting playback")
                    it.start() 
                    Toast.makeText(this@VoiceRecordingActivity, "正在播放录音", Toast.LENGTH_SHORT).show()
                }
                
                setOnCompletionListener { 
                    Log.d("VoiceRecording", "Playback completed")
                    stopPlayback() 
                }
                
                setOnErrorListener { _, what, extra ->
                    Log.e("VoiceRecording", "MediaPlayer error: what=$what, extra=$extra")
                    Toast.makeText(this@VoiceRecordingActivity, "播放失败: 错误代码=$what", Toast.LENGTH_SHORT).show()
                    stopPlayback()
                    true
                }
            }
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error playing WAV file: ${e.message}")
            Toast.makeText(this, "播放失败: ${e.message}", Toast.LENGTH_SHORT).show()
            stopPlayback()
        }
    }
    
    // 将PCM文件转换为WAV文件
    private fun convertPcmToWav(pcmFile: File): File? {
        try {
            val wavFile = File(pcmFile.parentFile, pcmFile.nameWithoutExtension + ".wav")
            if (wavFile.exists()) {
                return wavFile
            }
            
            // 复制PCM数据并添加WAV头
            val pcmData = pcmFile.readBytes()
            val outputStream = FileOutputStream(wavFile)
            
            // 写入WAV头 - 注意正确计算数据大小
            writeWavHeader(outputStream, pcmData.size)
            
            // 写入PCM数据
            outputStream.write(pcmData)
            outputStream.close()
            
            Log.d("VoiceRecording", "PCM file converted to WAV: ${wavFile.absolutePath}, size: ${wavFile.length()}")
            Toast.makeText(this, "已将PCM文件转换为WAV格式", Toast.LENGTH_SHORT).show()
            return wavFile
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error converting PCM to WAV: ${e.message}")
            e.printStackTrace()
            return null
        }
    }
    
    // 停止播放
    private fun stopPlayback() {
        try {
            // 释放音频焦点
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let {
                    audioManager.abandonAudioFocusRequest(it)
                    Log.d("VoiceRecording", "释放音频焦点 (API 26+)")
                }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(audioFocusChangeListener)
                Log.d("VoiceRecording", "释放音频焦点 (API < 26)")
            }
            
            // 停止和释放MediaPlayer
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
                Log.d("VoiceRecording", "MediaPlayer stopped and released")
            }
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error stopping playback: ${e.message}")
            e.printStackTrace()
            mediaPlayer = null
        }
    }
    
    // 直接播放PCM原始数据
    private fun playRawAudio(file: File) {
        try {
            Log.d("VoiceRecording", "Attempting to play raw PCM file: ${file.absolutePath}")
            
            // 输出当前音频状态
            logAudioState("Before playing raw PCM")
            
            // 确保音频输出到蓝牙设备（如果连接了蓝牙设备）
            if (connectedDevice != null) {
                // 尝试切换到A2DP模式用于音频播放
                audioManager.stopBluetoothSco() // 停止SCO，因为它主要用于录音
                audioManager.isBluetoothScoOn = false
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = false
                
                // 检查当前音频输出设备
                val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                var bluetoothDeviceFound = false
                for (device in devices) {
                    if (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || 
                        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                        Log.d("VoiceRecording", "Found Bluetooth audio output device: ${device.productName}")
                        bluetoothDeviceFound = true
                    }
                }
                
                if (!bluetoothDeviceFound) {
                    Log.w("VoiceRecording", "No Bluetooth audio output device found, playback may use phone speaker")
                }
            }
            
            // 创建临时WAV文件
            val tempWavFile = File(cacheDir, "temp_${System.currentTimeMillis()}.wav")
            val pcmData = file.readBytes()
            val outputStream = FileOutputStream(tempWavFile)
            
            // 写入WAV头
            writeWavHeader(outputStream, pcmData.size)
            
            // 写入PCM数据
            outputStream.write(pcmData)
            outputStream.close()
            
            Log.d("VoiceRecording", "Created temporary WAV file: ${tempWavFile.absolutePath}, size: ${tempWavFile.length()}")
            
            // 播放临时WAV文件
            val tempMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setLegacyStreamType(AudioManager.STREAM_MUSIC) // 确保使用音乐流，这对蓝牙播放很重要
                        .build()
                )
                setDataSource(tempWavFile.absolutePath)
                setOnPreparedListener { 
                    Log.d("VoiceRecording", "TempMediaPlayer prepared, starting playback")
                    // 再次确认音频输出设置
                    logAudioState("Just before starting raw PCM playback")
                    it.start() 
                    Toast.makeText(this@VoiceRecordingActivity, "正在播放录音", Toast.LENGTH_SHORT).show()
                }
                setOnCompletionListener { 
                    tempWavFile.delete()
                    Log.d("VoiceRecording", "Playback completed and temporary WAV file deleted")
                    release()
                    this@VoiceRecordingActivity.mediaPlayer = null
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("VoiceRecording", "TempMediaPlayer error: what=$what, extra=$extra")
                    Toast.makeText(this@VoiceRecordingActivity, "播放失败: 错误代码=$what", Toast.LENGTH_SHORT).show()
                    tempWavFile.delete()
                    release()
                    this@VoiceRecordingActivity.mediaPlayer = null
                    true
                }
                
                try {
                    prepare() // 使用同步prepare
                    Log.d("VoiceRecording", "TempMediaPlayer prepare successful")
                } catch (e: Exception) {
                    Log.e("VoiceRecording", "Error preparing TempMediaPlayer: ${e.message}")
                    e.printStackTrace()
                    throw e // 重新抛出异常以便外部捕获
                }
            }
            
            // 保存引用
            mediaPlayer = tempMediaPlayer
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error playing raw audio: ${e.message}")
            Toast.makeText(this, "播放原始音频失败: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }
    
    // 写入WAV文件头
    private fun writeWavHeader(outputStream: FileOutputStream, fileLength: Int) {
        try {
            val headerSize = 44
            val dataSize = fileLength // PCM数据大小
            val totalSize = dataSize + 36 // RIFF chunk size = data size + 36 (header size - 8)
            val longSampleRate = sampleRate.toLong()
            val byteRate = (sampleRate * 2).toLong() // 16位单声道，每秒字节数 = 采样率 * 每个采样点字节数
            
            Log.d("VoiceRecording", "Creating WAV header: sampleRate=$sampleRate, dataSize=$dataSize bytes")
            
            val header = ByteArray(headerSize)
            header[0] = 'R'.code.toByte() // RIFF/WAVE header
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            header[4] = (totalSize and 0xff).toByte() // RIFF chunk size
            header[5] = (totalSize shr 8 and 0xff).toByte()
            header[6] = (totalSize shr 16 and 0xff).toByte()
            header[7] = (totalSize shr 24 and 0xff).toByte()
            header[8] = 'W'.code.toByte() // WAVE
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            header[12] = 'f'.code.toByte() // 'fmt ' chunk
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            header[16] = 16 // 4 bytes: size of 'fmt ' chunk
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // format = 1 (PCM)
            header[21] = 0
            header[22] = 1 // 单声道
            header[23] = 0
            header[24] = (longSampleRate and 0xff).toByte() // 采样率
            header[25] = (longSampleRate shr 8 and 0xff).toByte()
            header[26] = (longSampleRate shr 16 and 0xff).toByte()
            header[27] = (longSampleRate shr 24 and 0xff).toByte()
            header[28] = (byteRate and 0xff).toByte() // 字节率
            header[29] = (byteRate shr 8 and 0xff).toByte()
            header[30] = (byteRate shr 16 and 0xff).toByte()
            header[31] = (byteRate shr 24 and 0xff).toByte()
            header[32] = 2 // block align (2 bytes per sample for 16-bit mono)
            header[33] = 0
            header[34] = 16 // 位深度 (16 bits)
            header[35] = 0
            header[36] = 'd'.code.toByte() // data chunk
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            header[40] = (dataSize and 0xff).toByte() // 数据大小
            header[41] = (dataSize shr 8 and 0xff).toByte()
            header[42] = (dataSize shr 16 and 0xff).toByte()
            header[43] = (dataSize shr 24 and 0xff).toByte()
            
            outputStream.write(header, 0, headerSize)
            Log.d("VoiceRecording", "WAV header written, data size: $dataSize, total size: $totalSize")
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error writing WAV header: ${e.message}")
            e.printStackTrace()
        }
    }
    
    // 更新WAV文件头
    private fun updateWavHeader(randomAccessFile: RandomAccessFile, fileLength: Int) {
        randomAccessFile.seek(0)
        writeWavHeader(object : FileOutputStream("dummy") {
            override fun write(b: ByteArray, off: Int, len: Int) {
                randomAccessFile.write(b, off, len)
            }
        }, fileLength)
    }
    
    // 验证WAV文件是否有效
    private fun validateWavFile(file: File): Boolean {
        try {
            if (!file.exists() || file.length() < 44) { // WAV头至少需要 44 字节
                Log.e("VoiceRecording", "WAV file validation failed: file too small or doesn't exist")
                return false
            }
            
            val buffer = ByteArray(12)
            val inputStream = file.inputStream()
            
            // 读取前 12 字节来验证 RIFF/WAVE 标识
            val bytesRead = inputStream.read(buffer, 0, 12)
            inputStream.close()
            
            if (bytesRead != 12) {
                Log.e("VoiceRecording", "WAV file validation failed: couldn't read header")
                return false
            }
            
            // 验证 RIFF 标识
            val riffHeader = String(buffer, 0, 4, Charsets.US_ASCII)
            if (riffHeader != "RIFF") {
                Log.e("VoiceRecording", "WAV file validation failed: invalid RIFF header")
                return false
            }
            
            // 验证 WAVE 标识
            val waveHeader = String(buffer, 8, 4, Charsets.US_ASCII)
            if (waveHeader != "WAVE") {
                Log.e("VoiceRecording", "WAV file validation failed: invalid WAVE header")
                return false
            }
            
            Log.d("VoiceRecording", "WAV file validation successful")
            return true
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error validating WAV file: ${e.message}")
            return false
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        stopRecording()
        stopPlayback()
        
        // Stop Bluetooth SCO if it's on
        if (audioManager.isBluetoothScoOn) {
            audioManager.stopBluetoothSco()
            audioManager.isBluetoothScoOn = false
        }
        
        // 释放测试音频资源
        testToneGenerator?.release()
        testToneGenerator = null
    }
    
    // 输出当前音频状态信息 - 简化版本已删除
    // 使用下面的详细版本
    
    // 获取音频模式名称
    private fun getAudioModeName(mode: Int): String {
        return when (mode) {
            AudioManager.MODE_NORMAL -> "MODE_NORMAL"
            AudioManager.MODE_RINGTONE -> "MODE_RINGTONE"
            AudioManager.MODE_IN_CALL -> "MODE_IN_CALL"
            AudioManager.MODE_IN_COMMUNICATION -> "MODE_IN_COMMUNICATION"
            AudioManager.MODE_CALL_SCREENING -> "MODE_CALL_SCREENING"
            else -> "UNKNOWN ($mode)"
        }
    }
    
    // 获取设备类型名称
    private fun getDeviceTypeName(type: Int): String {
        return when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "BUILTIN_SPEAKER"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "WIRED_HEADSET"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "WIRED_HEADPHONES"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BLUETOOTH_SCO"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BLUETOOTH_A2DP"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "BUILTIN_EARPIECE"
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "BUILTIN_MIC"
            AudioDeviceInfo.TYPE_USB_DEVICE -> "USB_DEVICE"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "USB_HEADSET"
            else -> "OTHER ($type)"
        }
    }
    
    // 记录当前音频状态，用于调试
    private fun logAudioState(context: String) {
        try {
            // 创建一个日志标记
            val logTag = "AudioState_$context"
            
            // 记录当前音频模式
            val mode = when(audioManager.mode) {
                AudioManager.MODE_NORMAL -> "MODE_NORMAL"
                AudioManager.MODE_RINGTONE -> "MODE_RINGTONE"
                AudioManager.MODE_IN_CALL -> "MODE_IN_CALL"
                AudioManager.MODE_IN_COMMUNICATION -> "MODE_IN_COMMUNICATION"
                else -> "MODE_UNKNOWN (${audioManager.mode})"
            }
            Log.d(logTag, "音频模式: $mode")
            
            // 记录扬声器状态
            Log.d(logTag, "扬声器状态: ${if (audioManager.isSpeakerphoneOn) "开启" else "关闭"}")
            
            // 记录蓝牙SCO状态
            Log.d(logTag, "蓝牙SCO状态: ${if (audioManager.isBluetoothScoOn) "开启" else "关闭"}")
            
            // 记录当前音量
            val musicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val maxMusicVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val voiceCallVolume = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
            val maxVoiceCallVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL)
            
            Log.d(logTag, "音乐音量: $musicVolume/$maxMusicVolume")
            Log.d(logTag, "通话音量: $voiceCallVolume/$maxVoiceCallVolume")
            
            // 检查当前连接的音频设备
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                Log.d(logTag, "当前连接的输出设备: ${devices.size} 个")
                
                devices.forEachIndexed { index, device ->
                    val deviceType = getDeviceTypeName(device.type)
                    val isActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        "[${if (device.isSource) "输入" else "输出"}]" + 
                        "[${if (device.isSink) "可作为输出" else "不可作为输出"}]"
                    } else {
                        ""
                    }
                    
                    Log.d(logTag, "  设备 $index: $deviceType ${device.productName} $isActive")
                }
                
                // 检查输入设备
                val inputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
                Log.d(logTag, "当前连接的输入设备: ${inputDevices.size} 个")
                
                inputDevices.forEachIndexed { index, device ->
                    val deviceType = getDeviceTypeName(device.type)
                    val isActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        "[${if (device.isSource) "输入" else "输出"}]"
                    } else {
                        ""
                    }
                    
                    Log.d(logTag, "  输入设备 $index: $deviceType ${device.productName} $isActive")
                }
            }
            
            // 检查蓝牙连接状态
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                val bluetoothHeadsetConnected = bluetoothAdapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
                val bluetoothA2dpConnected = bluetoothAdapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
                
                Log.d(logTag, "蓝牙耳机连接状态: ${if (bluetoothHeadsetConnected) "已连接" else "未连接"}")
                Log.d(logTag, "蓝牙A2DP连接状态: ${if (bluetoothA2dpConnected) "已连接" else "未连接"}")
                
                if (connectedDevice != null) {
                    Log.d(logTag, "当前连接的蓝牙设备: ${connectedDevice?.name} (${connectedDevice?.address})")
                } else {
                    Log.d(logTag, "当前未连接蓝牙设备")
                }
            } else {
                Log.d(logTag, "无法检查蓝牙连接状态，缺少权限")
            }
            
            // 添加分隔线便于日志查看
            Log.d(logTag, "----------------------------------------")
            
        } catch (e: Exception) {
            Log.e("AudioState", "记录音频状态时出错: ${e.message}")
            e.printStackTrace()
        }
    }
    
    // 测试音频生成器
    private var testToneGenerator: ToneGenerator? = null
    
    // 确保蓝牙音频路由正确
    private fun ensureBluetoothAudioRouting() {
        if (connectedDevice != null) {
            Log.d("VoiceRecording", "正在设置蓝牙音频路由...")
            
            // 先记录当前状态
            logAudioState("设置蓝牙路由前")
            
            // 停止SCO，因为我们要用A2DP播放
            audioManager.stopBluetoothSco()
            audioManager.isBluetoothScoOn = false
            
            // 设置音频模式为正常模式（音乐播放）
            audioManager.mode = AudioManager.MODE_NORMAL
            
            // 关闭扬声器
            audioManager.isSpeakerphoneOn = false
            
            // 设置音量到中等水平（确保可以听到）
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val targetVolume = maxVolume * 3 / 4  // 设置为最大音量的75%
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                targetVolume,
                0  // 不显示音量条
            )
            
            // 记录设置后的状态
            logAudioState("设置蓝牙路由后")
            
            Toast.makeText(this, "已尝试将音频路由到蓝牙设备", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "未连接蓝牙设备", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 测试蓝牙音频输出
    private fun testBluetoothAudio() {
        try {
            // 先确保蓝牙音频路由正确
            ensureBluetoothAudioRouting()
            
            // 输出当前状态
            Log.d("VoiceRecording", "测试蓝牙音频输出...")
            Toast.makeText(this, "正在播放测试音频...", Toast.LENGTH_SHORT).show()
            
            // 释放之前的生成器
            testToneGenerator?.release()
            
            // 创建新的音频生成器，使用STREAM_MUSIC确保通过蓝牙播放
            testToneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80) // 80%音量
            
            // 播放一个测试音调
            testToneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1000) // 播放1秒
            
            // 生成并播放测试音频
            generateAndPlayTestTone()
            
        } catch (e: Exception) {
            Log.e("VoiceRecording", "测试蓝牙音频时出错: ${e.message}")
            Toast.makeText(this, "测试音频失败: ${e.message}", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }
    
    // 生成并播放测试音频
    private fun generateAndPlayTestTone() {
        try {
            // 生成一个简单的正弦波文件
            val sampleRate = 44100
            val duration = 1 // 秒
            val numSamples = duration * sampleRate
            val buffer = ByteArray(numSamples * 2) // 16-bit PCM
            val frequency = 440.0 // A4音高
            
            // 生成正弦波
            for (i in 0 until numSamples) {
                val sample = (Math.sin(2 * Math.PI * i / (sampleRate / frequency)) * 32767).toInt().toShort()
                buffer[i * 2] = (sample.toInt() and 0xFF).toByte()
                buffer[i * 2 + 1] = (sample.toInt() shr 8 and 0xFF).toByte()
            }
            
            // 创建临时WAV文件
            val tempWavFile = File(cacheDir, "test_tone_${System.currentTimeMillis()}.wav")
            val outputStream = FileOutputStream(tempWavFile)
            
            // 写入WAV头
            val headerSize = 44
            val header = ByteArray(headerSize)
            val totalDataLen = buffer.size + 36
            val bitrate = sampleRate * 16 * 1 / 8
            
            header[0] = 'R'.code.toByte() // RIFF
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            header[4] = (totalDataLen and 0xff).toByte()
            header[5] = (totalDataLen shr 8 and 0xff).toByte()
            header[6] = (totalDataLen shr 16 and 0xff).toByte()
            header[7] = (totalDataLen shr 24 and 0xff).toByte()
            header[8] = 'W'.code.toByte() // WAVE
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()
            header[12] = 'f'.code.toByte() // fmt
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            header[16] = 16 // 子块大小为16
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // 格式为PCM
            header[21] = 0
            header[22] = 1 // 单声道
            header[23] = 0
            header[24] = (sampleRate and 0xff).toByte() // 采样率
            header[25] = (sampleRate shr 8 and 0xff).toByte()
            header[26] = (sampleRate shr 16 and 0xff).toByte()
            header[27] = (sampleRate shr 24 and 0xff).toByte()
            header[28] = (bitrate and 0xff).toByte() // 比特率
            header[29] = (bitrate shr 8 and 0xff).toByte()
            header[30] = (bitrate shr 16 and 0xff).toByte()
            header[31] = (bitrate shr 24 and 0xff).toByte()
            header[32] = 2 // 块对齐
            header[33] = 0
            header[34] = 16 // 每个采样点的位数
            header[35] = 0
            header[36] = 'd'.code.toByte() // data
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            header[40] = (buffer.size and 0xff).toByte() // 数据大小
            header[41] = (buffer.size shr 8 and 0xff).toByte()
            header[42] = (buffer.size shr 16 and 0xff).toByte()
            header[43] = (buffer.size shr 24 and 0xff).toByte()
            
            outputStream.write(header)
            outputStream.write(buffer)
            outputStream.close()
            
            Log.d("VoiceRecording", "生成了测试音频文件: ${tempWavFile.absolutePath}")
            
            // 播放测试音频
            val testMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setLegacyStreamType(AudioManager.STREAM_MUSIC)
                        .build()
                )
                setDataSource(tempWavFile.absolutePath)
                setOnPreparedListener { 
                    Log.d("VoiceRecording", "TestTone MediaPlayer prepared, starting playback")
                    logAudioState("Just before playing generated test tone")
                    it.start() 
                }
                setOnCompletionListener { 
                    tempWavFile.delete()
                    Log.d("VoiceRecording", "Test tone playback completed and temporary file deleted")
                    release()
                    mediaPlayer = null
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("VoiceRecording", "TestTone MediaPlayer error: what=$what, extra=$extra")
                    tempWavFile.delete()
                    release()
                    mediaPlayer = null
                    true
                }
                prepare()
            }
            
            // 保存引用
            mediaPlayer = testMediaPlayer
            
        } catch (e: Exception) {
            Log.e("VoiceRecording", "Error generating and playing test tone: ${e.message}")
            e.printStackTrace()
        }
    }
}
