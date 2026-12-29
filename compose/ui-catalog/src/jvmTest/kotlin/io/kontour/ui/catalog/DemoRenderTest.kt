package io.kontour.ui.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.Knob
import io.kontour.ui.demo.componentDemos
import io.kontour.ui.demo.DemoContentForTest
import io.kontour.ui.adaptive.WindowSizeClassProvider
import io.kontour.ui.foundation.Surface
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import org.jetbrains.skia.EncodedImageFormat
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.fail
import org.junit.experimental.categories.Category

/**
 * Every demo draws something, at a phone's width and at a desktop's.
 *
 * The demos are what a reader presses, and unlike `componentRegistry` they are
 * hand-written — which means they can be wrong in ways a list of specimens
 * cannot. A demo that throws, or that renders an empty card because its state
 * was seeded into a state that draws nothing, is invisible to the compiler and
 * invisible to `check-components.py`, which only counts them.
 *
 * ### Not goldens
 *
 * Deliberately. `ComponentRenderTest` already keeps 148 committed images of
 * these same components, and a second set that moved every time somebody
 * improved a demo would be reviewed by rubber stamp within a month. What is
 * asserted is the thing that is never intentional: ink on the canvas.
 *
 * ### Both widths
 *
 * 390dp because that is where a component that assumed a desktop stops fitting;
 * 1440dp because that is where its page has the controls beside it, a branch
 * that would otherwise never run in a test.
 */
@Category(Slow::class)
class DemoRenderTest {

    @Test
    fun `every demo draws at both widths`() {
        val failures = mutableListOf<String>()

        for (demo in componentDemos.values.sortedBy { it.slug }) {
            for (width in listOf(390, 1440)) {
                val result = runCatching { drewInk(demo, width) }
                result.onFailure {
                    failures += "${demo.slug} at ${width}dp threw ${it::class.simpleName}: ${it.message}"
                }
                result.onSuccess { ink ->
                    if (!ink) failures += "${demo.slug} at ${width}dp drew nothing"
                }
            }
        }

        if (failures.isNotEmpty()) {
            fail("${failures.size} demo renders failed:\n\n" + failures.joinToString("\n"))
        }
    }

    /**
     * Every setting of every knob draws something too.
     *
     * A `Choice` taken from an enum's `entries` grows by itself when somebody
     * adds a variant, which is the point — but it also means a new variant
     * arrives in the demo untested. This is what notices a variant that draws
     * nothing, and it costs one render each.
     *
     * The settings of one knob are compared with each other as well: a control
     * that every setting of draws the same picture is a dead one, unless
     * [SeenInUse] says when it shows.
     */
    @Test
    fun `every knob setting draws`() {
        val failures = mutableListOf<String>()

        for (demo in componentDemos.values.sortedBy { it.slug }) {
            for (knob in demo.knobs) {
                val control = "${demo.slug}/${knob.label}"
                val reason = SeenInUse[control]
                // At a desktop's width, and then at a phone's, where a line
                // that fitted no longer does.
                val still = listOf(1440, 390).any { width ->
                    val pictures = mutableSetOf<Int>()
                    for (setting in knob.settings) {
                        val result = runCatching { drewInk(demo, width, demo.met(knob) + (knob to setting), pictures) }
                        val where = "${demo.slug} with ${knob.label}=$setting at ${width}dp"
                        result.onFailure { failures += "$where threw ${it::class.simpleName}: ${it.message}" }
                        result.onSuccess { ink -> if (!ink) failures += "$where drew nothing" }
                    }
                    pictures.size > 1
                }
                val opened = OpenedBy[demo.slug]
                val shows = still || opened != null && knob.settings
                    .map { setting -> openPicture(demo, demo.met(knob) + (knob to setting), opened) }
                    .toSet().size > 1
                if (!shows && reason == null) {
                    failures += "$control changes nothing: every setting draws the same picture"
                }
                if (shows && control in SeenInUse) {
                    failures += "$control does change the picture, so it needs no reason in `SeenInUse`"
                }
            }
        }

        if (failures.isNotEmpty()) {
            fail("${failures.size} knob settings failed:\n\n" + failures.joinToString("\n"))
        }
    }

