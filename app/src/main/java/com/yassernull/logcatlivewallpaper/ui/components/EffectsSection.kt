/*
 * Reusable Compose components for categorized settings sections, visual effects, and advanced controls.
 */
package com.yassernull.logcatlivewallpaper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yassernull.logcatlivewallpaper.R
import com.yassernull.logcatlivewallpaper.core.Preferences

@Composable
fun ExpandableCategory(
  title: String,
  subtitle: String,
  initiallyExpanded: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  var expanded by remember { mutableStateOf(initiallyExpanded) }
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clickable { expanded = !expanded }
        .padding(horizontal = 24.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
        )
      }
      Icon(
        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    }
    AnimatedVisibility(visible = expanded) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        content = content,
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
  }
}

@Composable
fun SettingsRowButton(
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Button(
    onClick = onClick,
    shape = RectangleShape,
    colors = ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
    ),
    contentPadding = PaddingValues(0.dp),
    modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
fun SettingsSliderRow(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  valueRange: ClosedFloatingPointRange<Float>,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
    )
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      modifier = Modifier.padding(horizontal = 24.dp),
    )
  }
}

@Composable
fun SettingsToggleItem(
  title: String,
  checked: Boolean,
  modifier: Modifier = Modifier,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 58.dp)
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 24.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EffectsVisualsSection(
  crtScanlines: Boolean,
  vignette: Boolean,
  showCursor: Boolean,
  showHeader: Boolean,
  syntaxHighlight: Boolean,
  textAlign: String,
  horizontalPaddingDp: Float,
  onCrtScanlinesChanged: (Boolean) -> Unit,
  onVignetteChanged: (Boolean) -> Unit,
  onShowCursorChanged: (Boolean) -> Unit,
  onShowHeaderChanged: (Boolean) -> Unit,
  onSyntaxHighlightChanged: (Boolean) -> Unit,
  onTextAlignChanged: (String) -> Unit,
  onHorizontalPaddingChanged: (Float) -> Unit,
) {
  SettingsToggleItem(stringResource(R.string.settings_syntax_highlight), syntaxHighlight, onCheckedChange = onSyntaxHighlightChanged)
  SettingsToggleItem(stringResource(R.string.settings_show_header), showHeader, onCheckedChange = onShowHeaderChanged)
  SettingsToggleItem(stringResource(R.string.settings_show_cursor), showCursor, onCheckedChange = onShowCursorChanged)
  SettingsToggleItem(stringResource(R.string.settings_crt_scanlines), crtScanlines, onCheckedChange = onCrtScanlinesChanged)
  SettingsToggleItem(stringResource(R.string.settings_vignette), vignette, onCheckedChange = onVignetteChanged)

  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
    Text(
      text = stringResource(R.string.settings_text_align),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(bottom = 6.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = textAlign == Preferences.TEXT_ALIGN_LEFT,
        onClick = { onTextAlignChanged(Preferences.TEXT_ALIGN_LEFT) },
        label = { Text(stringResource(R.string.text_align_left)) },
      )
      FilterChip(
        selected = textAlign == Preferences.TEXT_ALIGN_CENTER,
        onClick = { onTextAlignChanged(Preferences.TEXT_ALIGN_CENTER) },
        label = { Text(stringResource(R.string.text_align_center)) },
      )
      FilterChip(
        selected = textAlign == Preferences.TEXT_ALIGN_RIGHT,
        onClick = { onTextAlignChanged(Preferences.TEXT_ALIGN_RIGHT) },
        label = { Text(stringResource(R.string.text_align_right)) },
      )
    }
  }

  SettingsSliderRow(
    label = stringResource(R.string.settings_horizontal_padding, horizontalPaddingDp.toInt()),
    value = horizontalPaddingDp,
    onValueChange = onHorizontalPaddingChanged,
    valueRange = 0f..48f,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedControlsSection(
  visibleLevels: String,
  demoMode: Boolean,
  doubleTapAction: String,
  pauseOnBatterySaver: Boolean,
  onVisibleLevelsChanged: (String) -> Unit,
  onDemoModeChanged: (Boolean) -> Unit,
  onDoubleTapActionChanged: (String) -> Unit,
  onPauseOnBatterySaverChanged: (Boolean) -> Unit,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
    Text(
      text = stringResource(R.string.settings_visible_levels),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(bottom = 6.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Preferences.ALL_LOG_LEVELS.forEach { ch ->
        val enabled = visibleLevels.contains(ch)
        FilterChip(
          selected = enabled,
          onClick = {
            val next = if (enabled) {
              visibleLevels.filter { it != ch }.ifEmpty { ch.toString() }
            } else {
              Preferences.ALL_LOG_LEVELS.filter { it == ch || visibleLevels.contains(it) }
            }
            onVisibleLevelsChanged(next)
          },
          label = { Text(ch.toString()) },
        )
      }
    }
  }

  SettingsToggleItem(stringResource(R.string.settings_demo_mode), demoMode, onCheckedChange = onDemoModeChanged)

  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
    Text(
      text = stringResource(R.string.settings_double_tap_action),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.padding(bottom = 6.dp),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(
        Preferences.DOUBLE_TAP_NONE to stringResource(R.string.double_tap_none),
        Preferences.DOUBLE_TAP_PAUSE to stringResource(R.string.double_tap_pause),
        Preferences.DOUBLE_TAP_CLEAR to stringResource(R.string.double_tap_clear),
        Preferences.DOUBLE_TAP_NEXT_THEME to stringResource(R.string.double_tap_next_theme),
      ).forEach { (value, label) ->
        FilterChip(
          selected = doubleTapAction == value,
          onClick = { onDoubleTapActionChanged(value) },
          label = { Text(label) },
        )
      }
    }
  }

  SettingsToggleItem(
    stringResource(R.string.settings_pause_on_battery_saver),
    pauseOnBatterySaver,
    onCheckedChange = onPauseOnBatterySaverChanged,
  )
}
