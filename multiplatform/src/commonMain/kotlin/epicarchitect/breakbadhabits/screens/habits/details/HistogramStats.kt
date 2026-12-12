package epicarchitect.breakbadhabits.screens.habits.details

internal data class HistogramStats(
    val maxValue: Float,
    val recordIndex: Int,
    val average: Double,
)

internal fun histogramStats(values: List<Float>): HistogramStats {
    var maxValue = 0f
    var recordIndex = 0
    var sum = 0.0
    values.forEachIndexed { index, value ->
        if (value > maxValue) {
            maxValue = value
            recordIndex = index
        }
        sum += value
    }
    return HistogramStats(
        maxValue = maxValue,
        recordIndex = recordIndex,
        average = sum / values.size,
    )
}
