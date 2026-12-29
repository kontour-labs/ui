package io.kontour.ui.components.text

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.RevealToggleButton
import io.kontour.ui.theme.Theme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Shape

/**
 * A password field, with a reveal toggle.
 *
 * ```kotlin
 * PasswordField(
 *     state = password,
 *     label = "Password",
 *     revealIcon = FontAwesome.Solid.Eye,
 * )
 * ```
 *
 * The reveal toggle is not a nicety — password fields with no way to check what
 * was typed are a major cause of failed sign-ins on phone keyboards. It
 * announces which state it will move *to*, so a screen-reader user knows what
 * pressing it does rather than what it currently is — and it is a toggle rather
 * than a button, so assistive tech also reports which state that currently is.
 *
 * **Pass [revealIcon] alone and the slash draws itself across it** while the
 * password is hidden, and leaves as it is revealed: the eye says what is true
 * now. A second, already-slashed glyph is still accepted as [hideIcon], and the
 * two cross-fade; but the line moving is the thing that reads as the password
 * being covered and uncovered, and it is one icon to supply rather than two.
 *
 * Sets the autofill content type so the platform offers a saved password, and
 * so a password manager can save a new one. **For an API key, a token or a
 * recovery code, use [SecretField]**: masked the same way, but not a password,
 * so nothing offers to save it as one.
 *
 * @param state What is typed in it.
 * @param label What the field is for, over it.
 * @param placeholder An example of what goes in it, or null for none.
 * @param supporting A line under the field: what the value is for, or what it
 *   has to be.
 * @param errorMessage What is wrong with the value, in place of [supporting].
 * @param revealIcon The eye: shown plain while the password can be read, and
 *   struck through while it is hidden. `Theme.icons.reveal` by default; `null`
 *   leaves the field with no toggle at all, which until 0.5.0 was the default.
 * @param hideIcon An already-slashed eye to show while the password is hidden,
 *   instead of drawing the slash across [revealIcon].
 * @param revealLabel What a screen reader calls the reveal button while the
 *   text is hidden.
 * @param hideLabel What a screen reader calls the reveal button while the text
 *   can be read.
 * @param newPassword Set for a sign-up or change-password field. Changes the
 *   autofill hint from "fill an existing password" to "generate and save a new
 *   one", which is what makes password managers offer to create a strong one.
 * @param revealLastTyped Shows the character just typed for a moment before it
 *   is masked, the way a phone keyboard does. On by default; turn it off where
 *   the screen is likely to be watched.
 * @param imeAction What the keyboard's action key does, unless there is an
 *   [imeChain].
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param imeChain Its place in a form's order, so the action key goes on to the
 *   next field.
 */
@Composable
fun PasswordField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    revealIcon: ImageVector? = Theme.icons.reveal,
    hideIcon: ImageVector? = null,
    revealLabel: String = Theme.strings.showPassword,
    hideLabel: String = Theme.strings.hidePassword,
    newPassword: Boolean = false,
    revealLastTyped: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    imeChain: ImeChainStep? = null,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    interactionSource: MutableInteractionSource? = null,
) {
    MaskedField(
        state = state,
        // What makes it a password to the platform's autofill — and on Android
        // so does `KeyboardType.Password`, which Compose maps to the same hint.
        modifier = modifier,
        inputSemantics = { contentType = if (newPassword) ContentType.NewPassword else ContentType.Password },
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        revealIcon = revealIcon,
        hideIcon = hideIcon,
        revealLabel = revealLabel,
        hideLabel = hideLabel,
        revealLastTyped = revealLastTyped,
        hiddenKeyboard = KeyboardType.Password,
        shownKeyboard = KeyboardType.Text,
        code = false,
        imeAction = imeAction,
        variant = variant,
        shape = shape,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
    )
}

