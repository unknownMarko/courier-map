package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import sk.couriermap.ui.theme.Corner

/** Low enough not to crowd the map, as tall as the courier map's fit button. */
private val BUTTON_SIZE = 40.dp

/** Wide enough for depot names and the account to read comfortably, yet well short of the screen. */
private val MENU_WIDTH = 264.dp

/** The space a dropdown menu leaves above its first row and below its last. */
internal val MENU_EDGE = 8.dp

/**
 * A round button floating over the map that opens a menu under it. [content] gets a way to close the
 * menu, for the rows that are done once chosen.
 */
@Composable
fun MapMenuButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    // The touch target is taller than the button and centred on it, and the menu hangs from the target.
    val touchOverhang = (LocalMinimumInteractiveComponentSize.current - BUTTON_SIZE).coerceAtLeast(0.dp) / 2

    Box(modifier) {
        Surface(
            onClick = { open = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 3.dp,
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(BUTTON_SIZE)) {
                Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(22.dp))
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = Corner.surface,
            // Opens a little below the button rather than flush against it.
            offset = DpOffset(x = 0.dp, y = MENU_EDGE - touchOverhang),
            modifier = Modifier.width(MENU_WIDTH),
        ) {
            content { open = false }
        }
    }
}

/** A small grey heading over a group of the menu's rows. */
@Composable
fun MenuCaption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}
