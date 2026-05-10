# Keep Compose runtime
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Hilt
-keep,allowobfuscation,allowshrinking class dagger.hilt.android.internal.managers.** { *; }
-keep class * implements dagger.hilt.android.HiltAndroidApp
