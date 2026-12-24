# MindSparQ AI Keyboard ProGuard / R8 Production Rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room entities, DAOs, and database models
-keep class com.mindsparq.keyboard.core.data.** { *; }

# Keep WorkManager worker and update payloads / generated Moshi adapters
-keep class com.mindsparq.keyboard.core.update.AppUpdateCheckWorker { *; }
-keep class com.mindsparq.keyboard.core.update.** { *; }

# Keep Moshi annotations & generated adapters
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep class **JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Google Play In-App Updates API
-keep class com.google.android.play.core.** { *; }
-dontwarn com.google.android.play.core.**

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Strip verbose/debug/info logs in R8 release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
