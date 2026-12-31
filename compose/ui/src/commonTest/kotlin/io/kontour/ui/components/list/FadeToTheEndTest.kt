package io.kontour.ui.components.list

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The end's fade lifts over the last of the scroll and not before it. The lazy lists
 * measured to their last item, so padding after that was scrolled through with no fade,
 * and a grid whose last item is short lifted it while the one beside it was cut off.
 */
@OptIn(ExperimentalTestApi::class)
class FadeToTheEndTest {
    private val padding = PaddingValues(bottom = 40.dp)

    /** What the end's fade is with 12 pixels left to scroll, of a fade of 24, and then with none. */
    private fun ComposeUiTest.liftsAtTheEnd(content: @Composable () -> ScrollableState) {
        lateinit var state: ScrollableState
        setContent { state = content() }
        suspend fun fadeWith(left: Float): Float {
            state.scrollBy(100_000f)
            state.scrollBy(-left)
            return scrollFade(state, 24f, Orientation.Vertical).end
        }
        val seen = mutableListOf<Float>()
        for (left in listOf(12f, 0f)) {
            runOnIdle { }
            kotlinx.coroutines.test.runTest { seen += fadeWith(left) }
        }
        assertEquals(listOf(0.5f, 0f), seen)
    }

    @Test
    fun aListWithPaddingAfterIt() = runComposeUiTest {
        liftsAtTheEnd {
            rememberLazyListState().also { state ->
                LazyColumn(Modifier.size(100.dp), state, padding) { items(20) { Box(Modifier.height(30.dp)) } }
            }
        }
    }

    @Test
    fun aGridWhoseLastItemIsTheShortOne() = runComposeUiTest {
        liftsAtTheEnd {
            rememberLazyGridState().also { state ->
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.size(100.dp), state, padding) {
                    items(20) { Box(Modifier.height(if (it % 2 == 0) 60.dp else 30.dp)) }
                }
            }
        }
    }

    @Test
    fun aStaggeredGridWhoseLastItemIsNotTheLowest() = runComposeUiTest {
        liftsAtTheEnd {
            rememberLazyStaggeredGridState().also { state ->
                LazyVerticalStaggeredGrid(StaggeredGridCells.Fixed(2), Modifier.size(100.dp), state, padding) {
                    items(20) { Box(Modifier.height(if (it == 18) 90.dp else 30.dp)) }
                }
            }
        }
    }
}
