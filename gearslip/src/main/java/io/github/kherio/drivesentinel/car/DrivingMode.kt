package io.github.kherio.drivesentinel.car

import android.content.Context
import androidx.car.app.CarToast
import io.github.kherio.drivesentinel.R
import io.github.kherio.drivesentinel.notify.CarMotion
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

    private var scope: CoroutineScope? = null
    private var job: Job? = null
    private var appContext: Context? = null

    fun start(context: Context) {
        if (job != null) return
        appContext = context.applicationContext
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = s
        job = s.launch {
            var moving = 0
            var still = 0
            while (true) {
                if (CarMotion.moving) { moving++; still = 0 } else { still++; moving = 0 }
                val enabled = CarSettings.drivingMode.value
                when {
                    !enabled -> activeFlow.value = false
                    !activeFlow.value && moving >= ON_AFTER_S -> activeFlow.value = true
                    activeFlow.value && still >= OFF_AFTER_S -> activeFlow.value = false
                }
                delay(POLL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        scope = null
        activeFlow.value = false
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
