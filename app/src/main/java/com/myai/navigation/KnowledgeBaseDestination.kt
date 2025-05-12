package com.myai.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.myai.ui.knowledge.KnowledgeBaseScreen
import com.myai.ui.knowledge.KnowledgeBaseViewModel
import org.koin.androidx.compose.koinViewModel

class KnowledgeBaseDestination : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        val viewModel: KnowledgeBaseViewModel = koinViewModel()
        
        // Handle error display as Toast
        val showErrorAsToast: (String) -> Unit = { errorMessage ->
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
        }
        
        KnowledgeBaseScreen(
            viewModel = viewModel,
            onBackClick = { navigator.pop() },
            onNavigateToAddText = { navigator.push(AddTextDestination()) },
            onNavigateToAddLink = { navigator.push(AddLinkDestination()) },
            onNavigateToAddFile = { navigator.push(AddFileDestination()) },
            onNavigateToAddImage = { navigator.push(AddImageDestination()) },
            onError = showErrorAsToast
        )
    }
}
