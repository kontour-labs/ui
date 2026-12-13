package io.kontour.ui.foundation

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `Text(autoSize = …)` shrinks a line to fit its room and keeps the rest of its
 * style. Asked for by Anyways for 0.5.13, which had its own `FitText` on
 * `BasicText` for a picture-in-picture window's lines.
 */
@OptIn(ExperimentalTestApi::class)
class TextAutoSizeTest {

    private var styleWeight: androidx.compose.ui.text.font.FontWeight? = null

    private fun laidOut(text: String, width: Int): Pair<TextLayoutResult, TextUnit> {
        var result: TextLayoutResult? = null
        var styleSize = TextUnit.Unspecified
        runComposeUiTest {
            setContent {
                KontourTheme {
                    val style = Theme.typography.titleSmall
                    styleSize = style.fontSize
                    styleWeight = style.fontWeight
                    Text(
                        text,
                        modifier = Modifier.width(width.dp),
                        style = style,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                        onTextLayout = { result = it },
                    )
                }
            }
            waitForIdle()
        }
        return result!! to styleSize
    }

    @Test
    fun aLineTooLongForItsRoomShrinks() {
        val (result, styleSize) = laidOut("Kings Park to Brisbane Central, platform 4", 120)
        val size = result.layoutInput.style.fontSize
        assertTrue(size.value < styleSize.value, "it stayed at $size, its style's $styleSize")
        assertEquals(styleWeight, result.layoutInput.style.fontWeight, "it lost its style's weight")
    }

    @Test
    fun aLineThatFitsKeepsItsStylesSize() {
        val (result, styleSize) = laidOut("Kings Park", 400)
        assertEquals(styleSize, result.layoutInput.style.fontSize)
    }
}
