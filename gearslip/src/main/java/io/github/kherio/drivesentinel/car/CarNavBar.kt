package io.github.kherio.drivesentinel.car

import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.filled.Call
import io.github.kherio.drivesentinel.call.CarCalls
import io.github.kherio.drivesentinel.call.CallUiState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.BoxScope
import androidx.car.app.model.CarIcon
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import io.github.kherio.drivesentinel.host.CarAppConnection
import io.github.kherio.drivesentinel.host.display
import io.github.kherio.drivesentinel.host.text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import android.media.session.PlaybackState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.kherio.drivesentinel.R
import io.github.kherio.drivesentinel.notify.PhoneNavigation
import io.github.kherio.drivesentinel.car.theme.GsColors
import io.github.kherio.drivesentinel.car.theme.withTintedSurfaces
import io.github.kherio.drivesentinel.car.theme.GsIconBox
import io.github.kherio.drivesentinel.car.theme.GsIconButton
import io.github.kherio.drivesentinel.car.theme.GsButton
import io.github.kherio.drivesentinel.car.theme.GsTone
import io.github.kherio.drivesentinel.car.theme.gsColors
import io.github.kherio.drivesentinel.car.theme.GsThemes
import io.github.kherio.drivesentinel.car.theme.LocalGsTheme
import io.github.kherio.drivesentinel.media.CarMedia
import io.github.kherio.drivesentinel.media.MediaArt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.kherio.drivesentinel.notify.CarNotifications
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

// The nav bar along the bottom of the car screen: menu, map, the most used apps, the next turn
// or a call, the player, the assistant and the clock. Split out of CarUi.kt.

/**
 * "Home > Apps > Settings", like a file manager's address bar: hidden at Home itself (nothing to
 * show yet), and grows by one crumb for every screen pushed from there. The back arrow undoes one
 * step; a crumb jumps straight to it, dropping everything after - this is the only on-screen way
 * back at all, since a car touchscreen has no hardware button for it.
 */
