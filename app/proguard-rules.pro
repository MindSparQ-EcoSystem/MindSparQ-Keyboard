# MindSparQ AI Keyboard ProGuard / R8 Production Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities and DAOs
-keep class com.example.core.data.** { *; }

# Keep Kotlin serialization / Moshi / Parcelize / Coroutines metadata
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Firebase AI Logic & App Check
-keep class com.google.firebase.** { *; }

# Strip debug/verbose logs in R8 release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
