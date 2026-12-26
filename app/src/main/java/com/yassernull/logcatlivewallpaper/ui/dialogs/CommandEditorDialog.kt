/*
 * Shows the dialog for editing the logcat command with quick presets.
 */
package com.yassernull.logcatlivewallpaper.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yassernull.logcatlivewallpaper.R
import com.yassernull.logcatlivewallpaper.core.Preferences

private val commandPresets = listOf(
  "Tag" to Preferences.DEFAULT_LOGCAT_COMMAND,
  "Brief" to "logcat -v brief *:*",
  "Time" to "logcat -v time",
  "Errors" to "logcat -v brief *:E",
  "dmesg" to "dmesg -w",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandEditorDialog(
  command: String,
  onCommandChanged: (String) -> Unit,
  onReset: () -> Unit,
  onSave: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_customize_command)) },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
          value = command,
          onValueChange = onCommandChanged,
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          text = stringResource(R.string.command_presets_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
          modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          commandPresets.forEach { (label, presetCmd) ->
            AssistChip(
              onClick = { onCommandChanged(presetCmd) },
              label = { Text(label) },
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onSave) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      Row {
        TextButton(onClick = onReset) {
          Text(stringResource(R.string.action_reset))
        }
        TextButton(onClick = onDismiss) {
          Text(stringResource(R.string.action_cancel))
        }
      }
    },
  )
}
