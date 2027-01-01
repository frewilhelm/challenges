package io.github.frewilhelm.challenges.storage

import android.content.ContentResolver
import android.net.Uri
import io.github.frewilhelm.challenges.core.Challenge
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Export and import. The user picks the file with Android's file picker, which gives
// the app access to this one file. It can be in a cloud, so this may take a while.

/** Far more than years of entries need, and little enough for the memory of the phone */
const val MAX_IMPORT_SIZE = 10_000_000

/** Returns false if the file could not be written. */
suspend fun export(challenges: List<Challenge>, files: ContentResolver, target: Uri): Boolean =
    withContext(Dispatchers.IO) {
        try {
            // "t" empties an existing file first. Otherwise the end of a longer one would remain.
            val stream = files.openOutputStream(target, "wt") ?: throw FileNotFoundException()
            stream.use { it.write(encode(challenges)) }
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

suspend fun readImport(files: ContentResolver, source: Uri): ReadResult = withContext(Dispatchers.IO) {
    try {
        files.openInputStream(source)?.use(::readImport) ?: ReadResult.Broken
    } catch (_: IOException) {
        ReadResult.Broken
    } catch (_: SecurityException) {
        ReadResult.Broken
    }
}

/** Stops reading when the file is too large, whatever size it claims to have. */
fun readImport(stream: InputStream): ReadResult {
    val content = stream.readNBytes(MAX_IMPORT_SIZE + 1)
    return if (content.size > MAX_IMPORT_SIZE) ReadResult.Broken else decode(content)
}
