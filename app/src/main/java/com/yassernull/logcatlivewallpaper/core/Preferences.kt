/*
* Stores and loads app settings from shared preferences.
*/
package com.yassernull.logcatlivewallpaper.core

import android.content.Context
import android.content.SharedPreferences

object Preferences {
  internal const val PREFS_NAME = "logcat_wallpaper_prefs"

  data class Settings(
    val scrollSpeed: Float = 1.8f,
    val scrollMode: String = SCROLL_MODE_SMOOTH,
    val logWidth: Float = 0f,
    val logHeight: Float = 0f,
    val logPositionX: Float = 0f,
    val logPositionY: Float = 0f,
    val logRotation: Float = 0f,
    val fontSizeSp: Int = 11,
    val lineSpacingMultiplier: Float = 1.25f,
    val letterSpacing: Float = 0f,
    val textOpacity: Float = 1.0f,
    val backgroundDim: Float = 0f,
    val targetFps: Int = 0,
    val textShadow: Boolean = false,
    val edgeFade: Boolean = true,
    val fadeInLines: Boolean = true,
    val crtScanlines: Boolean = false,
    val vignette: Boolean = false,
    val showCursor: Boolean = false,
    val showHeader: Boolean = false,
    val syntaxHighlight: Boolean = false,
    val scrollDirection: String = SCROLL_DIR_BOTTOM_UP,
    val textAlign: String = TEXT_ALIGN_LEFT,
    val horizontalPaddingDp: Float = 8f,
    val visibleLevels: String = ALL_LOG_LEVELS,
    val demoMode: Boolean = false,
    val doubleTapAction: String = DOUBLE_TAP_PAUSE,
    val pauseOnBatterySaver: Boolean = true,
    val logcatCommand: String = DEFAULT_LOGCAT_COMMAND,
    val permission: String = "none",
    val backgroundColor: String = "#FF000000",
    val backgroundImage: String = "",
    val backgroundImageName: String = "",
    val fontPath: String = FONT_CGA,
    val customFontName: String = "",
    val wrapWord: Boolean = false,
    val blankLineBetweenEntries: Boolean = false,
    val colorVerbose: String = DEFAULT_COLOR_VERBOSE,
    val colorDebug: String = DEFAULT_COLOR_DEBUG,
    val colorInfo: String = DEFAULT_COLOR_INFO,
    val colorWarning: String = DEFAULT_COLOR_WARNING,
    val colorError: String = DEFAULT_COLOR_ERROR,
    val colorFatal: String = DEFAULT_COLOR_FATAL,
    val colorSilent: String = DEFAULT_COLOR_SILENT,
    val language: String = "en",
    val wallpaperVideo: String = "",
    val wallpaperVideoName: String = "",
  )

  const val DEFAULT_LOGCAT_COMMAND = "logcat -c && logcat -v tag"
  const val SCROLL_MODE_SMOOTH = "smooth"
  const val SCROLL_MODE_TERMINAL = "terminal"
  const val SCROLL_DIR_BOTTOM_UP = "bottom_up"
  const val SCROLL_DIR_TOP_DOWN = "top_down"
  const val TEXT_ALIGN_LEFT = "left"
  const val TEXT_ALIGN_CENTER = "center"
  const val TEXT_ALIGN_RIGHT = "right"
  const val DOUBLE_TAP_NONE = "none"
  const val DOUBLE_TAP_PAUSE = "pause"
  const val DOUBLE_TAP_CLEAR = "clear"
  const val DOUBLE_TAP_NEXT_THEME = "next_theme"
  const val ALL_LOG_LEVELS = "VDIWEFS"
  const val FONT_CGA = "__cga__"
  const val FONT_DEFAULT = "__default__"
  const val FONT_UBUNTU = "__ubuntu__"
  const val DEFAULT_COLOR_VERBOSE = "#FF0000FF"
  const val DEFAULT_COLOR_DEBUG = "#FF00FF00"
  const val DEFAULT_COLOR_INFO = "#FFFFFFFF"
  const val DEFAULT_COLOR_WARNING = "#FF4F00A6"
  const val DEFAULT_COLOR_ERROR = "#FFFF0000"
  const val DEFAULT_COLOR_FATAL = "#FFFDFF09"
  const val DEFAULT_COLOR_SILENT = "#FF06C8B8"

