package io.kontour.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Check
import io.kontour.icons.tabler.outline.Copy
import io.kontour.ui.components.action.ButtonSize
import io.kontour.ui.components.action.IconButton
import io.kontour.ui.components.display.Callout
import io.kontour.ui.components.list.ScrollbarDefaults
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.Text
import androidx.compose.ui.unit.Dp
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.mono
import io.kontour.ui.theme.Tone
import kotlinx.coroutines.delay

/**
 * Which page is being drawn, for the links in it.
 *
 * A relative link means nothing without the page that wrote it: `../tokens.md`
 * is `tokens` from `components/button` and nothing at all from `tokens`. The
 * resolution happens inside `buildAnnotatedString`, five composables below the
 * one that knows the answer, and the same pattern the library uses for
 * `LocalWindowSizeClass` is the right one here for the same reason — the
 * alternative is a parameter threaded through five functions with no other use
 * for it.
 *
 * No default worth having, so it throws: a link resolved against the wrong page
 * fails quietly and sends the reader somewhere plausible and wrong, which is
 * worse than a stack trace in a test.
 */
val LocalDocPath = compositionLocalOf<String> { error("No LocalDocPath — a page must provide its own path") }

/**
 * A page's blocks, as items in the page's own lazy list.
 *
 * A `LazyListScope` extension rather than a composable, so the blocks are items
 * of the page's list rather than children of a `Column` inside it. That is the
 * only arrangement in which they are actually windowed: a `Column` nested in a
 * lazy list is one item, and one item composes whole.
 */
fun LazyListScope.prose(blocks: List<Block>, itemModifier: Modifier = Modifier) {
    items(blocks.size) { index ->
        Box(itemModifier) { Block(blocks[index]) }
    }
}

@Composable
private fun Block(block: Block) {
    when (block) {
        is Block.Heading -> Text(
            text = annotate(block.spans, heading = true),
            style = when (block.level) {
                1, 2 -> Theme.typography.headlineSmall
                3 -> Theme.typography.titleMedium
                else -> Theme.typography.titleSmall
            },
            modifier = Modifier.padding(top = Theme.spacing.md),
        )

        is Block.Paragraph -> Linkable(block.spans, Theme.typography.bodyMedium)

        // `Callout`, at its defaults, and this is the call site those defaults
        // were chosen for: markdown gives a blockquote no severity and nobody
        // to ask about an icon, so `Tone.Accent` and the tone's own mark
        // are what it gets.
        //
        // An earlier version of this branch drew its own rule out of a `Box`
        // with a background and a space in it, on the reasoning that an indent
        // alone reads as a paragraph that happens to start late. The reasoning
        // was right and the rule was not: three attempts at one all lost to the
        // container's corner. A tint, a border and a glyph set the aside apart
        // without needing to survive a radius.
        is Block.Quote -> Callout {
            // The tone's own content colour, not the page's. This used to pass
            // `Theme.colours.content`, which overrode the accent the container is
            // tinted with — so on this site the tint was the *only* signal the
            // callout carried, and it is where the reporter was looking at it.
            //
            // The style is still passed because `Linkable` requires one; it is
            // the same `bodySmall` the component now provides, so a caller that
            // forgot it would get the right thing anyway.
            Linkable(block.spans, Theme.typography.bodySmall, LocalContentColour.current)
        }

        is Block.Bullets -> Column(
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            block.items.forEachIndexed { index, item ->
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        text = if (block.ordered) "${index + 1}." else "·",
                        style = Theme.typography.bodyMedium,
                        colour = Theme.colours.contentMuted,
                        modifier = Modifier.width(Theme.spacing.lg),
                    )
                    Linkable(item, Theme.typography.bodyMedium)
                }
            }
        }

        is Block.Code -> CodeBlock(block)

        is Block.Table -> DocTable(block)

        Block.Rule -> HorizontalDivider()
    }
}

/**
 * A fenced block, scrolling sideways rather than wrapping.
 *
 * Wrapped Kotlin is Kotlin that has lost its indentation, and indentation is
 * most of how a nested builder reads. A scrollbar is the honest answer on a
 * narrow window — and until now this comment was the only place one existed.
 * The block scrolled with nothing to say that it did, so a line running past
 * the right edge looked like a line that had been cut off.
 */
