import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.changelog")
    id("org.jetbrains.qodana")
    id("org.jetbrains.intellij.platform")
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
// Target IDE is selected through Gradle properties (see gradle.properties and README.md).
// platformType accepts any IntelliJPlatformType product code listed in README.md.
val platformType = providers.gradleProperty("platformType").get()
val platformVersion = providers.gradleProperty("platformVersion").get()

dependencies {
    testImplementation(libs.junit)

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        when (platformType) {
            "AI" -> androidStudio(platformVersion)
            "CL" -> clion(platformVersion)
            "DB", "DG" -> datagrip(platformVersion)
            "DS" -> dataspell(platformVersion)
            "FB", "FLIJ" -> fleetBackend(platformVersion)
            "GW" -> gateway(platformVersion)
            "GO" -> goland(platformVersion)
            "IC", "IJ", "IU" -> intellijIdea(platformVersion)
            "MPS" -> mps(platformVersion)
            "PS" -> phpstorm(platformVersion)
            "PC", "PY" -> pycharm(platformVersion)
            "RD" -> rider(platformVersion)
            "RM" -> rubymine(platformVersion)
            "RR" -> rustRover(platformVersion)
            "WS" -> webstorm(platformVersion)
            "JC", "JBC" -> create(IntelliJPlatformType.JetBrainsClient, platformVersion)
            else -> error("Unsupported platformType '$platformType'. See README.md for supported codes.")
        }
        testFramework(TestFrameworkType.Platform)

        // Add plugin dependencies for compilation here, for example:
        // bundledPlugin("com.intellij.java")
    }
}
