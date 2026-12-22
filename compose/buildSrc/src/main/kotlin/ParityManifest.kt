/**
 * The Compose library's public API, written the way the parity check reads it.
 *
 * `design/parity/compose.json` is to the Svelte port what the ABI dumps are to
 * binary compatibility: a committed file that a change to the API has to change
 * with it. The dumps could not do this job, because a dump holds no parameter
 * names and no defaults, and those are most of what the two libraries have to
 * agree on. It is committed so that comparing the two sides needs neither
 * Gradle nor node: `docs/checks/check-parity.py` reads two JSON files.
 *
 * Read with [KotlinSignatures], so the manifest cannot disagree with the
 * conventions check or the parameter tables about what a component takes. What
 * that leaves out, this adds: public properties, and what each declaration is.
 */
object ParityManifest {

    /** One public declaration. Members of a type are declarations of their own. */
    private class Entry(
        val name: String,
        val kind: String,
        val folder: String,
        val parameters: List<String>? = null,
        val properties: MutableList<String> = mutableListOf(),
        val entries: List<String> = emptyList(),
    )

    /** A type and the text its members are in. */
    private class Scope(val body: IntRange?, val indent: Int, val name: String?, val public: Boolean)

    private val typeHeader = Regex(
        """^([ \t]*)((?:(?:public|internal|private|protected|abstract|open|sealed|data|value|inner|expect|actual|enum|annotation|companion|fun)\s+)*)""" +
            """(class|interface|object)\b(?:[ \t]+([A-Za-z_]\w*))?""",
        RegexOption.MULTILINE,
    )

    private val functionHeader = Regex(
        """^([ \t]*)((?:(?:public|internal|private|protected|override|suspend|inline|operator|infix|expect|actual|tailrec|abstract|open)\s+)*)""" +
            """fun\s+(?:<[^>]*>\s*)?(?:([A-Za-z_][\w.]*)(?:<[^>]*>)?\.)?([A-Za-z_]\w*)\s*\(""",
        RegexOption.MULTILINE,
    )

    private val propertyHeader = Regex(
        """^([ \t]*)((?:(?:public|internal|private|protected|override|abstract|open|const|lateinit|expect|actual|inline)\s+)*)""" +
            """va[lr]\s+(?:<[^>]*>\s*)?(?:([A-Za-z_][\w.]*)(?:<[^>]*>)?\.)?([A-Za-z_]\w*)[ \t]*(:[^\n={]*)?""",
        RegexOption.MULTILINE,
    )

    /** What follows a property's type on its line and is not its type. */
    private val accessor = Regex("""\s*(?:\bget\(\)|\bby\b).*$""")

    private val whitespace = Regex("""\s+""")

    private fun String.modifiers(): Set<String> = trim().split(whitespace).toSet()

    private fun Set<String>.isPublic(): Boolean = none { it in setOf("internal", "private", "protected") }

    private fun String.onOneLine(): String = replace(whitespace, " ").trim()

    private fun List<KotlinSignatures.Parameter>.written(): List<String> = map {
        "${it.name}: ${it.type.onOneLine()}" + (it.default?.let { default -> " = ${default.onOneLine()}" } ?: "")
    }

    /**
     * Every public declaration of the files in [modules], by module: file text
     * by path relative to that module's source root.
     */
    fun write(modules: Map<String, Map<String, String>>): String = buildString {
        appendLine("{")
        appendLine("  \"generated\": \"compose/gradlew -p compose :ui:updateParityManifest\",")
        appendLine("  \"modules\": {")
        modules.entries.forEachIndexed { index, (module, files) ->
            appendLine("    ${quoted(module)}: {")
            val entries = numbered(files.toSortedMap().flatMap { (path, text) -> entries(path, text) })
            entries.forEachIndexed { at, (name, entry) ->
                append(render(name, entry))
                appendLine(if (at == entries.lastIndex) "" else ",")
            }
            appendLine(if (index == modules.size - 1) "    }" else "    },")
        }
        appendLine("  }")
        appendLine("}")
    }

