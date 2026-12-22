package io.kontour.ui.theme

import io.kontour.ui.components.selection.ColourChannel
import io.kontour.ui.components.selection.ColourFormat
import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.locale.PluralCategory
import io.kontour.ui.locale.Quantity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every phrase in [Strings] says what `design/strings/ui.json` says it does.
 *
 * The words are written into the Kotlin by `docs/checks/design-tokens.py`, but a
 * phrase is a lambda, which a script cannot read. So each is called here, with
 * every kind of value it could be given, beside the one `Strings.from` builds out
 * of the design's file, and the two have to agree. The Svelte library's phrases
 * are generated from that file, so this is what holds the two libraries'
 * sentences together.
 */
class DesignStringsTest {

    private val phrases = design("strings/ui.json")["phrases"].entries().mapValues { it.value.entries() }

    /** A phrase's two forms, with its places numbered as a translation has them. */
    private class Form(val one: String, val other: String)

    @Test
    fun everyPhraseIsTheDesigns() {
        val forms = phrases.flatMap { (field, phrase) -> forms(field, phrase).entries }.associate { it.key to it.value }
        val asked = mutableSetOf<String>()
        fun form(key: String): Form {
            asked += key
            return forms[key] ?: error("Strings.from asks for `$key`, and design/ has no English for it")
        }
        val designs = Strings.from(object : StringLookup {
            // The plain words are asked for as the strings are built, and are not this test's.
            override fun text(key: String): String? = if (key in forms) form(key).other else null

            override fun plural(key: String, quantity: Quantity): String =
                form(key).let { if (quantity.category == PluralCategory.One) it.one else it.other }
        })
        val kotlins = Strings()

        // Found by the JVM's own reflection, so that one added to the class and not to the design fails.
        val fields = Strings::class.java.declaredFields.filter { Function::class.java.isAssignableFrom(it.type) }
        assertEquals(phrases.keys, fields.map { it.name }.toSet())
        for (field in fields) {
            field.isAccessible = true
            for (arguments in arguments(phrases.getValue(field.name))) {
                assertEquals(
                    call(field.get(designs), arguments),
                    call(field.get(kotlins), arguments),
                    "${field.name}(${arguments.joinToString()}), with the design's first",
                )
            }
        }
        assertTrue(asked == forms.keys, "design/ has English nothing asks for: ${forms.keys - asked}")
    }

    private fun forms(field: String, phrase: Map<String, Any?>): Map<String, Form> {
        phrase["separator"]?.let { return mapOf(phrase["key"] as String to Form(it as String, it)) }
        phrase["names"]?.let { names ->
            return names.entries().entries.associate { (entry, said) -> "${field}_$entry" to Form(said as String, said) }
        }
        val params = phrase["params"].items<String>().map { it.substringBefore(":") }
        val variants = phrase["variants"]?.items<Any?>().orEmpty().map { it.entries() }
        return mapOf(field to form(phrase, params)) + variants.associate { variant ->
            variant["key"] as String to form(variant, variant["fills"]?.items() ?: params)
        }
    }

    private fun form(form: Map<String, Any?>, params: List<String>): Form {
        fun numbered(key: String) = (form[key] as String?)?.let { template ->
            Regex("""\{(\w+)\}""").replace(template) { "%${params.indexOf(it.groupValues[1]) + 1}\$s" }
        }
        val other = numbered("other") ?: error("a phrase with no `other`: $form")
        return Form(numbered("one") ?: other, other)
    }

    /** Every combination of the values a phrase's parameters are tried with. */
    private fun arguments(phrase: Map<String, Any?>): List<List<Any>> =
        phrase["params"].items<String>().fold(listOf(emptyList())) { before, param ->
            val (name, type) = param.split(": ")
            before.flatMap { some -> samples(name, type).map { some + it } }
        }

    private fun samples(name: String, type: String): List<Any> = when (type) {
        "String" -> listOf("«$name»")
        "Quantity" -> listOf(0, 1, 2, 5, 1234).map { LocaleFormats.english().quantity(it) }
        "Boolean" -> listOf(true, false)
        "List" -> listOf(emptyList(), listOf("$name 1"), listOf("$name 1", "$name 2"))
        "ColourFormat" -> ColourFormat.entries
        "ColourChannel" -> ColourChannel.entries
        else -> error("design/ has a parameter of type `$type`, which this test has no values for")
    }

    @Suppress("UNCHECKED_CAST")
    private fun call(phrase: Any, a: List<Any>): String = when (a.size) {
        1 -> (phrase as (Any) -> String)(a[0])
        2 -> (phrase as (Any, Any) -> String)(a[0], a[1])
        3 -> (phrase as (Any, Any, Any) -> String)(a[0], a[1], a[2])
        4 -> (phrase as (Any, Any, Any, Any) -> String)(a[0], a[1], a[2], a[3])
        5 -> (phrase as (Any, Any, Any, Any, Any) -> String)(a[0], a[1], a[2], a[3], a[4])
        else -> error("a phrase of ${a.size} parameters")
    }
}
