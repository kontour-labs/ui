package io.kontour.ui.overlay

import io.kontour.ui.design.design
import io.kontour.ui.design.items
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `design/fixtures/command-palette.json`, which the Svelte library's `command-matching.test.ts` reads too. */
class CommandPaletteFixtureTest {

    private val fixture = design("fixtures/command-palette.json")

    private fun cases(name: String): List<List<Any?>> =
        fixture[name].items<Any?>().map { it.items<Any?>() }.also { assertTrue(it.size > 2, "only ${it.size} $name") }

    private fun command(label: Any?, keywords: Any?) =
        Command(id = label as String, label = label, onAction = {}, keywords = keywords.items())

    /** What `CommandPalette` does with its defaults. */
    private fun List<Command>.foundFor(query: String): List<Command> =
        if (query.isBlank()) this
        else filter { commandMatches(it, query) }.sortedByDescending { commandSimilarity(it, query) }

    @Test
    fun aQueryFindsWhatItFindsInTheSvelteLibraryInTheSameOrder() {
        val lists = fixture["commands"] as Map<*, *>
        for ((list, query, wanted) in cases("finds")) {
            val commands = lists[list].items<Any?>().map { it.items<Any?>().let { (label, keywords) -> command(label, keywords) } }
            assertEquals(wanted.items<String>(), commands.foundFor(query as String).map { it.label }, "\"$query\" in $list")
        }
    }

    @Test
    fun aCommandIsAsCloseAsItIsInTheSvelteLibrary() {
        for ((label, keywords, query, wanted) in cases("closeness")) {
            val close = commandSimilarity(command(label, keywords), query as String)
            assertTrue(abs(close - (wanted as Number).toFloat()) < 0.001f, "\"$query\" is $close from \"$label\" $keywords, and not $wanted")
        }
    }
}
