package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dialog(modifier: Modifier = Modifier, onDismiss: () -> Unit = {}, content: @Composable () -> Unit) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = modifier
                .wrapContentWidth()
                .wrapContentHeight(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = content,
        )
    }
}

@Preview(widthDp = 360, heightDp = 220, name = "Dialog")
@Composable
private fun DialogPreview() {
    PreviewTheme {
        Dialog {
            Column(Modifier.padding(20.dp)) {
                Text("Удалить привычку?")
                Text("Это действие нельзя отменить.")
            }
        }
    }
}
