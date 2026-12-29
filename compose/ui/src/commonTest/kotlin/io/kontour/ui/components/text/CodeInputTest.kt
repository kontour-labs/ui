package io.kontour.ui.components.text

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** One text field over drawn boxes: what is typed, pasted and pressed in it, and what it tells the platform. */
@OptIn(ExperimentalTestApi::class)
class CodeInputTest {

    private val ComposeUiTest.input get() = onNode(hasSetTextAction())

    @Test
    fun aCodeIsReadOutOfHoweverItIsWritten() {
        assertEquals("123456", codeCharacters("123-456", allowLetters = false))
        assertEquals("1234", codeCharacters(" 12 ab 34\n", allowLetters = false))
        assertEquals("aB3", codeCharacters("aB-3 é中\uD83D\uDE8C", allowLetters = true))
        assertEquals("4821", codeCharacters("٤٨٢١", allowLetters = false), "a digit of any script is the one that was sent")
        assertEquals("4821", codeCharacters("４８２１", allowLetters = false))
    }

    @Test
    fun anEditIsTakenCutShortOrRefused() {
        fun after(text: String, inserted: String) = codeAfter(text, inserted, length = 6, allowLetters = false)
        assertEquals("123", after("123", "3"))
        assertNull(after("1234567", "7"), "a character with no box pushes none out")
        assertNull(after("12x", "x"))
        assertEquals("123456", after("12345678", "5678"), "a paste too long is cut short")
        assertEquals("654321", after("123456654-321", "654-321"), "a whole code takes the place of what is there")
        assertEquals("12345", after("12345", ""), "taking characters out is never refused")
    }

