package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toArgb
import io.kontour.icons.tabler.Tabler
import io.kontour.icons.tabler.outline.Bus
import io.kontour.icons.tabler.outline.MapPin
import io.kontour.ui.nav.NavBar
import io.kontour.ui.nav.NavBarStyle
import io.kontour.ui.nav.NavDefaults
import io.kontour.ui.nav.NavRail
import io.kontour.ui.nav.NavScope
import io.kontour.ui.nav.NavSearch
import io.kontour.ui.nav.LocalNavExpansion
import io.kontour.ui.nav.NavExpandPlacement
import io.kontour.ui.nav.NavExpansion
import io.kontour.ui.nav.NavSearchState
import io.kontour.ui.nav.rememberNavSearchState
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.lightColourScheme
import java.awt.image.BufferedImage
import kotlin.math.abs
import androidx.compose.ui.graphics.isSpecified
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A [NavSearch] collapsed in the bar, and expanded over everything.
 *
 * The bar has always had room for a search between two destinations — a
 * `search` parameter placed by `searchIndex` once, a `slot(weight = 1f)` written
 * where it goes now. What is new is that tapping it opens something, and
 * *where* that something goes — which is the one decision this component defers
 * to its caller, so it is the one worth pinning.
 *
 * Every bar has a surface now, so both styles are driven: the search sits in a
 * floating capsule or on a docked strip, and has to open the same way from
 * either.
 *
 * ### Measured by which half of the screen the field is in
 *
 * Not by a screenshot: a still of the expanded state would be identical for the
 * two placements but for a y coordinate, and identical to a broken one that put
 * the field in the middle. The question is only ever "top or bottom", so the
 * measurement is the field's own ink, and the assertion is which half it lands
 * in.
 *
 * The scrim gives this for free. An expanded search dims what is behind it, so
 * the field is the one bright thing on a dark page and finding it is a matter of
 * looking for pixels that are not dimmed.
 */
@OptIn(ExperimentalTestApi::class)
class NavSearchTest {

    /** Two destinations, the first of them selected. */
    @Composable
    private fun NavScope.items() {
        item(true, {}, key = "nearby", icon = Tabler.Outline.MapPin) { +"Nearby" }
        item(false, {}, key = "routes", icon = Tabler.Outline.Bus) { +"Routes" }
    }

    @Test
    fun theCollapsedPillOpensOverTheKeyboardOrAtTheTop() {
        for (style in NavBarStyle.entries) {
            val overKeyboard = fieldCentre(NavExpandPlacement.AboveKeyboard, style)
            val atTop = fieldCentre(NavExpandPlacement.Top, style)

            assertTrue(
                overKeyboard > Height / 2,
                "an AboveKeyboard search in a $style bar put its field at " +
                    "y=${overKeyboard}px of $Height — it belongs in the bottom " +
                    "half, where the thumb that opened it is",
            )
            assertTrue(
                atTop < Height / 2,
                "a Top search in a $style bar put its field at y=${atTop}px of " +
                    "$Height — it belongs in the top half, with the results " +
                    "reading downwards from it",
            )
        }
    }

    /**
     * The collapsed control has an edge against whatever it is standing on.
     *
     * It was `surfaceSunken` on both surfaces at first, which is the right
     * ground for a text field in a form and the wrong one here twice over: in a
     * bar the pill floats over the content beside destinations that are raised
     * white circles, and in a rail there is a `surface` panel behind it and a
     * *sunken* well is the one thing that reads. The colour follows
     * `LocalNavExpansion.onSurface` now.
     *
     * ### Measured as the pill's own ground, not as ink
     *
     * The first version of this counted every pixel inside the control that
     * differed from the page, and **passed with the colour pinned to the wrong
     * one** — a magnifier, a word and a drop shadow clear any reasonable
     * threshold on their own, whatever the ground under them is doing. So it
     * reads the commonest colour strictly *inside* the control's bounds, which
     * is the fill and nothing else, and compares that.
     *
     * The first two cases set [LocalNavExpansion] by hand, one each way. Every
     * bar has a surface now — `NavExpansion.Bar.onSurface` is true — so "a bar's
     * page" is a question only content *outside* a surface asks. The rest are
     * the real surfaces, reached the way an app reaches them: a `slot` in each
     * style of bar, and a rail's `header`, each against the colour the surface
     * itself is painted.
     */
    @Test
    fun theCollapsedControlIsNotTheColourOfWhatItStandsOn() {
        for (onSurface in listOf(false, true)) {
            val (ground, page) = pillGroundAndPage(onSurface)
            assertTrue(
                ground != page,
                "a control ${if (onSurface) "on a panel" else "over the page"} " +
                    "is filled with the same colour as the page under it " +
                    "(${ground.toString(16)}) — it has no edge at all",
            )
        }

        for (style in NavBarStyle.entries) {
            val (ground, bar) = pillGround { pill ->
                NavBar(style = style) {
                    items()
                    slot(weight = 1f) { pill() }
                }
            }
            assertTrue(
                ground != bar,
                "a search in a $style bar's slot is filled with the bar's own " +
                    "colour (${ground.toString(16)}) — it has no edge at all",
            )
        }

        val (ground, rail) = pillGround { pill ->
            NavRail(header = { pill() }) { items() }
        }
        assertTrue(
            ground != rail,
            "a search in a rail's header is filled with the rail's own colour " +
                "(${ground.toString(16)}) — it has no edge at all",
        )
    }

