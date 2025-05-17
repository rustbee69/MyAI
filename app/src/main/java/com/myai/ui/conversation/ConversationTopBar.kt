package com.myaiapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.myai.R

@Composable
fun ConversationTopBar(
    onMenuClick: () -> Unit,
    onCallClick: () -> Unit = {},
    onNewConversationClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // menu
        IconButton(
            modifier = Modifier.align(Alignment.CenterStart),
            onClick = onMenuClick
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_menu),
                contentDescription = "Menu",
                tint = Color.Unspecified
            )
        }
        
        // call and new conversation
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onCallClick) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = "call",
                    tint = Color.Unspecified
                
                )
            }
            
            IconButton(onClick = onNewConversationClick) {
                Icon(
                    painterResource(R.drawable.ic_conversation_new),
                    contentDescription = "New Conversation",
                    tint = Color.Unspecified
                )
            }
        }
    }
}
