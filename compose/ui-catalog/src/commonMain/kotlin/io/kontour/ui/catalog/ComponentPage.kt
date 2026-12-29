package io.kontour.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.action.TextButton
import io.kontour.ui.components.list.scrollbar
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.DemoScope
import io.kontour.ui.demo.Knob
import io.kontour.ui.demo.Knobs
import io.kontour.ui.demo.rememberKnobs
import io.kontour.ui.demo.writeCode
import io.kontour.ui.foundation.HorizontalDivider
import io.kontour.ui.foundation.SelectableText
import io.kontour.ui.foundation.Surface
import io.kontour.ui.foundation.Text
import io.kontour.ui.foundation.VerticalDivider
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.nav.Tab
import io.kontour.ui.nav.TabBar
import io.kontour.ui.theme.Theme
import kotlin.math.roundToInt

/**
 * One component: the example, everything that can be changed about it, every
 * option of the ones worth comparing, and the code that draws it.
 *
 * Laid out from the width *it* has rather than the window's, because on a wide
 * window it is a pane beside the list. With room, the controls stand beside the
 * example and the rest is below, as on docs.kontour.io. Without, the example
 * stays at the top and the rest is behind tabs under it, so that a control and
 * what it changes are on the screen together. An example too [tall][ComponentDemo.tall]
 * to leave room for that scrolls away with the rest.
 */
@Composable
internal fun ComponentPage(
    demo: ComponentDemo,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val knobs = rememberKnobs(demo.knobs)
    val lastAction = remember(demo) { mutableStateOf<String?>(null) }
    val page = remember(demo, knobs) { PageState(demo, knobs, lastAction) }

    BoxWithConstraints(modifier.fillMaxSize().testTag("page-${demo.slug}")) {
        if (maxWidth >= SideBySideWidth) {
            WidePage(page, showTitle, contentPadding)
        } else {
            NarrowPage(page, maxHeight, showTitle, contentPadding)
        }
    }
}

/** What the parts of a page share: the demo, its knobs, and what it last did. */
private class PageState(
    val demo: ComponentDemo,
    val knobs: Knobs,
    val lastAction: MutableState<String?>,
) {
    val scope = DemoScope(knobs, lastAction)
}

@Composable
private fun WidePage(page: PageState, showTitle: Boolean, contentPadding: PaddingValues) {
    val scroll = rememberScrollState()
    // Where the example and its controls start on the page, before any scrolling.
    var top by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize().pageScroll(scroll, ScrollDefaults.flingBehavior()).padding(contentPadding)) {
        Column(
            Modifier.widthIn(max = PageWidth).fillMaxWidth().padding(Theme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        ) {
            Heading(page.demo, showTitle)
            Surface(
                modifier = Modifier.fillMaxWidth().onPlaced { top = it.positionInParent().y.roundToInt() },
                shape = Theme.shapes.container,
                containerColour = Theme.colours.background,
                border = BorderStroke(Theme.sizing.borderWidth, Theme.colours.outline),
            ) {
                if (page.demo.knobs.isEmpty()) {
                    Example(page, Modifier.fillMaxWidth().heightIn(min = ExampleHeight))
                } else {
                    Beside(
                        scrolledPast = { scroll.value - top },
                        controls = { Controls(page, Modifier.padding(Theme.spacing.md)) },
                        example = { Example(page) },
                    )
                }
            }
            page.scope.writeCode(page.demo)?.let { Code(it) }
            Variations(page)
        }
    }
}

/**
 * The example beside its controls, both as tall as the taller.
 *
 * The example stays on the screen while a long list of controls scrolls past it,
 * so that the last of them can be seen to work.
 *
 * Measured by hand rather than with `IntrinsicSize`, which half the examples
 * refuse: a lazy list and a `BoxWithConstraints` have no intrinsic height.
 */
