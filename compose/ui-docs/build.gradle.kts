import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// The documentation site. One Wasm bundle, hash routing, a page per component —
// the prose from `content/`, the live component from
// `componentRegistry`, and a link into the Dokka reference.
//
// Web only. There is no reason to build a website for iOS, and a second target
// here would be a second thing to keep compiling for nobody's benefit.
kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    // Not a target anybody ships. It is the one that can be *rendered in a
    // test*: the shell, the index and the prose are ordinary Compose in
    // `commonMain`, and this is what lets `jvmTest` walk all 84 pages at four
    // widths without a browser.
    //
    // Its absence is why the site went out with a landing page that threw on
    // any window under 600dp. `wasmJs` alone has no test source set that runs
    // here, so there was nowhere to put a test even if someone had wanted one.
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":ui"))
            // For `componentRegistry` — the same list the contract suite runs
            // over and the renders are drawn from. A site with its own list of
            // specimens is a site that documents a library nobody shipped.
            implementation(project(":ui-catalog"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.bundles.icons)
        }

        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            // Skia, so the render sweep has a real canvas to draw into.
            //
            // No `compose.desktop.currentOs` since Compose 1.13: the desktop
            // artifacts carry Skia for every OS themselves, so the UI already
            // depended on is a real canvas to render into. currentOs also
            // brought Material, which this library never wants.
            implementation(libs.compose.ui)
            implementation(libs.compose.uiTest)
        }
    }
}

// The prose, as Kotlin.
//
// Generated at build time rather than parsed at run time, so the bundle a reader
// downloads carries structured content instead of a markdown parser and a pile
// of strings — and a malformed page fails here rather than in their browser.
val generatedDocs = layout.buildDirectory.dir("generated/docPages")

val generateDocPages = tasks.register<Exec>("generateDocPages") {
    group = "documentation"
    description = "Turns docs/content/**/*.md into DocPages.kt"

    // The pages and the scripts are shared with the Svelte library, so they are
    // above this build, whose root is `compose/`.
    val repository = rootProject.layout.projectDirectory.dir("..")
    val pages = repository.dir("docs/content")
    val script = repository.file("docs/checks/generate-doc-pages.py")
    // `doctree.py` is an input too, and it became a load-bearing one when the
    // guides took their order from `GUIDES`: reordering that tuple with only the
    // script declared leaves this task up to date, so the generated pages keep
    // the old order until somebody happens to touch a markdown file.
    val shape = repository.file("docs/checks/doctree.py")
    inputs.dir(pages).withPropertyName("pages")
    inputs.file(script).withPropertyName("script")
    inputs.file(shape).withPropertyName("doctree")
    outputs.dir(generatedDocs).withPropertyName("generated")

    workingDir = repository.asFile
    commandLine("python3", script.asFile.path, generatedDocs.get().asFile.path)
}

// The parameter tables, as Kotlin.
//
// Read out of `:ui`'s own source by the same `KotlinSignatures` that
// `checkApiConventions` and `checkKdocSamples` use — which is the whole reason
// it was moved to `buildSrc`. Two readers would be two answers, and the value
// of a generated table is precisely that it cannot disagree with the rules the
// conventions check enforces.
val generatedApi = layout.buildDirectory.dir("generated/apiTables")

