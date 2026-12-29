package io.kontour.ui.nav

import androidx.compose.foundation.layout.widthIn
import io.kontour.ui.theme.clipProxy
import io.kontour.ui.a11y.contrastEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.a11y.minimumTouchTarget
import io.kontour.ui.a11y.optionalBorder
import io.kontour.ui.a11y.selectionEdge
import io.kontour.ui.components.action.Button
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.text.TextField
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.focusRing
import io.kontour.ui.input.pointerCursor
import io.kontour.ui.interaction.kontourIndication
import io.kontour.ui.overlay.Popover
import io.kontour.ui.theme.Theme

/**
 * Moves between numbered pages of results.
 *
 * ```kotlin
 * Pagination(value = page, pageCount = totalPages, onValueChange = { page = it })
 * ```
 *
 * For a table or a result set the user needs to move *around* — jumping to page
 * seven and back to page two. Where the user only ever wants more of the same
 * list, use [io.kontour.ui.components.list.LoadMore]: pagination makes people
 * navigate a list they were reading.
 *
 * Long ranges collapse to first, last, and a window around the current page, so
 * the control does not grow with the result set. Every number is a real button
 * with its own announcement, and the current one reports as selected rather than
 * relying on colour — colour alone would fail WCAG 1.4.1.
 *
 * ### [window] is a ceiling, not a promise
 *
 * A collapsed range still has a width, and on a phone it is bigger than it
 * looks: every button reserves `Theme.sizing.minTouchTarget`, which is 48dp on
 * Android against the 24 a desktop asks for. `« 1 … 19 20 21 … 40 »` needs
 * about 410dp on that arithmetic and a 360dp phone offers roughly 310 — so it
 * ran off the right-hand edge, where the numbers are neither visible nor
 * reachable, and it did so in a golden that had been looked at, because the JVM
 * renders those same buttons at 24dp and everything fit.
 *
 * So the window narrows to what there is room for, down to nothing, and then to
 * the first, the current and the last alone. Where there is
 * room — a desktop, a tablet, a horizontally scrolling parent that measures
 * this unbounded — [window] is honoured exactly as asked.
 *
 * ### The row keeps its width
 *
 * Whichever page is current, the row is as wide as on any other, so the arrows
 * stay where they are and can be pressed again and again. Near an end, where
 * there is one gap, more pages stand beside it; in the middle, where there are
 * two, they share the room. See [paginationSlots].
 *
 * @param value The page the reader is on, counted from 0.
 * @param pageCount How many pages there are. With one or none, nothing is
 *   drawn.
 * @param onValueChange Called with the page the reader goes to, counted from 0.
 * @param window How many pages to show either side of the current one, if they
 *   fit. Fewer are shown when they do not.
 * @param previousIcon The way back a page, `Theme.icons.chevronBack` by default,
 *   which points the way the reader's language runs.
 * @param nextIcon The way on a page, `Theme.icons.chevronForward` by default.
 * @param previousLabel What a screen reader calls the arrow back.
 * @param nextLabel What a screen reader calls the arrow on.
 * @param jumpLabel What a screen reader calls a gap that opens a field to type
 *   a page in.
 * @param jumpConfirmLabel The button beside that field.
 */