@Composable
private fun CodeBlock(block: Block.Code) {
    val scroll = rememberScrollState()
    val shape = Theme.shapes.small
    Box(
        Modifier
            .fillMaxWidth()
            .background(Theme.colours.surfaceSunken, shape)
            // Along the block's foot, under everything in it. It draws nothing
            // when there is nothing to scroll, and nothing for a finger at rest
            // — both `Modifier.scrollbar`'s own rules rather than this page's —
            // so a short block is unchanged and a phone gets the whole width.
            .scrollbar(scroll, Orientation.Horizontal, cornerInset = ScrollbarDefaults.cornerInset(shape)),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(Theme.spacing.md)
                .horizontalScroll(scroll, flingBehavior = ScrollDefaults.flingBehavior())
        ) {
            Text(
                text = highlighted(block),
                style = Theme.typography.bodySmall.mono(),
                colour = Theme.colours.code.plain,
                softWrap = false,
            )
        }
        // Over the code's top-right corner rather than beside it: a column of
        // its own would take 40dp from every block for a button most readers
        // never press. A line long enough to run under it scrolls out.
        CopyButton(block.code, "Copy code", Modifier.align(Alignment.TopEnd).padding(Theme.spacing.xxs))
    }
}

/**
 * Copies [text], and says so with a tick for two seconds: the clipboard is
 * invisible, and a button that changes nothing reads as a button that failed.
 * For a code block and a line of code alike.
 */
@Composable
internal fun CopyButton(text: String, label: String, modifier: Modifier = Modifier) {
    var copied by remember(text) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }
    IconButton(
        onClick = {
            copyText(text)
            copied = true
        },
        icon = if (copied) Tabler.Outline.Check else Tabler.Outline.Copy,
        contentDescription = if (copied) "Copied" else label,
        size = ButtonSize.Small,
        modifier = modifier,
    )
}

/**
 * The block's code, coloured from the run-length map beside it.
 *
 * The decoder knows nothing about Kotlin — it reads a count, reads the letter
 * that count applies to, and paints that many characters. Everything about the
 * language was decided by `docs/checks/generate-doc-pages.py` at build time, which is
 * what keeps the promise that the bundle a reader downloads carries content
 * rather than a program for producing it.
 *
 * An empty map is the ordinary case for anything that is not Kotlin, and gives
 * back the plain string.
 *
 * Highlighting is decorative and the KDoc on [CodeColours] says so: the code
 * reads identically in one colour, and nothing here is the only way to know
 * anything. That is the reason the four colours are only ever checked against
 * the ground they sit on, and not against each other.
 */
@Composable
private fun highlighted(block: Block.Code): AnnotatedString {
    val colours = Theme.colours.code
    return remember(block, colours) {
        if (block.spans.isEmpty()) return@remember AnnotatedString(block.code)
        buildAnnotatedString {
            append(block.code)
            var at = 0
            var run = 0
            for (character in block.spans) {
                if (character.isDigit()) {
                    run = run * 10 + (character - '0')
                    continue
                }
                val end = minOf(at + run, block.code.length)
                if (end > at) {
                    val colour = when (character) {
                        'k' -> colours.keyword
                        's' -> colours.literal
                        'c' -> colours.comment
                        else -> colours.plain
                    }
                    addStyle(SpanStyle(color = colour), at, end)
                }
                at = end
                run = 0
            }
        }
    }
}

/**
 * The first row is the header, when it has any words in it.
 *
 * ### Weighted where the columns fit, scrolling where they do not
 *
 * Every column used to take `weight(1f)` with no floor, so on a 390dp phone a
 * three-column table became three 100dp columns of wrapped single words —
 * `button.md`'s variant table ran its first cell to six lines. Below the point
 * where the columns can hold a phrase, the table scrolls sideways instead.
 *
 * **Not always-scrolling**, which would be simpler and wrong: `horizontalScroll`
 * measures its children at *infinite* width, which silently turns every ceiling
 * above it into a fixed width. That is the trap `DeviceStrip`'s KDoc in
 * `ShowcaseLayout` documents at length, and it is why this asks
 * `BoxWithConstraints` first rather than reaching for the scroller by default.
 */
@Composable
private fun DocTable(block: Block.Table) {
    val columns = block.rows.maxOfOrNull { it.size } ?: return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fits = maxWidth >= MinColumnWidth * columns
        DocTableRows(
            block = block,
            columns = columns,
            modifier = if (fits) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.horizontalScroll(rememberScrollState(), flingBehavior = ScrollDefaults.flingBehavior())
            },
            columnWidth = if (fits) null else MinColumnWidth,
        )
    }
}

/** Narrower than this and a cell holds one word per line rather than a phrase. */
private val MinColumnWidth = 148.dp

