package io.kontour.ui.catalog

import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.componentDemos
import io.kontour.ui.demo.demoFamilies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Every public component has a page in the showcase, and every parameter that
 * changes how one looks or behaves has a control there.
 *
 * What there is comes from the parity manifest, `design/parity/compose.json`,
 * which the build writes from the library's own source and a check keeps
 * current. So a component or a parameter added to the library fails here until
 * the showcase has it, rather than being missing until somebody looks for it.
 */
class ComponentPagesTest {

    private class Component(val name: String, val parameters: List<Parameter>)

    private class Parameter(val name: String, val type: String)

    private val entries: Map<String, Map<String, Any?>> = design("parity/compose.json")["modules"].entries()
        .filterKeys { it == "ui" || it == "ui-charts" }
        .values
        .flatMap { it.entries().entries }
        .associate { (name, entry) -> name to entry.entries() }

    private val enums = entries.filterValues { it["kind"] == "enum" }.keys

    /** The composables somebody would place, an overload counted with the function it overloads. */
    private val components: List<Component> = entries
        .filter { (name, entry) -> entry["kind"] == "composable" && name.matches(Regex("[A-Z]\\w*(#\\d+)?")) }
        .map { (name, entry) ->
            val optional = entry["params"].items<String>().mapNotNull { written ->
                Regex("(\\w+): (.+?) = .*", RegexOption.DOT_MATCHES_ALL).matchEntire(written)
                    ?.destructured?.let { (parameter, type) -> Parameter(parameter, type.removeSuffix("?")) }
            }
            Component(name.substringBefore('#'), optional)
        }

    private val pagesOf: Map<String, List<ComponentDemo>> = componentDemos.values
        .flatMap { demo -> demo.covers.map { it to demo } }
        .groupBy({ it.first }, { it.second })

    @Test
    fun everyComponentHasAPage() {
        val missing = components.map { it.name }.distinct().filter { it !in pagesOf && it !in WithoutAPage }
        if (missing.isNotEmpty()) {
            fail(
                "${missing.size} public components have no page in the showcase: ${missing.joinToString()}.\n" +
                    "Give each a `ComponentDemo` in its group's file, or name it in the `covers` of the page that shows it.",
            )
        }
    }

    @Test
    fun everyParameterHasAControl() {
        val missing = components.flatMap { component ->
            val pages = pagesOf[component.name].orEmpty()
            val controlled = pages.flatMap { page -> page.knobs.mapNotNull { it.param } }.toSet()
            component.parameters
                .filter { pages.isNotEmpty() && it.isShown() && it.name !in controlled }
                .map { "${component.name}.${it.name}" }
        }.distinct() - WithoutAControl.keys
        if (missing.isNotEmpty()) {
            fail(
                "${missing.size} parameters have no control on their component's page:\n" +
                    missing.joinToString("\n") { "  · $it" } +
                    "\nGive each a `Knob` with its name as `param`, or a reason in `WithoutAControl`.",
            )
        }
    }

    /** A reason for something that is gone, or is there after all, is a reason nobody should trust. */
    @Test
    fun noReasonIsOutOfDate() {
        val known = components.associate { it.name to it.parameters }
        val stale = WithoutAPage.keys.filter { it !in known || it in pagesOf } +
            WithoutAControl.keys.filter { written ->
                val (component, parameter) = written.split('.')
                val controlled = pagesOf[component].orEmpty().any { page -> page.knobs.any { it.param == parameter } }
                controlled || components.none { it.name == component && it.parameters.any { p -> p.name == parameter } }
            }
        assertTrue(stale.isEmpty(), "reasons for what is no longer so: ${stale.joinToString()}")
    }

    /** A knob's `param` is a parameter, not a word that nearly is one. */
    @Test
    fun everyControlNamesAParameter() {
        val parameters = entries.values
            .flatMap { (it["params"] ?: emptyList<String>()).items<String>() }
            .map { it.substringBefore(':').removePrefix("vararg ") }
            .toSet()
        val unknown = componentDemos.values.flatMap { demo ->
            demo.knobs.mapNotNull { it.param }.filter { it !in parameters }.map { "${demo.slug}: $it" }
        }
        assertTrue(unknown.isEmpty(), "knobs for parameters nothing has: ${unknown.joinToString()}")
    }

    @Test
    fun aPagesVariationsAreItsKnobs() {
        for (demo in componentDemos.values) {
            assertEquals(emptyList(), demo.variations - demo.knobs.toSet(), "${demo.slug} varies a knob it does not have")
        }
    }

    @Test
    fun theGroupsAreTheDocumentations() {
        assertEquals(
            listOf(
                "Actions", "Selection", "Text editing", "Date and time", "Display", "Charts",
                "Collections", "Overlays", "Sheets", "Navigation", "Adaptive", "Foundation",
            ),
            demoFamilies.map { it.name },
        )
    }

    /** What a reader can see change: a switch, a number, a length, one of an enum's, or words on the screen. */
    private fun Parameter.isShown(): Boolean =
        type in setOf("Boolean", "Int", "Float", "Dp") || type in enums || type == "String" && !isSpoken()

    /** Words only a screen reader says, which a picture of the component cannot show. */
    private fun Parameter.isSpoken(): Boolean =
        name.endsWith("Label") || name.endsWith("Description") || name == "paneTitle"

    private companion object {
        /** Components no page shows, and why. */
        val WithoutAPage = mapOf(
            "KontourTheme" to "it is the Theme place, and round everything here",
            "ProvideTokens" to "KontourTheme's own, for a theme inside a theme: nothing of its own to see",
            "ProvideConcentric" to "a component's own, for the corners of what is inside it",
        )

        /** Parameters with no control, and why. */
        val WithoutAControl = mapOf(
            "AlertDialog.hapticWarning" to "it is felt, not seen",
            "MenuItem.multiple" to "it changes only the role a screen reader says",
            "RelativeTimeText.announce" to "it changes only what a screen reader is told",
        )
    }
}
