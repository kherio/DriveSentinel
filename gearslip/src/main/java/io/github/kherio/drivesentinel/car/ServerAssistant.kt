package io.github.kherio.drivesentinel.car

import io.github.kherio.drivesentinel.OwnServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The driver's own chat model (Ollama, llama.cpp's server, LocalAI, or anything with OpenAI's chat
 * call), asked only about what [AssistantCommands] doesn't already understand. It either answers
 * in a sentence or two, or rewrites what was said as one of Gearslip's own commands, which then
 * runs like any other. Only this one exchange is sent: no history, nothing about the drive.
 */
object ServerAssistant {

    /** What came back: words to say, or a command to run. */
    sealed interface Answer {
        data class Say(val text: String) : Answer
        data class Run(val command: String) : Answer
    }

    private const val DEFAULT_MODEL = "llama3.2"
    private const val COMMAND_PREFIX = "DO:"

    private val PROMPT = """
        You are the voice assistant in a car's dashboard, heard over the car's speakers while the
        driver is driving. Keep every answer to one or two short spoken sentences, with no lists,
        markdown or emoji.

        If the driver wants something the car can do, reply with only one line, "$COMMAND_PREFIX "
        followed by the command, in one of these forms:
        navigate to <place>
        play <song, artist, album or playlist>
        pause / resume / next / previous
        call <contact name>
        open <app name>
        go home
        what time is it
        what's the weather

        Otherwise, answer the question yourself.
    """.trimIndent()

    private const val SEARCH_PREFIX = "SEARCH:"

    /** Only added when the driver has turned the web search on. */
    private val SEARCH_PROMPT = """

        If you need current information you don't have (news, scores, prices, opening hours, anything
        recent), reply with only one line, "$SEARCH_PREFIX " followed by a short web search query.
    """.trimIndent()

    /** The last few exchanges, so a follow-up makes sense. Kept in memory only, and forgotten after a pause. */
    private val history = ArrayDeque<Pair<String, String>>()
    private var lastAt = 0L
    private const val KEEP_TURNS = 4
    private const val FORGET_AFTER_MS = 5 * 60_000L

    fun forget() = synchronized(history) { history.clear() }

    val enabled: Boolean get() = CarSettings.aiServer.value.on

    suspend fun ask(heard: String): Answer = withContext(Dispatchers.IO) {
        val server = CarSettings.aiServer.value
        val now = System.currentTimeMillis()
        val searching = DriveOptions.assistantSearch.value
        val past = synchronized(history) {
            if (now - lastAt > FORGET_AFTER_MS) history.clear()
            history.toList()
        }
        var text = complete(server, if (searching) PROMPT + SEARCH_PROMPT else PROMPT, past, heard)
        val query = text.replace(Regex("(?s)<think>.*?</think>"), "").trim().lineSequence()
            .map { it.trim() }.firstOrNull { it.startsWith(SEARCH_PREFIX, ignoreCase = true) }
            ?.substring(SEARCH_PREFIX.length)?.trim()
        if (searching && !query.isNullOrBlank()) {
            val found = WebSearch.search(query)
            val extra = if (found.isBlank()) "The web search found nothing; say so briefly and answer only if you can."
            else "Web results for \"$query\":\n$found\nAnswer from these in one or two spoken sentences."
            text = complete(server, PROMPT + "\n\n" + extra, past, heard)
        }
        val answer = parse(text)
        if (answer is Answer.Say) synchronized(history) {
            history.addLast(heard to answer.text)
            while (history.size > KEEP_TURNS) history.removeFirst()
            lastAt = now
        }
        answer
    }

    private fun complete(server: CarSettings.Server, system: String, past: List<Pair<String, String>>, heard: String): String {
        val url = OwnServer.endpoint(server.url, "/v1/chat/completions", listOf("/chat/completions"))
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
        past.forEach { (said, replied) ->
            messages.put(JSONObject().put("role", "user").put("content", said))
            messages.put(JSONObject().put("role", "assistant").put("content", replied))
        }
        messages.put(JSONObject().put("role", "user").put("content", heard))
        val request = JSONObject()
            .put("model", server.model.ifBlank { DEFAULT_MODEL })
            .put("stream", false)
            .put("temperature", 0.2)
            .put("max_tokens", 160)
            .put("messages", messages)
        val reply = OwnServer.post(server, url, "application/json", request.toString().toByteArray())
        return runCatching {
            JSONObject(reply).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }.getOrElse { throw OwnServer.Failed("Your AI server sent back something DriveSentinel can't read.") }
    }

    /** A "DO:" line anywhere in the reply is a command; anything else is said as it is. */
    internal fun parse(text: String): Answer {
        // Reasoning models put their thinking in <think> tags first.
        val clean = text.replace(Regex("(?s)<think>.*?</think>"), "").trim()
        clean.lineSequence().map { it.trim() }.firstOrNull { it.startsWith(COMMAND_PREFIX, ignoreCase = true) }?.let {
            return Answer.Run(it.substring(COMMAND_PREFIX.length).trim().trimEnd('.'))
        }
        return Answer.Say(clean.replace(Regex("[*_#`]"), "").ifBlank { "I don't know how to do that yet." })
    }
}
