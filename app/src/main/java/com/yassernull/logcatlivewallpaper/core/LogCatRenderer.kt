/*
* Renders logcat lines and wallpaper background on a canvas.
*/
package com.yassernull.logcatlivewallpaper.core

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.yassernull.logcatlivewallpaper.utils.ImageUtils
import java.io.File

class LogCatRenderer(
  private val context: Context,
) {
  private class LineEntry(
    val text: String,
    val color: Int,
  ) {
    var wrapped: List<String>? = null
    var wrapWidth: Float = -1f
    var alpha: Float = 0f
  }

  private val lines = ArrayDeque<LineEntry>()
  private val maxLines = 50
  private val pendingEntries = java.util.concurrent.ConcurrentLinkedQueue<LineEntry>()
  private val pendingCount = java.util.concurrent.atomic.AtomicInteger(0)
  private val maxPendingLines = 100

  @Volatile
  private var isAsleep = false

  @Volatile
  var isPaused: Boolean = false
  private var wakeupGraceFrames = 0
  private var currentScrollVelocity = 0f
  private var lastWrapWidth = 0f

  private val textPaint = Paint().apply {
    isAntiAlias = true
    isSubpixelText = true
  }
  private val bgPaint = Paint()
  private val scanlinePaint = Paint().apply {
    color = Color.argb(36, 0, 0, 0)
    strokeWidth = 2f
  }
  private val vignettePaint = Paint()
  private val headerPaint = Paint().apply {
    isAntiAlias = true
    isSubpixelText = true
  }
  private var lastVignetteW = 0f
  private var lastVignetteH = 0f
  private var bgBitmap: Bitmap? = null
  private var animatedDrawable: Drawable? = null

  @Suppress("DEPRECATION")
  private var movie: Movie? = null
  private var movieBitmap: Bitmap? = null
  private var movieCanvas: Canvas? = null
  private var mainHandler: Handler? = null
  private var lastBgPath = ""
  private var lastFontPath = ""

  private fun getHandler(): Handler {
    mainHandler?.let { return it }
    val looper = Looper.getMainLooper() ?: Looper.myLooper()
    val handler = if (looper != null) Handler(looper) else Handler(Looper.getMainLooper())
    mainHandler = handler
    return handler
  }

  private val drawableCallback = object : Drawable.Callback {
    override fun invalidateDrawable(who: Drawable) {}

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
      getHandler().postAtTime(what, who, `when`)
    }

    override fun unscheduleDrawable(who: Drawable, what: Runnable) {
      getHandler().removeCallbacks(what, who)
    }
  }

  private fun loadBackground(path: String) {
    releaseBackground()
    lastBgPath = path
    if (path.isEmpty()) return

    val file = File(path)
    if (!file.exists()) return

    if (ImageUtils.isGif(file)) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
          val source = ImageDecoder.createSource(file)
          val drawable = ImageDecoder.decodeDrawable(source)
          if (drawable is AnimatedImageDrawable) {
            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            drawable.callback = drawableCallback
            if (!isAsleep) {
              drawable.start()
            }
            animatedDrawable = drawable
            return
          } else if (drawable is BitmapDrawable) {
            bgBitmap = drawable.bitmap
            return
          } else {
            animatedDrawable = drawable
            return
          }
        } catch (_: Throwable) {
          // Fall back to Movie or BitmapFactory
        }
      }

      val m = decodeMovie(path)
      if (m != null) {
        movie = m
        val (mW, mH) = getMovieDimensions(m)
        val bmp = Bitmap.createBitmap(mW, mH, Bitmap.Config.ARGB_8888)
        movieBitmap = bmp
        movieCanvas = Canvas(bmp)
        return
      }
    }

    bgBitmap = decodeSampledBitmap(path)
  }

  private fun decodeSampledBitmap(path: String): Bitmap? = try {
    val metrics = context.resources.displayMetrics
    val reqWidth = maxOf(metrics.widthPixels, 1080)
    val reqHeight = maxOf(metrics.heightPixels, 1920)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var inSampleSize = 1
    if (bounds.outHeight > reqHeight || bounds.outWidth > reqWidth) {
      val halfHeight = bounds.outHeight / 2
      val halfWidth = bounds.outWidth / 2
      while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
        inSampleSize *= 2
      }
    }
    val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
    BitmapFactory.decodeFile(path, decodeOptions)
  } catch (_: Throwable) {
    null
  }

  fun hasAnimatedBackground(): Boolean = animatedDrawable is Animatable || movie != null

  private fun releaseBackground() {
    (animatedDrawable as? Animatable)?.stop()
    animatedDrawable?.callback = null
    animatedDrawable = null

    movie = null
    movieBitmap?.recycle()
    movieBitmap = null
    movieCanvas = null

    bgBitmap?.recycle()
    bgBitmap = null

    mainHandler?.removeCallbacksAndMessages(null)
  }

  @Suppress("DEPRECATION")
  private fun decodeMovie(path: String): Movie? = try {
    val m = Movie.decodeFile(path)
    if (m != null && m.duration() > 0) m else null
  } catch (_: Throwable) {
    null
  }

  @Suppress("DEPRECATION")
  private fun getMovieDimensions(m: Movie): Pair<Int, Int> = Pair(m.width().coerceAtLeast(1), m.height().coerceAtLeast(1))

  @Suppress("DEPRECATION")
  private fun renderMovieFrame(m: Movie, bitmap: Bitmap, canvas: Canvas) {
    val duration = m.duration().let { if (it <= 0) 1000 else it }
    val relTime = (System.currentTimeMillis() % duration).toInt()
    m.setTime(relTime)
    bitmap.eraseColor(Color.TRANSPARENT)
    m.draw(canvas, 0f, 0f)
  }

  private var lineHeight = 0f
  private var scrollOffset = 0f
  private var terminalScrollProgress = 0f
  private var lastFrameTimeNanos = 0L
  private var smoothedSpeedMultiplier = 1.0f
  private var parsedBackgroundColor = Color.BLACK

  private var parsedColorVerbose = Color.BLUE
  private var parsedColorDebug = Color.GREEN
  private var parsedColorInfo = Color.WHITE
  private var parsedColorWarning = Color.YELLOW
  private var parsedColorError = Color.RED
  private var parsedColorFatal = Color.RED
  private var parsedColorSilent = Color.CYAN

  private val cachedLogArea = RectF()
  private val cachedBgSrcRect = Rect()
  private val cachedBgDstRect = Rect()
  private val cachedFontMetrics = Paint.FontMetrics()
  private var cachedTopInset = 0f
  private var cachedBottomInset = 0f

  private var settings: Preferences.Settings = Preferences.getSettings(context)

  init {
    updateSettings(settings)
  }

  fun updateSettings(newSettings: Preferences.Settings) {
    settings = newSettings
    if (settings.backgroundImage != lastBgPath) {
      loadBackground(settings.backgroundImage)
    }
    if (settings.fontPath != lastFontPath) {
      textPaint.typeface = loadTypeface(settings.fontPath)
      lastFontPath = settings.fontPath
    }
    textPaint.textSize = settings.fontSizeSp * context.resources.displayMetrics.density
    textPaint.letterSpacing = settings.letterSpacing.coerceIn(-0.05f, 0.25f)
    lineHeight = textPaint.textSize * settings.lineSpacingMultiplier.coerceIn(0.9f, 2.2f)

    if (settings.textShadow) {
      val shadowRadius = (textPaint.textSize * 0.22f).coerceIn(1.5f, 8f)
      val shadowOffset = (textPaint.textSize * 0.08f).coerceIn(1f, 3f)
      textPaint.setShadowLayer(shadowRadius, 0f, shadowOffset, 0xCC000000.toInt())
    } else {
      textPaint.clearShadowLayer()
    }

    textPaint.getFontMetrics(cachedFontMetrics)
    val padding = 8f
    cachedTopInset = padding + maxOf(0f, -cachedFontMetrics.ascent - lineHeight)
    cachedBottomInset = padding + maxOf(0f, cachedFontMetrics.descent)

    parsedBackgroundColor = com.yassernull.logcatlivewallpaper.utils.parseColorSafe(settings.backgroundColor, Color.BLACK)

    parsedColorVerbose = parseColorOrDefault(settings.colorVerbose, Preferences.DEFAULT_COLOR_VERBOSE)
    parsedColorDebug = parseColorOrDefault(settings.colorDebug, Preferences.DEFAULT_COLOR_DEBUG)
    parsedColorInfo = parseColorOrDefault(settings.colorInfo, Preferences.DEFAULT_COLOR_INFO)
    parsedColorWarning = parseColorOrDefault(settings.colorWarning, Preferences.DEFAULT_COLOR_WARNING)
    parsedColorError = parseColorOrDefault(settings.colorError, Preferences.DEFAULT_COLOR_ERROR)
    parsedColorFatal = parseColorOrDefault(settings.colorFatal, Preferences.DEFAULT_COLOR_FATAL)
    parsedColorSilent = parseColorOrDefault(settings.colorSilent, Preferences.DEFAULT_COLOR_SILENT)

    // Reset wrap cache on settings change (font/size change)
    synchronized(lines) {
      for (entry in lines) {
        entry.wrapped = null
        entry.wrapWidth = -1f
      }
    }
  }

  private fun parseColorOrDefault(colorStr: String, defaultColor: String): Int {
    val fallback = com.yassernull.logcatlivewallpaper.utils.parseColorSafe(defaultColor, Color.BLACK)
    return com.yassernull.logcatlivewallpaper.utils.parseColorSafe(colorStr, fallback)
  }

  private fun loadTypeface(path: String): Typeface = when (path) {
    Preferences.FONT_CGA, "" -> {
      Typeface.createFromAsset(context.assets, "mx437_acer710_cga.ttf")
    }
    Preferences.FONT_DEFAULT -> Typeface.DEFAULT
    Preferences.FONT_UBUNTU -> {
      runCatching {
        Typeface.createFromAsset(context.assets, "ubuntu.ttf")
      }.getOrElse {
        Typeface.create("ubuntu", Typeface.NORMAL)
      }
    }
    else ->
      if (path.isNotEmpty()) {
        runCatching { Typeface.createFromFile(path) }.getOrElse { Typeface.DEFAULT }
      } else {
        Typeface.DEFAULT
      }
  }

  fun enqueueLine(line: String) {
    if (isAsleep) return
    val sanitized = if (line.length > 1000) line.substring(0, 1000) else line
    if (!LogLineParser.isLevelVisible(sanitized, settings.visibleLevels)) return
    val color = lineColor(sanitized)
    val entry = LineEntry(sanitized, color)

    pendingEntries.add(entry)
    if (pendingCount.incrementAndGet() > maxPendingLines) {
      if (pendingEntries.poll() != null) {
        pendingCount.decrementAndGet()
      }
    }
  }

  fun onSleep() {
    isAsleep = true
    (animatedDrawable as? Animatable)?.stop()
    mainHandler?.removeCallbacksAndMessages(null)
    synchronized(lines) {
      pendingEntries.clear()
      pendingCount.set(0)
      scrollOffset = 0f
      terminalScrollProgress = 0f
      lastFrameTimeNanos = 0L
    }
  }

  fun onWakeup() {
    isAsleep = false
    resetFrameClock()
    (animatedDrawable as? Animatable)?.start()
  }

  private fun lineColor(line: String): Int = when (LogLineParser.extractPriority(line)) {
    'V' -> parsedColorVerbose
    'D' -> parsedColorDebug
    'I' -> parsedColorInfo
    'W' -> parsedColorWarning
    'E' -> parsedColorError
    'F' -> parsedColorFatal
    'S' -> parsedColorSilent
    else -> parsedColorInfo
  }

  private fun updateLogArea(
    canvasWidth: Float,
    canvasHeight: Float,
  ): RectF {
    val fullscreenTolerance = 96f * context.resources.displayMetrics.density
    val width =
      if (settings.logWidth > 0f && canvasWidth - settings.logWidth > fullscreenTolerance) {
        settings.logWidth
      } else {
        canvasWidth
      }
    val height =
      if (settings.logHeight > 0f && canvasHeight - settings.logHeight > fullscreenTolerance) {
        settings.logHeight
      } else {
        canvasHeight
      }
    val clampedWidth = width.coerceIn(1f, canvasWidth)
    val clampedHeight = height.coerceIn(1f, canvasHeight)
    val x = if (clampedWidth == canvasWidth) 0f else settings.logPositionX.coerceIn(0f, canvasWidth - clampedWidth)
    val y =
      if (clampedHeight == canvasHeight) {
        0f
      } else {
        settings.logPositionY.coerceIn(0f, canvasHeight - clampedHeight)
      }
    cachedLogArea.set(x, y, x + clampedWidth, y + clampedHeight)
    return cachedLogArea
  }

  private fun entrySpacingPx(): Float = if (settings.blankLineBetweenEntries) lineHeight else 0f

  private fun appendNextPendingLine(
    maxWidth: Float,
    maxVisibleLines: Int,
    force: Boolean = false,
  ) {
    if (lineHeight <= 0f || (!force && scrollOffset < 0f) || pendingEntries.isEmpty()) return

    val entry = pendingEntries.poll() ?: return
    pendingCount.updateAndGet { (it - 1).coerceAtLeast(0) }
    entry.alpha = if (settings.fadeInLines) 0f else 1f
    val count =
      if (settings.wrapWord && maxWidth > 0) {
        getWrappedLines(entry, maxWidth).size
      } else {
        1
      }
    val hasExisting = lines.isNotEmpty()
    while (lines.size >= maxVisibleLines) {
      lines.removeFirst()
    }
    lines.add(entry)

    val addedHeight = count * lineHeight + if (hasExisting) entrySpacingPx() else 0f
    scrollOffset =
      if (settings.scrollMode == Preferences.SCROLL_MODE_TERMINAL) {
        0f
      } else {
        -addedHeight
      }
  }

  private fun getWrappedLines(
    entry: LineEntry,
    maxWidth: Float,
  ): List<String> {
    if (entry.wrapWidth == maxWidth && entry.wrapped != null) {
      return entry.wrapped!!
    }
    val wrapped = wrapText(entry.text, maxWidth)
    entry.wrapped = wrapped
    entry.wrapWidth = maxWidth
    return wrapped
  }

  fun draw(
    canvas: Canvas,
    frameTimeNanos: Long = System.nanoTime(),
  ): Boolean {
    val w = canvas.width.toFloat()
    val h = canvas.height.toFloat()

    val targetFrameDuration = 1f / 60f
    val rawDelta = if (lastFrameTimeNanos == 0L || wakeupGraceFrames > 0) {
      if (wakeupGraceFrames > 0) wakeupGraceFrames--
      targetFrameDuration
    } else {
      (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f
    }
    val deltaTime = rawDelta.coerceIn(0.001f, 0.05f)
    lastFrameTimeNanos = frameTimeNanos

    // Background
    if (settings.wallpaperVideo.isNotEmpty()) {
      if (lastBgPath.isNotEmpty()) {
        releaseBackground()
        lastBgPath = ""
      }
    } else if (settings.backgroundImage.isNotEmpty()) {
      if (settings.backgroundImage != lastBgPath) {
        loadBackground(settings.backgroundImage)
      }

      bgPaint.color = parsedBackgroundColor
      canvas.drawRect(0f, 0f, w, h, bgPaint)

      val anim = animatedDrawable
      val mov = movie
      val bm = bgBitmap

      when {
        anim != null -> {
          val dWidth = anim.intrinsicWidth.toFloat()
          val dHeight = anim.intrinsicHeight.toFloat()
          if (dWidth > 0f && dHeight > 0f) {
            val scale = maxOf(w / dWidth, h / dHeight)
            val scaledW = dWidth * scale
            val scaledH = dHeight * scale
            val left = ((w - scaledW) / 2f).toInt()
            val top = ((h - scaledH) / 2f).toInt()
            anim.setBounds(left, top, (left + scaledW).toInt(), (top + scaledH).toInt())
            canvas.save()
            canvas.clipRect(0f, 0f, w, h)
            anim.draw(canvas)
            canvas.restore()
          } else {
            anim.setBounds(0, 0, w.toInt(), h.toInt())
            anim.draw(canvas)
          }
        }
        mov != null && movieBitmap != null && movieCanvas != null -> {
          renderMovieFrame(mov, movieBitmap!!, movieCanvas!!)
          val mb = movieBitmap!!

          val scale = maxOf(w / mb.width, h / mb.height)
          val srcW = (w / scale).toInt()
          val srcH = (h / scale).toInt()
          val srcX = (mb.width - srcW) / 2
          val srcY = (mb.height - srcH) / 2
          cachedBgSrcRect.set(srcX, srcY, srcX + srcW, srcY + srcH)
          cachedBgDstRect.set(0, 0, w.toInt(), h.toInt())
          canvas.drawBitmap(mb, cachedBgSrcRect, cachedBgDstRect, null)
        }
        bm != null && !bm.isRecycled -> {
          val scale = maxOf(w / bm.width, h / bm.height)
          val srcW = (w / scale).toInt()
          val srcH = (h / scale).toInt()
          val srcX = (bm.width - srcW) / 2
          val srcY = (bm.height - srcH) / 2
          cachedBgSrcRect.set(srcX, srcY, srcX + srcW, srcY + srcH)
          cachedBgDstRect.set(0, 0, w.toInt(), h.toInt())
          canvas.drawBitmap(bm, cachedBgSrcRect, cachedBgDstRect, null)
        }
      }
    } else {
      if (lastBgPath.isNotEmpty()) {
        releaseBackground()
        lastBgPath = ""
      }
      bgPaint.color = parsedBackgroundColor
      canvas.drawRect(0f, 0f, w, h, bgPaint)
    }

    val dim = settings.backgroundDim.coerceIn(0f, 0.85f)
    if (dim > 0.005f) {
      bgPaint.color = Color.argb((dim * 255f).toInt().coerceIn(0, 220), 0, 0, 0)
      canvas.drawRect(0f, 0f, w, h, bgPaint)
    }

    synchronized(lines) {
      val density = context.resources.displayMetrics.density
      val area = updateLogArea(w, h)
      val padding = settings.horizontalPaddingDp.coerceIn(0f, 48f) * density
      val headerHeight = if (settings.showHeader) lineHeight * 1.45f else 0f
      val topInset = cachedTopInset + headerHeight
      val bottomInset = cachedBottomInset
      val contentWidth = (area.width() - 2 * padding).coerceAtLeast(1f)
      val contentHeight = (area.height() - topInset - bottomInset).coerceAtLeast(lineHeight)
      val maxWidth = contentWidth.coerceAtLeast(100f)
      if (maxWidth != lastWrapWidth) {
        lastWrapWidth = maxWidth
      }
      val effectiveLineStep = lineHeight + entrySpacingPx()
      val maxVisibleLines =
        if (effectiveLineStep > 0f) {
          maxOf(maxLines, kotlin.math.ceil(contentHeight / effectiveLineStep).toInt() + 6)
        } else {
          maxLines
        }

      if (!isPaused) {
        if (settings.scrollMode == Preferences.SCROLL_MODE_SMOOTH) {
          val currentPending = pendingCount.get()
          val hasBacklog = scrollOffset < 0f || currentPending > 0
          val baseSpeed = lineHeight * settings.scrollSpeed * 1.5f
          val backlogBoost = when {
            currentPending <= 2 -> 1.0f
            currentPending <= 15 -> 1.0f + (currentPending - 2) * 0.12f
            else -> 2.56f + (currentPending - 15) * 0.06f
          }.coerceIn(1.0f, 4.5f)

          val targetVelocity = if (hasBacklog) baseSpeed * backlogBoost else 0f
          val response = if (hasBacklog) 7.5f else 10f
          val velocityLerp = (1f - kotlin.math.exp(-response * deltaTime)).coerceIn(0f, 1f)
          currentScrollVelocity += (targetVelocity - currentScrollVelocity) * velocityLerp

          var step = (currentScrollVelocity * deltaTime).coerceAtLeast(if (hasBacklog) 0.5f * deltaTime else 0f)
          var iterations = 0
          while (step > 0f && (scrollOffset < 0f || pendingEntries.isNotEmpty()) && iterations < 4) {
            iterations++
            if (scrollOffset < 0f) {
              val remaining = -scrollOffset
              if (step >= remaining) {
                scrollOffset = 0f
                step -= remaining
              } else {
                scrollOffset += step
                step = 0f
              }
            } else {
              appendNextPendingLine(maxWidth, maxVisibleLines)
              if (scrollOffset >= 0f) {
                break
              }
            }
          }
          // Settle gently when no new lines are queued and remaining distance is tiny
          if (pendingEntries.isEmpty() && scrollOffset < 0f && -scrollOffset < 0.25f) {
            scrollOffset = 0f
            currentScrollVelocity = 0f
          }
        } else if (settings.scrollMode == Preferences.SCROLL_MODE_TERMINAL) {
          scrollOffset = 0f
          currentScrollVelocity = 0f
          terminalScrollProgress += lineHeight * settings.scrollSpeed * deltaTime * 1.5f
          while (terminalScrollProgress >= lineHeight && pendingEntries.isNotEmpty()) {
            terminalScrollProgress -= lineHeight
            appendNextPendingLine(maxWidth, maxVisibleLines, force = true)
          }
          if (pendingEntries.isEmpty()) {
            terminalScrollProgress = 0f
          }
        }
      }

      val fadeInRate = if (settings.fadeInLines) deltaTime / 0.18f else 1f
      var anyFading = false
      if (!isPaused) {
        for (entry in lines) {
          if (entry.alpha < 1f) {
            entry.alpha = (entry.alpha + fadeInRate).coerceAtMost(1f)
            if (entry.alpha < 1f) anyFading = true
          }
        }
      }

      removeOffscreenLines(contentHeight, maxWidth)

      val baseOpacity = settings.textOpacity.coerceIn(0.2f, 1.0f)
      val edgeFadeEnabled = settings.edgeFade
      val topFadeZone = minOf(lineHeight * 3f, contentHeight * 0.22f).coerceAtLeast(1f)
      val bottomFadeZone =
        if (settings.scrollMode == Preferences.SCROLL_MODE_SMOOTH) {
          minOf(lineHeight * 1.1f, contentHeight * 0.1f).coerceAtLeast(1f)
        } else {
          0f
        }
      val entryGap = entrySpacingPx()
      val isTopDown = settings.scrollDirection == Preferences.SCROLL_DIR_TOP_DOWN
      val cursorVisibleNow = settings.showCursor && ((frameTimeNanos / 530_000_000L) % 2L == 0L)

      canvas.save()
      canvas.rotate(settings.logRotation, area.centerX(), area.centerY())

      if (settings.showHeader) {
        headerPaint.typeface = textPaint.typeface
        headerPaint.textSize = textPaint.textSize * 0.92f
        val hdrAlpha = (baseOpacity * 215f).toInt().coerceIn(0, 255)
        headerPaint.color = (parsedColorDebug and 0x00FFFFFF) or (hdrAlpha shl 24)
        val cmdLabel = if (settings.demoMode) "demo --boot-stream" else settings.logcatCommand.ifBlank { Preferences.DEFAULT_LOGCAT_COMMAND }
        val statusSuffix = if (isPaused) " [PAUSED]" else ""
        val hdrText = "root@android:~$ $cmdLabel$statusSuffix"
        val hdrBaseline = area.top + cachedTopInset + headerHeight * 0.62f
        canvas.drawText(hdrText, area.left + padding, hdrBaseline, headerPaint)
        headerPaint.color = Color.argb((baseOpacity * 70f).toInt().coerceIn(0, 120), 255, 255, 255)
        canvas.drawLine(
          area.left + padding,
          area.top + topInset - 2f,
          area.right - padding,
          area.top + topInset - 2f,
          headerPaint,
        )
      }

      if (lines.isEmpty()) {
        canvas.restore()
        if (settings.crtScanlines) drawScanlines(canvas, w, h)
        if (settings.vignette) drawVignette(canvas, w, h)
        scrollOffset = 0f
        return (!isPaused && pendingEntries.isNotEmpty()) || settings.showCursor
      }

      canvas.clipRect(area.left + padding, area.top + topInset, area.right - padding, area.bottom - bottomInset)
      canvas.translate(area.left, area.top + topInset)

      if (isTopDown) {
        var y = lineHeight + scrollOffset
        for (idx in lines.indices.reversed()) {
          if (y > contentHeight + lineHeight) break
          val entry = lines[idx]
          val isLatest = idx == lines.lastIndex
          val baseColor = entry.color
          val baseColorAlpha = Color.alpha(baseColor)
          val entryAlphaFactor = baseOpacity * entry.alpha
          if (settings.wrapWord) {
            val wrapped = getWrappedLines(entry, maxWidth)
            for (wIdx in wrapped.indices) {
              if (y <= contentHeight + lineHeight && y >= -lineHeight) {
                val edgeFactor = computeEdgeFadeFactor(y, contentHeight, topFadeZone, bottomFadeZone, edgeFadeEnabled)
                val finalAlpha = (baseColorAlpha * entryAlphaFactor * edgeFactor).toInt().coerceIn(0, 255)
                if (finalAlpha > 0) {
                  val suffix = if (isLatest && wIdx == wrapped.lastIndex && cursorVisibleNow) " █" else ""
                  drawStyledLine(canvas, wrapped[wIdx] + suffix, padding, contentWidth, y, baseColor, finalAlpha)
                }
              }
              if (wIdx < wrapped.lastIndex) y += lineHeight
            }
          } else {
            if (y <= contentHeight + lineHeight && y >= -lineHeight) {
              val edgeFactor = computeEdgeFadeFactor(y, contentHeight, topFadeZone, bottomFadeZone, edgeFadeEnabled)
              val finalAlpha = (baseColorAlpha * entryAlphaFactor * edgeFactor).toInt().coerceIn(0, 255)
              if (finalAlpha > 0) {
                val suffix = if (isLatest && cursorVisibleNow) " █" else ""
                drawStyledLine(canvas, entry.text + suffix, padding, contentWidth, y, baseColor, finalAlpha)
              }
            }
          }
          y += lineHeight + entryGap
        }
      } else {
        var y = contentHeight - scrollOffset
        for (idx in lines.indices.reversed()) {
          if (y < -lineHeight) break
          val entry = lines[idx]
          val isLatest = idx == lines.lastIndex
          val baseColor = entry.color
          val baseColorAlpha = Color.alpha(baseColor)
          val entryAlphaFactor = baseOpacity * entry.alpha
          if (settings.wrapWord) {
            val wrapped = getWrappedLines(entry, maxWidth)
            for (wIdx in wrapped.indices.reversed()) {
              if (y <= contentHeight + lineHeight && y >= -lineHeight) {
                val edgeFactor = computeEdgeFadeFactor(y, contentHeight, topFadeZone, bottomFadeZone, edgeFadeEnabled)
                val finalAlpha = (baseColorAlpha * entryAlphaFactor * edgeFactor).toInt().coerceIn(0, 255)
                if (finalAlpha > 0) {
                  val suffix = if (isLatest && wIdx == wrapped.lastIndex && cursorVisibleNow) " █" else ""
                  drawStyledLine(canvas, wrapped[wIdx] + suffix, padding, contentWidth, y, baseColor, finalAlpha)
                }
              }
              if (wIdx > 0) y -= lineHeight
            }
          } else {
            if (y <= contentHeight + lineHeight && y >= -lineHeight) {
              val edgeFactor = computeEdgeFadeFactor(y, contentHeight, topFadeZone, bottomFadeZone, edgeFadeEnabled)
              val finalAlpha = (baseColorAlpha * entryAlphaFactor * edgeFactor).toInt().coerceIn(0, 255)
              if (finalAlpha > 0) {
                val suffix = if (isLatest && cursorVisibleNow) " █" else ""
                drawStyledLine(canvas, entry.text + suffix, padding, contentWidth, y, baseColor, finalAlpha)
              }
            }
          }
          y -= lineHeight + entryGap
        }
      }
      canvas.restore()

      if (settings.crtScanlines) {
        drawScanlines(canvas, w, h)
      }
      if (settings.vignette) {
        drawVignette(canvas, w, h)
      }

      return (!isPaused && (scrollOffset < -0.01f || pendingEntries.isNotEmpty() || anyFading)) || settings.showCursor
    }
  }

  private fun computeAlignedX(
    text: String,
    padding: Float,
    contentWidth: Float,
  ): Float = when (settings.textAlign) {
    Preferences.TEXT_ALIGN_CENTER -> {
      val tw = textPaint.measureText(text)
      padding + ((contentWidth - tw) * 0.5f).coerceAtLeast(0f)
    }
    Preferences.TEXT_ALIGN_RIGHT -> {
      val tw = textPaint.measureText(text)
      padding + (contentWidth - tw).coerceAtLeast(0f)
    }
    else -> padding
  }

  private fun drawStyledLine(
    canvas: Canvas,
    line: String,
    padding: Float,
    contentWidth: Float,
    y: Float,
    baseColor: Int,
    finalAlpha: Int,
  ) {
    val startX = computeAlignedX(line, padding, contentWidth)
    val rgb = baseColor and 0x00FFFFFF
    if (!settings.syntaxHighlight) {
      textPaint.color = rgb or (finalAlpha shl 24)
      canvas.drawText(line, startX, y, textPaint)
      return
    }
    val seg = LogLineParser.parseSegments(line)
    if (seg.badge.isEmpty()) {
      textPaint.color = rgb or (finalAlpha shl 24)
      canvas.drawText(line, startX, y, textPaint)
      return
    }
    var x = startX
    if (seg.prefix.isNotEmpty()) {
      val prefixAlpha = (finalAlpha * 0.55f).toInt().coerceIn(0, 255)
      textPaint.color = (parsedColorInfo and 0x00FFFFFF) or (prefixAlpha shl 24)
      canvas.drawText(seg.prefix, x, y, textPaint)
      x += textPaint.measureText(seg.prefix)
    }
    textPaint.color = rgb or (finalAlpha shl 24)
    val wasFakeBold = textPaint.isFakeBoldText
    textPaint.isFakeBoldText = true
    canvas.drawText(seg.badge, x, y, textPaint)
    x += textPaint.measureText(seg.badge)
    textPaint.isFakeBoldText = wasFakeBold

    textPaint.color = rgb or ((finalAlpha * 0.92f).toInt().coerceIn(0, 255) shl 24)
    canvas.drawText(seg.tag, x, y, textPaint)
    x += textPaint.measureText(seg.tag)

    val msgAlpha = (finalAlpha * 0.80f).toInt().coerceIn(0, 255)
    textPaint.color = (parsedColorInfo and 0x00FFFFFF) or (msgAlpha shl 24)
    canvas.drawText(seg.message, x, y, textPaint)
  }

  private fun drawScanlines(canvas: Canvas, w: Float, h: Float) {
    val step = 6f
    var y = 0f
    while (y < h) {
      canvas.drawLine(0f, y, w, y, scanlinePaint)
      y += step
    }
  }

  private fun drawVignette(canvas: Canvas, w: Float, h: Float) {
    if (w <= 0f || h <= 0f) return
    if (w != lastVignetteW || h != lastVignetteH) {
      lastVignetteW = w
      lastVignetteH = h
      val radius = maxOf(w, h) * 0.72f
      vignettePaint.shader = RadialGradient(
        w * 0.5f,
        h * 0.5f,
        radius,
        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(145, 0, 0, 0)),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, w, h, vignettePaint)
  }

  private fun computeEdgeFadeFactor(
    y: Float,
    contentHeight: Float,
    topFadeZone: Float,
    bottomFadeZone: Float,
    enabled: Boolean,
  ): Float {
    if (!enabled) return 1f
    val topFactor = if (y < topFadeZone) (y / topFadeZone).coerceIn(0f, 1f) else 1f
    val bottomFactor = if (bottomFadeZone > 0f && y > contentHeight - bottomFadeZone) {
      ((contentHeight + lineHeight * 0.4f - y) / (bottomFadeZone + lineHeight * 0.4f)).coerceIn(0f, 1f)
    } else {
      1f
    }
    return topFactor * bottomFactor
  }

  private fun removeOffscreenLines(contentHeight: Float, maxWidth: Float) {
    if (lineHeight <= 0f || lines.isEmpty()) return
    val entryGap = entrySpacingPx()
    var y = contentHeight - scrollOffset
    var keepFromIndex = 0
    for (idx in lines.indices.reversed()) {
      val entry = lines[idx]
      val lineCount =
        if (settings.wrapWord && maxWidth > 0f) {
          getWrappedLines(entry, maxWidth).size
        } else {
          1
        }
      y -= lineCount * lineHeight + entryGap
      if (y < -lineHeight * 2f) {
        keepFromIndex = idx
        break
      }
    }
    repeat(keepFromIndex) {
      if (lines.isNotEmpty()) lines.removeFirst()
    }
  }

  fun resetFrameClock() {
    lastFrameTimeNanos = 0L
    smoothedSpeedMultiplier = 1.0f
    currentScrollVelocity = 0f
    wakeupGraceFrames = 5
  }

  private fun wrapText(
    text: String,
    maxWidth: Float,
  ): List<String> {
    if (text.isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    var currentLine = StringBuilder()
    var start = 0
    val len = text.length

    while (start < len) {
      var end = text.indexOf(' ', start)
      if (end == -1) end = len
      val word = text.substring(start, end)
      start = end + 1

      val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
      if (textPaint.measureText(testLine) <= maxWidth) {
        if (currentLine.isNotEmpty()) currentLine.append(' ')
        currentLine.append(word)
      } else {
        if (currentLine.isNotEmpty()) {
          result.add(currentLine.toString())
          currentLine = StringBuilder()
        }
        if (textPaint.measureText(word) <= maxWidth) {
          currentLine.append(word)
        } else {
          var charStart = 0
          while (charStart < word.length) {
            val count = textPaint.breakText(word, charStart, word.length, true, maxWidth, null)
            if (count <= 0) break
            result.add(word.substring(charStart, charStart + count))
            charStart += count
          }
        }
      }
    }
    if (currentLine.isNotEmpty()) {
      result.add(currentLine.toString())
    }
    return if (result.isEmpty()) listOf(text) else result
  }

  fun clear() {
    synchronized(lines) {
      lines.clear()
      pendingEntries.clear()
      pendingCount.set(0)
      scrollOffset = 0f
      terminalScrollProgress = 0f
      lastFrameTimeNanos = 0L
      smoothedSpeedMultiplier = 1.0f
      currentScrollVelocity = 0f
      wakeupGraceFrames = 0
    }
  }
}