@Composable
private fun Beside(scrolledPast: () -> Int, controls: @Composable () -> Unit, example: @Composable () -> Unit) {
    Layout(
        content = {
            Box { controls() }
            Box(propagateMinConstraints = true) { example() }
            VerticalDivider()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { (side, middle, rule), constraints ->
        val aside = side.measure(Constraints.fixedWidth(ControlsWidth.roundToPx()))
        val width = constraints.maxWidth - aside.width
        // As tall as the controls where they are short, and no taller than the
        // example's usual height where they are long: it is moved, not stretched.
        val least = aside.height.coerceIn(ExampleHeight.roundToPx(), StretchedHeight.roundToPx())
        val shown = middle.measure(Constraints(minWidth = width, maxWidth = width, minHeight = least))
        val height = maxOf(aside.height, shown.height)
        val line = rule.measure(Constraints(minHeight = height, maxHeight = height))
        layout(constraints.maxWidth, height) {
            shown.placeRelative(0, scrolledPast().coerceIn(0, height - shown.height))
            line.placeRelative(width, 0)
            aside.placeRelative(width, 0)
        }
    }
}

@Composable
private fun NarrowPage(page: PageState, height: Dp, showTitle: Boolean, contentPadding: PaddingValues) {
    val tabs = remember(page) {
        PageTab.entries.filter {
            when (it) {
                PageTab.Controls -> page.demo.knobs.isNotEmpty()
                PageTab.Variants -> page.demo.variations.isNotEmpty()
                PageTab.Code -> page.demo.code != null
            }
        }
    }
    var chosen by rememberSaveable(page.demo.slug) { mutableStateOf(PageTab.Controls) }
    val tab = if (chosen in tabs) chosen else tabs.firstOrNull()

    val top = @Composable { modifier: Modifier ->
        Column(modifier) {
            Example(page, Modifier.fillMaxWidth().heightIn(min = NarrowExampleHeight))
            if (tabs.size > 1) {
                TabBar(Modifier.fillMaxWidth(), showDivider = true) {
                    for (each in tabs) Tab(selected = each == tab, onClick = { chosen = each }, key = each) { +each.name }
                }
            } else {
                HorizontalDivider()
            }
        }
    }
    val rest: @Composable ColumnScope.() -> Unit = {
        when (tab) {
            PageTab.Controls -> {
                Heading(page.demo, showTitle)
                Controls(page)
            }
            PageTab.Variants -> Variations(page)
            PageTab.Code -> page.scope.writeCode(page.demo)?.let { Code(it) }
            null -> Heading(page.demo, showTitle)
        }
    }

    // A short window, a phone on its side, has no room to keep anything still.
    if (page.demo.tall || height < PinnedHeight) {
        Column(Modifier.fillMaxSize().pageScroll(flingBehavior = ScrollDefaults.flingBehavior()).padding(contentPadding)) {
            top(Modifier)
            Column(Modifier.padding(Theme.spacing.md), verticalArrangement = Arrangement.spacedBy(Theme.spacing.md), content = rest)
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            top(Modifier.padding(top = contentPadding.calculateTopPadding()))
            Column(
                Modifier
                    .weight(1f)
                    .pageScroll(flingBehavior = ScrollDefaults.flingBehavior())
                    .padding(bottom = contentPadding.calculateBottomPadding())
                    .padding(Theme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
                content = rest,
            )
        }
    }
}

/** What is under the example where there is no room beside it. */
private enum class PageTab { Controls, Variants, Code }

@Composable
private fun Heading(demo: ComponentDemo, showTitle: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        if (showTitle) Text(demo.name, style = Theme.typography.headlineMedium)
        Text(demo.summary, style = Theme.typography.bodyMedium, colour = Theme.colours.contentMuted)
    }
}

/** The component in the middle of the room it has, and what it last did. */
@Composable
private fun Example(page: PageState, modifier: Modifier = Modifier) {
    Surface(modifier, containerColour = Theme.colours.background, contentAlignment = Alignment.Center, propagateMinConstraints = false) {
        Column(
            Modifier.padding(Theme.spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.md),
        ) {
            page.demo.content(page.scope)
            page.lastAction.value?.let { action ->
                Text(action, style = Theme.typography.mono, colour = Theme.colours.contentMuted)
            }
        }
    }
}

@Composable
private fun Controls(page: PageState, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        DemoControls(page.demo, page.knobs)
        // Kept in place and turned off, rather than put away: arriving, it would
        // push the example down the page on the first press of any control.
        TextButton(onClick = page.knobs::reset, enabled = page.knobs.changed) { +"Reset" }
    }
}

/** Each of the demo's variations with all its options drawn, the other knobs as they are set. */
@Composable
private fun Variations(page: PageState) {
    for (knob in page.demo.variations) {
        Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.md)) {
            Text("Every ${knob.label.lowercase()}", style = Theme.typography.titleSmall)
            EveryOption(page, knob)
        }
    }
}

@Composable
private fun <T> EveryOption(page: PageState, knob: Knob.Choice<T>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.lg),
    ) {
        for (option in knob.options) {
            val scope = remember(page, knob, option) { DemoScope(page.knobs.holding(knob, option), page.lastAction) }
            Column(
                Modifier.widthIn(max = VariationWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            ) {
                page.demo.content(scope)
                Text(knob.name(option), style = Theme.typography.labelSmall, colour = Theme.colours.contentMuted)
            }
        }
    }
}

/** The code, which scrolls sideways rather than wrapping: a wrapped argument reads as two. */
@Composable
private fun Code(code: String) {
    Surface(Modifier.fillMaxWidth(), shape = Theme.shapes.container, containerColour = Theme.colours.surfaceSunken) {
        val scroll = rememberScrollState()
        SelectableText {
            Text(
                code,
                Modifier
                    .scrollbar(scroll, Orientation.Horizontal)
                    .horizontalScroll(scroll)
                    .padding(Theme.spacing.md),
                style = Theme.typography.mono,
            )
        }
    }
}

/** From here a page has room for its controls beside the example. */
private val SideBySideWidth = 640.dp
private val ControlsWidth = 280.dp
private val ExampleHeight = 320.dp
/** As far as an example is stretched to the height of its controls. */
private val StretchedHeight = 480.dp
private val NarrowExampleHeight = 200.dp
private val PageWidth = 1040.dp
private val VariationWidth = 320.dp

/** Under this, the example and its controls cannot both be on the screen, so the page scrolls as one. */
private val PinnedHeight = 520.dp
