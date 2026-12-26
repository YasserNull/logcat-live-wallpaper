/*
* Shows the full settings screen for wallpaper configuration.
*/
package com.yassernull.logcatlivewallpaper.ui.activities

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.yassernull.logcatlivewallpaper.R
import com.yassernull.logcatlivewallpaper.core.LogCatRenderer
import com.yassernull.logcatlivewallpaper.core.PermissionManager
import com.yassernull.logcatlivewallpaper.core.Preferences
import com.yassernull.logcatlivewallpaper.core.SettingsBackup
import com.yassernull.logcatlivewallpaper.ui.components.EffectsAndControlsSection
import com.yassernull.logcatlivewallpaper.ui.dialogs.ColorPickerDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.CommandEditorDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.FontPickerDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.FpsCapDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.LanguagePickerDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.PermissionPickerDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.ScrollModeDialog
import com.yassernull.logcatlivewallpaper.ui.dialogs.ThemePresetDialog
import com.yassernull.logcatlivewallpaper.ui.theme.LogCatLiveWallpaperTheme
import com.yassernull.logcatlivewallpaper.utils.ApplyStatusBarColor
import com.yassernull.logcatlivewallpaper.utils.ImageUtils
import com.yassernull.logcatlivewallpaper.utils.defaultColorForTarget
import com.yassernull.logcatlivewallpaper.utils.fontLabel
import com.yassernull.logcatlivewallpaper.utils.imageLabel
import com.yassernull.logcatlivewallpaper.utils.languageLabel
import com.yassernull.logcatlivewallpaper.utils.normalizeHex
import com.yassernull.logcatlivewallpaper.utils.parseColorSafe
import com.yassernull.logcatlivewallpaper.utils.permissionLabel
import com.yassernull.logcatlivewallpaper.utils.videoLabel
import java.io.File
import java.io.FileOutputStream