/**
 * A field for a secret that is not a password: an API key, an access token, a
 * recovery code.
 *
 * ```kotlin
 * SecretField(
 *     state = apiKey,
 *     label = "API key",
 *     revealIcon = FontAwesome.Solid.Eye,
 * )
 * ```
 *
 * Reported: *"`PasswordField` marks everything as a password, so a browser may
 * offer to save an API key."* It does, and should: that is how a password
 * manager knows to offer the password it saved. A key is not that. Saved as a
 * password it is filed against the site as the reader's login, offered back on
 * the sign-in form, and synced wherever their passwords go.
 *
 * Masked and revealed exactly as [PasswordField] is, with the same toggle and
 * the same character-just-typed. What differs is what the platform is told:
 *
 * - **No autofill.** No content type, and marked as holding nothing to fill, so
 *   an autofill service neither offers to fill it nor, from the field, to save
 *   it.
 * - **Not a password field.** `KeyboardType.Password` is what makes iOS treat a
 *   field as secure entry and Android hint it as a password, so this asks for
 *   an ASCII keyboard instead, with no autocorrect and no capitalisation: a key
 *   is typed exactly, and usually pasted.
 * - **Set in the mono face**, as a [TextField] with `code` is, so a revealed key
 *   reads character by character and a 0 is not an O.
 *
 * The cost is the keyboard's. On iOS a field that is not secure entry is one the
 * keyboard may learn from and suggest; on Android the keyboard is shown the
 * masked text, not the key. [PasswordField] has neither cost and is right for a
 * password.
 *
 * @param state What is typed in it.
 * @param label What the field is for, over it.
 * @param placeholder An example of what goes in it, or null for none.
 * @param supporting A line under the field: what the value is for, or what it
 *   has to be.
 * @param errorMessage What is wrong with the value, in place of [supporting].
 * @param revealIcon The eye: shown plain while the secret can be read, and
 *   struck through while it is hidden. `Theme.icons.reveal` by default; `null`
 *   leaves the field with no toggle at all.
 * @param hideIcon An already-slashed eye to show while the secret is hidden,
 *   instead of drawing the slash across [revealIcon].
 * @param revealLabel What a screen reader calls the reveal button while the
 *   text is hidden.
 * @param hideLabel What a screen reader calls the reveal button while the text
 *   can be read.
 * @param revealLastTyped Shows the character just typed for a moment before it
 *   is masked. On by default, as [PasswordField]'s is.
 * @param imeAction What the keyboard's action key does, unless there is an
 *   [imeChain].
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param imeChain Its place in a form's order, so the action key goes on to the
 *   next field.
 */
@Composable
fun SecretField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    revealIcon: ImageVector? = Theme.icons.reveal,
    hideIcon: ImageVector? = null,
    revealLabel: String = Theme.strings.show,
    hideLabel: String = Theme.strings.hide,
    revealLastTyped: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    imeChain: ImeChainStep? = null,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    interactionSource: MutableInteractionSource? = null,
) {
    MaskedField(
        state = state,
        modifier = modifier,
        // Holds nothing to fill. The text field says `Text` of itself, which is
        // what makes it a candidate for an autofill service at all; this, on the
        // same node, is the one that counts.
        inputSemantics = { contentDataType = ContentDataType.None },
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        revealIcon = revealIcon,
        hideIcon = hideIcon,
        revealLabel = revealLabel,
        hideLabel = hideLabel,
        revealLastTyped = revealLastTyped,
        // The same either way, so revealing it does not restart the keyboard.
        hiddenKeyboard = KeyboardType.Ascii,
        shownKeyboard = KeyboardType.Ascii,
        code = true,
        imeAction = imeAction,
        variant = variant,
        shape = shape,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
    )
}

/**
 * [PasswordField] and [SecretField]: a [TextField] with a mask, a reveal toggle
 * and the character just typed shown for a moment. What the platform is told
 * the field is comes in on [modifier] and the two keyboards.
 */
