# ProGuard and R8 Optimization Rules for Smart Corner AI

# General optimizations
-dontusemixedcaseclassnames
-dontoptimize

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
-dontwarn com.google.mlkit.**

# Google Play Services & AdMob
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.ads.** { *; }
-dontwarn com.google.android.gms.**

# Retrofit, OkHttp, Moshi
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.squareup.moshi.**
-keepclassmembers class * {
    @com.squareup.moshi.* <fields>;
    @com.squareup.moshi.* <methods>;
}
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keepclassmembers class com.example.data.api.** { *; }
-keepclassmembers class com.example.data.model.** { *; }

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Jetpack Compose & ViewModel
-dontwarn androidx.compose.**

# Keep Javascript Interfaces for Mantra RD Service and WebView
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep eFPS Smart components
-keep class com.example.efps.** { *; }
