# Default ProGuard rules
# Release build mein minifyEnabled = false hai, isliye yeh rules abhi use nahi honge
# Lekin future ke liye FFmpegKit ko protect kar rahe hain

-keep class com.arthenica.ffmpegkit.** { *; }
-keep class com.arthenica.smartexception.** { *; }
-dontwarn com.arthenica.**
