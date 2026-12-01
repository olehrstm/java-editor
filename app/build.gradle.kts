plugins {
    application
}

group = "de.olehrstm.editor"
version = providers
    .gradleProperty("app_version")
    .orElse(
        providers
            .fileContents(rootProject.layout.projectDirectory.file("version.txt"))
            .asText
            .map { "${it.trim()}-development" },
    ).get()

dependencies {
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    implementation(libs.logback)
    implementation(libs.slf4j)

    implementation(libs.flatlaf)
    implementation(libs.flatlaf.intellij.themes)
    implementation(libs.flatlaf.jetbrains.mono)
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

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    val projectName = project.name
    inputs.property("projectName", projectName)

    from("LICENSE") {
        rename { "${it}_$projectName" }
    }
}

application {
    mainClass = "de.olehrstm.editor.App"
}
