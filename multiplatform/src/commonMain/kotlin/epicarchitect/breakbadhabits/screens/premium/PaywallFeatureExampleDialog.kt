package epicarchitect.breakbadhabits.screens.premium

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.format.Accuracy
import epicarchitect.breakbadhabits.format.formatted
import epicarchitect.breakbadhabits.habits.habitProgress
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.abstinence_chart_premium_description
import epicarchitect.breakbadhabits.resources.abstinence_chart_title
import epicarchitect.breakbadhabits.resources.habits_widget_banner_description
import epicarchitect.breakbadhabits.resources.habits_widget_preview_habit_smoking
import epicarchitect.breakbadhabits.resources.habits_widget_preview_habit_sweets
import epicarchitect.breakbadhabits.resources.paywall_feature_widget_title
import epicarchitect.breakbadhabits.resources.premium_offer_sample_data
import epicarchitect.breakbadhabits.resources.risk_map_description
import epicarchitect.breakbadhabits.resources.risk_map_title
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.WidgetPreviewSmokingDuration
import epicarchitect.breakbadhabits.screens.habits.widgets.creation.WidgetPreviewSweetsDuration
import epicarchitect.breakbadhabits.screens.offers.HistogramOfferValues
import epicarchitect.breakbadhabits.screens.offers.RiskMapOfferData
import epicarchitect.breakbadhabits.uikit.Dialog
import epicarchitect.breakbadhabits.uikit.HabitProgressBar
import epicarchitect.breakbadhabits.uikit.HistogramContent
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.RiskMapContent
import epicarchitect.breakbadhabits.uikit.titleResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

@Composable
internal fun PaywallFeatureExampleDialog(
    feature: PaywallFeature,
    onDismiss: () -> Unit,
) {
    val title = when (feature) {
        PaywallFeature.Histogram -> stringResource(Res.string.abstinence_chart_title)
        PaywallFeature.RiskMap -> stringResource(Res.string.risk_map_title)
        PaywallFeature.Widget -> stringResource(Res.string.paywall_feature_widget_title)
    }
    val description = when (feature) {
        PaywallFeature.Histogram -> stringResource(Res.string.abstinence_chart_premium_description)
        PaywallFeature.RiskMap -> stringResource(Res.string.risk_map_description)
        PaywallFeature.Widget -> stringResource(Res.string.habits_widget_banner_description)
    }
    Dialog(onDismiss = onDismiss) {
        PaywallDialogContent(
            title = title,
            message = description,
            loading = false,
            details = { PaywallFeatureSample(feature = feature) },
            onConfirm = onDismiss,
        )
    }
}

@Composable
private fun PaywallFeatureSample(feature: PaywallFeature) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Text(
            modifier = Modifier
                .align(Alignment.End)
                .padding(end = 12.dp, bottom = 4.dp),
            text = stringResource(Res.string.premium_offer_sample_data),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = scheme.outlineVariant,
                    shape = MaterialTheme.shapes.medium,
                ),
        ) {
            when (feature) {
                PaywallFeature.Histogram -> HistogramContent(
                    modifier = Modifier.padding(vertical = 12.dp),
                    values = HistogramOfferValues,
                    chartHeight = 140.dp,
                    summaryContainerColor = Color.Transparent,
                )

                PaywallFeature.RiskMap -> RiskMapContent(
                    modifier = Modifier.padding(12.dp),
                    riskMap = RiskMapOfferData,
                )

                PaywallFeature.Widget -> PaywallWidgetSample()
            }
        }
    }
}

@Composable
private fun PaywallWidgetSample() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        PaywallWidgetSampleHabit(
            name = stringResource(Res.string.habits_widget_preview_habit_smoking),
            duration = WidgetPreviewSmokingDuration,
        )
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            thickness = 1.dp,
        )
        PaywallWidgetSampleHabit(
            name = stringResource(Res.string.habits_widget_preview_habit_sweets),
            duration = WidgetPreviewSweetsDuration,
        )
    }
}

@Composable
private fun PaywallWidgetSampleHabit(
    name: String,
    duration: Duration,
) {
    val progress = habitProgress(duration)
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = duration.formatted(Accuracy.HOURS),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(progress.titleResource()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        HabitProgressBar(
            modifier = Modifier.fillMaxWidth(),
            progress = progress,
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallHistogramExampleDialogPreview() {
    PreviewTheme {
        PaywallFeatureExampleDialog(
            feature = PaywallFeature.Histogram,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallRiskMapExampleDialogPreview() {
    PreviewTheme {
        PaywallFeatureExampleDialog(
            feature = PaywallFeature.RiskMap,
            onDismiss = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun PaywallWidgetExampleDialogPreview() {
    PreviewTheme {
        PaywallFeatureExampleDialog(
            feature = PaywallFeature.Widget,
            onDismiss = {},
        )
    }
}
