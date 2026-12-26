package com.yassernull.logcatlivewallpaper.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
  @Test
  fun testRoundTripPreservesAllPortableSettings() {
    val original = Preferences.Settings(
      scrollSpeed = 4.2f,
      scrollMode = Preferences.SCROLL_MODE_TERMINAL,
      logWidth = 720f,
      logHeight = 1280f,
      logPositionX = 12f,
      logPositionY = 34f,
      logRotation = 90f,
      fontSizeSp = 9,
      lineSpacingMultiplier = 1.6f,
      letterSpacing = 0.08f,
      textOpacity = 0.75f,
      backgroundDim = 0.45f,
      targetFps = 60,
      textShadow = true,
      edgeFade = false,
      fadeInLines = false,
      crtScanlines = true,
      vignette = true,
      showCursor = true,
      showHeader = true,
      syntaxHighlight = true,
      scrollDirection = Preferences.SCROLL_DIR_TOP_DOWN,
      textAlign = Preferences.TEXT_ALIGN_CENTER,
      horizontalPaddingDp = 20f,
      visibleLevels = "IWEF",
      demoMode = true,
      doubleTapAction = Preferences.DOUBLE_TAP_NEXT_THEME,
      pauseOnBatterySaver = false,
      logcatCommand = "logcat -v \"brief\" | grep \\\"err\\\"\n",
      permission = "shizuku",
      backgroundColor = "#FF112233",
      fontPath = Preferences.FONT_UBUNTU,
      wrapWord = true,
      blankLineBetweenEntries = true,
      colorVerbose = "#FF111111",
      colorDebug = "#FF222222",
      colorInfo = "#FF333333",
      colorWarning = "#FF444444",
      colorError = "#FF555555",
      colorFatal = "#FF666666",
      colorSilent = "#FF777777",
      language = "ar",
    )

    val json = SettingsBackup.exportToJson(original)
    val restored = SettingsBackup.importFromJson(json)
    assertNotNull(restored)
    restored!!

    assertEquals(original.scrollSpeed, restored.scrollSpeed, 0.001f)
    assertEquals(original.scrollMode, restored.scrollMode)
    assertEquals(original.logWidth, restored.logWidth, 0.001f)
    assertEquals(original.logHeight, restored.logHeight, 0.001f)
    assertEquals(original.logPositionX, restored.logPositionX, 0.001f)
    assertEquals(original.logPositionY, restored.logPositionY, 0.001f)
    assertEquals(original.logRotation, restored.logRotation, 0.001f)
    assertEquals(original.fontSizeSp, restored.fontSizeSp)
    assertEquals(original.lineSpacingMultiplier, restored.lineSpacingMultiplier, 0.001f)
    assertEquals(original.letterSpacing, restored.letterSpacing, 0.001f)
    assertEquals(original.textOpacity, restored.textOpacity, 0.001f)
    assertEquals(original.backgroundDim, restored.backgroundDim, 0.001f)
    assertEquals(original.targetFps, restored.targetFps)
    assertEquals(original.textShadow, restored.textShadow)
    assertEquals(original.edgeFade, restored.edgeFade)
    assertEquals(original.fadeInLines, restored.fadeInLines)
    assertEquals(original.crtScanlines, restored.crtScanlines)
    assertEquals(original.vignette, restored.vignette)
    assertEquals(original.showCursor, restored.showCursor)
    assertEquals(original.showHeader, restored.showHeader)
    assertEquals(original.syntaxHighlight, restored.syntaxHighlight)
    assertEquals(original.scrollDirection, restored.scrollDirection)
    assertEquals(original.textAlign, restored.textAlign)
    assertEquals(original.horizontalPaddingDp, restored.horizontalPaddingDp, 0.001f)
    assertEquals(original.visibleLevels, restored.visibleLevels)
    assertEquals(original.demoMode, restored.demoMode)
    assertEquals(original.doubleTapAction, restored.doubleTapAction)
    assertEquals(original.pauseOnBatterySaver, restored.pauseOnBatterySaver)
    assertEquals(original.logcatCommand, restored.logcatCommand)
    assertEquals(original.permission, restored.permission)
    assertEquals(original.backgroundColor, restored.backgroundColor)
    assertEquals(original.fontPath, restored.fontPath)
    assertEquals(original.wrapWord, restored.wrapWord)
    assertEquals(original.blankLineBetweenEntries, restored.blankLineBetweenEntries)
    assertEquals(original.colorVerbose, restored.colorVerbose)
    assertEquals(original.colorDebug, restored.colorDebug)
    assertEquals(original.colorInfo, restored.colorInfo)
    assertEquals(original.colorWarning, restored.colorWarning)
    assertEquals(original.colorError, restored.colorError)
    assertEquals(original.colorFatal, restored.colorFatal)
    assertEquals(original.colorSilent, restored.colorSilent)
    assertEquals(original.language, restored.language)
  }

  @Test
  fun testImportPreservesDeviceLocalPaths() {
    val base = Preferences.Settings(
      backgroundImage = "/local/bg.png",
      backgroundImageName = "bg.png",
      wallpaperVideo = "",
      wallpaperVideoName = "",
      fontPath = "/local/custom.ttf",
      customFontName = "MyFont.ttf",
    )
    val backupJson = """{"font_size": 10, "font_path": "/other/device/font.ttf", "background_image": "/other/bg.png"}"""
    val restored = SettingsBackup.importFromJson(backupJson, base)!!

    assertEquals(10, restored.fontSizeSp)
    assertEquals("/local/bg.png", restored.backgroundImage)
    assertEquals("bg.png", restored.backgroundImageName)
    assertEquals("/local/custom.ttf", restored.fontPath)
    assertEquals("MyFont.ttf", restored.customFontName)
  }

  @Test
  fun testImportClampsOutOfRangeValuesAndNormalizesColors() {
    val json = """
      {
        "font_size": 2,
        "scroll_speed": 999.0,
        "line_spacing_multiplier": 5.0,
        "text_opacity": 0.01,
        "background_color": "00ff00",
        "color_error": "not-a-color",
        "scroll_mode": "unknown_mode"
      }
    """.trimIndent()
    val restored = SettingsBackup.importFromJson(json)!!

    assertEquals(6, restored.fontSizeSp)
    assertEquals(50.0f, restored.scrollSpeed, 0.001f)
    assertEquals(2.2f, restored.lineSpacingMultiplier, 0.001f)
    assertEquals(0.2f, restored.textOpacity, 0.001f)
    assertEquals("#FF00FF00", restored.backgroundColor)
    assertEquals(Preferences.DEFAULT_COLOR_ERROR, restored.colorError)
    assertEquals(Preferences.SCROLL_MODE_SMOOTH, restored.scrollMode)
  }

  @Test
  fun testImportReturnsNullForMalformedJson() {
    assertNull(SettingsBackup.importFromJson(""))
    assertNull(SettingsBackup.importFromJson("not json"))
    assertNull(SettingsBackup.importFromJson("{unclosed"))
    assertNull(SettingsBackup.importFromJson("[]"))
    assertNull(SettingsBackup.importFromJson("{\"a\": 1} trailing"))
  }

  @Test
  fun testExportDoesNotLeakLocalFilePaths() {
    val settings = Preferences.Settings(
      backgroundImage = "/data/user/0/secret/bg.png",
      wallpaperVideo = "/data/user/0/secret/vid.mp4",
      fontPath = "/data/user/0/secret/font.ttf",
      customFontName = "secret.ttf",
    )
    val json = SettingsBackup.exportToJson(settings)
    assertTrue(!json.contains("/data/user/0/secret"))
    assertTrue(!json.contains("secret.ttf"))
  }
}
