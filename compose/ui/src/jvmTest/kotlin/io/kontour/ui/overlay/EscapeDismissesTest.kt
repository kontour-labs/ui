package io.kontour.ui.overlay

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.kontour.ui.components.text.SearchField
import io.kontour.ui.nav.NavBar
import io.kontour.ui.nav.NavSearch
import io.kontour.ui.nav.NavSearchState
import io.kontour.ui.nav.rememberNavSearchState
import io.kontour.ui.foundation.Text
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.theme.KontourTheme
import java.awt.ActiveEvent
import java.awt.Canvas
import java.awt.EventQueue
import java.awt.Toolkit
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Escape dismisses; it does not navigate.
 *
 * It closes the topmost overlay that takes back and goes no further: not to
 * the page's stack with nothing open, and not to a stack inside a sheet, which
 * closes whole. Back on the desktop is ⌘[ or Alt+← and a mouse's back button.
 * Raised 2026-12-05 for 0.5.8: *"it doesn't really make sense to have escape
 * as the global 'back' button"*. Until then Escape went down the whole back
 * tree, as Android's back does, and popped the page.
 *
 * The keys are sent to a focused node, as a person's would be. The Escape
 * Compose's desktop window makes a back of, when nothing is focused, is played
 * by the platform's dispatcher completing while an Escape is the AWT event
 * being dispatched — which is how `platformBackIsEscapeKey` tells it apart.
 */
@OptIn(ExperimentalTestApi::class)
class EscapeDismissesTest {

    private object PageInfo : NavigationEventInfo()

    /** The window's back dispatcher, which a test plays the platform through. */
    private class Platform {
        val dispatcher = NavigationEventDispatcher()
        val input = DirectNavigationEventInput().also { dispatcher.addInput(it) }
        val owner = object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher = dispatcher
        }

        /**
         * What Compose's window does with an Escape nothing took: completes a
         * back on this dispatcher while the key is the event being dispatched.
         */
        fun unfocusedEscape() {
            Toolkit.getDefaultToolkit().systemEventQueue.postEvent(EscapeBeingDispatched { input.backCompleted() })
            EventQueue.invokeAndWait { }
        }
    }

    /** An Escape key event that runs [block] as the event queue dispatches it. */
    private class EscapeBeingDispatched(private val block: () -> Unit) :
        KeyEvent(Canvas(), KEY_PRESSED, 0L, 0, VK_ESCAPE, CHAR_UNDEFINED), ActiveEvent {
        override fun dispatch() = block()
    }

    private class Fixture {
        var pageBacks = 0
        var dialog by mutableStateOf(false)
        var dismissible by mutableStateOf(true)
        var dialogDismissals = 0
        var sheet by mutableStateOf(false)
        var sheetDismissals = 0
        var sheetStack by mutableStateOf(0)
        var sheetStackBacks = 0
    }

    @Composable
    private fun Harness(platform: Platform, fixture: Fixture) {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides platform.owner) {
            KontourTheme(darkTheme = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    // The page: a handler of its own, as a navigation stack has.
                    NavigationBackHandler(
                        state = rememberNavigationEventState(PageInfo),
                        isBackEnabled = true,
                        onBackCompleted = { fixture.pageBacks++ },
                    )
                    Box(Modifier.fillMaxSize().testTag("page").focusable())
                    Dialog(
                        visible = fixture.dialog,
                        onDismissRequest = {
                            fixture.dialogDismissals++
                            fixture.dialog = false
                        },
                        dismissible = fixture.dismissible,
                    ) {
                        Box(Modifier.size(200.dp, 80.dp).testTag("dialog").focusable()) { Text("Delete this trip?") }
                    }
                    ModalBottomSheet(
                        visible = fixture.sheet,
                        onDismissRequest = {
                            fixture.sheetDismissals++
                            fixture.sheet = false
                        },
                    ) {
                        // A stack inside the sheet, with somewhere to go back to.
                        NavigationBackHandler(
                            state = rememberNavigationEventState(PageInfo),
                            isBackEnabled = fixture.sheetStack > 0,
                            onBackCompleted = {
                                fixture.sheetStackBacks++
                                fixture.sheetStack--
                            },
                        )
                        Box(Modifier.size(200.dp, 200.dp).testTag("sheet").focusable()) { Text("Stops") }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.escapeOn(tag: String) {
        onNodeWithTag(tag).requestFocus()
        waitForIdle()
        onNodeWithTag(tag).performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
    }

    @Test
    fun escapeWithNothingOpenDoesNotGoBack() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        escapeOn("page")
        assertEquals(0, fixture.pageBacks, "Escape on the page went back")
    }

    @Test
    fun escapeClosesADialogAndGoesNoFurther() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        fixture.dialog = true
        waitForIdle()
        escapeOn("dialog")
        assertEquals(1, fixture.dialogDismissals, "Escape did not close the dialog")
        assertEquals(0, fixture.pageBacks, "Escape reached the page as well")
    }

    @Test
    fun escapeStopsAtADialogThatMustBeAnswered() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        fixture.dismissible = false
        fixture.dialog = true
        waitForIdle()
        escapeOn("dialog")
        assertEquals(0, fixture.dialogDismissals, "Escape closed a dialog that may not be dismissed")
        assertEquals(0, fixture.pageBacks, "Escape went past the dialog to the page")
    }

    @Test
    fun escapeClosesASheetWholeOverTheStackInIt() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        fixture.sheet = true
        fixture.sheetStack = 2
        waitForIdle()
        escapeOn("sheet")
        assertEquals(1, fixture.sheetDismissals, "Escape did not close the sheet")
        assertEquals(0, fixture.sheetStackBacks, "Escape went back in the sheet's stack instead")
        assertEquals(0, fixture.pageBacks)
    }

    @Test
    fun backStillGoesBackInTheSheetsStack() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        fixture.sheet = true
        fixture.sheetStack = 1
        waitForIdle()
        runOnUiThread { platform.input.backCompleted() }
        waitForIdle()
        assertEquals(1, fixture.sheetStackBacks, "the platform's back no longer reached the stack in the sheet")
        assertEquals(0, fixture.sheetDismissals)
    }

    @Test
    fun anUnfocusedEscapeFromTheWindowOnlyDismisses() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        waitForIdle()
        platform.unfocusedEscape()
        waitForIdle()
        assertEquals(0, fixture.pageBacks, "the window's Escape popped the page")

        fixture.sheet = true
        fixture.sheetStack = 1
        waitForIdle()
        platform.unfocusedEscape()
        waitForIdle()
        assertEquals(1, fixture.sheetDismissals, "the window's Escape did not close the sheet")
        assertEquals(0, fixture.sheetStackBacks, "the window's Escape went back in the sheet's stack")
        assertEquals(0, fixture.pageBacks)
    }

    /** An app with no `OverlayHost` had its page popped by the window's Escape. */
    @Test
    fun anEscapeGoesNowhereWithNoOverlayHost() = runComposeUiTest {
        val platform = Platform()
        var backs = 0
        setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides platform.owner) {
                KontourTheme(darkTheme = false) {
                    NavigationBackHandler(
                        state = rememberNavigationEventState(PageInfo),
                        isBackEnabled = true,
                        onBackCompleted = { backs++ },
                    )
                }
            }
        }
        waitForIdle()
        platform.unfocusedEscape()
        waitForIdle()
        assertEquals(0, backs, "the window's Escape popped the page")
        runOnUiThread { platform.input.backCompleted() }
        waitForIdle()
        assertEquals(1, backs, "the platform's own back no longer reaches the page")
    }

    @Test
    fun escapeClearsASearchBeforeItClosesTheDialogItIsIn() = runComposeUiTest {
        val platform = Platform()
        var dismissals = 0
        val query = TextFieldState("quay")
        setContent {
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides platform.owner) {
                KontourTheme(darkTheme = false) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        Dialog(visible = true, onDismissRequest = { dismissals++ }) { SearchField(query) }
                    }
                }
            }
        }
        waitForIdle()
        val field = onNode(hasSetTextAction())
        field.requestFocus()
        waitForIdle()
        field.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals("", query.text.toString(), "Escape did not clear the search")
        assertEquals(0, dismissals, "the Escape that cleared the search closed the dialog as well")
        field.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(1, dismissals, "with nothing to clear, Escape did not close the dialog")
    }

    /** A bar's search says what was looked for once it is shut, so Escape shuts it with the words still in it. */
    @Test
    fun escapeShutsABarsSearchAndKeepsItsWords() = runComposeUiTest {
        lateinit var search: NavSearchState
        setContent {
            KontourTheme(darkTheme = false, reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) {
                    search = rememberNavSearchState()
                    NavBar { slot(weight = 1f) { NavSearch(search) } }
                }
            }
        }
        runOnIdle { search.expand() }
        waitForIdle()
        runOnIdle { search.text.edit { append("quay") } }
        val field = onNode(hasSetTextAction())
        field.requestFocus()
        waitForIdle()
        field.performKeyInput { pressKey(Key.Escape) }
        waitForIdle()
        assertEquals(false, search.expanded, "Escape did not shut the search")
        assertEquals("quay", search.text.text.toString(), "Escape threw away what was looked for")
    }

    @Test
    fun theBackShortcutGoesBack() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        onNodeWithTag("page").requestFocus()
        waitForIdle()
        val mac = System.getProperty("os.name").orEmpty().startsWith("Mac")
        onNodeWithTag("page").performKeyInput {
            if (mac) withKeyDown(Key.MetaLeft) { pressKey(Key.LeftBracket) } else withKeyDown(Key.AltLeft) { pressKey(Key.DirectionLeft) }
        }
        waitForIdle()
        assertEquals(1, fixture.pageBacks, "the back shortcut did not go back")
    }

    @Test
    fun theOtherPlatformsShortcutDoesNothing() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        onNodeWithTag("page").requestFocus()
        waitForIdle()
        val mac = System.getProperty("os.name").orEmpty().startsWith("Mac")
        onNodeWithTag("page").performKeyInput {
            // Alt+← on a Mac moves by a word, and ⌘[ means nothing on Windows.
            if (mac) withKeyDown(Key.AltLeft) { pressKey(Key.DirectionLeft) } else withKeyDown(Key.CtrlLeft) { pressKey(Key.LeftBracket) }
        }
        waitForIdle()
        assertEquals(0, fixture.pageBacks)
    }

    @Test
    fun theMouseBackButtonGoesBack() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        waitForIdle()
        onNodeWithTag("page").performMouseInput {
            press(MouseButton(MouseBackButton))
            release(MouseButton(MouseBackButton))
        }
        waitForIdle()
        assertEquals(1, fixture.pageBacks, "the mouse's back button did not go back")
    }

    @Test
    fun theMouseBackButtonClosesADialogAsBackDoes() = runComposeUiTest {
        val platform = Platform()
        val fixture = Fixture()
        setContent { Harness(platform, fixture) }
        fixture.dialog = true
        waitForIdle()
        // The page is shut from the tree behind a dialog: press at the root.
        onRoot().performMouseInput {
            press(MouseButton(MouseBackButton))
            release(MouseButton(MouseBackButton))
        }
        waitForIdle()
        assertEquals(1, fixture.dialogDismissals)
        assertFalse(fixture.pageBacks > 0)
    }

    private companion object {
        /** `PointerButton.Back`'s index. */
        const val MouseBackButton = 3
    }
}
