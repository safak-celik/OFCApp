# R8 rules for the release build. Keep this file small: every rule must have a reason.

# Readable stack traces in Crashlytics/Play: keep file names and line numbers, hide the original file name.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization looks up generated serializers by name (Companion.serializer(), $$serializer).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    *** $serializer;
    kotlinx.serialization.KSerializer serializer(...);
}

# Koin resolves definitions by class reference; stay safe for reflection-based lookups.
-keepclassmembers class * { public <init>(...); }
-dontwarn org.koin.**

# Ktor on OkHttp pulls in optional classes that are not on Android.
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**
-dontwarn io.ktor.**
