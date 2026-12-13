package sk.couriermap.ui.dispatch

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import sk.couriermap.R
import sk.couriermap.model.Depot

/**
 * The depot the dispatcher is looking at, chosen from a round button over the map. An account [locked]
 * to its own depot sees only that one.
 */
@Composable
fun DepotMenu(
    depots: List<Depot>,
    depotId: Long?,
    depotName: String?,
    locked: Boolean,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    MapMenuButton(Icons.Outlined.LocationOn, stringResource(R.string.depot_choose), modifier) { close ->
        MenuCaption(stringResource(R.string.depot_label))
        if (locked) {
            DepotItem(depotName.orEmpty(), selected = true, onClick = close)
            return@MapMenuButton
        }
        DepotItem(stringResource(R.string.depot_all), selected = depotId == null) {
            close()
            onSelect(null)
        }
        depots.forEach { depot ->
            DepotItem(depot.name, selected = depot.id == depotId) {
                close()
                onSelect(depot.id)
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
