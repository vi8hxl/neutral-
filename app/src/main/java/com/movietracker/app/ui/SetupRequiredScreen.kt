package com.movietracker.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movietracker.app.R
import com.movietracker.app.ui.theme.CinemaAccent
import com.movietracker.app.ui.theme.CinemaBackground
import com.movietracker.app.ui.theme.CinemaCard
import com.movietracker.app.ui.theme.CinemaText
import com.movietracker.app.ui.theme.CinemaTextMuted

/** Shown instead of the app when Firebase config has not been added yet. */
@Composable
fun SetupRequiredScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .background(CinemaBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(96.dp).padding(top = 24.dp),
        )
        Text("Movie Tracker", color = CinemaText, style = MaterialTheme.typography.headlineLarge)
        Text(
            "Finish setup to use the app",
            color = CinemaAccent,
            style = MaterialTheme.typography.titleMedium,
        )
        Surface(
            color = CinemaCard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SetupStep(1, "Firebase", "Create a project with package com.movietracker.app, enable Email/Password auth, Firestore and Storage, then download google-services.json into app/.")
                SetupStep(2, "TMDB key", "Add TMDB_API_KEY=your_v4_read_token to local.properties.")
                SetupStep(3, "Deploy rules", "Run firebase deploy --only firestore:rules,firestore:indexes,storage")
                SetupStep(4, "Rebuild", "./gradlew assembleDebug and install the APK again.")
            }
        }
        Text(
            "Full steps are in README.md in the project folder.",
            color = CinemaTextMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SetupStep(number: Int, title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("$number. $title", color = CinemaText, style = MaterialTheme.typography.labelLarge)
        Text(body, color = CinemaTextMuted, style = MaterialTheme.typography.bodySmall)
    }
}
