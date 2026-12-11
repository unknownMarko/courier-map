package sk.couriermap.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Slightly rounded corners: controls such as fields and buttons, and the larger surfaces around them. */
object Corner {
    val surface = RoundedCornerShape(12.dp)
    val control = RoundedCornerShape(8.dp)
}

internal val AppShapes = Shapes(
    extraSmall = Corner.control,
    small = Corner.control,
    medium = Corner.surface,
    large = Corner.surface,
    extraLarge = Corner.surface,
)
