package io.github.kherio.drivesentinel.notify

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.SystemClock

/**
 * Whether the car is moving, judged from the phone's GPS speed.
 *
 * Used only to keep notification popups off the screen while driving. With no permission or no
 * recent fix it answers "not moving", so a missing signal never hides anything for good.
 */
object CarMotion {

    /** Metres per second above which the car counts as moving; set from the driving options. */
    @Volatile var movingMs = 2.0f
    private const val STALE_MS = 15_000L

    private var listener: LocationListener? = null
    private var speed = 0f
    private var fixAt = 0L
    private var lat = 0.0
    private var lon = 0.0
    private var hasPosition = false

    /** Current speed in km/h, or 0 without a recent fix. */
    val kmh: Int
        get() = if (SystemClock.elapsedRealtime() - fixAt < STALE_MS) (speed * 3.6f).toInt() else 0

    /** The last position, or null if there has been no fix. */
    val position: Pair<Double, Double>?
        get() = if (hasPosition) lat to lon else null

    val moving: Boolean
        get() = SystemClock.elapsedRealtime() - fixAt < STALE_MS && speed > movingMs

    fun start(context: Context) {
        if (listener != null) return
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(LocationManager::class.java) ?: return
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                speed = if (location.hasSpeed()) location.speed else 0f
                fixAt = SystemClock.elapsedRealtime()
                lat = location.latitude; lon = location.longitude; hasPosition = true
            }
        }
        listener = l
        runCatching { manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2_000L, 0f, l) }
    }

    fun stop(context: Context) {
        listener?.let { l -> context.getSystemService(LocationManager::class.java)?.removeUpdates(l) }
        listener = null
    }
}
