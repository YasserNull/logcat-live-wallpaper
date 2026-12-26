/*
 * Exports and imports portable wallpaper settings as JSON without external dependencies.
 */
package com.yassernull.logcatlivewallpaper.core

import com.yassernull.logcatlivewallpaper.utils.normalizeHex

object SettingsBackup {
  private const val BACKUP_VERSION = 1

  fun exportToJson(settings: Preferences.Settings): String {
    val builtInFont = when (settings.fontPath) {
      Preferences.FONT_CGA,
      Preferences.FONT_DEFAULT,
      Preferences.FONT_UBUNTU,
      -> settings.fontPath
      else -> Preferences.FONT_CGA
    }
    return buildString {
      appendLine("{")
      appendLine("  \"version\": $BACKUP_VERSION,")
      appendLine("  \"scroll_speed\": ${settings.scrollSpeed},")
      appendLine("  \"scroll_mode\": ${jsonString(settings.scrollMode)},")
      appendLine("  \"log_width\": ${settings.logWidth},")
      appendLine("  \"log_height\": ${settings.logHeight},")
      appendLine("  \"log_position_x\": ${settings.logPositionX},")
      appendLine("  \"log_position_y\": ${settings.logPositionY},")
      appendLine("  \"log_rotation\": ${settings.logRotation},")
      appendLine("  \"font_size\": ${settings.fontSizeSp},")
      appendLine("  \"line_spacing_multiplier\": ${settings.lineSpacingMultiplier},")
      appendLine("  \"letter_spacing\": ${settings.letterSpacing},")
      appendLine("  \"text_opacity\": ${settings.textOpacity},")
      appendLine("  \"background_dim\": ${settings.backgroundDim},")
      appendLine("  \"target_fps\": ${settings.targetFps},")
      appendLine("  \"text_shadow\": ${settings.textShadow},")
      appendLine("  \"edge_fade\": ${settings.edgeFade},")
      appendLine("  \"fade_in_lines\": ${settings.fadeInLines},")
      appendLine("  \"crt_scanlines\": ${settings.crtScanlines},")
      appendLine("  \"vignette\": ${settings.vignette},")
      appendLine("  \"show_cursor\": ${settings.showCursor},")
      appendLine("  \"show_header\": ${settings.showHeader},")
      appendLine("  \"syntax_highlight\": ${settings.syntaxHighlight},")
      appendLine("  \"scroll_direction\": ${jsonString(settings.scrollDirection)},")
      appendLine("  \"text_align\": ${jsonString(settings.textAlign)},")
      appendLine("  \"horizontal_padding_dp\": ${settings.horizontalPaddingDp},")
      appendLine("  \"visible_levels\": ${jsonString(settings.visibleLevels)},")
      appendLine("  \"demo_mode\": ${settings.demoMode},")
      appendLine("  \"double_tap_action\": ${jsonString(settings.doubleTapAction)},")
      appendLine("  \"pause_on_battery_saver\": ${settings.pauseOnBatterySaver},")
      appendLine("  \"logcat_command\": ${jsonString(settings.logcatCommand)},")
      appendLine("  \"permission\": ${jsonString(settings.permission)},")
      appendLine("  \"background_color\": ${jsonString(settings.backgroundColor)},")
      appendLine("  \"font_path\": ${jsonString(builtInFont)},")
      appendLine("  \"wrap_word\": ${settings.wrapWord},")
      appendLine("  \"blank_line_between_entries\": ${settings.blankLineBetweenEntries},")
      appendLine("  \"color_verbose\": ${jsonString(settings.colorVerbose)},")
      appendLine("  \"color_debug\": ${jsonString(settings.colorDebug)},")
      appendLine("  \"color_info\": ${jsonString(settings.colorInfo)},")
      appendLine("  \"color_warning\": ${jsonString(settings.colorWarning)},")
      appendLine("  \"color_error\": ${jsonString(settings.colorError)},")
      appendLine("  \"color_fatal\": ${jsonString(settings.colorFatal)},")
      appendLine("  \"color_silent\": ${jsonString(settings.colorSilent)},")
      appendLine("  \"language\": ${jsonString(settings.language)}")
      append("}")
    }
  }

