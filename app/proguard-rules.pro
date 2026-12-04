# ProGuard and R8 Optimization Rules for Smart Corner AI

# General optimizations
-dontusemixedcaseclassnames
-optimizationpasses 2
-allowaccessmodification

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

# ML Kit (Play Services AARs supply their own consumer ProGuard rules)
-dontwarn com.google.mlkit.**

# Google Play Services, Billing & AdMob (AARs supply consumer ProGuard rules; keep reflection-only entries)
-dontwarn com.google.android.gms.**
-dontwarn com.google.ads.**
-dontwarn com.android.billingclient.**

# Retrofit, OkHttp, Moshi
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn com.squareup.moshi.**
-keepclassmembers,allowobfuscation class * {
    @com.squareup.moshi.* <fields>;
    @com.squareup.moshi.* <methods>;
}
-keep,allowobfuscation class * extends com.squareup.moshi.JsonAdapter { *; }
-keepclassmembers,allowobfuscation class com.example.data.api.** { *; }
-keepclassmembers,allowobfuscation class com.example.data.model.** { *; }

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
-keepattributes JavascriptInterface, *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class * extends java.lang.Object {
    @android.webkit.JavascriptInterface <methods>;
}
