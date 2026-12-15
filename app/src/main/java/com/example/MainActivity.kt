package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.navigation.AbirMoviesApp
import com.example.ui.theme.AbirMoviesTheme
import com.example.ui.theme.rememberIsTvDevice

class MainActivity : ComponentActivity() {
    private val appContainer: AppContainer by lazy {
        (application as AbirMoviesApplication).appContainer
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isTv = rememberIsTvDevice()
            AbirMoviesTheme(isTv = isTv) {
                AbirMoviesApp(
                    appContainer = appContainer,
                    isTv = isTv
                )
            }
        }
    }
}
