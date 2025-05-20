package com.myai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GreetingMessage(
    text: String,
    angle: Float, // Angle in degrees
    modifier: Modifier = Modifier
) {
    // Calculate position based on angle (in degrees)
    val radius = 180.dp  // Adjust this radius to fit your design
    val radians = Math.toRadians(angle.toDouble())
    val x = (radius.value * cos(radians)).dp
    val y = (radius.value * sin(radians)).dp
    
    Box(
        modifier = modifier
            .offset(x = x, y = y)
            .background(
                color = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color(0xFF3D4A8E),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
    }
}