@Composable
private fun MaskedField(
    state: TextFieldState,
    modifier: Modifier,
    inputSemantics: SemanticsPropertyReceiver.() -> Unit,
    enabled: Boolean,
    label: String?,
    placeholder: String?,
    supporting: String?,
    errorMessage: String?,
    revealIcon: ImageVector?,
    hideIcon: ImageVector?,
    revealLabel: String,
    hideLabel: String,
    revealLastTyped: Boolean,
    hiddenKeyboard: KeyboardType,
    shownKeyboard: KeyboardType,
    code: Boolean,
    imeAction: ImeAction,
    variant: TextFieldVariant,
    shape: Shape,
    imeChain: ImeChainStep?,
    colours: TextFieldColours,
    metrics: TextFieldMetrics,
    interactionSource: MutableInteractionSource?,
) {
    var revealed by remember { mutableStateOf(false) }

    // **The character just typed, shown for a moment.** Asked for as "I'd like to
    // be able to see the most recently-typed character for a short period of time"
    // — the phone keyboard's own habit, and the only confirmation a reader has
    // that the key they meant is the key they hit.
    //
    // Found by comparing the text with what it was, not by an input filter: a
    // single character inserted anywhere is typing, and anything else — a paste,
    // a deletion, the caller setting the text — shows nothing. Cleared after
    // [RevealLastTypedFor], on the next edit, and whenever the toggle is used.
    val lastTypedState = remember { mutableIntStateOf(NothingTyped) }
    var lastTyped by lastTypedState
    if (revealLastTyped) {
        LaunchedEffect(state) {
            var before = state.text.toString()
            snapshotFlow { state.text.toString() }.collect { now ->
                lastTyped = insertedAt(before, now)
                before = now
            }
        }
        LaunchedEffect(lastTyped) {
            if (lastTyped == NothingTyped) return@LaunchedEffect
            delay(RevealLastTypedFor)
            lastTyped = NothingTyped
        }
    }
    LaunchedEffect(revealed) { lastTyped = NothingTyped }
    // **One mask for the life of the field**, reading the revealed index from
    // state as it runs. It used to be remembered *keyed* on that index, so every
    // keystroke handed the field a new `OutputTransformation` — and a new one is a
    // new transformed state inside `BasicTextField`, which restarts the platform's
    // input session. On Android that is the keyboard going away and coming back on
    // every key. The field already re-runs its output transformation when state
    // read inside it changes, so the key was never needed.
    val mask = remember { PasswordMask(unmasked = { lastTypedState.intValue }) }

    TextFieldImpl(
        state = state,
        modifier = modifier,
        enabled = enabled,
        readOnly = false,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = null,
        leading = null,
        trailingIcon = null,
        variant = variant,
        shape = shape,
        keyboardType = if (revealed) shownKeyboard else hiddenKeyboard,
        onKeyboardAction = null,
        inputTransformation = null,
        lineLimits = TextFieldLineLimits.SingleLine,
        accessibleName = label,
        inputSemantics = inputSemantics,
        code = code,
        // The thing that actually hides the password.
        //
        // `KeyboardType.Password` is an IME hint and substitutes no glyphs, so
        // for as long as this was the only thing `revealed` touched, the field
        // rendered in plaintext in both states and the toggle changed the icon
        // and nothing else.
        outputTransformation = if (revealed) null else mask,
        masked = !revealed,
        imeAction = imeAction,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
        trailing = if (revealIcon != null) {
            {
                // **The eye says what is true now**: struck through while the
                // password is hidden, plain while it can be read. It was the other
                // way round — the slash appeared on reveal, describing what a press
                // would do — and was reported as reversed: "when the strikethrough
                // is visible, password should be hidden."
                //
                // The label still names the action, which is what a screen reader
                // user needs from a button; the checkbox state carries the rest.
                RevealToggleButton(
                    revealed = revealed,
                    onRevealedChange = { revealed = it },
                    icon = revealIcon,
                    hiddenIcon = hideIcon,
                    contentDescription = if (revealed) hideLabel else revealLabel,
                    enabled = enabled,
                    size = ButtonSize.XSmall,
                )
            }
        } else {
            null
        },
    )
}

/**
 * Where [now] has one more character than [before] and is otherwise the same,
 * the index of that character; [NothingTyped] for any other change.
 */
internal fun insertedAt(before: String, now: String): Int {
    if (now.length != before.length + 1) return NothingTyped
    var index = 0
    while (index < before.length && before[index] == now[index]) index++
    // Everything after the new character must be what followed it before.
    for (rest in index until before.length) {
        if (before[rest] != now[rest + 1]) return NothingTyped
    }
    return index
}

/**
 * Replaces every character with a bullet, for display only — except [unmasked],
 * the character just typed, while it is being shown.
 *
 * An `OutputTransformation` rather than `BasicSecureTextField` because this field
 * is a [TextField] — label, frame, supporting line and all — and a secure field
 * is a different basic field with a scaffold of its own to rebuild.
 *
 * **One character at a time.** It used to be one replacement of the whole text,
 * and a replaced range maps every offset *inside* it back to the whole of what it
 * replaced — so the one-character deletion a hardware backspace makes on the
 * displayed text deleted the whole password, reported from the catalog. Replaced
 * one by one, every range is a single character with no inside, and every cursor
 * offset and selection maps to itself.
 */
