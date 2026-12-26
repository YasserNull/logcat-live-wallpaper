/*
 * Runs the live wallpaper engine and logcat reader.
 */
package com.yassernull.logcatlivewallpaper.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.WindowManager
import com.yassernull.logcatlivewallpaper.core.DemoLogGenerator
import com.yassernull.logcatlivewallpaper.core.LogCatRenderer
import com.yassernull.logcatlivewallpaper.core.PermissionManager
import com.yassernull.logcatlivewallpaper.core.Preferences
import com.yassernull.logcatlivewallpaper.core.ThemePresets
import java.io.BufferedReader
import java.io.InputStreamReader

class LogCatWallpaperService : WallpaperService() {
  override fun onCreateEngine(): Engine = LogCatEngine()

  inner class LogCatEngine :
    Engine(),
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val tag = "LogCatWallpaperService"
    private val renderer = LogCatRenderer(this@LogCatWallpaperService)
    private var logcatHandle: PermissionManager.LogcatHandle? = null
    private var readerThread: Thread? = null
    private var cachedMaxRefreshRate = 120f
    private var videoOverlayRenderer: VideoOverlayRenderer? = null
    private var currentSurfaceWidth = 0
    private var currentSurfaceHeight = 0

    @Volatile
    private var currentSettings: Preferences.Settings = Preferences.getSettings(this@LogCatWallpaperService)

    @Volatile
    private var lastReaderStartMs = 0L
    private val readerRestartBackoffMs = 2000L
    private var lastDrawnFrameNanos = 0L
    private val idleCheckDelayMs = 120L

    @Volatile
    private var batterySaverActive = false

    @Volatile
    private var userPaused = false
    private var themeCycleIndex = 0

