package io.github.kherio.drivesentinel.ui

import androidx.compose.ui.res.stringResource
import io.github.kherio.drivesentinel.R
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

/** Where Gearslip lives outside the app: the code and its documents. */
internal object GearslipLinks {
    const val SOURCE = "https://github.com/kherio/DriveSentinel"
    const val CARS = "$SOURCE/blob/main/CARS.md"
    const val PRIVACY = "$SOURCE/blob/main/PRIVACY.md"
    const val TRANSLATE = "https://hosted.weblate.org/engage/gearslip/"

    /** This version's release notes on GitHub; every release is tagged v plus its version name. */
    val RELEASE_NOTES = "$SOURCE/releases/tag/v${io.github.kherio.drivesentinel.BuildConfig.VERSION_NAME}"

    fun open(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** The About section's links: translations, the source code, and credits. */
@Composable
internal fun AboutLinkRows() {
    val context = LocalContext.current
    val arrow = @Composable {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    SettingsRow(
        stringResource(R.string.about_translate),
        Modifier.clickable { GearslipLinks.open(context, GearslipLinks.TRANSLATE) },
        subtitle = stringResource(R.string.about_translate_sub),
        icon = Icons.Filled.Edit,
        trailing = arrow,
    )
    SettingsDivider()
    SettingsRow(
        stringResource(R.string.about_source),
        Modifier.clickable { GearslipLinks.open(context, GearslipLinks.SOURCE) },
        subtitle = stringResource(R.string.about_source_sub),
        icon = Icons.Filled.Build,
        trailing = arrow,
    )
    SettingsDivider()
    SettingsRow(
        stringResource(R.string.privacy_policy),
        Modifier.clickable { GearslipLinks.open(context, GearslipLinks.PRIVACY) },
        subtitle = stringResource(R.string.privacy_policy_sub),
        icon = Icons.Filled.Lock,
        trailing = arrow,
    )
    SettingsDivider()
    SettingsRow(
        stringResource(R.string.about_voice_credits),
        subtitle = stringResource(R.string.about_voice_credits_sub),
        icon = Icons.Filled.Favorite,
    )
}
