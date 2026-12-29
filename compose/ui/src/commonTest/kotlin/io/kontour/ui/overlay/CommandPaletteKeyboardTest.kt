package io.kontour.ui.overlay

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.insert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kontour.ui.foundation.GroupPosition
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The keyboard path, which is the whole reason a palette exists.
 *
 * Nobody opens one of these with a mouse. A palette whose arrows or Enter are
 * wrong is a menu with extra steps, and every one of the failures below looks
 * completely correct on screen — the highlight moves, the list filters, and the
 * wrong thing runs.
 */
@OptIn(ExperimentalTestApi::class)
class CommandPaletteKeyboardTest {

    private class Fixture {
        val ran = mutableListOf<String>()
        var visible by mutableStateOf(true)
        val query = TextFieldState()
        var few by mutableStateOf(false)
    }

    @Composable
    private fun Harness(fixture: Fixture) {
        KontourTheme {
            OverlayHost(Modifier.fillMaxSize()) {
                CommandPalette(
                    visible = fixture.visible,
                    onDismissRequest = { fixture.visible = false },
                    query = fixture.query,
                    commands = remember {
                        listOf(
                            Command("plan", "Plan a trip", onAction = { fixture.ran += "plan" }),
                            Command("saved", "Saved trips", onAction = { fixture.ran += "saved" }),
                            Command("settings", "Settings", onAction = { fixture.ran += "settings" }),
                        )
                    }.let { if (fixture.few) it.take(2) else it },
                )
            }
        }
    }

    /** Enter runs whatever is highlighted, which starts at the top. */
    @Test
    fun enterRunsTheHighlightedCommand() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(listOf("plan"), fixture.ran)
        assertTrue(!fixture.visible, "running a command should close the palette")
    }

    /** Down moves the highlight, so Enter runs the second one. */
    @Test
    fun downThenEnterRunsTheSecondCommand() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.Enter)
        }
        waitForIdle()

        assertEquals(listOf("saved"), fixture.ran)
    }

    /**
     * Up from the first row wraps to the last.
     *
     * Kotlin's `%` keeps the sign of its left operand, so `(0 - 1) % 3` is `-1`,
     * not `2`. Without the `+ size` the highlight goes out of bounds on the
     * first keystroke anyone tries, and Enter then runs nothing at all — a
     * palette that looks alive and does nothing. Reverting that term fails here.
     */
    @Test
    fun upFromTheFirstRowWrapsToTheLast() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput {
            pressKey(Key.DirectionUp)
            pressKey(Key.Enter)
        }
        waitForIdle()

        assertEquals(listOf("settings"), fixture.ran)
    }

    /**
     * A keystroke that shrinks the list resets the highlight to the top.
     *
     * Arrow down to the third command, then type — the list is now one row long
     * and index 2 points at nothing. Enter either runs the wrong command or runs
     * none, and the user pressed it because the row they wanted was right there
     * under the highlight.
     *
     * Reverting the `LaunchedEffect(text) { highlighted = 0 }` fails this.
     */
    @Test
    fun typingResetsTheHighlightToTheTop() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
        }
        waitForIdle()

        // "trip" matches only "Plan a trip", so the stale index 2 is off the end.
        fixture.query.edit { replace(0, length, "trip") }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(
            listOf("plan"),
            fixture.ran,
            "after filtering, Enter should run the first match rather than a stale index",
        )
    }

    /**
     * Commands the app takes away leave the highlight on the last of what is left.
     *
     * With nothing typed there is no keystroke to put it back at the top. It was
     * off the end: Enter ran nothing, and the last row was announced as having it.
     */
    @Test
    fun commandsTakenAwayLeaveTheHighlightOnTheLast() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.DirectionUp) }
        waitForIdle()
        fixture.few = true
        waitForIdle()

        onNodeWithContentDescription("Saved trips, 2 of 2").assertExists()
        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertEquals(listOf("saved"), fixture.ran)
    }

    /** Escape closes it without running anything. */
    @Test
    fun escapeDismissesWithoutRunning() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.Escape) }
        waitForIdle()

        assertTrue(fixture.ran.isEmpty(), "escape ran ${fixture.ran}")
        assertTrue(!fixture.visible, "escape should close the palette")
    }

    /**
     * The highlight is said, not selected. It was published as the row being
     * selected, so every arrow told a screen reader a choice had been made, and
     * the field said nothing about where the arrows had got to.
     */
    @Test
    fun theHighlightIsAnnouncedAndNotPublishedAsSelected() = runComposeUiTest {
        val fixture = Fixture()
        setContent { Harness(fixture) }
        waitForIdle()

        onNodeWithContentDescription("Plan a trip, 1 of 3").assertExists()
        onNodeWithText("Plan a trip").performKeyInput { pressKey(Key.DirectionDown) }
        waitForIdle()

        onNodeWithContentDescription("Saved trips, 2 of 3").assertExists()
        onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertCountEquals(0)

        fixture.query.edit { insert(length, "zzz") }
        waitForIdle()
        onAllNodesWithContentDescription("No matching commands").assertCountEquals(1)
    }

    /** A heading over each group, the arrows straight past it, and none once something is typed. */
    @Test
    fun groupsAreHeadedUntilSomethingIsTyped() = runComposeUiTest {
        val fixture = Fixture()
        fun command(id: String, group: String?) = Command(id, "Go $id", onAction = { fixture.ran += id }, group = group)
        val commands = listOf(command("a", "Trips"), command("b", "Trips"), command("c", "Stops"), command("d", null))
        setContent {
            KontourTheme {
                OverlayHost(Modifier.fillMaxSize()) {
                    CommandPalette(
                        visible = fixture.visible,
                        onDismissRequest = { fixture.visible = false },
                        query = fixture.query,
                        commands = commands,
                    )
                }
            }
        }
        waitForIdle()
        val headings = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        onAllNodes(headings).assertCountEquals(2)
        onNodeWithText("Go a").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
        }
        waitForIdle()
        onNodeWithContentDescription("Go c, 3 of 4, Stops").assertExists()

        fixture.query.edit { insert(0, "Go") }
        waitForIdle()
        onAllNodes(headings).assertCountEquals(0)
        fixture.query.edit { replace(0, length, "") }
        waitForIdle()
        onNodeWithText("Go a").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionDown)
            pressKey(Key.Enter)
        }
        waitForIdle()
        assertEquals(listOf("c"), fixture.ran)
    }

    @Test
    fun onlyCommandsBesideEachOtherWithTheSameGroupAreOne() {
        val commands = listOf("Trips", "Trips", "", null, "Stops", "Trips")
            .mapIndexed { index, group -> Command("$index", "$index", onAction = {}, group = group) }
        assertEquals(
            listOf(
                GroupPosition.First to "Trips",
                GroupPosition.Last to "Trips",
                GroupPosition.First to null,
                GroupPosition.Last to null,
                GroupPosition.Only to "Stops",
                GroupPosition.Only to "Trips",
            ),
            commandPlaces(commands, grouped = true).map { it.position to it.group },
        )
        assertEquals(setOf(null), commandPlaces(commands, grouped = false).map { it.group }.toSet())
    }
}
