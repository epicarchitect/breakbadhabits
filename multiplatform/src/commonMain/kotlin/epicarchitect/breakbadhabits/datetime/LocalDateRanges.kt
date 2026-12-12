package epicarchitect.breakbadhabits.datetime

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

fun List<ClosedRange<LocalDate>>.toDateSet(): Set<LocalDate> = buildSet {
    this@toDateSet.forEach { range ->
        var date = range.start
        while (date <= range.endInclusive) {
            add(date)
            date = date.plus(value = 1, unit = DateTimeUnit.DAY)
        }
    }
}