    private val powerSaveReceiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        updateBatterySaverState()
      }
    }

    private val gestureDetector = GestureDetector(
      this@LogCatWallpaperService,
      object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
          handleDoubleTap()
          return true
        }
      },
    )

    @Volatile
    private var running = false

    @Volatile
    private var visible = false

    private val frameCallback =
      object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
          if (running && visible) {
            var needsRedraw = true
            try {
              if (readerThread?.isAlive != true) {
                startLogcatReader()
              }
              val effectivePaused = userPaused || (batterySaverActive && currentSettings.pauseOnBatterySaver)
              renderer.isPaused = effectivePaused
              val targetFps = currentSettings.targetFps
              if (targetFps > 0 && lastDrawnFrameNanos > 0L) {
                val minFrameIntervalNanos = 1_000_000_000L / targetFps
                if (frameTimeNanos - lastDrawnFrameNanos < minFrameIntervalNanos) {
                  return
                }
              }
              lastDrawnFrameNanos = frameTimeNanos
              if (currentSettings.wallpaperVideo.isNotEmpty()) {
                videoOverlayRenderer?.drawFrame(frameTimeNanos)
                needsRedraw = !effectivePaused
              } else {
                needsRedraw = drawCanvasFrame(frameTimeNanos) || renderer.hasAnimatedBackground()
              }
            } catch (_: Exception) {
            } finally {
              if (running && visible) {
                if (needsRedraw) {
                  Choreographer.getInstance().postFrameCallback(this)
                } else {
                  Choreographer.getInstance().postFrameCallbackDelayed(this, idleCheckDelayMs)
                }
              }
            }
          }
        }
      }

    override fun onCreate(holder: SurfaceHolder) {
      super.onCreate(holder)
      setTouchEventsEnabled(true)
      currentSettings = Preferences.getSettings(this@LogCatWallpaperService)
      renderer.updateSettings(currentSettings)
      Preferences.observer(this@LogCatWallpaperService).registerOnSharedPreferenceChangeListener(this)
      runCatching {
        registerReceiver(powerSaveReceiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
      }
      updateBatterySaverState()
      cachedMaxRefreshRate = queryMaxDisplayRefreshRate()
      running = true
      startLogcatReader(force = true)
      if (isVisible) {
        showWallpaper()
      }
    }

    override fun onTouchEvent(event: MotionEvent?) {
      if (event != null) {
        gestureDetector.onTouchEvent(event)
      }
      super.onTouchEvent(event)
    }

    private fun handleDoubleTap() {
      when (currentSettings.doubleTapAction) {
        Preferences.DOUBLE_TAP_PAUSE -> {
          userPaused = !userPaused
          renderer.isPaused = userPaused || (batterySaverActive && currentSettings.pauseOnBatterySaver)
          scheduleImmediateFrame()
        }
        Preferences.DOUBLE_TAP_CLEAR -> {
          renderer.clear()
          scheduleImmediateFrame()
        }
        Preferences.DOUBLE_TAP_NEXT_THEME -> {
          val presets = ThemePresets.all
          if (presets.isNotEmpty()) {
            themeCycleIndex = (themeCycleIndex + 1) % presets.size
            val next = presets[themeCycleIndex].applyTo(currentSettings)
            Preferences.saveSettings(this@LogCatWallpaperService, next)
          }
        }
        else -> Unit
      }
    }

    private fun updateBatterySaverState() {
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
      batterySaverActive = pm?.isPowerSaveMode == true
      renderer.isPaused = userPaused || (batterySaverActive && currentSettings.pauseOnBatterySaver)
      scheduleImmediateFrame()
    }

    private fun scheduleImmediateFrame() {
      if (visible && running) {
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        Choreographer.getInstance().postFrameCallback(frameCallback)
      }
    }

    override fun onSurfaceCreated(holder: SurfaceHolder) {
      super.onSurfaceCreated(holder)
      updateSurfaceFrameRate(holder)
      setupRendererForMode(currentSettings.wallpaperVideo)
      if (running && isVisible) {
        showWallpaper()
      }
    }

    override fun onDestroy() {
      running = false
      Preferences.observer(this@LogCatWallpaperService).unregisterOnSharedPreferenceChangeListener(this)
      runCatching { unregisterReceiver(powerSaveReceiver) }
      Choreographer.getInstance().removeFrameCallback(frameCallback)
      releaseVideoRenderer()
      stopLogcatReader()
      renderer.clear()
      super.onDestroy()
    }

    override fun onSharedPreferenceChanged(
      sharedPreferences: SharedPreferences?,
      key: String?,
    ) {
      val settings = Preferences.getSettings(this@LogCatWallpaperService)
      currentSettings = settings
      renderer.updateSettings(settings)
      if (key == "target_fps") {
        surfaceHolder?.let { updateSurfaceFrameRate(it) }
      }
      if (key == "wallpaper_video") {
        setupRendererForMode(settings.wallpaperVideo)
        if (visible && running) {
          videoOverlayRenderer?.resumeVideo()
        }
        return
      }
      if (key == "permission" || key == "logcat_command" || key == "demo_mode") {
        stopLogcatReader()
        renderer.clear()
        startLogcatReader(force = true)
      }
      if (key == "pause_on_battery_saver") {
        updateBatterySaverState()
      }
      scheduleImmediateFrame()
    }

    override fun onSurfaceChanged(
      holder: SurfaceHolder,
      format: Int,
      width: Int,
      height: Int,
    ) {
      super.onSurfaceChanged(holder, format, width, height)
      currentSurfaceWidth = width
      currentSurfaceHeight = height
      updateSurfaceFrameRate(holder)
      videoOverlayRenderer?.updateSurfaceDimensions(width, height)
      if (isVisible && !visible) {
        showWallpaper()
      }
    }

    override fun onVisibilityChanged(v: Boolean) {
      super.onVisibilityChanged(v)
      if (v && running) {
        showWallpaper()
      } else {
        hideWallpaper()
      }
    }

    override fun onSurfaceDestroyed(holder: SurfaceHolder) {
      visible = false
      Choreographer.getInstance().removeFrameCallback(frameCallback)
      releaseVideoRenderer()
      super.onSurfaceDestroyed(holder)
    }

    private fun setupRendererForMode(videoPath: String) {
      val holder = surfaceHolder
      if (videoPath.isNotEmpty()) {
        if (holder != null && holder.surface.isValid) {
          val vor = videoOverlayRenderer
          if (vor == null) {
            val w = if (currentSurfaceWidth > 0) currentSurfaceWidth else holder.surfaceFrame.width().coerceAtLeast(1)
            val h = if (currentSurfaceHeight > 0) currentSurfaceHeight else holder.surfaceFrame.height().coerceAtLeast(1)
            val newRenderer = VideoOverlayRenderer(holder.surface, w, h, renderer)
            videoOverlayRenderer = newRenderer
            newRenderer.startVideo(videoPath, visible && running)
          } else {
            vor.startVideo(videoPath, visible && running)
          }
        }
      } else {
        releaseVideoRenderer()
      }
    }

    private fun releaseVideoRenderer() {
      videoOverlayRenderer?.release()
      videoOverlayRenderer = null
    }

    private fun showWallpaper() {
      if (visible) return
      visible = true
      renderer.onWakeup()
      if (readerThread?.isAlive != true) {
        startLogcatReader()
      }
      if (currentSettings.wallpaperVideo.isNotEmpty()) {
        if (videoOverlayRenderer == null) {
          setupRendererForMode(currentSettings.wallpaperVideo)
        } else {
          videoOverlayRenderer?.resumeVideo()
        }
      }
      Choreographer.getInstance().removeFrameCallback(frameCallback)
      Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun hideWallpaper() {
      visible = false
      Choreographer.getInstance().removeFrameCallback(frameCallback)
      videoOverlayRenderer?.pauseVideo()
      renderer.onSleep()
    }

    private fun drawCanvasFrame(frameTimeNanos: Long): Boolean {
      val surface = surfaceHolder ?: return false
      val canvas =
        try {
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            surface.lockHardwareCanvas()
          } else {
            surface.lockCanvas()
          }
        } catch (_: Exception) {
          return false
        } ?: return false

      var needsRedraw = false
      try {
        needsRedraw = renderer.draw(canvas, frameTimeNanos)
      } finally {
        try {
          surface.unlockCanvasAndPost(canvas)
        } catch (_: Exception) {
        }
      }
      return needsRedraw
    }

    private fun startLogcatReader(force: Boolean = false) {
      if (!running || readerThread?.isAlive == true) return
      val now = System.currentTimeMillis()
      if (!force && now - lastReaderStartMs < readerRestartBackoffMs) return
      lastReaderStartMs = now
      val useDemo = currentSettings.demoMode
      readerThread =
        Thread {
          if (useDemo) {
            try {
              while (running && currentSettings.demoMode) {
                if (visible && !renderer.isPaused) {
                  renderer.enqueueLine(DemoLogGenerator.nextLine())
                }
                Thread.sleep(450L)
              }
            } catch (_: InterruptedException) {
            }
            return@Thread
          }
          try {
            val handle = PermissionManager.startLogcat(this@LogCatWallpaperService) ?: return@Thread
            logcatHandle = handle
            val reader = BufferedReader(InputStreamReader(handle.inputStream), 8192)
            var line: String? = null
            while (running && reader.readLine().also { line = it } != null) {
              line?.let { ln ->
                if (ln.isNotEmpty()) {
                  renderer.enqueueLine(ln)
                }
              }
            }
          } catch (e: Exception) {
            if (running) {
              renderer.clear()
              renderer.enqueueLine("Logcat error: ${e.message}")
              renderer.enqueueLine("Open app and select Shizuku or Root")
              renderer.enqueueLine("in Settings to activate logcat access")
            }
          }
        }.apply {
          name = if (useDemo) "DemoLogThread" else "LogcatReaderThread"
          isDaemon = true
          start()
        }
    }

    private fun stopLogcatReader() {
      logcatHandle?.destroy()
      logcatHandle = null
      readerThread?.interrupt()
      readerThread = null
    }

    @Suppress("DEPRECATION")
    private fun queryMaxDisplayRefreshRate(): Float = try {
      val display = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        display ?: (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
      } else {
        (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay
      }

      val supported = display?.supportedModes?.map { it.refreshRate } ?: emptyList()
      val maxMode = supported.maxOrNull() ?: 0f
      val current = display?.refreshRate ?: 60f
      maxOf(maxMode, current, 120f)
    } catch (_: Exception) {
      120f
    }

    private fun updateSurfaceFrameRate(holder: SurfaceHolder) {
      if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        try {
          val desiredRate = if (currentSettings.targetFps > 0) {
            currentSettings.targetFps.toFloat()
          } else {
            cachedMaxRefreshRate
          }
          holder.surface?.let { surface ->
            if (surface.isValid) {
              if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                surface.setFrameRate(
                  desiredRate,
                  Surface.FRAME_RATE_COMPATIBILITY_DEFAULT,
                  Surface.CHANGE_FRAME_RATE_ALWAYS,
                )
              } else {
                surface.setFrameRate(
                  desiredRate,
                  Surface.FRAME_RATE_COMPATIBILITY_DEFAULT,
                )
              }
            }
          }
        } catch (_: Exception) {
        }
      }
    }
  }
}