    @Test
    fun itsBoxesTakeColoursAndMeasurements() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                KontourTheme {
                    CodeInput(
                        state = TextFieldState(""),
                        length = 4,
                        shape = RectangleShape,
                        colours = TextFieldDefaults.colours(TextFieldVariant.Filled, container = Color.Red),
                        metrics = TextFieldDefaults.metrics().copy(minHeight = 70.dp),
                    )
                }
            }
        }
        val drawn = input.captureToImage()
        assertEquals(70, drawn.height)
        assertEquals(Color.Red, drawn.toPixelMap()[35, 35])
        assertEquals(Color.Red, drawn.toPixelMap()[3, 3], "a square corner was asked for")
    }

    @Test
    fun aWordWrittenAgainIsOnlyItsNewLetter() {
        assertEquals("c", changedPart("ab", "abc"))
        assertEquals("x", changedPart("ab", "axb"))
        assertEquals("", changedPart("abc", "ab"))
        assertEquals("abc", changedPart("", "abc"))
    }

    @Test
    fun typingFillsTheBoxesAndStopsAtTheLast() = runComposeUiTest {
        val state = TextFieldState()
        setContent { KontourTheme { CodeInput(state, length = 4, label = "PIN") } }
        for (key in "1x2-345") input.performTextInput(key.toString())
        assertEquals("1234", state.text.toString())
        input.performTextInputSelection(TextRange(1))
        input.performTextInput("9")
        assertEquals("1234", state.text.toString(), "one typed in the middle of a full code pushes none out")
    }

    @Test
    fun aPasteOrAutofillIsHeldToTheSameRules() = runComposeUiTest {
        val state = TextFieldState()
        setContent { KontourTheme { CodeInput(state) } }
        input.performTextInput("123-456")
        assertEquals("123456", state.text.toString())
        input.performTextInput(" 654 32100")
        assertEquals("654321", state.text.toString())
        assertEquals(TextRange(6), state.selection)
        input.performTextReplacement("111 222")
        assertEquals("111222", state.text.toString())
    }

    @Test
    fun lettersAreKeptAsTheyAreTypedWhereTheyAreAllowed() = runComposeUiTest {
        val state = TextFieldState()
        var allowed by mutableStateOf(true)
        setContent { KontourTheme { CodeInput(state, allowLetters = allowed) } }
        input.performTextInput("aB3")
        assertEquals("aB3", state.text.toString())
        allowed = false
        waitForIdle()
        assertEquals("3", state.text.toString(), "and are let go of when they aren't")
    }

    @Test
    fun aCodeSetFromOutsideIsPutRight() = runComposeUiTest {
        val state = TextFieldState("12-34-56-78")
        setContent { KontourTheme { CodeInput(state) } }
        waitForIdle()
        assertEquals("123456", state.text.toString())
        state.setTextAndPlaceCursorAtEnd("code 98")
        waitForIdle()
        assertEquals("98", state.text.toString())
        input.performTextInput("7")
        assertEquals("987", state.text.toString())
    }

    @Test
    fun itSaysOnceForEachTimeItIsFull() = runComposeUiTest {
        val state = TextFieldState("1234")
        val full = mutableListOf<String>()
        var length by mutableStateOf(4)
        setContent { KontourTheme { CodeInput(state, length = length, onComplete = { full += it }) } }
        waitForIdle()
        assertEquals(emptyList(), full, "not for the code it starts with")
        state.setTextAndPlaceCursorAtEnd("123")
        waitForIdle()
        input.performTextInput("9")
        waitForIdle()
        input.performTextInput("8")
        waitForIdle()
        assertEquals(listOf("1239"), full)
        input.performTextInput("5678")
        waitForIdle()
        assertEquals(listOf("1239", "5678"), full, "a whole code over another is another")
        length = 3
        waitForIdle()
        assertEquals("567", state.text.toString())
        assertEquals(listOf("1239", "5678"), full, "nobody filled in what a shorter code leaves")
    }

    @Test
    fun aPressOnAnyBoxGoesToTheNextToFill() = runComposeUiTest {
        val state = TextFieldState("123")
        setContent { KontourTheme { CodeInput(state, modifier = Modifier.width(400.dp)) } }
        for (x in listOf(0.02f, 0.3f, 0.95f)) {
            state.edit { selection = TextRange(0) }
            input.performTouchInput { click(Offset(width * x, height / 2f)) }
            waitForIdle()
            input.assertIsFocused()
            assertEquals(TextRange(3), state.selection, "touched at $x")
            state.edit { selection = TextRange(0) }
            input.performMouseInput { click(Offset(width * x, height / 2f)) }
            waitForIdle()
            assertEquals(TextRange(3), state.selection, "clicked at $x")
        }
    }

    @Test
    fun aMouseDraggedAcrossSelectsTheBoxesItCrosses() = runComposeUiTest {
        val state = TextFieldState("123456")
        setContent { KontourTheme { CodeInput(state, modifier = Modifier.width(400.dp)) } }
        input.performMouseInput {
            // From the first box's start to the middle of the gap after the third.
            moveTo(Offset(2f, height / 2f))
            press()
            moveTo(Offset(width * 0.3f, height / 2f))
            moveTo(Offset(width * 0.5f, height / 2f))
            release()
        }
        waitForIdle()
        assertEquals(TextRange(0, 3), state.selection)
    }

    @Test
    fun thePlatformIsToldItIsACodeFromAMessage() = runComposeUiTest {
        setContent {
            KontourTheme { CodeInput(TextFieldState("12"), enabled = false, label = "Code", errorMessage = "Expired") }
        }
        val config = onNodeWithContentDescription("Code").fetchSemanticsNode().config
        assertEquals(ContentType.SmsOtpCode, config.getOrNull(SemanticsProperties.ContentType))
        assertEquals(listOf("Code"), config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("Expired", config.getOrNull(SemanticsProperties.Error))
        assertTrue(SemanticsProperties.Disabled in config)
    }

    @Test
    fun aMaskedCodeIsNotReadOut() = runComposeUiTest {
        setContent { KontourTheme { CodeInput(TextFieldState("4821"), length = 4, masked = true) } }
        assertEquals("\u2022\u2022\u2022\u2022", input.fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text)
    }

    /** Eight boxes on the narrowest phone, at twice the type size, right to left. */
    @Test
    fun aLongCodeFitsANarrowPhoneAndGrowsWithItsText() = runComposeUiTest {
        var fontScale by mutableStateOf(1f)
        setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, fontScale),
                LocalLayoutDirection provides LayoutDirection.Rtl,
            ) {
                KontourTheme {
                    CodeInput(TextFieldState("12345678"), modifier = Modifier.width(288.dp), length = 8)
                }
            }
        }
        val before = input.getBoundsInRoot()
        assertTrue(before.width <= 288.dp, "eight boxes are ${before.width} wide in 288dp")
        fontScale = 2f
        waitForIdle()
        val after = input.getBoundsInRoot()
        assertTrue(after.width <= 288.dp)
        assertTrue(after.bottom - after.top > before.bottom - before.top, "the boxes grow with their text")
    }

    /** `1` has less ink than `8`, so where the ink is says which end the code starts from. */
    @Test
    fun aCodeRunsFromTheLeftInEveryLanguage() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                KontourTheme { CodeInput(TextFieldState("8"), modifier = Modifier.width(200.dp), length = 2) }
            }
        }
        val pixels = input.captureToImage().toPixelMap()
        fun ink(from: Int, until: Int): Int {
            val ground = pixels[pixels.width / 4, 6]
            // The middle of a box, clear of its edge.
            return (from until until).sumOf { x -> (pixels.height / 4 until pixels.height * 3 / 4).count { y -> pixels[x, y] != ground } }
        }
        val quarter = pixels.width / 8
        assertTrue(ink(quarter, quarter * 3) > 0, "the first character is in the box on the left")
        assertEquals(0, ink(quarter * 5, quarter * 7), "and the second box is empty")
    }

    /** On for half a second and off for half, from the moment something is typed, in the next box and no other. */
    @Test
    fun theNextBoxHasACaretThatBlinks() = runComposeUiTest {
        var caret = Color.Unspecified
        setContent {
            KontourTheme {
                caret = Theme.colours.accent.solid
                CodeInput(TextFieldState(), modifier = Modifier.width(400.dp), length = 4)
            }
        }
        input.performClick()
        waitForIdle()
        mainClock.autoAdvance = false
        /** Whether a box has a caret in it: its accent, well clear of its edge. */
        fun caretIn(box: Int): Boolean {
            val pixels = input.captureToImage().toPixelMap()
            val width = (pixels.width - 24) / 4 + 8
            return (12 until width - 20).any { x -> pixels[box * width + x, pixels.height / 2] == caret }
        }
        input.performTextInput("1")
        mainClock.advanceTimeBy(250)
        assertTrue(caretIn(1), "a caret in the box that is filled next")
        assertTrue(!caretIn(2))
        mainClock.advanceTimeBy(500)
        assertTrue(!caretIn(1), "and off half a second later")
        mainClock.advanceTimeBy(500)
        assertTrue(caretIn(1), "and on again")
    }

    @Test
    fun disabledItTakesNothing() = runComposeUiTest {
        val state = TextFieldState("12")
        setContent { KontourTheme { CodeInput(state, enabled = false, label = "Code") } }
        val field = onNodeWithContentDescription("Code")
        field.performClick()
        waitForIdle()
        assertEquals(false, field.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) ?: false)
        assertEquals("12", state.text.toString())
    }
}
