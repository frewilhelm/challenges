package io.github.frewilhelm.challenges.storage

import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.MAX_AMOUNT
import io.github.frewilhelm.challenges.core.Milestone
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
    /** The example from docs/architecture.md */
    private val example = """
        {
          "formatVersion": 1,
          "challenges": [
            {
              "id": 1, "name": "Work out", "target": 5200, "unit": "workouts",
              "start": "2027-01-01", "end": "2027-12-31", "archived": false,
              "milestones": [{ "target": 3000, "date": "2027-06-30" }],
              "entries": [{ "id": 1, "date": "2027-01-04", "amount": 100, "note": "" }]
            }
          ]
        }
    """.trimIndent()

    private val workOut = Challenge(
        id = 1,
        name = "Work out",
        target = 5200,
        unit = "workouts",
        start = LocalDate.parse("2027-01-01"),
        end = LocalDate.parse("2027-12-31"),
        milestones = listOf(Milestone(3000, LocalDate.parse("2027-06-30"))),
        entries = listOf(Entry(1, LocalDate.parse("2027-01-04"), 100)),
    )

    private fun decode(text: String) = decode(text.encodeToByteArray())

    /** The example with one change. Fails if [old] is not in it exactly once. */
    private fun exampleWith(old: String, new: String): String {
        assertEquals("'$old'", 2, example.split(old).size)
        return example.replace(old, new)
    }

    @Test
    fun `the documented example can be read`() {
        assertEquals(ReadResult.Success(listOf(workOut)), decode(example))
    }

    @Test
    fun `everything that is saved can be read back`() {
        val challenges = listOf(
            workOut,
            workOut.copy(
                id = Long.MAX_VALUE,
                name = "\"Ünï\" </script> \\ 😀\n",
                target = MAX_AMOUNT,
                unit = "",
                archived = true,
                milestones = emptyList(),
                // Dated outside the challenge, because its start was moved later
                entries = listOf(Entry(5, LocalDate.parse("2026-05-01"), 1, "Ein Buch: „Dune“")),
            ).let { it.copy(name = it.name.trim()) },
        )
        assertEquals(ReadResult.Success(challenges), decode(encode(challenges)))
        assertEquals(ReadResult.Success(emptyList()), decode(encode(emptyList())))
    }

    @Test
    fun `a newer format version is refused`() {
        assertEquals(ReadResult.TooNew, decode(exampleWith("\"formatVersion\": 1", "\"formatVersion\": 2")))
        assertEquals(ReadResult.TooNew, decode("""{"formatVersion": 2, "somethingNew": true}"""))
    }

    @Test
    fun `files that are something else are refused`() {
        val files = listOf(
            "", " ", "null", "[]", "{}", "42", "Hello", "<html></html>", example.dropLast(1), example.take(200),
            """{"formatVersion": 1}""",
            """{"formatVersion": 1, "challenges": null}""",
            """{"formatVersion": 1, "challenges": {}}""",
            """{"formatVersion": 1, "challenges": [null]}""",
            """{"formatVersion": 1, "challenges": [1]}""",
        )
        for (file in files) assertEquals("'$file'", ReadResult.Broken, decode(file))
        assertEquals(ReadResult.Broken, decode(byteArrayOf(-1, -2, 0, 1)))
        val invalidLetter = example.encodeToByteArray().also { it[example.indexOf("Work out")] = -1 }
        assertEquals(ReadResult.Broken, decode(invalidLetter))
    }

    @Test
    fun `brackets inside brackets do not crash the app`() {
        for (bracket in listOf("[", "{\"a\":")) {
            val file = """{"formatVersion": 1, "challenges": """ + bracket.repeat(1_000_000)
            assertEquals(ReadResult.Broken, decode(file))
        }
    }

    @Test
    fun `a single wrong value rejects the whole file`() {
        val changes = listOf(
            "\"formatVersion\": 1" to "\"formatVersion\": 0",
            "\"formatVersion\": 1" to "\"formatVersion\": \"1\"",
            "\"name\": \"Work out\"" to "\"name\": \" \"",
            "\"name\": \"Work out\"" to "\"name\": null",
            "\"name\": \"Work out\"" to "\"name\": 5",
            "\"name\": \"Work out\"" to "\"name\": \"${"x".repeat(101)}\"",
            "\"name\": \"Work out\", " to "",
            "\"unit\": \"workouts\"" to "\"unit\": \"${"x".repeat(31)}\"",
            "\"target\": 5200" to "\"target\": 0",
            "\"target\": 5200" to "\"target\": -5200",
            "\"target\": 5200" to "\"target\": 52.5",
            "\"target\": 5200" to "\"target\": \"5200\"",
            "\"target\": 5200" to "\"target\": ${MAX_AMOUNT + 1}",
            "\"target\": 5200" to "\"target\": 99999999999999999999999",
            "\"target\": 5200" to "\"target\": 1e99",
            "2027-12-31" to "2026-12-31",
            "2027-12-31" to "2027-02-30",
            "2027-12-31" to "31.12.2027",
            "2027-12-31" to "+999999999-12-31",
            "\"archived\": false" to "\"archived\": \"false\"",
            "\"archived\": false" to "\"archived\": 0",
            "\"target\": 3000" to "\"target\": 5200",
            "2027-06-30" to "2028-06-30",
            "\"amount\": 100" to "\"amount\": 0",
            "\"amount\": 100" to "\"amount\": -100",
            "2027-01-04" to "0000-01-04",
            "\"note\": \"\"" to "\"note\": \"${"x".repeat(201)}\"",
            "{ \"id\": 1, \"date\"" to "{ \"id\": 0, \"date\"",
            "{ \"id\": 1, \"date\"" to "{ \"id\": 1, \"date\": \"2027-01-05\", \"amount\": 1, \"note\": \"\" }, { \"id\": 1, \"date\"",
        )
        for ((old, new) in changes) assertEquals("$old -> $new", ReadResult.Broken, decode(exampleWith(old, new)))
    }

    @Test
    fun `an id must not be used by two challenges`() {
        val twice = encode(listOf(workOut, workOut.copy(name = "Read")))
        assertEquals(ReadResult.Broken, decode(twice))
    }

    @Test
    fun `milestones are sorted by date`() {
        val later = exampleWith("[{ \"target\": 3000", "[{ \"target\": 4000, \"date\": \"2027-09-30\" }, { \"target\": 3000")
        val result = decode(later) as ReadResult.Success
        assertEquals(listOf(3000L, 4000L), result.challenges.single().milestones.map { it.target })
    }

    @Test
    fun `ten years of entries are saved and read in no time`() {
        val many = (1..50L).map { id ->
            workOut.copy(id = id, entries = (1..1000L).map { Entry(it, workOut.start, 100, "A note of normal length") })
        }
        val start = System.nanoTime()
        assertEquals(ReadResult.Success(many), decode(encode(many)))
        assertTrue("took too long", System.nanoTime() - start < 5_000_000_000)
    }
}
