package io.github.kherio.drivesentinel.car

import android.content.Context
import io.github.kherio.drivesentinel.AppSettings
import kotlin.math.pow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** How much one app has been used: a count that fades with time, and when it last grew. */
internal data class Use(val score: Double, val at: Long)

/** The arithmetic behind the nav bar's most used apps, kept free of Android so it can be tested. */
internal object UsageRanking {

    /** A use counts half as much after this long, so an app dropped months ago slides down. */
    const val HALF_LIFE_MS = 14L * 24 * 60 * 60 * 1000

    fun scoreAt(use: Use, now: Long): Double =
        use.score * 0.5.pow((now - use.at).coerceAtLeast(0).toDouble() / HALF_LIFE_MS)

    fun record(uses: Map<String, Use>, id: String, now: Long): Map<String, Use> =
        uses + (id to Use((uses[id]?.let { scoreAt(it, now) } ?: 0.0) + 1.0, now))

    /** Ids from most to least used as of [now]; ties in id order, so the answer is always the same. */
    fun ranked(uses: Map<String, Use>, now: Long): List<String> =
        uses.entries.sortedWith(compareByDescending<Map.Entry<String, Use>> { scoreAt(it.value, now) }.thenBy { it.key })
            .map { it.key }

    /**
     * The apps for the bar's [count] places: the driver's pins first, then the most used, then the
     * [fallback] for a bar that has no history yet. Ids [usable] turns down are skipped.
     */
    fun slots(
        pinned: Collection<String>,
        ranked: List<String>,
        fallback: List<String>,
        count: Int,
        usable: (String) -> Boolean,
    ): List<String> = (pinned + ranked + fallback).distinct().filter(usable).take(count)

    fun encode(uses: Map<String, Use>): String =
        uses.entries.joinToString("\n") { "${it.key}\t${it.value.score}\t${it.value.at}" }

    fun decode(text: String): Map<String, Use> = text.split("\n").mapNotNull { line ->
        val parts = line.split("\t")
        val score = parts.getOrNull(1)?.toDoubleOrNull()
        val at = parts.getOrNull(2)?.toLongOrNull()
        if (parts.size == 3 && parts[0].isNotEmpty() && score != null && at != null) parts[0] to Use(score, at) else null
    }.toMap()
}

/**
 * Counts the apps opened from the car screen, on the phone only. The bar reads the order as it
 * stood when the car connected, so a button never moves under the driver's finger mid-drive.
 */
internal object AppUsage {

    private const val KEY = "car_app_usage"

    private var app: Context? = null

    private val rankedFlow = MutableStateFlow<List<String>>(emptyList())

    /** Most used first, as of the start of this car session. */
    val ranked: StateFlow<List<String>> = rankedFlow

    /** The media app used last before this session, for a bar with no history yet. */
    @Volatile var startMedia: String? = null
        private set

    fun startSession(context: Context) {
        val appContext = context.applicationContext
        app = appContext
        rankedFlow.value = UsageRanking.ranked(load(appContext), System.currentTimeMillis())
        startMedia = CarSettings.lastMedia.value
    }

    @Synchronized
    fun record(id: String) {
        val context = app ?: return
        AppSettings.putString(context, KEY, UsageRanking.encode(UsageRanking.record(load(context), id, System.currentTimeMillis())))
    }

    private fun load(context: Context) = UsageRanking.decode(AppSettings.getString(context, KEY, ""))
}
