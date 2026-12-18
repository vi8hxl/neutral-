package com.movietracker.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.firebase.FirebaseApp
import com.movietracker.app.ui.SetupRequiredScreen
import com.movietracker.app.ui.nav.AppRoot
import com.movietracker.app.ui.theme.MovieTrackerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Firebase initialises itself at process start from google-services.json.
        // Without that file, show clear setup steps instead of crashing.
        val firebaseReady = FirebaseApp.getApps(this).isNotEmpty()
        setContent {
            MovieTrackerTheme {
                if (firebaseReady) AppRoot() else SetupRequiredScreen()
            }
        }
    }
}
