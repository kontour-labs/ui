package io.kontour.ui.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.Clock
import io.kontour.icons.tabler.outline.Eye
import io.kontour.icons.tabler.outline.Flag2
import io.kontour.icons.tabler.outline.InfoCircle
import io.kontour.icons.tabler.outline.MapPin
import io.kontour.icons.tabler.outline.Moon
import io.kontour.icons.tabler.outline.Note
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.Walk
import io.kontour.ui.components.display.Avatar
import io.kontour.ui.components.display.AvatarSize
import io.kontour.ui.components.text.CodeInput
import io.kontour.ui.components.text.Combobox
import io.kontour.ui.components.text.EmailField
import io.kontour.ui.components.text.FileField
import io.kontour.ui.components.text.MultiSelect
import io.kontour.ui.components.text.NumberField
import io.kontour.ui.components.text.PasswordField
import io.kontour.ui.components.text.PhoneField
import io.kontour.ui.components.text.PhoneFormat
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.components.text.SecretField
import io.kontour.ui.components.text.Select
import io.kontour.ui.components.text.TextArea
import io.kontour.ui.components.text.TextField
import io.kontour.ui.components.text.TextFieldVariant
import io.kontour.ui.components.text.WheelSelect
import io.kontour.ui.components.text.rememberImeChain
import io.kontour.ui.files.FileChooser
import io.kontour.ui.files.FileTypes
import io.kontour.ui.files.LocalFileChooser
import io.kontour.ui.files.PickedFile
import io.kontour.ui.files.rememberPlatformFileChooser
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme

// --- What every field has -------------------------------------------------

private val fieldVariant =
    Knob.Choice("Variant", TextFieldVariant.entries.toList(), TextFieldVariant.Outlined, param = "variant")
private val fieldSupporting = Knob.Words("Supporting text", "You can change this later", param = "supporting")

/** Empty is no error. Anything typed takes the supporting text's place and turns the field red. */
private val fieldError = Knob.Words("Error message", param = "errorMessage")
private val fieldShape = shapeKnob()
private val fieldIcon = Knob.Flag("Leading icon")

/**
 * Selectable and focusable, but not editable — which is the difference from
 * `enabled = false` and the reason both exist.
 *
 * A confirmed booking's origin is a value the user should be able to select and
 * copy and cannot change; disabling the field would grey it out and take it out
 * of the focus order, saying "this is unavailable" about something that is
 * simply settled.
 */
private val fieldReadOnly = Knob.Flag("Read-only", param = "readOnly")
private val fieldEnabled = Knob.Flag("Enabled", initial = true, param = "enabled")

/** As wide as a form's column, and no wider. */
private val FieldWidth = Modifier.widthIn(max = 420.dp).fillMaxWidth()

/** What [knob] says, with nothing typed being nothing passed. */
private fun DemoScope.words(knob: Knob.Words): String? = this[knob].ifEmpty { null }

/**
 * The same, on a page that shows several kinds of field: until somebody types
 * another, each kind has its [own] words.
 */
private fun DemoScope.words(knob: Knob.Words, own: String): String? =
    (if (this[knob] == knob.initial) own else this[knob]).ifEmpty { null }

/** [words] as an argument, for a knob the page has to write by hand. */
private fun written(param: String, words: String?): String? = words?.let { "$param = ${quoted(it)}" }

// --- TextField ------------------------------------------------------------

/** The fields that are a `TextField` set up for one sort of answer, each its own composable. */
private enum class TextFieldKind(val label: String, val placeholder: String, val text: String, val state: String) {
    TextField("Destination", "Station, stop or address", "Perth Station", "destination"),
    EmailField("Email", "name@example.com", "sam@example.com", "email"),
    PhoneField("Mobile", "0400 000 000", "0412345678", "mobile"),
    NumberField("Passengers", "How many?", "42", "passengers"),
}

private val fieldKind = Knob.Choice("Kind", TextFieldKind.entries.toList())
private val fieldLabel = Knob.Words("Label", "Destination", param = "label")

/** Clear the field to see it. */
private val fieldPlaceholder = Knob.Words("Placeholder", "Station, stop or address", param = "placeholder")

/** An icon at the end, which is only for a plain `TextField`. */
private val fieldTrailingIcon = Knob.Flag("Trailing icon")

/** The mono face, and a keyboard that leaves what is typed alone. A `TextField`'s only. */
private val fieldCode = Knob.Flag("Code", param = "code")

/**
 * An Australian app, so an Australian mobile's grouping. A `PhoneField` guesses
 * no country by default: a mask for the wrong one is worse than none.
 */
private val phoneFormat = Knob.Choice(
    "Phone format",
    listOf(PhoneFormat.None, PhoneFormat.AustralianMobile),
    initial = PhoneFormat.AustralianMobile,
    name = { if (it == PhoneFormat.None) "None" else "Australian mobile" },
    param = "format",
    default = PhoneFormat.None,
    write = { if (it == PhoneFormat.None) "PhoneFormat.None" else "PhoneFormat.AustralianMobile" },
)

