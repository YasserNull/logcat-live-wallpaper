/*
 * Single source of truth for all bundled built-in fonts (including 15 Google Fonts).
 */
package com.yassernull.logcatlivewallpaper.core

object BuiltInFonts {
  data class FontOption(
    val id: String,
    val label: String,
    val assetPath: String?,
  )

  val all: List<FontOption> = listOf(
    FontOption(Preferences.FONT_CGA, "int10h.org (CGA)", "mx437_acer710_cga.ttf"),
    FontOption(Preferences.FONT_DEFAULT, "Default system font", null),
    FontOption(Preferences.FONT_UBUNTU, "Ubuntu Bold", "ubuntu.ttf"),
    // 15 popular Google Fonts (bundled in assets/fonts/)
    FontOption("__gfont_jetbrains_mono__", "JetBrains Mono", "fonts/jetbrains_mono.ttf"),
    FontOption("__gfont_fira_code__", "Fira Code", "fonts/fira_code.ttf"),
    FontOption("__gfont_source_code_pro__", "Source Code Pro", "fonts/source_code_pro.ttf"),
    FontOption("__gfont_roboto_mono__", "Roboto Mono", "fonts/roboto_mono.ttf"),
    FontOption("__gfont_ibm_plex_mono__", "IBM Plex Mono", "fonts/ibm_plex_mono.ttf"),
    FontOption("__gfont_space_mono__", "Space Mono", "fonts/space_mono.ttf"),
    FontOption("__gfont_inconsolata__", "Inconsolata", "fonts/inconsolata.ttf"),
    FontOption("__gfont_vt323__", "VT323 (Retro CRT)", "fonts/vt323.ttf"),
    FontOption("__gfont_press_start_2p__", "Press Start 2P (Pixel)", "fonts/press_start_2p.ttf"),
    FontOption("__gfont_share_tech_mono__", "Share Tech Mono", "fonts/share_tech_mono.ttf"),
    FontOption("__gfont_anonymous_pro__", "Anonymous Pro", "fonts/anonymous_pro.ttf"),
    FontOption("__gfont_cousine__", "Cousine", "fonts/cousine.ttf"),
    FontOption("__gfont_silkscreen__", "Silkscreen (Pixel)", "fonts/silkscreen.ttf"),
    FontOption("__gfont_roboto__", "Roboto", "fonts/roboto.ttf"),
    FontOption("__gfont_inter__", "Inter", "fonts/inter.ttf"),
  )

  fun findById(id: String): FontOption? = all.firstOrNull { it.id == id }

  fun isBuiltIn(id: String): Boolean = findById(id) != null
}
