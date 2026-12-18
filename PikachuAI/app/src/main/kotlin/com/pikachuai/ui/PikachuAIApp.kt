package com.pikachuai.app.ui

import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pikachuai.app.ui.theme.PikachuTheme

@Composable
fun PikachuAIApp() {
    PikachuTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "PikachuAI") },
                    colors = androidx.compose.material3.TopAppBarDefaults.mediumTopAppBarColors(
                        containerColor = com.pikachuai.app.ui.theme.PikachuYellowDark
                    )
                )
            }
        ) { paddingValues ->
            ChatScreen(modifier = Modifier.padding(paddingValues))
        }
    }
}