val generateApiTables = tasks.register("generateApiTables") {
    group = "documentation"
    description = "Turns :ui's and :ui-charts' public declarations into ApiTables.kt"

    // Captured here rather than read inside `doLast`: reaching for another
    // project during execution is invisible to the configuration cache, which
    // is on for this build.
    //
    // Each with the directory its module's reference is published under, which
    // starts every path below: the charts are a module of their own, with a
    // reference of their own that the site mounts beside the library's.
    val sources = project(":ui").layout.projectDirectory.dir("src/commonMain/kotlin")
    val chartSources = project(":ui-charts").layout.projectDirectory.dir("src/commonMain/kotlin")
    val out = generatedApi
    inputs.dir(sources).withPropertyName("uiSources")
    inputs.dir(chartSources).withPropertyName("chartSources")
    outputs.dir(out).withPropertyName("generated")

    doLast {
        val modules = listOf(sources to "kontour-ui", chartSources to "kontour-ui-charts")
        val files = modules.flatMap { (root, module) ->
            root.asFile.walkTopDown().filter { it.extension == "kt" }.sortedBy { it.path }.map { it to module }.toList()
        }

        // Dokka's own file naming: every capital becomes a dash and a lower
        // case letter, so `ButtonGroup` is `-button-group` and `shape` stays
        // `shape`. Transcribed from a real run rather than from the docs, and
        // `docs/checks/check-api-links.py` re-checks it against one.
        fun dokkaSlug(name: String): String =
            name.map { if (it.isUpperCase()) "-" + it.lowercaseChar() else it.toString() }.joinToString("")

        val declarations = mutableListOf<KotlinSignatures.Declaration>()
        val enumValues = sortedMapOf<String, List<String>>()

        // Where Dokka puts each symbol, so the site can link *at* it rather
        // than at the reference's front door — see `apiReferencePaths` below.
        //
        // A *set* per name, because a simple name is not unique across packages
        // and picking one arbitrarily would send a reader to the wrong page
        // while looking exactly like a working link. There is one such name
        // today — `shape`, an extension of `GroupPosition` in one package
        // and of `GroupPosition` in another — and it is dropped rather than
        // guessed at. Ambiguity falls back to the reference's index, which has
        // a search box.
        val referencePaths = sortedMapOf<String, MutableSet<String>>()

        // The KDoc for each declaration, keyed the way the declaration is.
        // Sliced out of the original text at the line the commentless parse
        // reported — see `KotlinSignatures.parameterDocs`.
        val described = mutableMapOf<KotlinSignatures.Declaration, Map<String, String>>()

        for ((file, module) in files) {
            val text = file.readText()
            val declared = KotlinSignatures.declarations(text)
            declarations += declared
            enumValues += KotlinSignatures.enums(text)
            for (declaration in declared) {
                val docs = KotlinSignatures.parameterDocs(text, declaration.line)
                if (docs.isNotEmpty()) described[declaration] = docs
            }

            val pkg = KotlinSignatures.packageName(text) ?: continue
            // A function is a file; a type is a directory with an index in it.
            // Types are written second so that a name which is both keeps the
            // class page, which is the one carrying the members.
            fun claim(name: String, path: String) {
                referencePaths.getOrPut(name) { sortedSetOf() } += path
            }

            for (declaration in declared) {
                // Indentation is the test, and neither "no receiver" nor "no
                // enclosing type" can replace it. An `override fun onPreScroll`
                // inside an `object : NestedScrollConnection { }` has neither,
                // and produced four `components.datetime/on-pre-scroll.html`
                // the reference has never had a page for — 24 of 381 entries
                // were that shape, each a 404 waiting for something to link it.
                //
                // A receiver is fine: `fun Modifier.marquee` is a top-level
                // declaration and the reference publishes it as one. Excluding
                // it cost three component pages their link — `marquee`,
                // `fadingEdges` and `ReorderableItem` — which is what
                // `check-api-links.py` reported the first time it ran.
                // Functions only. `declarations` reports a class's primary
                // constructor too, so a `data class NavItem(…)` claimed the
                // *function* path as well as the type path its own loop below
                // adds, read as two candidates, and was dropped as ambiguous —
                // taking `Toast`, `WindowSizeClass` and `DateTimeFormats` with
                // it. Four component pages, silently back on the index.
                if (declaration.isPublic &&
                    declaration.indent == 0 &&
                    declaration.kind == KotlinSignatures.Kind.Function
                ) {
                    claim(declaration.name, "$module/$pkg/${dokkaSlug(declaration.name)}.html")
                }
            }
            for (type in KotlinSignatures.types(text)) {
                if (type.isPublic && type.isTopLevel) {
                    claim(type.name, "$module/$pkg/${dokkaSlug(type.name)}/index.html")
                }
            }
            // Builder-scope members get one too, keyed `MenuScope.item`,
            // because half of what a builder page documents is members rather
            // than the component itself.
            //
            // **Scopes only**, and that restriction was measured rather than
            // chosen. Derived for every enclosing type, 26 of the paths named
            // pages the reference does not publish: a companion's `of`, an
            // interface property like `SheetDetent.fraction`, an override such
            // as `PullToRefreshState.onPreScroll` — all folded into their
            // parent's page — and nested types like `IndicatorSizing.Edge`,
            // which get a directory rather than a file. A `…Scope` member is a
            // plain function on a plain interface, which is the one shape that
            // reliably gets a page of its own, and it is the shape the tables
            // are full of. `check-api-links.py` reported all 26.
            val scopes = KotlinSignatures.types(text)
                .filter { it.isPublic && it.isTopLevel && it.name.endsWith("Scope") }
                .map { it.name }
                .toSet()
            for (declaration in declared) {
                val owner = declaration.enclosing ?: continue
                if (declaration.isPublic && owner in scopes) {
                    claim(
                        "$owner.${declaration.name}",
                        "$module/$pkg/${dokkaSlug(owner)}/${dokkaSlug(declaration.name)}.html",
                    )
                }
            }
        }

        val public = declarations.filter { it.isPublic }

        // A page's title says `ListItem`; what a caller writes is `ListItem { }`
        // with four `ListItemScope` methods inside it. So a symbol claims its
        // own declaration *and* the members of the scope named after it.
        val bySymbol = sortedMapOf<String, MutableList<KotlinSignatures.Declaration>>()
        for (declaration in public) {
            // A secondary constructor is another way to write its class, and
            // goes in its class's table: `CalendarEvent(…, startDate = …)` is
            // `CalendarEvent`, not `CalendarEvent.CalendarEvent`.
            val owner = if (declaration.kind == KotlinSignatures.Kind.Constructor) null else declaration.receiver ?: declaration.enclosing
            val symbol = when {
                owner == null -> declaration.name
                owner.endsWith("Scope") -> owner.removeSuffix("Scope")
                // `fun Modifier.marquee(…)` is named `Modifier.marquee` on its
                // page, and that is also how it is called.
                else -> declaration.qualified
            }
            bySymbol.getOrPut(symbol) { mutableListOf() } += declaration
        }

        fun literal(text: String?): String = when (text) {
            null -> "null"
            else -> "\"" + text
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("$", "\\$")
                .replace("\n", " ") + "\""
        }

        fun tidy(text: String): String = text.replace(Regex("\\s+"), " ").trim()

        // A default's job on the page is to answer "what happens if I leave it
        // out". `MultiSelect.summary` defaults to a 250-character lambda with a
        // `when` in it, and pasting that into a table answers the question with
        // noise. Long ones are cut, and the reference has the whole of it.
        fun short(text: String?): String? = when {
            text == null || text.length <= 72 -> text
            else -> text.take(71).trimEnd() + "…"
        }

        // A row of a parameter table wants one line, and a KDoc `@param` is not
        // written to that brief: the median is 136 characters, the longest 1,707
        // with a `###` heading inside it. The *first sentence* is written to it
        // almost exactly — median 43, and 95% of them fit in 140 — because that
        // is the sentence that says what the parameter is before the KDoc goes
        // on to say why. The rest is a link away, now that the link works.
        fun sentence(text: String?): String? {
            if (text == null) return null
            val end = Regex("""(?<=[.!?])\s+(?=[A-Z*`\[#])""").find(text)
            val first = (end?.let { text.take(it.range.first) } ?: text).trim()

            // KDoc is markup and this cell is not. `[loading]` rendered as
            // literal brackets in the first version of this — a symbol
            // reference is a link everywhere it is read except here, and square
            // brackets around a word read as a mistake rather than as a
            // reference. Links first, so `[label](url)` loses the target rather
            // than becoming `label (url)`.
            val plain = first
                .replace(Regex("""\[([^\]]+)\]\([^)]*\)"""), "$1")
                .replace(Regex("""\[([^\]]+)\]"""), "$1")
                .replace(Regex("""\*\*([^*]+)\*\*"""), "$1")
                .replace(Regex("""(?<!\w)\*([^*]+)\*(?!\w)"""), "$1")
                .replace("`", "")
                .replace(Regex("""\s+"""), " ")
                .trim()

            return when {
                plain.isEmpty() -> null
                plain.length <= 160 -> plain
                else -> plain.take(159).trimEnd().trimEnd(',', ';', '—', '-') + "…"
            }
        }

        val body = StringBuilder()
        body.append("package io.kontour.ui.docs\n\n")
        body.append("// Generated by :ui-docs:generateApiTables. Do not edit.\n\n")
        body.append("internal val apiBySymbol: Map<String, () -> List<ApiEntry>> = mapOf(\n")
        for ((symbol, group) in bySymbol) {
            body.append("    ").append(literal(symbol)).append(" to {\n        listOf(\n")
            for (declaration in group.sortedWith(compareBy({ it.enclosing != null }, { it.line }))) {
                val docs = described[declaration].orEmpty()
                val parameters = declaration.parameters.map {
                    it.copy(type = tidy(it.type), default = short(it.default?.let(::tidy)))
                }
                val named = parameters.flatMap { parameter ->
                    enumValues.keys.filter { Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(parameter.type) }
                }.distinct().sorted()
                body.append("            ApiEntry(\n")
                body.append("                name = ").append(literal(declaration.name)).append(",\n")
                body.append("                owner = ").append(literal(if (declaration.kind == KotlinSignatures.Kind.Constructor) null else declaration.receiver ?: declaration.enclosing)).append(",\n")
                body.append("                isComposable = ").append(declaration.isComposable).append(",\n")
                body.append("                isClass = ").append(declaration.kind != KotlinSignatures.Kind.Function).append(",\n")
                if (parameters.isEmpty()) {
                    body.append("                parameters = emptyList(),\n")
                } else {
                    body.append("                parameters = listOf(\n")
                    for (parameter in parameters) {
                        body.append("                    ApiParameter(")
                            .append(literal(parameter.name)).append(", ")
                            .append(literal(parameter.type)).append(", ")
                            .append(literal(parameter.default)).append(", ")
                            .append(literal(sentence(docs[parameter.name]))).append("),\n")
                    }
                    body.append("                ),\n")
                }
                body.append("                enums = ")
                    .append(if (named.isEmpty()) "emptyList()" else named.joinToString(", ", "listOf(", ")") { literal(it) })
                    .append(",\n")
                body.append("            ),\n")
            }
            body.append("        )\n    },\n")
        }
        body.append(")\n\n")

        body.append("/**\n")
        body.append(" * Where the API reference puts each symbol, relative to `api/`: under\n")
        body.append(" * `kontour-ui/` for the library and `kontour-ui-charts/` for the charts.\n")
        body.append(" *\n")
        body.append(" * Derived rather than read out of Dokka's own `pages.json`, and the reason\n")
        body.append(" * is build order: CI builds this site *before* it builds the reference, so a\n")
        body.append(" * dependency on that file would reverse the two. The slug rule was checked\n")
        body.append(" * against a real Dokka run over all 1,546 published pages — every one of the\n")
        body.append(" * 103 symbols a page links to resolves exactly, and none resolves wrongly.\n")
        body.append(" * `docs/checks/check-api-links.py` is what keeps that true.\n")
        body.append(" */\n")
        body.append("internal val apiReferencePaths: Map<String, String> = mapOf(\n")
        for ((symbol, candidates) in referencePaths) {
            val path = candidates.singleOrNull() ?: continue
            body.append("    ").append(literal(symbol)).append(" to ").append(literal(path)).append(",\n")
        }
        body.append(")\n\n")

        body.append("internal val apiEnums: Map<String, ApiEnum> = mapOf(\n")
        for ((name, values) in enumValues) {
            body.append("    ").append(literal(name)).append(" to ApiEnum(")
                .append(literal(name)).append(", listOf(")
                .append(values.joinToString(", ") { literal(it) })
                .append(")),\n")
        }
        body.append(")\n")

        val directory = out.get().asFile
        directory.mkdirs()
        directory.resolve("ApiTables.kt").writeText(body.toString())
        logger.lifecycle("generateApiTables: ${bySymbol.size} symbols, ${public.size} public declarations, ${enumValues.size} enums")
    }
}

