package io.github.frewilhelm.challenges.storage

import io.github.frewilhelm.challenges.core.Challenge
import io.github.frewilhelm.challenges.core.ChallengeInput
import io.github.frewilhelm.challenges.core.Entry
import io.github.frewilhelm.challenges.core.EntryInput
import io.github.frewilhelm.challenges.core.MilestoneInput
import io.github.frewilhelm.challenges.core.toChallenge
import io.github.frewilhelm.challenges.core.toEntry
import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// The content of the data file and of an export, see docs/architecture.md.

private const val FORMAT_VERSION = 1

sealed interface ReadResult {
    data class Success(val challenges: List<Challenge>) : ReadResult

    /** Not a data file, damaged or manipulated */
    data object Broken : ReadResult

    /** Written by a newer version of the app */
    data object TooNew : ReadResult
}

fun encode(challenges: List<Challenge>): ByteArray = JSONObject()
    .put("formatVersion", FORMAT_VERSION)
    .put("challenges", array(challenges, ::toJson))
    .toString()
    .encodeToByteArray()

/** Does not trust the file. A single error rejects all of it. */
fun decode(file: ByteArray): ReadResult = try {
    val json = JSONObject(file.decodeToString(throwOnInvalidSequence = true))
    val version = json.number("formatVersion")
    when {
        version > FORMAT_VERSION -> ReadResult.TooNew
        version < 1 -> ReadResult.Broken
        else -> {
            val challenges = json.objects("challenges").map(::toChallenge)
            requireUnique(challenges.map { it.id })
            ReadResult.Success(challenges)
        }
    }
} catch (_: CharacterCodingException) {
    ReadResult.Broken
} catch (_: JSONException) {
    ReadResult.Broken
} catch (_: DateTimeException) {
    ReadResult.Broken
} catch (_: IllegalArgumentException) {
    ReadResult.Broken
} catch (_: StackOverflowError) {
    // Android's JSON reader has no limit for brackets inside brackets
    ReadResult.Broken
}

private fun toJson(challenge: Challenge) = JSONObject()
    .put("id", challenge.id)
    .put("name", challenge.name)
    .put("target", challenge.target)
    .put("unit", challenge.unit)
    .put("start", challenge.start.toString())
    .put("end", challenge.end.toString())
    .put("archived", challenge.archived)
    .put("milestones", array(challenge.milestones) {
        JSONObject().put("target", it.target).put("date", it.date.toString())
    })
    .put("entries", array(challenge.entries) {
        JSONObject()
            .put("id", it.id)
            .put("date", it.date.toString())
            .put("amount", it.amount)
            .put("note", it.note)
    })

private fun toChallenge(json: JSONObject): Challenge {
    val entries = json.objects("entries").map(::toEntry)
    requireUnique(entries.map { it.id })
    return ChallengeInput(
        name = json.text("name"),
        target = json.number("target"),
        unit = json.text("unit"),
        start = json.date("start"),
        end = json.date("end"),
        milestones = json.objects("milestones").map { MilestoneInput(it.number("target"), it.date("date")) },
    ).toChallenge(id = json.id(), archived = json.value<Boolean>("archived"), entries = entries)
}

private fun toEntry(json: JSONObject): Entry =
    EntryInput(json.number("amount"), json.date("date"), json.text("note")).toEntry(json.id())

private fun <T> array(items: List<T>, toJson: (T) -> JSONObject) =
    JSONArray().apply { items.forEach { put(toJson(it)) } }

// JSONObject has functions such as getLong, but they convert: "1" and 1.9 become 1.

private inline fun <reified T> JSONObject.value(key: String): T =
    get(key) as? T ?: throw IllegalArgumentException("$key has the wrong type")

private fun JSONObject.text(key: String): String = value(key)

private fun JSONObject.number(key: String): Long = when (val number = value<Number>(key)) {
    is Int, is Long -> number.toLong()
    else -> throw IllegalArgumentException("$key is not a whole number")
}

private fun JSONObject.date(key: String): LocalDate = LocalDate.parse(text(key))

private fun JSONObject.id(): Long = number("id").also { require(it > 0) { "id is not above 0" } }

private fun JSONObject.objects(key: String): List<JSONObject> = value<JSONArray>(key).let { array ->
    List(array.length()) { array.get(it) as? JSONObject ?: throw IllegalArgumentException("$key has a wrong item") }
}

private fun requireUnique(ids: List<Long>) = require(ids.toSet().size == ids.size) { "An id is used twice" }
