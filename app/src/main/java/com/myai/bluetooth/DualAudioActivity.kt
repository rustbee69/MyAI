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
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class DualAudioActivity : ComponentActivity() {
    private lateinit var bluetoothAdapter: BluetoothAdapter
    private lateinit var audioManager: AudioManager
    private var connectedDevice: BluetoothDevice? = null
    
    // Recording variables
    private var isRecording = false
    private var recordingThread: Thread? = null
    private var audioRecord: AudioRecord? = null
    private var outputFile: File? = null
    private var outputStream: FileOutputStream? = null
    
    // Playback variables
    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false
    
    // Audio recording parameters
    private val sampleRate = 44100
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
    
    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
    } else {
        arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN
        )
    }
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            initBluetooth()
        } else {
            Toast.makeText(
                this,
                "必须授予所有权限才能使用此功能",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        
        // Check for permissions
        if (hasRequiredPermissions()) {
            initBluetooth()
        } else {
            permissionLauncher.launch(requiredPermissions)
        }
        
        setContent {
            DualAudioScreen()
        }
    }
    
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun DualAudioScreen() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        var recordingState by remember { mutableStateOf(isRecording) }
        var playbackState by remember { mutableStateOf(isPlaying) }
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
                        title = { Text("同步音频播放与录制") },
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
                                        this@DualAudioActivity,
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
                    
                    // Dual Audio Controls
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
                                text = "同步音频控制",
                                style = MaterialTheme.typography.titleMedium
                            )
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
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
                                // Recording button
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
                                
                                // Playback button
                                Button(
                                    onClick = {
                                        if (!playbackState) {
                                            scope.launch {
                                                val success = startPlayback(context)
                                                if (success) {
                                                    playbackState = true
                                                }
                                            }
                                        } else {
                                            scope.launch {
                                                stopPlayback()
                                                playbackState = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (playbackState) 
                                            MaterialTheme.colorScheme.error 
                                        else 
                                            MaterialTheme.colorScheme.secondary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (playbackState) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = if (playbackState) "停止播放" else "开始播放"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = if (playbackState) "停止播放" else "播放音频")
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Dual operation button
                            Button(
                                onClick = {
                                    scope.launch {
                                        if (!recordingState && !playbackState) {
                                            // Start both
                                            val recordSuccess = startRecording(context)
                                            val playSuccess = startPlayback(context)
                                            
                                            if (recordSuccess) {
                                                recordingState = true
                                                recordingTimeSeconds = 0
                                            }
                                            
                                            if (playSuccess) {
                                                playbackState = true
                                            }
                                        } else {
                                            // Stop both
                                            if (recordingState) {
                                                stopRecording()
                                                recordingState = false
                                                // Refresh the list of recordings
                                                val recordings = getRecordingsDirectory().listFiles()?.filter { 
                                                    it.extension == "wav" || it.extension == "pcm" 
                                                }?.sortedByDescending { it.lastModified() } ?: emptyList()
                                                recordedFiles = recordings
                                            }
                                            
                                            if (playbackState) {
                                                stopPlayback()
                                                playbackState = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (recordingState || playbackState) 
                                        MaterialTheme.colorScheme.error 
                                    else 
                                        MaterialTheme.colorScheme.tertiary
                                )
                            ) {
                                Icon(
                                    imageVector = if (recordingState || playbackState) 
                                        Icons.Default.Stop 
                                    else 
                                        Icons.Default.PlayCircle,
                                    contentDescription = if (recordingState || playbackState) 
                                        "停止所有" 
                                    else 
                                        "同时播放和录制"
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (recordingState || playbackState) 
                                        "停止所有" 
                                    else 
                                        "同时播放和录制"
                                )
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
        return requiredPermissions.all {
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
                                    this@DualAudioActivity,
                                    "已连接到 ${if (ActivityCompat.checkSelfPermission(
                                            this@DualAudioActivity,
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
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_MUSIC), "VoiceRecordings")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }
    
    private fun startRecording(context: Context): Boolean {
        if (isRecording) {
            return false
        }
        
        try {
            // Create output file
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            outputFile = File(getRecordingsDirectory(), "recording_$timestamp.pcm")
            outputStream = FileOutputStream(outputFile)
            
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
            val audioSource = if (connectedDevice != null) {
                // Start Bluetooth SCO if available
                audioManager.startBluetoothSco()
                audioManager.isBluetoothScoOn = true
                Log.d("DualAudio", "Started Bluetooth SCO for recording")
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.MIC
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
                            Log.e("DualAudio", "Error writing to file: ${e.message}")
                            break
                        }
                    }
                }
            }
            
            Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show()
            return true
        } catch (e: Exception) {
            Log.e("DualAudio", "Error starting recording: ${e.message}")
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
            
            outputStream?.close()
            outputStream = null
            
            // Only stop Bluetooth SCO if we're not playing audio
            if (!isPlaying && audioManager.isBluetoothScoOn) {
                audioManager.stopBluetoothSco()
                audioManager.isBluetoothScoOn = false
                Log.d("DualAudio", "Stopped Bluetooth SCO for recording")
            }
            
            Toast.makeText(this, "Recording saved: ${outputFile?.name}", Toast.LENGTH_SHORT).show()
            Log.d("DualAudio", "Recording saved: ${outputFile?.absolutePath}")
        } catch (e: Exception) {
            Log.e("DualAudio", "Error stopping recording: ${e.message}")
        }
    }
    
    private fun startPlayback(context: Context): Boolean {
        if (isPlaying) {
            return false
        }
        
        try {
            // Get resource ID for the audio file
            val resourceId = resources.getIdentifier("a", "raw", packageName)
            if (resourceId == 0) {
                Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
                return false
            }
            
            // Request audio focus
            val result = audioManager.requestAudioFocus(
                { focusChange ->
                    when (focusChange) {
                        AudioManager.AUDIOFOCUS_LOSS,
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                            stopPlayback()
                        }
                    }
                },
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
            
            if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                Toast.makeText(context, "无法获取音频焦点", Toast.LENGTH_SHORT).show()
                return false
            }
            
            // Configure audio routing for playback
            if (connectedDevice != null) {
                // Use A2DP for playback
                audioManager.mode = AudioManager.MODE_NORMAL
                audioManager.isSpeakerphoneOn = false
                audioManager.isBluetoothA2dpOn = true
                Log.d("DualAudio", "Set up A2DP for playback")
            }
            
            // Initialize MediaPlayer
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                
                // Set data source from raw resource
                val afd = resources.openRawResourceFd(resourceId)
                if (afd != null) {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                
                setOnPreparedListener {
                    start()
                    this@DualAudioActivity.isPlaying = true
                }
                
                setOnCompletionListener {
                    this@DualAudioActivity.stopPlayback()
                }
                
                setOnErrorListener { _, what, extra ->
                    Log.e("DualAudio", "MediaPlayer error: $what, $extra")
                    this@DualAudioActivity.stopPlayback()
                    Toast.makeText(context, "播放错误: $what", Toast.LENGTH_SHORT).show()
                    true
                }
                
                prepareAsync()
            }
            
            return true
        } catch (e: Exception) {
            Log.e("DualAudio", "Error starting playback: ${e.message}")
            Toast.makeText(context, "播放启动失败: ${e.message}", Toast.LENGTH_SHORT).show()
            stopPlayback()
            return false
        }
    }
    
    private fun stopPlayback() {
        if (!isPlaying) {
            return
        }
        
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            
            // Abandon audio focus
            audioManager.abandonAudioFocus(null)
            
            // Only stop Bluetooth SCO if we're not recording
            if (!isRecording && audioManager.isBluetoothScoOn) {
                audioManager.stopBluetoothSco()
                audioManager.isBluetoothScoOn = false
            }
            
            isPlaying = false
        } catch (e: Exception) {
            Log.e("DualAudio", "Error stopping playback: ${e.message}")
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
    
    override fun onDestroy() {
        super.onDestroy()
        stopRecording()
        stopPlayback()
        
        // Stop Bluetooth SCO if it's on
        if (audioManager.isBluetoothScoOn) {
            audioManager.stopBluetoothSco()
            audioManager.isBluetoothScoOn = false
        }
    }
}
