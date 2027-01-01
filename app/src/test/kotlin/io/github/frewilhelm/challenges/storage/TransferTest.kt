package io.github.frewilhelm.challenges.storage

import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferTest {
    /** A file that never ends */
    private class Endless : InputStream() {
        var count = 0L

        override fun read(): Int = ' '.code.also { count++ }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            buffer.fill(' '.code.toByte(), offset, offset + length)
            count += length
            return length
        }
    }

    @Test
    fun `an export can be imported`() {
        assertEquals(ReadResult.Success(emptyList()), readImport(encode(emptyList()).inputStream()))
    }

    @Test
    fun `a file that is too large is refused without reading all of it`() {
        val endless = Endless()
        assertEquals(ReadResult.Broken, readImport(endless))
        assertTrue("read ${endless.count}", endless.count <= MAX_IMPORT_SIZE + 1)
    }

    @Test
    fun `the limit is exact`() {
        val valid = encode(emptyList())
        val largest = valid + ByteArray(MAX_IMPORT_SIZE - valid.size) { ' '.code.toByte() }
        assertEquals(ReadResult.Success(emptyList()), readImport(largest.inputStream()))
        assertEquals(ReadResult.Broken, readImport((largest + ' '.code.toByte()).inputStream()))
    }
}
