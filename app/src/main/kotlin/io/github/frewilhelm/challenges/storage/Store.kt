package io.github.frewilhelm.challenges.storage

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.ChallengeInput
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.toChallenge
import io.github.frewilhelm.challenges.core.toEntry
import java.io.IOException

/**
 * Holds all data and saves it after every change. Screens show what is in here and
 * are drawn again when it changes. It is only used on the main thread.
 *
 * All functions that change something return false if it could not be saved. The
 * data is as before then.
 */
class Store(private val file: DataFile) {
    /** In the order they were created, archived ones included. */
    var challenges by mutableStateOf(emptyList<Challenge>())
        private set

    /** Why the file could not be read. Until an import, nothing can be changed then. */
    var problem by mutableStateOf<ReadResult?>(null)
        private set

    private var beforeLastChange by mutableStateOf<List<Challenge>?>(null)

    val canUndo: Boolean
        get() = beforeLastChange != null

    init {
        val content = try {
            file.read()?.let(::decode)
        } catch (_: IOException) {
            ReadResult.Broken
        }
        when (content) {
            null -> Unit
            is ReadResult.Success -> challenges = content.challenges
            ReadResult.Broken, ReadResult.TooNew -> problem = content
        }
    }

    fun find(id: Long): Challenge? = challenges.find { it.id == id }

    fun add(input: ChallengeInput): Boolean =
        change(challenges + input.toChallenge(id = nextId(challenges.map { it.id })))

    fun edit(id: Long, input: ChallengeInput): Boolean =
        change(id) { input.toChallenge(id, it.archived, it.entries) }

    fun setArchived(id: Long, archived: Boolean): Boolean = change(id) { it.copy(archived = archived) }

    fun delete(id: Long): Boolean = change(challenges.filter { it.id != id })

    fun addEntry(challengeId: Long, input: EntryInput): Boolean = change(challengeId) { challenge ->
        challenge.copy(entries = challenge.entries + input.toEntry(nextId(challenge.entries.map { it.id })))
    }

    fun editEntry(challengeId: Long, entryId: Long, input: EntryInput): Boolean = change(challengeId) { challenge ->
        challenge.copy(entries = challenge.entries.map { if (it.id == entryId) input.toEntry(entryId) else it })
    }

    fun deleteEntry(challengeId: Long, entryId: Long): Boolean = change(challengeId) { challenge ->
        challenge.copy(entries = challenge.entries.filter { it.id != entryId })
    }

    /** For an import. It is the only change that also works after a [problem]. */
    fun replaceAll(imported: List<Challenge>): Boolean {
        val before = challenges.takeIf { problem == null }
        if (!save(imported)) return false
        problem = null
        beforeLastChange = before
        return true
    }

    /** Goes back to the data before the last change. This works only once. */
    fun undo(): Boolean {
        val before = beforeLastChange ?: return false
        if (!save(before)) return false
        beforeLastChange = null
        return true
    }

    private fun change(id: Long, change: (Challenge) -> Challenge): Boolean =
        change(challenges.map { if (it.id == id) change(it) else it })

    private fun change(changed: List<Challenge>): Boolean {
        check(problem == null) { "The file could not be read and must not be overwritten" }
        val before = challenges
        if (!save(changed)) return false
        beforeLastChange = before
        return true
    }

    private fun save(changed: List<Challenge>): Boolean {
        try {
            file.write(encode(changed))
        } catch (_: IOException) {
            return false
        }
        challenges = changed
        return true
    }

    private fun nextId(used: List<Long>) = (used.maxOrNull() ?: 0) + 1
}
