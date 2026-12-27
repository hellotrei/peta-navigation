# Keep kotlinx.serialization serializers & Nav3 NavKey routes
-keep class * implements androidx.navigation3.runtime.NavKey { *; }
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class id.peta.nav.**$$serializer { *; }
-keepclassmembers class id.peta.nav.** {
    *** Companion;
}
-keepclasseswithmembers class id.peta.nav.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Strip low-level debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
