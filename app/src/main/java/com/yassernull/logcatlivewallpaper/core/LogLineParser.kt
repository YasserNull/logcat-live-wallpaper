/*
 * Parses raw logcat / terminal lines into priority level and optional syntax-highlight segments.
 */
package com.yassernull.logcatlivewallpaper.core

object LogLineParser {
  data class Segments(
    val prefix: String,
    val badge: String,
    val tag: String,
    val message: String,
    val priority: Char?,
  )

  fun extractPriority(line: String): Char? {
    val len = line.length
    var i = 0
    while (i < len) {
      val c = line[i]
      if (isPriorityChar(c)) {
        val isStart = (i == 0 || line[i - 1].isWhitespace())
        if (isStart && i + 1 < len) {
          val next = line[i + 1]
          if (next == '/' || next.isWhitespace()) {
            return c
          }
        }
      }
      i++
    }
    return null
  }

  fun isPriorityChar(c: Char): Boolean = c == 'V' || c == 'D' || c == 'I' || c == 'W' || c == 'E' || c == 'F' || c == 'S'

  fun isLevelVisible(line: String, visibleLevels: String): Boolean {
    if (visibleLevels.length >= 7) return true
    val p = extractPriority(line) ?: return true
    return visibleLevels.indexOf(p) >= 0
  }

  /**
   * Splits common logcat formats (tag/brief/time/threadtime) into prefix, priority badge, tag, and message.
   * Falls back to placing the full line in [Segments.message] when no logcat header is matched.
   */
  fun parseSegments(line: String): Segments {
    val len = line.length
    var i = 0
    while (i < len) {
      val c = line[i]
      if (isPriorityChar(c)) {
        val isStart = (i == 0 || line[i - 1].isWhitespace())
        if (isStart && i + 1 < len && line[i + 1] == '/') {
          val colonIdx = line.indexOf(':', startIndex = i + 2)
          if (colonIdx > i + 2) {
            val prefix = line.substring(0, i)
            val badge = line.substring(i, i + 2)
            val tag = line.substring(i + 2, colonIdx + 1)
            val message = line.substring(colonIdx + 1)
            return Segments(prefix, badge, tag, message, c)
          }
        }
      }
      i++
    }
    return Segments("", "", "", line, extractPriority(line))
  }
}
