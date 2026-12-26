package com.yassernull.logcatlivewallpaper.utils

import com.yassernull.logcatlivewallpaper.core.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsFormatUtilsTest {
  @Test
  fun testNormalizeHexAcceptsSixAndEightDigits() {
    assertEquals("#FF00AAFF", normalizeHex("00aaff"))
    assertEquals("#FF00AAFF", normalizeHex(" #00aaff "))
    assertEquals("#80112233", normalizeHex("#80112233"))
  }

  @Test
  fun testNormalizeHexRejectsInvalidStrings() {
    assertNull(normalizeHex(""))
    assertNull(normalizeHex("#123"))
    assertNull(normalizeHex("#1234567"))
    assertNull(normalizeHex("#ZZZZZZ"))
  }

  @Test
  fun testDefaultColorForTarget() {
    assertEquals(Preferences.DEFAULT_COLOR_VERBOSE, defaultColorForTarget("verbose"))
    assertEquals(Preferences.DEFAULT_COLOR_ERROR, defaultColorForTarget("error"))
    assertEquals("#FF000000", defaultColorForTarget("background"))
  }
}