  val presetColors =
    listOf(
      "#FF000000" to "Black",
      "#FF1a1a2e" to "Navy",
      "#FF2d2d2d" to "Dark Gray",
      "#FF0d1117" to "GitHub Dark",
      "#FF1b2838" to "Steel",
      "#FF2b1b17" to "Dark Brown",
      "#FF003300" to "Dark Green",
      "#FF330000" to "Dark Red",
    )

  fun getSettings(context: Context): Settings {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val savedCommand = prefs.getString("logcat_command", null)
    val command =
      when (savedCommand) {
        null -> DEFAULT_LOGCAT_COMMAND
        else -> savedCommand
      }
    return Settings(
      scrollSpeed = prefs.getFloat("scroll_speed", 1.8f),
      scrollMode = prefs.getString("scroll_mode", SCROLL_MODE_SMOOTH) ?: SCROLL_MODE_SMOOTH,
      logWidth = prefs.getFloat("log_width", 0f),
      logHeight = prefs.getFloat("log_height", 0f),
      logPositionX = prefs.getFloat("log_position_x", 0f),
      logPositionY = prefs.getFloat("log_position_y", 0f),
      logRotation = prefs.getFloat("log_rotation", 0f),
      fontSizeSp = prefs.getInt("font_size", 11),
      lineSpacingMultiplier = prefs.getFloat("line_spacing_multiplier", 1.25f).coerceIn(0.9f, 2.2f),
      letterSpacing = prefs.getFloat("letter_spacing", 0f).coerceIn(-0.05f, 0.25f),
      textOpacity = prefs.getFloat("text_opacity", 1.0f).coerceIn(0.2f, 1.0f),
      backgroundDim = prefs.getFloat("background_dim", 0f).coerceIn(0f, 0.85f),
      targetFps = prefs.getInt("target_fps", 0).let { if (it in listOf(0, 30, 60, 90, 120)) it else 0 },
      textShadow = prefs.getBoolean("text_shadow", false),
      edgeFade = prefs.getBoolean("edge_fade", true),
      fadeInLines = prefs.getBoolean("fade_in_lines", true),
      crtScanlines = prefs.getBoolean("crt_scanlines", false),
      vignette = prefs.getBoolean("vignette", false),
      showCursor = prefs.getBoolean("show_cursor", false),
      showHeader = prefs.getBoolean("show_header", false),
      syntaxHighlight = prefs.getBoolean("syntax_highlight", false),
      scrollDirection = prefs.getString("scroll_direction", SCROLL_DIR_BOTTOM_UP)
        ?.takeIf { it == SCROLL_DIR_BOTTOM_UP || it == SCROLL_DIR_TOP_DOWN } ?: SCROLL_DIR_BOTTOM_UP,
      textAlign = prefs.getString("text_align", TEXT_ALIGN_LEFT)
        ?.takeIf { it == TEXT_ALIGN_LEFT || it == TEXT_ALIGN_CENTER || it == TEXT_ALIGN_RIGHT } ?: TEXT_ALIGN_LEFT,
      horizontalPaddingDp = prefs.getFloat("horizontal_padding_dp", 8f).coerceIn(0f, 48f),
      visibleLevels = (prefs.getString("visible_levels", ALL_LOG_LEVELS) ?: ALL_LOG_LEVELS)
        .filter { LogLineParser.isPriorityChar(it) }.ifEmpty { ALL_LOG_LEVELS },
      demoMode = prefs.getBoolean("demo_mode", false),
      doubleTapAction = prefs.getString("double_tap_action", DOUBLE_TAP_PAUSE)
        ?.takeIf {
          it == DOUBLE_TAP_NONE ||
            it == DOUBLE_TAP_PAUSE ||
            it == DOUBLE_TAP_CLEAR ||
            it == DOUBLE_TAP_NEXT_THEME
        } ?: DOUBLE_TAP_PAUSE,
      pauseOnBatterySaver = prefs.getBoolean("pause_on_battery_saver", true),
      logcatCommand = command,
      permission = prefs.getString("permission", null) ?: prefs.getString("permission_method", "none") ?: "none",
      backgroundColor = prefs.getString("background_color", "#FF000000") ?: "#FF000000",
      backgroundImage = prefs.getString("background_image", "") ?: "",
      backgroundImageName = prefs.getString("background_image_name", "") ?: "",
      fontPath =
      when (val savedFontPath = prefs.getString("font_path", FONT_CGA)) {
        null, "" -> FONT_CGA
        "__thin__" -> FONT_DEFAULT
        else -> savedFontPath
      },
      customFontName = prefs.getString("custom_font_name", "") ?: "",
      wrapWord = prefs.getBoolean("wrap_word", false),
      blankLineBetweenEntries = prefs.getBoolean("blank_line_between_entries", false),
      colorVerbose = prefs.getString("color_verbose", DEFAULT_COLOR_VERBOSE) ?: DEFAULT_COLOR_VERBOSE,
      colorDebug = prefs.getString("color_debug", DEFAULT_COLOR_DEBUG) ?: DEFAULT_COLOR_DEBUG,
      colorInfo = prefs.getString("color_info", DEFAULT_COLOR_INFO) ?: DEFAULT_COLOR_INFO,
      colorWarning = prefs.getString("color_warning", DEFAULT_COLOR_WARNING) ?: DEFAULT_COLOR_WARNING,
      colorError = prefs.getString("color_error", DEFAULT_COLOR_ERROR) ?: DEFAULT_COLOR_ERROR,
      colorFatal = prefs.getString("color_fatal", DEFAULT_COLOR_FATAL) ?: DEFAULT_COLOR_FATAL,
      colorSilent = prefs.getString("color_silent", DEFAULT_COLOR_SILENT) ?: DEFAULT_COLOR_SILENT,
      language = prefs.getString("language", "en") ?: "en",
      wallpaperVideo = prefs.getString("wallpaper_video", "") ?: "",
      wallpaperVideoName = prefs.getString("wallpaper_video_name", "") ?: "",
    )
  }

