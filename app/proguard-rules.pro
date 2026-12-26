# Keep Shizuku API and reflection-invoked methods (newProcess / getInputStream / destroy / waitFor)
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep libsu
-keep class com.topjohnwu.superuser.** { *; }
-dontwarn com.topjohnwu.superuser.**

# Keep wallpaper service and engine entrypoint
-keep public class com.yassernull.logcatlivewallpaper.service.LogCatWallpaperService { *; }
-keep public class com.yassernull.logcatlivewallpaper.service.LogCatWallpaperService$* { *; }
