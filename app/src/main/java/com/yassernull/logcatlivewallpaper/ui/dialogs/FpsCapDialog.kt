/*
 * Shows a dialog for choosing the wallpaper frame rate cap.
 */
package com.yassernull.logcatlivewallpaper.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yassernull.logcatlivewallpaper.R

@Composable
fun FpsCapDialog(
  selectedFps: Int,
  onFpsSelected: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val options = listOf(
    0 to stringResource(R.string.fps_auto),
    30 to "30 FPS",
    60 to "60 FPS",
    90 to "90 FPS",
    120 to "120 FPS",
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_fps_cap)) },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        options.forEach { (fps, label) ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onFpsSelected(fps) }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selectedFps == fps,
              onClick = { onFpsSelected(fps) },
            )
            Text(
              text = label,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.padding(start = 8.dp),
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_close))
      }
    },
  )
}
