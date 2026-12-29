package io.kontour.ui.components.text

import io.kontour.ui.interaction.keepsRowStill
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error as semanticsError
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.input.Cursor
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.motion.animateDpAsState
import io.kontour.ui.platform.browserInputInStep
import io.kontour.ui.platform.opensKeyboard
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.animateComponentColour
import io.kontour.ui.theme.clipProxy
import io.kontour.ui.theme.mono
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * A one-time code, with a box for each character: the six digits in a text
 * message, or a PIN.
 *
 * ```kotlin
 * val code = rememberTextFieldState()
 *
 * CodeInput(
 *     state = code,
 *     label = "Code from your messages",
 *     onComplete = { verify(it) },
 * )
 * ```
 *
 * For a code whose length is known and short. For one with no set length use a
 * [TextField], for a password a [PasswordField], and for a key or a recovery
 * code, which are usually pasted, a [SecretField].
 *
 * **It is one text field, and the boxes are only drawn.** A field for each
 * character is six unnamed edit boxes to a screen reader, and a paste, a
 * backspace and the code a phone offers from a message all have to be passed
 * from one to the next by hand. Here they are what they are in any field: a
 * paste drops the spaces and dashes a code is written with, and is cut to
 * [length], and a whole code takes the place of whatever is there. A press on
 * any box goes to the next one to fill.
 *
 * Digits of any script are held as `0` to `9`, so an Arabic keyboard types the
 * code that was sent. The boxes run from the left in every language, as a code
 * is read.
 *
 * @param state The code. Text given to it from outside is held to the same
 *   rules: what doesn't fit is taken out of the state as soon as it is seen.
 * @param length How many characters the code has, and so how many boxes there
 *   are. They are as wide as they are tall until there is no room for that many,
 *   and then narrower.
 * @param supporting Guidance shown below the boxes. Replaced by [errorMessage].
 * @param errorMessage What is wrong with the code, in place of [supporting].
 * @param masked Hides the characters, as a [SecretField] does, for a PIN that
 *   someone could look over a shoulder at.
 * @param allowLetters Takes the letters A to Z too, in either case and as they
 *   are typed, with the keyboard that has them. Without it a code is digits.
 * @param onComplete Called with the code each time the last box is filled,
 *   however it was: typed, pasted, filled in, or set in [state]. Not for a code
 *   the field starts with.
 * @param variant Whether the boxes are drawn as an outline, a fill or neither.
 * @param shape The corners of each box.
 * @param colours The boxes' and the text's colours.
 * @param metrics The boxes' measurements. A box is as tall as its `minHeight`, or as
 *   the character and its `verticalPadding` where that is more.
 */
@Composable
fun CodeInput(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    length: Int = CodeInputDefaults.Length,
    label: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    masked: Boolean = false,
    allowLetters: Boolean = false,
    onComplete: ((String) -> Unit)? = null,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    interactionSource: MutableInteractionSource? = null,
) {
    require(length > 0) { "A CodeInput needs at least one box, not $length" }
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()

    val completed by rememberUpdatedState(onComplete)
    LaunchedEffect(state, length, allowLetters) {
        // Starts again with the rules, so that a code they leave full is not one
        // that somebody filled in.
        var last: String? = null
        snapshotFlow { state.text.toString() }.collect { text ->
            val code = codeCharacters(text, allowLetters).take(length)
            if (code != text) state.edit { replace(0, this.length, code) }
            val before = last
            last = code
            if (before != null && code != before && code.length == length) completed?.invoke(code)
        }
    }

    FieldScaffold(
        modifier = modifier,
        enabled = enabled,
        focused = focused,
        colours = colours,
        metrics = metrics,
        shape = shape,
        label = label,
        supporting = supporting,
        errorMessage = errorMessage,
        bare = true,
    ) {
        // A code is read from the left in every language. Inside the scaffold, so
        // that the boxes still start where the label does.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val style = Theme.typography.titleLarge.mono()
                .merge(color = if (enabled) colours.content else colours.contentDisabled)
            val measurer = rememberTextMeasurer()
            val letter = remember(measurer, style) { measurer.measure("0", style).size }
            val caret = rememberCaretBlink(state, focused && enabled)
            CodeRow(
                length = length,
                lineHeight = letter.height,
                metrics = metrics,
                box = { index ->
                    CodeBox(
                        index = index,
                        length = length,
                        state = state,
                        enabled = enabled,
                        focused = focused,
                        isError = errorMessage != null,
                        masked = masked,
                        shape = shape,
                        colours = colours,
                        style = style,
                        measurer = measurer,
                        caretShown = { caret.value },
                    )
                },
                input = { spacing ->
                    HiddenInput(
                        state = state,
                        length = length,
                        enabled = enabled,
                        label = label,
                        errorMessage = errorMessage,
                        masked = masked,
                        allowLetters = allowLetters,
                        style = style,
                        letterWidth = letter.width,
                        spacing = spacing,
                        interactions = interactions,
                    )
                },
            )
        }
    }
}