    /** What [demo] looks like once [press] has been pressed, as a hash: a menu, a dialog or a sheet, open. */
    @OptIn(ExperimentalTestApi::class)
    private fun openPicture(demo: ComponentDemo, forced: Map<Knob<*>, Any?>, press: String): Int {
        var picture = 0
        runSkikoComposeUiTest(size = Size(700f, 700f)) {
            mainClock.autoAdvance = false
            setContent { DemoOnAPage(demo, forced) }
            mainClock.advanceTimeBy(500)
            val target = onAllNodes(hasText(press) or hasContentDescription(press))[0]
            target.performClick()
            mainClock.advanceTimeBy(1_500)
            val pixels = onAllNodes(isRoot())[0].captureToImage().toPixelMap()
            picture = pixels.buffer.contentHashCode()
        }
        return picture
    }

    /** The settings that let this knob change something, from what it [needs][ComponentDemo.needs]. */
    private fun ComponentDemo.met(knob: Knob<*>): Map<Knob<*>, Any?> =
        needs[knob]?.let { met(it.knob) + (it.knob to it.any.first()) } ?: emptyMap()

    /** Renders [demo] at [width] dp, with some knobs [forced], and reports whether ink landed. */
    private fun drewInk(
        demo: ComponentDemo,
        width: Int,
        forced: Map<Knob<*>, Any?> = emptyMap(),
        pictures: MutableSet<Int> = mutableSetOf(),
    ): Boolean {
        var uniform = true
        ImageComposeScene(
            width = width,
            height = 700,
            density = Density(1f),
            content = {
                DemoOnAPage(demo, forced)
            },
        ).use { scene ->
            scene.render(0L)
            // Two seconds on, when whatever draws itself in has done so, by way
            // of the frames that something opening by itself takes to start.
            for (frame in 1..4) scene.render(frame * 100_000_000L)
            val bytes = requireNotNull(scene.render(2_000_000_000L).encodeToData(EncodedImageFormat.PNG)) {
                "Skia failed to encode ${demo.slug}"
            }.bytes
            pictures += bytes.contentHashCode()
            val image = ImageIO.read(ByteArrayInputStream(bytes)) ?: return false
            val first = image.getRGB(0, 0)
            outer@ for (x in 0 until image.width step 5) {
                for (y in 0 until image.height step 5) {
                    if (image.getRGB(x, y) != first) {
                        uniform = false
                        break@outer
                    }
                }
            }
        }
        return !uniform
    }

    @Composable
    private fun DemoOnAPage(demo: ComponentDemo, forced: Map<Knob<*>, Any?>) {
        KontourTheme {
            // Both providers are load-bearing rather than ceremony.
            //
            // `WindowSizeClassProvider`: the adaptive components ask the
            // width class what to be, and the default with no provider
            // is Compact, so without this the 1440 pass would quietly
            // draw the 390 one again.
            //
            // `OverlayHost`: `SplitButton`, `FabMenu` and every sheet
            // open into one.
            WindowSizeClassProvider(Modifier.fillMaxWidth()) {
                OverlayHost(Modifier.fillMaxWidth()) {
                    Surface(Modifier.fillMaxWidth(), containerColour = Theme.colours.background) {
                        Box(Modifier.padding(16.dp)) {
                            DemoContentForTest(demo, forced)
                        }
                    }
                }
            }
        }
    }

