package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

/** The colors of the phone's wallpaper, light or dark as the phone is set. */
@Composable
fun ChallengesTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        },
        content = content,
    )
}

/** Means "behind" and is used for nothing else. */
val ColorScheme.behind: Color
    get() = tertiary

/** The same on the bar, where it must also differ from the progress next to it. */
val ColorScheme.behindOnBar: Color
    get() = lerp(tertiary, surfaceContainer, 0.35f)
