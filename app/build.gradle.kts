import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Shared demo app code for all platforms. The Android application itself lives in :androidApp,
// as AGP 9 does not support com.android.application in a Kotlin Multiplatform module.
plugins {
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.jetbrainsComposePlugin)
}

// ktmidi-jvm-desktop is built for Java 22, so the desktop app needs a Java 22+ runtime.
val desktopJdkVersion = 25

kotlin {
    jvmToolchain(desktopJdkVersion)

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig {
                outputFileName = "demoapp.js"
            }
        }
        //nodejs {}
        binaries.executable()
    }

    android {
        namespace = "org.androidaudioplugin.composeaudiocontrols.demoapp.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
        androidResources { enable = true }
    }

    jvm("desktop")

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeAudioControlsDemoApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.core.ktx)
        }
        commonMain.dependencies {
            api(project(":compose-audio-controls"))
            api(project(":compose-audio-controls-midi"))

            api(libs.ktmidi)
            implementation(libs.components.resources)
            implementation(libs.ui.tooling.preview)
        }
        getByName("desktopMain").dependencies {
            implementation(libs.ui)
            implementation(libs.foundation)
            implementation(libs.ktmidi.jvm.desktop)
        }
    }
}

compose.desktop {
    application {
        mainClass = "MainKt"
        // Run and package with the toolchain JDK, not with whatever JVM runs Gradle.
        javaHome = javaToolchains.launcherFor {
            languageVersion = JavaLanguageVersion.of(desktopJdkVersion)
        }.get().metadata.installationPath.asFile.absolutePath
        // ktmidi's libremidi backend uses FFM (java.lang.foreign) restricted methods.
        jvmArgs += "--enable-native-access=ALL-UNNAMED"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "org.androidaudioplugin.composeaudiocontrols.demoapp"
            packageVersion = "1.0.0"
        }
    }
}
