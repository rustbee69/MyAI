package com.myai.ui.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

@Composable
fun VoiceRecordingView(
    amplitude: Float,
    onStopRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 将振幅值映射到可视化大小 (0-100)
    val visualAmplitude = max(amplitude * 0.8f, 10f)
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x80000000)), // 半透明黑色背景
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // 录音波形可视化
            Box(
                modifier = Modifier
                    .size(visualAmplitude.dp + 100.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFAA85FB),
                                Color(0x00AA85FB)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 内部圆形
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF9F7DE8),
                                    Color(0xFFAA85FB)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Recording...",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }
            }
            
            // 停止录音按钮
            Button(
                onClick = onStopRecording,
                modifier = Modifier
                    .padding(16.dp)
                    .height(48.dp)
                    .widthIn(min = 120.dp)
                    .clip(RoundedCornerShape(24.dp)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF5E5FD6)
                )
            ) {
                Text("Stop Recording")
            }
        }
    }
}
