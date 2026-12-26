/*
* Shows the dialog for choosing a built in or custom font.
*/
package com.yassernull.logcatlivewallpaper.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yassernull.logcatlivewallpaper.R
import com.yassernull.logcatlivewallpaper.core.BuiltInFonts

@Composable
fun FontPickerDialog(
  selectedFontPath: String,
  onBuiltInFontSelected: (String) -> Unit,
  onCustomFontSelected: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.settings_change_font)) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 420.dp)
          .verticalScroll(rememberScrollState()),
      ) {
        BuiltInFonts.all.forEach { option ->
          Row(
            modifier =
            Modifier
              .fillMaxWidth()
              .clickable { onBuiltInFontSelected(option.id) }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = option.id == selectedFontPath,
              onClick = { onBuiltInFontSelected(option.id) },
            )
            Text(text = option.label)
          }
        }
        Row(
          modifier =
          Modifier
            .fillMaxWidth()
            .clickable { onCustomFontSelected() }
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RadioButton(
            selected = selectedFontPath.isNotEmpty() && !BuiltInFonts.isBuiltIn(selectedFontPath),
            onClick = onCustomFontSelected,
          )
          Text(text = stringResource(R.string.font_custom))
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
