package com.myai.navigation

import androidx.compose.runtime.Composable
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import com.myai.MainScreen

class MainScreenDestination : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        
        MainScreen(onHomeClick = {})
    }
}
