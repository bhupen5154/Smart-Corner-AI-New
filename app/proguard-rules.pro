# ProGuard and R8 Optimization Rules for Smart Corner AI

# General R8 optimizations & package flattening for high obfuscation % and smaller DEX/APK size
-dontusemixedcaseclassnames
-repackageclasses 'o'
-allowaccessmodification

# Keep annotations and generic signatures required for Room, Retrofit & Moshi reflection
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip debug/verbose/info Log calls in release build to shrink bytecode and reduce runtime overhead
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# ML Kit (Play Services AARs supply their own consumer ProGuard rules, except firebase-components 16.1.0 omits <init>() in R8 full mode)
-dontwarn com.google.mlkit.**
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
    public java.util.List getComponents();
}

# Google Play Services, Billing & AdMob (AARs supply consumer ProGuard rules)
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

# Room Database (keep only database constructors; allow obfuscation on entities & DAOs)
-dontwarn androidx.room.**
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keepclassmembers,allowobfuscation @androidx.room.Entity class * { *; }
-keepclassmembers,allowobfuscation @androidx.room.Dao interface * { *; }

# Jetpack Compose & ViewModel
-dontwarn androidx.compose.**

# Keep ONLY JavascriptInterface methods for WebView Mantra RD Service bridge
# (Avoid '-keep class * extends java.lang.Object' which prevents R8 from obfuscating/shrinking the entire app)
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep,allowobfuscation class com.example.efps.WebViewManager$MantraRdBridge {
    @android.webkit.JavascriptInterface <methods>;
}
