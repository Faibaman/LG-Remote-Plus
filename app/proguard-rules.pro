# Keep kotlinx.serialization classes and serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class com.lgremoteplus.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.lgremoteplus.**$$serializer { *; }
-keepclassmembers class com.lgremoteplus.data.** { *; }
-keepclassmembers class com.lgremoteplus.network.** { *; }
-keepclassmembers class com.lgremoteplus.pairing.** { *; }
-keepclassmembers class com.lgremoteplus.applications.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
