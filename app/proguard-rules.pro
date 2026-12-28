# Luma release shrinker rules (R8).
# Room and Compose ship their own consumer rules; the rules below cover what
# this app resolves reflectively.

# --- Stack traces -----------------------------------------------------------
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Moshi ------------------------------------------------------------------
# Codegen adapters (*JsonAdapter) are instantiated reflectively by name.
-keep class **JsonAdapter { *; }
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonQualifier interface * { *; }
-dontwarn com.squareup.moshi.**
-dontwarn org.jetbrains.annotations.**

# --- Firebase Auth ----------------------------------------------------------
# Kept wholesale: auth model classes cross JNI/reflection boundaries in play-services.
-keep class com.google.firebase.auth.** { *; }
-dontwarn com.google.firebase.auth.**

# --- Kotlin / coroutines metadata ------------------------------------------
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn kotlinx.coroutines.**

# --- Kotlin reflection (pulled in by moshi-kotlin; unused codegen-only paths)
-dontwarn kotlin.reflect.**
-keep class kotlin.reflect.jvm.internal.impl.builtins.BuiltInsLoaderImpl
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
