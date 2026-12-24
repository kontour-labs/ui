import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

/**
 * Publishing, for every module that ships: the version, the coordinate task,
 * the repository and the POM.
 *
 * Here rather than in `ui/build.gradle.kts` because there are three published
 * modules, `:ui`, `:ui-nav3` and `:haptics`, and they must never disagree about
 * which release they are. A second copy of the version rule below would be a
 * second set of answers to the question it exists to settle.
 *
 * ### The repository
 *
 * `https://maven.kontour.io`: an R2 bucket, public through its custom domain,
 * holding files laid out as Maven lays them out. Gradle publishes into
 * `build/release-repo` (`publishAllPublicationsToReleaseRepository`), and
 * `.github/scripts/r2-release.sh` uploads that, having first fetched each
 * artifact's `maven-metadata.xml` into it so that publishing adds the new
 * version to the list rather than writing a list of one. The set-up is
 * `docs/building/releasing.md`.
 *
 * Not Maven Central: its free tier caps how much a month's releases may weigh,
 * and one release of the icons is about that. Until 0.4.5 the library was on
 * GitHub Packages, which needs a token even to read.
 *
 * ### The version
 *
 * A release is `git tag v0.2.0` and nothing else. Three sources, in this order:
 *
 *  1. `-Pkontour.version=…`, for a deliberate publish that is not a tag.
 *  2. The tag being built — and **only** a tag.
 *  3. `0.5.0-SNAPSHOT`, for everything else: the release after the last tag.
 *
 * Rule 2 used to read `GITHUB_REF_NAME` without asking what kind of ref it was,
 * which meant a branch build took the *branch name* as its version. This would
 * have published `io.kontour:ui:claude/compose-multiplatform-components-lz1c97`
 * — a coordinate with a slash in it — the first time anything ran `publish`
 * outside a tag, while the comment above it claimed a branch build was a
 * snapshot. `GITHUB_REF_TYPE` is the field that answers the question.
 *
 * The result is then checked, because the failure mode is silent: a release is
 * never replaced — the upload refuses a version already there — and the check
 * costs one regex.
 *
 * Everything is read through `providers`, never `System.getenv`. The
 * configuration cache is on (`gradle.properties`), and a direct environment read
 * at configuration time is invisible to it: the cached entry would be reused
 * with last run's token baked in.
 *
 * **This publishes from Linux.** Kotlin 2.x cross-compiles Apple *klibs* — which
 * is what a library consumer resolves — so a Linux publish uploads the complete
 * set, verified by publishing locally and reading `native_targets=ios_arm64` out
 * of the klib manifest. What still needs Xcode is *linking a framework*, and
 * that happens in the consuming app, not here.
 *
 * ### The licences
 *
 * Every archive carries this library's licence, and a module that bundles other
 * people's work carries theirs and `NOTICE` as well. Until 0.6.0 none did: the
 * texts were in the repository, and the fonts were in the jar without them. They go
 * in a folder named after the module, because an app that merges its jars into one
 * stops at two files with the same path.
 *
 * @param displayName The POM's `name`.
 * @param summary The POM's `description`.
 * @param licenceNote The licence's `comments`, for what an artifact bundles under
 *   a licence of its own: `:ui`'s fonts. Null for a module that bundles nothing.
 *   The licences themselves are in the module's `licenses/`, and `NOTICE` lists them.
 */
