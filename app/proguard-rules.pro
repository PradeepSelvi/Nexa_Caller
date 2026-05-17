# WebRTC
-keep class org.webrtc.** { *; }
-keep class com.google.webrtc.** { *; }

# Supabase / Ktor
-keep class io.github.jan.supabase.** { *; }
-keep class io.ktor.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.nexacall.app.**$$serializer { *; }
-keepclassmembers class com.nexacall.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.nexacall.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}