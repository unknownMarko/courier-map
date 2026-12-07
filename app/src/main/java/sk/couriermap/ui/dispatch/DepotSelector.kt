package sk.couriermap.ui.dispatch

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Depot
import sk.couriermap.ui.theme.Corner

@Composable
fun DepotSelector(
    depots: List<Depot>,
    depotId: Long?,
    depotName: String?,
    locked: Boolean,
    onSelect: (Long?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = depotName ?: stringResource(R.string.depot_all)

    Column {
        Text(
            stringResource(R.string.depot_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (locked) {
            Text(label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            Box {
                TextButton(
                    onClick = { open = true },
                    shape = Corner.control,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = stringResource(R.string.depot_choose))
                    }
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = Corner.surface) {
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
            }
        }
    }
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
