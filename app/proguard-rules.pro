# Unfilter ProGuard / R8 Rules

# Entry points
-keep class com.escapebranch.unfilter.UnfilterApplication { *; }
-keep class com.escapebranch.unfilter.MainActivity { *; }
-keep class com.escapebranch.unfilter.core.crash.CrashRecoveryActivity { *; }

# Keep engine classes & models cleanly
-keep class com.escapebranch.unfilter.engine.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.escapebranch.unfilter.**$$serializer { *; }
-keepclassmembers class com.escapebranch.unfilter.** {
    *** Companion;
}
-keepclasseswithmembers class com.escapebranch.unfilter.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Google Play Core (In-App Updates & Reviews)
-keep class com.google.android.play.core.** { *; }
-dontwarn com.google.android.play.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coroutines
-dontwarn kotlinx.coroutines.**
