package io.github.kherio.drivesentinel.car

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons for DriveSentinel's own apps, drawn here: the core Material set has none that say these. */
internal object CarIcons {

    val Browser = line(
        "Browser",
        "M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0M3,12h18M12,3c3,3 3,15 0,18M12,3c-3,3 -3,15 0,18",
    )

    val ScreenSharing = line(
        "ScreenSharing",
        "M9,2h6a2,2 0 0 1 2,2v16a2,2 0 0 1 -2,2h-6a2,2 0 0 1 -2,-2v-16a2,2 0 0 1 2,-2zM11,18h2M2.5,9v6M21.5,9v6",
    )

    val Exit = line("Exit", "M14,4h5v16h-5M10,8l-4,4l4,4M6,12h10")

    private fun line(name: String, path: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()
}
