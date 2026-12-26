/*
 * Generates realistic simulated Linux/Android boot and telemetry log lines for demo mode.
 */
package com.yassernull.logcatlivewallpaper.core

import java.util.concurrent.atomic.AtomicInteger

object DemoLogGenerator {
  private val index = AtomicInteger(0)

  private val lines = listOf(
    "I/kernel: Linux version 6.6.48-android15 (clang 18.0.1) #1 SMP PREEMPT",
    "I/init: Mounting /system /vendor /product (erofs, ro, nodev)",
    "D/SurfaceFlinger: EGL 1.5 initialized — OpenGL ES 3.2 Adreno",
    "I/hwservicemanager: Starting HAL android.hardware.graphics.composer@3.1",
    "D/PowerManager: Interactive=true wakeLock=0 thermalStatus=NONE",
    "V/Choreographer: vsync period=8.33ms phase=1.20ms refresh=120Hz",
    "I/ActivityManager: Start proc 1482:com.android.systemui/u0a120",
    "D/NetworkMonitor: wlan0 link=UP rssi=-48dBm speed=866Mbps",
    "I/AudioFlinger: FastMixer ready frameCount=192 sampleRate=48000",
    "W/ThermalEngine: cpu-cluster-2 temp=46.8C (throttle=65.0C)",
    "I/Zygote: Preloaded 312 classes in 41ms",
    "D/SensorService: accel=0.02,9.79,0.14 gyro=0.00,0.00,0.00",
    "V/InputDispatcher: Focus window updated -> WallpaperEngine",
    "I/PackageManager: Dexopt background queue idle (0 pending)",
    "D/ConnectivityService: Validated network 104 (WIFI) latency=11ms",
    "W/WindowManager: Slow frame detected (17.2ms > 16.6ms budget)",
    "I/ART: Background young concurrent copying GC freed 4.2MB",
    "D/BatteryService: level=84% status=DISCHARGING temp=29.4C",
    "E/MediaCodec: c2.qti.avc.decoder minor buffer underrun (recovered)",
    "I/Keystore2: attestation key slot 0 verified (TEE)",
    "S/SELinux: policy enforcement active (mode=enforcing)",
    "F/Watchdog: Simulated heartbeat OK — all services responsive",
    "I/systemd: [OK] Reached target Multi-User System",
    "D/LogCatWallpaper: pipeline active — render mode healthy",
  )

  fun nextLine(): String {
    val idx = index.getAndIncrement()
    return lines[idx % lines.size]
  }

  fun reset() {
    index.set(0)
  }
}