class SettingsActivity : ComponentActivity() {
  override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(com.yassernull.logcatlivewallpaper.utils.LocaleHelper.wrap(newBase))
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent {
      LogCatLiveWallpaperTheme {
        ApplyStatusBarColor(MaterialTheme.colorScheme.surface)
        val statusBarColor = MaterialTheme.colorScheme.surface
        Box(Modifier.fillMaxSize()) {
          SettingsScreen(onBack = { finish() })
          Box(
            Modifier
              .fillMaxWidth()
              .windowInsetsTopHeight(WindowInsets.statusBars)
              .background(statusBarColor)
              .align(Alignment.TopCenter),
          )
        }
      }
    }
  }

  override fun finish() {
    super.finish()
    @Suppress("DEPRECATION")
    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  private fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val noBgImageFallback = stringResource(R.string.settings_no_background_image)
    val noBgVideoFallback = stringResource(R.string.settings_no_wallpaper_video)
    val customFontFallback = stringResource(R.string.font_custom_fallback)
    val urlDonate = stringResource(R.string.url_donate)
    val urlSourceCode = stringResource(R.string.url_source_code)
    BackHandler(onBack = onBack)
    val current = remember { Preferences.getSettings(context) }
    var scrollSpeed by remember { mutableFloatStateOf(current.scrollSpeed) }
    var scrollMode by remember { mutableStateOf(current.scrollMode) }
    var logWidth by remember { mutableFloatStateOf(current.logWidth) }
    var logHeight by remember { mutableFloatStateOf(current.logHeight) }
    var logPositionX by remember { mutableFloatStateOf(current.logPositionX) }
    var logPositionY by remember { mutableFloatStateOf(current.logPositionY) }
    var logRotation by remember { mutableFloatStateOf(current.logRotation) }
    var fontSize by remember { mutableIntStateOf(current.fontSizeSp) }
    var lineSpacingMultiplier by remember { mutableFloatStateOf(current.lineSpacingMultiplier) }
    var letterSpacing by remember { mutableFloatStateOf(current.letterSpacing) }
    var textOpacity by remember { mutableFloatStateOf(current.textOpacity) }
    var backgroundDim by remember { mutableFloatStateOf(current.backgroundDim) }
    var targetFps by remember { mutableIntStateOf(current.targetFps) }
    var textShadow by remember { mutableStateOf(current.textShadow) }
    var edgeFade by remember { mutableStateOf(current.edgeFade) }
    var fadeInLines by remember { mutableStateOf(current.fadeInLines) }
    var crtScanlines by remember { mutableStateOf(current.crtScanlines) }
    var vignette by remember { mutableStateOf(current.vignette) }
    var showCursor by remember { mutableStateOf(current.showCursor) }
    var showHeader by remember { mutableStateOf(current.showHeader) }
    var syntaxHighlight by remember { mutableStateOf(current.syntaxHighlight) }
    var scrollDirection by remember { mutableStateOf(current.scrollDirection) }
    var textAlign by remember { mutableStateOf(current.textAlign) }
    var horizontalPaddingDp by remember { mutableFloatStateOf(current.horizontalPaddingDp) }
    var visibleLevels by remember { mutableStateOf(current.visibleLevels) }
    var demoMode by remember { mutableStateOf(current.demoMode) }
    var doubleTapAction by remember { mutableStateOf(current.doubleTapAction) }
    var pauseOnBatterySaver by remember { mutableStateOf(current.pauseOnBatterySaver) }
    var logcatCommand by remember { mutableStateOf(current.logcatCommand) }
    var permission by remember { mutableStateOf(current.permission) }
    var backgroundColor by remember { mutableStateOf(current.backgroundColor) }
    var backgroundImage by remember { mutableStateOf(current.backgroundImage) }
    var backgroundImageName by remember { mutableStateOf(current.backgroundImageName) }
    var wallpaperVideo by remember { mutableStateOf(current.wallpaperVideo) }
    var wallpaperVideoName by remember { mutableStateOf(current.wallpaperVideoName) }
    var fontPath by remember { mutableStateOf(current.fontPath) }
    var customFontName by remember { mutableStateOf(current.customFontName) }
    var wrapWord by remember { mutableStateOf(current.wrapWord) }
    var blankLineBetweenEntries by remember { mutableStateOf(current.blankLineBetweenEntries) }
    var colorVerbose by remember { mutableStateOf(current.colorVerbose) }
    var colorDebug by remember { mutableStateOf(current.colorDebug) }
    var colorInfo by remember { mutableStateOf(current.colorInfo) }
    var colorWarning by remember { mutableStateOf(current.colorWarning) }
    var colorError by remember { mutableStateOf(current.colorError) }
    var colorFatal by remember { mutableStateOf(current.colorFatal) }
    var colorSilent by remember { mutableStateOf(current.colorSilent) }
    var language by remember { mutableStateOf(current.language) }

    var showCommandEditor by remember { mutableStateOf(false) }
    var draftCommand by remember { mutableStateOf(current.logcatCommand) }
    var showScrollModePicker by remember { mutableStateOf(false) }
    var showFpsCapPicker by remember { mutableStateOf(false) }
    var showThemePresetPicker by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var showPermissionPicker by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var colorPickerTarget by remember { mutableStateOf("background") }
    var draftBackgroundHex by remember { mutableStateOf(current.backgroundColor) }
    var colorPickerBrightness by remember {
      val hsv = FloatArray(3)
      Color.colorToHSV(parseColorSafe(current.backgroundColor, Color.BLACK), hsv)
      mutableFloatStateOf(hsv[2])
    }
    val sizePositionLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.StartActivityForResult(),
    ) {
      val latest = Preferences.getSettings(context)
      logWidth = latest.logWidth
      logHeight = latest.logHeight
      logPositionX = latest.logPositionX
      logPositionY = latest.logPositionY
      logRotation = latest.logRotation
    }

    fun buildCurrentSettings(): Preferences.Settings {
      val latestSettings = Preferences.getSettings(context)
      return Preferences.Settings(
        scrollSpeed = scrollSpeed,
        scrollMode = scrollMode,
        logWidth = latestSettings.logWidth,
        logHeight = latestSettings.logHeight,
        logPositionX = latestSettings.logPositionX,
        logPositionY = latestSettings.logPositionY,
        logRotation = latestSettings.logRotation,
        fontSizeSp = fontSize,
        lineSpacingMultiplier = lineSpacingMultiplier,
        letterSpacing = letterSpacing,
        textOpacity = textOpacity,
        backgroundDim = backgroundDim,
        targetFps = targetFps,
        textShadow = textShadow,
        edgeFade = edgeFade,
        fadeInLines = fadeInLines,
        crtScanlines = crtScanlines,
        vignette = vignette,
        showCursor = showCursor,
        showHeader = showHeader,
        syntaxHighlight = syntaxHighlight,
        scrollDirection = scrollDirection,
        textAlign = textAlign,
        horizontalPaddingDp = horizontalPaddingDp,
        visibleLevels = visibleLevels,
        demoMode = demoMode,
        doubleTapAction = doubleTapAction,
        pauseOnBatterySaver = pauseOnBatterySaver,
        logcatCommand = logcatCommand,
        permission = permission,
        backgroundColor = backgroundColor,
        backgroundImage = backgroundImage,
        backgroundImageName = backgroundImageName,
        fontPath = fontPath,
        customFontName = customFontName,
        wrapWord = wrapWord,
        blankLineBetweenEntries = blankLineBetweenEntries,
        colorVerbose = colorVerbose,
        colorDebug = colorDebug,
        colorInfo = colorInfo,
        colorWarning = colorWarning,
        colorError = colorError,
        colorFatal = colorFatal,
        colorSilent = colorSilent,
        language = language,
        wallpaperVideo = wallpaperVideo,
        wallpaperVideoName = wallpaperVideoName,
      )
    }

    fun saveSettings() {
      Preferences.saveSettings(context, buildCurrentSettings())
    }

    fun applyImportedSettings(imported: Preferences.Settings) {
      scrollSpeed = imported.scrollSpeed
      scrollMode = imported.scrollMode
      logWidth = imported.logWidth
      logHeight = imported.logHeight
      logPositionX = imported.logPositionX
      logPositionY = imported.logPositionY
      logRotation = imported.logRotation
      fontSize = imported.fontSizeSp
      lineSpacingMultiplier = imported.lineSpacingMultiplier
      letterSpacing = imported.letterSpacing
      textOpacity = imported.textOpacity
      backgroundDim = imported.backgroundDim
      targetFps = imported.targetFps
      textShadow = imported.textShadow
      edgeFade = imported.edgeFade
      fadeInLines = imported.fadeInLines
      crtScanlines = imported.crtScanlines
      vignette = imported.vignette
      showCursor = imported.showCursor
      showHeader = imported.showHeader
      syntaxHighlight = imported.syntaxHighlight
      scrollDirection = imported.scrollDirection
      textAlign = imported.textAlign
      horizontalPaddingDp = imported.horizontalPaddingDp
      visibleLevels = imported.visibleLevels
      demoMode = imported.demoMode
      doubleTapAction = imported.doubleTapAction
      pauseOnBatterySaver = imported.pauseOnBatterySaver
      logcatCommand = imported.logcatCommand
      permission = imported.permission
      backgroundColor = imported.backgroundColor
      fontPath = imported.fontPath
      customFontName = imported.customFontName
      wrapWord = imported.wrapWord
      blankLineBetweenEntries = imported.blankLineBetweenEntries
      colorVerbose = imported.colorVerbose
      colorDebug = imported.colorDebug
      colorInfo = imported.colorInfo
      colorWarning = imported.colorWarning
      colorError = imported.colorError
      colorFatal = imported.colorFatal
      colorSilent = imported.colorSilent
      language = imported.language
      Preferences.saveSettings(context, imported)
    }

    fun getTargetColor(): String = when (colorPickerTarget) {
      "verbose" -> colorVerbose
      "debug" -> colorDebug
      "info" -> colorInfo
      "warning" -> colorWarning
      "error" -> colorError
      "fatal" -> colorFatal
      "silent" -> colorSilent
      else -> backgroundColor
    }

    fun setTargetColor(hex: String, updateDraft: Boolean = true) {
      when (colorPickerTarget) {
        "verbose" -> colorVerbose = hex
        "debug" -> colorDebug = hex
        "info" -> colorInfo = hex
        "warning" -> colorWarning = hex
        "error" -> colorError = hex
        "fatal" -> colorFatal = hex
        "silent" -> colorSilent = hex
        else -> backgroundColor = hex
      }
      if (updateDraft) {
        draftBackgroundHex = hex
      }
      saveSettings()
    }

    fun updateTargetBrightness(value: Float) {
      val hsv = FloatArray(3)
      Color.colorToHSV(parseColorSafe(getTargetColor(), Color.BLACK), hsv)
      hsv[2] = value
      val hex = "#%08X".format(Color.HSVToColor(hsv))
      setTargetColor(hex)
      colorPickerBrightness = value
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.GetContent(),
    ) { uri ->
      uri?.let { selectedUri ->
        val oldVideo = wallpaperVideo
        Thread {
          try {
            val name = context.contentResolver
              .query(selectedUri, null, null, null, null)
              ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
              }
              ?: noBgImageFallback
            val inputStream = context.contentResolver.openInputStream(selectedUri) ?: return@Thread
            val tempFile = File(context.filesDir, "bg_image_tmp_${System.currentTimeMillis()}")
            tempFile.outputStream().use { output ->
              inputStream.use { input ->
                input.copyTo(output)
              }
            }
            val mimeType = context.contentResolver.getType(selectedUri)
            val isGif = ImageUtils.isGif(tempFile) ||
              mimeType?.equals("image/gif", ignoreCase = true) == true ||
              name.endsWith(".gif", ignoreCase = true)
            val extension = when {
              isGif -> "gif"
              name.contains('.') -> name.substringAfterLast('.', "png").ifBlank { "png" }
              mimeType?.startsWith("image/") == true -> mimeType.substringAfter("image/")
              else -> "png"
            }
            val file = File(context.filesDir, "bg_image_${System.currentTimeMillis()}.$extension")
            if (!tempFile.renameTo(file)) {
              tempFile.copyTo(file, overwrite = true)
              tempFile.delete()
            }
            context.filesDir.listFiles { f ->
              f.name.startsWith("bg_image_") && f.absolutePath != file.absolutePath
            }?.forEach { f -> f.delete() }
            if (oldVideo.isNotEmpty()) {
              runCatching { File(oldVideo).delete() }
            }

            runOnUiThread {
              if (oldVideo.isNotEmpty()) {
                wallpaperVideo = ""
                wallpaperVideoName = ""
              }
              backgroundImage = file.absolutePath
              backgroundImageName = name
              saveSettings()
            }
          } catch (_: Exception) {}
        }.start()
      }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.GetContent(),
    ) { uri ->
      uri?.let { selectedUri ->
        val oldImage = backgroundImage
        Thread {
          try {
            val name = context.contentResolver
              .query(selectedUri, null, null, null, null)
              ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
              }
              ?: noBgVideoFallback
            val inputStream = context.contentResolver.openInputStream(selectedUri) ?: return@Thread
            val tempFile = File(context.filesDir, "bg_video_tmp_${System.currentTimeMillis()}")
            tempFile.outputStream().use { output ->
              inputStream.use { input ->
                input.copyTo(output)
              }
            }
            if (!tempFile.exists() || tempFile.length() == 0L) {
              tempFile.delete()
              return@Thread
            }
            val mimeType = context.contentResolver.getType(selectedUri)
            val extension = when {
              name.contains('.') -> name.substringAfterLast('.', "mp4").ifBlank { "mp4" }
              mimeType?.startsWith("video/") == true -> mimeType.substringAfter("video/")
              else -> "mp4"
            }
            val file = File(context.filesDir, "bg_video_${System.currentTimeMillis()}.$extension")
            if (!tempFile.renameTo(file)) {
              tempFile.copyTo(file, overwrite = true)
              tempFile.delete()
            }
            context.filesDir.listFiles { f ->
              f.name.startsWith("bg_video_") && f.absolutePath != file.absolutePath
            }?.forEach { f -> f.delete() }
            if (oldImage.isNotEmpty()) {
              runCatching { File(oldImage).delete() }
            }

            runOnUiThread {
              if (oldImage.isNotEmpty()) {
                backgroundImage = ""
                backgroundImageName = ""
              }
              wallpaperVideo = file.absolutePath
              wallpaperVideoName = name
              saveSettings()
            }
          } catch (_: Exception) {}
        }.start()
      }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocument(),
    ) { uri ->
      uri?.let { selectedUri ->
        Thread {
          try {
            val name = context.contentResolver
              .query(selectedUri, null, null, null, null)
              ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
              }
              ?: customFontFallback
            val inputStream = context.contentResolver.openInputStream(selectedUri) ?: return@Thread
            val extension = name.substringAfterLast('.', "ttf").ifBlank { "ttf" }
            val file = File(context.filesDir, "custom_font_${System.currentTimeMillis()}.$extension")
            inputStream.use { input ->
              FileOutputStream(file).use { output ->
                input.copyTo(output)
              }
            }
            context.filesDir.listFiles { f ->
              f.name.startsWith("custom_font_") && f.absolutePath != file.absolutePath
            }?.forEach { f -> f.delete() }

            runOnUiThread {
              fontPath = file.absolutePath
              customFontName = name
              saveSettings()
            }
          } catch (_: Exception) {}
        }.start()
      }
    }

    val exportSuccessMsg = stringResource(R.string.backup_export_success)
    val exportFailedMsg = stringResource(R.string.backup_export_failed)
    val importSuccessMsg = stringResource(R.string.backup_import_success)
    val importFailedMsg = stringResource(R.string.backup_import_failed)

    val exportSettingsLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      uri?.let { targetUri ->
        val json = SettingsBackup.exportToJson(buildCurrentSettings())
        Thread {
          val ok = runCatching {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
              out.flush()
            } ?: error("Cannot open output stream")
          }.isSuccess
          runOnUiThread {
            Toast.makeText(
              context,
              if (ok) exportSuccessMsg else exportFailedMsg,
              Toast.LENGTH_SHORT,
            ).show()
          }
        }.start()
      }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.OpenDocument(),
    ) { uri ->
      uri?.let { sourceUri ->
        val baseSettings = buildCurrentSettings()
        Thread {
          val imported = runCatching {
            val content = context.contentResolver.openInputStream(sourceUri)?.use { input ->
              input.readBytes().toString(Charsets.UTF_8)
            } ?: return@runCatching null
            SettingsBackup.importFromJson(content, baseSettings)
          }.getOrNull()
          runOnUiThread {
            if (imported != null) {
              applyImportedSettings(imported)
              Toast.makeText(context, importSuccessMsg, Toast.LENGTH_SHORT).show()
            } else {
              Toast.makeText(context, importFailedMsg, Toast.LENGTH_SHORT).show()
            }
          }
        }.start()
      }
    }

    Scaffold(
      topBar = {
        CenterAlignedTopAppBar(
          title = { Text(stringResource(R.string.menu_settings)) },
          navigationIcon = {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
            }
          },
        )
      },
    ) { padding ->
      val previewSnapshot = buildCurrentSettings().copy(
        logWidth = 0f,
        logHeight = 0f,
        logPositionX = 0f,
        logPositionY = 0f,
        logRotation = 0f,
        fadeInLines = false,
      )
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
      ) {
        SettingsLivePreview(
          settings = previewSnapshot,
          modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
        )
        HorizontalDivider()
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        ) {
          SectionHeader(stringResource(R.string.settings_language))
          Column {
            Button(
              onClick = { showLanguagePicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_language),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = languageLabel(language),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }

          SectionHeader(stringResource(R.string.settings_section_scroll))
          Column {
            Text(
              text = stringResource(R.string.settings_scroll_speed, scrollSpeed),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = scrollSpeed,
              onValueChange = {
                scrollSpeed = it
                saveSettings()
              },
              valueRange = 0.5f..50.0f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
          Column {
            Button(
              onClick = { showScrollModePicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_scroll_mode),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = when (scrollMode) {
                    Preferences.SCROLL_MODE_TERMINAL -> stringResource(R.string.scroll_mode_terminal)
                    else -> stringResource(R.string.scroll_mode_smooth)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            Button(
              onClick = { showFpsCapPicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_fps_cap),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = if (targetFps == 0) stringResource(R.string.fps_auto) else "$targetFps FPS",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            SettingsToggleRow(
              title = stringResource(R.string.settings_edge_fade),
              checked = edgeFade,
              onCheckedChange = {
                edgeFade = it
                saveSettings()
              },
            )
          }
          Column {
            SettingsToggleRow(
              title = stringResource(R.string.settings_fade_in_lines),
              checked = fadeInLines,
              onCheckedChange = {
                fadeInLines = it
                saveSettings()
              },
            )
          }

          SectionHeader(stringResource(R.string.settings_section_font))
          Column {
            Text(
              text = stringResource(R.string.settings_font_size, fontSize),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = fontSize.toFloat(),
              onValueChange = {
                fontSize = it.toInt().coerceIn(6, 32)
                saveSettings()
              },
              valueRange = 6f..32f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
          Column {
            Text(
              text = stringResource(R.string.settings_line_spacing, lineSpacingMultiplier),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = lineSpacingMultiplier,
              onValueChange = {
                lineSpacingMultiplier = it
                saveSettings()
              },
              valueRange = 0.9f..2.2f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
          Column {
            Text(
              text = stringResource(R.string.settings_letter_spacing, letterSpacing),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = letterSpacing,
              onValueChange = {
                letterSpacing = it
                saveSettings()
              },
              valueRange = -0.05f..0.25f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
          Column {
            Text(
              text = stringResource(R.string.settings_text_opacity, (textOpacity * 100).toInt()),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = textOpacity,
              onValueChange = {
                textOpacity = it
                saveSettings()
              },
              valueRange = 0.2f..1.0f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }
          Column {
            Button(
              onClick = { showFontPicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_change_font),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = fontLabel(context, fontPath, customFontName),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            SettingsToggleRow(
              title = stringResource(R.string.settings_wrap_word),
              checked = wrapWord,
              onCheckedChange = {
                wrapWord = it
                saveSettings()
              },
            )
          }
          Column {
            SettingsToggleRow(
              title = stringResource(R.string.settings_blank_line_between_entries),
              checked = blankLineBetweenEntries,
              onCheckedChange = {
                blankLineBetweenEntries = it
                saveSettings()
              },
            )
          }
          Column {
            SettingsToggleRow(
              title = stringResource(R.string.settings_text_shadow),
              checked = textShadow,
              onCheckedChange = {
                textShadow = it
                saveSettings()
              },
            )
          }

          SectionHeader(stringResource(R.string.settings_section_background))
          Column {
            Button(
              onClick = {
                sizePositionLauncher.launch(Intent(context, SizePositionActivity::class.java))
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_change_size_position),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "${logWidth.toInt()} x ${logHeight.toInt()}  ${logPositionX.toInt()}, ${logPositionY.toInt()}  ${logRotation.toInt()}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          val isVideoSelected = wallpaperVideo.isNotEmpty()
          val isImageSelected = backgroundImage.isNotEmpty()
          val disabledBgColor = androidx.compose.ui.graphics.Color(0xFF262626)
          val disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

          Column {
            Button(
              onClick = {
                if (!isVideoSelected) {
                  imagePickerLauncher.launch("image/*")
                }
              },
              enabled = !isVideoSelected,
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isVideoSelected) disabledBgColor else MaterialTheme.colorScheme.surface,
                contentColor = if (isVideoSelected) disabledTextColor else MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = disabledBgColor,
                disabledContentColor = disabledTextColor,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.Start,
                ) {
                  Text(
                    text = stringResource(R.string.settings_change_background_image),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = imageLabel(context, backgroundImage, backgroundImageName),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isVideoSelected) disabledTextColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                  )
                }
                if (backgroundImage.isNotEmpty()) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(R.string.action_clear_image),
                    modifier = Modifier.clickable {
                      runCatching { File(backgroundImage).delete() }
                      backgroundImage = ""
                      backgroundImageName = ""
                      saveSettings()
                    },
                  )
                }
              }
            }
          }
          Column {
            Button(
              onClick = {
                if (!isImageSelected) {
                  videoPickerLauncher.launch("video/*")
                }
              },
              enabled = !isImageSelected,
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isImageSelected) disabledBgColor else MaterialTheme.colorScheme.surface,
                contentColor = if (isImageSelected) disabledTextColor else MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = disabledBgColor,
                disabledContentColor = disabledTextColor,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.Start,
                ) {
                  Text(
                    text = stringResource(R.string.settings_wallpaper_video),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = videoLabel(context, wallpaperVideo, wallpaperVideoName),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isImageSelected) disabledTextColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                  )
                }
                if (wallpaperVideo.isNotEmpty()) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(R.string.action_clear_video),
                    modifier = Modifier.clickable {
                      runCatching { File(wallpaperVideo).delete() }
                      wallpaperVideo = ""
                      wallpaperVideoName = ""
                      saveSettings()
                    },
                  )
                }
              }
            }
          }
          Column {
            Button(
              onClick = {
                colorPickerTarget = "background"
                val hsv = FloatArray(3)
                Color.colorToHSV(parseColorSafe(backgroundColor, Color.BLACK), hsv)
                colorPickerBrightness = hsv[2]
                draftBackgroundHex = backgroundColor
                showColorPicker = true
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.Start,
                ) {
                  Text(
                    text = stringResource(R.string.settings_change_background_color),
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = backgroundColor,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                  )
                }
                Surface(
                  color = androidx.compose.ui.graphics.Color(parseColorSafe(backgroundColor, Color.BLACK)),
                  shape = CircleShape,
                  modifier = Modifier.size(20.dp),
                ) {}
              }
            }
          }
          Column {
            Text(
              text = stringResource(R.string.settings_background_dim, (backgroundDim * 100).toInt()),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Slider(
              value = backgroundDim,
              onValueChange = {
                backgroundDim = it
                saveSettings()
              },
              valueRange = 0f..0.85f,
              modifier = Modifier.padding(horizontal = 24.dp),
            )
          }

          SectionHeader(stringResource(R.string.settings_log_level_colors))
          Column {
            Button(
              onClick = { showThemePresetPicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_theme_preset),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.settings_theme_preset_summary),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            val logLevels = listOf(
              Triple("verbose", stringResource(R.string.settings_color_verbose), colorVerbose),
              Triple("debug", stringResource(R.string.settings_color_debug), colorDebug),
              Triple("info", stringResource(R.string.settings_color_info), colorInfo),
              Triple("warning", stringResource(R.string.settings_color_warning), colorWarning),
              Triple("error", stringResource(R.string.settings_color_error), colorError),
              Triple("fatal", stringResource(R.string.settings_color_fatal), colorFatal),
              Triple("silent", stringResource(R.string.settings_color_silent), colorSilent),
            )

            logLevels.forEach { (target, label, color) ->
              Button(
                onClick = {
                  colorPickerTarget = target
                  val hsv = FloatArray(3)
                  Color.colorToHSV(parseColorSafe(color, Color.BLACK), hsv)
                  colorPickerBrightness = hsv[2]
                  draftBackgroundHex = color
                  showColorPicker = true
                },
                shape = RectangleShape,
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.surface,
                  contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = color,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                  }
                  Surface(
                    color = androidx.compose.ui.graphics.Color(parseColorSafe(color, Color.BLACK)),
                    shape = CircleShape,
                    modifier = Modifier.size(20.dp),
                  ) {}
                }
              }
            }
          }

          EffectsAndControlsSection(
            crtScanlines = crtScanlines,
            vignette = vignette,
            showCursor = showCursor,
            showHeader = showHeader,
            syntaxHighlight = syntaxHighlight,
            scrollDirection = scrollDirection,
            textAlign = textAlign,
            horizontalPaddingDp = horizontalPaddingDp,
            visibleLevels = visibleLevels,
            demoMode = demoMode,
            doubleTapAction = doubleTapAction,
            pauseOnBatterySaver = pauseOnBatterySaver,
            onCrtScanlinesChanged = {
              crtScanlines = it
              saveSettings()
            },
            onVignetteChanged = {
              vignette = it
              saveSettings()
            },
            onShowCursorChanged = {
              showCursor = it
              saveSettings()
            },
            onShowHeaderChanged = {
              showHeader = it
              saveSettings()
            },
            onSyntaxHighlightChanged = {
              syntaxHighlight = it
              saveSettings()
            },
            onScrollDirectionChanged = {
              scrollDirection = it
              saveSettings()
            },
            onTextAlignChanged = {
              textAlign = it
              saveSettings()
            },
            onHorizontalPaddingChanged = {
              horizontalPaddingDp = it
              saveSettings()
            },
            onVisibleLevelsChanged = {
              visibleLevels = it
              saveSettings()
            },
            onDemoModeChanged = {
              demoMode = it
              saveSettings()
            },
            onDoubleTapActionChanged = {
              doubleTapAction = it
              saveSettings()
            },
            onPauseOnBatterySaverChanged = {
              pauseOnBatterySaver = it
              saveSettings()
            },
          )

          SectionHeader(stringResource(R.string.settings_section_advanced))
          Column {
            Button(
              onClick = {
                draftCommand = logcatCommand
                showCommandEditor = true
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_customize_command),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = logcatCommand.ifBlank { Preferences.DEFAULT_LOGCAT_COMMAND },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            Button(
              onClick = { showPermissionPicker = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_permission),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = permissionLabel(context, permission),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }

          SectionHeader(stringResource(R.string.settings_section_backup))
          Column {
            Button(
              onClick = {
                exportSettingsLauncher.launch("logcat_wallpaper_settings.json")
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_export),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.settings_export_summary),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            Button(
              onClick = {
                importSettingsLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_import),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.settings_import_summary),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column {
            Button(
              onClick = { showResetAllConfirm = true },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.settings_reset_all),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.settings_reset_all_summary),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
              }
            }
          }

          SectionHeader(stringResource(R.string.settings_section_about))
          Column {
            Button(
              onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlDonate))
                context.startActivity(intent)
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.menu_donate),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.url_donate),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
              }
            }
          }
          Column {
            Button(
              onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlSourceCode))
                context.startActivity(intent)
              },
              shape = RectangleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              contentPadding = PaddingValues(0.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.Start,
              ) {
                Text(
                  text = stringResource(R.string.menu_source_code),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = stringResource(R.string.url_source_code),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
              }
            }
          }
        }
      }
    }

    if (showFpsCapPicker) {
      FpsCapDialog(
        selectedFps = targetFps,
        onFpsSelected = { fps ->
          targetFps = fps
          saveSettings()
          showFpsCapPicker = false
        },
        onDismiss = { showFpsCapPicker = false },
      )
    }
    if (showThemePresetPicker) {
      ThemePresetDialog(
        onPresetSelected = { preset ->
          val updated = preset.applyTo(buildCurrentSettings())
          backgroundColor = updated.backgroundColor
          colorVerbose = updated.colorVerbose
          colorDebug = updated.colorDebug
          colorInfo = updated.colorInfo
          colorWarning = updated.colorWarning
          colorError = updated.colorError
          colorFatal = updated.colorFatal
          colorSilent = updated.colorSilent
          saveSettings()
          showThemePresetPicker = false
        },
        onDismiss = { showThemePresetPicker = false },
      )
    }
    if (showResetAllConfirm) {
      AlertDialog(
        onDismissRequest = { showResetAllConfirm = false },
        title = { Text(stringResource(R.string.settings_reset_all)) },
        text = { Text(stringResource(R.string.settings_reset_all_confirm)) },
        confirmButton = {
          TextButton(
            onClick = {
              val defaults = Preferences.Settings(
                backgroundImage = backgroundImage,
                backgroundImageName = backgroundImageName,
                wallpaperVideo = wallpaperVideo,
                wallpaperVideoName = wallpaperVideoName,
                language = language,
                permission = permission,
              )
              applyImportedSettings(defaults)
              showResetAllConfirm = false
            },
          ) {
            Text(stringResource(R.string.action_reset))
          }
        },
        dismissButton = {
          TextButton(onClick = { showResetAllConfirm = false }) {
            Text(stringResource(R.string.action_cancel))
          }
        },
      )
    }

    if (showColorPicker) {
      ColorPickerDialog(
        target = colorPickerTarget,
        targetColor = getTargetColor(),
        draftHex = draftBackgroundHex,
        brightness = colorPickerBrightness,
        onDismiss = { showColorPicker = false },
        onDraftHexChanged = { value ->
          draftBackgroundHex = value
          normalizeHex(value)?.let { hex ->
            setTargetColor(hex, updateDraft = false)
            val hsv = FloatArray(3)
            Color.colorToHSV(parseColorSafe(hex, Color.BLACK), hsv)
            colorPickerBrightness = hsv[2]
          }
        },
        onColorChanged = { hex, updateDraft -> setTargetColor(hex, updateDraft) },
        onBrightnessChanged = { updateTargetBrightness(it) },
        onReset = {
          val defaultHex = defaultColorForTarget(colorPickerTarget)
          setTargetColor(defaultHex)
          val hsv = FloatArray(3)
          Color.colorToHSV(parseColorSafe(defaultHex, Color.BLACK), hsv)
          colorPickerBrightness = hsv[2]
        },
      )
    }
    if (showCommandEditor) {
      CommandEditorDialog(
        command = draftCommand,
        onCommandChanged = { draftCommand = it },
        onReset = { draftCommand = Preferences.DEFAULT_LOGCAT_COMMAND },
        onSave = {
          logcatCommand = draftCommand.ifBlank { Preferences.DEFAULT_LOGCAT_COMMAND }
          saveSettings()
          showCommandEditor = false
        },
        onDismiss = { showCommandEditor = false },
      )
    }
    if (showScrollModePicker) {
      ScrollModeDialog(
        selectedMode = scrollMode,
        onModeSelected = { mode ->
          scrollMode = mode
          saveSettings()
          showScrollModePicker = false
        },
        onDismiss = { showScrollModePicker = false },
      )
    }
    if (showPermissionPicker) {
      PermissionPickerDialog(
        selectedMethod = permission,
        onMethodSelected = { method ->
          showPermissionPicker = false
          if (method == "none") {
            permission = method
            saveSettings()
          } else {
            val grantedNow = PermissionManager.activate(method) { granted ->
              if (granted) {
                runOnUiThread {
                  permission = method
                  saveSettings()
                }
              }
            }
            if (grantedNow) {
              permission = method
              saveSettings()
            }
          }
        },
        onDismiss = { showPermissionPicker = false },
      )
    }
    if (showFontPicker) {
      FontPickerDialog(
        selectedFontPath = fontPath,
        onBuiltInFontSelected = { path ->
          fontPath = path
          customFontName = ""
          saveSettings()
          showFontPicker = false
        },
        onCustomFontSelected = {
          showFontPicker = false
          fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*"))
        },
        onDismiss = { showFontPicker = false },
      )
    }
    if (showLanguagePicker) {
      LanguagePickerDialog(
        selectedLanguage = language,
        onLanguageSelected = { lang ->
          language = lang
          saveSettings()
          showLanguagePicker = false
          val intent = Intent(context, SettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
          }
          context.startActivity(intent)
          (context as? ComponentActivity)?.finish()
          @Suppress("DEPRECATION")
          (context as? ComponentActivity)?.overridePendingTransition(0, 0)
        },
        onDismiss = { showLanguagePicker = false },
      )
    }
  }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 8.dp),
  )
}