  /**
   * Parses a JSON backup string and merges portable fields onto [base].
   * Device-local paths (images, videos, custom font files) are intentionally preserved from [base]
   * so restoring a backup across devices never creates dangling file references.
   * Returns null if [json] is not a valid JSON object.
   */
  fun importFromJson(
    json: String,
    base: Preferences.Settings = Preferences.Settings(),
  ): Preferences.Settings? {
    val map = parseJsonObject(json) ?: return null
    val fontRaw = map.string("font_path")
    val resolvedFontPath = when (fontRaw) {
      Preferences.FONT_CGA,
      Preferences.FONT_DEFAULT,
      Preferences.FONT_UBUNTU,
      -> fontRaw
      else -> base.fontPath
    }
    val resolvedCustomFontName =
      if (resolvedFontPath == base.fontPath) base.customFontName else ""

    val scrollModeRaw = map.string("scroll_mode")
    val resolvedScrollMode = when (scrollModeRaw) {
      Preferences.SCROLL_MODE_SMOOTH,
      Preferences.SCROLL_MODE_TERMINAL,
      -> scrollModeRaw
      else -> base.scrollMode
    }

    val permissionRaw = map.string("permission")
    val resolvedPermission = when (permissionRaw) {
      "none", "shizuku", "root" -> permissionRaw
      else -> base.permission
    }

    val rawFps = map.int("target_fps")
    val resolvedFps = if (rawFps != null && rawFps in listOf(0, 30, 60, 90, 120)) rawFps else base.targetFps

    val scrollDirRaw = map.string("scroll_direction")
    val resolvedScrollDir = when (scrollDirRaw) {
      Preferences.SCROLL_DIR_BOTTOM_UP,
      Preferences.SCROLL_DIR_TOP_DOWN,
      -> scrollDirRaw
      else -> base.scrollDirection
    }

    val textAlignRaw = map.string("text_align")
    val resolvedTextAlign = when (textAlignRaw) {
      Preferences.TEXT_ALIGN_LEFT,
      Preferences.TEXT_ALIGN_CENTER,
      Preferences.TEXT_ALIGN_RIGHT,
      -> textAlignRaw
      else -> base.textAlign
    }

    val doubleTapRaw = map.string("double_tap_action")
    val resolvedDoubleTap = when (doubleTapRaw) {
      Preferences.DOUBLE_TAP_NONE,
      Preferences.DOUBLE_TAP_PAUSE,
      Preferences.DOUBLE_TAP_CLEAR,
      Preferences.DOUBLE_TAP_NEXT_THEME,
      -> doubleTapRaw
      else -> base.doubleTapAction
    }

    val resolvedLevels = map.string("visible_levels")
      ?.filter { LogLineParser.isPriorityChar(it) }
      ?.ifEmpty { Preferences.ALL_LOG_LEVELS }
      ?: base.visibleLevels

    return base.copy(
      scrollSpeed = map.float("scroll_speed")?.coerceIn(0.5f, 50.0f) ?: base.scrollSpeed,
      scrollMode = resolvedScrollMode,
      logWidth = map.float("log_width")?.coerceAtLeast(0f) ?: base.logWidth,
      logHeight = map.float("log_height")?.coerceAtLeast(0f) ?: base.logHeight,
      logPositionX = map.float("log_position_x") ?: base.logPositionX,
      logPositionY = map.float("log_position_y") ?: base.logPositionY,
      logRotation = map.float("log_rotation") ?: base.logRotation,
      fontSizeSp = map.int("font_size")?.coerceIn(6, 32) ?: base.fontSizeSp,
      lineSpacingMultiplier = map.float("line_spacing_multiplier")?.coerceIn(0.9f, 2.2f)
        ?: base.lineSpacingMultiplier,
      letterSpacing = map.float("letter_spacing")?.coerceIn(-0.05f, 0.25f) ?: base.letterSpacing,
      textOpacity = map.float("text_opacity")?.coerceIn(0.2f, 1.0f) ?: base.textOpacity,
      backgroundDim = map.float("background_dim")?.coerceIn(0f, 0.85f) ?: base.backgroundDim,
      targetFps = resolvedFps,
      textShadow = map.boolean("text_shadow") ?: base.textShadow,
      edgeFade = map.boolean("edge_fade") ?: base.edgeFade,
      fadeInLines = map.boolean("fade_in_lines") ?: base.fadeInLines,
      crtScanlines = map.boolean("crt_scanlines") ?: base.crtScanlines,
      vignette = map.boolean("vignette") ?: base.vignette,
      showCursor = map.boolean("show_cursor") ?: base.showCursor,
      showHeader = map.boolean("show_header") ?: base.showHeader,
      syntaxHighlight = map.boolean("syntax_highlight") ?: base.syntaxHighlight,
      scrollDirection = resolvedScrollDir,
      textAlign = resolvedTextAlign,
      horizontalPaddingDp = map.float("horizontal_padding_dp")?.coerceIn(0f, 48f) ?: base.horizontalPaddingDp,
      visibleLevels = resolvedLevels,
      demoMode = map.boolean("demo_mode") ?: base.demoMode,
      doubleTapAction = resolvedDoubleTap,
      pauseOnBatterySaver = map.boolean("pause_on_battery_saver") ?: base.pauseOnBatterySaver,
      logcatCommand = map.string("logcat_command")?.ifBlank { Preferences.DEFAULT_LOGCAT_COMMAND }
        ?: base.logcatCommand,
      permission = resolvedPermission,
      backgroundColor = map.color("background_color") ?: base.backgroundColor,
      fontPath = resolvedFontPath,
      customFontName = resolvedCustomFontName,
      wrapWord = map.boolean("wrap_word") ?: base.wrapWord,
      blankLineBetweenEntries = map.boolean("blank_line_between_entries")
        ?: base.blankLineBetweenEntries,
      colorVerbose = map.color("color_verbose") ?: base.colorVerbose,
      colorDebug = map.color("color_debug") ?: base.colorDebug,
      colorInfo = map.color("color_info") ?: base.colorInfo,
      colorWarning = map.color("color_warning") ?: base.colorWarning,
      colorError = map.color("color_error") ?: base.colorError,
      colorFatal = map.color("color_fatal") ?: base.colorFatal,
      colorSilent = map.color("color_silent") ?: base.colorSilent,
      language = map.string("language")?.ifBlank { "en" } ?: base.language,
    )
  }

