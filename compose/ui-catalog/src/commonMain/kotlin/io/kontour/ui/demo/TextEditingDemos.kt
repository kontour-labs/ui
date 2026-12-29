package io.kontour.ui.demo

import io.kontour.ui.files.PickedFile
import io.kontour.ui.files.FileTypes
import io.kontour.ui.files.FileChooser
import io.kontour.ui.files.LocalFileChooser
import io.kontour.ui.files.rememberPlatformFileChooser
import io.kontour.ui.components.text.FileField
import io.kontour.ui.components.text.PhoneFormat
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import io.kontour.icons.tabler.outline.MapPin
import io.kontour.icons.tabler.outline.Moon
import io.kontour.icons.tabler.outline.Search
import io.kontour.icons.tabler.outline.Train
import io.kontour.icons.tabler.outline.Walk
import io.kontour.icons.tabler.outline.X
import io.kontour.ui.components.display.Avatar
import io.kontour.ui.components.display.AvatarSize
import io.kontour.ui.components.text.Combobox
import io.kontour.ui.components.text.EmailField
import io.kontour.ui.components.text.MultiSelect
import io.kontour.ui.components.text.NumberField
import io.kontour.ui.components.text.PasswordField
import io.kontour.ui.components.text.PhoneField
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.components.text.SecretField
import io.kontour.ui.components.text.Select
import io.kontour.ui.components.text.WheelSelect
import io.kontour.ui.components.text.TextArea
import io.kontour.ui.components.text.TextField
import io.kontour.ui.components.text.TextFieldVariant
import io.kontour.ui.components.text.rememberImeChain
import io.kontour.ui.foundation.RowContentScope
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.Theme

private val fieldVariant =
    Knob.Choice("Variant", TextFieldVariant.entries.toList(), TextFieldVariant.Outlined)
private val fieldError = Knob.Flag("Error")

/**
 * Selectable and focusable, but not editable — which is the difference from
 * `enabled = false` and the reason both exist.
 *
 * A confirmed booking's origin is a value the user should be able to select and
 * copy and cannot change; disabling the field would grey it out and take it out
 * of the focus order, saying "this is unavailable" about something that is
 * simply settled.
 */
private val fieldReadOnly = Knob.Flag("Read-only")
private val fieldEnabled = Knob.Flag("Enabled", initial = true)


internal val TextFieldDemo = ComponentDemo(
    slug = "text-field",
    name = "TextField",
    summary = "Use a TextField to ask for one line of text.",
    knobs = listOf(fieldVariant, fieldError, fieldReadOnly, fieldEnabled),
) {
    val state = rememberTextFieldState("Perth Station")
    TextField(
        state = state,
        label = "Destination",
        placeholder = "Station, stop or address",
        leadingIcon = Tabler.Outline.MapPin,
        variant = this[fieldVariant],
        errorMessage = "That stop is not on this network".takeIf { this[fieldError] },
        readOnly = this[fieldReadOnly],
        enabled = this[fieldEnabled],
        modifier = Modifier.fillMaxWidth(),
    )
}

