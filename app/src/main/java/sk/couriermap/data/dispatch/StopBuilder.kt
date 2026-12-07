package sk.couriermap.data.dispatch

import sk.couriermap.data.remote.AddressDto
import sk.couriermap.data.remote.GeocodeDto
import sk.couriermap.data.remote.PackageDto
import sk.couriermap.data.remote.ShipmentDto
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.Outcome
import sk.couriermap.model.Recipient
import sk.couriermap.model.Stop
import sk.couriermap.model.StopKind
import sk.couriermap.model.StopMissing
import sk.couriermap.model.StopPackage
import sk.couriermap.model.StopPrecision
import sk.couriermap.model.StopResult
import sk.couriermap.model.StopShipment
import sk.couriermap.util.ApiTime
import java.text.Collator
import java.time.LocalDate
import java.util.Locale

object StopBuilder {
    private val DELIVERED = setOf(1200, 12001, 12002, 12003)
    private const val UNDELIVERED = 1100
    private const val COLLECTED = 300
    private const val NOT_COLLECTED = 400
    private const val OVERDUE_WORKDAYS = 2
    private const val ACTIVE_ADDRESS = 100

    private val addressType = mapOf(StopKind.DELIVERY to 200, StopKind.PICKUP to 100)
    private val precisionOf = mapOf(
        "regional.street" to StopPrecision.STREET,
        "regional.municipality" to StopPrecision.MUNICIPALITY,
    )
    private val missingOf = mapOf(
        100 to StopMissing.QUEUED,
        300 to StopMissing.NOT_FOUND,
        400 to StopMissing.ERROR,
    )

    fun outcomeOf(kind: StopKind, status: Int): Outcome = when (kind) {
        StopKind.DELIVERY -> when {
            status in DELIVERED -> Outcome.DONE
            status == UNDELIVERED -> Outcome.FAILED
            else -> Outcome.PENDING
        }
        StopKind.PICKUP -> when {
            status == NOT_COLLECTED -> Outcome.FAILED
            status >= COLLECTED -> Outcome.DONE
            else -> Outcome.PENDING
        }
    }

    fun resultOf(outcomes: List<Outcome>): StopResult {
        val done = outcomes.count { it == Outcome.DONE }
        return when {
            done == outcomes.size -> StopResult.DONE
            done > 0 -> StopResult.PARTIAL
            outcomes.any { it == Outcome.FAILED } -> StopResult.FAILED
            else -> StopResult.PENDING
        }
    }

    fun activeAddresses(kind: StopKind, shipment: ShipmentDto): List<AddressDto> =
        shipment.addresses.orEmpty().filter { it.typeId == addressType[kind] && it.statusId == ACTIVE_ADDRESS }

    fun weightOf(shipment: ShipmentDto): Double? {
        var kg: Double? = null
        for (p in shipment.packages.orEmpty()) {
            val pkg = packageKg(p) ?: continue
            kg = (kg ?: 0.0) + pkg
        }
        return kg
    }

    fun build(
        groups: Map<StopKind, List<ShipmentDto>>,
        geocodes: Map<Long, GeocodeDto>,
        firstDay: LocalDate,
        lastDay: LocalDate,
    ): List<Stop> {
        val stops = LinkedHashMap<String, MutableStop>()
        for ((kind, shipments) in groups) {
            val seen = HashSet<Long>()
            for (shipment in shipments) {
                if (!seen.add(shipment.id)) continue
                for (address in activeAddresses(kind, shipment)) {
                    val geo = address.geocodeId?.let { geocodes[it] }
                    val key = "${kind.name.lowercase()}:" + if (geo != null) {
                        "geo:${geo.id}"
                    } else {
                        "addr:${address.name}|${address.address}|${address.city}|${address.zip}"
                    }
                    val recipient = recipientOf(address)
                    val stop = stops.getOrPut(key) { newStop(key, kind, recipient, geo) }
                    weightOf(shipment)?.let { stop.kg = (stop.kg ?: 0.0) + it }
                    val carriedFrom = carriedFromOf(kind, shipment, firstDay)
                    val at = if (carriedFrom != null) null else visitAtOf(kind, shipment)
                    if (carriedFrom != null && (stop.carriedFrom == null || carriedFrom < stop.carriedFrom)) {
                        stop.carriedFrom = carriedFrom
                    }
                    if (at != null && (stop.visitedAt == null || at < stop.visitedAt!!)) stop.visitedAt = at
                    val outcome = outcomeOf(kind, shipment.statusId)
                    stop.shipments += StopShipment(
                        id = shipment.id,
                        number = shipment.number.orEmpty().trim(),
                        status = shipment.statusName.text(),
                        reason = shipment.reasonName.text(),
                        outcome = if (carriedFrom != null && outcome == Outcome.FAILED) Outcome.PENDING else outcome,
                        at = at,
                        carriedFrom = carriedFrom,
                        top = shipment.isTopCustomer == true,
                        overdue = isOverdue(shipment, ageDayOf(kind, shipment, firstDay, lastDay)),
                        kg = weightOf(shipment),
                        packages = shipment.packages.orEmpty().map {
                            StopPackage(
                                id = it.id,
                                barcode = it.barcode.text(),
                                packing = it.packingName.text(),
                                pieces = piecesOf(it),
                                kg = packageKg(it),
                            )
                        },
                        recipient = recipient,
                    )
                }
            }
        }

        val collator = Collator.getInstance(Locale.forLanguageTag("sk"))
        val byPlace = Comparator<MutableStop> { x, y ->
            collator.compare(x.recipient.city.orEmpty(), y.recipient.city.orEmpty()).takeIf { it != 0 }
                ?: collator.compare(x.recipient.address.orEmpty(), y.recipient.address.orEmpty())
        }
        val byVisit = Comparator<MutableStop> { x, y ->
            val xv = x.visitedAt
            val yv = y.visitedAt
            when {
                xv == null && yv == null -> byPlace.compare(x, y)
                xv == null -> 1
                yv == null -> -1
                else -> xv.compareTo(yv).takeIf { it != 0 } ?: byPlace.compare(x, y)
            }
        }
        var order = 0
        return stops.values.sortedWith(byVisit).map { s ->
            Stop(
                key = s.key,
                kind = s.kind,
                result = resultOf(s.shipments.map { it.outcome }),
                recipient = s.recipient,
                gps = s.gps,
                precise = s.precise,
                precision = s.precision,
                missing = s.missing,
                shipments = s.shipments.toList(),
                kg = s.kg,
                visitedAt = s.visitedAt,
                carriedFrom = s.carriedFrom,
                order = if (s.visitedAt == null) null else ++order,
            )
        }
    }

