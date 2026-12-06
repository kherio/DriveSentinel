package io.github.kherio.drivesentinel.car.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Where the car screen takes its colours from. */
enum class CarPalette { DRIVESENTINEL, PHONE }

/**
 * DriveSentinel's own blue, in a light scheme for the day and a dark one for the night. Cards are
 * white on a pale grey by day and grey-blue on near black by night, so they stand off the
 * background without borders or shadows, which the car's video stream smears.
 */
object DriveColors {

    val light: ColorScheme = lightColorScheme(
        primary = Color(0xFF0B67A3),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFB9DDF5),
        onPrimaryContainer = Color(0xFF06283F),
        secondary = Color(0xFF0B67A3),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD6EEFC),
        onSecondaryContainer = Color(0xFF06283F),
        tertiary = Color(0xFF0B67A3),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD6EEFC),
        onTertiaryContainer = Color(0xFF06283F),
        background = Color(0xFFE9EDF0),
        onBackground = Color(0xFF101B24),
        surface = Color(0xFFE9EDF0),
        onSurface = Color(0xFF101B24),
        surfaceVariant = Color(0xFFE1E7EC),
        onSurfaceVariant = Color(0xFF42525F),
        surfaceDim = Color(0xFFDDE3E8),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFFFFFFF),
        surfaceContainerHighest = Color(0xFFDCE4EA),
        outline = Color(0xFF71808C),
        outlineVariant = Color(0xFFC9D3DB),
    )

    val dark: ColorScheme = darkColorScheme(
        primary = Color(0xFF6CCBFF),
        onPrimary = Color(0xFF04202F),
        primaryContainer = Color(0xFF0E4B6E),
        onPrimaryContainer = Color(0xFFD6EEFC),
        secondary = Color(0xFF6CCBFF),
        onSecondary = Color(0xFF04202F),
        secondaryContainer = Color(0xFF203447),
        onSecondaryContainer = Color(0xFFD6EEFC),
        tertiary = Color(0xFF6CCBFF),
        onTertiary = Color(0xFF04202F),
        tertiaryContainer = Color(0xFF203447),
        onTertiaryContainer = Color(0xFFD6EEFC),
        background = Color(0xFF0A0E13),
        onBackground = Color(0xFFF2F6FA),
        surface = Color(0xFF0A0E13),
        onSurface = Color(0xFFF2F6FA),
        surfaceVariant = Color(0xFF263546),
        onSurfaceVariant = Color(0xFFA9B7C6),
        surfaceDim = Color(0xFF0A0E13),
        surfaceBright = Color(0xFF2E3F52),
        surfaceContainerLowest = Color(0xFF05080B),
        surfaceContainerLow = Color(0xFF121922),
        surfaceContainer = Color(0xFF18212C),
        surfaceContainerHigh = Color(0xFF1D2834),
        surfaceContainerHighest = Color(0xFF263546),
        outline = Color(0xFF7D8C9B),
        outlineVariant = Color(0xFF34465A),
    )

    fun scheme(dark: Boolean): ColorScheme = if (dark) this.dark else light
}
