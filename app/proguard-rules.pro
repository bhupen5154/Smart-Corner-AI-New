# ProGuard and R8 Optimization Rules for Smart Corner AI

# General optimizations
-optimizationpasses 5
-allowaccessmodification
-repackageclasses ''
-dontusemixedcaseclassnames

# Keep annotations and generic signatures required for Room & Moshi reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip android.util.Log calls in release build to shrink bytecode size
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# ML Kit (Face Detection, Text Recognition, Selfie Segmentation)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.mlkit.**

# Retrofit, OkHttp, Moshi
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
    @com.squareup.moshi.* <methods>;
}

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class * { *; }

# Keep serializable data classes
-keepclassmembers class com.example.data.models.** { *; }

# TensorFlow Lite
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Jetpack Compose & Navigation
-dontwarn androidx.compose.**
-keep class androidx.compose.** { *; }
-keep class com.example.ui.** { *; }


