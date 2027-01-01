package io.github.frewilhelm.challenges.storage

import io.github.frewilhelm.challenges.core.ChallengeInput
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.ONE
import java.io.IOException
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {
    private class FakeFile(var content: ByteArray? = null) : DataFile {
        var broken = false

        override fun read() = if (broken) throw IOException() else content

        override fun write(content: ByteArray) {
            if (broken) throw IOException()
            this.content = content
        }
    }

    private val day = LocalDate.parse("2027-01-04")
    private val workOut = ChallengeInput("Work out", 52 * ONE, "workouts", day, LocalDate.parse("2027-12-31"))
    private val read = workOut.copy(name = "Read", target = 5 * ONE, unit = "books")

    private val file = FakeFile()
    private val store = Store(file)

    /** What the app would show after a restart */
    private fun saved() = Store(file).challenges

    @Test
    fun `the first start has no challenges and no problem`() {
        assertTrue(store.challenges.isEmpty())
        assertNull(store.problem)
        assertFalse(store.canUndo)
        assertNull("nothing is saved without a change", file.content)
    }

    @Test
    fun `challenges are added, edited, archived and deleted`() {
        assertTrue(store.add(workOut))
        assertTrue(store.add(read))
        assertEquals(listOf(1L to "Work out", 2L to "Read"), store.challenges.map { it.id to it.name })

        store.addEntry(1, EntryInput(ONE, day))
        store.setArchived(1, true)
        store.edit(1, workOut.copy(name = "Run"))
        val edited = store.find(1)!!
        assertEquals("Run", edited.name)
        assertTrue("editing keeps the rest", edited.archived && edited.entries.size == 1)
        assertEquals(store.challenges, saved())

        store.setArchived(1, false)
        assertFalse(store.find(1)!!.archived)

        store.delete(1)
        assertEquals(listOf("Read"), store.challenges.map { it.name })
        assertEquals(store.challenges, saved())
    }

    @Test
    fun `entries are added, edited and deleted only in their challenge`() {
        store.add(workOut)
        store.add(read)
        store.addEntry(1, EntryInput(ONE, day))
        store.addEntry(1, EntryInput(2 * ONE, day, " Legs "))
        store.addEntry(2, EntryInput(ONE, day, "Dune"))
        assertEquals(listOf(Entry(1, day, ONE), Entry(2, day, 2 * ONE, "Legs")), store.find(1)!!.entries)

        store.editEntry(1, 1, EntryInput(3 * ONE, day.plusDays(1)))
        store.deleteEntry(1, 2)
        assertEquals(listOf(Entry(1, day.plusDays(1), 3 * ONE)), store.find(1)!!.entries)
        assertEquals(listOf(Entry(1, day, ONE, "Dune")), store.find(2)!!.entries)
        assertEquals(store.challenges, saved())
    }

    @Test
    fun `every change can be undone once`() {
        store.add(workOut)
        store.addEntry(1, EntryInput(ONE, day))
        val changes = listOf<() -> Boolean>(
            { store.add(read) },
            { store.edit(1, read) },
            { store.setArchived(1, true) },
            { store.delete(1) },
            { store.addEntry(1, EntryInput(ONE, day)) },
            { store.editEntry(1, 1, EntryInput(5 * ONE, day)) },
            { store.deleteEntry(1, 1) },
            { store.replaceAll(emptyList()) },
        )
        val before = store.challenges
        for ((index, change) in changes.withIndex()) {
            assertTrue(change())
            assertTrue("change $index", store.challenges != before && store.canUndo)
            assertTrue(store.undo())
            assertEquals("change $index", before, store.challenges)
            assertEquals("change $index", before, saved())
            assertFalse(store.canUndo)
            assertFalse(store.undo())
        }
    }

    @Test
    fun `a file that cannot be read is not overwritten`() {
        val contents = mapOf("damaged" to ReadResult.Broken, """{"formatVersion": 2}""" to ReadResult.TooNew)
        for ((content, problem) in contents) {
            val file = FakeFile(content.encodeToByteArray())
            val store = Store(file)
            assertEquals(problem, store.problem)
            assertThrows(IllegalStateException::class.java) { store.add(workOut) }
            assertFalse(store.undo())
            assertEquals(content, file.content!!.decodeToString())

            assertTrue("an import works", store.replaceAll(emptyList()))
            assertNull(store.problem)
            assertFalse("there is nothing to go back to", store.canUndo)
            assertTrue(store.add(workOut))
        }
        assertEquals(ReadResult.Broken, Store(FakeFile().apply { broken = true }).problem)
    }

    @Test
    fun `nothing changes if it cannot be saved`() {
        store.add(workOut)
        store.addEntry(1, EntryInput(ONE, day))
        val before = store.challenges
        file.broken = true
        assertFalse(store.delete(1))
        assertFalse(store.replaceAll(emptyList()))
        assertFalse(store.undo())
        assertEquals(before, store.challenges)

        file.broken = false
        assertEquals(before, saved())
        assertTrue("undo still works", store.undo())
        assertTrue(store.find(1)!!.entries.isEmpty())
    }
}
