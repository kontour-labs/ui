package io.kontour.ui.foundation

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `design/fixtures/inline-markdown.json`, which the Svelte library's
 * `inline-markdown.test.ts` reads too, so a string with marks in it looks the
 * same in an app and on the site beside it.
 */
class InlineMarkdownFixtureTest {

    @Test
    fun everyCaseReadsAsWritten() {
        val cases = design("fixtures/inline-markdown.json")["cases"].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 20, "only ${cases.size} cases were read")
        for (case in cases) {
            val source = case["source"] as String
            assertEquals(case["pieces"], parseInlineMarkdown(source).map(::written), source)
        }
    }

    /** As the fixture writes a piece. */
    private fun written(span: InlineSpan): Any = when (span) {
        is InlineSpan.Plain -> span.text
        is InlineSpan.Code -> mapOf("code" to span.text)
        is InlineSpan.Bold -> mapOf("bold" to span.children.map(::written))
        is InlineSpan.Italic -> mapOf("italic" to span.children.map(::written))
        is InlineSpan.Strikethrough -> mapOf("strikethrough" to span.children.map(::written))
        is InlineSpan.Link -> mapOf("link" to span.url, "label" to span.children.map(::written))
    }
}
