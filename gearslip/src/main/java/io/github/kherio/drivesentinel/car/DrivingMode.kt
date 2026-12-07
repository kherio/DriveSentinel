package io.github.kherio.drivesentinel.car

import android.content.Context
import androidx.car.app.CarToast
import io.github.kherio.drivesentinel.R
import io.github.kherio.drivesentinel.call.CallUiState
import io.github.kherio.drivesentinel.call.CarCalls
import io.github.kherio.drivesentinel.call.Favourites
import io.github.kherio.drivesentinel.notify.CarMotion
import io.github.kherio.drivesentinel.notify.CarNotification
import io.github.kherio.drivesentinel.notify.CarNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Whether the car is being driven, so the screen can ask less of the driver: bigger buttons, and
 * the apps that need reading or typing kept for when the car has stopped. It follows the phone's
 * GPS speed ([CarMotion]), with a little patience both ways so a red light doesn't flip the screen
 * back and forth: moving for a few seconds turns it on, standing still for longer turns it off.
 * With no GPS fix it stays off, so a missing signal never locks anything for good.
 */
internal object DrivingMode {
    private const val POLL_MS = 1_000L
    private const val ON_AFTER_S = 3
    private const val OFF_AFTER_S = 8

    private val activeFlow = MutableStateFlow(false)
    val active: StateFlow<Boolean> = activeFlow

    /** True while the speed is over the limit the driver set. */
    private val overFlow = MutableStateFlow(false)
    val overSpeed: StateFlow<Boolean> = overFlow

    private const val SUMMARY_KEY = "drivesentinel:trip-summary"
    private const val MIN_TRIP_S = 120

    /** The last trip's summary, for "how was the trip". Memory only. */
    @Volatile var lastSummary: String? = null
        private set

    private var tripSeconds = 0
    private var tripMeters = 0.0
    private var tripMaxKmh = 0

    private var scope: CoroutineScope? = null
    private var job: Job? = null
    private var appContext: Context? = null