// What a `NumberField` will not accept is the whole of what it is, and each
// refusal is silent: a rejected keystroke never reaches the state, so there is
// nothing to see except by trying to type one.

/** A decimal point, for a walking speed rather than a passenger count. */
private val numberDecimal = Knob.Flag("Decimals", param = "allowDecimal")

/** A leading minus, for a temperature or a balance rather than a distance. */
private val numberNegative = Knob.Flag("Negatives", param = "allowNegative")
private val numberLength = Knob.Choice(
    "Longest number",
    listOf(null, 2, 4),
    name = { if (it == null) "Any length" else "$it digits" },
    param = "maxLength",
)

internal val TextFieldDemo = ComponentDemo(
    slug = "text-field",
    name = "TextField",
    summary = "Use a TextField to ask for one line of text.",
    covers = listOf("TextField", "EmailField", "PhoneField", "NumberField"),
    knobs = listOf(
        fieldKind,
        fieldVariant,
        fieldLabel,
        fieldPlaceholder,
        fieldSupporting,
        fieldError,
        fieldIcon,
        fieldTrailingIcon,
        fieldShape,
        fieldCode,
        phoneFormat,
        numberDecimal,
        numberNegative,
        numberLength,
        fieldReadOnly,
        fieldEnabled,
    ),
    needs = mapOf(
        phoneFormat.needs(fieldKind, TextFieldKind.PhoneField),
        numberDecimal.needs(fieldKind, TextFieldKind.NumberField),
        numberNegative.needs(fieldKind, TextFieldKind.NumberField),
        numberLength.needs(fieldKind, TextFieldKind.NumberField),
    ),
    variations = listOf(fieldKind, fieldVariant),
    code = {
        val kind = this[fieldKind]
        val takesIcon = kind == TextFieldKind.TextField || kind == TextFieldKind.NumberField
        val icon = if (kind == TextFieldKind.NumberField) "Walk" else "MapPin"
        val others = buildSet<String> {
            // Written below, because each kind starts with its own.
            add("label")
            add("placeholder")
            if (kind != TextFieldKind.TextField) addAll(listOf("code", "readOnly"))
            if (kind != TextFieldKind.PhoneField) add("format")
            if (kind != TextFieldKind.NumberField) addAll(listOf("allowDecimal", "allowNegative", "maxLength"))
        }
        Sample(
            kind.name,
            *listOfNotNull(
                "state = ${kind.state}",
                written("label", words(fieldLabel, kind.label)),
                written("placeholder", words(fieldPlaceholder, kind.placeholder)),
                "leadingIcon = Tabler.Outline.$icon".takeIf { takesIcon && this[fieldIcon] },
                "trailingIcon = Tabler.Outline.InfoCircle"
                    .takeIf { kind == TextFieldKind.TextField && this[fieldTrailingIcon] },
            ).toTypedArray(),
            before = "val ${kind.state} = rememberTextFieldState()",
            without = others,
        )
    },
) {
    val kind = this[fieldKind]
    val state = remember(kind) { TextFieldState(kind.text) }
    val label = words(fieldLabel, kind.label)
    val placeholder = words(fieldPlaceholder, kind.placeholder)
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val variant = this[fieldVariant]
    val shape = this[fieldShape].or(Theme.shapes.field)
    val enabled = this[fieldEnabled]
    when (kind) {
        TextFieldKind.TextField -> TextField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.MapPin else null,
            trailingIcon = if (this[fieldTrailingIcon]) Tabler.Outline.InfoCircle else null,
            code = this[fieldCode],
            variant = variant,
            shape = shape,
            readOnly = this[fieldReadOnly],
            enabled = enabled,
            modifier = FieldWidth,
        )
        TextFieldKind.EmailField -> EmailField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            variant = variant,
            shape = shape,
            enabled = enabled,
            modifier = FieldWidth,
        )
        TextFieldKind.PhoneField -> PhoneField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            format = this[phoneFormat],
            variant = variant,
            shape = shape,
            enabled = enabled,
            modifier = FieldWidth,
        )
        TextFieldKind.NumberField -> NumberField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Walk else null,
            allowDecimal = this[numberDecimal],
            allowNegative = this[numberNegative],
            maxLength = this[numberLength],
            variant = variant,
            shape = shape,
            enabled = enabled,
            modifier = FieldWidth,
        )
    }
}

// --- TextArea -------------------------------------------------------------

private val areaLabel = Knob.Words("Label", "What went wrong?", param = "label")

/** Clear the text to see it: at the top, where the first line goes. */
private val areaPlaceholder = Knob.Words("Placeholder", "Which service, where, and when", param = "placeholder")

/** The lines it is tall before anything is typed. It grows to eight, then scrolls. */
private val areaLines = Knob.Count("Fewest lines", 3, 1..8)

/**
 * The mono face, and a keyboard that leaves what is typed alone. It swaps the
 * prose for a snippet, since the difference is the columns lining up and the
 * 0 that is not an O.
 */
private val areaCode = Knob.Flag("Code", param = "code")