@Composable
fun Pagination(
    value: Int,
    pageCount: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** Whether any page can be chosen. Disabled, the row shows where it is and answers nothing. */
    enabled: Boolean = true,
    window: Int = 1,
    previousIcon: ImageVector = Theme.icons.chevronBack,
    nextIcon: ImageVector = Theme.icons.chevronForward,
    previousLabel: String = Theme.strings.previousPage,
    nextLabel: String = Theme.strings.nextPage,
    /**
     * Whether tapping an ellipsis opens a box to type a page number into.
     *
     * Off by default, because it changes what the ellipsis *is*: with this on it
     * is a control and gets a press, an outline when focused and a label a screen
     * reader will read out; with it off it is punctuation, announced as nothing.
     * Both are right, for different rows — a forty-page result set wants it, a
     * five-page one has no ellipsis to tap. Either way it takes the same room, so
     * turning it on does not move the row: see `JumpGap`.
     *
     * The gap is the only sensible place for it. It is the part of the row that
     * stands for the pages you cannot see, which is exactly the set you would be
     * typing a number to reach.
     */
    allowJump: Boolean = false,
    jumpLabel: String = Theme.strings.goToPage,
    jumpConfirmLabel: String = Theme.strings.goToPageConfirm,
) {
    if (pageCount <= 1) return

    var openGap by remember { mutableStateOf(-1) }

    BoxWithConstraints(modifier) {
        val button = maxOf(PageButtonSize, Theme.sizing.minTouchTarget)
        val spacing = Theme.spacing.xxs
        val fitted = widestWindowThatFits(
            available = maxWidth,
            requested = window,
            pageCount = pageCount,
            button = button,
            // An `IconButton`, which is wider than a page's square. Counted as
            // one, the last arrow was squashed where a row only just fitted.
            arrow = maxOf(Theme.sizing.controlHeightMedium, Theme.sizing.minTouchTarget),
            ellipsis = GapWidth,
            gap = spacing,
        )
        val compact = fitted == CompactWindow
        val slots = if (compact) compactPaginationSlots(value, pageCount) else paginationSlots(value, pageCount, fitted)
        // The same whether a gap can be tapped or not: see `JumpGap`.
        val gapWidth = paginationGapWidth(slots.count { it == PaginationSlot.Gap }, compact, button, spacing)

        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                icon = previousIcon,
                contentDescription = previousLabel,
                onClick = { onValueChange(value - 1) },
                enabled = enabled && value > 0,
            )

            // Which gap has its box open, by position in the row. A single
            // boolean would open both of them: a long row has an ellipsis at each
            // end and they are different controls.
            var gapOrdinal = -1
            for (slot in slots) {
                when (slot) {
                    is PaginationSlot.Page -> PageButton(
                        number = slot.index,
                        selected = slot.index == value,
                        enabled = enabled,
                        onClick = { onValueChange(slot.index) },
                    )

                    PaginationSlot.Gap -> if (allowJump && enabled) {
                        gapOrdinal++
                        // Into a `val` before the callback closes over it.
                        //
                        // Kotlin captures a `var` by reference, so the two
                        // `onOpenChange` lambdas both read `gapOrdinal` at the
                        // moment they are *invoked* — long after the loop has
                        // run to its end and left the variable at the last
                        // gap's index. Clicking either ellipsis therefore set
                        // `openGap` to 1, and the popover opened on the second
                        // one. `open` was right all along, because that is read
                        // during the loop.
                        val ordinal = gapOrdinal
                        JumpGap(
                            open = openGap == ordinal,
                            onOpenChange = { open -> openGap = if (open) ordinal else -1 },
                            width = gapWidth,
                            pageCount = pageCount,
                            onValueChange = onValueChange,
                            label = jumpLabel,
                            confirmLabel = jumpConfirmLabel,
                        )
                    } else {
                        // The same room as a gap that can be tapped, so turning
                        // `allowJump` on moves nothing.
                        Box(Modifier.sizeIn(minWidth = gapWidth), contentAlignment = Alignment.Center) {
                            Text(
                                text = "…",
                                modifier = Modifier
                                    // Announcing "ellipsis" between two page numbers
                                    // tells a screen-reader user nothing they can act
                                    // on. When it *is* a control, `JumpGap` labels it.
                                    .clearAndSetSemantics { },
                                style = Theme.typography.bodyMedium,
                                // With the pages either side of it: it stayed
                                // `contentSubtle` on a disabled row, darker
                                // than the grey numbers it stood between.
                                colour = if (enabled) Theme.colours.contentSubtle else Theme.colours.contentDisabled,
                            )
                        }
                    }
                }
            }

            IconButton(
                icon = nextIcon,
                contentDescription = nextLabel,
                onClick = { onValueChange(value + 1) },
                enabled = enabled && value < pageCount - 1,
            )
        }
    }
}

/**
 * An ellipsis you can tap to type a page number into.
 *
 * The pages it stands for are exactly the ones you cannot reach by tapping, so
 * it is the one part of the row where a number is worth typing.
 *
 * **As wide as the ellipsis it replaces**, [width], and as tall as a page
 * button's square. It used to reserve a whole touch target — 44dp on iOS and the
 * web, 48 on Android, round a 12dp glyph — and turning `allowJump` on spread the
 * row out: *"it suddenly becomes very expanded and spread out"*, with fewer pages
 * left room on a phone. 24dp is the pointer minimum WCAG asks of a target, and a
 * finger that lands just beside it still reaches it: touch hit-testing extends a
 * small target to the platform's minimum wherever no other control is hit.
 *
 * Typed one-based, because that is what the row shows and what
 * `contentDescription` announces — "Page 1" for index zero. Clamped rather than
 * rejected: somebody typing 99 into a forty-page set means the end, and an error
 * message for that is a lecture.
 */
