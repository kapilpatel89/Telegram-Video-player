# ProGuard rules for Telegram Video App

# TDLib
-keep class org.drinkless.tdlib.** { *; }
-keepclassmembers class org.drinkless.tdlib.TdApi** { *; }
-dontwarn org.drinkless.**

# Media3 (ExoPlayer)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Hilt / Dagger
-keep class dagger.** { *; }
-keep class com.google.dagger.** { *; }
-dontwarn dagger.**
-dontwarn com.google.dagger.**

# Kotlin Serialization
-keepattributes *Annotation*, EnclosingMethod, Signature
-keepnames class kotlinx.serialization.json.** { *; }

# Coil
-keep class coil.** { *; }
-dontwarn coil.**