internal val TextAreaDemo = ComponentDemo(
    slug = "text-area",
    name = "TextArea",
    summary = "Use a TextArea for a note, a description or anything else that takes more than one line.",
    knobs = listOf(
        fieldVariant,
        areaLabel,
        areaPlaceholder,
        fieldSupporting,
        fieldError,
        areaLines,
        areaCode,
        fieldShape,
        fieldReadOnly,
        fieldEnabled,
    ),
    variations = listOf(fieldVariant),
    code = {
        val code = this[areaCode]
        val lines = this[areaLines]
        Sample(
            "TextArea",
            *listOfNotNull(
                "state = note",
                written("label", words(areaLabel, if (code) "Feed override" else areaLabel.initial)),
                written("placeholder", words(areaPlaceholder, if (code) "key = value" else areaPlaceholder.initial)),
                "lineLimits = TextFieldLineLimits.MultiLine($lines, 8)".takeIf { lines != areaLines.initial },
            ).toTypedArray(),
            before = "val note = rememberTextFieldState()",
            without = setOf("label", "placeholder"),
        )
    },
) {
    val code = this[areaCode]
    val state = remember(code) {
        TextFieldState(
            if (code) {
                "route  = 960\nfrom   = \"Curtin Central\"\nto     = \"Perth Busport\"\nretry  = 0"
            } else {
                "The 960 was 12 minutes late and the app still showed it as on time."
            },
        )
    }
    TextArea(
        state = state,
        label = words(areaLabel, if (code) "Feed override" else areaLabel.initial),
        placeholder = words(areaPlaceholder, if (code) "key = value" else areaPlaceholder.initial),
        supporting = words(fieldSupporting),
        errorMessage = words(fieldError),
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = this[areaLines], maxHeightInLines = 8),
        code = code,
        variant = this[fieldVariant],
        shape = this[fieldShape].or(Theme.shapes.field),
        readOnly = this[fieldReadOnly],
        enabled = this[fieldEnabled],
        modifier = FieldWidth,
    )
}

// --- SearchField ----------------------------------------------------------

/** Filled, where every other field is outlined by default. */
private val searchVariant =
    Knob.Choice("Variant", TextFieldVariant.entries.toList(), TextFieldVariant.Filled, param = "variant")

/** Clear the field to see it. */
private val searchPlaceholder =
    Knob.Words("Placeholder", "Search stops and routes", param = "placeholder", default = "Search")
private val searchSupporting = Knob.Words("Supporting text", param = "supporting")
private val searchIcon = Knob.Flag("Search icon", initial = true)
private val searchClear = Knob.Flag("Clear button", initial = true)

internal val SearchFieldDemo = ComponentDemo(
    slug = "search-field",
    name = "SearchField",
    summary = "Use a SearchField to filter a list or search as someone types.",
    knobs = listOf(
        searchVariant,
        searchPlaceholder,
        searchSupporting,
        searchIcon,
        searchClear,
        fieldShape,
        fieldEnabled,
    ),
    variations = listOf(searchVariant),
    code = {
        Sample(
            "SearchField",
            *listOfNotNull(
                "state = search",
                "searchIcon = null".takeIf { !this[searchIcon] },
                "clearIcon = null".takeIf { !this[searchClear] },
                "onSearch = { search(it) }",
            ).toTypedArray(),
            before = "val search = rememberTextFieldState()",
        )
    },
) {
    // The clear button only appears once there is something to clear, which is
    // the behaviour worth showing — so this starts with text in it.
    val state = rememberTextFieldState("Elizabeth Quay")
    SearchField(
        state = state,
        placeholder = words(searchPlaceholder),
        supporting = words(searchSupporting),
        searchIcon = if (this[searchIcon]) Theme.icons.search else null,
        clearIcon = if (this[searchClear]) Theme.icons.close else null,
        onSearch = { echo("Searched for $it") },
        variant = this[searchVariant],
        shape = this[fieldShape].or(Theme.shapes.field),
        enabled = this[fieldEnabled],
        modifier = FieldWidth,
    )
}

// --- PasswordField --------------------------------------------------------

/**
 * A `SecretField` is masked as a password is, and not one: no autofill, no
 * "save password", an ASCII keyboard and the mono face.
 */
private enum class MaskedKind(val label: String, val placeholder: String, val text: String, val state: String) {
    PasswordField("Password", "At least 12 characters", "correct horse", "password"),
    SecretField("API key", "Paste it from your account", "demo-51Hx7Qp0O", "key"),
}

private val maskedKind = Knob.Choice("Kind", MaskedKind.entries.toList())
private val maskedLabel = Knob.Words("Label", "Password", param = "label")

/** Clear the field to see it. */
private val maskedPlaceholder = Knob.Words("Placeholder", "At least 12 characters", param = "placeholder")
private val maskedReveal = Knob.Flag("Reveal button", initial = true)

/**
 * Tells the platform's password manager to offer a *generated* password rather
 * than a saved one. The field looks no different, so the label changes with it,
 * as a sign-up form's would. Only a `PasswordField` has it.
 */
private val passwordIsNew = Knob.Flag("New password", param = "newPassword")

