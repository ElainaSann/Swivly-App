package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.silokusuma.swivly.SwivlyApp
import com.silokusuma.swivly.ui.theme.SwivlyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwivlyTheme {
                SwivlyApp()
            }
        }
    }
}
