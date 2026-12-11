package sk.couriermap.data.dispatch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import sk.couriermap.data.remote.DepotDto
import sk.couriermap.data.remote.ApiException
import sk.couriermap.data.remote.ApiSource
import sk.couriermap.data.remote.GeocodeDto
import sk.couriermap.data.remote.RunDto
import sk.couriermap.data.remote.ShipmentDto
import sk.couriermap.data.remote.StatusLogDto
import sk.couriermap.data.remote.TrackingDto
import sk.couriermap.model.Courier
import sk.couriermap.model.Depot
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.LastPosition
import sk.couriermap.model.Run
import sk.couriermap.model.RunType
import sk.couriermap.model.StatusLogEntry
import sk.couriermap.model.Stop
import sk.couriermap.model.StopKind
import sk.couriermap.model.Track
import sk.couriermap.util.ApiTime
import java.text.Normalizer
import java.time.LocalDate

class DispatchRepository(private val source: ApiSource) {
    private val depotCache = TtlCache<Unit, List<Depot>>(limit = 1)
    private val runCache = TtlCache<Pair<LocalDate, Long?>, List<Run>>()
    private val stopCache = TtlCache<Pair<Long, LocalDate>, List<Stop>>()
    private val trackCache = TtlCache<Pair<Long, LocalDate>, Track?>()
    private val statusLogCache = TtlCache<Long, List<StatusLogEntry>?>()

    suspend fun depots(force: Boolean = false): List<Depot> = depotCache.get(Unit, force, { TtlCache.FOREVER }) {
        source.list("/api/depots", DepotDto.serializer()) { depots() }
            .map { Depot(it.id, it.code.text(), it.name.text() ?: "Depo ${it.id}", null) }
            .filter(::isRegional)
            .map { it.copy(center = depotCenter(it.name, it.code)) }
            .sortedBy { it.name }
    }

    suspend fun runs(day: LocalDate, depotId: Long?, force: Boolean = false): List<Run> =
        runCache.get(day to depotId, force, { settledTtl(day, it) }) {
            source.list("/api/transports", RunDto.serializer()) {
                transports(
                    from = day.toString(),
                    to = day.toString(),
                    types = "${RunType.PICKUP.id},${RunType.DELIVERY.id}",
                    depotId = depotId,
                )
            }.mapNotNull(::runOf).filter { !it.number.contains(DELETED_RUN_MARKER) }
        }

    fun couriersOf(runs: List<Run>): List<Courier> {
        val colorIndex = runs.map { it.driverId }.distinct().sorted().withIndex().associate { it.value to it.index }
        return runs.groupBy { it.driverId }
            .map { (id, own) ->
                Courier(
                    id = id,
                    name = own.firstNotNullOfOrNull { it.driverName },
                    km = own.sumOf { it.km },
                    runs = own.sortedBy { it.startAt ?: Long.MAX_VALUE },
                    colorIndex = colorIndex.getValue(id),
                )
            }
            .sortedByDescending { it.km }
    }

    suspend fun stops(courierId: Long, day: LocalDate, runs: List<Run>, force: Boolean = false): List<Stop> =
        stopCache.get(courierId to day, force, { settledTtl(day, runs) }) {
            withContext(Dispatchers.Default) { loadStops(runs) }
        }

    suspend fun cachedStops(courierId: Long, day: LocalDate): List<Stop>? = stopCache.peek(courierId to day)

    suspend fun track(courierId: Long, day: LocalDate, force: Boolean = false): Track? =
        trackCache.get(courierId to day, force, { if (day < ApiTime.today()) TtlCache.FOREVER else OPEN_DAY_TTL_MS }) {
            val rows = source.list("/api/drivers-trackings", TrackingDto.serializer()) {
                trackings(courierId, ApiTime.trackingWire(ApiTime.startMillis(day)), ApiTime.trackingWire(ApiTime.endMillis(day)))
            }
            withContext(Dispatchers.Default) { TrackBuilder.build(courierId, rows) }
        }

    /** The courier's last position on [day], from the day's whole track. */
    suspend fun lastPosition(courierId: Long, day: LocalDate, force: Boolean = false): LastPosition? =
        track(courierId, day, force)?.let { track ->
            val point = track.last ?: return@let null
            val at = track.lastAt ?: return@let null
            LastPosition(point, at)
        }

    /**
     * The courier's newest position on [day] from [after] on, or null when nothing came in. It fetches
     * only those rows, so a live refresh does not download the whole day again.
     */
    suspend fun positionSince(courierId: Long, day: LocalDate, after: Long): LastPosition? {
        val rows = source.list("/api/drivers-trackings", TrackingDto.serializer()) {
            trackings(courierId, ApiTime.trackingWire(after), ApiTime.trackingWire(ApiTime.endMillis(day)))
        }
        return TrackBuilder.latest(rows)
    }