/**
 * The character just typed shows for a moment before it becomes a dot, the way
 * a phone's own password fields do. Off masks every character as it arrives.
 */
private val passwordRevealLast = Knob.Flag("Show last typed", initial = true, param = "revealLastTyped")

/** The label a masked field starts with, which a new password's is not. */
private fun DemoScope.maskedOwnLabel(): String =
    if (this[maskedKind] == MaskedKind.PasswordField && this[passwordIsNew]) "Choose a password" else this[maskedKind].label

internal val SpecialisedFieldsDemo = ComponentDemo(
    slug = "password-field",
    name = "PasswordField",
    summary = "Use a PasswordField for a password.",
    covers = listOf("PasswordField", "SecretField"),
    knobs = listOf(
        maskedKind,
        fieldVariant,
        maskedLabel,
        maskedPlaceholder,
        fieldSupporting,
        fieldError,
        maskedReveal,
        passwordRevealLast,
        passwordIsNew,
        fieldShape,
        fieldEnabled,
    ),
    needs = mapOf(
        passwordRevealLast.needs(maskedKind, MaskedKind.PasswordField),
        passwordIsNew.needs(maskedKind, MaskedKind.PasswordField),
    ),
    variations = listOf(maskedKind, fieldVariant),
    code = {
        val kind = this[maskedKind]
        Sample(
            kind.name,
            *listOfNotNull(
                "state = ${kind.state}",
                written("label", words(maskedLabel, maskedOwnLabel())),
                written("placeholder", words(maskedPlaceholder, kind.placeholder)),
                "revealIcon = null".takeIf { !this[maskedReveal] },
            ).toTypedArray(),
            before = "val ${kind.state} = rememberTextFieldState()",
            without = setOfNotNull("label", "placeholder", "newPassword".takeIf { kind == MaskedKind.SecretField }),
        )
    },
) {
    val kind = this[maskedKind]
    val state = remember(kind) { TextFieldState(kind.text) }
    val label = words(maskedLabel, maskedOwnLabel())
    val placeholder = words(maskedPlaceholder, kind.placeholder)
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val reveal = if (this[maskedReveal]) Tabler.Outline.Eye else null
    val revealLast = this[passwordRevealLast]
    val variant = this[fieldVariant]
    val shape = this[fieldShape].or(Theme.shapes.field)
    val enabled = this[fieldEnabled]
    when (kind) {
        MaskedKind.PasswordField -> PasswordField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            newPassword = this[passwordIsNew],
            revealLastTyped = revealLast,
            revealIcon = reveal,
            variant = variant,
            shape = shape,
            enabled = enabled,
            modifier = FieldWidth,
        )
        MaskedKind.SecretField -> SecretField(
            state = state,
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            revealLastTyped = revealLast,
            revealIcon = reveal,
            variant = variant,
            shape = shape,
            enabled = enabled,
            modifier = FieldWidth,
        )
    }
}

// --- CodeInput ------------------------------------------------------------

private val codeLength = Knob.Choice("Length", listOf(4, 6, 8), 6, param = "length")
private val codeLabel = Knob.Words("Label", "Code from your messages", param = "label")
private val codeSupporting = Knob.Words("Supporting text", "We sent it to your mobile", param = "supporting")
private val codeError = Knob.Words("Error message", param = "errorMessage")
private val codeMasked = Knob.Flag("Masked", param = "masked")

/** The letters A to Z as well as digits, and the keyboard that has them. */
private val codeLetters = Knob.Flag("Letters", param = "allowLetters")

internal val CodeInputDemo = ComponentDemo(
    slug = "code-input",
    name = "CodeInput",
    summary = "Use a CodeInput for a one-time code or a PIN, with a box for each character.",
    knobs = listOf(
        fieldVariant,
        fieldShape,
        codeLength,
        codeLabel,
        codeSupporting,
        codeError,
        codeMasked,
        codeLetters,
        fieldEnabled,
    ),
    variations = listOf(fieldVariant),
    code = {
        Sample(
            "CodeInput",
            "state = code",
            "onComplete = { verify(it) }",
            before = "val code = rememberTextFieldState()",
        )
    },
) {
    // Partly filled, so the boxes show a character, the lit one and an empty one.
    CodeInput(
        state = rememberTextFieldState("482"),
        length = this[codeLength],
        label = words(codeLabel),
        supporting = words(codeSupporting),
        errorMessage = words(codeError),
        masked = this[codeMasked],
        allowLetters = this[codeLetters],
        onComplete = { echo("Complete: $it") },
        variant = this[fieldVariant],
        shape = this[fieldShape].or(Theme.shapes.field),
        enabled = this[fieldEnabled],
        modifier = FieldWidth,
    )
}

// --- FileField ------------------------------------------------------------

private val fileLabel = Knob.Words("Label", "Attachments", param = "label")

/** What it says with no file in it. Empty is the library's own words, which count for "Several files". */
private val filePlaceholder = Knob.Words("Placeholder", param = "placeholder")
private val fileMultiple = Knob.Flag("Several files", param = "multiple")

/** Images only: what the picker offers, and what a pick is checked against. */
private val fileImages = Knob.Flag("Images only")