@Composable
private fun JumpGap(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    width: Dp,
    pageCount: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    confirmLabel: String,
) {
    val typed = rememberTextFieldState()
    val interactions = remember { MutableInteractionSource() }
    val shape = Theme.shapes.control
    val formats = Theme.formats

    fun commit() {
        // In the reader's digits or Western ones: `١٢` and `12` are both page twelve.
        formats.parseDecimal(typed.text.toString())?.takeIf { it >= 1.0 && it % 1.0 == 0.0 }?.toInt()?.let { page ->
            onValueChange((page - 1).coerceIn(0, pageCount - 1))
        }
        typed.clearText()
        onOpenChange(false)
    }

    Box {
        Box(
            modifier = Modifier
                .semantics(mergeDescendants = true) { contentDescription = label }
                .focusRing(interactions, shape)
                .sizeIn(minWidth = width, minHeight = PageButtonSize)
                .clip(shape.clipProxy())
                .pointerCursor()
                .clickable(interactionSource = interactions, indication = kontourIndication(shape)) {
                    onOpenChange(!open)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "…",
                style = Theme.typography.bodyMedium,
                colour = Theme.colours.contentSubtle,
            )
        }

        Popover(visible = open, onDismissRequest = { onOpenChange(false) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    state = typed,
                    label = null,
                    // In the reader's digits, as the field reads them back, and
                    // a field that grows for them: Western digits in a fixed
                    // 96dp until the November 2026 audit, which cut the hint at
                    // twice the type.
                    placeholder = "${formats.integer(1)}\u2013${formats.integer(pageCount)}",
                    modifier = Modifier.widthIn(min = JumpFieldWidth),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go,
                    onKeyboardAction = { commit() },
                )
                Button(onClick = { commit() }, size = ButtonSize.Small) { +confirmLabel }
            }
        }
    }
}

/** Wide enough for four digits and the range hint behind them. */
private val JumpFieldWidth: Dp = 96.dp

/**
 * The largest window from [requested] down to zero whose row fits [available], or
 * [CompactWindow] where none does.
 *
 * Arithmetic rather than a measure pass, because the row's width is a sum of
 * known parts: every page and arrow is a [button] square, every gap is an
 * [ellipsis] wide, and there is a [gap] between each pair.
 * The estimate is deliberately a little generous — erring towards a narrower
 * window costs one page number, while erring the other way puts the last page
 * off the edge of the screen, which is the failure this exists to stop.
 *
 * [available] is `Dp.Infinity` inside a horizontally scrolling parent, which is
 * the right answer there: nothing is being clipped, so nothing needs dropping.
 */
internal fun widestWindowThatFits(
    available: Dp,
    requested: Int,
    pageCount: Int,
    button: Dp,
    arrow: Dp,
    ellipsis: Dp,
    gap: Dp,
): Int {
    for (window in requested downTo 0) {
        // The same whichever page it is on: see `paginationGapWidth`.
        val slots = minOf(pageCount, 2 * window + 5)
        val pages = if (pageCount > slots) button * (slots - 1) + ellipsis else button * slots
        // The slot count does not know about the two arrows.
        if (pages + arrow * 2 + gap * (slots + 1) <= available) return window
    }
    return CompactWindow
}

@Composable
private fun PageButton(number: Int, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colours = Theme.colours
    val formats = Theme.formats
    val label = Theme.strings.pageNumber(formats.quantity(number + 1))
    val interactions = remember { MutableInteractionSource() }
    val shape = Theme.shapes.control

    Box(
        modifier = Modifier
            .semantics(mergeDescendants = true) {
                contentDescription = label
            }
            .minimumTouchTarget()
            .focusRing(interactions, shape)
            .sizeIn(minWidth = PageButtonSize, minHeight = PageButtonSize)
            .clip(shape.clipProxy())
            // Disabled, the current page on the sunken ground rather than the
            // accent's: a disabled row kept its one coloured disc. Found in the
            // November 2026 audit by `DisabledQuietnessTest`, once the contract
            // suite took the row in.
            .background(
                when {
                    !selected -> androidx.compose.ui.graphics.Color.Transparent
                    enabled -> colours.accent.container
                    else -> colours.surfaceSunken
                },
                shape,
            )
            // At the enhanced tier every page is a button you can see the edge
            // of, as a ghost button is; the current one's edge is the accent.
            .optionalBorder(if (selected && enabled) selectionEdge() else contrastEdge(), shape)
            .pointerCursor(enabled = enabled)
            .selectable(
                selected = selected,
                enabled = enabled,
                interactionSource = interactions,
                // A page number is a small button and nothing else answers the tap.
                indication = kontourIndication(
                    shape,
                    io.kontour.ui.components.action.ButtonDefaults.SmallPressScale,
                ),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formats.integer(number + 1),
            style = Theme.typography.bodyMedium,
            colour = when {
                !enabled -> colours.contentDisabled
                selected -> colours.accent.onContainer
                else -> colours.contentMuted
            },
        )
    }
}

