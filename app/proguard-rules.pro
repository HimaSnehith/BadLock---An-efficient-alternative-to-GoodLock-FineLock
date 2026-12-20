# Keep generic signatures and annotations for Gson TypeToken deserialization
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Keep Badlock data models serialized/deserialized by Gson
-keep class com.dark.badlock.data.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Jsoup uses reflection for some internal entities/parsers
-dontwarn org.jsoup.**
-keep class org.jsoup.nodes.** { *; }

# Keep WorkManager worker constructor
-keep class com.dark.badlock.logic.UpdateWorker { *; }

# Suppress harmless warnings from optional annotations
-dontwarn org.intellij.lang.annotations.**
-dontwarn javax.annotation.**