/** Starts filled, so the filled field can be seen without a picker. */
private val fileSamples = Knob.Flag("Start with files")

/** Files dragged in from outside the app land in it, where the platform allows. */
private val fileDrops = Knob.Flag("Takes drops", initial = true, param = "acceptsDrops")

/**
 * The platform's own picker: a file dialog on a desktop, the document picker on
 * a phone, the page's file input in a browser. "Start with files" fills it with
 * made-up files, which are never read.
 */
internal val FileFieldDemo = ComponentDemo(
    slug = "file-field",
    name = "FileField",
    summary = "Use a FileField to ask for a file in a form.",
    knobs = listOf(
        fileMultiple,
        fileImages,
        fileSamples,
        fileLabel,
        filePlaceholder,
        fieldSupporting,
        fieldError,
        fieldIcon,
        fileDrops,
        fieldEnabled,
    ),
    code = {
        Sample(
            "FileField",
            *listOfNotNull(
                "files = files",
                "onFilesChange = { files = it }",
                "types = FileTypes.of(\"image/*\")".takeIf { this[fileImages] },
                "leadingIcon = Tabler.Outline.Note".takeIf { this[fieldIcon] },
            ).toTypedArray(),
            before = "var files by remember { mutableStateOf(emptyList<PickedFile>()) }",
        )
    },
) {
    val multiple = this[fileMultiple]
    val samples = this[fileSamples]
    val images = this[fileImages]
    val label = words(fileLabel)
    val placeholder = words(filePlaceholder)
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val drops = this[fileDrops]
    val enabled = this[fieldEnabled]
    var files by remember(multiple, samples) {
        mutableStateOf(
            when {
                !samples -> emptyList()
                multiple -> listOf(sampleFile("platform-2.jpg", 2_400_000), sampleFile("concourse.png", 812_000))
                else -> listOf(sampleFile("timetable-960.pdf", 184_000))
            },
        )
    }
    // The platform's own picker, saying so when it comes back with nothing —
    // as it does at once where there is no screen to show it on.
    val platform = rememberPlatformFileChooser()
    val chooser = remember(platform) {
        FileChooser { types, several, onResult ->
            platform.choose(types, several) { picked ->
                if (picked.isEmpty()) echo("Nothing chosen")
                onResult(picked)
            }
        }
    }
    CompositionLocalProvider(LocalFileChooser provides chooser) {
        FileField(
            files = files,
            onFilesChange = { files = it },
            label = label,
            placeholder = placeholder,
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Note else null,
            types = if (images) FileTypes.of("image/*") else FileTypes.Any,
            multiple = multiple,
            acceptsDrops = drops,
            enabled = enabled,
            modifier = FieldWidth,
        )
    }
}

/** A file for the demo to hold: a name and a size, and nothing in it. */
private fun sampleFile(name: String, size: Long) = PickedFile(name, size, null) { ByteArray(0) }

// --- What the menus share -------------------------------------------------

/**
 * Room for the menu to open into.
 *
 * An open `Select` renders into the nearest `OverlayHost`, and on the site that
 * is the one at the root of the page — outside this card and taller than it. The
 * card would otherwise grow and shrink as the menu opens and closes, which moves
 * the prose underneath while somebody is reading it.
 */
private val MenuRoom = 300.dp

/**
 * How the options are drawn: their words, an icon beside those, or `optionContent`,
 * which draws each one itself.
 */
private enum class SelectLook { Words, Icons, Content }

private val optionLook = Knob.Choice("Options", SelectLook.entries.toList())

/** Off is a null `value`, which is when the placeholder shows. */
private val fieldChosen = Knob.Flag("Something chosen", initial = true)
private val menuPlaceholder = Knob.Words("Placeholder", "Select…", param = "placeholder", default = "Select…")

/** The last option can't be picked: `optionEnabled`. */
private val optionOff = Knob.Flag("One unavailable")

/** An "Other" at the end of the menu, with a box in the field to type the answer in. */
private val offerOther = Knob.Flag("Offer Other")

/** What is typed in the box already. Anything here makes "Other" the answer, once it is offered. */
private val otherAnswer = Knob.Words("Other answer", param = "otherText")
private val otherName = Knob.Words("Other's name", "Other", param = "otherLabel", default = "Other")
private val otherHint =
    Knob.Words("Other's placeholder", "Please specify", param = "otherPlaceholder", default = "Please specify")

/** The state an "Other" needs, or null where it isn't offered. */
private fun DemoScope.otherState(): String? {
    val start = words(otherAnswer)?.let(::quoted) ?: "null"
    return "var other by remember { mutableStateOf<String?>($start) }".takeIf { this[offerOther] }
}

/** The arguments an "Other" needs. Its text is state, so it is never written as the knob has it. */
private fun DemoScope.otherArguments(): List<String> =
    if (this[offerOther]) listOf("otherText = other", "onOtherTextChange = { other = it }") else emptyList()

private fun DemoScope.withoutOther(): Set<String> =
    if (this[offerOther]) setOf("otherText") else setOf("otherText", "otherLabel", "otherPlaceholder")

