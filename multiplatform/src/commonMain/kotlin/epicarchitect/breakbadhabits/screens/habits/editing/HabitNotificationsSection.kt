package epicarchitect.breakbadhabits.screens.habits.editing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import epicarchitect.breakbadhabits.resources.Res
import epicarchitect.breakbadhabits.resources.habit_editing_notifications_description
import epicarchitect.breakbadhabits.resources.habit_editing_notifications_disabled
import epicarchitect.breakbadhabits.resources.habit_editing_notifications_open_settings
import epicarchitect.breakbadhabits.resources.habit_editing_notifications_title
import epicarchitect.breakbadhabits.uikit.PreviewTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HabitNotificationsSection(
    enabled: Boolean,
    canPostNotifications: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column {
                ListItem(
                    modifier = Modifier.toggleable(
                        value = enabled,
                        role = Role.Switch,
                        onValueChange = onEnabledChange,
                    ),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    content = {
                        Text(text = stringResource(Res.string.habit_editing_notifications_title))
                    },
                    supportingContent = {
                        Text(text = stringResource(Res.string.habit_editing_notifications_description))
                    },
                    trailingContent = {
                        Switch(
                            checked = enabled,
                            onCheckedChange = null,
                        )
                    },
                )
                if (enabled && canPostNotifications.not()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 56.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                    ListItem(
                        modifier = Modifier.clickable(onClick = onOpenNotificationSettings),
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        content = {
                            Text(
                                text = stringResource(Res.string.habit_editing_notifications_disabled),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        supportingContent = {
                            Text(text = stringResource(Res.string.habit_editing_notifications_open_settings))
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitNotificationsSectionPreview() {
    PreviewTheme {
        HabitNotificationsSection(
            enabled = true,
            canPostNotifications = true,
            onEnabledChange = {},
            onOpenNotificationSettings = {},
        )
    }
}

@Preview(locale = "en")
@Preview(locale = "ru")
@Composable
private fun HabitNotificationsSectionDisabledPreview() {
    PreviewTheme {
        HabitNotificationsSection(
            enabled = true,
            canPostNotifications = false,
            onEnabledChange = {},
            onOpenNotificationSettings = {},
        )
    }
}
