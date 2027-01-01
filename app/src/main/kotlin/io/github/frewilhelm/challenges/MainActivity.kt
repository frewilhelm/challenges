package io.github.frewilhelm.challenges

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.frewilhelm.challenges.ui.ChallengesTheme
import io.github.frewilhelm.challenges.ui.StartScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChallengesTheme {
                StartScreen()
            }
        }
    }
}