    /**
     * Overloads told apart by a number, in the order the source has them. The
     * check reads them together: which overload takes a parameter is Kotlin's
     * business, and Svelte has no overloads for a component.
     */
    private fun numbered(entries: List<Entry>): List<Pair<String, Entry>> {
        val seen = mutableMapOf<String, Int>()
        return entries.sortedBy { it.name }.map { entry ->
            val count = seen.merge(entry.name, 1, Int::plus)!!
            (if (count == 1) entry.name else "${entry.name}#$count") to entry
        }
    }

    private fun render(name: String, entry: Entry): String = buildString {
        append("      ${quoted(name)}: { \"kind\": ${quoted(entry.kind)}, \"in\": ${quoted(entry.folder)}")
        entry.parameters?.let { append(list("params", it)) }
        if (entry.properties.isNotEmpty()) append(list("properties", entry.properties))
        if (entry.entries.isNotEmpty()) append(", \"entries\": [${entry.entries.joinToString { quoted(it) }}]")
        append(" }")
    }

    /** One line to an item, so a diff of the file is a list of what changed. */
    private fun list(key: String, items: List<String>): String =
        if (items.isEmpty()) {
            ", ${quoted(key)}: []"
        } else {
            items.joinToString(",\n", ", ${quoted(key)}: [\n", "\n      ]") { "        ${quoted(it)}" }
        }

