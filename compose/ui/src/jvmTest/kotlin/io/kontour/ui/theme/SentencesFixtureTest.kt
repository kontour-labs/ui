package io.kontour.ui.theme

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `design/fixtures/sentences.json`, which the Svelte library's `sentences.test.ts`
 * reads too: an app's own words often end in a full stop, and a screen reader was
 * given two.
 */
class SentencesFixtureTest {

    @Test
    fun aSentenceThatHasEndedIsNotEndedAgain() {
        val cases = design("fixtures/sentences.json")["cases"].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 8, "only ${cases.size} cases were read")
        for (case in cases) {
            val parts = case["parts"].items<String>()
            val separator = case["separator"] as String
            assertEquals(case["said"], joinSentences(parts, separator), "$parts")
            val translated = Strings.from(StringLookup { key -> separator.takeIf { key == "sentenceSeparator" } })
            assertEquals(case["said"], translated.sentences(parts), "$parts, translated")
            if (separator == ". ") assertEquals(case["said"], Strings().sentences(parts), "$parts, in English")
        }
    }
}