  fun saveSettings(
    context: Context,
    settings: Settings,
  ) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs
      .edit()
      .putFloat("scroll_speed", settings.scrollSpeed)
      .putString("scroll_mode", settings.scrollMode)
      .putFloat("log_width", settings.logWidth)
      .putFloat("log_height", settings.logHeight)
      .putFloat("log_position_x", settings.logPositionX)
      .putFloat("log_position_y", settings.logPositionY)
      .putFloat("log_rotation", settings.logRotation)
      .putInt("font_size", settings.fontSizeSp)
      .putFloat("line_spacing_multiplier", settings.lineSpacingMultiplier)
      .putFloat("letter_spacing", settings.letterSpacing)
      .putFloat("text_opacity", settings.textOpacity)
      .putFloat("background_dim", settings.backgroundDim)
      .putInt("target_fps", settings.targetFps)
      .putBoolean("text_shadow", settings.textShadow)
      .putBoolean("edge_fade", settings.edgeFade)
      .putBoolean("fade_in_lines", settings.fadeInLines)
      .putBoolean("crt_scanlines", settings.crtScanlines)
      .putBoolean("vignette", settings.vignette)
      .putBoolean("show_cursor", settings.showCursor)
      .putBoolean("show_header", settings.showHeader)
      .putBoolean("syntax_highlight", settings.syntaxHighlight)
      .putString("scroll_direction", settings.scrollDirection)
      .putString("text_align", settings.textAlign)
      .putFloat("horizontal_padding_dp", settings.horizontalPaddingDp)
      .putString("visible_levels", settings.visibleLevels)
      .putBoolean("demo_mode", settings.demoMode)
      .putString("double_tap_action", settings.doubleTapAction)
      .putBoolean("pause_on_battery_saver", settings.pauseOnBatterySaver)
      .putString("logcat_command", settings.logcatCommand)
      .putString("permission", settings.permission)
      .remove("permission_method")
      .putString("background_color", settings.backgroundColor)
      .putString("background_image", settings.backgroundImage)
      .putString("background_image_name", settings.backgroundImageName)
      .putString("wallpaper_video", settings.wallpaperVideo)
      .putString("wallpaper_video_name", settings.wallpaperVideoName)
      .putString("font_path", settings.fontPath)
      .putString("custom_font_name", settings.customFontName)
      .putBoolean("wrap_word", settings.wrapWord)
      .putBoolean("blank_line_between_entries", settings.blankLineBetweenEntries)
      .putString("color_verbose", settings.colorVerbose)
      .putString("color_debug", settings.colorDebug)
      .putString("color_info", settings.colorInfo)
      .putString("color_warning", settings.colorWarning)
      .putString("color_error", settings.colorError)
      .putString("color_fatal", settings.colorFatal)
      .putString("color_silent", settings.colorSilent)
      .putString("language", settings.language)
      .commit()
  }

  fun observer(context: Context): SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
