# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class app.talkspark.** {
    *** Companion;
}
-keepclasseswithmembers class app.talkspark.** {
    kotlinx.serialization.KSerializer serializer(...);
}
