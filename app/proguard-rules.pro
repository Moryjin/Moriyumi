-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

-keep,includedescriptorclasses class com.moryjin.moriyumi.core.model.**$$serializer { *; }
-keepclassmembers class com.moryjin.moriyumi.core.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.moryjin.moriyumi.core.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class androidx.room.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
