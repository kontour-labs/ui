import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":ui-catalog"))
            // The window and Skia for every desktop OS, which the packaging
            // trims to the one it packs for. `compose.desktop.currentOs` until
            // Compose 1.13 deprecated it; it brought Material as well.
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
        }
    }
}

// Desktop is not a shipping target. This window exists so the component library
// can be run, poked at and screenshotted without an emulator attached.
compose.desktop {
    application {
        mainClass = "io.kontour.ui.catalog.desktop.MainKt"

        // A Mac's trackpad haptics are one call into AppKit through Java's
        // foreign-function API, which warns on first use unless the app says
        // native access is intended. Skiko's own native library is the other
        // caller the flag quiets.
        jvmArgs += "--enable-native-access=ALL-UNNAMED"

        // A Mac's trackpad pinch and twist reach Java only through
        // `com.apple.eawt.event`, which the JDK does not export: without this,
        // `transformGesture` hears a pinch on the trackpad as nothing.
        jvmArgs += "--add-exports=java.desktop/com.apple.eawt.event=ALL-UNNAMED"

        // A release build with Compose 1.13's ahead-of-time cache, made by a
        // training run while it packages, which launches the catalog and lets
        // it draw: see `Main.kt`. JDK 25 or later. `-Pkontour.aot=false` packs
        // the same build without it, which is how the two were timed against
        // each other (2026-12-04 for 0.5.7). ProGuard is off for both, so the
        // cache is the only difference: this window is for poking at the
        // library, not for shipping.
        buildTypes.release {
            proguard { isEnabled.set(false) }
            if (providers.gradleProperty("kontour.aot").getOrElse("true").toBoolean()) {
                aot { mode = AotMode.AotPrebuild }
            }
        }

        nativeDistributions {
            targetFormats(TargetFormat.Deb)
            packageName = "kui"
            packageVersion = "1.0.0"
            // From docs/brand, and the Mac's drawn on Apple's icon grid.
            linux { iconFile.set(project.file("icons/kui.png")) }
            macOS { iconFile.set(project.file("icons/kui.icns")) }
        }
    }
}
