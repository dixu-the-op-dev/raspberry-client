# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.raspberry.client.data.**$$serializer { *; }
-keepclassmembers class com.raspberry.client.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.raspberry.client.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
