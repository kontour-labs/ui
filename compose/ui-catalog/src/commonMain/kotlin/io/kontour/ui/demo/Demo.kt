package io.kontour.ui.demo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.catalog.LocalCatalogEcho

/**
 * One component's page: a live example, and a control for everything about it
 * that can be changed.
 *
 * ### Why this is not `componentRegistry`
 *
 * That list is deliberately **stateless**, and has to be. `Checkbox`'s specimen
 * is `checked = false` with the change routed into an `onActivate` the contract
 * suite observes; `Slider`'s is `onValueChange = {}` outright. The contract
 * suite, the sweeps and the screenshot goldens all depend on a specimen drawing
 * the same frame every time, so making those respond would break the thing they
 * exist for.
 *
 * This is the other half: real state, written by hand, for somebody who wants
 * to press the thing. One list answers "does this component keep its contract",
 * and the other "what is this component like".
 *
 * ### What keeps it whole
 *
 * `ComponentPagesTest` reads the parity manifest, which has every public
 * component and its parameters. A component that no demo [covers] fails it, and
 * so does a parameter that no knob names and nobody has given a reason for
 * leaving out.
 *
 * @param slug The page's name in an address, the same as its page's on docs.kontour.io.
 * @param name What the page is called: the component's own name.
 * @param summary A sentence on what it is for.
 * @param covers The public components this page shows. More than one where they
 *   are one thing with two names, such as `Toolbar` and `VerticalToolbar`.
 * @param knobs The controls beside the example.
 * @param needs The knobs that change nothing until another is set, such as a
 *   ring's thickness on an example that starts as a bar. The page turns the
 *   control off and says what it needs, rather than leaving one that looks
 *   broken. `DemoRenderTest` meets the need before it tries the settings, so it
 *   still finds a control that does nothing at all.
 * @param variations The knobs worth seeing every option of at once. Each is
 *   drawn once per option under the example.
 * @param tall True for an example that needs most of a phone's screen, such as
 *   a calendar. It scrolls with its controls there, where a short one stays put
 *   above them.
 * @param code The call that draws the example, which the page writes out with
 *   whatever the knobs have changed.
 */
@Immutable
class ComponentDemo(
    val slug: String,
    val name: String,
    val summary: String,
    val covers: List<String> = listOf(name),
    val knobs: List<Knob<*>> = emptyList(),
    val needs: Map<Knob<*>, Need<*>> = emptyMap(),
    val variations: List<Knob.Choice<*>> = emptyList(),
    val tall: Boolean = false,
    val code: (DemoScope.() -> Sample)? = null,
    val content: @Composable DemoScope.() -> Unit,
)

/**
 * What a demo is handed: its knob values, and somewhere to report a press.
 *
 * [echo] is the answer to the problem `LocalCatalogEcho` solves in the
 * specimens. A `Button` has no state to watch, so `onClick = {}` looks alive
 * while doing nothing, and this project has twice found a real defect hiding
 * behind exactly that. The last action is written under the example and stays
 * there: a toast is gone in four seconds and in no picture.
 */
@Stable
class DemoScope internal constructor(
    private val knobs: Knobs,
    private val lastAction: MutableState<String?>,
) {
    /** The current setting of [knob]. */
    operator fun <T> get(knob: Knob<T>): T = knobs[knob]

    /** Records that a callback fired, for a control with nothing else to show. */
    fun echo(what: String) {
        lastAction.value = what
    }
}

/**
 * One control beside an example.
 *
 * A knob is its own key. Declare it as a file-private top-level `val` and read
 * it back with `this[variant]`: there is no string to mistype, and the compiler
 * knows the type of what comes back.
 *
 * @param label What the control is called on the page.
 * @param initial Where the example starts.
 * @param param The parameter it drives, as the component spells it. Null for a
 *   knob that changes the example rather than one parameter, such as "Icon".
 * @param default What the parameter is when nobody passes it. An argument the
 *   knob has left there is not written in the code.
 */
sealed class Knob<T>(val label: String, val initial: T, val param: String?, val default: T) {

    /** The value as Kotlin would write it. */
    abstract fun written(value: T): String

    /** Settings to try it at: every one it has, or both ends of a range. */
    abstract val settings: List<T>

    /**
     * A choice between several values, usually an enum's `entries`.
     *
     * Taking the options from `ButtonVariant.entries` rather than listing them
     * is the anti-drift device that costs nothing: an eighth variant grows the
     * demo by itself, and a removed one stops compiling here.
     */
    class Choice<T>(
        label: String,
        val options: List<T>,
        initial: T = options.first(),
        val name: (T) -> String = { it.toString() },
        param: String? = null,
        default: T = initial,
        private val write: (T) -> String = ::written,
    ) : Knob<T>(label, initial, param, default) {
        override fun written(value: T): String = write(value)
        override val settings: List<T> get() = options
    }

    /** On or off: `enabled`, `loading`, `selected`. */
    class Flag(
        label: String,
        initial: Boolean = false,
        param: String? = null,
        default: Boolean = initial,
    ) : Knob<Boolean>(label, initial, param, default) {
        override fun written(value: Boolean): String = value.toString()
        override val settings: List<Boolean> get() = listOf(true, false)
    }

    /** A whole number, on a stepper. */
    class Count(
        label: String,
        initial: Int,
        val range: IntRange,
        param: String? = null,
        default: Int = initial,
        val step: Int = 1,
    ) : Knob<Int>(label, initial, param, default) {
        override fun written(value: Int): String = value.toString()
        override val settings: List<Int> get() = listOf(range.first, range.last)
    }

