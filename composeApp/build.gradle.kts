import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    // Desktop (Mac and Windows) today. Everything under commonMain is shared, so Android and iOS
    // become new targets here plus a small platform/ file each for the microphone, speaker and storage.
    jvm("desktop")

    sourceSets {
        val desktopMain by getting
        val desktopTest by getting

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

compose.resources {
    packageOfResClass = "com.voicenoodle.app.res"
    generateResClass = always
}

compose.desktop {
    application {
        mainClass = "com.voicenoodle.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Voice Noodle"
            packageVersion = "1.0.0"
            description = "A singing game: sing the notes as they land."
            vendor = "Jess"
            // javax.sound lives in java.desktop; prefs for saved settings.
            modules("java.desktop", "java.prefs")

            macOS {
                bundleID = "com.voicenoodle.app"
                entitlementsFile.set(project.file("entitlements.plist"))
                runtimeEntitlementsFile.set(project.file("entitlements.plist"))
                iconFile.set(project.file("icons/VoiceNoodle.icns"))
                infoPlist {
                    // Without this macOS never asks for the microphone and the app hears silence.
                    extraKeysRawXml = """
                        <key>NSMicrophoneUsageDescription</key>
                        <string>Voice Noodle listens to you sing so it can show how close you are to each note.</string>
                    """.trimIndent()
                }
            }
            windows {
                menuGroup = "Voice Noodle"
                shortcut = true
                perUserInstall = true
                upgradeUuid = "7c1f3a52-4b8e-4d39-9a51-2f6e0d8b9c11"
                iconFile.set(project.file("icons/VoiceNoodle.ico"))
            }
        }
    }
}