kotlin.sourceSets.named("commonMain") {
    kotlin.srcDir(generatedDocs)
    kotlin.srcDir(generatedApi)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
    dependsOn(generateDocPages, generateApiTables)
}

// Binaryen 133 rather than the Kotlin plugin's 125. 125 segfaults (exit 139)
// optimising this site's code as of 0.4.4: in `merge-similar-functions`, the
// one pass `-Oz` runs that `-Os` does not, every time here, and earlier and
// elsewhere on CI's runners. 133 runs the plugin's whole pipeline on the same
// input, that pass included, and the app's Wasm measures 3,654,576 bytes
// gzipped, inside its ceiling in `docs/checks/check-bundle-size.py`. Take this out
// when the plugin's own Binaryen is 133 or newer.
// Experimental since Kotlin 2.4.20, which asks for the opt-in.
@OptIn(ExperimentalWasmDsl::class)
plugins.withType<org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenEnvSpec>().version.set("133")
}

// `wasmJsBrowserDistribution` writes to `build/dist/wasmJs/productionExecutable`,
// which is what the `site` job in `.github/workflows/ci.yml` copies. That path
// is a convention of the Kotlin plugin rather than a promise, so the workflow
// asserts the files it expects are there rather than trusting the copy.

// ---------------------------------------------------------------------------
// One region for the tests
// ---------------------------------------------------------------------------
//
// `LocaleFormats` resolves from the platform's locale now — that is the whole
// of the "dates are backwards in the US" fix — which makes every calendar and
// every clock in the suite a function of the machine it runs on. A golden
// recorded in one region is not a golden, and an assertion about "9 Jun" is a
// different assertion in Chicago.
//
// So the tests get a region of their own: the one the screenshots were recorded
// in, stated here rather than inherited. Nothing else pins it, and the library
// itself goes on following whatever the user's device says.
tasks.withType<Test>().configureEach {
    systemProperty("user.language", "en")
    systemProperty("user.country", "AU")
    // Raised here and not at the call sites, because `runComposeUiTest`'s own
    // `testTimeout` parameter cannot raise it: the v2 runner wraps every test
    // in a `runTest` whose timeout argument it leaves at the sixty-second
    // default, so that argument can only ever lower the cap. `:ui-catalog`'s
    // copy of this line carries the full account and the bytecode that shows
    // it; this module gets the same number so a slow machine fails the same
    // way in all three.
    systemProperty("kotlinx.coroutines.test.default_timeout", "5m")
}

