package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Session
import sk.couriermap.model.ThemeMode
import sk.couriermap.ui.theme.Corner

/** The room above and below the signed-in user's name and role. */
private val USER_SPACE = 16.dp

/** Lower than a menu row: logging out ends the session rather than being one of the menu's choices. */
private val LOGOUT_HEIGHT = 40.dp

/**
 * The signed-in dispatcher, from a round button over the map: who they are, the app's colours, and a
 * way to log out. Choosing colours leaves the menu open, so the change shows at once.
 */
@Composable
fun AccountMenu(
    session: Session?,
    theme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MapMenuButton(Icons.Outlined.Person, stringResource(R.string.account), modifier) { close ->
        session?.let {
            UserHeader(it)
            HorizontalDivider()
        }
        MenuCaption(stringResource(R.string.theme_label))
        ThemePicker(
            theme = theme,
            onSelect = onSelectTheme,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
        )
        // As much room above the logout row as the menu leaves below it.
        HorizontalDivider(Modifier.padding(bottom = MENU_EDGE))
        val danger = MaterialTheme.colorScheme.error
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_logout)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
            colors = MenuDefaults.itemColors(textColor = danger, leadingIconColor = danger),
            modifier = Modifier.height(LOGOUT_HEIGHT),
            onClick = {
                close()
                onLogout()
            },
        )
    }
}

/** The signed-in user and their role, in the menu's full text colour: the menu itself would draw it grey. */
@Composable
private fun UserHeader(session: Session) {
    val color = MaterialTheme.colorScheme.onSurface
    // The menu's own edge is part of the room above, so the header adds only the rest of it there.
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = USER_SPACE - MENU_EDGE, bottom = USER_SPACE)) {
        Text(session.name, style = MaterialTheme.typography.titleSmall, color = color)
        Text(
            session.role ?: session.email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ThemePicker(theme: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    val modes = ThemeMode.entries
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == theme,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size, baseShape = Corner.control),
                // The theme's own tint for the chosen segment is too faint to tell apart, dark ones above all.
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    activeContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                // The selected segment is filled; a check mark beside the label would not fit.
                icon = {},
                label = {
                    Text(
                        stringResource(
                            when (mode) {
                                ThemeMode.SYSTEM -> R.string.theme_system
                                ThemeMode.LIGHT -> R.string.theme_light
                                ThemeMode.DARK -> R.string.theme_dark
                            },
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