// --- Select ---------------------------------------------------------------

private val selectLabel = Knob.Words("Label", "When", param = "label")

private enum class Departure(val label: String, val detail: String, val icon: ImageVector) {
    DepartAt("Depart at", "Leave at a time you choose", Tabler.Outline.Clock),
    ArriveBy("Arrive by", "Be there by a time you choose", Tabler.Outline.Flag2),
    LastPossible("Last possible", "The last service tonight", Tabler.Outline.Moon),
}

internal val SelectDemo = ComponentDemo(
    slug = "select",
    name = "Select",
    summary = "Use a Select when there are more than four or five options, or no room to show them.",
    knobs = listOf(
        fieldVariant,
        optionLook,
        fieldChosen,
        selectLabel,
        menuPlaceholder,
        fieldSupporting,
        fieldError,
        fieldIcon,
        optionOff,
        offerOther,
        otherAnswer,
        otherName,
        otherHint,
        fieldEnabled,
    ),
    needs = mapOf(
        menuPlaceholder.needs(fieldChosen, false),
        otherAnswer.needs(offerOther, true),
        otherName.needs(offerOther, true),
        otherHint.needs(offerOther, true),
    ),
    tall = true,
    code = {
        val look = this[optionLook]
        val start = if (this[fieldChosen]) "Departure.DepartAt" else "null"
        Sample(
            "Select",
            *listOfNotNull(
                "value = departure",
                "options = Departure.entries",
                "onValueChange = { departure = it }",
                "optionLabel = { it.label }",
                "optionIcon = { it.icon }".takeIf { look == SelectLook.Icons },
                "optionEnabled = { it != Departure.LastPossible }".takeIf { this[optionOff] },
                "leadingIcon = Tabler.Outline.Clock".takeIf { this[fieldIcon] },
                "valueContent = { DepartureLine(it) }".takeIf { look == SelectLook.Content },
                "optionContent = { DepartureRow(it) }".takeIf { look == SelectLook.Content },
            ).plus(otherArguments()).toTypedArray(),
            before = listOfNotNull(
                "var departure by remember { mutableStateOf<Departure?>($start) }",
                otherState(),
            ).joinToString("\n"),
            without = withoutOther(),
        )
    },
) {
    val chosen = this[fieldChosen]
    val answer = this[otherAnswer]
    var departure by remember(chosen) { mutableStateOf(Departure.DepartAt.takeIf { chosen }) }
    var other by remember(answer) { mutableStateOf(answer.ifEmpty { null }) }
    val look = this[optionLook]
    val label = words(selectLabel)
    val placeholder = this[menuPlaceholder]
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val unavailable = this[optionOff]
    val offer = this[offerOther]
    val otherLabel = this[otherName]
    val otherPlaceholder = this[otherHint]
    val variant = this[fieldVariant]
    val enabled = this[fieldEnabled]
    Box(FieldWidth.height(MenuRoom)) {
        Select(
            value = departure,
            options = Departure.entries,
            onValueChange = { departure = it },
            label = label,
            placeholder = placeholder,
            optionLabel = { it.label },
            optionIcon = if (look == SelectLook.Icons) ({ it.icon }) else null,
            optionEnabled = { !unavailable || it != Departure.LastPossible },
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Clock else null,
            variant = variant,
            otherText = other,
            onOtherTextChange = if (offer) ({ other = it }) else null,
            otherLabel = otherLabel,
            otherPlaceholder = otherPlaceholder,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            // An icon, its label, and a line under the label in the menu, with
            // the field keeping to the icon and the label so it stands as tall
            // as the fields beside it.
            valueContent = if (look == SelectLook.Content) ({ option -> DepartureLine(option) }) else null,
            optionContent = if (look == SelectLook.Content) ({ option -> DepartureRow(option) }) else null,
        )
    }
}

/** A departure in the field: its icon and its label. */
@Composable
private fun RowContentScope.DepartureLine(departure: Departure) {
    +departure.icon
    +departure.label
}

/** A departure in the menu: its icon, its label, and what it means under that. */
@Composable
private fun RowContentScope.DepartureRow(departure: Departure) {
    +departure.icon
    Column {
        Text(departure.label)
        Text(departure.detail, style = Theme.typography.bodySmall, colour = Theme.colours.contentMuted)
    }
}

// --- WheelSelect ----------------------------------------------------------

private val wheelLabel = Knob.Words("Label", "Remind me before", param = "label")

/** How many rows the open wheel shows. Odd, so one of them is the middle. */
private val wheelRows = Knob.Count("Visible items", 5, 3..7, param = "visibleItems", step = 2)

/** A wheel that wraps round, as hours and months do. */
private val wheelInfinite = Knob.Flag("Wraps round", param = "infinite")

/** Whether a drag on the closed field turns the wheel, or only a tap opens it. */
private val wheelDrag = Knob.Flag("Drag to pick", initial = true, param = "dragToPick")

