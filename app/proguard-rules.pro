# Add project specific ProGuard rules here.
# Preserve line numbers for readable release crash stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Anchor Android framework entry points (services, receivers, widgets, tiles)
-keep class com.example.service.** { *; }
-keep class com.example.notifications.** { *; }
-keep class com.example.widget.** { *; }

# Keep Moshi / reflection-based data models used for persistence & serialization
-keep class com.example.data.local.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep OkHttp / Retrofit / Moshi rules safely
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclassmembers,allowobfuscation class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Room generated database & entity constructors
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
