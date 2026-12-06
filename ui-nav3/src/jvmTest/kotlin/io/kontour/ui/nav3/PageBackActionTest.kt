package io.kontour.ui.nav3

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.kontour.ui.foundation.Text
import io.kontour.ui.motion.BackStyle
import io.kontour.ui.motion.LocalBackStyle
import io.kontour.ui.motion.pageBack
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `pageBack()`: a back button's action, from the page that shows it.
 *
 * Reported as a back button on the root page while the page over it was being
 * swiped away. The app showed its button while `backStack.size > 1`, which is
 * true for the whole of the gesture: `NavDisplay` pops only once the gesture is
 * finished, and builds the root page under it from the entries behind the one
 * leaving. A page knows which of those it is; the back stack does not.
 */
@OptIn(ExperimentalTestApi::class)
class PageBackActionTest {

    private object Stops
    private object Stop
    private data class Detail(val name: String)
    private object Asking
    private object Run
    private object Conditions

    private class Back {
        val dispatcher = NavigationEventDispatcher()
        val input = DirectNavigationEventInput().also { dispatcher.addInput(it) }
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }
    }

    /** What each page read as its `pageBack()`, at its latest composition. */
    private val seen = mutableMapOf<String, (() -> Unit)?>()

    @Composable
    private fun Page(name: String) {
        val back = pageBack()
        SideEffect { seen[name] = back }
        Text(name, Modifier.fillMaxSize())
    }

    @Composable
    private fun Display(
        back: Back,
        backStack: SnapshotStateList<Any>,
        twoPane: Boolean = false,
        stopContent: @Composable () -> Unit = { Page("stop") },
        askingContent: @Composable () -> Unit = { Page("asking") },
    ) {
        CompositionLocalProvider(
            LocalNavigationEventDispatcherOwner provides back.owner,
            LocalBackStyle provides BackStyle.Predictive,
        ) {
            KontourTheme(darkTheme = false) {
                OverlayHost {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        sceneStrategies = listOf(
                            ListDetailSceneStrategy(twoPane = twoPane, 0.4f, resizable = false, showDivider = true),
                            SupportingPaneSceneStrategy(twoPane = twoPane, 0.35f, resizable = false, showDivider = true),
                        ),
                        sceneDecoratorStrategies = listOf(rememberPageTransitionStrategy()),
                        entryProvider = entryProvider {
                            entry<Stops>(metadata = listPane(detailPlaceholder = { Page("placeholder") })) { Page("stops") }
                            entry<Stop> { stopContent() }
                            entry<Detail>(metadata = detailPane()) { Page(it.name) }
                            entry<Asking>(metadata = detailPane()) { askingContent() }
                            entry<Run>(metadata = mainPane()) { Page("run") }
                            entry<Conditions>(metadata = supportingPane()) { Page("conditions") }
                        },
                    )
                }
            }
        }
    }

    /** What [name] read, having been composed: a page never composed reads nothing. */
    private fun backOf(name: String): (() -> Unit)? {
        assertTrue(name in seen, "$name was never composed, so this measures nothing")
        return seen[name]
    }

    private fun ComposeUiTest.press(back: () -> Unit) {
        runOnUiThread { back() }
        waitForIdle()
    }

    /** The report: under the gesture, the page being revealed has no back. */
    @Test
    fun theRootPageHasNoBackWhileThePageOverItIsSwipedAway() = runDesktopComposeUiTest(width = 400, height = 800) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stops, Stop)
        setContent { Display(back, backStack) }
        waitForIdle()
        assertNotNull(backOf("stop"), "the top page has somewhere to go back to")

        runOnUiThread { back.input.backStarted(NavigationEvent(NavigationEvent.EDGE_LEFT, 0f, 0f, 0f)) }
        waitForIdle()
        runOnUiThread { back.input.backProgressed(NavigationEvent(NavigationEvent.EDGE_LEFT, 0.5f, 0f, 0f)) }
        waitForIdle()

        assertEquals(listOf<Any>(Stops, Stop), backStack.toList(), "the stack still holds both pages mid-gesture")
        assertNull(backOf("stops"), "the root page, revealed under the gesture, offered a back")
        assertNotNull(backOf("stop"), "the page being swiped away lost its back mid-gesture")
    }

    /** Pressed, it goes back as the system's back does: one page, animated, then nothing more. */
    @Test
    fun itPopsThePage() = runDesktopComposeUiTest(width = 400, height = 800) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stops, Stop)
        setContent { Display(back, backStack) }
        waitForIdle()

        press(assertNotNull(backOf("stop")))
        assertEquals(listOf<Any>(Stops), backStack.toList())
        assertNull(backOf("stops"), "the root page offered a back with nothing behind it")
    }

    /** Through the page's own handlers first: a page that asks before leaving is asked. */
    @Test
    fun aHandlerInThePageTakesItFirst() = runDesktopComposeUiTest(width = 400, height = 800) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stops, Stop)
        var asked = 0
        setContent {
            Display(back, backStack, stopContent = {
                val owner = LocalNavigationEventDispatcherOwner.current
                DisposableEffect(owner) {
                    val handler = object : NavigationEventHandler<NavigationEventInfo>(Ask, true) {
                        override fun onBackCompleted() {
                            asked++
                        }
                    }
                    owner?.navigationEventDispatcher?.addHandler(handler)
                    onDispose { handler.remove() }
                }
                Page("stop")
            })
        }
        waitForIdle()

        press(assertNotNull(backOf("stop")))
        assertEquals(1, asked, "the page's own handler was not asked")
        assertEquals(listOf<Any>(Stops, Stop), backStack.toList(), "the page left without its handler's say")
    }

    private object Ask : NavigationEventInfo()

    /**
     * On two panes the list has the page's back and the panes beside it have
     * none: the back that leaves the page goes at its leading edge, in the
     * list's bar. In 0.5.8 the placeholder had it and the list did not, which
     * put the arrow in the middle of an admin dashboard's window, over "Pick a
     * post", belonging to nothing.
     */
    @Test
    fun beside_thePlaceholder_theListHasTheBack() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        assertNull(backOf("placeholder"), "the placeholder offered a back")
        press(assertNotNull(backOf("stops"), "the list had no back, with a page behind it"))
        assertEquals(listOf<Any>(Stop), backStack.toList())
    }

    /**
     * With a detail open the list's back still leaves the page, and takes the
     * detail with it. The detail has none: another row replaces it.
     */
    @Test
    fun besideADetail_theListsBackLeavesThePage() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops, Detail("Perth Busport"))
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        assertNull(backOf("Perth Busport"), "the detail offered a back on two panes")
        press(assertNotNull(backOf("stops"), "the list had no back with a detail beside it"))
        assertEquals(listOf<Any>(Stop), backStack.toList(), "the list's back did not leave the page")
    }

    /** Every detail stacked beside the list goes with it. */
    @Test
    fun theListsBackTakesEveryDetailStackedBesideIt() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops, Detail("Perth Busport"), Detail("Elizabeth Quay"))
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        press(assertNotNull(backOf("stops")))
        assertEquals(listOf<Any>(Stop), backStack.toList())
    }

    /** The system's back, unlike the list's button, still closes the detail first. */
    @Test
    fun theSystemsBackStillClosesTheDetailFirst() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops, Detail("Perth Busport"))
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        runOnUiThread { back.input.backCompleted() }
        waitForIdle()
        assertEquals(listOf<Any>(Stop, Stops), backStack.toList())
    }

    /** At the root, there is nowhere to go back to: no pane offers it, with a detail open or not. */
    @Test
    fun atTheRootNoPaneHasABack() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stops)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()
        assertNull(backOf("stops"))
        assertNull(backOf("placeholder"), "the placeholder offered a back at the root")

        runOnUiThread { backStack.add(Detail("Perth Busport")) }
        waitForIdle()
        assertNull(backOf("stops"), "the list at the root offered a back with a detail beside it")
        assertNull(backOf("Perth Busport"), "the detail offered a back on two panes")
    }

    /** A handler the detail registered, asking before it is left, is still asked first. */
    @Test
    fun aHandlerInTheDetailIsAskedBeforeTheListsBackLeaves() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops, Asking)
        var asked = 0
        setContent {
            Display(back, backStack, twoPane = true, askingContent = {
                val owner = LocalNavigationEventDispatcherOwner.current
                DisposableEffect(owner) {
                    val handler = object : NavigationEventHandler<NavigationEventInfo>(Ask, true) {
                        override fun onBackCompleted() {
                            asked++
                        }
                    }
                    owner?.navigationEventDispatcher?.addHandler(handler)
                    onDispose { handler.remove() }
                }
                Page("asking")
            })
        }
        waitForIdle()

        press(assertNotNull(backOf("stops")))
        assertEquals(1, asked, "the detail's own handler was not asked")
        assertEquals(listOf<Any>(Stop, Stops, Asking), backStack.toList(), "the page left without the detail's say")

        // Asked and declined, the next press of the system's back is the
        // detail's again, not a leftover leave of the page.
    }

    /**
     * The main content keeps the page's back while a supporting pane is open
     * beside it, and pressed it leaves the page, the pane with it. Until 0.5.9
     * it read null while the pane was open, and opening the pane took the
     * arrow at the page's leading edge away.
     */
    @Test
    fun besideASupportingPane_theMainContentKeepsItsBack() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Run, Conditions)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        press(assertNotNull(backOf("run"), "the main content lost its back with the pane open"))
        assertEquals(listOf<Any>(Stop), backStack.toList(), "the main content's back did not leave the page")
    }

    /** The supporting pane's own back closes it, and only it. */
    @Test
    fun theSupportingPanesBackClosesOnlyThePane() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Run, Conditions)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        press(assertNotNull(backOf("conditions"), "the supporting pane had no back"))
        assertEquals(listOf<Any>(Stop, Run), backStack.toList())
        assertNotNull(backOf("run"), "the main content, alone again, had no back")
    }

    /** The system's back closes the pane first. */
    @Test
    fun theSystemsBackClosesTheSupportingPaneFirst() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Run, Conditions)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        runOnUiThread { back.input.backCompleted() }
        waitForIdle()
        assertEquals(listOf<Any>(Stop, Run), backStack.toList())
    }

    /** At the root the main content has no back, with the pane open or not. */
    @Test
    fun atTheRootTheMainContentHasNoBackBesideItsPane() = runDesktopComposeUiTest(width = 1000, height = 700) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Run, Conditions)
        setContent { Display(back, backStack, twoPane = true) }
        waitForIdle()

        assertNull(backOf("run"), "the main content, at the root, offered a back")
    }

    /** On a phone the list is a page of its own again, and keeps the back of the page behind it. */
    @Test
    fun onOnePaneTheListKeepsItsBack() = runDesktopComposeUiTest(width = 400, height = 800) {
        val back = Back()
        val backStack = mutableStateListOf<Any>(Stop, Stops)
        setContent { Display(back, backStack, twoPane = false) }
        waitForIdle()

        press(assertNotNull(backOf("stops"), "on one pane the list lost its back"))
        assertEquals(listOf<Any>(Stop), backStack.toList())
    }
}
