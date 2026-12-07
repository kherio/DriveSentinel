package io.github.kherio.drivesentinel.car

import io.github.kherio.drivesentinel.GearslipLog
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * A few lines of web results for the assistant, from DuckDuckGo's plain page: no account, no key.
 * Only what the driver asked is sent, and only when they have turned the search on. Whatever it
 * can't read comes back empty, and the assistant answers from what it knows instead.
 */
internal object WebSearch {
    private const val MAX_RESULTS = 4
    private val SNIPPET = Regex("""class="result__snippet"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
    private val TAGS = Regex("<[^>]+>")

    fun search(query: String): String = runCatching {
        val url = URL("https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query.take(200), "UTF-8"))
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) DriveSentinel")
            if (connection.responseCode !in 200..299) return@runCatching ""
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            SNIPPET.findAll(html).map { clean(it.groupValues[1]) }.filter { it.isNotBlank() }
                .take(MAX_RESULTS).joinToString("\n") { "- $it" }
        } finally {
            connection.disconnect()
        }
    }.getOrElse {
        GearslipLog.w("web search failed: ${it.javaClass.simpleName}")
        ""
    }

    private fun clean(raw: String): String = TAGS.replace(raw, "")
        .replace("&amp;", "&").replace("&quot;", "\"").replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">")
        .replace(Regex("\\s+"), " ").trim().take(300)
}
