package io.github.kherio.drivesentinel.car

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.kherio.drivesentinel.R
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * What Home shows while no map is running: a greeting for the time of day, the clock and date,
 * the weather, and the two places one tap away, with [actions] (bring the map back, open the apps)
 * underneath. A screen with something to say beats one with a gap in it.
 */
@Composable
internal fun HomeWelcome(frame: CarEnvironment.Frame, actions: @Composable () -> Unit) {
    val context = LocalContext.current
    val now by rememberNow()
    val weather by Weather.state.collectAsState()
    LaunchedEffect(Unit) { Weather.refresh(context) }
    val data = (weather as? WeatherState.Ready)?.data
    val short = LocalShortScreen.current
    val scheme = MaterialTheme.colorScheme
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 6..11 -> R.string.welcome_morning
        in 12..19 -> R.string.welcome_afternoon
        else -> R.string.welcome_evening
    }
    val fade = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, androidx.compose.animation.core.tween(300)) }
    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.padding(horizontal = 24.dp, vertical = if (short) 8.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (short) 6.dp else 10.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(greeting), style = MaterialTheme.typography.titleLarge, color = scheme.primary, fontWeight = FontWeight.SemiBold)
        Text(
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(now)),
            style = if (short) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now)).replaceFirstChar { it.titlecase() },
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            data?.let { w ->
                Spacer(Modifier.width(14.dp))
                WeatherIcon(w.code, w.isDay, size = 30.dp)
                Spacer(Modifier.width(4.dp))
                Text("${w.temp}°", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        if (!short) Spacer(Modifier.height(8.dp))
        PanelPlaces(frame, Modifier.width(if (short) 360.dp else 420.dp))
        ParkingCard(frame, Modifier.width(if (short) 360.dp else 420.dp))
        if (!short) Spacer(Modifier.height(4.dp))
        actions()
    }
}
