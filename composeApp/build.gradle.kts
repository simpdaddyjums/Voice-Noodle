import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    // Mac, Windows and Linux. Android and iPhone targets go here later; commonMain is ready for them.
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        val desktopMain by getting { dependencies { implementation(compose.desktop.currentOs) } }
    }
}

compose.resources {
    packageOfResClass = "com.voicenoodle.app.res"
    generateResClass = always
}

compose.desktop.application {
    mainClass = "com.voicenoodle.app.MainKt"
    nativeDistributions {
        targetFormats(TargetFormat.Dmg, TargetFormat.Exe)
        packageName = "Voice Noodle"
        packageVersion = "1.0.0"
        description = "Sing the falling notes"
        vendor = "Voice Noodle"
        modules("java.prefs")
        macOS {
            bundleID = "com.voicenoodle.app"
            iconFile.set(rootProject.file("icons/icon.icns"))
            infoPlist {
                extraKeysRawXml = """
  <key>NSMicrophoneUsageDescription</key>
  <string>Voice Noodle listens to your singing to show how close each note is. Nothing is recorded or sent anywhere.</string>"""
            }
        }
        windows {
            iconFile.set(rootProject.file("icons/icon.ico"))
            shortcut = true
            menu = true
            perUserInstall = true
            upgradeUuid = "6f0c2c1e-5a0b-4f57-9a39-7d2f3c5f1b84"
        }
    }
}
