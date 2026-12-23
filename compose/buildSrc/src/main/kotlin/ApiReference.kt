import groovy.json.JsonOutput
import java.io.File

/**
 * What the documentation site's parameter tables say about the Compose library:
 * every public declaration with its parameters, their defaults and the first
 * sentence of what the KDoc says of each, and where the API reference has it.
 *
 * Read out of the source by the same [KotlinSignatures] that
 * `checkApiConventions` and `checkKdocSamples` use. Two readers would be two
 * answers, and the value of a generated table is that it can't disagree with
 * the rules the conventions check enforces.
 */
object ApiReference {
    /** [sources] is each module's Kotlin, with the directory its module's reference is published under. */
    fun json(sources: List<Pair<File, String>>): String {
    val modules = sources
    val files = modules.flatMap { (root, module) ->
        root.walkTopDown().filter { it.extension == "kt" }.sortedBy { it.path }.map { it to module }.toList()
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

        fun entry(declaration: KotlinSignatures.Declaration): Map<String, Any?> {
            val docs = described[declaration].orEmpty()
            val parameters = declaration.parameters.map { it.copy(type = tidy(it.type), default = short(it.default?.let(::tidy))) }
            return mapOf(
                "name" to declaration.name,
                "owner" to if (declaration.kind == KotlinSignatures.Kind.Constructor) null else declaration.receiver ?: declaration.enclosing,
                "kind" to when {
                    declaration.kind != KotlinSignatures.Kind.Function -> "class"
                    declaration.isComposable -> "composable"
                    else -> "function"
                },
                "params" to parameters.map { mapOf("name" to it.name, "type" to it.type, "default" to it.default, "doc" to sentence(docs[it.name])) },
                "enums" to parameters.flatMap { parameter ->
                    enumValues.keys.filter { Regex("\\b" + Regex.escape(it) + "\\b").containsMatchIn(parameter.type) }
                }.distinct().sorted(),
            )
        }
        return JsonOutput.toJson(
            mapOf(
                "symbols" to bySymbol.mapValues { (_, group) -> group.sortedWith(compareBy({ it.enclosing != null }, { it.line })).map(::entry) },
                // Derived rather than read out of Dokka's own `pages.json`, so that the
                // site can be built before the reference is. `docs/checks/check-api-links.py`
                // compares the two. A name with two places is left out, not guessed at.
                "reference" to referencePaths.mapNotNull { (symbol, paths) -> paths.singleOrNull()?.let { symbol to it } }.toMap(),
                "enums" to enumValues,
            ),
        )
    }
}
