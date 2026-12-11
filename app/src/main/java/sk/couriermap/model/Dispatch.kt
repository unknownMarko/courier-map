package sk.couriermap.model

import java.time.LocalDate

data class GeoPoint(val lat: Double, val lng: Double)

data class Depot(val id: Long, val code: String?, val name: String, val center: GeoPoint?)

enum class RunType(val id: Int) {
    PICKUP(100),
    DELIVERY(200),
    ;

    companion object {
        fun of(id: Int): RunType? = entries.firstOrNull { it.id == id }
    }
}

data class Run(
    val id: Long,
    val number: String,
    val type: RunType,
    val statusId: Int,
    val driverId: Long,
    val driverName: String?,
    val km: Double,
    val day: LocalDate,
    val startAt: Long?,
    val endAt: Long?,
)

data class Courier(
    val id: Long,
    val name: String?,
    val km: Double,
    val runs: List<Run>,
    val colorIndex: Int,
)

enum class StopKind { DELIVERY, PICKUP }

enum class Outcome { DONE, FAILED, PENDING }

enum class StopResult { DONE, PARTIAL, FAILED, PENDING }

enum class StopPrecision { STREET, MUNICIPALITY, APPROX }

enum class StopMissing { QUEUED, NOT_FOUND, ERROR, NOT_GEOCODED, NO_COORDS }

data class Recipient(
    val name: String?,
    val address: String?,
    val city: String?,
    val contact: String?,
    val phone: String?,
    val email: String?,
    val note: String?,
)

data class StopPackage(
    val id: Long,
    val barcode: String?,
    val packing: String?,
    val pieces: Int,
    val kg: Double?,
)

data class StopShipment(
    val id: Long,
    val number: String,
    val status: String?,
    val reason: String?,
    val outcome: Outcome,
    val at: Long?,
    val carriedFrom: LocalDate?,
    val top: Boolean,
    val overdue: Boolean,
    val kg: Double?,
    val packages: List<StopPackage>,
    val recipient: Recipient,
)

data class Stop(
    val key: String,
    val kind: StopKind,
    val result: StopResult,
    val recipient: Recipient,
    val gps: GeoPoint?,
    val precise: Boolean,
    val precision: StopPrecision?,
    val missing: StopMissing?,
    val shipments: List<StopShipment>,
    val kg: Double?,
    val visitedAt: Long?,
    val carriedFrom: LocalDate?,
    val order: Int?,
)

data class Track(
    val courierId: Long,
    val segments: List<List<GeoPoint>>,
    val last: GeoPoint?,
    val lastAt: Long?,
    val points: Int,
)

/** Where a courier last reported from, and when. */
data class LastPosition(val point: GeoPoint, val at: Long)

data class StatusLogEntry(
    val id: Long,
    val at: Long?,
    val status: String?,
    val reason: String?,
    val note: String?,
    val by: String?,
)
