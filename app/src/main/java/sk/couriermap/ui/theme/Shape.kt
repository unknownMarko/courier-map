package sk.couriermap.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object Corner {
    val surface = RoundedCornerShape(4.dp)
    val control = RoundedCornerShape(2.dp)
}

internal val AppShapes = Shapes(
    extraSmall = Corner.control,
    small = Corner.control,
    medium = Corner.surface,
    large = Corner.surface,
    extraLarge = Corner.surface,
)
