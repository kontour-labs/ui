package io.kontour.ui.platform

import androidx.compose.ui.text.TextRange
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * When the element Compose 1.13 types through in a browser is set back to the
 * field's text: see `browserInputInStep`.
 *
 * ### What a browser does that this cannot
 *
 * The freeze itself is in a browser's DOM, which no test here has: the element
 * keeping a letter the field refused, and `setBaseAndExtent` throwing past its
 * end inside Compose's frame. That was reproduced, and the fix checked, on the
 * docs site in a headless Chrome: select all in the number field, type a letter,
 * press →. This is the decision the web code makes once Compose has had the
 * frame's edits, which is all of it that runs off the web.
 */
class BackingRepairTest {

    @Test
    fun aRefusedLetterIsTakenBackOut() {
        // "42" selected whole, then "x" typed: the browser put "x" in the
        // element and the number field refused it, so the state is unchanged.
        assertEquals(
            BackingRepair("42", 0, 2),
            backingRepair(dom = "x", composing = false, text = "42", selection = TextRange(0, 2)),
        )
    }

    @Test
    fun aLetterPastALimitIsTakenBackOut() {
        assertEquals(
            BackingRepair("abcd", 4, 4),
            backingRepair(dom = "abcde", composing = false, text = "abcd", selection = TextRange(4)),
        )
    }

    @Test
    fun anElementHoldingTheFieldsTextIsLeftAlone() {
        assertNull(backingRepair(dom = "421", composing = false, text = "421", selection = TextRange(3)))
    }

    @Test
    fun aWordBeingComposedIsLeftToTheInputMethod() {
        // Written over mid-composition, the reader's word would end under them.
        assertNull(backingRepair(dom = "42かな", composing = true, text = "42", selection = TextRange(2)))
    }

    @Test
    fun noElementNothingToDo() {
        assertNull(backingRepair(dom = null, composing = false, text = "42", selection = TextRange(2)))
    }

    @Test
    fun aBackwardSelectionIsWrittenForwards() {
        assertEquals(
            BackingRepair("hello", 1, 4),
            backingRepair(dom = "hellox", composing = false, text = "hello", selection = TextRange(4, 1)),
        )
    }
}
