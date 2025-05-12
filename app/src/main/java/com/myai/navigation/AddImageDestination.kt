package com.myai.navigation

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.knowledge.screens.AddImageScreen

class AddImageDestination : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        
        AddImageScreen(
            onBack = { navigator.pop() },
            onSave = { item ->
                navigator.pop()
            }
        )
    }
}
