package io.github.frewilhelm.challenges

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.frewilhelm.challenges.ui.App
import io.github.frewilhelm.challenges.ui.ChallengesTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as ChallengesApp).store
        setContent {
            ChallengesTheme {
                App(store, today, updateToday = { LocalDate.now().also { today = it } })
            }
        }
    }

    /** The app may have been open in the background overnight. */
    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
    }
}