/**
 * Spread test classes across the machine's cores.
 *
 * Gradle runs every test in one forked JVM unless told otherwise, which for a
 * suite whose cost is rasterisation means one core busy and the rest idle. On a
 * standard GitHub runner that is four cores doing the work of one, and the bill
 * is wall-clock minutes.
 *
 * Capped at four rather than left at `availableProcessors`: each fork holds its
 * own Skia and renders full-window images, so the ceiling is memory rather than
 * CPU, and a bigger machine would start swapping before it started helping.
 * `maxHeapSize` is stated for the same reason — the default is small enough that
 * a fork rendering 1440x1400 can spend its time collecting garbage.
 *
 * Note this distributes **classes**. A single test class is a single fork
 * however long it runs, which is why `SiteRenderTest` is four classes.
 */
tasks.withType<Test>().configureEach {
    maxParallelForks = minOf(4, Runtime.getRuntime().availableProcessors())
    maxHeapSize = "1g"
}

/**
 * The site render sweep, on request.
 *
 * It renders 122 routes at four widths and writes 84 MB of PNGs, and what it
 * produces is a contact sheet per width for a person to scroll through. That is
 * a thing somebody asks for when they want it rather than something every pull
 * request needs to pay for, so the *writing* is what this task turns on:
 *
 *     ./gradlew :ui-docs:siteRenders
 *
 * **`jvmTest` runs the same sweep.** It has no filter, so all four
 * `SiteRenderTest` classes run on every change; the only thing this task changes
 * is `kontour.contactSheets`, and therefore whether the pictures are kept. The
 * KDoc here used to say `jvmTest` excluded the sweep, which was never true of
 * any version of this file — `SiteRenderTest`'s own KDoc says so correctly, and
 * `writing` in that class is the whole of the difference.
 *
 * **It is not expensive**, which is why nothing needs excluding. Measured cold
 * with `--no-daemon`: 1m 40s in one fork, 1m 20s sharded across four. The
 * extraction was argued for on the strength of a figure that turned out to be
 * wrong — 23 minutes, read off Gradle's `> Task` header timestamps, which are
 * when output was flushed rather than when a task ran.
 *
 * Both halves of the gate — every page renders without throwing, every page drew
 * something — have caught shipped defects, a landing page that threw below 600dp
 * and half the site rendering empty. They still run on every change.
 */
val siteRenders by tasks.registering(Test::class) {
    group = "verification"
    description = "Writes every page at every width into build/site-shots. jvmTest runs the same sweep without keeping the pictures."

    val jvmTest = tasks.named<Test>("jvmTest").get()
    testClassesDirs = jvmTest.testClassesDirs
    classpath = jvmTest.classpath

    filter { includeTestsMatching("*SiteRenderTest") }
    // The only difference between this task and what `jvmTest` already does:
    // whether the pictures are kept.
    systemProperty("kontour.contactSheets", "true")
    // Nothing about a contact sheet is worth caching: the point is a fresh
    // picture of the site as it is right now.
    outputs.upToDateWhen { false }
}