  private fun jsonString(value: String): String = buildString(value.length + 2) {
    append('"')
    for (c in value) {
      when (c) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\b' -> append("\\b")
        '\u000C' -> append("\\f")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> {
          if (c.code < 0x20) {
            append("\\u%04x".format(c.code))
          } else {
            append(c)
          }
        }
      }
    }
    append('"')
  }

  private fun Map<String, Any?>.string(key: String): String? = this[key] as? String

  private fun Map<String, Any?>.color(key: String): String? = (this[key] as? String)?.let { normalizeHex(it) }

  private fun Map<String, Any?>.boolean(key: String): Boolean? = this[key] as? Boolean

  private fun Map<String, Any?>.float(key: String): Float? = when (val v = this[key]) {
    is Number -> v.toFloat().takeIf { it.isFinite() }
    else -> null
  }

  private fun Map<String, Any?>.int(key: String): Int? = when (val v = this[key]) {
    is Number -> v.toInt()
    else -> null
  }

  /**
   * Minimal strict parser for flat JSON objects (strings, numbers, booleans, null).
   */
  private fun parseJsonObject(input: String): Map<String, Any?>? {
    val parser = FlatJsonParser(input)
    return parser.parseObject()
  }

  private class FlatJsonParser(private val s: String) {
    private var i = 0

    fun parseObject(): Map<String, Any?>? {
      skipWhitespace()
      if (i >= s.length || s[i] != '{') return null
      i++
      val result = mutableMapOf<String, Any?>()
      skipWhitespace()
      if (i < s.length && s[i] == '}') {
        i++
        skipWhitespace()
        return if (i == s.length) result else null
      }
      while (i < s.length) {
        skipWhitespace()
        val key = parseString() ?: return null
        skipWhitespace()
        if (i >= s.length || s[i] != ':') return null
        i++
        skipWhitespace()
        val value = parseValue() ?: return null
        result[key] = value.unwrapped
        skipWhitespace()
        if (i >= s.length) return null
        when (s[i]) {
          ',' -> i++
          '}' -> {
            i++
            skipWhitespace()
            return if (i == s.length) result else null
          }
          else -> return null
        }
      }
      return null
    }

    private class ParsedValue(val unwrapped: Any?)

    private fun parseValue(): ParsedValue? {
      if (i >= s.length) return null
      return when {
        s[i] == '"' -> parseString()?.let { ParsedValue(it) }
        s.startsWith("true", i) -> {
          i += 4
          ParsedValue(true)
        }
        s.startsWith("false", i) -> {
          i += 5
          ParsedValue(false)
        }
        s.startsWith("null", i) -> {
          i += 4
          ParsedValue(null)
        }
        s[i] == '-' || s[i].isDigit() -> parseNumber()?.let { ParsedValue(it) }
        else -> null
      }
    }

    private fun parseString(): String? {
      if (i >= s.length || s[i] != '"') return null
      i++
      val sb = StringBuilder()
      while (i < s.length) {
        val c = s[i++]
        when (c) {
          '"' -> return sb.toString()
          '\\' -> {
            if (i >= s.length) return null
            val esc = s[i++]
            when (esc) {
              '"' -> sb.append('"')
              '\\' -> sb.append('\\')
              '/' -> sb.append('/')
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (i + 4 > s.length) return null
                val hex = s.substring(i, i + 4)
                val code = hex.toIntOrNull(16) ?: return null
                sb.append(code.toChar())
                i += 4
              }
              else -> return null
            }
          }
          else -> sb.append(c)
        }
      }
      return null
    }

    private fun parseNumber(): Number? {
      val start = i
      if (s[i] == '-') i++
      if (i >= s.length || !s[i].isDigit()) return null
      while (i < s.length && s[i].isDigit()) i++
      var isFloat = false
      if (i < s.length && s[i] == '.') {
        isFloat = true
        i++
        if (i >= s.length || !s[i].isDigit()) return null
        while (i < s.length && s[i].isDigit()) i++
      }
      if (i < s.length && (s[i] == 'e' || s[i] == 'E')) {
        isFloat = true
        i++
        if (i < s.length && (s[i] == '+' || s[i] == '-')) i++
        if (i >= s.length || !s[i].isDigit()) return null
        while (i < s.length && s[i].isDigit()) i++
      }
      val token = s.substring(start, i)
      return if (isFloat) {
        token.toDoubleOrNull()
      } else {
        token.toLongOrNull() ?: token.toDoubleOrNull()
      }
    }

    private fun skipWhitespace() {
      while (i < s.length && s[i].isWhitespace()) i++
    }
  }
}
