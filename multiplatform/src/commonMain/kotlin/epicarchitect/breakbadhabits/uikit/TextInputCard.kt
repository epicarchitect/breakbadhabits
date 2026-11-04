package epicarchitect.breakbadhabits.uikit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Stable
private val DefaultKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.Sentences,
    imeAction = ImeAction.Done
)


@Composable
fun TextInputCard(
    title: String,
    description: String,
    value: CharSequence,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    multiline: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions? = null,
    keyboardActions: KeyboardActions? = null,
    error: String? = null,
    readOnly: Boolean = false,
    prefixText: String? = null,
    suffixText: String? = null,
) {
    InputCard(
        modifier = modifier,
        title = title,
        description = description,
        error = error
    ) {
        val focusManager = LocalFocusManager.current

        val finalKeyboardOptions = keyboardOptions ?: DefaultKeyboardOptions
        val finalKeyboardActions = keyboardActions ?: remember {
            KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                }
            )
        }

        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth(),
            value = value.toString(),
            onValueChange = onValueChange,
            visualTransformation = visualTransformation,
            singleLine = multiline.not(),
            maxLines = maxLines,
            keyboardOptions = finalKeyboardOptions,
            keyboardActions = finalKeyboardActions,
            isError = error != null,
            readOnly = readOnly,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            prefix = prefixText?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            suffix = suffixText?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        )
    }
}

@Preview(widthDp = 360, heightDp = 250, name = "TextInputCard")
@Composable
private fun TextInputCardPreview() {
    var value by remember { mutableStateOf("Курение") }
    PreviewTheme {
        TextInputCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            title = "Название привычки",
            description = "Введите название",
            value = value,
            onValueChange = { value = it }
        )
    }
}
