buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:9.1.1")
        classpath("org.jetbrains.kotlin.plugin.compose:org.jetbrains.kotlin.plugin.compose.gradle.plugin:2.3.10")
        classpath("org.jetbrains.kotlin:kotlin-serialization:2.3.10")
    }
}

plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.10" apply false
    // Room needs an annotation processor. KSP is the supported path since KAPT
    // was deprecated; this version matches the Kotlin 2.3 line.
    id("com.google.devtools.ksp") version "2.3.5" apply false
}
