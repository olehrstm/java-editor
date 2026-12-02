plugins {
    application
    alias(libs.plugins.shadow)
}

val baseVersion = providers
    .fileContents(rootProject.layout.projectDirectory.file("version.txt"))
    .asText
    .get()
    .trim()

val isRelease = providers.gradleProperty("release").isPresent

group = "de.olehrstm.editor"
version = if (isRelease) baseVersion else "$baseVersion-development"

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    implementation(libs.logback)
    implementation(libs.slf4j)

    implementation(libs.flatlaf)
    implementation(libs.flatlaf.intellij.themes)
    implementation(libs.flatlaf.jetbrains.mono)
    implementation(libs.flatlaf.extras)
    implementation(libs.rsyntaxtextarea)
}

testing {
    suites {
        // Configure the built-in test suite
        val test = named<JvmTestSuite>("test") {
            // Use JUnit Jupiter test framework
            useJUnitJupiter("6.0.1")
        }
    }
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release = 25
    }

    jar {
        val projectName = project.name
        inputs.property("projectName", projectName)

        from("LICENSE") {
            rename { "${it}_$projectName" }
        }
        archiveClassifier = "plain"
    }

    shadowJar {
        archiveFileName = "java-editor-${version}.jar"
        mergeServiceFiles()
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "de.olehrstm.editor.App"
}
/*
 * Portable releases
 */
val appName = "java-editor"
val appVersion = version.toString()
val numericAppVersion = appVersion.substringBefore('-') // jpackage wants N[.N[.N]]

val hostOs = providers.systemProperty("os.name").get()
val isWindows = hostOs.startsWith("Windows")
val exe = if (isWindows) ".exe" else ""
val platform = run {
    val os = when {
        isWindows -> "windows"
        hostOs.startsWith("Mac") -> "macos"
        else -> "linux"
    }
    val arch = when (val a = providers.systemProperty("os.arch").get()) {
        "amd64", "x86_64" -> "x64"
        else -> a
    }
    "$os-$arch"
}

val jdkHome = javaToolchains.launcherFor(java.toolchain).map { it.metadata.installationPath }
fun jdkTool(name: String): String = jdkHome.get().file("bin/$name$exe").asFile.absolutePath

val jdkModules = jdkHome.flatMap { home ->
    providers.exec { commandLine(home.file("bin/java$exe").asFile, "--list-modules") }
        .standardOutput.asText
}.map { out ->
    out.lineSequence()
        .map { it.substringBefore('@').trim() }
        .filter { it.isNotEmpty() && it !in setOf("jdk.jlink", "jdk.jpackage") }
        .joinToString(",")
}

val portableDir = layout.buildDirectory.dir("portable")

val preparePortableInput = tasks.register<Sync>("preparePortableInput") {
    description = "Copies only the shadow jar into build/portable/input for jpackage."
    group = "distribution"
    from(tasks.shadowJar)
    into(portableDir.map { it.dir("input") })
}

val jlinkRuntime = tasks.register<Exec>("jlinkRuntime") {
    description = "Builds a Java runtime image (all JDK modules except jlink/jpackage)."
    group = "distribution"
    val modules = jdkModules
    val out = portableDir.map { it.dir("runtime") }
    inputs.property("modules", modules)
    outputs.dir(out)
    executable = jdkTool("jlink")
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "--add-modules", modules.get(),
            "--strip-debug", "--no-header-files", "--no-man-pages",
            "--compress", "zip-6",
            "--output", out.get().asFile.absolutePath,
        )
    })
    doFirst { out.get().asFile.deleteRecursively() }
}

val jpackageImage = tasks.register<Exec>("jpackageImage") {
    description = "Creates the $appName app image with jpackage."
    group = "distribution"
    val input = portableDir.map { it.dir("input") }
    val runtime = portableDir.map { it.dir("runtime") }
    val dest = portableDir.map { it.dir("image") }
    val mainJar = tasks.shadowJar.flatMap { it.archiveFileName }
    val mainClass = application.mainClass
    val name = appName
    val ver = numericAppVersion

    inputs.files(preparePortableInput).withPropertyName("input")
    inputs.files(jlinkRuntime).withPropertyName("runtime")
    inputs.property("mainJar", mainJar)
    inputs.property("mainClass", mainClass)
    inputs.property("appVersion", ver)
    outputs.dir(dest)

    executable = jdkTool("jpackage")
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "--type", "app-image",
            "--name", name,
            "--input", input.get().asFile.absolutePath,
            "--main-jar", mainJar.get(),
            "--main-class", mainClass.get(),
            "--runtime-image", runtime.get().asFile.absolutePath,
            "--app-version", ver,
            "--dest", dest.get().asFile.absolutePath,
        )
    })
    doFirst { dest.get().asFile.deleteRecursively() }
}

tasks.register<Zip>("portableZip") {
    description = "Packages the app image as a portable $platform zip in build/distributions."
    group = "distribution"
    from(jpackageImage) // outputs and dependsOn
    archiveFileName = "$appName-$appVersion-$platform-portable.zip"
    destinationDirectory = layout.buildDirectory.dir("distributions")
}
