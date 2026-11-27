plugins { id("org.jetbrains.kotlin.jvm") }

kotlin { jvmToolchain(21) }

dependencies { testImplementation("junit:junit:4.13.2") }

// Rasterises the generated drawables (java.awt, headless) into build/reports/contact-sheet.png.
tasks.test {
    dependsOn(":icons:generateIcons")
    systemProperty("java.awt.headless", "true")
    testLogging { showStandardStreams = true }
}
