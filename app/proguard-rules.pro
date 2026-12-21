# VClass App ProGuard Rules

# Keep Room entities
-keep class com.vclass.app.data.local.** { *; }
-keep class com.vclass.app.data.model.** { *; }

# Keep Retrofit models
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.vclass.app.data.model.** { <fields>; }

# Gson
-keepattributes *Annotation*
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Coil
-keep class coil.** { *; }

# Keep DataStore
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Strip verbose/debug logs from release builds so session data and API
# payloads never reach logcat on user devices.
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
}
