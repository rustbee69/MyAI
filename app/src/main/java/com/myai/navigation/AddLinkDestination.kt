package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.knowledge.screens.AddLinkScreen
import com.myai.ui.knowledge.screens.AddLinkViewModel
import org.koin.androidx.compose.koinViewModel

class AddLinkDestination : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val linkViewModel: AddLinkViewModel = koinViewModel()
        
        AddLinkScreen(
            viewModel = linkViewModel,
            onBack = { navigator.pop() },
            onSaveSuccess = { document ->
                navigator.pop()
            }
        )
    }
}
