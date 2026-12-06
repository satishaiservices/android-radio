# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class in.satishyadav.ragaradio.data.remote.**$$serializer { *; }
-keepclassmembers class in.satishyadav.ragaradio.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class in.satishyadav.ragaradio.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit
-keepattributes Signature, InnerClasses, EnclosingMethod
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep interface in.satishyadav.ragaradio.data.remote.RadioBrowserApi { *; }
-dontwarn kotlin.Unit
-dontwarn retrofit2.Platform
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
