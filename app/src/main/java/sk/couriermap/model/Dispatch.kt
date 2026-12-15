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

data class Recipient(
    val name: String?,
    val address: String?,
    val city: String?,
    val contact: String?,
    val phone: String?,
    val email: String?,
    val note: String?,
)

data class StopShipment(
    val number: String,
    val status: String?,
    val reason: String?,
    val outcome: Outcome,
    val at: Long?,
    val carriedFrom: LocalDate?,
    val top: Boolean,
    val overdue: Boolean,
    val kg: Double?,
    val pieces: Int,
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
)

data class LastPosition(val point: GeoPoint, val at: Long)