    private class MutableStop(
        val key: String,
        val kind: StopKind,
        val recipient: Recipient,
        val gps: GeoPoint?,
        val precise: Boolean,
        val precision: StopPrecision?,
        val missing: StopMissing?,
    ) {
        val shipments = mutableListOf<StopShipment>()
        var kg: Double? = null
        var visitedAt: Long? = null
        var carriedFrom: LocalDate? = null
    }

    private fun newStop(key: String, kind: StopKind, recipient: Recipient, geo: GeocodeDto?): MutableStop {
        val gps = if (geo?.lat != null && geo.lng != null) GeoPoint(geo.lat, geo.lng) else null
        return MutableStop(
            key = key,
            kind = kind,
            recipient = recipient,
            gps = gps,
            precise = geo?.type == "regional.address",
            precision = if (gps != null && geo?.type != "regional.address") {
                precisionOf[geo?.type] ?: StopPrecision.APPROX
            } else {
                null
            },
            missing = when {
                gps != null -> null
                geo == null -> StopMissing.NOT_GEOCODED
                else -> missingOf[geo.statusId] ?: StopMissing.NO_COORDS
            },
        )
    }

    private fun isVisitStatus(kind: StopKind, status: Int) = when (kind) {
        StopKind.DELIVERY -> status in DELIVERED || status == UNDELIVERED
        StopKind.PICKUP -> status == COLLECTED || status == NOT_COLLECTED
    }

    private fun visitAtOf(kind: StopKind, shipment: ShipmentDto): Long? {
        if (shipment.statusUpdatedAt == null || !isVisitStatus(kind, shipment.statusId)) return null
        return ApiTime.millisOf(shipment.statusUpdatedAt)?.let { (it / 1000) * 1000 }
    }

    private fun carriedFromOf(kind: StopKind, shipment: ShipmentDto, day: LocalDate): LocalDate? {
        if (!isVisitStatus(kind, shipment.statusId)) return null
        val statusDay = ApiTime.dayOf(shipment.statusUpdatedAt) ?: return null
        return statusDay.takeIf { it < day }
    }

    private fun ageDayOf(kind: StopKind, shipment: ShipmentDto, first: LocalDate, last: LocalDate): LocalDate {
        val visited = if (isVisitStatus(kind, shipment.statusId)) ApiTime.dayOf(shipment.statusUpdatedAt) else null
        return when {
            visited == null || visited > last -> last
            visited < first -> first
            else -> visited
        }
    }

    private fun isOverdue(shipment: ShipmentDto, day: LocalDate): Boolean {
        val created = ApiTime.dayOf(shipment.createdAt) ?: return false
        return ApiTime.workdaysBetween(created, day) > OVERDUE_WORKDAYS
    }

    private fun piecesOf(p: PackageDto): Int = maxOf(1, p.quantity?.toInt() ?: 1)

    private fun packageKg(p: PackageDto): Double? = p.weight?.takeIf { it.isFinite() }?.let { it * piecesOf(p) }

    private fun recipientOf(a: AddressDto) = Recipient(
        name = a.name.text(),
        address = a.address.text(),
        city = a.city.text(),
        contact = a.contactName.text(),
        phone = a.phone.text(),
        email = a.email.text(),
        note = a.note.text(),
    )

    private fun String?.text(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
