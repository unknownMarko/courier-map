package sk.couriermap.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object ApiTime {
    val zone: ZoneId = ZoneId.of("Europe/Bratislava")

    private val wallClock = Regex("^(\\d{4}-\\d{2}-\\d{2})[T ](\\d{2}:\\d{2}:\\d{2})")
    private val offset = Regex("[+-]\\d{2}:?\\d{2}$|Z$")
    private val wireFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun today(): LocalDate = LocalDate.now(zone)

    fun lastWorkday(): LocalDate {
        val day = today()
        return when (day.dayOfWeek) {
            DayOfWeek.SATURDAY -> day.minusDays(1)
            DayOfWeek.SUNDAY -> day.minusDays(2)
            else -> day
        }
    }

    fun dayOf(value: String?): LocalDate? =
        value?.let { wallClock.find(it) }?.groupValues?.get(1)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun millisOf(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        if (offset.containsMatchIn(value)) {
            return runCatching { OffsetDateTime.parse(value.replace(' ', 'T')).toInstant().toEpochMilli() }.getOrNull()
        }
        val match = wallClock.find(value) ?: return null
        return runCatching {
            LocalDateTime.parse("${match.groupValues[1]}T${match.groupValues[2]}").atZone(zone).toInstant().toEpochMilli()
        }.getOrNull()
    }

    fun wire(dateTime: LocalDateTime): String = dateTime.format(wireFormat)

    fun startOf(day: LocalDate): String = "$day 00:00:00"

    fun endOf(day: LocalDate): String = "$day 23:59:59"

    fun workdaysBetween(from: LocalDate, to: LocalDate): Int {
        if (!to.isAfter(from)) return 0
        val days = ChronoUnit.DAYS.between(from, to)
        val weeks = days / 7
        var count = (weeks * 5).toInt()
        var day = from.plusDays(weeks * 7)
        while (day.isBefore(to)) {
            if (day.dayOfWeek != DayOfWeek.SATURDAY && day.dayOfWeek != DayOfWeek.SUNDAY) count++
            day = day.plusDays(1)
        }
        return count
    }
}
