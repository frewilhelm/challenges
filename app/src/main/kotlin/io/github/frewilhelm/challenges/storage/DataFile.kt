package io.github.frewilhelm.challenges.storage

import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** Where the store keeps its data. Tests use a replacement without Android. */
interface DataFile {
    /** Returns null if nothing has been saved yet. */
    @Throws(IOException::class)
    fun read(): ByteArray?

    @Throws(IOException::class)
    fun write(content: ByteArray)
}

/** Replaces the old file only when the new one is complete. */
class PrivateFile(file: File) : DataFile {
    private val file = AtomicFile(file)

    override fun read(): ByteArray? = try {
        file.readFully()
    } catch (_: FileNotFoundException) {
        null
    }

    override fun write(content: ByteArray) {
        val stream = file.startWrite()
        try {
            stream.write(content)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
        file.finishWrite(stream)
    }
}
