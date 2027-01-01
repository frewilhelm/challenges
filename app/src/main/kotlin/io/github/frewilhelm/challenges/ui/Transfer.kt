package io.github.frewilhelm.challenges.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.frewilhelm.challenges.R
import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.storage.ReadResult
import io.github.frewilhelm.challenges.storage.Store
import io.github.frewilhelm.challenges.storage.export
import io.github.frewilhelm.challenges.storage.readImport
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val JSON = "application/json"

/** Returns what starts an export: the user picks where to save the file. */
@Composable
fun rememberExport(store: Store, today: LocalDate, messages: Messages): () -> Unit {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(CreateDocument(JSON)) { target ->
        if (target != null) {
            scope.launch {
                val done = export(store.challenges, files, target)
                messages.show(if (done) R.string.exported else R.string.export_failed)
            }
        }
    }
    return { picker.launch("challenges-$today.json") }
}

/** Returns what starts an import: the user picks the file and confirms that it replaces everything. */
@Composable
fun rememberImport(store: Store, messages: Messages): () -> Unit {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var toConfirm by remember { mutableStateOf<List<Challenge>?>(null) }
    val picker = rememberLauncherForActivityResult(OpenDocument()) { source ->
        if (source != null) {
            scope.launch {
                when (val result = readImport(files, source)) {
                    is ReadResult.Success -> {
                        messages.close()
                        toConfirm = result.challenges
                    }
                    ReadResult.Broken -> messages.show(R.string.import_broken)
                    ReadResult.TooNew -> messages.show(R.string.import_too_new)
                }
            }
        }
    }
    toConfirm?.let { imported ->
        ImportQuestion(
            text = if (store.problem == null) {
                stringResource(R.string.import_text, store.challenges.size, imported.size)
            } else {
                stringResource(R.string.import_text_broken, imported.size)
            },
            onClose = { toConfirm = null },
            onReplace = {
                toConfirm = null
                messages.changed(store.replaceAll(imported), R.string.imported)
            },
        )
    }
    // Any kind of file, because some apps do not recognize JSON and it could not be picked then
    return { picker.launch(arrayOf("*/*")) }
}

@Composable
fun ImportQuestion(text: String, onClose: () -> Unit, onReplace: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.import_question)) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onReplace) { Text(stringResource(R.string.import_replace)) } },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) } },
    )
}
