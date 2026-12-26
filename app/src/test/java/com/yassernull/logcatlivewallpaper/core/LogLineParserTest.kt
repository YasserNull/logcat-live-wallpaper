package com.yassernull.logcatlivewallpaper.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogLineParserTest {
  @Test
  fun testExtractPriorityCommonFormats() {
    assertEquals('E', LogLineParser.extractPriority("E/ActivityManager: Process died"))
    assertEquals('D', LogLineParser.extractPriority("12-26 15:00:01.234  1234  5678 D MyTag: hello"))
    assertEquals('W', LogLineParser.extractPriority("W/ThermalEngine: temp high"))
    assertEquals('I', LogLineParser.extractPriority("I/kernel: boot ok"))
    assertEquals('V', LogLineParser.extractPriority("V/Choreographer: vsync"))
    assertEquals('F', LogLineParser.extractPriority("F/libc: fatal"))
    assertEquals('S', LogLineParser.extractPriority("S/Policy: silent"))
    assertNull(LogLineParser.extractPriority("plain output without priority"))
  }

  @Test
  fun testIsLevelVisibleFiltering() {
    assertTrue(LogLineParser.isLevelVisible("E/Tag: boom", "WEF"))
    assertFalse(LogLineParser.isLevelVisible("D/Tag: debug", "WEF"))
    assertFalse(LogLineParser.isLevelVisible("V/Tag: verbose", "IWE"))
    assertTrue(LogLineParser.isLevelVisible("plain line", "E"))
    assertTrue(LogLineParser.isLevelVisible("D/Tag: debug", Preferences.ALL_LOG_LEVELS))
  }

  @Test
  fun testParseSegmentsSplitsTagAndMessage() {
    val seg = LogLineParser.parseSegments("12-26 15:00 W/WindowManager: slow frame")
    assertEquals("12-26 15:00 ", seg.prefix)
    assertEquals("W/", seg.badge)
    assertEquals("WindowManager:", seg.tag)
    assertEquals(" slow frame", seg.message)
    assertEquals('W', seg.priority)
  }

  @Test
  fun testParseSegmentsFallbackForNonLogcatLine() {
    val seg = LogLineParser.parseSegments("uptime: 42 days")
    assertEquals("", seg.prefix)
    assertEquals("", seg.badge)
    assertEquals("", seg.tag)
    assertEquals("uptime: 42 days", seg.message)
  }

  @Test
  fun testDemoLogGeneratorProducesValidLines() {
    DemoLogGenerator.reset()
    val first = DemoLogGenerator.nextLine()
    val second = DemoLogGenerator.nextLine()
    assertTrue(first.isNotBlank())
    assertTrue(second.isNotBlank())
    assertTrue(first != second)
    assertEquals('I', LogLineParser.extractPriority(first))
  }
}
