import org.gradle.process.ExecOperations
import javax.inject.Inject

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.neoruaa.glasmio.icons"
    compileSdk = 37
    defaultConfig {
        minSdk = 31
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
    }
}

val sfComposeVersion = "0.1.2"
val symbolData = configurations.create("symbolData") {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    api(platform("androidx.compose:compose-bom:2026.09.00"))
    api("androidx.compose.ui:ui")
    api("androidx.compose.foundation:foundation:1.12.1")
    api("androidx.compose.material3:material3:1.4.0")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.github.nevodev:sfcompose") {
        version { strictly("[$sfComposeVersion]") }
        exclude(group = "androidx.compose", module = "compose-bom")
    }
    add(symbolData.name, "io.github.nevodev:sfcompose-catalog:$sfComposeVersion:build-data@zip")
}

@CacheableTask
abstract class PackageSfComposeAssets @Inject constructor(
    private val execOperations: ExecOperations,
) : DefaultTask() {
    @get:Input abstract val pythonExec: Property<String>
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val packager: RegularFileProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.NONE)
    abstract val catalog: ConfigurableFileCollection
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val fontCatalog: RegularFileProperty
    @get:Internal abstract val sourceRoots: ConfigurableFileCollection
    @get:Input val selected: Boolean get() = !sourceRoots.isEmpty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE)
    val sources get() = sourceRoots.asFileTree.matching { include("**/*.kt", "**/*.java", "**/*.xml") }
    @get:Input abstract val keep: ListProperty<String>
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val args = listOf(
            pythonExec.get(), packager.get().asFile.absolutePath,
            "--catalog", catalog.singleFile.absolutePath,
            "--font-catalog", fontCatalog.get().asFile.absolutePath,
            "--output", outputDirectory.get().asFile.absolutePath,
        ) + sourceRoots.files.flatMap { listOf("--source", it.absolutePath) } +
            keep.get().flatMap { listOf("--keep", it) }
        execOperations.exec { commandLine(args) }
    }
}

val resolvedPython = listOf(
    rootProject.file(".venv/Scripts/python.exe"),
    rootProject.file(".venv/bin/python3"),
).firstOrNull { it.exists() }?.absolutePath ?: "python3"

val componentSources = rootProject.subprojects.filter { it.name.startsWith("glasmio-") }
    .map { it.file("src/main") }

val librarySymbols = tasks.register<PackageSfComposeAssets>("packageLibrarySfComposeAssets") {
    pythonExec.set(resolvedPython)
    packager.set(rootProject.layout.projectDirectory.file("scripts/package_sfcompose.py"))
    fontCatalog.set(layout.projectDirectory.file("src/main/java/io/github/neoruaa/glasmio/icons/SfSymbolCatalog.kt"))
    inputs.file(rootProject.file("scripts/generate_sf_symbol_catalog.py")).withPathSensitivity(PathSensitivity.NONE)
    catalog.from(symbolData)
    sourceRoots.from(componentSources)
    keep.set(emptyList())
    outputDirectory.set(layout.buildDirectory.dir("generated/sfcompose/Library/assets"))
}

androidComponents.onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(librarySymbols, PackageSfComposeAssets::outputDirectory)
}