internal val WheelSelectDemo = ComponentDemo(
    slug = "wheel-select",
    name = "WheelSelect",
    summary = "Use a WheelSelect for values in order, such as a number of passengers or a duration, where people usually move only a few steps.",
    knobs = listOf(
        fieldVariant,
        wheelDrag,
        wheelInfinite,
        wheelRows,
        wheelLabel,
        fieldSupporting,
        fieldError,
        fieldIcon,
        fieldEnabled,
    ),
    tall = true,
    code = {
        Sample(
            "WheelSelect",
            *listOfNotNull(
                "value = minutes",
                "options = (0..55 step 5).toList()",
                "onValueChange = { minutes = it }",
                "optionLabel = { \"\$it min\" }",
                "leadingIcon = Tabler.Outline.Clock".takeIf { this[fieldIcon] },
            ).toTypedArray(),
            before = "var minutes by remember { mutableStateOf(15) }",
        )
    },
) {
    var minutes by remember { mutableStateOf(15) }
    val label = words(wheelLabel)
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val rows = this[wheelRows]
    val drag = this[wheelDrag]
    val infinite = this[wheelInfinite]
    val variant = this[fieldVariant]
    val enabled = this[fieldEnabled]
    // Centred, so the wheel has room to open either side of the field; see
    // `MenuRoom` for why the card keeps that room whether it is open or not.
    Box(FieldWidth.height(MenuRoom), contentAlignment = Alignment.Center) {
        WheelSelect(
            value = minutes,
            options = (0..55 step 5).toList(),
            onValueChange = { minutes = it },
            label = label,
            optionLabel = { "$it min" },
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Clock else null,
            visibleItems = rows,
            dragToPick = drag,
            infinite = infinite,
            variant = variant,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// --- MultiSelect ----------------------------------------------------------

private enum class Mode(val label: String, val icon: ImageVector? = null) {
    Bus("Bus", Tabler.Outline.Bus),
    Train("Train", Tabler.Outline.Train),
    Ferry("Ferry"),
    Walk("Walking", Tabler.Outline.Walk),
    Bike("Cycling"),
}

private val multiLabel = Knob.Words("Label", "Include", param = "label")
private val multiIcons = Knob.Flag("Option icons", initial = true)

internal val MultiSelectDemo = ComponentDemo(
    slug = "multi-select",
    name = "MultiSelect",
    summary = "Use a MultiSelect when people can choose more than one option and there's no room to show them all.",
    knobs = listOf(
        fieldVariant,
        multiIcons,
        fieldChosen,
        multiLabel,
        menuPlaceholder,
        fieldSupporting,
        fieldError,
        fieldIcon,
        optionOff,
        offerOther,
        otherAnswer,
        otherName,
        otherHint,
        fieldEnabled,
    ),
    needs = mapOf(
        menuPlaceholder.needs(fieldChosen, false),
        otherAnswer.needs(offerOther, true),
        otherName.needs(offerOther, true),
        otherHint.needs(offerOther, true),
    ),
    tall = true,
    code = {
        val start = if (this[fieldChosen]) "setOf(Mode.Bus, Mode.Train)" else "emptySet<Mode>()"
        Sample(
            "MultiSelect",
            *listOfNotNull(
                "value = modes",
                "options = Mode.entries",
                "onValueChange = { modes = it }",
                "optionLabel = { it.label }",
                "optionIcon = { it.icon }".takeIf { this[multiIcons] },
                "optionEnabled = { it != Mode.Bike }".takeIf { this[optionOff] },
                "leadingIcon = Tabler.Outline.Bus".takeIf { this[fieldIcon] },
            ).plus(otherArguments()).toTypedArray(),
            before = listOfNotNull(
                "var modes by remember { mutableStateOf($start) }",
                otherState(),
            ).joinToString("\n"),
            without = withoutOther(),
        )
    },
) {
    val chosen = this[fieldChosen]
    val answer = this[otherAnswer]
    var modes by remember(chosen) { mutableStateOf(if (chosen) setOf(Mode.Bus, Mode.Train) else emptySet()) }
    var other by remember(answer) { mutableStateOf(answer.ifEmpty { null }) }
    val icons = this[multiIcons]
    val label = words(multiLabel)
    val placeholder = this[menuPlaceholder]
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val unavailable = this[optionOff]
    val offer = this[offerOther]
    val otherLabel = this[otherName]
    val otherPlaceholder = this[otherHint]
    val variant = this[fieldVariant]
    val enabled = this[fieldEnabled]
    Box(FieldWidth.height(MenuRoom)) {
        MultiSelect(
            value = modes,
            options = Mode.entries,
            onValueChange = { modes = it },
            label = label,
            placeholder = placeholder,
            optionLabel = { it.label },
            optionIcon = if (icons) ({ it.icon }) else null,
            optionEnabled = { !unavailable || it != Mode.Bike },
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Bus else null,
            variant = variant,
            otherText = other,
            onOtherTextChange = if (offer) ({ other = it }) else null,
            otherLabel = otherLabel,
            otherPlaceholder = otherPlaceholder,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// --- Combobox -------------------------------------------------------------

private val operators = listOf(
    "Transperth", "Transwa", "Public Transport Authority", "Swan Transit",
    "Path Transit", "Transdev", "Airport Connect",
)

private val comboLabel = Knob.Words("Label", "Operator", param = "label")

/** Type something no operator is called to see it. */
private val comboEmpty = Knob.Words("Nothing found", "No matches", param = "emptyLabel", default = "No matches")

internal val ComboboxDemo = ComponentDemo(
    slug = "combobox",
    name = "Combobox",
    summary = "Use a Combobox when a list is too long to read through, such as every station on a network.",
    knobs = listOf(
        fieldVariant,
        optionLook,
        fieldChosen,
        comboLabel,
        menuPlaceholder,
        comboEmpty,
        fieldSupporting,
        fieldError,
        fieldIcon,
        fieldEnabled,
    ),
    needs = mapOf(
        menuPlaceholder.needs(fieldChosen, false),
    ),
    tall = true,
    code = {
        val look = this[optionLook]
        val start = if (this[fieldChosen]) "\"Transperth\"" else "null"
        Sample(
            "Combobox",
            *listOfNotNull(
                "value = operator",
                "options = operators",
                "onValueChange = { operator = it }",
                "optionIcon = { Tabler.Outline.Bus }".takeIf { look == SelectLook.Icons },
                "leadingIcon = Tabler.Outline.Train".takeIf { this[fieldIcon] },
                """
                    optionContent = { name ->
                        Avatar(name = name, size = AvatarSize.XSmall)
                        +name
                    }
                """.takeIf { look == SelectLook.Content },
            ).toTypedArray(),
            before = "var operator by remember { mutableStateOf<String?>($start) }",
        )
    },
) {
    val chosen = this[fieldChosen]
    var operator by remember(chosen) { mutableStateOf("Transperth".takeIf { chosen }) }
    val look = this[optionLook]
    val label = words(comboLabel)
    val placeholder = this[menuPlaceholder]
    val empty = this[comboEmpty]
    val supporting = words(fieldSupporting)
    val error = words(fieldError)
    val icon = this[fieldIcon]
    val variant = this[fieldVariant]
    val enabled = this[fieldEnabled]
    Box(FieldWidth.height(MenuRoom)) {
        Combobox(
            value = operator,
            options = operators,
            onValueChange = { operator = it },
            label = label,
            placeholder = placeholder,
            optionIcon = if (look == SelectLook.Icons) ({ Tabler.Outline.Bus }) else null,
            emptyLabel = empty,
            supporting = supporting,
            errorMessage = error,
            leadingIcon = if (icon) Tabler.Outline.Train else null,
            variant = variant,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            // Each operator beside its initials; what is typed is still
            // matched against the name.
            optionContent = if (look == SelectLook.Content) {
                { name ->
                    Avatar(name = name, size = AvatarSize.XSmall)
                    +name
                }
            } else {
                null
            },
        )
    }
}

// --- rememberImeChain -----------------------------------------------------

/** A third field, so the middle one has a Next of its own. */
private val chainNote = Knob.Flag("Third field")

internal val ImeChainDemo = ComponentDemo(
    slug = "remember-ime-chain",
    name = "rememberImeChain",
    summary = "Use rememberImeChain in a form with more than one field.",
    knobs = listOf(chainNote),
    code = {
        val note = this[chainNote]
        Sample(
            "Column",
            before = "val chain = rememberImeChain(\"from\", \"to\"${if (note) ", \"note\"" else ""}, onSubmit = { planTrip() })",
            body = listOfNotNull(
                "TextField(state = from, label = \"From\", imeChain = chain[\"from\"])",
                "TextField(state = to, label = \"To\", imeChain = chain[\"to\"])",
                "TextField(state = note, label = \"Note\", imeChain = chain[\"note\"])".takeIf { note },
            ).joinToString("\n"),
        )
    },
) {
    val from = rememberTextFieldState("Perth Underground")
    val to = rememberTextFieldState()
    val note = rememberTextFieldState()
    val third = this[chainNote]
    val ids = if (third) arrayOf("from", "to", "note") else arrayOf("from", "to")
    val chain = rememberImeChain(*ids, onSubmit = { echo("Planned the trip") })
    Column(FieldWidth, verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
        TextField(
            state = from,
            label = "From",
            imeChain = chain["from"],
            modifier = Modifier.fillMaxWidth(),
        )
        TextField(
            state = to,
            label = "To",
            placeholder = "Where to?",
            imeChain = chain["to"],
            modifier = Modifier.fillMaxWidth(),
        )
        if (third) {
            TextField(
                state = note,
                label = "Note",
                imeChain = chain["note"],
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            "Each field's action key says Next; the last one says Done.",
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

// In the documentation's order, which is what the gallery's list reads as.
internal val textEditingDemos = listOf(
    TextFieldDemo,
    TextAreaDemo,
    SearchFieldDemo,
    SpecialisedFieldsDemo,
    CodeInputDemo,
    FileFieldDemo,
    SelectDemo,
    WheelSelectDemo,
    MultiSelectDemo,
    ComboboxDemo,
    ImeChainDemo,
)
