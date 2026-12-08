package sk.couriermap.ui.courier

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import sk.couriermap.R
import sk.couriermap.model.Outcome
import sk.couriermap.model.Recipient
import sk.couriermap.model.Stop
import sk.couriermap.model.StopKind
import sk.couriermap.model.StopPrecision
import sk.couriermap.model.StopResult
import sk.couriermap.model.StopShipment
import sk.couriermap.ui.common.formatKg
import sk.couriermap.ui.common.formatShortDay
import sk.couriermap.ui.common.formatTime
import sk.couriermap.ui.theme.Corner
import sk.couriermap.ui.theme.CourierMapTheme

/** What the dispatcher needs about one stop: who, where, when, and how each shipment ended. */
@Composable
fun StopDetails(stop: Stop, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                listOfNotNull(
                    stringResource(if (stop.kind == StopKind.PICKUP) R.string.stop_pickup else R.string.stop_delivery),
                    stop.order?.let { stringResource(R.string.stop_order, it) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            ResultBadge(stop.result)
        }

        RecipientBlock(stop.recipient)

        val notes = listOfNotNull(
            stop.visitedAt?.let { stringResource(R.string.stop_visited, formatTime(it)) },
            stop.carriedFrom?.let { stringResource(R.string.stop_carried, formatShortDay(it)) },
            stop.kg?.takeIf { it > 0 }?.let { formatKg(it) },
            precisionText(stop),
        )
        if (notes.isNotEmpty()) {
            Text(
                notes.joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            pluralStringResource(R.plurals.shipments, stop.shipments.size, stop.shipments.size),
            style = MaterialTheme.typography.titleSmall,
        )
        stop.shipments.forEach { ShipmentRow(it) }
    }
}

@Composable
private fun RecipientBlock(recipient: Recipient) {
    val uriHandler = LocalUriHandler.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            recipient.name?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
            listOfNotNull(recipient.address, recipient.city).takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString(", "), style = MaterialTheme.typography.bodyLarge)
            }
            recipient.contact?.takeIf { it != recipient.name }?.let {
                Text(
                    stringResource(R.string.stop_contact, it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            listOfNotNull(recipient.phone, recipient.email).takeIf { it.isNotEmpty() }?.let {
                Text(
                    it.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        recipient.phone?.let { phone ->
            IconButton(onClick = { uriHandler.openUri("tel:${phone.filter { it.isDigit() || it == '+' }}") }) {
                Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.stop_call, phone))
            }
        }
    }
    recipient.note?.let {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = Corner.surface) {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp).fillMaxWidth())
        }
    }
}

@Composable
private fun ShipmentRow(shipment: StopShipment) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dot(outcomeColor(shipment.outcome))
            Text(shipment.number, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
            if (shipment.top) Flag(stringResource(R.string.shipment_top), Color(0xFFDC143C))
            if (shipment.overdue) Flag(stringResource(R.string.shipment_overdue), Color(0xFF7C3AED))
            shipment.at?.let {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Text(formatTime(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val pieces = shipment.packages.sumOf { it.pieces }
        val details = listOfNotNull(
            listOfNotNull(shipment.status, shipment.reason).takeIf { it.isNotEmpty() }?.joinToString(": "),
            pieces.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.packages, it, it) },
            shipment.kg?.takeIf { it > 0 }?.let { formatKg(it) },
        )
        if (details.isNotEmpty()) {
            Text(
                details.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 18.dp),
            )
        }
    }
}

@Composable
private fun ResultBadge(result: StopResult) {
    val color = resultColor(result)
    Surface(shape = Corner.control, color = color.copy(alpha = 0.14f), contentColor = color) {
        Text(
            stringResource(resultLabel(result)),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun Flag(label: String, color: Color) {
    Surface(shape = Corner.control, color = color.copy(alpha = 0.14f), contentColor = color) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
    }
}

@Composable
fun Dot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(10.dp).background(color, CircleShape))
}

@Composable
fun resultColor(result: StopResult): Color = with(CourierMapTheme.status) {
    when (result) {
        StopResult.DONE -> done
        StopResult.PARTIAL -> partial
        StopResult.FAILED -> failed
        StopResult.PENDING -> pending
    }
}

fun resultLabel(result: StopResult): Int = when (result) {
    StopResult.DONE -> R.string.result_done
    StopResult.PARTIAL -> R.string.result_partial
    StopResult.FAILED -> R.string.result_failed
    StopResult.PENDING -> R.string.result_pending
}

@Composable
private fun outcomeColor(outcome: Outcome): Color = with(CourierMapTheme.status) {
    when (outcome) {
        Outcome.DONE -> done
        Outcome.FAILED -> failed
        Outcome.PENDING -> pending
    }
}

@Composable
private fun precisionText(stop: Stop): String? {
    if (stop.gps == null || stop.precise) return null
    return stringResource(
        when (stop.precision) {
            StopPrecision.STREET -> R.string.stop_precision_street
            StopPrecision.MUNICIPALITY -> R.string.stop_precision_municipality
            else -> R.string.stop_precision_approx
        },
    )
}
