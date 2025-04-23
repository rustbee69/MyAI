package com.myai.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.myai.R
import kotlinx.coroutines.launch

class BluetoothAudioActivity : ComponentActivity() {
    private lateinit var bluetoothAdapter: BluetoothAdapter
    private lateinit var audioManager: AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var connectedDevice: BluetoothDevice? = null
    private var isPlaying = false
    private var pairedDevices = mutableStateListOf<BluetoothDevice>()
    private var audioFocusRequest: AudioFocusRequest? = null

    private val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    } else {
        arrayOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.ACCESS_FINE_LOCATION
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
                "Bluetooth permissions are required for this feature",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(
                            BluetoothDevice.EXTRA_DEVICE,
                            BluetoothDevice::class.java
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    device?.let {
                        connectedDevice = it
                        val deviceName = if (ActivityCompat.checkSelfPermission(
                                this@BluetoothAudioActivity,
                                Manifest.permission.BLUETOOTH_CONNECT
                            ) == PackageManager.PERMISSION_GRANTED
                        ) {
                            it.name ?: "Unknown Device"
                        } else {
                            "Unknown Device"
                        }
                        
                        Toast.makeText(
                            context,
                            "Connected to $deviceName",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    stopPlayback()
                    connectedDevice = null
                    Toast.makeText(context, "Bluetooth device disconnected", Toast.LENGTH_SHORT).show()
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (state == BluetoothAdapter.STATE_OFF) {
                        stopPlayback()
                        connectedDevice = null
                        pairedDevices.clear()
                    } else if (state == BluetoothAdapter.STATE_ON) {
                        initBluetooth()
                    }
                }
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                stopPlayback()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pausePlayback()
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (mediaPlayer != null && !isPlaying) {
                    resumePlayback()
                }
            }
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
        
        // Register Bluetooth receivers
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        registerReceiver(bluetoothReceiver, filter)
        
        setContent {
            BluetoothAudioScreen()
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun BluetoothAudioScreen() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        
        MaterialTheme {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Bluetooth Audio Player") },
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
                                text = "Bluetooth Status",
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
                                        "Bluetooth is ON" else "Bluetooth is OFF",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Connected device: ",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (ActivityCompat.checkSelfPermission(
                                        this@BluetoothAudioActivity,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    ) == PackageManager.PERMISSION_GRANTED) {
                                    connectedDevice?.name ?: "None"
                                } else {
                                    "None"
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
                    
                    // Paired Devices
                    if (pairedDevices.isNotEmpty()) {
                        Text(
                            text = "Paired Devices",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                        
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(pairedDevices) { device ->
                                val isConnected = connectedDevice?.address == device.address
                                
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    onClick = {
                                        scope.launch {
                                            connectToDevice(device)
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (ActivityCompat.checkSelfPermission(
                                                        this@BluetoothAudioActivity,
                                                        Manifest.permission.BLUETOOTH_CONNECT
                                                    ) == PackageManager.PERMISSION_GRANTED) {
                                                    device.name ?: "Unknown Device"
                                                } else {
                                                    "Unknown Device"
                                                },
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = device.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        
                                        if (isConnected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Connected",
                                                tint = MaterialTheme.colorScheme.primary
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
                                text = "No paired devices found",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    // Playback Controls
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Music Playback",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Button(
                                    onClick = {
                                        if (connectedDevice != null) {
                                            if (isPlaying) {
                                                stopPlayback()
                                            } else {
                                                startPlayback(context)
                                            }
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Please connect to a Bluetooth device first",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    enabled = connectedDevice != null
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop" else "Play"
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = if (isPlaying) "Stop" else "Play")
                                }
                                
                                Button(
                                    onClick = {
                                        if (::bluetoothAdapter.isInitialized) {
                                            refreshPairedDevices()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "Bluetooth not available",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                ) {
                                    Text(text = "Refresh Devices")
                                }
                            }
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
            refreshPairedDevices()
        }
    }

    private fun refreshPairedDevices() {
        pairedDevices.clear()
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            bluetoothAdapter.bondedDevices?.forEach { device ->
                pairedDevices.add(device)
            }
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Check if device is already connected
        val a2dpProfile = bluetoothAdapter.getProfileProxy(
            this,
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (profile == BluetoothProfile.A2DP) {
                        val a2dp = proxy as android.bluetooth.BluetoothA2dp
                        val connectedDevices = if (ActivityCompat.checkSelfPermission(
                                this@BluetoothAudioActivity,
                                Manifest.permission.BLUETOOTH_CONNECT
                            ) == PackageManager.PERMISSION_GRANTED) {
                            a2dp.connectedDevices
                        } else {
                            emptyList()
                        }

                        if (connectedDevices.contains(device)) {
                            connectedDevice = device
                            Toast.makeText(
                                this@BluetoothAudioActivity,
                                "Already connected to ${if (ActivityCompat.checkSelfPermission(
                                        this@BluetoothAudioActivity,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    ) == PackageManager.PERMISSION_GRANTED) {
                                    device.name ?: "Unknown Device"
                                } else {
                                    "Unknown Device"
                                }}",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            // Connect to the device
                            try {
                                val connectMethod = a2dp.javaClass.getMethod(
                                    "connect",
                                    BluetoothDevice::class.java
                                )
                                connectMethod.invoke(a2dp, device)
                                connectedDevice = device
                                Toast.makeText(
                                    this@BluetoothAudioActivity,
                                    "Connecting to ${if (ActivityCompat.checkSelfPermission(
                                            this@BluetoothAudioActivity,
                                            Manifest.permission.BLUETOOTH_CONNECT
                                        ) == PackageManager.PERMISSION_GRANTED) {
                                        device.name ?: "Unknown Device"
                                    } else {
                                        "Unknown Device"
                                    }}...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(
                                    this@BluetoothAudioActivity,
                                    "Failed to connect: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        bluetoothAdapter.closeProfileProxy(BluetoothProfile.A2DP, proxy)
                    }
                }

                override fun onServiceDisconnected(profile: Int) {
                    // Do nothing
                }
            },
            BluetoothProfile.A2DP
        )
    }

    private fun startPlayback(context: Context) {
        if (mediaPlayer == null) {
            // Request audio focus
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(audioAttributes)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()

                val result = audioManager.requestAudioFocus(audioFocusRequest!!)
                if (result != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                    Toast.makeText(context, "Cannot get audio focus", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(context, "Cannot get audio focus", Toast.LENGTH_SHORT).show()
                    return
                }
            }

            try {
                // Create a raw resource ID for the sample music file
                val resourceId = context.resources.getIdentifier("a", "raw", context.packageName)
                
                if (resourceId == 0) {
                    Toast.makeText(
                        context,
                        "Could not find audio resource",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }
                
                mediaPlayer = MediaPlayer().apply {
                    // Use a sample audio file from resources using the resource ID directly
                    val uri = "android.resource://${context.packageName}/$resourceId"
                    setDataSource(context, android.net.Uri.parse(uri))
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    // Use prepareAsync instead of prepare to avoid blocking the main thread
                    prepareAsync()
                    
                    // Set an onPrepared listener to start playback when ready
                    setOnPreparedListener {
                        start()
                        this@BluetoothAudioActivity.isPlaying = true
                    }
                    
                    // Set an error listener to handle playback errors
                    setOnErrorListener { _, what, extra ->
                        Toast.makeText(
                            context,
                            "Playback error: $what, $extra",
                            Toast.LENGTH_SHORT
                        ).show()
                        this@BluetoothAudioActivity.isPlaying = false
                        true
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Error setting up audio: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } else {
            resumePlayback()
        }
    }

    private fun pausePlayback() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                isPlaying = false
            }
        }
    }

    private fun resumePlayback() {
        mediaPlayer?.let {
            if (!it.isPlaying) {
                it.start()
                isPlaying = true
            }
        }
    }

    private fun stopPlayback() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.stop()
            }
            it.release()
            mediaPlayer = null
            isPlaying = false
        }

        // Abandon audio focus
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPlayback()
        unregisterReceiver(bluetoothReceiver)
    }
}