    fun start(context: Context) {
        if (job != null) return
        appContext = context.applicationContext
        DriveOptions.load(context)
        DriveOptions.loadParking(context)
        Favourites.load(context)
        CarMotion.movingMs = DriveOptions.thresholdKmh.value / 3.6f
        CarNotifications.holdFilter = { n -> active.value && DriveOptions.quietNotifications.value && !passesWhileDriving(n) }
        CarNotifications.onShown = { n -> if (active.value && DriveOptions.readAloud.value) readAloud(n) }
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = s
        job = s.launch {
            var moving = 0
            var still = 0
            while (true) {
                CarMotion.movingMs = DriveOptions.thresholdKmh.value / 3.6f
                if (activeFlow.value) {
                    tripSeconds++
                    val kmh = CarMotion.kmh
                    tripMeters += kmh / 3.6
                    if (kmh > tripMaxKmh) tripMaxKmh = kmh
                }
                trackSpeedAlert()
                if (CarMotion.moving) { moving++; still = 0 } else { still++; moving = 0 }
                val enabled = CarSettings.drivingMode.value
                when {
                    !enabled -> { if (activeFlow.value) endTrip(); activeFlow.value = false }
                    !activeFlow.value && moving >= ON_AFTER_S -> { startTrip(); activeFlow.value = true }
                    activeFlow.value && still >= OFF_AFTER_S -> { activeFlow.value = false; endTrip() }
                }
                delay(POLL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        scope = null
        val wasDriving = activeFlow.value
        activeFlow.value = false
        overFlow.value = false
        CarNotifications.holdFilter = null
        CarNotifications.onShown = null
        // The car was switched off mid-drive: still worth keeping where it was left.
        if (wasDriving) endTrip(summary = false)
    }

    private fun startTrip() {
        tripSeconds = 0; tripMeters = 0.0; tripMaxKmh = 0
        CarNotifications.releaseHeld()
    }

    /** The car has stopped: remember where, and give the driver what was kept back. */
    private fun endTrip(summary: Boolean = true) {
        val context = appContext ?: return
        val seconds = tripSeconds
        if (seconds < MIN_TRIP_S) { CarNotifications.releaseHeld(); return }
        if (DriveOptions.parkingReminder.value) {
            CarMotion.position?.let { (lat, lon) -> DriveOptions.saveParking(lat, lon) }
        }
        val held = CarNotifications.releaseHeld()
        if (!summary) return
        val imperial = when (CarSettings.units.value) {
            Units.IMPERIAL -> true
            Units.METRIC -> false
            Units.AUTO -> java.util.Locale.getDefault().country in setOf("US", "GB", "LR", "MM")
        }
        val distance = if (imperial) tripMeters / 1609.344 else tripMeters / 1000.0
        val unit = context.getString(if (imperial) R.string.drive_unit_mi else R.string.drive_unit_km)
        val maxSpeed = if (imperial) (tripMaxKmh / 1.609344).toInt() else tripMaxKmh
        val speedUnit = context.getString(if (imperial) R.string.drive_unit_mph else R.string.drive_unit_kmh)
        val minutes = (seconds + 30) / 60
        val parts = mutableListOf(
            context.getString(R.string.drive_summary_trip, minutes, String.format(java.util.Locale.getDefault(), "%.1f", distance), unit, maxSpeed, speedUnit),
        )
        if (held.isNotEmpty()) {
            val who = held.map { it.title.ifBlank { it.appLabel } }.distinct()
            parts += context.resources.getQuantityString(R.plurals.drive_summary_held, held.size, held.size, who.take(3).joinToString(", "))
        }
        lastSummary = parts.joinToString(". ")
        CarNotifications.post(
            CarNotification(
                key = SUMMARY_KEY,
                id = CarNotifications.nextId(),
                packageName = context.packageName,
                appLabel = context.applicationInfo.loadLabel(context.packageManager).toString(),
                title = context.getString(R.string.drive_summary_title),
                text = parts.joinToString(". "),
                postedAt = System.currentTimeMillis(),
                icon = null,
                reply = null,
                synthetic = true,
            ),
            quiet = false,
        )
    }

    private fun trackSpeedAlert() {
        val limit = DriveOptions.speedAlertKmh.value
        val kmh = CarMotion.kmh
        overFlow.value = when {
            limit <= 0 || !activeFlow.value -> false
            kmh > limit -> true
            kmh < limit - 3 -> false
            else -> overFlow.value
        }
    }

    /** What may interrupt a drive: alarms, reminders and calls, and a favourite's messages. */
    private fun passesWhileDriving(n: CarNotification): Boolean {
        if (n.synthetic) return true
        if (n.category in URGENT) return true
        val title = n.title.trim()
        return title.isNotEmpty() && Favourites.list.value.any { it.name.trim().equals(title, ignoreCase = true) }
    }

    private val URGENT = setOf(
        android.app.Notification.CATEGORY_ALARM,
        android.app.Notification.CATEGORY_REMINDER,
        android.app.Notification.CATEGORY_CALL,
        android.app.Notification.CATEGORY_NAVIGATION,
    )

    private fun readAloud(n: CarNotification) {
        if (n.synthetic) return
        // The microphone and the speakers belong to the call while there is one.
        if (CarCalls.state.value !is CallUiState.None) return
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            if (!VoiceReply.active) VoiceReply.read(n)
        }
    }

    /** Whether an app that needs the driver's eyes or hands has to wait until the car stops. */
    fun blocks(entry: Entry): Boolean {
        if (!activeFlow.value) return false
        val built = entry.builtIn
        return built === BuiltInApps.Web || built === BuiltInApps.ScreenSharing || built === BuiltInApps.Settings
    }

    /** Tells the driver why nothing opened. */
    fun explain() {
        val context = appContext ?: return
        CarToasts.show(this, context.getString(R.string.driving_parked_only), CarToast.LENGTH_SHORT)
    }
}
