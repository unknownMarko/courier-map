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
import sk.couriermap.ui.common.currentLocale
import sk.couriermap.ui.theme.Corner

private val USER_SPACE = 16.dp

private val LOGOUT_HEIGHT = 40.dp

private val LANGUAGES = listOf("sk", "cs", "en")

@Composable
fun AccountMenu(
    session: Session?,
    theme: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MapMenuButton(Icons.Outlined.Person, stringResource(R.string.account), modifier) { close ->
        session?.let {
            UserHeader(it)
            HorizontalDivider()
        }
        MenuCaption(stringResource(R.string.theme_label))
        ChoicePicker(
            options = ThemeMode.entries,
            selected = theme,
            label = {
                stringResource(
                    when (it) {
                        ThemeMode.SYSTEM -> R.string.theme_system
                        ThemeMode.LIGHT -> R.string.theme_light
                        ThemeMode.DARK -> R.string.theme_dark
                    },
                )
            },
            onSelect = onSelectTheme,
        )
        MenuCaption(stringResource(R.string.language_label))
        ChoicePicker(
            options = LANGUAGES,
            selected = currentLocale().language.takeIf { it in LANGUAGES } ?: "en",
            label = { it.uppercase() },
            onSelect = onSelectLanguage,
        )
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

@Composable
private fun UserHeader(session: Session) {
    val color = MaterialTheme.colorScheme.onSurface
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
private fun <T> ChoicePicker(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
    ) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size, baseShape = Corner.control),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.inverseSurface,
                    activeContentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                icon = {},
                label = { Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