/** What a [CodeInput] takes by default. */
object CodeInputDefaults {
    /** Six characters, as most codes in a text message have. */
    const val Length: Int = 6
}

/** How wide a box is, and how far it is from the start of one to the start of the next, in pixels. */
private data class BoxSpacing(val box: Float, val pitch: Float)

/**
 * The boxes in a row, with the input over all of them.
 *
 * A layout of its own rather than a `BoxWithConstraints`, which can't be asked
 * how wide it would like to be, as a dialog that fits its content asks.
 */
@Composable
private fun CodeRow(
    length: Int,
    lineHeight: Int,
    metrics: TextFieldMetrics,
    box: @Composable (index: Int) -> Unit,
    input: @Composable (spacing: BoxSpacing) -> Unit,
) {
    // Known once the row is measured, and only the hidden text is set by it.
    var spacing by remember { mutableStateOf(BoxSpacing(0f, 0f)) }
    val gap = Theme.spacing.xs
    Layout(content = {
        repeat(length) { box(it) }
        input(spacing)
    }) { measurables, constraints ->
        // A square, until there is no room for that many.
        val most = maxOf(metrics.minHeight.toPx(), lineHeight + 2 * metrics.verticalPadding.toPx())
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else Float.POSITIVE_INFINITY
        val between = minOf(gap.toPx(), room * NarrowestGaps / length)
        val width = minOf(most, (room + between) / length - between).coerceAtLeast(0f)
        val pitch = width + between
        val height = most.roundToInt()
        val boxes = List(length) { index ->
            // Rounded at each edge, so that the boxes end where the row does.
            val start = (index * pitch).roundToInt()
            val end = (index * pitch + width).roundToInt()
            start to measurables[index].measure(Constraints.fixed(end - start, height))
        }
        val total = (length * pitch - between).roundToInt()
        val field = measurables[length].measure(Constraints.fixed(total, height))
        layout(total, height) {
            spacing = BoxSpacing(width, pitch)
            for ((start, it) in boxes) it.placeRelative(start, 0)
            field.placeRelative(0, 0)
        }
    }
}

/** One box: its ground and edge, the character in it, and the caret while it is the next to fill. */
@Composable
private fun CodeBox(
    index: Int,
    length: Int,
    state: TextFieldState,
    enabled: Boolean,
    focused: Boolean,
    isError: Boolean,
    masked: Boolean,
    shape: Shape,
    colours: TextFieldColours,
    style: TextStyle,
    measurer: TextMeasurer,
    /** Read as the box is drawn, so that a blink composes nothing. */
    caretShown: () -> Boolean,
) {
    val motion = Theme.motion
    // Derived, so that a character typed composes the two boxes it changes and no others.
    val selected by remember(state, index) {
        derivedStateOf { !state.selection.collapsed && index in state.selection.min until state.selection.max }
    }
    val next by remember(state, index, length) {
        // Past a full code there is no box, and the last one says where the focus is.
        derivedStateOf { state.selection.collapsed && index == minOf(state.selection.start, length - 1) }
    }
    val lit = focused && (selected || next)

    val border by animateComponentColour(
        target = colours.border(enabled, lit, isError),
        spec = motion.tweenFast(),
        label = "codeBoxBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (lit || isError) Theme.sizing.borderWidthStrong else Theme.sizing.borderWidth,
        animationSpec = motion.tweenFast(),
        label = "codeBoxBorderWidth",
    )
    val container by animateComponentColour(
        target = if (lit && selected) colours.selectionBackground else colours.container(enabled, lit),
        spec = motion.tweenFast(),
        label = "codeBoxContainer",
    )
    Box(
        Modifier
            .clip(shape.clipProxy())
            .background(container, shape)
            .border(borderWidth, border, shape)
            .drawBehind {
                // Smaller only where a long code leaves less room than a letter takes.
                val fitted = style.copy(fontSize = minOf(style.fontSize.toPx(), size.width * LargestLetter).toSp())
                val character = state.text.getOrNull(index)
                val text = measurer.measure(if (masked) Bullet else (character ?: '0').toString(), fitted)
                val at = Offset((size.width - text.size.width) / 2, (size.height - text.size.height) / 2)
                if (character != null) drawText(text, topLeft = at)
                // At the start of the letter that goes here, as in any text.
                if (next && state.selection.start == index && caretShown()) {
                    drawRect(colours.cursor, at, Size(CaretWidth.toPx(), text.size.height.toFloat()))
                }
            },
    )
}