    /** A length, on a slider that moves in steps of [step]. */
    class Size(
        label: String,
        initial: Dp,
        val range: ClosedRange<Dp>,
        param: String? = null,
        default: Dp = initial,
        val step: Dp = 1.dp,
    ) : Knob<Dp>(label, initial, param, default) {
        override fun written(value: Dp): String = "${tidy(value.value)}.dp"
        override val settings: List<Dp> get() = listOf(range.start, range.endInclusive)
    }

    /** Any other number, such as an angle or a share of the width. */
    class Amount(
        label: String,
        initial: Float,
        val range: ClosedFloatingPointRange<Float>,
        param: String? = null,
        default: Float = initial,
        val step: Float = 0.05f,
    ) : Knob<Float>(label, initial, param, default) {
        override fun written(value: Float): String = "${tidy(value)}f"
        override val settings: List<Float> get() = listOf(range.start, range.endInclusive)
    }

    /** Words, in a text field. Null is nothing passed, which an empty field means. */
    class Words(
        label: String,
        initial: String = "",
        param: String? = null,
        default: String = "",
    ) : Knob<String>(label, initial, param, default) {
        override fun written(value: String): String = quoted(value)
        override val settings: List<String> get() = listOf("Perth Underground", "")
    }
}

/** What a knob has to be set to for another one to change anything. */
class Need<T> internal constructor(internal val knob: Knob<T>, internal val any: List<T>) {
    internal fun isMet(knobs: Knobs, needs: Map<Knob<*>, Need<*>>): Boolean =
        knobs[knob] in any && needs[knob]?.isMet(knobs, needs) != false

    /** As the page says it: "Needs Kind: Ring", or "Needs Legend" for a switch. */
    internal val words: String = when {
        any == listOf(true) -> "Needs ${knob.label}"
        any == listOf(false) -> "Needs ${knob.label} off"
        // Told by what is left out where that is the shorter list.
        knob is Knob.Choice<T> && any.size * 2 > knob.options.size ->
            "Not with ${knob.label}: ${(knob.options - any.toSet()).joinToString(" or ") { knob.name(it) }}"
        knob is Knob.Choice<T> -> "Needs ${knob.label}: ${any.joinToString(" or ") { knob.name(it) }}"
        else -> "Needs ${knob.label}: ${any.joinToString(" or ")}"
    }
}

/** This knob changes nothing until [knob] is one of [any], for [ComponentDemo.needs]. */
internal fun <T> Knob<*>.needs(knob: Knob<T>, vararg any: T): Pair<Knob<*>, Need<*>> = this to Need(knob, any.toList())

/** What every knob is set to, right now. */
@Stable
class Knobs internal constructor(
    private val values: Map<Knob<*>, MutableState<Any?>>,
) {
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(knob: Knob<T>): T = values.getValue(knob).value as T

    internal fun set(knob: Knob<*>, value: Any?) {
        values.getValue(knob).value = value
    }

    /** True when any knob has been moved from where the example starts. */
    internal val changed: Boolean get() = values.any { (knob, state) -> state.value != knob.initial }

    internal fun reset() = values.forEach { (knob, state) -> state.value = knob.initial }

    /** The same settings with one knob held at [value], for drawing every option of it. */
    internal fun holding(knob: Knob<*>, value: Any?): Knobs = Knobs(values + (knob to mutableStateOf(value)))
}

@Composable
fun rememberKnobs(knobs: List<Knob<*>>): Knobs = remember(knobs) {
    Knobs(knobs.associateWith { mutableStateOf<Any?>(it.initial) })
}

/**
 * A demo's content with some knobs pinned, for a test that sweeps them.
 *
 * The page round it is skipped deliberately: a sweep over every setting of every knob is
 * asking whether the *component* draws in that state, and rendering the controls
 * seventy times over would make every one of those renders pass on the strength
 * of the controls alone.
 */
@Composable
internal fun DemoContentForTest(demo: ComponentDemo, overrides: Map<Knob<*>, Any?>) {
    // The echo goes where the page's goes.
    //
    // It used to land in a `mutableStateOf(null)` that nothing read, which made
    // a demo whose whole response is `echo("Saved")` look *dead* to
    // `EverythingRespondsTest`: no state the fingerprint could see, and the
    // harness's echo collector never called. Eleven of sixteen buttons on the
    // actions family reported as wired to nothing, and every one of them was
    // fine.
    val onEcho = LocalCatalogEcho.current
    val scope = remember(demo, overrides, onEcho) {
        val values = demo.knobs.associateWith { knob ->
            mutableStateOf(if (knob in overrides) overrides[knob] else knob.initial)
        }
        DemoScope(Knobs(values), EchoingState(onEcho))
    }
    demo.content(scope)
}

/**
 * A [MutableState] that reports every write onward as well as keeping it.
 *
 * `DemoScope` takes the state rather than a callback, so this is where a demo's
 * `echo` is turned back into the `LocalCatalogEcho` the gallery and the test
 * harness both listen on.
 */
private class EchoingState(private val onEcho: (String) -> Unit) : MutableState<String?> {
    private val backing = mutableStateOf<String?>(null)
    override var value: String?
        get() = backing.value
        set(new) {
            backing.value = new
            if (new != null) onEcho(new)
        }

    override fun component1(): String? = value
    override fun component2(): (String?) -> Unit = { value = it }
}
