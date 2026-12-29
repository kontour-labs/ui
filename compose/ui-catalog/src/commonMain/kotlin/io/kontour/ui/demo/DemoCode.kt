package io.kontour.ui.demo

import kotlin.math.roundToInt

/**
 * The Kotlin that draws an example, before its knobs have had their say.
 *
 * @param call The function: `Button`.
 * @param given The arguments that are always there, written out: `onClick = { planTrip() }`.
 * @param body What goes in the braces, or null for a call that has none.
 * @param before Lines above the call, such as the state it reads.
 * @param without Parameters whose knobs this call does not take, on a page that
 *   shows more than one component.
 */
class Sample(
    val call: String,
    vararg val given: String,
    val body: String? = null,
    val before: String? = null,
    val without: Set<String> = emptySet(),
)

/**
 * [demo]'s code as its knobs are set.
 *
 * Only what has been changed is written, because that is what somebody would
 * write: a page that spelled out every default would teach a reader to pass
 * nine arguments to a `Button`.
 */
internal fun DemoScope.writeCode(demo: ComponentDemo): String? {
    val sample = demo.code?.invoke(this) ?: return null
    val arguments = sample.given.toList() + demo.knobs.mapNotNull { knob -> argument(knob, sample.without) }
    val brace = if (sample.body == null) "" else " {"
    val oneLine = when {
        arguments.isEmpty() && sample.body != null -> "${sample.call}$brace"
        else -> "${sample.call}(${arguments.joinToString()})$brace"
    }
    return buildString {
        sample.before?.let { append(it.trimIndent()).append("\n\n") }
        if (oneLine.length <= LineWidth && arguments.none { '\n' in it }) {
            append(oneLine)
        } else {
            append(sample.call).append("(\n")
            arguments.forEach { append(it.trimIndent().prependIndent(Indent)).append(",\n") }
            append(")").append(brace)
        }
        sample.body?.let { append("\n").append(it.trimIndent().prependIndent(Indent)).append("\n}") }
    }
}

private fun <T> DemoScope.argument(knob: Knob<T>, without: Set<String>): String? {
    val param = knob.param ?: return null
    val value = this[knob]
    return if (param in without || value == knob.default) null else "$param = ${knob.written(value)}"
}

/** An enum's entry with its class, a string in quotes, and anything else as it prints. */
internal fun written(value: Any?): String = when (value) {
    is Enum<*> -> "${value::class.simpleName}.${value.name}"
    is String -> quoted(value)
    is Float -> "${tidy(value)}f"
    else -> value.toString()
}

internal fun quoted(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

/** Two decimals at most, and none that say nothing: a slider's 0.35000002 is 0.35. */
internal fun tidy(value: Float): String {
    val hundredths = (value * 100).roundToInt()
    return if (hundredths % 100 == 0) "${hundredths / 100}" else "${hundredths / 100f}"
}

private const val LineWidth = 60
private const val Indent = "    "