    /**
     * In a rail, the search grows with the rail rather than opening over it.
     *
     * The same line of code at the call site — `header = { NavSearch(state) }` —
     * is a 48dp pill at 88dp of rail and a full field at 280dp, because
     * `NavSearch` reads [io.kontour.ui.nav.LocalNavExpansion] rather than being
     * told. That is the generic half of this: any slot content can ask the same
     * question and get the same answer, and a profile row that gains a name or a
     * button that drops its label is the same mechanism with different content
     * in it.
     */
    @Test
    fun aRailsSearchGrowsWithTheRail() {
        val narrow = searchInRail(expanded = false)
        val wide = searchInRail(expanded = true)

        // Most of the rail, not merely more than before. The first version of
        // this asked for twice the collapsed width and **passed with the field
        // turned off**: a pill that gains the word "Search" when there is room
        // for it is already more than twice a pill that is only a magnifier.
        assertTrue(
            wide.width > wide.rail * FillsTheRail,
            "the search is ${wide.width}dp wide in a ${wide.rail}dp rail — an " +
                "in-place field fills what it is in, so this is still the pill",
        )
        assertTrue(
            wide.editable,
            "an expanded rail's search has nothing to type in — it is showing " +
                "the pill where it has room for the field",
        )

        // Counted rather than measured, because width does not separate these:
        // a 48dp pill is already more than half of an 88dp rail, and a field
        // squeezed into the same rail is 60. Whether there is somewhere to type
        // is the actual question, and it has a yes or a no.
        assertTrue(
            !narrow.editable,
            "a collapsed rail's search is an editable field in ${narrow.rail}dp " +
                "— there is nowhere to type in one that narrow, which is what the " +
                "panel exists for",
        )
    }

    /** In place it is the field, whose colours were the field's own whatever it was given. */
    @Test
    fun inPlaceItTakesTheColoursItIsGiven() {
        val given = Color(0xFF204060)
        fun ground(colour: Color): Int {
            var found = 0
            runComposeUiTest {
                setContent {
                    KontourTheme(darkTheme = false, reduceMotion = true) {
                        Box(Modifier.fillMaxSize().testTag("page")) {
                            NavSearch(
                                state = rememberNavSearchState(),
                                modifier = Modifier.testTag("field"),
                                editInPlace = true,
                                containerColour = colour,
                                contentColour = if (colour.isSpecified) Color.White else colour,
                            )
                        }
                    }
                }
                val bounds = onNodeWithTag("field").fetchSemanticsNode().boundsInRoot
                val pixels = onNodeWithTag("page").captureToImage().toPixelMap()
                found = checkNotNull(pixels.commonestInside(bounds))
                val white = (bounds.top.toInt() + 6 until bounds.bottom.toInt() - 6).any { y ->
                    (bounds.left.toInt() + 6 until bounds.left.toInt() + 100).any { x -> pixels[x, y] == Color.White }
                }
                assertEquals(colour.isSpecified, white, "the glyph and the placeholder are in the content colour")
            }
            return found
        }
        assertEquals(0x204060, ground(given))
        assertNotEquals(0x204060, ground(Color.Unspecified))
    }

    /** What a [NavSearch] came out as in a rail at one of its two widths. */
    private class InRail(val width: Int, val rail: Int, val editable: Boolean)

