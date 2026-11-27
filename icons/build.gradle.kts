plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.ravenos.icons"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.annotation:annotation:1.9.1")
    testImplementation("junit:junit:4.13.2")
}

// Build-time generation: weaver-icons (git submodule, pinned) -> res/drawable/*.xml + RavenIcons.kt.
val generate = tasks.register<Exec>("generateIcons") {
    group = "raven"
    description = "Generates vector drawables and RavenIcons.kt from libs/weaver-icons"
    val root = rootProject.projectDir
    workingDir = root
    inputs.dir(root.resolve("libs/weaver-icons/src"))
    inputs.dir(root.resolve("generator/src"))
    inputs.file(root.resolve("generator/Cargo.toml"))
    outputs.dir(projectDir.resolve("src/main/res/drawable"))
    outputs.dir(projectDir.resolve("src/main/kotlin"))
    outputs.dir(projectDir.resolve("src/main/assets/licenses"))
    doFirst {
        if (!root.resolve("libs/weaver-icons/Cargo.toml").exists())
            throw GradleException("submodule missing: run `git submodule update --init --recursive`")
    }
    commandLine("cargo", "run", "--release", "--quiet", "--manifest-path", "generator/Cargo.toml", "--", projectDir.absolutePath)
}
tasks.named("preBuild") { dependsOn(generate) }
tasks.matching { it.name.startsWith("compile") && it.name.contains("Kotlin") }.configureEach { dependsOn(generate) }
tasks.matching { it.name.contains("Resources") || it.name.contains("Assets") }.configureEach { dependsOn(generate) }
