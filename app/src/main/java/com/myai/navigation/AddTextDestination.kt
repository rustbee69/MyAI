package com.myai.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.knowledge.screens.AddTextScreen
import com.myai.ui.knowledge.screens.AddTextViewModel
import org.koin.androidx.compose.koinViewModel

class AddTextDestination : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val textViewModel: AddTextViewModel = koinViewModel()
        
        AddTextScreen(
            viewModel = textViewModel,
            onBack = { navigator.pop() },
            onSaveSuccess = { document ->
                navigator.pop()
            }
        )
    }
}
