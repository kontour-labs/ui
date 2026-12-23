package io.kontour.ui.components.list

import androidx.compose.ui.text.intl.Locale
import io.kontour.ui.design.design
import io.kontour.ui.design.items
import io.kontour.ui.locale.LocaleFormats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `design/fixtures/index-alphabet.json`, which the Svelte library's `index-alphabet.test.ts` reads too. */
class IndexAlphabetFixtureTest {

    private val fixture = design("fixtures/index-alphabet.json")

    private fun cases(name: String): List<List<Any?>> =
        fixture[name].items<Any?>().map { it.items<Any?>() }.also { assertTrue(it.size > 2, "only ${it.size} $name") }

    private val Any?.count get() = (this as Number).toInt()

    private val alphabets = mapOf(
        "latin" to IndexAlphabet.Latin,
        "cyrillic" to IndexAlphabet.Cyrillic,
        "greek" to IndexAlphabet.Greek,
        "hebrew" to IndexAlphabet.Hebrew,
        "arabic" to IndexAlphabet.Arabic,
        "kana" to IndexAlphabet.Kana,
        "hangul" to IndexAlphabet.Hangul,
    )

    @Test
    fun aNameFilesUnderTheLabelTheSvelteLibraryGivesIt() {
        for ((names, text, label) in cases("files")) {
            val alphabet = (names as String).split('+').map { alphabets.getValue(it) }.reduce(IndexAlphabet::plus)
            assertEquals(label, alphabet.labelFor(text as String, LocaleFormats.english()), "\"$text\" in $names")
        }
    }

    @Test
    fun aLocaleHasTheSameAlphabet() {
        for ((tag, labels) in cases("locales")) {
            assertEquals(labels, IndexAlphabet.forLocale(Locale(tag as String)).labels.joinToString(""), "$tag")
        }
    }

    @Test
    fun aShortRailShowsTheSameLabelsAndDots() {
        for ((count, fits, slots) in cases("slots")) {
            val wanted = slots.items<Any?>().map { slot -> (slot as? List<*>)?.map { it.count } ?: listOf(slot.count) }
            val shown = indexSlots(count.count, fits.count).map { slot ->
                when (slot) {
                    is IndexSlot.Label -> listOf(slot.index)
                    is IndexSlot.Dot -> listOf(slot.first, slot.last)
                }
            }
            assertEquals(wanted, shown, "$count labels in $fits places")
        }
    }

    @Test
    fun aPressOnALabelLandsOnTheSameSection() {
        for ((labels, sections, wanted) in cases("landing")) {
            val made = sections.items<String>().mapIndexed { index, label -> IndexSection(label, index) }
            assertEquals(
                wanted.items<Any?>().map { it.count },
                landingSections((labels as String).map { it.toString() }, made).toList(),
                "$labels with $sections",
            )
        }
    }
}
