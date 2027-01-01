package io.github.frewilhelm.challenges

import android.app.Application
import io.github.frewilhelm.challenges.storage.PrivateFile
import io.github.frewilhelm.challenges.storage.Store
import java.io.File

class ChallengesApp : Application() {
    /** The only store, so that everything in the app sees the same data. */
    val store by lazy { Store(PrivateFile(File(filesDir, "challenges.json"))) }
}