internal class PasswordMask(
    /** Read as the mask runs, so a change re-renders the text without a new mask. */
    private val unmasked: () -> Int = { NothingTyped },
    private val bullet: String = "\u2022",
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val shown = unmasked()
        val text = asCharSequence().toString()
        var index = 0
        while (index < length) {
            // A character outside the Basic Multilingual Plane — an emoji, much
            // of CJK Extension B — is two UTF-16 units and one character to the
            // reader, so one bullet: the second unit is drawn as nothing, which
            // keeps every offset where it was.
            val pair = text[index].isHighSurrogate() && index + 1 < length && text[index + 1].isLowSurrogate()
            val revealed = index == shown || (pair && index + 1 == shown)
            if (!revealed) {
                replace(index, index + 1, bullet)
                if (pair) replace(index + 1, index + 2, WordJoiner)
            }
            index += if (pair) 2 else 1
        }
    }
}

/** How long the character just typed stays readable. The platforms' own figure. */
private val RevealLastTypedFor = 1500.milliseconds

/** No character is being shown. */
private const val NothingTyped = -1

/** Draws nothing and breaks nothing: the second half of a masked character. */
private const val WordJoiner = "\u2060"

/**
 * A numeric field.
 *
 * Rejects non-numeric keystrokes as they arrive rather than validating
 * afterwards, so the field never shows an invalid value and never has to show
 * an error for one.
 *
 * @param state What is typed in it.
 * @param label What the field is for, over it.
 * @param placeholder An example of what goes in it, or null for none.
 * @param supporting A line under the field: what the value is for, or what it
 *   has to be.
 * @param errorMessage What is wrong with the value, in place of [supporting].
 * @param allowDecimal Permits a single decimal point — the reader's own, `,` in
 *   German, or `.`. Intermediate states like `1.` are allowed through — a user
 *   typing `1.5` passes through one. Read the value with
 *   `Theme.formats.parseDecimal(state.text)`, which understands both.
 * @param allowNegative Permits a leading minus, with or without [allowDecimal].
 *
 * Turning either off — or lowering [maxLength] — while the field holds something
 * the new rules would not let in clears it, rather than leaving a text no edit
 * can get out of.
 * @param maxLength The most characters it takes, a sign and a decimal point
 *   among them. Null for no limit.
 * @param leadingIcon A glyph at the start of the field, or null for none.
 * @param imeAction What the keyboard's action key does, unless there is an
 *   [imeChain].
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param imeChain Its place in a form's order, so the action key goes on to the
 *   next field.
 */
@Composable
fun NumberField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    allowDecimal: Boolean = false,
    allowNegative: Boolean = false,
    maxLength: Int? = null,
    leadingIcon: ImageVector? = null,
    imeAction: ImeAction = ImeAction.Done,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    imeChain: ImeChainStep? = null,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    interactionSource: MutableInteractionSource? = null,
) {
    val point = Theme.formats.symbols.decimalSeparator.singleOrNull() ?: '.'
    val transformation = remember(allowDecimal, allowNegative, maxLength, point) {
        val base = when {
            allowDecimal -> InputTransformation.decimal(allowNegative, point)
            // It used to be `digitsOnly()` whenever decimals were off, so
            // `allowNegative` on its own did nothing at all.
            allowNegative -> InputTransformation.integer(allowNegative = true)
            else -> InputTransformation.digitsOnly()
        }
        if (maxLength != null) base.then(InputTransformation.limit(maxLength)) else base
    }

    // **Rules that narrow under a text they no longer admit clear it.**
    //
    // The filters judge the whole text an edit would leave, never the edit — so a
    // field holding `-1.5` when decimals and negatives are turned off rejected
    // every edit there was, a backspace included, since each still left a minus or
    // a point behind. Reported from the catalog as the field refusing to be
    // edited at all. A text the rules no longer admit is not a value, and an
    // empty field is one the reader can start again in.
    LaunchedEffect(allowDecimal, allowNegative, maxLength) {
        if (!admitsNumber(state.text, allowDecimal, allowNegative, maxLength, point)) state.clearText()
    }

    TextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = leadingIcon,
        variant = variant,
        shape = shape,
        keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
        imeAction = imeAction,
        inputTransformation = transformation,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
    )
}