@Composable
private fun SettingsToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 64.dp)
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 24.dp, vertical = 10.dp),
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

@Composable
private fun SettingsLivePreview(
  settings: Preferences.Settings,
  modifier: Modifier = Modifier,
) {
  val sampleLines = remember {
    listOf(
      "V/SurfaceFlinger: vsync offset=0.4ms mode=120Hz",
      "D/LogCatWallpaper: renderer initialized (smooth mode)",
      "I/ActivityManager: Start proc com.yassernull.logcat",
      "W/WindowManager: Frame budget nearly exceeded (15.8ms)",
      "E/AudioTrack: buffer underrun detected on output stream",
      "F/libc: Fatal signal 6 (SIGABRT) in test_process",
      "S/SystemGuard: silent policy check completed",
    )
  }
  AndroidView(
    modifier = modifier,
    factory = { ctx ->
      val renderer = LogCatRenderer(ctx)
      object : android.view.View(ctx) {
        init {
          tag = renderer
          renderer.updateSettings(settings)
          sampleLines.forEach { renderer.enqueueLine(it) }
        }

        override fun onDraw(canvas: android.graphics.Canvas) {
          super.onDraw(canvas)
          val needsMore = renderer.draw(canvas)
          if (needsMore) {
            postInvalidateOnAnimation()
          }
        }
      }
    },
    update = { view ->
      val renderer = view.tag as? LogCatRenderer ?: return@AndroidView
      renderer.updateSettings(settings)
      view.invalidate()
    },
  )
}
