package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Depot
import sk.couriermap.model.Session
import sk.couriermap.ui.theme.Corner

/**
 * The depot the dispatcher is looking at, on the right of the top bar. Its menu switches depots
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
) {
    var open by remember { mutableStateOf(false) }

    Box {
        TextButton(
            onClick = { open = true },
            shape = Corner.control,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Icon(Icons.Outlined.Warehouse, contentDescription = null, modifier = Modifier.size(18.dp))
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
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = Corner.surface) {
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
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_logout)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                onClick = {
                    open = false
                    onLogout()
                },
            )
        }
    }
}

@Composable
private fun UserHeader(session: Session) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(session.name, style = MaterialTheme.typography.titleSmall)
        Text(
            session.email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
