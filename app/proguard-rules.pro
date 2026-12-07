-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

-keep,includedescriptorclasses class com.moryjin.moriyumi.core.model.**$$serializer { *; }
-keepclassmembers class com.moryjin.moriyumi.core.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.moryjin.moriyumi.core.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class androidx.room.** { *; }

# PDFBox-Android optional JPEG-2000 & crypto references
-dontwarn com.gemalto.jp2.**
-dontwarn org.bouncycastle.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-keep class com.tom_roush.pdfbox.** { *; }
