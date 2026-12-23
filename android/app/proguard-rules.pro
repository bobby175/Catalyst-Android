-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.catalyst.ai.**$$serializer { *; }
-keepclassmembers class com.catalyst.ai.** {
    *** Companion;
}
-keepclasseswithmembers class com.catalyst.ai.** {
    kotlinx.serialization.KSerializer serializer(...);
}
