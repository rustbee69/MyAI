package com.myaiapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.myai.R

@Composable
fun ConversationTopBar(
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onCallClick: () -> Unit = {},
    onNewConversationClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Back or Menu button
        IconButton(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(24.dp),
            onClick = if (showBackButton) onBackClick else onMenuClick
        ) {
            Icon(
                painter = painterResource(if (showBackButton) R.drawable.ic_back else R.drawable.ic_menu),
                contentDescription = "Menu",
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
        }
        
        // call and new conversation
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCallClick, modifier = Modifier.size(24.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = "call",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            IconButton(onClick = onNewConversationClick, modifier = Modifier.size(24.dp)) {
                Icon(
                    painterResource(R.drawable.ic_conversation_new),
                    contentDescription = "New Conversation",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview
@Composable
fun ConversationTopBarPreview() {
    Column {
        
        
        // Preview with menu button (home screen)
        ConversationTopBar(
            showBackButton = false,
            onMenuClick = {},
            onCallClick = {},
            onNewConversationClick = {}
        )
        
        // Preview with back button (conversation screen)
        ConversationTopBar(
            showBackButton = true,
            onBackClick = {},
            onCallClick = {},
            onNewConversationClick = {}
        )
    }
}