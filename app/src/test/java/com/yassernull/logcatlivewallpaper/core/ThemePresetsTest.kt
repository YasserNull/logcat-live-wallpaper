package com.yassernull.logcatlivewallpaper.core

import com.yassernull.logcatlivewallpaper.utils.normalizeHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePresetsTest {
  @Test
  fun testAllPresetsHaveValidUniqueIdsAndNormalizedHexColors() {
    assertTrue(ThemePresets.all.isNotEmpty())
    val ids = ThemePresets.all.map { it.id }.toSet()
    assertEquals(ThemePresets.all.size, ids.size)

    for (preset in ThemePresets.all) {
      assertNotNull(preset.id, normalizeHex(preset.backgroundColor))
      assertNotNull(preset.id, normalizeHex(preset.verbose))
      assertNotNull(preset.id, normalizeHex(preset.debug))
      assertNotNull(preset.id, normalizeHex(preset.info))
      assertNotNull(preset.id, normalizeHex(preset.warning))
      assertNotNull(preset.id, normalizeHex(preset.error))
      assertNotNull(preset.id, normalizeHex(preset.fatal))
      assertNotNull(preset.id, normalizeHex(preset.silent))
    }
  }

  @Test
  fun testApplyToUpdatesOnlyColorFields() {
    val base = Preferences.Settings(
      fontSizeSp = 9,
      scrollSpeed = 3.5f,
      letterSpacing = 0.08f,
    )
    val matrix = ThemePresets.findById("matrix")!!
    val applied = matrix.applyTo(base)

    assertEquals(9, applied.fontSizeSp)
    assertEquals(3.5f, applied.scrollSpeed, 0.001f)
    assertEquals(0.08f, applied.letterSpacing, 0.001f)
    assertEquals(matrix.backgroundColor, applied.backgroundColor)
    assertEquals(matrix.info, applied.colorInfo)
    assertEquals(matrix.error, applied.colorError)
  }
}
