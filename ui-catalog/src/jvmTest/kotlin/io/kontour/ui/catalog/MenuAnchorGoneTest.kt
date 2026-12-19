package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.DropdownMenu
import io.kontour.ui.overlay.OverlayHost
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A menu closing as the page it belongs to is taken away leaves from where it
 * was, not from the window's top-left corner.
 *
 * Reported from Anyways for 0.5.15: a long press on a route's tag opens its
 * menu, and "view this route" closes the menu and opens the route. The stop
 * page went with the navigation's transition, which clips it, and the menu
 * "jumped up to the top left of the display before closing". A node clipped
 * out of sight has bounds in the root of `Rect.Zero`, and that was taken for
 * where the tag was.
 */
class MenuAnchorGoneTest {

    @Test
    fun aMenuWhoseAnchorIsClippedAwayLeavesFromWhereItWas() {
        var visible by mutableStateOf(true)
        var gone by mutableStateOf(false)
        var panel = Rect.Zero
        val seen = mutableListOf<Rect>()
        Scene(width = 800, height = 1600, reduceMotion = false) {
            OverlayHost(Modifier.fillMaxSize()) {
                // The page, in a clip as a navigation transition has it.
                Box(Modifier.fillMaxSize().clipToBounds().background(Color.White)) {
                    Box(Modifier.offset { IntOffset(if (gone) 2000 else 0, 0) }.fillMaxSize()) {
                        Box(Modifier.offset(x = 200.dp, y = 300.dp).size(120.dp, 40.dp)) {
                            DropdownMenu(
                                visible = visible,
                                onDismissRequest = { visible = false },
                                modifier = Modifier.reportBounds { panel = it },
                            ) {
                                item(label = "View this route", onClick = {})
                                item(label = "Timetable", onClick = {})
                            }
                        }
                    }
                }
            }
        }.use { scene ->
            scene.frames(40)
            val open = panel
            assertTrue(open.width > 0f, "the menu never opened")
            // Chosen: the menu closes and the page goes, together.
            visible = false
            gone = true
            repeat(30) { _ ->
                scene.frame()
                if (panel.width > 0f) seen += panel
            }
            val far = seen.filter { it.left < open.left - 40f || it.top < open.top - 40f }
            assertTrue(far.isEmpty(), "the menu left from somewhere else: open at $open, leaving at $far")
        }
    }
}
