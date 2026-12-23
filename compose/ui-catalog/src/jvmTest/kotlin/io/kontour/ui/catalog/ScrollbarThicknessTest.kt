package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.Scrollbar
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A [Scrollbar] is as thick as it is told to be.
 *
 * The bar was as wide as a hovered thumb, 10dp, and then had 4dp of margin taken
 * off each side, so what was drawn was 2dp across whatever `thickness` said.
 * Found porting it to Svelte for 0.6.0.
 */
class ScrollbarThicknessTest {

    @Test
    fun theThumbIsAsThickAsItIsTold() {
        assertEquals(6, thumbWidth(6.dp), "the thickness it has by itself")
        assertEquals(9, thumbWidth(9.dp), "one it was given")
    }

    /** How far across the thumb is drawn, in dp, half way down it. */
    private fun thumbWidth(thickness: Dp): Int {
        Scene(width = 120, height = 400) {
            CompositionLocalProvider(LocalInputModality provides InputModality.Mouse) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    val scroll = rememberScrollState()
                    Column(Modifier.verticalScroll(scroll)) {
                        repeat(20) { Box(Modifier.fillMaxWidth().height(40.dp)) }
                    }
                    Scrollbar(scroll, Modifier.align(Alignment.CenterEnd), thickness = thickness)
                }
            }
        }.use { scene ->
            val image = scene.frames(30)
            val y = 60
            return (0 until image.width).count { x -> (image.getRGB(x, y) and 0xFFFFFF) != 0xFFFFFF } / 2
        }
    }
}