/** The visible square of a page number, before any touch target around it. */
private val PageButtonSize = 36.dp

/** The least a gap takes, tappable or not: the pointer minimum a target may be. */
private val GapWidth = 24.dp

/** What goes in one position of a [Pagination] row. */
@Immutable
sealed interface PaginationSlot {
    /**
     * A page's number.
     *
     * @property index Which page, counted from 0.
     */
    data class Page(val index: Int) : PaginationSlot

    /** Pages left out, drawn as an ellipsis. */
    data object Gap : PaginationSlot
}

/**
 * Which page numbers to show for a range of [pageCount], centred on [page].
 *
 * Pure, and tested, because this is fiddly in exactly the way that produces a
 * control which is right in the middle of a range and wrong at both ends — and
 * "page 1 of 40" is the first thing anyone sees.
 *
 * Always shows the first and last page, plus [window] either side of the
 * current, with a gap where numbers were dropped.
 *
 * - **A range that already fits is shown whole**: the collapsed form is
 *   `2 × window + 5` slots, so anything no longer than that is listed in full.
 * - **A collapsed range is that many slots on every page of it.** Near an end
 *   there is one gap rather than two, and the pages beside that end fill the
 *   places the other would have had: "1 2 3 4 5 … 40", then "1 … 4 5 6 … 40".
 *   It was "1 2 … 40" on the first page and grew as you went in, so the arrow
 *   being pressed moved out from under the finger pressing it.
 * - **A gap never stands for a single page**, which would take less room itself.
 *
 * @param page The page the reader is on, counted from 0.
 * @param pageCount How many pages there are.
 * @param window How many pages to show on each side of the current one.
 */
fun paginationSlots(page: Int, pageCount: Int, window: Int = 1): List<PaginationSlot> {
    if (pageCount <= 0) return emptyList()
    if (pageCount <= 2 * window + 5) return List(pageCount) { PaginationSlot.Page(it) }

    val last = pageCount - 1
    // As many beside an end as reach from it past the window of the last page
    // that has no gap on that side.
    val beside = 2 * window + 3
    return when {
        page < window + 3 -> pages(0 until beside) + PaginationSlot.Gap + PaginationSlot.Page(last)
        page > last - window - 3 -> pages(0..0) + PaginationSlot.Gap + pages(pageCount - beside..last)
        else -> pages(0..0) + PaginationSlot.Gap + pages(page - window..page + window) + PaginationSlot.Gap + PaginationSlot.Page(last)
    }
}

private fun pages(range: IntRange): List<PaginationSlot> = range.map { PaginationSlot.Page(it) }

/** What [widestWindowThatFits] answers where not even a window of none does: see [compactPaginationSlots]. */
internal const val CompactWindow: Int = -1

/**
 * The least a row can be, for a phone whose touch targets leave no room for a
 * window of none: three pages, which are the first, the current and the last.
 * Four are listed, being no wider than three and a gap.
 */
internal fun compactPaginationSlots(page: Int, pageCount: Int): List<PaginationSlot> {
    if (pageCount <= 4) return pages(0 until pageCount)
    val last = pageCount - 1
    return when {
        page <= 1 -> pages(0..1) + PaginationSlot.Gap + PaginationSlot.Page(last)
        page >= last - 1 -> pages(0..0) + PaginationSlot.Gap + pages(last - 1..last)
        else -> pages(0..0) + PaginationSlot.Gap + PaginationSlot.Page(page) + PaginationSlot.Gap + PaginationSlot.Page(last)
    }
}

/**
 * How wide each gap of a row is, so that the row is as wide with two as with one.
 *
 * With two gaps there is one page fewer, so between them they have that page's
 * [button] and the one gap's room. In a compact row there are as many pages
 * either way, so a lone gap has both gaps' room and the [spacing] between.
 */
internal fun paginationGapWidth(gaps: Int, compact: Boolean, button: Dp, spacing: Dp): Dp = when {
    compact -> if (gaps == 1) GapWidth * 2 + spacing else GapWidth
    gaps == 2 -> (button + GapWidth) / 2
    else -> GapWidth
}