@Composable
private fun BreadcrumbBar(navigator: CarNavigator) {
    val trail = navigator.trail
    if (trail.size <= 1) return
    Row(
        Modifier.fillMaxWidth().height(40.dp).padding(start = 2.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GsIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), navigator::back, size = 32.dp, iconSize = 20.dp)
        Spacer(Modifier.width(2.dp))
        trail.forEachIndexed { index, crumb ->
            val isLast = index == trail.lastIndex
            Text(
                crumb.shown(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (isLast) Modifier else Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { navigator.jumpTo(index) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
            if (!isLast) {
                Text(
                    "›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

/**
 * The menu at the far left; after a gap, the map and the apps used most; the turn, call or
 * now-playing pill in the middle; the assistant and the clock (tap for calendar and weather) on
 * the right.
 */
@Composable
internal fun CarNavBar(navigator: CarNavigator) {
    val battery by CarEnvironment.battery.collectAsState()
    val now by rememberNow()
    val weather by Weather.state.collectAsState()
    val weatherData = (weather as? WeatherState.Ready)?.data

    val pinnedIds by CarSettings.pinnedApps.collectAsState()
    val hiddenIds by CarSettings.hiddenApps.collectAsState()
    val entries = rememberAllEntries()
    val frame by CarEnvironment.frame.collectAsState()
    val running = rememberRunningApps()

    // A full-width strip along the bottom in the card colour, so it stands off the screen above.
    // Over the player it's see-through, so the
    // cover's glow carries on behind it.
    val overPlayer = navigator.current == CarScreen.Media
    val navMic by CarSettings.navMic.collectAsState()
    Surface(color = if (overPlayer) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surfaceContainer) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(NAV_BAR_HEIGHT).padding(horizontal = 10.dp)) {
            // Labels need room: on a narrow or short screen the buttons are icons alone.
            val labelled = !LocalShortScreen.current && maxWidth >= LABELS_MIN_WIDTH
            val roomForExtraApp = maxWidth >= EXTRA_APP_MIN_WIDTH
            val mediaFallback = AppUsage.startMedia
            val ranked by AppUsage.ranked.collectAsState()
            // An app hidden under Apps on the phone stays off the bar too, whatever it's used for.
            val usable = entries.filter { it.componentId != null && it.componentId !in hiddenIds && it.template?.isNavigation != true && it.builtIn !== BuiltInApps.Exit }
                .associateBy { it.componentId!! }
            val fallback = listOfNotNull(
                mediaFallback,
                usable.values.firstOrNull { it.builtIn === BuiltInApps.Phone }?.componentId,
                usable.values.firstOrNull { it.messaging != null }?.componentId,
                usable.values.firstOrNull { it.media != null }?.componentId,
            )
            val slotIds = UsageRanking.slots(pinnedIds, ranked, fallback, NAV_APP_SLOTS) { it in usable }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                // The menu stands alone at the far left; after a gap, the map and the apps used most.
                NavKey(
                    stringResource(R.string.bar_menu), labelled, selected = navigator.current == CarScreen.Apps,
                    onClick = { navigator.apps() },
                ) { Icon(MediaIcons.Apps, null, Modifier.size(NAV_ICON)) }
                NavDivider()
                NavHomeButton(navigator, entries, running, labelled)
                slotIds.forEach { id -> usable[id]?.let { NavEntryIcon(it, running, navigator, frame, labelled) } }
                // On a wide screen there is room for one more: something open that has no place yet.
                if (roomForExtraApp) {
                    running.keys.firstOrNull { it !in slotIds && running[it] != RunningSlot.NAV && it in usable }
                        ?.let { usable[it] }
                        ?.let {
                            NavDivider()
                            NavEntryIcon(it, running, navigator, frame, labelled)
                        }
                }

                // Next turn first, off the map only; the player shares the space when it fits,
                // and gives way to the turn when it doesn't.
                // A call takes the player's place until it ends.
                // A turn from the phone has no map in the car to show it, so it shows on Home too.
                val turn = rememberNextTurn()?.takeIf { it.fromPhone || navigator.current != CarScreen.Home }
                val call = CarCalls.state.collectAsState().value as? CallUiState.Active
                BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    val roomForBoth = maxWidth >= TURN_AND_PLAYER_MIN_WIDTH
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (call == null || roomForBoth) turn?.let { NavTurnPill(it) { if (!it.fromPhone) navigator.home() } }
                        if (call != null) {
                            NavCallPill(call, Modifier.weight(1f, fill = false))
                        } else if (turn == null || roomForBoth) {
                            NavNowPlaying(navigator, selected = navigator.current == CarScreen.Media, modifier = Modifier.weight(1f, fill = false))
                        }
                    }
                }

                // The clock is also the notifications button: the dashboard lists them under the
                // calendar and weather, and a dot here marks anything unread.
                if (navMic) {
                    NavKey(
                        stringResource(R.string.bar_talk), labelled,
                        selected = CarAssistant.state.collectAsState().value.phase != CarAssistant.Phase.IDLE,
                        onClick = { CarAssistant.start() },
                    ) { MicGlyph(Modifier.size(NAV_ICON)) }
                    Spacer(Modifier.width(10.dp))
                }
                val unread by CarNotifications.unread.collectAsState()
                val onDashboard = navigator.current == CarScreen.Dashboard || navigator.current is CarScreen.Notifications
                NavChip(
                    onDashboard,
                    { navigator.dashboard() },
                ) {
                    if (unread > 0) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 8.dp, y = (-2).dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (onDashboard) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(now)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val quiet = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.8f)
                            if (battery.percent >= 0) {
                                if (battery.charging) ChargingGlyph(Modifier.size(14.dp), quiet) else BatteryGlyph(battery.percent, quiet)
                                Text("${battery.percent}%", style = MaterialTheme.typography.labelLarge, color = quiet)
                            }
                            weatherData?.let { w ->
                                Spacer(Modifier.width(4.dp))
                                WeatherIcon(w.code, w.isDay, size = 18.dp)
                                Text("${w.temp}°", style = MaterialTheme.typography.labelLarge, color = quiet)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A battery outline filled to [percent]. */
@Composable
private fun BatteryGlyph(percent: Int, tint: Color) {
    androidx.compose.foundation.Canvas(Modifier.size(width = 18.dp, height = 10.dp)) {
        val line = 1.5.dp.toPx()
        val body = size.width - 3.dp.toPx()
        drawRoundRect(
            tint, size = androidx.compose.ui.geometry.Size(body, size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            style = androidx.compose.ui.graphics.drawscope.Stroke(line),
        )
        drawRect(
            tint, topLeft = androidx.compose.ui.geometry.Offset(body, size.height * 0.3f),
            size = androidx.compose.ui.geometry.Size(2.dp.toPx(), size.height * 0.4f),
        )
        val inset = line + 0.5.dp.toPx()
        drawRect(
            tint, topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size((body - inset * 2) * percent.coerceIn(0, 100) / 100f, size.height - inset * 2),
        )
    }
}

/**
 * One button on the bar: an icon, with its name under it where the screen has room. [open] draws
 * the usual taskbar line along the bottom edge.
 */
@Composable
private fun NavKey(
    label: String,
    labelled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    open: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val colors = navColors(selected)
    GsIconBox(
        onClick,
        modifier.padding(horizontal = 3.dp).size(width = if (labelled) 68.dp else 52.dp, height = if (labelled) 60.dp else 48.dp),
        colors = colors,
        latched = selected,
        onLongClick = onLongClick,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 4.dp).semantics { contentDescription = label },
        ) {
            Box(Modifier.size(NAV_ICON), contentAlignment = Alignment.Center) { icon() }
            if (labelled) {
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (open) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .size(width = 14.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) colors.content else MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/**
 * Home: the map, with the player or lyrics beside it. While a map app runs, the button wears that
 * app's icon and a long press offers to close it, so the app needs no icon of its own on the bar.
 */
@Composable
private fun NavHomeButton(navigator: CarNavigator, entries: List<Entry>, running: Map<String, RunningSlot>, labelled: Boolean) {
    val navId = running.entries.firstOrNull { it.value == RunningSlot.NAV }?.key
    val navEntry = navId?.let { id -> entries.find { it.componentId == id } }
    NavKey(
        stringResource(R.string.bar_map), labelled,
        selected = navigator.current == CarScreen.Home,
        onClick = { navigator.home() },
        onLongClick = navId?.let { id -> { navigator.showAppMenu(id) } },
    ) {
        val icon = navEntry?.icon
        if (icon != null) {
            Image(icon, null, Modifier.size(NAV_ICON).clip(RoundedCornerShape(7.dp)))
        } else {
            Icon(ImageVector.vectorResource(R.drawable.navigation_24), null, Modifier.size(NAV_ICON))
        }
    }
}

/** Splits the menu button from the apps. */
@Composable
private fun NavDivider() {
    Box(
        Modifier
            .padding(horizontal = 9.dp)
            .width(2.dp)
            .height(36.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

/**
 * A pinned, much used or open app on the nav bar. Tapping brings it back without reconnecting if
 * it's already open; a long press opens its menu (pin, unpin, close).
 */
@Composable
private fun NavEntryIcon(
    entry: Entry,
    running: Map<String, RunningSlot>,
    navigator: CarNavigator,
    frame: CarEnvironment.Frame,
    labelled: Boolean,
) {
    val id = entry.componentId ?: return
    val slot = running[id]
    NavKey(
        entry.shownLabel(), labelled,
        selected = slot != null && slot.isShowing(navigator.current),
        onClick = { openApp(entry, slot, navigator, frame) },
        open = slot != null,
        onLongClick = { navigator.showAppMenu(id) },
    ) {
        entry.icon?.let { Image(it, null, Modifier.size(NAV_ICON).clip(RoundedCornerShape(7.dp))) }
        entry.builtIn?.let { Icon(it.glyph, null, Modifier.size(NAV_ICON)) }
    }
}

/** A tappable group in the bar that stays highlighted while its screen is open, like [NavKey]. */
@Composable
private fun NavChip(selected: Boolean, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    GsIconBox(onClick, colors = navColors(selected), latched = selected) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) { content() }
    }
}

/** Every nav bar item is raised, so it reads as pressable; the current screen's takes the accent colour. */
@Composable
private fun navColors(selected: Boolean): GsColors {
    val s = MaterialTheme.colorScheme
    // Eases between the two so the highlight moves across the bar instead of jumping.
    val spec = androidx.compose.animation.core.tween<Color>(NAV_EASE_MS)
    val container by androidx.compose.animation.animateColorAsState(if (selected) s.primary else s.surfaceContainerHighest, spec, label = "navContainer")
    val content by androidx.compose.animation.animateColorAsState(if (selected) s.onPrimary else s.onSurface, spec, label = "navContent")
    return GsColors(container, content)
}

/** How long a nav bar button takes to light up or go dark. */
private const val NAV_EASE_MS = 160

/** The size of every icon on the nav bar. */
private val NAV_ICON = 28.dp

/** Places for apps after the Map button. As many as can be pinned, so a pin always shows. */
private const val NAV_APP_SLOTS = CarSettings.MAX_PINNED

/** The narrowest bar that fits names under the buttons and still leaves the player its room. */
private val LABELS_MIN_WIDTH = 760.dp

/** The narrowest bar with room for one open app beyond its places. */
private val EXTRA_APP_MIN_WIDTH = 1000.dp

/** Inner padding of the turn pill. */
private val NAV_ITEM_PADDING = 8.dp

/** Wall-clock time, ticking on the minute: no reason to redraw (and re-encode) more often. */
@Composable
internal fun rememberNow(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(60_000 - value % 60_000)
    }
}

/** How long the pill shows a new song's title before settling to just the controls. */
private const val TITLE_SHOWN_MS = 3_000L

/** Below this, the nav bar's middle only has room for the turn, not the player beside it. */
private val TURN_AND_PLAYER_MIN_WIDTH = 520.dp

/** The next manoeuvre, as the running nav app last described it, or [fromPhone] a map guiding on the phone. */
private class NextTurn(val icon: CarIcon?, val distance: String, val road: String, val fromPhone: Boolean = false)

/**
 * Read straight off the nav app's own template: a navigation app keeps sending its routing card
 * while it's running, whether or not the map is the screen being shown.
 */
@Composable
private fun rememberNextTurn(): NextTurn? {
    val status by CarServices.nav.status.collectAsState()
    val template by CarServices.nav.template.collectAsState()
    // Read so a change of units redraws the distance straight away, not at the next update.
    CarSettings.units.collectAsState().value
    val phone by PhoneNavigation.turn.collectAsState()
    val routing = ((template as? NavigationTemplate)?.navigationInfo as? RoutingInfo)
        ?.takeIf { status.phase == CarAppConnection.Phase.RUNNING }
    val step = routing?.takeIf { !it.isLoading }?.currentStep ?: return phone?.let { phoneTurn(it) }
    return NextTurn(
        icon = step.maneuver?.icon,
        distance = routing.currentDistance.display(),
        road = step.road.text().ifEmpty { step.cue.text() },
    )
}

/** Google Maps' or Waze's own arrow, and the distance as the app wrote it. */
@Composable
private fun phoneTurn(turn: PhoneNavigation.Turn): NextTurn {
    val icon = remember(turn.arrow) {
        turn.arrow?.let { CarIcon.Builder(androidx.core.graphics.drawable.IconCompat.createWithBitmap(it)).build() }
    }
    return NextTurn(icon, turn.distance?.display() ?: turn.distanceText, turn.road, fromPhone = true)
}

/** The next turn in the nav bar: arrow, how far, onto what. Tapping goes back to the map. */
@Composable
private fun NavTurnPill(turn: NextTurn, onClick: () -> Unit) {
    // Same finish as every other button on the bar, in the accent colour; the text runs a step
    // bigger than anything else there, since it's the one thing worth a glance mid-drive.
    GsIconBox(
        onClick,
        Modifier.widthIn(max = 340.dp).height(44.dp),
        colors = gsColors(GsTone.Primary),
    ) {
        Row(
            Modifier.padding(NAV_ITEM_PADDING),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CarGlyph(turn.icon, Modifier.size(28.dp))
            if (turn.distance.isNotEmpty()) {
                Text(turn.distance, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            if (turn.road.isNotEmpty()) {
                Text(
                    turn.road,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The call under way: who, how long, and Mute and End right here. Ringing has its own screen. */
@Composable
private fun NavCallPill(call: CallUiState.Active, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val muted by CarCalls.muted.collectAsState()
    val elapsed by produceState(0L, call.since) {
        while (true) {
            value = (android.os.SystemClock.uptimeMillis() - call.since) / 1000
            delay(1000 - (android.os.SystemClock.uptimeMillis() - call.since) % 1000)
        }
    }
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                call.caller?.label ?: stringResource(R.string.navbar_on_call),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Opens the full call screen.
                modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(8.dp)).clickable { InCallScreen.open = true }.padding(vertical = 8.dp),
            )
            Text(
                "%d:%02d".format(elapsed / 60, elapsed % 60),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
            Spacer(Modifier.width(2.dp))
            GsIconButton(
                if (muted) MediaIcons.MicOff else MediaIcons.Mic,
                stringResource(if (muted) R.string.navbar_unmute else R.string.navbar_mute),
                CarCalls::toggleMute,
                tone = if (muted) GsTone.Primary else GsTone.Neutral, size = 36.dp, iconSize = 22.dp,
            )
            GsIconButton(
                MediaIcons.CallEnd, stringResource(R.string.navbar_end_call), { CarCalls.end(context) },
                colors = GsColors(scheme.error, scheme.onError), size = 36.dp, iconSize = 22.dp,
            )
        }
    }
}

/** "Title - Artist" on one line. The text itself cuts it off, and only where the pill runs out of room. */
@Composable
private fun nowPlayingLabel(title: String, artist: String): String =
    listOf(title.trim(), artist.trim()).filter { it.isNotEmpty() }.joinToString(" - ")
        .ifEmpty { stringResource(R.string.media_nothing_playing) }

/**
 * The player in the nav bar, on every screen. Art and title open the full media screen;
 * play/pause and skip work right here. The dock button moves the player into the column beside
 * the map on Home (see [CarHome]), and the pill steps aside there while it's docked - unless the
 * column is showing lyrics instead, when the pill stays and its dock button closes them.
 */
@Composable
private fun NavNowPlaying(navigator: CarNavigator, selected: Boolean, modifier: Modifier = Modifier) {
    val media = CarServices.media
    val phase by media.phase.collectAsState()
    val now by media.now.collectAsState()
    if (phase != CarMedia.Phase.READY || !now.isActive) return
    // Docked beside the map, the player is already on screen, so the pill carries what the
    // player leaves out - like, shuffle, repeat and lyrics - and its dock button, filled in, in
    // the same place: tapped again, it closes the player.
    if (navigator.sidePanel == SidePanel.CONTROLS && navigator.current == CarScreen.Home) {
        DockedPill(navigator, now, selected, modifier)
        return
    }
    // The media screen is the full player already; the pill would only repeat its controls.
    if (navigator.current == CarScreen.Media) return
    // Likewise while the map carries the small player card.
    if (navigator.current == CarScreen.Home && navigator.miniPlayer) return
    // And while the driving panel, which has the music in it.
    if (navigator.current == CarScreen.Home && navigator.sidePanel == SidePanel.PANEL) return
    val context = LocalContext.current
    val art by produceState(now.art, now.art, now.artUri) { value = now.art ?: MediaArt.load(context, now.artUri) }
    val position by produceState(now.currentPosition(), now) {
        while (true) {
            value = now.currentPosition()
            if (!now.playing) break
            delay(1000)
        }
    }

    // A new song announces itself: title, play/pause and dock for a few seconds, then the title
    // goes and the pill settles to just the controls - unless the driver keeps the title up.
    val keepTitle by CarSettings.playerTitle.collectAsState()
    var announcing by remember { mutableStateOf(true) }
    LaunchedEffect(now.title, now.artist) {
        announcing = true
        delay(TITLE_SHOWN_MS)
        announcing = false
    }
    val showTitle = keepTitle || announcing

    val scheme = MaterialTheme.colorScheme
    val onPill = if (selected) scheme.onPrimaryContainer else scheme.onSecondaryContainer
    Surface(
        modifier = modifier
            .animateContentSize()
            // With the title up, all the room the bar has, so as much of it shows as can.
            .then(if (showTitle) Modifier.fillMaxWidth() else Modifier)
            .height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) scheme.primaryContainer else scheme.secondaryContainer,
        contentColor = onPill,
    ) {
        Box {
            Row(
                Modifier.fillMaxHeight().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Art (and the title while it shows) opens the full media screen.
                Row(
                    Modifier
                        .then(if (showTitle) Modifier.weight(1f) else Modifier)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { navigator.media() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(scheme.surfaceVariant)) {
                        art?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                    if (showTitle) {
                        Text(
                            nowPlayingLabel(now.title, now.artist),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!showTitle) {
                    GsIconButton(
                        MediaIcons.Previous, stringResource(R.string.player_previous), media::previous,
                        enabled = now.canDo(PlaybackState.ACTION_SKIP_TO_PREVIOUS), size = 36.dp, iconSize = 22.dp,
                    )
                }
                GsIconButton(
                    if (now.playing) MediaIcons.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (now.playing) R.string.player_pause else R.string.media_play),
                    media::togglePlay,
                    tone = GsTone.Primary, size = 36.dp, iconSize = 22.dp,
                )
                if (!showTitle) {
                    GsIconButton(
                        MediaIcons.Next, stringResource(R.string.player_next), media::next,
                        enabled = now.canDo(PlaybackState.ACTION_SKIP_TO_NEXT), size = 36.dp, iconSize = 22.dp,
                    )
                }
                // Drawn on the side the panel opens on, and filled in while it's open.
                val playerLeft by CarSettings.playerLeft.collectAsState()
                val docked = navigator.current == CarScreen.Home && navigator.sidePanel != SidePanel.NONE
                GsIconButton(
                    when {
                        playerLeft && docked -> MediaIcons.DockLeftOpen
                        playerLeft -> MediaIcons.DockLeft
                        docked -> MediaIcons.DockRightOpen
                        else -> MediaIcons.DockRight
                    },
                    stringResource(if (docked) R.string.navbar_close_panel else R.string.navbar_dock_player),
                    navigator::togglePlayerDock,
                    size = 36.dp, iconSize = 22.dp,
                )
            }
            if (now.durationMs > 0) {
                // matchParentSize, so the line follows the pill's width rather than widening it.
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomStart) {
                    Box(
                        Modifier
                            .fillMaxWidth((position.toFloat() / now.durationMs).coerceIn(0f, 1f))
                            .height(2.dp)
                            .background(onPill.copy(alpha = 0.7f)),
                    )
                }
            }
        }
    }
}

/**
 * The pill while the player is docked: like, shuffle, repeat and lyrics, then the dock button,
 * shown open, which closes it. Sits on the player's side of the bar, under the player.
 */
@Composable
private fun DockedPill(navigator: CarNavigator, now: io.github.kherio.drivesentinel.media.NowPlaying, selected: Boolean, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val playerLeft by CarSettings.playerLeft.collectAsState()
    Box(modifier.fillMaxWidth(), contentAlignment = if (playerLeft) Alignment.CenterStart else Alignment.CenterEnd) {
        Surface(
            modifier = Modifier.height(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (selected) scheme.primaryContainer else scheme.secondaryContainer,
            contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
        ) {
            PlayModeRow(
                now, CarServices.media, size = 36.dp,
                modifier = Modifier.fillMaxHeight().padding(horizontal = 4.dp),
                arrangement = Arrangement.spacedBy(6.dp),
            ) {
                GsIconButton(
                    androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.lyrics_24),
                    stringResource(R.string.storage_lyrics), navigator::showSideLyrics,
                    size = 36.dp, iconSize = 20.dp,
                )
                GsIconButton(
                    if (playerLeft) MediaIcons.DockLeftOpen else MediaIcons.DockRightOpen,
                    stringResource(R.string.navbar_close_panel),
                    navigator::togglePlayerDock,
                    size = 36.dp, iconSize = 22.dp,
                )
            }
        }
    }
}

/**
 * A filled lightning bolt, next to the battery percentage instead of the word "charging" - the
 * core Material icon set this project ships (no extended pack, to keep the app small) has no
 * bolt, so this is drawn rather than a vector asset.
 */
@Composable
private fun ChargingGlyph(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bolt = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.58f, 0f)
            lineTo(w * 0.12f, h * 0.58f)
            lineTo(w * 0.46f, h * 0.58f)
            lineTo(w * 0.42f, h)
            lineTo(w * 0.88f, h * 0.40f)
            lineTo(w * 0.54f, h * 0.40f)
            close()
        }
        drawPath(bolt, tint)
    }
}
