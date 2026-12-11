package sk.couriermap.data.dispatch

import sk.couriermap.data.remote.TrackingDto
import sk.couriermap.model.GeoPoint
import sk.couriermap.model.LastPosition
import sk.couriermap.model.Track
import sk.couriermap.util.ApiTime
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object TrackBuilder {
    private const val GAP_MS = 10 * 60_000L
    private const val MAX_SPEED_KMH = 150.0
    private const val BREAK_MIN_KM = 0.5
    private const val MAX_STEP_KM = 3.0
    private const val SPIKE_MAX_MS = 3 * 60_000L

    private data class Fix(val at: GeoPoint, val t: Long)

    fun kmBetween(a: GeoPoint, b: GeoPoint): Double {
        val rad = Math.PI / 180
        val h = sin((b.lat - a.lat) * rad / 2).let { it * it } +
            cos(a.lat * rad) * cos(b.lat * rad) * sin((b.lng - a.lng) * rad / 2).let { it * it }
        return 12_742 * asin(sqrt(h))
    }

    fun build(courierId: Long, rows: List<TrackingDto>): Track? {
        val fixes = rows.mapNotNull(::fixOf).sortedBy { it.t }
        if (fixes.isEmpty()) return null

        val kept = withoutSpikes(fixes)
        val segments = mutableListOf<MutableList<GeoPoint>>()
        kept.forEachIndexed { i, fix ->
            val prev = kept.getOrNull(i - 1)
            if (prev != null && !isBreak(prev, fix)) segments.last() += fix.at else segments += mutableListOf(fix.at)
        }
        return Track(
            courierId = courierId,
            segments = segments.map { if (it.size >= 2) it else listOf(it[0], it[0]) },
            last = kept.last().at,
            lastAt = kept.last().t,
            points = fixes.size,
        )
    }

    /** The newest usable fix among [rows], or null when none has both coordinates and a time. */
    fun latest(rows: List<TrackingDto>): LastPosition? =
        rows.mapNotNull(::fixOf).maxByOrNull { it.t }?.let { LastPosition(it.at, it.t) }

    private fun fixOf(row: TrackingDto): Fix? {
        val lat = row.lat ?: return null
        val lng = row.lng ?: return null
        if (lat == 0.0 && lng == 0.0) return null
        val t = ApiTime.millisOf(row.createdAt) ?: return null
        return Fix(GeoPoint(lat, lng), t)
    }

    private fun isJump(a: Fix, b: Fix, km: Double = kmBetween(a.at, b.at)) =
        km >= BREAK_MIN_KM && (b.t <= a.t || km * 3_600_000 / (b.t - a.t) > MAX_SPEED_KMH)

    private fun isBreak(a: Fix, b: Fix): Boolean {
        val km = kmBetween(a.at, b.at)
        return km > MAX_STEP_KM || isJump(a, b, km) || (km >= BREAK_MIN_KM && b.t - a.t > GAP_MS)
    }

    private fun spikeEnd(fixes: List<Fix>, from: Fix, i: Int): Int {
        var k = i + 1
        while (k < fixes.size && fixes[k].t - from.t <= SPIKE_MAX_MS) {
            if (!isJump(from, fixes[k])) return if (isJump(fixes[k - 1], fixes[k])) k else -1
            k++
        }
        return -1
    }

    private fun withoutSpikes(fixes: List<Fix>): List<Fix> {
        val kept = mutableListOf<Fix>()
        var i = 0
        while (i < fixes.size) {
            val prev = kept.lastOrNull()
            val end = if (prev != null && isJump(prev, fixes[i])) spikeEnd(fixes, prev, i) else -1
            if (end == -1) {
                kept += fixes[i]
                i++
            } else {
                i = end
            }
        }
        return kept
    }
}
