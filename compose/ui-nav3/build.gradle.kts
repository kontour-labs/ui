import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.dokka)
    `maven-publish`
}

// Navigation 3 scene strategies that lay out with `:ui`'s pane scaffolds.
//
// A module of its own so that `:ui` takes no navigation dependency at all: the
// scaffolds work for anyone, and this is the part that turns a back stack into
// one. The ready-made adaptive strategy for Navigation 3 is Material's, and
// `checkNoMaterial` below is what keeps it out — which is the whole reason this
// module exists.
kontourPublishing(
    displayName = "Kontour UI for Navigation 3",
    summary = "Navigation 3 scene strategies built on Kontour UI's pane scaffolds, without Material.",
)

dokka {
    // The same gate `:ui` sets: a warning is a broken `[Link]` in the KDoc.
    dokkaPublications.configureEach {
        failOnWarning = true
    }
    moduleName = "kontour-ui-nav3"
    moduleVersion = kontourDocsVersion()

    // Documented from common code. This module has no platform code of its own,
    // and Dokka's Android source set would need `:ui` *compiled* for Android —
    // an SDK — to say nothing the common one does not.
    dokkaSourceSets.matching { it.name.startsWith("android") }.configureEach {
        suppress.set(true)
    }

    dokkaSourceSets.configureEach {
        includes.from("Module.md")
        enableJdkDocumentationLink = false
        sourceLink {
            localDirectory = layout.projectDirectory.dir("src").asFile
            remoteUrl("https://github.com/kontour-labs/ui/tree/main/compose/ui-nav3/src")
            remoteLineSuffix = "#L"
        }
    }
}

kotlin {
    // The public API, checked in under `api/`. See `:ui` for why.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation {
        filters {
            exclude {
                byNames.add("**.ComposableSingletons**")
            }
        }
    }

    // Main compilations only, for the reason `:ui` gives.
    targets.configureEach {
        compilations.configureEach {
            if (name == "main") {
                compileTaskProvider.configure {
                    compilerOptions.allWarningsAsErrors.set(true)
                }
            }
        }
    }

    // The same six targets as `:ui`. A strategy that could not follow the library
    // onto one of them would make that target the one without navigation.
    // Java 11 bytecode, against Java 11's library, as `:haptics` is. It was the
    // toolchain's own, Java 25, and the builders a caller's code inlines carry
    // their bytecode into it — so an app using the JVM artifact had to compile
    // for Java 25 too. Reported from an app building on 0.4.2.
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            freeCompilerArgs.add("-Xjdk-release=11")
        }
    }

    iosArm64()
    iosSimulatorArm64()

    js {
        browser()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    android {
        namespace = "io.kontour.ui.nav3"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            // All `api`: `SceneStrategy`, `NavEntry` and `PaneScaffoldDefaults`
            // appear in this module's public signatures, so a caller cannot use
            // it without them on its own compile classpath.
            api(project(":ui"))
            api(libs.navigation3.ui)
            api(libs.navigation3.runtime)
            // `implementation`: `SceneBack` reads the dispatcher owner, and
            // nothing public mentions it. It reached the platform compiles
            // through Navigation 3 and not the common metadata one, so Dokka —
            // the one task that compiles `commonMain` on its own — failed.
            implementation(libs.navigationevent.compose)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.uiTest)
        }

        jvmTest.dependencies {
            // No `compose.desktop.currentOs` since Compose 1.13: the desktop
            // artifacts carry Skia for every OS themselves, so the UI already
            // depended on is a real canvas to render into. currentOs also
            // brought Material, which this library never wants.
            implementation(libs.compose.ui)
        }
    }
}

checkNoMaterial()

// The web test tasks, off for the reason `:ui`'s build gives at length: a
// library has no executable for them to run in, and the check that insists on
// one is switched off with them.
tasks.matching {
    it.name.startsWith("checkComposeUiTestConfiguration") ||
        it.name in setOf("jsTest", "jsBrowserTest", "wasmJsTest", "wasmJsBrowserTest")
}.configureEach { enabled = false }

// The region the rest of the suite runs in, and the same cap on a slow test.
tasks.withType<Test>().configureEach {
    systemProperty("user.language", "en")
    systemProperty("user.country", "AU")
    systemProperty("kotlinx.coroutines.test.default_timeout", "5m")
}
