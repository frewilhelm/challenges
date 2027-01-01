package io.github.frewilhelm.challenges.ui

import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.ONE
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.storage.Store
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class Screen { START, FORM }

/** Shows one screen at a time and passes what is done there to the store. */
@Composable
fun App(store: Store, today: LocalDate, updateToday: () -> LocalDate) {
    val texts = rememberTexts()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val messages = remember(texts) { Messages(snackbar, scope, store, texts) }

    var screen by rememberSaveable { mutableStateOf(Screen.START) }
    /** The challenge on the screen, null for a new one */
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    /** The challenge for which an amount is being entered */
    var entryFor by rememberSaveable { mutableStateOf<Long?>(null) }

    fun openForm(id: Long?) {
        // "Undo" could otherwise remove the challenge that is being edited
        messages.close()
        openId = id
        screen = Screen.FORM
    }

    fun log(challenge: Challenge) {
        val day = updateToday()
        if (challenge.isMeasured && !challenge.isSingle) {
            messages.close()
            entryFor = challenge.id
            return
        }
        val saved = store.addEntry(challenge.id, EntryInput(ONE, day))
        messages.changed(
            saved,
            if (challenge.isSingle) {
                texts.get(R.string.marked_done, challenge.name)
            } else {
                texts.get(R.string.logged_one, texts.progress(store.find(challenge.id)!!))
            },
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        when (screen) {
            Screen.START -> StartScreen(
                challenges = store.challenges.filter { !it.archived },
                problem = store.problem,
                today = today,
                padding = padding,
                onNew = { openForm(null) },
                onOpen = { openForm(it.id) },
                onLog = ::log,
            )
            Screen.FORM -> ChallengeForm(
                challenge = openId?.let(store::find),
                today = today,
                padding = padding,
                onClose = { screen = Screen.START },
                onSave = { input ->
                    val id = openId
                    val saved = if (id == null) store.add(input) else store.edit(id, input)
                    messages.changed(
                        saved,
                        texts.get(if (id == null) R.string.challenge_created else R.string.challenge_changed),
                    )
                    // If it could not be saved, the form stays open with everything typed
                    if (saved) screen = Screen.START
                },
            )
        }
    }

    entryFor?.let(store::find)?.let { challenge ->
        EntrySheet(
            challenge = challenge,
            today = today,
            onClose = { entryFor = null },
            onSave = { input ->
                val saved = store.addEntry(challenge.id, input)
                messages.changed(saved, texts.get(R.string.logged_amount, texts.progress(store.find(challenge.id)!!)))
                entryFor = null
            },
        )
    }
}

/** The messages at the bottom of the screen. A new one replaces the old one. */
private class Messages(
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
    private val store: Store,
    private val texts: Texts,
) {
    private var job: Job? = null

    fun close() {
        job?.cancel()
    }

    /** Says what has changed and offers to undo it, or that it could not be saved. */
    fun changed(saved: Boolean, text: String) {
        close()
        job = scope.launch {
            val undone = if (saved) {
                val result = snackbar.showSnackbar(
                    message = text,
                    actionLabel = texts.get(R.string.undo),
                    duration = SnackbarDuration.Long,
                )
                result != SnackbarResult.ActionPerformed || store.undo()
            } else {
                false
            }
            if (!undone) snackbar.showSnackbar(texts.get(R.string.could_not_save), duration = SnackbarDuration.Long)
        }
    }
}