/**
 * A phone-number field, masked as it is typed.
 *
 * The mask is display-only: the caller reads clean digits out of [state] and
 * never has to strip formatting back out.
 *
 * @param state What is typed in it, as digits alone.
 * @param label What the field is for, over it.
 * @param placeholder An example of what goes in it, or null for none.
 * @param supporting A line under the field: what the value is for, or what it
 *   has to be.
 * @param errorMessage What is wrong with the value, in place of [supporting].
 * @param imeAction What the keyboard's action key does, unless there is an
 *   [imeChain].
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param imeChain Its place in a form's order, so the action key goes on to the
 *   next field.
 * @param format How the digits are grouped and how many are taken. [PhoneFormat.None]
 *   — no grouping, up to fifteen digits — unless the app knows its readers'
 *   country: numbers are grouped differently everywhere, and a mask for the wrong
 *   one is worse than none.
 */
@Composable
fun PhoneField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Default,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    imeChain: ImeChainStep? = null,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    format: PhoneFormat = PhoneFormat.None,
    interactionSource: MutableInteractionSource? = null,
) {
    TextFieldImpl(
        state = state,
        modifier = modifier,
        enabled = enabled,
        readOnly = false,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = null,
        leading = null,
        trailingIcon = null,
        trailing = null,
        variant = variant,
        shape = shape,
        keyboardType = KeyboardType.Phone,
        onKeyboardAction = null,
        inputTransformation = remember(format) {
            InputTransformation.digitsOnly().then(InputTransformation.limit(format.maxDigits))
        },
        outputTransformation = remember(format) { if (format.groups.isEmpty()) null else phoneMask(format) },
        lineLimits = TextFieldLineLimits.SingleLine,
        imeAction = imeAction,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
        accessibleName = label,
        // On the input, where autofill reads it; the caller's modifier is the frame's.
        inputSemantics = { contentType = ContentType.PhoneNumber },
    )
}

/**
 * An email field.
 *
 * Exists mostly to get the three platform details right in one place: the email
 * keyboard layout, the autofill content type, and *no* capitalisation — which
 * is the single most common cause of a rejected sign-in on a phone.
 *
 * @param state What is typed in it.
 * @param label What the field is for, over it.
 * @param placeholder An example of what goes in it, or null for none.
 * @param supporting A line under the field: what the value is for, or what it
 *   has to be.
 * @param errorMessage What is wrong with the value, in place of [supporting].
 * @param imeAction What the keyboard's action key does, unless there is an
 *   [imeChain].
 * @param variant Whether it is drawn as an outline, a fill or neither.
 * @param imeChain Its place in a form's order, so the action key goes on to the
 *   next field.
 */
@Composable
fun EmailField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    errorMessage: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    variant: TextFieldVariant = TextFieldVariant.Outlined,
    shape: Shape = Theme.shapes.field,
    imeChain: ImeChainStep? = null,
    colours: TextFieldColours = TextFieldDefaults.colours(variant),
    metrics: TextFieldMetrics = TextFieldDefaults.metrics(),
    interactionSource: MutableInteractionSource? = null,
) {
    TextFieldImpl(
        state = state,
        modifier = modifier,
        enabled = enabled,
        readOnly = false,
        label = label,
        placeholder = placeholder,
        supporting = supporting,
        errorMessage = errorMessage,
        leadingIcon = null,
        leading = null,
        trailingIcon = null,
        trailing = null,
        variant = variant,
        shape = shape,
        keyboardType = KeyboardType.Email,
        onKeyboardAction = null,
        inputTransformation = null,
        outputTransformation = null,
        lineLimits = TextFieldLineLimits.SingleLine,
        imeAction = imeAction,
        imeChain = imeChain,
        colours = colours,
        metrics = metrics,
        interactionSource = interactionSource,
        accessibleName = label,
        // On the input, where autofill reads it; the caller's modifier is the frame's.
        inputSemantics = { contentType = ContentType.EmailAddress },
    )
}
