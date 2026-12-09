package com.sreekar.metrofriend.stations

import java.time.DayOfWeek

enum class ServiceDay {
    WEEKDAY,
    SATURDAY,
    SUNDAY;

    companion object {
        fun of(day: DayOfWeek): ServiceDay = when (day) {
            DayOfWeek.SATURDAY -> SATURDAY
            DayOfWeek.SUNDAY -> SUNDAY
            else -> WEEKDAY
        }
    }
}

data class HeadwaySlot(val startMinute: Int, val endMinute: Int, val seconds: Int, val peak: Boolean)

data class FirstLastTrain(
    val line: MetroLine,
    val fromStationId: String,
    val towardsStationId: String,
    val firstMinute: Int,
    val lastMinute: Int,
)

object MetroTimetable {
    const val SERVICE_START_MINUTE = 6 * 60
    const val SERVICE_END_MINUTE = 23 * 60

    fun slots(line: MetroLine, day: ServiceDay): List<HeadwaySlot> = when (line) {
        MetroLine.GREEN -> listOf(slot("6:00", "23:00", "12:00"))
        MetroLine.RED -> when (day) {
            ServiceDay.WEEKDAY -> listOf(
                slot("6:00", "6:30", "10:00"),
                slot("6:30", "7:30", "7:00"),
                slot("7:30", "10:15", "4:24", peak = true),
                slot("10:15", "17:00", "4:52"),
                slot("17:00", "20:30", "4:30", peak = true),
                slot("20:30", "22:00", "6:10"),
                slot("22:00", "23:00", "10:00"),
            )
            ServiceDay.SATURDAY -> listOf(
                slot("6:00", "6:30", "10:00"),
                slot("6:30", "7:30", "7:00"),
                slot("7:30", "10:15", "4:30", peak = true),
                slot("10:15", "17:00", "5:30"),
                slot("17:00", "20:30", "4:30", peak = true),
                slot("20:30", "22:00", "6:10"),
                slot("22:00", "23:00", "10:00"),
            )
            ServiceDay.SUNDAY -> listOf(
                slot("6:00", "9:00", "10:10"),
                slot("9:00", "16:00", "6:05", peak = true),
                slot("16:00", "20:30", "5:25", peak = true),
                slot("20:30", "21:30", "8:00"),
                slot("21:30", "23:00", "10:10"),
            )
        }
        MetroLine.BLUE -> when (day) {
            ServiceDay.WEEKDAY -> listOf(
                slot("6:00", "7:00", "10:00"),
                slot("7:00", "8:00", "7:00"),
                slot("8:00", "8:30", "4:55", peak = true),
                slot("8:30", "9:00", "4:00", peak = true),
                slot("9:00", "11:30", "5:15", peak = true),
                slot("11:30", "17:00", "5:20"),
                slot("17:00", "18:00", "4:04", peak = true),
                slot("18:00", "19:00", "3:43", peak = true),
                slot("19:00", "20:30", "4:02", peak = true),
                slot("20:30", "22:00", "6:18"),
                slot("22:00", "23:00", "10:00"),
            )
            ServiceDay.SATURDAY -> listOf(
                slot("6:00", "7:00", "10:00"),
                slot("7:00", "8:00", "7:10"),
                slot("8:00", "11:30", "4:45", peak = true),
                slot("11:30", "17:00", "5:25"),
                slot("17:00", "20:30", "4:30", peak = true),
                slot("20:30", "22:00", "6:20"),
                slot("22:00", "23:00", "10:00"),
            )
            ServiceDay.SUNDAY -> listOf(
                slot("6:00", "9:00", "10:10"),
                slot("9:00", "20:30", "6:50", peak = true),
                slot("20:30", "21:30", "7:45"),
                slot("21:30", "23:00", "10:10"),
            )
        }
    }

    fun slotAt(line: MetroLine, day: ServiceDay, minuteOfDay: Int): HeadwaySlot? =
        slots(line, day).firstOrNull { minuteOfDay >= it.startMinute && minuteOfDay < it.endMinute }

    fun peakPeriods(line: MetroLine, day: ServiceDay): List<IntRange> {
        val result = mutableListOf<IntRange>()
        slots(line, day).filter { it.peak }.forEach { slot ->
            val last = result.lastOrNull()
            if (last != null && last.last == slot.startMinute) {
                result[result.lastIndex] = last.first..slot.endMinute
            } else {
                result += slot.startMinute..slot.endMinute
            }
        }
        return result
    }

    fun headwaySecondsAt(line: MetroLine, day: ServiceDay, minuteOfDay: Int): Int? =
        slots(line, day).firstOrNull { minuteOfDay >= it.startMinute && minuteOfDay < it.endMinute }?.seconds


    val firstLast: List<FirstLastTrain> = listOf(
        FirstLastTrain(MetroLine.RED, "miyapur", "l-b-nagar", time("6:00"), time("22:59")),
        FirstLastTrain(MetroLine.RED, "l-b-nagar", "miyapur", time("6:00"), time("22:59")),
        FirstLastTrain(MetroLine.RED, "mg-bus-station", "l-b-nagar", time("6:00"), time("23:47")),
        FirstLastTrain(MetroLine.RED, "mg-bus-station", "miyapur", time("6:03"), time("23:57")),
        FirstLastTrain(MetroLine.BLUE, "raidurg", "nagole", time("6:00"), time("22:58")),
        FirstLastTrain(MetroLine.BLUE, "nagole", "raidurg", time("6:00"), time("22:59")),
        FirstLastTrain(MetroLine.BLUE, "parade-grounds", "raidurg", time("6:06"), time("23:16")),
        FirstLastTrain(MetroLine.BLUE, "parade-grounds", "nagole", time("6:10"), time("23:31")),
        FirstLastTrain(MetroLine.GREEN, "mg-bus-station", "jbs", time("6:00"), time("23:47")),
    )

    private fun slot(start: String, end: String, headway: String, peak: Boolean = false): HeadwaySlot {
        val (minutes, seconds) = headway.split(":").map(String::toInt)
        return HeadwaySlot(time(start), time(end), minutes * 60 + seconds, peak)
    }

    private fun time(text: String): Int {
        val (hours, minutes) = text.split(":").map(String::toInt)
        return hours * 60 + minutes
    }
}
