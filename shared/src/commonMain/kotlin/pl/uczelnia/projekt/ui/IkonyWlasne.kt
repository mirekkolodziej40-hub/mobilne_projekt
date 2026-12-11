package pl.uczelnia.projekt.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Pusta gwiazdka (kontur) – w `material-icons-core` jest tylko pełna `Star`, a `StarBorder`
 * wymaga dużej biblioteki `material-icons-extended`. Ścieżka z ikony Material „star_border” (Apache 2.0).
 */
val GwiazdkaKontur: ImageVector by lazy {
    ImageVector.Builder(
        name = "GwiazdkaKontur",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M22,9.24l-7.19,-0.62L12,2L9.19,8.63L2,9.24l5.46,4.73L5.82,21L12,17.27L18.18,21l-1.63,-7.03L22,9.24z" +
                "M12,15.4l-3.76,2.27l1,-4.28l-3.32,-2.88l4.38,-0.38L12,6.1l1.71,4.04l4.38,0.38l-3.32,2.88l1,4.28L12,15.4z"
        ),
        fill = SolidColor(Color.Black)
    ).build()
}
