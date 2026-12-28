# Keep readable stack traces in release builds.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# SQLCipher native/JNI callbacks (libsqlcipher.so)
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# SQLDelight driver, schema, and generated database/query models
-keep class app.cash.sqldelight.** { *; }
-keep class com.example.app11.shared.db.** { *; }
-dontwarn app.cash.sqldelight.**

# Koin DI & ViewModels resolved by reflection/class reference
-keep class org.koin.** { *; }
-keep class com.example.app11.viewmodel.** { *; }
-keep class com.example.app11.di.** { *; }
-keep class com.example.app11.shared.di.** { *; }
-dontwarn org.koin.**

# App components referenced from AndroidManifest / WorkManager / widgets
-keep class com.example.app11.App11App { *; }
-keep class com.example.app11.MainActivity { *; }
-keep class com.example.app11.widget.** { *; }
-keep class com.example.app11.reminder.** { *; }
-keep class androidx.work.** { *; }

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.app11.shared.**$$serializer { *; }
-keepclassmembers class com.example.app11.shared.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.app11.shared.** {
    kotlinx.serialization.KSerializer serializer(...);
}
