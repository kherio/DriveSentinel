package io.github.kherio.drivesentinel.car

import android.content.Context
import io.github.kherio.drivesentinel.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The driving mode's own settings: when it starts, and what it does for the driver while the car
 * moves. All kept on the phone, none of it leaves it.
 */
internal object DriveOptions {
    private const val K_THRESHOLD = "drive_threshold_kmh"
    private const val K_QUIET = "drive_quiet_notifications"
    private const val K_READ_ALOUD = "drive_read_aloud"
    private const val K_SPEED_ALERT = "drive_speed_alert_kmh"
    private const val K_CALM = "drive_calm_screen"
    private const val K_PARKING = "drive_parking_reminder"
    private const val K_ASSISTANT_SEARCH = "assistant_web_search"
    private const val K_PARKING_AT = "drive_parking_at"

    const val DEFAULT_THRESHOLD_KMH = 7

    private var app: Context? = null
    private val thresholdFlow = MutableStateFlow(DEFAULT_THRESHOLD_KMH)
    private val quietFlow = MutableStateFlow(true)
    private val readAloudFlow = MutableStateFlow(true)
    private val speedAlertFlow = MutableStateFlow(0)
    private val calmFlow = MutableStateFlow(true)
    private val parkingFlow = MutableStateFlow(true)
    private val searchFlow = MutableStateFlow(false)
    /** Lets the assistant look things up on the web. Off until the driver allows it. */
    val assistantSearch: StateFlow<Boolean> = searchFlow

    /** Speed, in km/h, above which the car counts as moving. */
    val thresholdKmh: StateFlow<Int> = thresholdFlow
    /** Holds ordinary notifications until the car stops. */
    val quietNotifications: StateFlow<Boolean> = quietFlow
    /** Reads new messages aloud while driving. */
    val readAloud: StateFlow<Boolean> = readAloudFlow
    /** The speed that sets off the alert; 0 turns it off. */
    val speedAlertKmh: StateFlow<Int> = speedAlertFlow
    /** Drops the busy wallpaper while driving. */
    val calmScreen: StateFlow<Boolean> = calmFlow
    val parkingReminder: StateFlow<Boolean> = parkingFlow

    fun load(context: Context) {
        val c = context.applicationContext
        app = c
        thresholdFlow.value = AppSettings.getString(c, K_THRESHOLD, DEFAULT_THRESHOLD_KMH.toString()).toIntOrNull()
            ?.coerceIn(3, 30) ?: DEFAULT_THRESHOLD_KMH
        quietFlow.value = AppSettings.getString(c, K_QUIET, "true") == "true"
        readAloudFlow.value = AppSettings.getString(c, K_READ_ALOUD, "true") == "true"
        speedAlertFlow.value = AppSettings.getString(c, K_SPEED_ALERT, "0").toIntOrNull()?.coerceIn(0, 200) ?: 0
        calmFlow.value = AppSettings.getString(c, K_CALM, "true") == "true"
        parkingFlow.value = AppSettings.getString(c, K_PARKING, "true") == "true"
        searchFlow.value = AppSettings.getString(c, K_ASSISTANT_SEARCH, "false") == "true"
    }

    private fun put(key: String, value: String) { app?.let { AppSettings.putString(it, key, value) } }

    fun setThreshold(kmh: Int) { thresholdFlow.value = kmh; put(K_THRESHOLD, kmh.toString()) }
    fun setQuietNotifications(on: Boolean) { quietFlow.value = on; put(K_QUIET, on.toString()) }
    fun setReadAloud(on: Boolean) { readAloudFlow.value = on; put(K_READ_ALOUD, on.toString()) }
    fun setSpeedAlert(kmh: Int) { speedAlertFlow.value = kmh; put(K_SPEED_ALERT, kmh.toString()) }
    fun setCalmScreen(on: Boolean) { calmFlow.value = on; put(K_CALM, on.toString()) }
    fun setAssistantSearch(on: Boolean) { searchFlow.value = on; put(K_ASSISTANT_SEARCH, on.toString()) }
    fun setParkingReminder(on: Boolean) { parkingFlow.value = on; put(K_PARKING, on.toString()) }

    /** Where the car was left: "lat,lon" and when, or null. Kept on the phone only. */
    fun saveParking(lat: Double, lon: Double) {
        put(K_PARKING_AT, "$lat,$lon,${System.currentTimeMillis()}")
        parkedFlow.value = Parked(lat, lon, System.currentTimeMillis())
    }

    fun clearParking() { put(K_PARKING_AT, ""); parkedFlow.value = null }

    data class Parked(val lat: Double, val lon: Double, val at: Long)
    private val parkedFlow = MutableStateFlow<Parked?>(null)
    val parked: StateFlow<Parked?> = parkedFlow

    fun loadParking(context: Context) {
        val raw = AppSettings.getString(context.applicationContext, K_PARKING_AT, "")
        val p = raw.split(',')
        parkedFlow.value = if (p.size == 3) {
            val lat = p[0].toDoubleOrNull(); val lon = p[1].toDoubleOrNull(); val at = p[2].toLongOrNull()
            if (lat != null && lon != null && at != null) Parked(lat, lon, at) else null
        } else null
    }
}
