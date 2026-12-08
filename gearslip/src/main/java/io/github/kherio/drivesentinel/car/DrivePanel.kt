package io.github.kherio.drivesentinel.car

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.kherio.drivesentinel.R
import io.github.kherio.drivesentinel.car.theme.*
import io.github.kherio.drivesentinel.media.NowPlaying
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The driving panel, in the column beside the map: what is playing, the next appointment and the
 * way home or to work. Three cards, nothing that scrolls. A short screen leaves out the
 * appointment, which has no room there.
 */
@Composable
internal fun DrivePanel(now: NowPlaying?, frame: CarEnvironment.Frame, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PANEL_GAP)) {
        PanelMusic(now, Modifier.fillMaxWidth())
        if (LocalShortScreen.current) Spacer(Modifier.weight(1f)) else PanelAgenda(Modifier.weight(1f).fillMaxWidth())
        PanelPlaces(frame, Modifier.fillMaxWidth())
    }
}

private val PANEL_GAP = 10.dp
private val PANEL_SHAPE = RoundedCornerShape(24.dp)

/** How often the next appointment is read again, so a finished one makes way. */
private const val AGENDA_REFRESH_MS = 5 * 60_000L

@Composable
private fun PanelCard(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(modifier.gsPanelShadow(PANEL_SHAPE), shape = PANEL_SHAPE, color = MaterialTheme.colorScheme.surfaceContainer) {
        content()
    }
}

/** Cover and title (tap for the full player), the X that closes the panel, and the transport. */
@Composable
private fun PanelMusic(now: NowPlaying?, modifier: Modifier) {
    val navigator = LocalCarNavigator.current
    val media = CarServices.media
    val scheme = MaterialTheme.colorScheme
    val art = now?.let { rememberArt(it) }
    PanelCard(modifier) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { navigator.media() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(scheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (art != null) {
                            Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(MediaIcons.MusicNote, null, Modifier.size(26.dp), tint = scheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            now?.title?.ifEmpty { null } ?: stringResource(R.string.media_nothing_playing),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            maxLines = if (now == null) 2 else 1, overflow = TextOverflow.Ellipsis,
                        )
                        if (now != null) {
                            Text(
                                now.artist, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                GsIconButton(
                    Icons.Filled.Close, stringResource(R.string.panel_close), navigator::closeSidePanel,
                    size = 40.dp, iconSize = 22.dp, shape = CircleShape,
                )
            }
            if (now != null) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GsIconButton(
                        MediaIcons.Previous, stringResource(R.string.player_previous), media::previous,
                        enabled = now.canDo(android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS),
                        size = 48.dp, iconSize = 28.dp,
                    )
                    GsIconButton(
                        if (now.playing) MediaIcons.Pause else Icons.Filled.PlayArrow,
                        stringResource(if (now.playing) R.string.player_pause else R.string.media_play),
                        media::togglePlay,
                        tone = GsTone.Primary, size = 56.dp, iconSize = 32.dp, shape = CircleShape,
                    )
                    GsIconButton(
                        MediaIcons.Next, stringResource(R.string.player_next), media::next,
                        enabled = now.canDo(android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT),
                        size = 48.dp, iconSize = 28.dp,
                    )
                }
            }
        }
    }
}