@Composable
private fun DocTableRows(
    block: Block.Table,
    columns: Int,
    modifier: Modifier,
    columnWidth: Dp?,
) {
    Column(
        modifier
            .background(Theme.colours.surfaceSunken, Theme.shapes.small)
            .padding(Theme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
    ) {
        block.rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            Row(
                Modifier.padding(vertical = Theme.spacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
                verticalAlignment = Alignment.Top,
            ) {
                repeat(columns) { column ->
                    Box(
                        if (columnWidth == null) Modifier.weight(1f) else Modifier.width(columnWidth),
                    ) {
                        Linkable(
                            spans = row.getOrNull(column).orEmpty(),
                            style = Theme.typography.bodySmall,
                            colour = if (index == 0) {
                                Theme.colours.contentMuted
                            } else {
                                Theme.colours.content
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Prose whose links can be followed.
 *
 * The link is a `LinkAnnotation` on a range rather than a tap handler that
 * works out which range was hit — which is the same thing said by the text
 * layer instead of by this code, and it is what gets a link keyboard focus and
 * a pointer cursor for free.
 *
 * Where it goes is decided at render time by `routeForLink`, against
 * [LocalDocPath]: anything under `docs/content/` is a route within the site,
 * and anything else — a contributor page, a source file — is the file on GitHub.
 * These pages are read here *and* there, so the markdown stores a relative path
 * and neither reading is the stored one.
 */
@Composable
private fun Linkable(
    spans: List<Span>,
    style: TextStyle,
    colour: androidx.compose.ui.graphics.Color = Theme.colours.content,
) {
    Text(text = annotate(spans), style = style, colour = colour)
}

/**
 * The spans as an [AnnotatedString], built once per set of spans.
 *
 * ### Why every piece of this is remembered
 *
 * It was not, and the result was that no paragraph on the site could ever skip.
 * `LinkAnnotation.Clickable` compares by `tag`, `styles` **and**
 * `linkInteractionListener`, and the listener by identity — so a fresh capturing
 * lambda per link, as this used to build, guaranteed the new `AnnotatedString`
 * was never equal to the old one. `BasicText` therefore re-ran full text layout
 * for all 320 link-bearing spans in this corpus on every recomposition, and text
 * shaping is the most expensive thing the renderer does.
 *
 * So: one listener per page rather than one per link, reading the target back
 * out of the annotation it was attached to; one style pair per colour scheme;
 * and the whole string keyed on what it is made of.
 */
@Composable
private fun annotate(spans: List<Span>, heading: Boolean = false): AnnotatedString {
    val from = LocalDocPath.current
    val colours = Theme.colours
    val listener = remember(from) { DocLinkListener(from) }
    val mono = Theme.typography.mono.fontFamily
    val code = remember(colours, heading, mono) {
        SpanStyle(
            fontFamily = mono,
            background = if (heading) {
                androidx.compose.ui.graphics.Color.Transparent
            } else {
                colours.surfaceSunken
            },
        )
    }
    val link = remember(colours) {
        TextLinkStyles(
            style = SpanStyle(
                color = colours.accent.solid,
                textDecoration = TextDecoration.Underline,
            )
        )
    }
    return remember(spans, code, link, listener) {
        buildAnnotatedString { emit(spans, code, link, listener) }
    }
}

/**
 * Handles every link on one page.
 *
 * One instance, shared by all of them, because two `LinkAnnotation.Clickable`s
 * are only equal when their listeners are the *same object* — and a paragraph
 * whose annotated string is never equal to its previous self is a paragraph that
 * re-shapes its text on every recomposition. The target comes back out of the
 * annotation rather than being captured, which is what lets one instance serve
 * every link.
 */
private class DocLinkListener(private val from: String) : LinkInteractionListener {
    override fun onClick(link: LinkAnnotation) {
        val target = (link as? LinkAnnotation.Clickable)?.tag ?: return
        val route = routeForLink(target, from)
        if (route != null) navigate(route) else openExternal(externalUrl(target, from))
    }
}

/**
 * The spans, appended — recursing through emphasis.
 *
 * Bold and italic hold spans rather than a string, because "**Reach for
 * [`Chip`](chip.md) instead**" is the commonest sentence on these pages and a
 * flat string is why twelve of them rendered with the brackets and the filename
 * showing.
 */
private fun AnnotatedString.Builder.emit(
    spans: List<Span>,
    code: SpanStyle,
    link: TextLinkStyles,
    listener: LinkInteractionListener,
) {
    spans.forEach { span ->
        when (span) {
            is Span.Plain -> append(span.text)
            is Span.Code -> withStyleOf(code) { append(span.text) }
            is Span.Strong -> withStyleOf(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                emit(span.spans, code, link, listener)
            }
            is Span.Emphasis -> withStyleOf(SpanStyle(fontStyle = FontStyle.Italic)) {
                emit(span.spans, code, link, listener)
            }
            is Span.Link -> withLink(
                LinkAnnotation.Clickable(
                    tag = span.target,
                    styles = link,
                    linkInteractionListener = listener,
                )
            ) { emit(span.spans, code, link, listener) }
        }
    }
}

/** `withStyle` under a name that does not collide with the builder's own. */
private inline fun androidx.compose.ui.text.AnnotatedString.Builder.withStyleOf(
    style: SpanStyle,
    block: () -> Unit,
) {
    pushStyle(style)
    block()
    pop()
}