    private inline fun <T> ImageComposeScene.use(block: (ImageComposeScene) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    private companion object {
        /** The examples that start closed, and what opens each. */
        val OpenedBy = mapOf(
            "alert-dialog" to "Remove favourite",
            "coachmark" to "Show the tip",
            "command-palette" to "Open the palette",
            "combobox" to "Transperth",
            "dialog" to "Open a dialog",
            "dropdown-menu" to "This stop",
            "fab-menu" to "Add",
            "loading-overlay" to "Block for four seconds",
            "modal-nav-rail" to "Open the rail",
            "modal-side-sheet" to "Filters",
            "multi-select" to "Bus, Train",
            "nav-search" to "Search",
            "overlay-host" to "Open something",
            "popover" to "About this route",
            "select" to "Depart at",
            "toast" to "Raise one",
            "tooltip" to "Save this trip",
            "wheel-select" to "15 min",
        )

        /** Controls that change nothing in a still picture of the example as it starts, and where they show. */
        val SeenInUse = mapOf(
            "activity-calendar/Enabled" to "it is drawn the same, and a press does nothing",
            "alert-dialog/Dismissible" to "pressed outside",
            "animated-counter/Warn before dropping" to "as the number drops",
            "animated-counter/Rumble as it warns" to "it is felt",
            "banner/Animated" to "as it arrives and leaves",
            "bottom-sheet/Expands to edge" to "as it is pulled up",
            "bottom-sheet/Buttons stack beside" to "pulled up on a wide window",
            "bottom-sheet/Top stays put" to "pulled up and scrolled",
            "bottom-sheet/Dismissible" to "dragged down",
            "branch-timeline/Motion" to "with motion on, as it runs",
            "card/Clickable" to "under a pointer or a press",
            "card/Enabled" to "under a pointer or a press",
            "carousel/Parallax" to "as a page is dragged",
            "carousel/Page spacing" to "as a page is dragged",
            "chart/Legend hides series" to "as a name in the legend is pressed",
            "chart/Hover" to "under a pointer",
            "chart/Animate new data" to "as New data is pressed",
            "chart-selection/Hover" to "under a pointer",
            "chart-selection/Range" to "as a range is dragged",
            "chip/Morph" to "as one is chosen",
            "clear-focus-on-tap/Enabled" to "with the field focused",
            "coachmark/Spotlight padding" to "at the tour's second step",
            "coachmark/Spotlight shape" to "at the tour's second step",
            "coachmark/Transition" to "between the tour's steps",
            "coachmark/Skip button" to "in the tour",
            "coachmark/Skip to" to "as the tour is skipped",
            "coachmark/Tap outside ends the tour" to "in the tour, pressed outside",
            "coachmark/Welcome step enabled" to "in the tour",
            "code-input/Letters" to "as somebody types",
            "combobox/Nothing found" to "as something no option has is typed",
            "command-palette/Nothing found" to "as something no command has is typed",
            "command-palette/Dismissible" to "pressed outside",
            "date-field/Done on a phone" to "open, on a phone",
            "dialog/Dismissible" to "pressed outside",
            "document-tabs/Middle click closes" to "middle clicked",
            "dropdown-menu/Anchored to a rectangle" to "it opens in the same place, which is the point",
            "event-calendar/Snap" to "as an event is dragged",
            "event-calendar/Enabled" to "as an event is dragged",
            "file-field/Images only" to "in the system's chooser",
            "file-field/Takes drops" to "as a file is dragged over it",
            "gauge/Animated" to "as the value changes",
            "icon-toggle-button/Strikethrough" to "switched on",
            "knob/Tap to type" to "as the readout is pressed",
            "marquee/Passes" to "after a pass",
            "marquee/Gap" to "at the end of a pass",
            "meter/Animated" to "as the value changes",
            "modal-bottom-sheet/Expands to edge" to "as it is pulled up",
            "modal-bottom-sheet/Handle floats" to "with something behind the handle",
            "modal-bottom-sheet/Shape at full height" to "as it is pulled up",
            "modal-nav-rail/Drag the marker" to "as it is dragged",
            "modal-nav-rail/Opens at the chosen one" to "with one chosen from the end of the list",
            "modal-nav-rail/Closes on a choice" to "as one is chosen",
            "modal-side-sheet/Dismissible" to "pressed outside",
            "multi-select/Other's placeholder" to "with Other chosen",
            "nav-bar/Panel" to "with the search open",
            "nav-bar/Drag the marker" to "as it is dragged",
            "nav-rail/Drag the marker" to "as it is dragged",
            "nav-rail/Opens at the chosen one" to "with one chosen from the end of the list",
            "nav-search/Content colour" to "with something typed",
            "navigation-suite-scaffold/Drag the marker" to "as it is dragged",
            "pagination/Jump" to "as the dots are pressed",
            "pagination/Jump label" to "as the dots are pressed",
            "pagination/Jump button" to "as the dots are pressed",
            "password-field/Placeholder" to "once the field is cleared",
            "password-field/Show last typed" to "as a letter is typed on a phone",
            "popover/Closes on scroll" to "as what is behind it scrolls",
            "pressable/Long press" to "held",
            "pressable/Shrinks" to "pressed",
            "pressable/Shows press" to "pressed",
            "pull-to-refresh/Pulls with a mouse" to "as it is dragged with a mouse",
            "pull-to-refresh/Enabled" to "as it is pulled",
            "range-slider/Shortest range" to "as the thumbs meet",
            "range-slider/Value label" to "as it is dragged",
            "rating/Half marks" to "as it is dragged",
            "rating/Allow zero" to "as its own mark is pressed again",
            "rating/Read-only" to "it is drawn the same, and a press does nothing",
            "reorderable-item/Start" to "as a row is picked up",
            "reveal-on-scroll/Reveal" to "as the cards arrive",
            "reveal-on-scroll/Distance" to "as the cards arrive",
            "reveal-on-scroll/Threshold" to "as the cards scroll in",
            "scaffold/Clear focus on tap" to "with the field focused",
            "scrim/Can be dismissed" to "pressed",
            "scrollbar/Thickness" to "with a mouse, which this has none of",
            "scrollbar/Thickness under a mouse" to "under a mouse",
            "scrubber/Steps" to "as it is dragged",
            "scrubber/Pull up to slow" to "as it is dragged",
            "scrubber/Pull down to speed up" to "as it is dragged",
            "search-field/Placeholder" to "once the field is cleared",
            "sector-chart/Legend hides parts" to "as a name in the legend is pressed",
            "sector-chart/Can be selected" to "as a part is pressed",
            "sector-chart/Tooltip" to "as a part is pressed",
            "sector-chart/Hover" to "under a pointer",
            "sector-chart/Animate new data" to "as New data is pressed",
            "sector-chart/Enabled" to "as a part is pressed",
            "select/Other's placeholder" to "with Other chosen",
            "selectable-text/In a SelectableText" to "as the words are dragged across",
            "slider/Value label" to "as it is dragged",
            "sparkline/Animate new data" to "as New data is pressed",
            "spinner/Initial sweep" to "in its first turn",
            "swipe-actions/Start action" to "swiped",
            "swipe-actions/Dismiss colour" to "swiped",
            "swipe-actions/Tick on full swipe" to "as the action runs",
            "swipe-actions/Tick on tap" to "as the action runs",
            "swipe-actions/Enabled" to "swiped",
            "tab-bar/Drag the marker" to "as it is dragged",
            "table/Pinned columns" to "scrolled sideways on a phone",
            "table/Narrow pinned on scroll" to "scrolled sideways on a phone",
            "text-area/Placeholder" to "once the field is cleared",
            "text-area/Read-only" to "as somebody types",
            "text-field/Placeholder" to "once the field is cleared",
            "text-field/Decimals" to "as somebody types",
            "text-field/Negatives" to "as somebody types",
            "text-field/Longest number" to "as somebody types",
            "text-field/Read-only" to "as somebody types",
            "text-field-list-item/Read only" to "as somebody types",
            "thumbnail-strip/Enabled" to "it is drawn the same, and a drag does nothing",
            "top-bar/Collapses with the list" to "scrolled",
            "top-bar/Fade under" to "scrolled",
            "transform-gesture/Pinch" to "under two fingers, or a wheel",
            "transform-gesture/Twist" to "under two fingers, or a wheel",
            "transform-gesture/Pan" to "under two fingers, or a wheel",
            "transform-gesture/Scroll pans" to "under two fingers, or a wheel",
            "transform-gesture/Enabled" to "under two fingers, or a wheel",
            "wheel-select/Drag to pick" to "as the field is dragged",
            "wheel-select/Wraps round" to "as the wheel passes its end",
        )
    }
}
