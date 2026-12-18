# Musx R8 configuration.
#
# Referenced by app/build.gradle.kts. Kept deliberately close to BitChord's
# approach: nothing is obfuscated, and every library that reaches for classes by
# name is kept whole. R8 is then left free to optimise Compose, Media3,
# coroutines and Musx's own code, which is where the actual time goes.
#
# Note: minification is currently disabled in the release build type. These
# rules exist so that turning it on is a one-line change rather than a project.

-dontobfuscate

# Keep annotations and generic signatures readable in crash reports.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, SourceFile, LineNumberTable

# ---- Kotlin / coroutines ---------------------------------------------------
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# kotlinx.serialization: generated serializers are looked up reflectively.
-keepattributes RuntimeVisibleAnnotations
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.musx.player.**$$serializer { *; }

# ---- Media3 / ExoPlayer ----------------------------------------------------
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }

# ---- OkHttp / Ktor ---------------------------------------------------------
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keep class io.ktor.** { *; }

# ---- NewPipeExtractor workflow --------------------------------------------
# NewPipe resolves services, stream extractors and downloaders by class name
# from annotations, so the whole tree has to survive.
-keep class org.schabi.newpipe.extractor.** { *; }
-dontwarn org.schabi.newpipe.**

# ---- Rhino (YouTube player JavaScript) ------------------------------------
-keep class org.mozilla.javascript.** { *; }
-dontwarn org.mozilla.javascript.**

# ---- SMBJ / BouncyCastle ---------------------------------------------------
-keep class com.hierynomus.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn com.hierynomus.**

# ---- jsoup, protobuf-lite --------------------------------------------------
-keep class org.jsoup.** { *; }
-keep class com.google.protobuf.** { *; }

# ---- Coil -------------------------------------------------------------------
-dontwarn coil3.**

# ---- The playback service is referenced from the manifest -----------------
-keep class com.musx.player.playback.PlaybackService { *; }
-keep class com.musx.player.MainActivity { *; }
-keep class com.musx.player.App { *; }

# ---- Data models round-tripped through JSON --------------------------------
-keep class com.musx.player.data.model.** { *; }

# ---- Missing JVM-only classes referenced by third-party libraries ---------
-dontwarn java.lang.management.**
-dontwarn javax.el.**

