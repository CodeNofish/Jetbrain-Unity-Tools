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

intellijPlatform {
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN").filter { it.isNotBlank() }
    }

    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN").filter { it.isNotBlank() }
        privateKey = providers.environmentVariable("PRIVATE_KEY").filter { it.isNotBlank() }
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD").filter { it.isNotBlank() }
    }

    pluginVerification {
        ides {
            current()
            create(IntelliJPlatformType.IntellijIdeaUltimate, platformVersion)
            create(IntelliJPlatformType.PyCharm, "2026.3.0.2")
            create(IntelliJPlatformType.GoLand, "2026.3.0.1")
            create(IntelliJPlatformType.Rider, platformVersion) {
                useInstaller = false
            }
            create(IntelliJPlatformType.WebStorm, "2026.2.5.1")
            create(IntelliJPlatformType.CLion, "2026.2.5.1")
            create(IntelliJPlatformType.PhpStorm, "2026.2.5.1")
            create(IntelliJPlatformType.RubyMine, "2026.2.5.1")
            create(IntelliJPlatformType.RustRover, "2026.3.1.1")
            create(IntelliJPlatformType.DataGrip, "2026.3.0.1")
        }
    }
}
