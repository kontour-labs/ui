package io.kontour.ui.foundation

import androidx.compose.foundation.layout.LayoutScopeMarker
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.kontour.ui.theme.Theme

/**
 * The `+` vocabulary: what you can drop into a slot without writing a
 * composable.
 *
 * ```kotlin
 * Button(onClick = ::save) {
 *     +Tabler.Outline.Check
 *     +"Save"
 * }
 * ```
 *
 * Every slot in the library takes content, because a `String` cannot carry a
 * second colour, an inline tag, or whatever the design wants next — and a
 * component that takes a `String` grows a parallel slot beside it the first time
 * anyone needs one of those. A settings row had reached that point already: a
 * `value: String?` whose only job was to build a default for its `trailing`
 * slot.
 *
 * Slots cost brevity, which is why Material call sites run long. This is what
 * buys it back. The common case is one character; anything richer is a normal
 * composable in the same block, because a slot is a slot.
 *
 * Four types and no more — [String], [AnnotatedString], [ImageVector],
 * [Painter]. A fifth overload is the point at which the call site should be
 * writing a composable.
 *
 * An icon added with `+` is **decorative**: it takes no content description,
 * because the text beside it is the accessible name and a screen reader
 * announcing both says everything twice. For an icon that carries meaning of
 * its own, use [icon].
 *
 * Why the slot decides the style, and the rest of the vocabulary, are in
 * [Text and icons](https://docs.kontour.io/ui/compose/text-and-icons).
 */
@LayoutScopeMarker
@Stable
interface ContentScope {

    /** Text, in the slot's own style. */
    @Composable
    operator fun String.unaryPlus()

    /** Text that carries its own spans, merged over the slot's style. */
    @Composable
    operator fun AnnotatedString.unaryPlus()

    /** A decorative icon, tinted and sized by the slot. */
    @Composable
    operator fun ImageVector.unaryPlus()

    /** A decorative image, tinted and sized by the slot. */
    @Composable
    operator fun Painter.unaryPlus()

    /**
     * An icon that is the only thing saying what this is.
     *
     * The `+` form is deliberately decorative — see the class docs — so this is
     * the spelling for an icon with no text beside it. If you find yourself
     * reaching for it often, the component probably wants a real
     * `contentDescription` parameter instead.
     *
     * @param image The glyph to draw.
     * @param contentDescription What a screen reader says for it.
     */
    @Composable
    fun icon(image: ImageVector, contentDescription: String)
}

/**
 * A [ContentScope] whose content is laid out in a row, so `Modifier.weight` and
 * `Modifier.align` still mean what they always did.
 *
 * Extending the scope the lambda already had is the rule every shorthand in the
 * library follows — see [Text and icons](https://docs.kontour.io/ui/compose/text-and-icons). It is why adopting one
 * has never broken a call site: a button body written against `RowScope` is a
 * button body written against this.
 */
@LayoutScopeMarker
@Stable
interface RowContentScope : ContentScope, RowScope

/**
 * @param iconSize How large `+icon` draws.
 * @param maxLines Where `+"…"` stops. A row's label wraps to two lines and a
 *   chip's to none, and that is the slot's business rather than the call site's —
 *   the same reason the style is.
 * @param overflow What a truncated `+"…"` does at the cut.
 *
 * All three are carried on the scope rather than in composition locals because
 * they belong to the slot, and a slot knows its own at the point it builds one.
 */
internal open class ContentScopeImpl(
    private val iconSize: Dp,
    private val maxLines: Int = Int.MAX_VALUE,
    private val overflow: TextOverflow = TextOverflow.Clip,
    /**
     * Whether a `String` dropped in here is set in capitals.
     *
     * Carried on the scope for the same reason [maxLines] is: it belongs to the
     * slot. [contentScope] takes it from the theme because every one of its call
     * sites is the label of a control; [ContentSlot] does not, because its call
     * sites are titles, messages and list rows.
     *
     * Only the `String` overload. An [AnnotatedString] arrives carrying its own
     * spans, and recasing it means rebuilding those against shifted offsets —
     * for text a caller has already styled by hand.
     */
    private val uppercase: Boolean = false,
) : ContentScope {

    @Composable
    override operator fun String.unaryPlus() =
        Text(
            // In the reader's language's capitals: `i` is `İ` in Turkish.
            if (uppercase) Theme.formats.uppercase(this) else this,
            maxLines = maxLines,
            overflow = overflow,
        )

    @Composable
    override operator fun AnnotatedString.unaryPlus() =
        Text(this, maxLines = maxLines, overflow = overflow)

    @Composable
    override operator fun ImageVector.unaryPlus() =
        Icon(imageVector = this, contentDescription = null, size = iconSize)

    @Composable
    override operator fun Painter.unaryPlus() =
        Icon(painter = this, contentDescription = null, size = iconSize)

    @Composable
    override fun icon(image: ImageVector, contentDescription: String) =
        Icon(imageVector = image, contentDescription = contentDescription, size = iconSize)
}

internal open class RowContentScopeImpl(
    row: RowScope,
    iconSize: Dp,
    maxLines: Int = Int.MAX_VALUE,
    // An ellipsis wherever there is a limit, as [contentScope]'s. A chip builds
    // its scope here directly with a line, and was left clipping its label when
    // the slots took the ellipsis; found reading 0.5.4's docs against its code.
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    uppercase: Boolean = false,
) : ContentScopeImpl(iconSize, maxLines, overflow, uppercase), RowContentScope, RowScope by row

/**
 * Runs [content] as a row-shaped slot — the label of a control.
 *
 * The `Row` itself belongs to the caller — this only supplies the scope — so a
 * component keeps control of its own arrangement and padding.
 *
 * Every call site is a control whose text is a *label*: `Button`, the extended
 * FAB, `Tag`, the three `Chip` variants and a `TabBar` tab. That is why this is
 * where [io.kontour.ui.theme.ComponentDefaults.uppercaseLabels] is read and [ContentSlot] is not —
 * the split between the two helpers already falls exactly on the line between a
 * label and a piece of prose, so the flag needs no list of its own. It is also
 * why a label is never part of a text selection, and prose in a [ContentSlot]
 * can be.
 */
@Composable
internal fun RowScope.contentScope(
    iconSize: Dp = Theme.sizing.iconMedium,
    maxLines: Int = Int.MAX_VALUE,
    // An ellipsis wherever there is a limit, as [ContentSlot]'s.
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    content: @Composable RowContentScope.() -> Unit
) {
    // A label is pressed, not read: a drag across a paragraph in a
    // `SelectableText` should pick up the paragraph and not the button in it.
    DisableSelection {
        RowContentScopeImpl(
            this,
            iconSize,
            maxLines,
            overflow,
            uppercase = Theme.componentDefaults.uppercaseLabels,
        ).content()
    }
}

/** Runs [content] as a slot with no layout of its own. */
@Composable
internal fun ContentSlot(
    iconSize: Dp = Theme.sizing.iconMedium,
    maxLines: Int = Int.MAX_VALUE,
    // An ellipsis wherever there is a limit. It was `Clip` whatever the limit,
    // so a list row's two lines, a top bar's title and every other slot with a
    // limit cut what did not fit at a line's end with nothing to say there was
    // more, and at 200% that was most of a label. Found in the November 2026
    // audit by `LargeTypeSweepTest`.
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    content: @Composable ContentScope.() -> Unit
) {
    ContentScopeImpl(iconSize, maxLines, overflow).content()
}
