# kotlinx.serialization: keep generated serializers for catalog models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.volyarx.fitness.** {
    *** Companion;
}
-keepclasseswithmembers class com.volyarx.fitness.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.volyarx.fitness.**$$serializer { *; }