internal val SearchFieldDemo = ComponentDemo(
    slug = "search-field",
    name = "SearchField",
    summary = "Use a SearchField to filter a list or search as someone types.",
) {
    // The clear button only appears once there is something to clear, which is
    // the behaviour worth showing — so this starts with text in it.
    val state = rememberTextFieldState("Elizabeth Quay")
    SearchField(
        state = state,
        searchIcon = Tabler.Outline.Search,
        clearIcon = Tabler.Outline.X,
        placeholder = "Search stops and routes",
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * The mono face, and a keyboard that leaves what is typed alone. It swaps the
 * prose for a snippet, since the difference is the columns lining up and the
 * 0 that is not an O.
 */
private val areaCode = Knob.Flag("Code")

internal val TextAreaDemo = ComponentDemo(
    slug = "text-area",
    name = "TextArea",
    summary = "Use a TextArea for a note, a description or anything else that takes more than one line.",
    knobs = listOf(areaCode)) {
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
        label = if (code) "Feed override" else "What went wrong?",
        // Clear the text to see it: at the top, where the first line goes.
        placeholder = if (code) "key = value" else "Which service, where, and when",
        lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 6),
        code = code,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val fileMultiple = Knob.Flag("Several files")

/** Images only: what the picker offers, and what a pick is checked against. */
private val fileImages = Knob.Flag("Images only")

/** Starts filled, so the filled field can be seen without a picker. */
private val fileSamples = Knob.Flag("Start with files")
private val fileEnabled = Knob.Flag("Enabled", initial = true)

/** Files dragged in from outside the app land in it, where the platform allows. */
private val fileDrops = Knob.Flag("Takes drops", initial = true)

/**
 * The platform's own picker: a file dialog on a desktop, the document picker on
 * a phone, the page's file input in a browser. "Start with files" fills it with
 * made-up files, which are never read.
 */
internal val FileFieldDemo = ComponentDemo(
    slug = "file-field",
    name = "FileField",
    summary = "Use a FileField to ask for a file in a form.",
    knobs = listOf(fileMultiple, fileImages, fileSamples, fileEnabled, fileDrops),
) {
    val multiple = this[fileMultiple]
    val samples = this[fileSamples]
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
            label = if (multiple) "Photos" else "Timetable",
            supporting = if (this@ComponentDemo[fileImages]) "JPEG, PNG or HEIC" else "A PDF or a spreadsheet export",
            types = if (this@ComponentDemo[fileImages]) FileTypes.of("image/*") else FileTypes.Any,
            multiple = multiple,
            enabled = this@ComponentDemo[fileEnabled],
            acceptsDrops = this@ComponentDemo[fileDrops],
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A file for the demo to hold: a name and a size, and nothing in it. */
private fun sampleFile(name: String, size: Long) = PickedFile(name, size, null) { ByteArray(0) }

/** A decimal point, for a walking speed rather than a passenger count. */
private val numberDecimal = Knob.Flag("Decimals")

/** A leading minus, for a temperature or a balance rather than a distance. */
private val numberNegative = Knob.Flag("Negatives")
// Tells the platform's password manager to offer a *generated* password
// rather than a saved one, and turns off autocorrect and suggestions. Nothing
// about it is visible, which is exactly why it wants to be pressable: the
// difference is what the keyboard and the manager do.
private val passwordIsNew = Knob.Flag("Sign-up field")

/**
 * The character just typed shows for a moment before it becomes a dot, the way
 * a phone's own password fields do. Off masks every character as it arrives.
 */
private val passwordRevealLast = Knob.Flag("Show last typed", initial = true)

internal val SpecialisedFieldsDemo = ComponentDemo(
    slug = "password-field",
    name = "PasswordField",
    summary = "Use a PasswordField for a password.",
    knobs = listOf(numberDecimal, numberNegative, passwordIsNew, passwordRevealLast),
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
    ) {
        PasswordField(
            state = rememberTextFieldState("hunter2"),
            label = if (this@ComponentDemo[passwordIsNew]) "Choose a password" else "Password",
            newPassword = this@ComponentDemo[passwordIsNew],
            revealLastTyped = this@ComponentDemo[passwordRevealLast],
            revealIcon = Tabler.Outline.Eye,
            modifier = Modifier.fillMaxWidth(),
        )
        // Masked as a password is, and not one: no autofill, no "save
        // password", an ASCII keyboard and the mono face.
        SecretField(
            state = rememberTextFieldState("kt_live_51Hx7Qp"),
            label = "API key",
            revealLastTyped = this@ComponentDemo[passwordRevealLast],
            revealIcon = Tabler.Outline.Eye,
            modifier = Modifier.fillMaxWidth(),
        )
        EmailField(
            state = rememberTextFieldState("aaron@kontour.io"),
            label = "Email",
            modifier = Modifier.fillMaxWidth(),
        )
        // An Australian app, so an Australian mobile's grouping. The field
        // guesses no country by default: a mask for the wrong one is worse
        // than none.
        PhoneField(
            state = rememberTextFieldState("0412345678"),
            label = "Mobile",
            supporting = "Masked for display; stored as digits",
            modifier = Modifier.fillMaxWidth(),
            format = PhoneFormat.AustralianMobile,
        )
        // The two knobs are the field: what it *will not* accept is the whole
        // of what a number field is, and both refusals are silent — a rejected
        // keystroke never reaches the state, so there is nothing to see except
        // by trying to type one.
        NumberField(
            state = rememberTextFieldState("42"),
            label = "Walk speed",
            supporting = if (this@ComponentDemo[numberDecimal]) {
                "A decimal point is allowed; other keystrokes never arrive"
            } else {
                "Non-numeric keystrokes never arrive"
            },
            allowDecimal = this@ComponentDemo[numberDecimal],
            allowNegative = this@ComponentDemo[numberNegative],
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private enum class Departure(val label: String, val detail: String, val icon: ImageVector) {
    DepartAt("Depart at", "Leave at a time you choose", Tabler.Outline.Clock),
    ArriveBy("Arrive by", "Be there by a time you choose", Tabler.Outline.Flag2),
    LastPossible("Last possible", "The last service tonight", Tabler.Outline.Moon),
}

private enum class Mode(val label: String) {
    Bus("Bus"), Train("Train"), Ferry("Ferry"), Walk("Walking"), Bike("Cycling")
}

/**
 * Room for the menu to open into.
 *
 * An open `Select` renders into the nearest `OverlayHost`, and on the site that
 * is the one at the root of the page — outside this card and taller than it. The
 * card would otherwise grow and shrink as the menu opens and closes, which moves
 * the prose underneath while somebody is reading it.
 */
private val MenuRoom = 300.dp

/** An "Other" at the end of the menu, with a box in the field to type the answer in. */
private val offerOther = Knob.Flag("Offer Other")

/**
 * Each option drawn rather than named: an icon, its label, and a line under the
 * label in the menu, with the field keeping to the icon and the label so it stands
 * as tall as the fields beside it.
 */
private val drawnOptions = Knob.Flag("Option content")

internal val SelectDemo = ComponentDemo(
    slug = "select",
    name = "Select",
    summary = "Use a Select when there are more than four or five options, or no room to show them.",
    knobs = listOf(fieldVariant, offerOther, drawnOptions)) {
    var departure by remember { mutableStateOf(Departure.DepartAt) }
    var other by remember { mutableStateOf<String?>(null) }
    val drawn = this[drawnOptions]
    Box(Modifier.fillMaxWidth().height(MenuRoom)) {
        Select(
            value = departure,
            options = Departure.entries,
            onValueChange = { departure = it },
            label = "When",
            optionLabel = { it.label },
            variant = this@ComponentDemo[fieldVariant],
            modifier = Modifier.fillMaxWidth(),
            otherText = other,
            onOtherTextChange = if (this@ComponentDemo[offerOther]) ({ other = it }) else null,
            valueContent = if (drawn) ({ option -> DepartureLine(option) }) else null,
            optionContent = if (drawn) ({ option -> DepartureRow(option) }) else null,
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

/** A wheel that wraps round, as hours and months do. */
private val wheelInfinite = Knob.Flag("Wraps round")

/** Whether a drag on the closed field turns the wheel, or only a tap opens it. */
private val wheelDrag = Knob.Flag("Drag to pick", initial = true)

internal val WheelSelectDemo = ComponentDemo(
    slug = "wheel-select",
    name = "WheelSelect",
    summary = "Use a WheelSelect for values in order, such as a number of passengers or a duration, where people usually move only a few steps.",
    knobs = listOf(wheelDrag, wheelInfinite, fieldVariant),
) {
    var minutes by remember { mutableStateOf(15) }
    // Centred, so the wheel has room to open either side of the field; see
    // `MenuRoom` for why the card keeps that room whether it is open or not.
    Box(Modifier.fillMaxWidth().height(MenuRoom), contentAlignment = Alignment.Center) {
        WheelSelect(
            value = minutes,
            options = (0..55 step 5).toList(),
            onValueChange = { minutes = it },
            label = "Remind me before",
            optionLabel = { "$it min" },
            dragToPick = this@ComponentDemo[wheelDrag],
            infinite = this@ComponentDemo[wheelInfinite],
            variant = this@ComponentDemo[fieldVariant],
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

internal val MultiSelectDemo = ComponentDemo(
    slug = "multi-select",
    name = "MultiSelect",
    summary = "Use a MultiSelect when people can choose more than one option and there's no room to show them all.",
    knobs = listOf(fieldVariant, offerOther)) {
    var modes by remember { mutableStateOf(setOf(Mode.Bus, Mode.Train)) }
    var other by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxWidth().height(MenuRoom)) {
        MultiSelect(
            value = modes,
            options = Mode.entries,
            onValueChange = { modes = it },
            label = "Include",
            optionLabel = { it.label },
            optionIcon = {
                when (it) {
                    Mode.Bus -> Tabler.Outline.Bus
                    Mode.Train -> Tabler.Outline.Train
                    Mode.Walk -> Tabler.Outline.Walk
                    else -> null
                }
            },
            variant = this@ComponentDemo[fieldVariant],
            modifier = Modifier.fillMaxWidth(),
            otherText = other,
            onOtherTextChange = if (this@ComponentDemo[offerOther]) ({ other = it }) else null,
        )
    }
}

private val operators = listOf(
    "Transperth", "Transwa", "Public Transport Authority", "Swan Transit",
    "Path Transit", "Transdev", "Airport Connect",
)

internal val ComboboxDemo = ComponentDemo(
    slug = "combobox",
    name = "Combobox",
    summary = "Use a Combobox when a list is too long to read through, such as every station on a network.",
    knobs = listOf(fieldVariant, drawnOptions)) {
    var operator by remember { mutableStateOf<String?>("Transperth") }
    Box(Modifier.fillMaxWidth().height(MenuRoom)) {
        Combobox(
            value = operator,
            options = operators,
            onValueChange = { operator = it },
            label = "Operator",
            supporting = "Type to narrow a long list",
            variant = this@ComponentDemo[fieldVariant],
            modifier = Modifier.fillMaxWidth(),
            // Each operator beside its initials; what is typed is still
            // matched against the name.
            optionContent = if (this@ComponentDemo[drawnOptions]) {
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

internal val ImeChainDemo = ComponentDemo(
    slug = "remember-ime-chain",
    name = "rememberImeChain",
    summary = "Use rememberImeChain in a form with more than one field.",
) {
    val from = rememberTextFieldState("Perth Underground")
    val to = rememberTextFieldState()
    val chain = rememberImeChain("from", "to")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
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
        Text(
            "The first field's action key says Next; the last one says Done.",
            style = Theme.typography.labelSmall,
            colour = Theme.colours.contentMuted,
        )
    }
}

internal val textEditingDemos = listOf(
    TextFieldDemo,
    SearchFieldDemo,
    TextAreaDemo,
    SpecialisedFieldsDemo,
    FileFieldDemo,
    SelectDemo,
    WheelSelectDemo,
    MultiSelectDemo,
    ComboboxDemo,
    ImeChainDemo,
)
