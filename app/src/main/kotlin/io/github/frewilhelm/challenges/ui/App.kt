package io.github.frewilhelm.challenges.ui

import androidx.compose.foundation.lazy.rememberLazyListState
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
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.ONE
import io.github.frewilhelm.challenges.core.entryDates
import io.github.frewilhelm.challenges.core.isMeasured
import io.github.frewilhelm.challenges.core.isSingle
import io.github.frewilhelm.challenges.storage.Store
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class Screen { START, CHALLENGE, FORM, ARCHIVE }

/** Shows one screen at a time and passes what is done there to the store. */
@Composable
fun App(store: Store, today: LocalDate, updateToday: () -> LocalDate) {
    val texts = rememberTexts()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val messages = remember(texts) { Messages(snackbar, scope, store, texts) }
    val startList = rememberLazyListState()
    val export = rememberExport(store, today, messages)
    val import = rememberImport(store, messages)

    var wanted by rememberSaveable { mutableStateOf(Screen.START) }
    /** The challenge on the screen, null for a new one */
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    /** The challenge and, if it is not a new one, the entry in the window for entries */
    var entryFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var entryId by rememberSaveable { mutableStateOf<Long?>(null) }

    val open = openId?.let(store::find)
    // The open challenge can disappear, when its creation is undone
    val screen = if (wanted == Screen.CHALLENGE && open == null) Screen.START else wanted

    fun openChallenge(id: Long) {
        openId = id
        wanted = Screen.CHALLENGE
    }

    // The form and the window for entries close the message. Its "Undo" could
    // otherwise remove what is being edited.

    fun openForm(id: Long?) {
        messages.close()
        openId = id
        wanted = Screen.FORM
    }

    fun openEntry(challenge: Challenge, entry: Entry?) {
        messages.close()
        val _ = updateToday()
        entryFor = challenge.id
        entryId = entry?.id
    }

    fun logOne(challenge: Challenge) {
        val day = updateToday()
        // The challenge may have ended at midnight, while its button was still on the screen
        if (day !in challenge.entryDates(day)) return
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

    fun setArchived(challenge: Challenge, archived: Boolean) {
        val saved = store.setArchived(challenge.id, archived)
        messages.changed(
            saved,
            texts.get(if (archived) R.string.challenge_archived else R.string.challenge_restored, challenge.name),
        )
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        when (screen) {
            Screen.START -> StartScreen(
                challenges = store.challenges.filter { !it.archived },
                problem = store.problem,
                archivedCount = store.challenges.count { it.archived },
                today = today,
                padding = padding,
                listState = startList,
                onNew = { openForm(null) },
                onOpenArchive = { wanted = Screen.ARCHIVE },
                onExport = export,
                onImport = import,
                onOpen = { openChallenge(it.id) },
                onLog = { if (it.isMeasured && !it.isSingle) openEntry(it, null) else logOne(it) },
                onArchive = { setArchived(it, true) },
            )
            Screen.ARCHIVE -> ArchiveScreen(
                challenges = store.challenges.filter { it.archived },
                today = today,
                padding = padding,
                onBack = { wanted = Screen.START },
                onOpen = { openChallenge(it.id) },
                onRestore = { setArchived(it, false) },
            )
            Screen.CHALLENGE -> ChallengeScreen(
                challenge = open!!,
                today = today,
                padding = padding,
                actions = ChallengeActions(
                    back = { wanted = if (open.archived) Screen.ARCHIVE else Screen.START },
                    edit = { openForm(open.id) },
                    logOne = { logOne(open) },
                    addEntry = { openEntry(open, null) },
                    editEntry = { openEntry(open, it) },
                    setArchived = { archived ->
                        setArchived(open, archived)
                        if (archived) wanted = Screen.START
                    },
                    delete = {
                        messages.changed(store.delete(open.id), texts.get(R.string.challenge_deleted))
                        wanted = if (open.archived) Screen.ARCHIVE else Screen.START
                    },
                ),
            )
            Screen.FORM -> ChallengeForm(
                challenge = open,
                today = today,
                padding = padding,
                onClose = { wanted = if (open == null) Screen.START else Screen.CHALLENGE },
                onSave = { input ->
                    val saved = if (open == null) store.add(input) else store.edit(open.id, input)
                    messages.changed(
                        saved,
                        texts.get(if (open == null) R.string.challenge_created else R.string.challenge_changed),
                    )
                    // If it could not be saved, the form stays open with everything typed
                    if (saved) openChallenge(open?.id ?: store.challenges.last().id)
                },
            )
        }
    }

    entryFor?.let(store::find)?.let { challenge ->
        val close = { entryFor = null }
        val entry = entryId?.let { id -> challenge.entries.find { it.id == id } }
        EntrySheet(
            challenge = challenge,
            entry = entry,
            today = today,
            onClose = close,
            onSave = { input ->
                if (entry == null) {
                    val saved = store.addEntry(challenge.id, input)
                    messages.changed(
                        saved,
                        texts.get(R.string.logged_amount, texts.progress(store.find(challenge.id)!!)),
                    )
                } else {
                    messages.changed(
                        store.editEntry(challenge.id, entry.id, input),
                        texts.get(R.string.entry_changed),
                    )
                }
                close()
            },
            onDelete = {
                entry?.let { messages.changed(store.deleteEntry(challenge.id, it.id), texts.get(R.string.entry_deleted)) }
                close()
            },
        )
    }
}

/** The messages at the bottom of the screen. A new one replaces the old one. */
class Messages(
    private val snackbar: SnackbarHostState,
    private val scope: CoroutineScope,
    private val store: Store,
    private val texts: Texts,
) {
    private var job: Job? = null

    fun close() {
        job?.cancel()
    }

    fun show(text: Int) {
        close()
        job = scope.launch { snackbar.showSnackbar(texts.get(text), duration = SnackbarDuration.Long) }
    }

    fun changed(saved: Boolean, text: Int) = changed(saved, texts.get(text))

    /** Says what has changed and offers to undo it, or that it could not be saved. */
    fun changed(saved: Boolean, text: String) {
        close()
        job = scope.launch {
            val undone = if (saved) {
                val result = snackbar.showSnackbar(
                    message = text,
                    actionLabel = if (store.canUndo) texts.get(R.string.undo) else null,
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
