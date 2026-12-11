package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Depot
import sk.couriermap.model.Session
import sk.couriermap.ui.theme.Corner

private val PILL = RoundedCornerShape(percent = 50)

/** Wide enough for depot names and the account to read comfortably, yet well short of the screen. */
private val MENU_WIDTH = 264.dp

/** The space a dropdown menu leaves above its first row and below its last. */
private val MENU_EDGE = 8.dp

/** The room above and below the signed-in user's name and email. */
private val USER_SPACE = 16.dp

/** Lower than a depot row: logging out ends the session rather than being one of the menu's choices. */
private val LOGOUT_HEIGHT = 40.dp

/**
 * The depot the dispatcher is looking at, as a pill floating over the map. Its menu switches depots
 * (unless the account is [locked] to its own) and holds the signed-in user with a way to log out.
 */
@Composable
fun DepotMenu(
    depots: List<Depot>,
    depotId: Long?,
    depotName: String?,
    locked: Boolean,
    session: Session?,
    onSelect: (Long?) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier) {
        Surface(shape = PILL, color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
            TextButton(
                onClick = { open = true },
                shape = PILL,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                contentPadding = PaddingValues(start = 14.dp, end = 8.dp),
            ) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    depotName ?: stringResource(R.string.depot_all),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp),
                )
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = if (locked) null else stringResource(R.string.depot_choose),
                )
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = Corner.surface,
            // Opens a little below the pill rather than flush against it.
            offset = DpOffset(x = 0.dp, y = MENU_EDGE),
            modifier = Modifier.width(MENU_WIDTH),
        ) {
            session?.let { UserHeader(it) }
            if (!locked) {
                HorizontalDivider()
                Caption(stringResource(R.string.depot_label))
                DepotItem(stringResource(R.string.depot_all), selected = depotId == null) {
                    open = false
                    onSelect(null)
                }
                depots.forEach { depot ->
                    DepotItem(depot.name, selected = depot.id == depotId) {
                        open = false
                        onSelect(depot.id)
                    }
                }
            }
            // As much room above the logout row as the menu leaves below it.
            HorizontalDivider(Modifier.padding(bottom = MENU_EDGE))
            val danger = MaterialTheme.colorScheme.error
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_logout)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                colors = MenuDefaults.itemColors(textColor = danger, leadingIconColor = danger),
                modifier = Modifier.height(LOGOUT_HEIGHT),
                onClick = {
                    open = false
                    onLogout()
                },
            )
        }
    }
}

/** The signed-in user, in the menu's full text colour: the menu itself would draw it grey. */
@Composable
private fun UserHeader(session: Session) {
    val color = MaterialTheme.colorScheme.onSurface
    // The menu's own edge is part of the room above, so the header adds only the rest of it there.
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = USER_SPACE - MENU_EDGE, bottom = USER_SPACE)) {
        Text(session.name, style = MaterialTheme.typography.titleSmall, color = color)
        Text(session.email, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun Caption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun DepotItem(label: String, selected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = onClick,
        trailingIcon = if (selected) {
            { Icon(Icons.Outlined.Check, contentDescription = null) }
        } else {
            null
        },
    )
}