/** The next thing in the calendar, a timed one ahead of an all-day one. Tap for the whole list. */
@Composable
private fun PanelAgenda(modifier: Modifier) {
    val navigator = LocalCarNavigator.current
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val allowed = context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    val events by produceState<List<AgendaEvent>?>(null, allowed) {
        while (true) {
            value = withContext(Dispatchers.IO) { fetchAgenda(context) }
            delay(AGENDA_REFRESH_MS)
        }
    }
    PanelCard(modifier) {
        Column(
            Modifier.fillMaxSize().clickable { navigator.dashboard() }.clipToBounds().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(R.string.panel_next), style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold, color = scheme.primary, maxLines = 1,
            )
            val list = events
            val next = list?.firstOrNull { !it.allDay } ?: list?.firstOrNull()
            when {
                !allowed -> Text(
                    stringResource(R.string.panel_no_calendar), style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                list == null -> Unit
                next == null -> Text(
                    stringResource(R.string.dash_nothing_week), style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                else -> {
                    Text(
                        eventWhen(next, stringResource(R.string.dash_all_day)),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                    Text(next.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Home and Work, from the addresses saved on the phone: one tap starts navigating there in the
 * map app used last. A place with no address saved says so and does nothing.
 */
@Composable
internal fun PanelPlaces(frame: CarEnvironment.Frame, modifier: Modifier) {
    val navigator = LocalCarNavigator.current
    val context = LocalContext.current
    val places = remember { SavedPlaces.all(context) }
    val entries = rememberAllEntries()
    val lastNav by CarSettings.lastNav.collectAsState()
    val navApps = entries.filter { it.template?.isNavigation == true }
    val map = (navApps.firstOrNull { it.componentId == lastNav } ?: navApps.firstOrNull())?.template
    fun go(address: String) {
        val app = map ?: return
        CarServices.connectNav(app, frame, address)
        navigator.home()
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(PANEL_GAP)) {
        listOf(
            Triple(R.string.panel_home, Icons.Filled.Home, places[SavedPlaces.HOME].address),
            Triple(R.string.panel_work, CarIcons.Work, places[SavedPlaces.WORK].address),
        ).forEach { (label, icon, address) ->
            PlaceButton(
                stringResource(label), icon,
                set = address.isNotBlank(), enabled = address.isNotBlank() && map != null,
                modifier = Modifier.weight(1f),
            ) { go(address) }
        }
    }
}

@Composable
private fun PlaceButton(label: String, icon: ImageVector, set: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    GsIconBox(
        onClick,
        modifier.height(68.dp).gsPanelShadow(PANEL_SHAPE),
        colors = GsColors(scheme.surfaceContainer, scheme.onSurface),
        enabled = enabled,
        shape = PANEL_SHAPE,
    ) {
        Column(Modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // With no address the words need both lines, so the icon makes way for them.
            if (set) Icon(icon, null, Modifier.size(26.dp), tint = if (enabled) scheme.primary else scheme.onSurfaceVariant)
            Text(
                if (set) label else stringResource(R.string.panel_not_set, label),
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, maxLines = if (set) 1 else 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Where the car was left after the last drive, with a way back to it and a way to forget it.
 * Gone after a day, or once the driver sets off again. Nothing when the reminder is off.
 */
@Composable
internal fun ParkingCard(frame: CarEnvironment.Frame, modifier: Modifier = Modifier) {
    val parked by DriveOptions.parked.collectAsState()
    val enabled by DriveOptions.parkingReminder.collectAsState()
    val driving by DrivingMode.active.collectAsState()
    val spot = parked ?: return
    if (!enabled || driving || System.currentTimeMillis() - spot.at > PARKING_KEEP_MS) return
    val navigator = LocalCarNavigator.current
    val entries = rememberAllEntries()
    val lastNav by CarSettings.lastNav.collectAsState()
    val navApps = entries.filter { it.template?.isNavigation == true }
    val map = (navApps.firstOrNull { it.componentId == lastNav } ?: navApps.firstOrNull())?.template
    val scheme = MaterialTheme.colorScheme
    val minutes = ((System.currentTimeMillis() - spot.at) / 60_000L).toInt().coerceAtLeast(0)
    val ago = if (minutes < 60) stringResource(R.string.parking_ago_min, minutes) else stringResource(R.string.parking_ago_hours, minutes / 60)
    PanelCard(modifier) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.parking_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(ago, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            androidx.compose.material3.TextButton(
                onClick = {
                    val app = map ?: return@TextButton
                    CarServices.connectNav(app, frame, "${spot.lat},${spot.lon}")
                    navigator.home()
                },
                enabled = map != null,
            ) { Text(stringResource(R.string.parking_go), style = MaterialTheme.typography.titleMedium) }
            androidx.compose.material3.IconButton(onClick = { DriveOptions.clearParking() }) {
                Icon(Icons.Filled.Close, stringResource(R.string.parking_dismiss))
            }
        }
    }
}

private const val PARKING_KEEP_MS = 24 * 60 * 60_000L
