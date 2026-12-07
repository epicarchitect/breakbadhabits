package epicarchitect.breakbadhabits.datetime

import kotlin.time.Duration

private const val SecondsPerMinute = 60
private const val MinutesPerHour = 60
private const val HoursPerDay = 24

fun Duration.secondsPart() = inWholeSeconds % SecondsPerMinute

fun Duration.minutesPart() = inWholeSeconds / SecondsPerMinute % MinutesPerHour

fun Duration.hoursPart() = inWholeSeconds / SecondsPerMinute / MinutesPerHour % HoursPerDay

fun Duration.daysPart() = inWholeSeconds / SecondsPerMinute / MinutesPerHour / HoursPerDay