    private fun quoted(text: String): String = buildString {
        append('"')
        for (ch in text) {
            when {
                ch == '"' -> append("\\\"")
                ch == '\\' -> append("\\\\")
                ch < ' ' -> append("\\u%04x".format(ch.code))
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun entries(path: String, text: String): List<Entry> {
        val clean = KotlinSignatures.withoutComments(text)
        val folder = path.substringBeforeLast('/', "").removePrefix("io/kontour/")
        val types = typeHeader.findAll(clean).toList()

        // Everything something can be declared inside, and whether someone
        // outside can reach it. A function's body and an anonymous object are
        // scopes with nothing public in them.
        val scopes = buildList {
            types.forEach {
                val indent = it.groupValues[1].length
                add(
                    Scope(
                        body = KotlinSignatures.body(clean, it.range.last + 1, indent),
                        indent = indent,
                        // A companion has no name of its own here: `Strings.from`.
                        name = it.groupValues[4].takeIf { name -> name.isNotEmpty() && "companion" !in it.groupValues[2] },
                        public = it.groupValues[2].modifiers().isPublic(),
                    ),
                )
            }
            Regex("""\bobject\s*:""").findAll(clean).forEach {
                add(Scope(KotlinSignatures.body(clean, it.range.last + 1, 0), -1, null, false))
            }
            functionHeader.findAll(clean).forEach {
                val opening = clean.indexOf('(', it.range.last - 1)
                val after = KotlinSignatures.balanced(clean, opening) + 1
                add(Scope(KotlinSignatures.body(clean, after, it.groupValues[1].length), it.groupValues[1].length, null, false))
            }
        }

        /** The path of types [at] is inside, or null where nobody outside can see it. */
        fun enclosing(at: Int, indent: Int): String? {
            val around = scopes.filter { it.body != null && at in it.body && it.indent < indent }
            if (around.any { !it.public }) return null
            if (indent > 0 && around.isEmpty()) return null
            return around.sortedBy { it.body!!.first }.mapNotNull { it.name }.joinToString(".")
        }

        val found = mutableListOf<Entry>()
        val enums = KotlinSignatures.enums(text)

        types.forEach { match ->
            val modifiers = match.groupValues[2].modifiers()
            val name = match.groupValues[4]
            if (name.isEmpty() || "companion" in modifiers || !modifiers.isPublic()) return@forEach
            val outer = enclosing(match.range.first, match.groupValues[1].length) ?: return@forEach
            val constructor = Regex("""\s*(?:<[^>]*>\s*)?((?:@\w+\s+)*(?:(?:internal|private)\s+)?(?:constructor\s*)?)\(""")
                .matchAt(clean, match.range.last + 1)
            found += Entry(
                name = listOf(outer, name).filter { it.isNotEmpty() }.joinToString("."),
                kind = when {
                    "enum" in modifiers -> "enum"
                    match.groupValues[3] != "class" -> match.groupValues[3]
                    else -> "class"
                },
                folder = folder,
                // A constructor nobody outside can call is not part of the API,
                // and the type still is.
                parameters = constructor
                    ?.takeIf { "enum" !in modifiers && it.groupValues[1].modifiers().isPublic() }
                    ?.let {
                        val opening = it.range.last
                        KotlinSignatures.parameters(clean.substring(opening + 1, KotlinSignatures.balanced(clean, opening))).written()
                    },
                entries = if ("enum" in modifiers) enums[name].orEmpty() else emptyList(),
            )
        }

        functionHeader.findAll(clean).forEach { match ->
            val modifiers = match.groupValues[2].modifiers()
            if (!modifiers.isPublic() || "override" in modifiers || "actual" in modifiers) return@forEach
            val outer = enclosing(match.range.first, match.groupValues[1].length) ?: return@forEach
            val opening = clean.indexOf('(', match.range.last - 1)
            val annotations = clean.substring(0, match.range.first).trimEnd('\n').split("\n").asReversed()
                .takeWhile { it.trimStart().startsWith("@") }
            val composable = annotations.any { it.trimStart().startsWith("@Composable") }
            found += Entry(
                name = listOf(outer, match.groupValues[3], match.groupValues[4]).filter { it.isNotEmpty() }.joinToString("."),
                kind = if (composable) "composable" else "function",
                folder = folder,
                parameters = KotlinSignatures.parameters(
                    clean.substring(opening + 1, KotlinSignatures.balanced(clean, opening)),
                ).written(),
            )
        }

        // Properties last, each onto the type it is in. At the top of a file
        // they are values, and declarations of their own.
        val byName = found.associateBy { it.name }
        propertyHeader.findAll(clean).forEach { match ->
            val modifiers = match.groupValues[2].modifiers()
            if (!modifiers.isPublic() || "override" in modifiers || "actual" in modifiers) return@forEach
            // One inside a constructor's brackets is that constructor's parameter.
            if (insideBrackets(clean, match.range.first)) return@forEach
            val indent = match.groupValues[1].length
            val outer = enclosing(match.range.first, indent) ?: return@forEach
            // Directly in a type and not in the braces of one of its getters, or
            // of an `init`, neither of which is a scope this knows about.
            val within = scopes.filter { it.body != null && match.range.first in it.body && it.indent < indent }.maxOfOrNull { it.indent }
            if (within != null && indent != within + 4) return@forEach
            val name = listOf(match.groupValues[3], match.groupValues[4]).filter { it.isNotEmpty() }.joinToString(".")
            val written = name + match.groupValues[5].onOneLine().replace(accessor, "") + literalAfter(clean, match.range.last + 1)
            val owner = byName[outer]
            if (outer.isEmpty()) {
                found += Entry(name, "value", folder, properties = mutableListOf(written))
            } else {
                owner?.properties?.add(written)
            }
        }
        return found
    }

    /** Whether [at] is within an open `(`, counting from the start of the file. */
    private fun insideBrackets(text: String, at: Int): Boolean {
        var depth = 0
        for (i in 0 until at) {
            when (text[i]) {
                '(' -> depth++
                ')' -> depth--
            }
        }
        return depth > 0
    }

    /**
     * ` = 40f` for a property that is a plain number, word or duration, because a
     * component's own measurements are one of the things that have to match.
     * Anything longer is how it is worked out, which is each library's own affair.
     */
    private fun literalAfter(text: String, from: Int): String {
        val line = text.substring(from, text.indexOf('\n', from).let { if (it < 0) text.length else it })
        val literal = Regex("""\s*=\s*(-?[\d_.]+[fL]?(?:\.(?:dp|sp|em|milliseconds|seconds))?|"[^"]*"|true|false)\s*""")
            .matchEntire(line) ?: return ""
        return " = ${literal.groupValues[1]}"
    }
}

/**
 * The Kotlin files under each of [sources], by path.
 *
 * Out here rather than in the build script: a task's action that calls a
 * function of the script captures the script, which the configuration cache
 * refuses.
 */
fun parityTexts(sources: Map<String, org.gradle.api.file.Directory>): Map<String, Map<String, String>> =
    sources.mapValues { (_, root) ->
        root.asFileTree.matching { include("**/*.kt") }
            .associate { it.relativeTo(root.asFile).invariantSeparatorsPath to it.readText() }
    }
