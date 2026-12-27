import org.jetbrains.compose.desktop.application.dsl.TargetFormat


plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    implementation(projects.shared)

    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "${AppConfig.packageName}.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            targetFormats(
                TargetFormat.Msi,    // Windows
                TargetFormat.Exe,    // Windows
                TargetFormat.Dmg,    // macOS
                TargetFormat.Pkg,    // macOS
                TargetFormat.Deb,    // Linux
                TargetFormat.Rpm     // Linux
            )
            packageName = AppConfig.appName
            packageVersion = AppConfig.appVersion

            windows {
                iconFile.set(project.file("icons/icon.ico"))
            }

            macOS {
                iconFile.set(project.file("icons/icon.icns"))
            }

            linux {
                iconFile.set(project.file("icons/icon.png"))
            }
        }
    }
}
