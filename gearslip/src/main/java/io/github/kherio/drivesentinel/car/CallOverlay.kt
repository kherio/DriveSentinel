package io.github.kherio.drivesentinel.car

import androidx.compose.ui.res.stringResource
import io.github.kherio.drivesentinel.R
import androidx.compose.foundation.shape.CircleShape
import io.github.kherio.drivesentinel.car.theme.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.kherio.drivesentinel.call.CallUiState
import io.github.kherio.drivesentinel.call.CarCalls

/** Whether the call under way has its full screen open, as opposed to the bar's pill. */
internal object InCallScreen {
    var open by mutableStateOf(false)
}

/**
 * Takes the whole car screen while a call is ringing, because nothing else matters more right
 * now. A call under way lives in the nav bar's pill (NavCallPill); tapping its name opens the
 * full screen with large Mute and End buttons.
 */
@Composable
fun CallOverlay() {
    val state by CarCalls.state.collectAsState()
    val context = LocalContext.current.applicationContext

    when (val s = state) {
        is CallUiState.Ringing -> FadeIn { IncomingCall(s, onAnswer = { CarCalls.answer(context) }, onDecline = CarCalls::decline) }
        is CallUiState.Active -> if (InCallScreen.open) FadeIn { ActiveCall(s, context) }
        else -> {}
    }
    LaunchedEffect(state) { if (state !is CallUiState.Active) InCallScreen.open = false }
}

/** Fades its content in over a fifth of a second, so a call doesn't cut in on the screen. */
@Composable
private fun FadeIn(content: @Composable () -> Unit) {
    val alpha = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, androidx.compose.animation.core.tween(200)) }
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) { content() }
}

/** The caller's initial in a round badge: the nearest thing to a photo that a phone number has. */
@Composable
private fun CallerBadge(label: String, size: androidx.compose.ui.unit.Dp) {
    val initial = label.firstOrNull { it.isLetter() }?.uppercase()
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(initial, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        } else {
            Icon(Icons.Filled.Call, null, Modifier.size(size / 2), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun IncomingCall(s: CallUiState.Ringing, onAnswer: () -> Unit, onDecline: () -> Unit) {
    val short = LocalShortScreen.current
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = if (short) 12.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CallerBadge(s.caller.label, if (short) 72.dp else 112.dp)
            Spacer(Modifier.height(if (short) 8.dp else 16.dp))
            Text(
                stringResource(R.string.call_incoming),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                s.caller.label,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (s.caller.name != null && s.caller.number.isNotBlank()) {
                Text(s.caller.number, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(if (short) 16.dp else 48.dp))
            // Far apart, so one can't be hit for the other: red to refuse, green to answer.
            Row(horizontalArrangement = Arrangement.spacedBy(if (short) 96.dp else 160.dp)) {
                CallButton(Icons.Filled.Close, stringResource(R.string.call_decline), MaterialTheme.colorScheme.error, enabled = s.canDecline, onClick = onDecline)
                CallButton(Icons.Filled.Call, stringResource(R.string.call_answer), Color(0xFF2E9E5B), enabled = true, onClick = onAnswer)
            }
            if (!s.canDecline) {
                Spacer(Modifier.height(20.dp))
                Text(
                    stringResource(R.string.call_ringing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The call under way, full screen: who, for how long, and Mute and End as large as Answer was. */
@Composable
private fun ActiveCall(call: CallUiState.Active, context: android.content.Context) {
    val muted by CarCalls.muted.collectAsState()
    val elapsed by produceState(0L, call.since) {
        while (true) {
            value = (android.os.SystemClock.uptimeMillis() - call.since) / 1000
            delay(1000 - (android.os.SystemClock.uptimeMillis() - call.since) % 1000)
        }
    }
    val short = LocalShortScreen.current
    val label = call.caller?.label ?: stringResource(R.string.navbar_on_call)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Box(Modifier.fillMaxSize()) {
            GsIconButton(
                Icons.Filled.Close, stringResource(R.string.call_minimise), { InCallScreen.open = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp), size = 52.dp, iconSize = 28.dp, shape = CircleShape,
            )
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = if (short) 12.dp else 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CallerBadge(label, if (short) 72.dp else 112.dp)
                Spacer(Modifier.height(if (short) 8.dp else 16.dp))
                Text(label, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "%d:%02d".format(elapsed / 60, elapsed % 60),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(if (short) 16.dp else 48.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(if (short) 96.dp else 160.dp)) {
                    CallButton(
                        if (muted) MediaIcons.MicOff else MediaIcons.Mic,
                        stringResource(if (muted) R.string.navbar_unmute else R.string.navbar_mute),
                        if (muted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        enabled = true, content = if (muted) Color.White else MaterialTheme.colorScheme.onSurface,
                        onClick = CarCalls::toggleMute,
                    )
                    CallButton(MediaIcons.CallEnd, stringResource(R.string.navbar_end_call), MaterialTheme.colorScheme.error, enabled = true) { CarCalls.end(context) }
                }
            }
        }
    }
}

@Composable
private fun CallButton(
    icon: ImageVector, label: String, color: Color, enabled: Boolean,
    content: Color = Color.White, onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GsIconButton(
            icon, label, onClick,
            colors = GsColors(color, content),
            enabled = enabled,
            size = if (LocalShortScreen.current) 72.dp else 92.dp,
            iconSize = if (LocalShortScreen.current) 30.dp else 40.dp,
            shape = CircleShape,
        )
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