    suspend fun statusLog(shipmentId: Long, force: Boolean = false): List<StatusLogEntry>? =
        statusLogCache.get(shipmentId, force, { STATUS_LOG_TTL_MS }) {
            try {
                source.list("/api/shipments/$shipmentId/status-log", StatusLogDto.serializer()) {
                    statusLog(shipmentId)
                }.map {
                    val by = it.createdByName.text()
                    StatusLogEntry(
                        id = it.id,
                        at = ApiTime.millisOf(it.createdAt),
                        status = it.statusName.text(),
                        reason = it.reasonName.text(),
                        note = it.note.text(),
                        by = by?.takeUnless { name -> name.equals("admin", ignoreCase = true) },
                    )
                }
            } catch (e: ApiException.Forbidden) {
                null
            }
        }

    suspend fun clear() {
        runCache.clear()
        stopCache.clear()
        trackCache.clear()
        statusLogCache.clear()
    }

    private suspend fun loadStops(runs: List<Run>): List<Stop> = coroutineScope {
        val groups = listOf(StopKind.DELIVERY to RunType.DELIVERY, StopKind.PICKUP to RunType.PICKUP)
            .map { (kind, type) ->
                async {
                    val ofType = runs.filter { it.type == type }
                    kind to if (ofType.isEmpty()) emptyList() else shipmentsOf(ofType)
                }
            }
            .awaitAll()
            .toMap()

        val geoIds = groups.flatMap { (kind, shipments) ->
            shipments.flatMap { s -> StopBuilder.activeAddresses(kind, s).mapNotNull { it.geocodeId } }
        }.distinct()
        val geocodes = geoIds.chunked(GEOCODE_CHUNK)
            .map { chunk ->
                async {
                    source.list("/api/addresses-geocodes", GeocodeDto.serializer()) {
                        geocodes(chunk.joinToString(","))
                    }
                }
            }
            .awaitAll()
            .flatten()
            .associateBy { it.id }

        val days = runs.map { it.day }.sorted()
        val today = ApiTime.today()
        StopBuilder.build(groups, geocodes, days.firstOrNull() ?: today, days.lastOrNull() ?: today)
    }

    private suspend fun shipmentsOf(runs: List<Run>): List<ShipmentDto> =
        runs.map { it.id }.sorted().chunked(SHIPMENT_CHUNK).flatMap { chunk ->
            source.list("/api/shipments", ShipmentDto.serializer()) {
                shipments(chunk.joinToString(","), "addresses,packages")
            }
        }

    private fun runOf(dto: RunDto): Run? {
        val type = RunType.of(dto.typeId) ?: return null
        val day = ApiTime.dayOf(dto.rideStartAt) ?: return null
        return Run(
            id = dto.id,
            number = dto.number.orEmpty().trim(),
            type = type,
            statusId = dto.statusId,
            driverId = dto.driverId,
            driverName = dto.driverName.text(),
            km = dto.distance ?: 0.0,
            day = day,
            startAt = ApiTime.millisOf(dto.rideStartAt),
            endAt = ApiTime.millisOf(dto.rideEndAt),
        )
    }

    private fun settledTtl(day: LocalDate, runs: List<Run>): Long = when {
        day >= ApiTime.today() -> OPEN_DAY_TTL_MS
        runs.all { it.statusId == RUN_CLOSED } -> TtlCache.FOREVER
        else -> UNSETTLED_TTL_MS
    }

    private fun isRegional(depot: Depot): Boolean =
        depot.code?.trim()?.uppercase() !in setOf("-", "CZ") &&
            !Regex("centrala|ceska republika").containsMatchIn(plain(depot.name))

    /** Where a depot is, found by its code or name; null for a depot the table does not list. */
    fun depotCenter(name: String, code: String? = null): GeoPoint? =
        DEPOT_LOCATIONS.firstOrNull { (knownCode, knownName, _) ->
            knownCode == code || plain(name).contains(plain(knownName))
        }?.third

    private fun plain(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()

    private fun String?.text(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private companion object {
        const val OPEN_DAY_TTL_MS = 20_000L
        const val UNSETTLED_TTL_MS = 5 * 60_000L
        const val STATUS_LOG_TTL_MS = 60_000L
        const val RUN_CLOSED = 900
        const val SHIPMENT_CHUNK = 200
        const val GEOCODE_CHUNK = 500
        const val DELETED_RUN_MARKER = "X!@!X"

        val DEPOT_LOCATIONS = listOf(
            Triple("BA", "Bratislava", GeoPoint(48.186293, 17.151225)),
            Triple("BB", "Banská Bystrica", GeoPoint(48.733817, 19.161149)),
            Triple("MT", "Martin", GeoPoint(49.066633, 18.907719)),
            Triple("NR", "Nitra", GeoPoint(48.26952, 18.08479)),
            Triple("PO", "Prešov", GeoPoint(48.881877, 21.248499)),
            Triple("PP", "Poprad", GeoPoint(49.050384, 20.318294)),
            Triple("TN", "Trenčín", GeoPoint(48.88737, 18.002667)),
        )
    }
}
