package com.pikachuai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.pikachuai.app.ui.PikachuAIApp
import com.pikachuai.app.ui.theme.PikachuTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(color = com.pikachuai.app.ui.theme.BackgroundColor) {
                PikachuTheme {
                    PikachuAIApp()
                }
            }
        }
    }
}