    private fun searchInRail(expanded: Boolean): InRail {
        var width = 0
        var rail = 0
        var editable = false

        runComposeUiTest {
            setContent {
                KontourTheme(darkTheme = false, reduceMotion = true) {
                    Box(Modifier.fillMaxSize().background(Color.White)) {
                        NavRail(
                            modifier = Modifier.testTag("rail"),
                            expanded = expanded,
                            onExpandedChange = {},
                            header = {
                                val search = rememberNavSearchState()
                                NavSearch(
                                    state = search,
                                    modifier = Modifier.testTag("search"),
                                    placeholder = "Search",
                                )
                            },
                        ) { items() }
                    }
                }
            }
            // `reduceMotion` collapses the width spring to a fast tween and the
            // test clock is idle by the time the tree is queried, so these are
            // resting widths rather than a frame of the animation.
            width = onNodeWithTag("search").fetchSemanticsNode().boundsInRoot.width.toInt()
            rail = onNodeWithTag("rail").fetchSemanticsNode().boundsInRoot.width.toInt()
            editable = onAllNodes(hasSetTextAction(), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        return InRail(width, rail, editable)
    }

    /** The control's fill, and the colour of the page it stands on. */
    private fun pillGroundAndPage(onSurface: Boolean): Pair<Int, Int> {
        var ground = 0
        var page = 0

        runComposeUiTest {
            setContent {
                KontourTheme(darkTheme = false, reduceMotion = true) {
                    val behind = if (onSurface) {
                        Theme.colours.surface
                    } else {
                        Theme.colours.surfaceSunken
                    }
                    Box(Modifier.fillMaxSize().background(behind).testTag("page")) {
                        CompositionLocalProvider(
                            LocalNavExpansion provides NavExpansion(
                                expanded = false,
                                progress = 1f,
                                onSurface = onSurface,
                            )
                        ) {
                            val search = rememberNavSearchState()
                            NavSearch(
                                state = search,
                                modifier = Modifier.testTag("pill"),
                                placeholder = "Search",
                            )
                        }
                    }
                }
            }

            val bounds = onNodeWithTag("pill").fetchSemanticsNode().boundsInRoot
            val image = onNodeWithTag("page").captureToImage().toPixelMap()

            page = image[2, image.height - 3].toArgb() and 0xFFFFFF

            ground = image.commonestInside(bounds) ?: page
        }

        return ground to page
    }

    /**
     * The commonest colour strictly inside [bounds], or null if there is no
     * inside.
     *
     * Inset, because the outermost ring of a rounded pill is its own
     * antialiased edge blending into whatever is behind it.
     */
    private fun PixelMap.commonestInside(bounds: Rect): Int? {
        val counts = HashMap<Int, Int>()
        val inset = 6
        for (y in (bounds.top.toInt() + inset) until (bounds.bottom.toInt() - inset)) {
            for (x in (bounds.left.toInt() + inset) until (bounds.right.toInt() - inset)) {
                if (x !in 0 until width || y !in 0 until height) continue
                val rgb = this[x, y].toArgb() and 0xFFFFFF
                counts[rgb] = (counts[rgb] ?: 0) + 1
            }
        }
        return counts.maxByOrNull { it.value }?.key
    }

    /**
     * A collapsed [NavSearch]'s fill inside a real navigation surface, and the
     * colour that surface is painted.
     *
     * [surface] is handed the pill to put wherever it goes. The surface's colour
     * is read from the same defaults it paints with rather than sampled, because
     * there is nowhere beside a pill in a bar's slot that is certainly the bar and
     * certainly not a destination or a shadow.
     */
    private fun pillGround(surface: @Composable (pill: @Composable () -> Unit) -> Unit): Pair<Int, Int> {
        var ground = 0
        var painted = 0

        runComposeUiTest {
            setContent {
                KontourTheme(darkTheme = false, reduceMotion = true) {
                    painted = NavDefaults.colours().container.toArgb() and 0xFFFFFF
                    Box(Modifier.fillMaxSize().background(Color.White).testTag("page")) {
                        val search = rememberNavSearchState()
                        surface {
                            NavSearch(
                                state = search,
                                modifier = Modifier.testTag("pill"),
                                placeholder = "Search",
                            )
                        }
                    }
                }
            }

            val bounds = onNodeWithTag("pill").fetchSemanticsNode().boundsInRoot
            val image = onNodeWithTag("page").captureToImage().toPixelMap()
            ground = image.commonestInside(bounds) ?: painted
        }

        return ground to painted
    }

    /**
     * Where the expanded field's ink sits, having opened the search from its
     * state.
     *
     * Opened through the state rather than a tap on the pill, because [NavBar]
     * decides where in the row the pill goes and this test is not about that —
     * `NavBarLayoutTest.searchCanSitBetweenTwoItems` is.
     */
    private fun fieldCentre(placement: NavExpandPlacement, style: NavBarStyle): Int {
        var state: NavSearchState? = null

        Scene(width = Width, height = Height) {
            Box(Modifier.fillMaxSize().background(Color.White)) {
                OverlayHost(Modifier.fillMaxSize()) {
                    Search(placement, style) { state = it }
                }
            }
        }.use { scene ->
            scene.frames(6)
            requireNotNull(state).expand()
            val expanded = scene.frames(30)
            return expanded.fieldBand()
        }
    }

    /** A bar of [style] with the search in a slot between its two destinations. */
    @Composable
    private fun Search(placement: NavExpandPlacement, style: NavBarStyle, onState: (NavSearchState) -> Unit) {
        val search = rememberNavSearchState()
        onState(search)
        NavBar(style = style) {
            item(true, {}, key = "nearby", icon = Tabler.Outline.MapPin) { +"Nearby" }
            slot(weight = 1f) { NavSearch(state = search, placement = placement) }
            item(false, {}, key = "routes", icon = Tabler.Outline.Bus) { +"Routes" }
        }
    }

    /**
     * The y of the widest run of the field's own fill.
     *
     * The expanded field is a pill on a scrimmed page, so the row carrying the
     * most of the pill's fill is the row through the middle of it. A single
     * matching *pixel* would find an antialiased edge anywhere; a whole row of
     * them is a field.
     *
     * ### It looks for the focus tint, and for two rounds it did not
     *
     * An expanded search field **has the caret**, so what it is filled with is
     * `accent.container` — not `surfaceSunken`, which is what a `Filled` text
     * field wears at rest and what this finder spent two rounds looking for.
     *
     * It found the field anyway, by coincidence, and the coincidence is worth
     * recording because it is the kind that survives a rewrite. The first
     * version counted pixels above 230 in every channel; the tint is
     * `#D5E4F9`, whose red channel is 213, so that never matched the tint
     * either — it matched the field's *rounded white-ish edges* and the label
     * row. The second version matched `surfaceSunken` at `#E2E2E2` within 24 a
     * channel, and `#D5E4F9` happens to sit (13, 2, 23) away from it: inside the
     * tolerance on all three, by one step on the widest. Neither version was
     * looking at the thing it claimed to.
     *
     * The well then went back to `#F6F6F6` and the coincidence ran out — 33
     * away on red — so the finder found nothing, `bestRow` fell back to 0, and
     * the test reported an `AboveKeyboard` field at the top of the window with
     * nothing about the layout having changed.
     *
     * What it does now is ask the scheme for the colour the field is actually
     * filled with, so the tint can change — it was that blue, it is violet now —
     * without the finder going blind again. The expanded field is a flat run of
     * `accent.container` across most of an 800px row, and the page around it is
     * `#979797` — white under the scrim — far enough from any accent tint on its
     * widest channel that nothing else in the frame is close.
     */
    private fun BufferedImage.fieldBand(): Int {
        val fill = lightColourScheme().accent.container.toArgb()

        /** How far a pixel sits from a colour, in its furthest channel. */
        fun distance(rgb: Int, to: Int): Int = maxOf(
            abs(((rgb shr 16) and 0xFF) - ((to shr 16) and 0xFF)),
            abs(((rgb shr 8) and 0xFF) - ((to shr 8) and 0xFF)),
            abs((rgb and 0xFF) - (to and 0xFF)),
        )

        var best = 0
        var bestRow = 0
        for (y in 0 until height) {
            var matching = 0
            for (x in 0 until width) {
                if (distance(getRGB(x, y), fill) <= FillTolerance) matching++
            }
            if (matching > best) {
                best = matching
                bestRow = y
            }
        }
        return bestRow
    }

    private companion object {
        /**
         * How far a pixel may sit from `accent.container` and still be the field.
         *
         * For antialiasing along the pill's rounded edges, nothing more — the
         * fill itself renders flat and exact. Deliberately well under the 42
         * that separates the tint from the scrimmed page, so this cannot drift
         * onto the background the way its predecessors drifted onto the tint.
         */
        const val FillTolerance = 12

        /**
         * The share of the rail an in-place field takes up.
         *
         * Two paddings each side leave a field 252 of an expanded rail's 280dp;
         * the pill in the same rail is 71. Anywhere between separates them —
         * which is true at 280dp and, as the collapsed case found out, not at 88.
         */
        const val FillsTheRail = 0.7

        const val Width = 720
        const val Height = 1200

    }
}
