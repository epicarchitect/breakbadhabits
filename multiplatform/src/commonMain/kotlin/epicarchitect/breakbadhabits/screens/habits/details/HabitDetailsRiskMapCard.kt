package epicarchitect.breakbadhabits.screens.habits.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.risk_map_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import epicarchitect.breakbadhabits.uikit.RiskMapContent
import epicarchitect.breakbadhabits.uikit.RiskMapData
import org.jetbrains.compose.resources.stringResource

@Composable
fun HabitDetailsRiskMapCard(
    riskMap: RiskMapData,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.risk_map_title),
                style = MaterialTheme.typography.titleMedium,
            )

            Spacer(Modifier.height(16.dp))
            RiskMapContent(riskMap = riskMap)
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitDetailsRiskMapCardPreview() {
    PreviewTheme {
        HabitDetailsRiskMapCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            riskMap = previewHabitState().riskMap!!,
        )
    }
}