fun Project.kontourPublishing(
    displayName: String,
    summary: String,
    licenceNote: String? = null,
) {
    group = "io.kontour"
    version = providers.gradleProperty("kontour.version")
        .orElse(
            providers.environmentVariable("GITHUB_REF_TYPE")
                .zip(providers.environmentVariable("GITHUB_REF_NAME")) { type, name ->
                    if (type == "tag") name.removePrefix("v") else ""
                }
                .filter { it.isNotEmpty() }
        )
        .orElse("0.5.0-SNAPSHOT")
        .map { candidate ->
            require(Regex("""^\d+\.\d+\.\d+(?:-[0-9A-Za-z.]+)?$""").matches(candidate)) {
                "`$candidate` is not a publishable version. A release tag is `v1.2.3`, " +
                    "optionally with a `-rc1`-style suffix; anything else has to come " +
                    "through -Pkontour.version. This check exists because the alternative " +
                    "is noticing after the upload."
            }
            candidate
        }
        .get()

    // What this build would publish as:
    //
    //     ./gradlew :ui:coordinate
    //
    // The version comes from three sources with a precedence between them, and
    // without this there is no way to ask which one won short of running a
    // publish and reading the upload. That is how a branch build came to be
    // publishable as `io.kontour:ui:some/branch` unnoticed.
    val coordinate = "$group:$name:$version"
    tasks.register("coordinate") {
        group = "help"
        description = "Prints the group:artifact:version this build would publish as."
        // Captured above, at configuration time: a `doLast` that read `project`
        // would hold the project reference and break the configuration cache.
        doLast { println(coordinate) }
    }

    val legal = "META-INF/$group.$name"
    val top = rootProject.layout.projectDirectory.dir("..")
    val licences = layout.projectDirectory.dir("licenses")
    tasks.withType<AbstractArchiveTask>().configureEach {
        from(top.file("LICENSE")) { into(legal) }
        if (licenceNote != null) {
            from(top.file("NOTICE")) { into(legal) }
            from(licences) { into("$legal/licenses") }
        }
    }

    extensions.configure<PublishingExtension> {
        repositories {
            maven {
                name = "Release"
                url = rootProject.layout.buildDirectory.dir("release-repo").get().asFile.toURI()
            }
        }

        publications.withType<MavenPublication>().configureEach {
            pom {
                name.set(displayName)
                description.set(summary)
                url.set("https://github.com/kontour-labs/ui")
                licenses {
                    license {
                        name.set("The Apache License, Version 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                        if (licenceNote != null) comments.set(licenceNote)
                    }
                }
                developers {
                    developer {
                        id.set("kontour-labs")
                        name.set("Kontour Labs")
                        url.set("https://github.com/kontour-labs")
                    }
                }
                scm {
                    url.set("https://github.com/kontour-labs/ui")
                    connection.set("scm:git:https://github.com/kontour-labs/ui.git")
                    developerConnection.set("scm:git:ssh://git@github.com/kontour-labs/ui.git")
                }
            }
        }
    }
}

/**
 * The version the API reference shows, which is not always the version this
 * build would publish as.
 *
 * The documentation is deployed from `main`, and a build of `main` is a
 * snapshot, so the reference said `0.3.0-SNAPSHOT` above documentation for the
 * release people were installing. A release build, from a tag or with
 * `-Pkontour.version`, shows its own version. Anything else shows the latest
 * release tag, meaning the version a reader installs, and the snapshot only
 * before the first release is tagged. A tag push also deploys the site (see
 * `ci.yml`), so the reference says the new version as soon as it is tagged.
 *
 * Read with `git tag`, not `git describe`, because CI checks out one commit:
 * the tags are fetched as refs (`fetch-tags` on the site job), and their
 * history is not. Only plain `vX.Y.Z` tags count, so a release candidate never
 * becomes what the reference claims is current.
 */
fun Project.kontourDocsVersion(): String {
    val own = version.toString()
    // An alpha's tag publishes to npm alone: there is no such version of this library.
    if (!own.endsWith("-SNAPSHOT") && "-alpha." !in own) return own
    val latest = runCatching {
        providers.exec {
            workingDir = rootDir
            commandLine("git", "tag", "--list", "v*", "--sort=-v:refname")
            isIgnoreExitValue = true
        }.standardOutput.asText.get()
            .lineSequence()
            .map(String::trim)
            .firstOrNull { Regex("""^v\d+\.\d+\.\d+$""").matches(it) }
    }.getOrNull()
    return latest?.removePrefix("v") ?: own
}
