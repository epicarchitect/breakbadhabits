package epicarchitect.breakbadhabits.datetime

import kotlin.time.Duration

private const val SECONDS_PER_MINUTE = 60
private const val MINUTES_PER_HOUR = 60
private const val HOURS_PER_DAY = 24

fun Duration.secondsPart() = inWholeSeconds % SECONDS_PER_MINUTE

fun Duration.minutesPart() = inWholeSeconds / SECONDS_PER_MINUTE % MINUTES_PER_HOUR

fun Duration.hoursPart() = inWholeSeconds / SECONDS_PER_MINUTE / MINUTES_PER_HOUR % HOURS_PER_DAY

fun Duration.daysPart() = inWholeSeconds / SECONDS_PER_MINUTE / MINUTES_PER_HOUR / HOURS_PER_DAY