/**
 * What is typed in: the whole of the field, over the boxes, with nothing of its
 * own to see.
 *
 * Its letters are spaced so that each lies about where its box is. Nobody sees
 * them, but a mouse dragged over the boxes selects by them, and the platform
 * puts its menu beside them. They are not what is drawn, because where a letter
 * goes within its spacing is each platform's own affair.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HiddenInput(
    state: TextFieldState,
    length: Int,
    enabled: Boolean,
    label: String?,
    errorMessage: String?,
    masked: Boolean,
    allowLetters: Boolean,
    style: TextStyle,
    letterWidth: Int,
    spacing: BoxSpacing,
    interactions: MutableInteractionSource,
) {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val filter = remember(length, allowLetters) { CodeFilter(length, allowLetters) }
    val mask = remember { PasswordMask() }
    val density = LocalDensity.current
    val spread = with(density) { (spacing.pitch - letterWidth).coerceAtLeast(0f).toSp() }
    val before = with(density) { ((spacing.box - letterWidth) / 2).coerceAtLeast(0f).toDp() }

    CompositionLocalProvider(LocalTextSelectionColors provides Unseen) {
        BasicTextField(
            state = state,
            modifier = Modifier
                .pointerCursor(Cursor.Text, enabled = enabled)
                .opensKeyboard(enabled = enabled, standIn = true)
                .textContextMenu(state, editable = enabled, enabled = enabled, filter = filter, copyable = !masked)
                .then(if (enabled) Modifier.pressGoesToTheEnd(state, requester, keyboard) else Modifier)
                .fillMaxSize()
                .browserInputInStep(state)
                .keepsRowStill()
                .focusRequester(requester)
                .semantics {
                    if (label != null) contentDescription = label
                    if (errorMessage != null) semanticsError(errorMessage)
                    if (!enabled) disabled()
                    contentType = ContentType.SmsOtpCode
                },
            enabled = enabled,
            textStyle = style.merge(color = Color.Transparent, letterSpacing = spread),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowLetters) KeyboardType.Ascii else KeyboardType.Number,
                imeAction = ImeAction.Done,
                hintLocales = LocaleList(Theme.locale),
                autoCorrectEnabled = false,
                capitalization = KeyboardCapitalization.None,
            ),
            lineLimits = TextFieldLineLimits.SingleLine,
            inputTransformation = filter,
            outputTransformation = if (masked) mask else null,
            cursorBrush = SolidColor(Color.Transparent),
            interactionSource = interactions,
            decorator = { text ->
                Box(Modifier.padding(start = before), contentAlignment = Alignment.CenterStart) { text() }
            },
        )
    }
}

/**
 * A tap or a click puts the caret after the last character, whichever box it was
 * on: the next character typed goes in the next box, and a backspace takes the
 * last. A press that is held, or a mouse dragged across, selects as in any field.
 */
