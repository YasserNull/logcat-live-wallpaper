/*
 * Reusable Compose section for visual effects, layout, filters, gestures, and power options.
 */
package com.yassernull.logcatlivewallpaper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yassernull.logcatlivewallpaper.R
import com.yassernull.logcatlivewallpaper.core.Preferences

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EffectsAndControlsSection(
  crtScanlines: Boolean,
  vignette: Boolean,
  showCursor: Boolean,
  showHeader: Boolean,
  syntaxHighlight: Boolean,
  scrollDirection: String,
  textAlign: String,
  horizontalPaddingDp: Float,
  visibleLevels: String,
  demoMode: Boolean,
  doubleTapAction: String,
  pauseOnBatterySaver: Boolean,
  onCrtScanlinesChanged: (Boolean) -> Unit,
  onVignetteChanged: (Boolean) -> Unit,
  onShowCursorChanged: (Boolean) -> Unit,
  onShowHeaderChanged: (Boolean) -> Unit,
  onSyntaxHighlightChanged: (Boolean) -> Unit,
  onScrollDirectionChanged: (String) -> Unit,
  onTextAlignChanged: (String) -> Unit,
  onHorizontalPaddingChanged: (Float) -> Unit,
  onVisibleLevelsChanged: (String) -> Unit,
  onDemoModeChanged: (Boolean) -> Unit,
  onDoubleTapActionChanged: (String) -> Unit,
  onPauseOnBatterySaverChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = stringResource(R.string.settings_section_effects),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp),
    )

    ToggleRow(stringResource(R.string.settings_syntax_highlight), syntaxHighlight, onSyntaxHighlightChanged)
    ToggleRow(stringResource(R.string.settings_show_header), showHeader, onShowHeaderChanged)
    ToggleRow(stringResource(R.string.settings_show_cursor), showCursor, onShowCursorChanged)
    ToggleRow(stringResource(R.string.settings_crt_scanlines), crtScanlines, onCrtScanlinesChanged)
    ToggleRow(stringResource(R.string.settings_vignette), vignette, onVignetteChanged)

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
      Text(
        text = stringResource(R.string.settings_scroll_direction),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(bottom = 6.dp),
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = scrollDirection == Preferences.SCROLL_DIR_BOTTOM_UP,
          onClick = { onScrollDirectionChanged(Preferences.SCROLL_DIR_BOTTOM_UP) },
          label = { Text(stringResource(R.string.scroll_dir_bottom_up)) },
        )
        FilterChip(
          selected = scrollDirection == Preferences.SCROLL_DIR_TOP_DOWN,
          onClick = { onScrollDirectionChanged(Preferences.SCROLL_DIR_TOP_DOWN) },
          label = { Text(stringResource(R.string.scroll_dir_top_down)) },
        )
      }
    }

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

    Column {
      Text(
        text = stringResource(R.string.settings_horizontal_padding, horizontalPaddingDp.toInt()),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
      )
      Slider(
        value = horizontalPaddingDp,
        onValueChange = onHorizontalPaddingChanged,
        valueRange = 0f..48f,
        modifier = Modifier.padding(horizontal = 24.dp),
      )
    }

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

    ToggleRow(stringResource(R.string.settings_demo_mode), demoMode, onDemoModeChanged)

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

    ToggleRow(
      stringResource(R.string.settings_pause_on_battery_saver),
      pauseOnBatterySaver,
      onPauseOnBatterySaverChanged,
    )
  }
}

@Composable
private fun ToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 60.dp)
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