private fun Modifier.pressGoesToTheEnd(
    state: TextFieldState,
    requester: FocusRequester,
    keyboard: SoftwareKeyboardController?,
): Modifier = pointerInput(state, requester, keyboard) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // A secondary press, which has opened the menu.
        if (down.isConsumed) return@awaitEachGesture
        val touch = down.type == PointerType.Touch
        // A finger's lift is taken before the input has it, which would put its caret handle there.
        // A mouse's comes after the input is done with it.
        val pass = if (touch) PointerEventPass.Initial else PointerEventPass.Final
        while (true) {
            val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (touch) {
                val held = change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis
                val moved = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                if (change.isConsumed || held || moved) return@awaitEachGesture
            }
            if (change.pressed) continue
            if (touch) change.consume()
            if (touch || state.selection.collapsed) {
                state.edit { selection = TextRange(this.length) }
                requester.requestFocus()
                // It may be focused already, with the keyboard put away.
                keyboard?.show()
            }
            return@awaitEachGesture
        }
    }
}

/** Whether the caret is showing: half a second on and half off, and on again from each character typed. */
@Composable
private fun rememberCaretBlink(state: TextFieldState, focused: Boolean): State<Boolean> {
    val shown = remember { mutableStateOf(false) }
    LaunchedEffect(state, focused) {
        shown.value = false
        if (!focused) return@LaunchedEffect
        snapshotFlow { state.text.toString() to state.selection }.collectLatest {
            shown.value = true
            while (true) {
                delay(CaretBlink)
                shown.value = !shown.value
            }
        }
    }
    return shown
}

/** What typing and pasting do to a code: see [codeAfter]. */
private class CodeFilter(
    /** Not `length`, which in a buffer is the buffer's own. */
    private val boxes: Int,
    private val allowLetters: Boolean,
) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val after = asCharSequence().toString()
        val inserted = buildString {
            for (change in 0 until changes.changeCount) {
                val now = changes.getRange(change)
                val was = changes.getOriginalRange(change)
                append(changedPart(originalText.substring(was.min, was.max), after.substring(now.min, now.max)))
            }
        }
        val kept = codeAfter(after, inserted, boxes, allowLetters)
        if (kept == null) {
            revertAllChanges()
            return
        }
        if (kept == after) return
        val caret = codeAfter(after.take(selection.end), inserted, boxes, allowLetters)?.length ?: kept.length
        replace(0, length, kept)
        selection = TextRange(caret.coerceAtMost(kept.length))
    }
}

/**
 * The part of [now] that isn't in [was]. A phone's keyboard may write a word again
 * for each letter added to it, and only the letter is what was typed.
 */
internal fun changedPart(was: String, now: String): String {
    val start = was.commonPrefixWith(now).length
    val end = was.drop(start).commonSuffixWith(now.drop(start)).length
    return now.substring(start, now.length - end)
}

/** The characters of [text] that a code may have, however it was written: `123-456` is `123456`. */
internal fun codeCharacters(text: CharSequence, allowLetters: Boolean): String = buildString {
    for (character in text) {
        when {
            character.isDigit() -> append(character.digitToInt())
            allowLetters && (character in 'a'..'z' || character in 'A'..'Z') -> append(character)
        }
    }
}

/**
 * What a code holds after an edit that put [inserted] in and would leave [text],
 * or null where it is refused. A whole code takes the place of what is there, a
 * paste too long is cut short, and a character with no box to go in is refused,
 * rather than pushing the last one out.
 */
internal fun codeAfter(text: String, inserted: String, length: Int, allowLetters: Boolean): String? {
    val put = codeCharacters(inserted, allowLetters)
    if (inserted.isNotEmpty() && put.isEmpty()) return null
    if (put.length >= length) return put.take(length)
    val next = codeCharacters(text, allowLetters)
    return when {
        next.length <= length -> next
        put.length == 1 -> null
        else -> next.take(length)
    }
}

/** The input's own handles and highlight. The boxes are what show a selection. */
private val Unseen = TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent)

/** How much of a narrow row its gaps may take between them, before they shrink too. */
private const val NarrowestGaps = 0.2f

/** The most a letter's size may be of its box's width. A mono letter is three fifths of its size across. */
private const val LargestLetter = 1.2f

/** A masked character. */
private const val Bullet = "\u2022"

/** Foundation's own caret's width, and its half a blink. */
private val CaretWidth = 2.dp
private val CaretBlink = 500.milliseconds
