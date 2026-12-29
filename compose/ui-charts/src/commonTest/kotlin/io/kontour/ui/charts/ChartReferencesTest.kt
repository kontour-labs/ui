package io.kontour.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.FillPattern
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Tone
import io.kontour.ui.locale.LocaleFormats
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a chart says beside its data: a band's range, a region's span, a rule's
 * place, and the pins that keep a run of events' labels apart.
 */
class ChartReferencesTest {

    private val formats = LocaleFormats.english()
    private val strings = ChartStrings()

    private class Week(val week: Int, val low: Int, val high: Int)

    private val ahead = listOf(Week(10, 690, 690), Week(20, 700, 730), Week(30, 710, 770))

    private fun <X : Any, Y : Any> chart(x: ChartAxis<X>, y: ChartAxis<Y>, content: ChartScope<X, Y>.() -> Unit): ResolvedChart =
        resolve(ChartRecorder(x, y).apply(content).build(), x, y, formats)

    private fun summary(chart: ResolvedChart) = chartSummary(chart, strings, formats, { it.joinToString(". ") }, null)

    @Test
    fun aBandIsAnAreaFromItsFootToItsTop() {
        val resolved = chart(ChartAxis.number(), ChartAxis.number()) {
            band(ahead, x = { it.week }, yStart = { it.high }, yEnd = { it.low })
        }
        val band = resolved.layers.single()
        // Given high first, it is the same band.
        assertContentEquals(doubleArrayOf(690.0, 700.0, 710.0), band.base)
        assertContentEquals(doubleArrayOf(690.0, 730.0, 770.0), band.up)
        assertTrue(resolved.y.high >= 770.0, "the axis takes in the top of the band: ${resolved.y.high}")
        assertTrue(resolved.y.low > 0.0, "a band is not measured from zero, as a bar is: ${resolved.y.low}")
    }

    @Test
    fun aBandIsSaidAndTabledAsItsRange() {
        val content: ChartScope<Number, Number>.() -> Unit = {
            band(ahead, x = { it.week }, yStart = { it.low }, yEnd = { it.high }, series = { ChartSeries("Likely") })
        }
        val resolved = chart(ChartAxis.number(), ChartAxis.number(), content)
        val places = placeDescriptions(resolved, strings, formats)
        assertEquals("20: Likely, 700 to 730", places[1].text)
        val table = chartTable(resolved, strings, formats)
        assertEquals(listOf("710 to 770"), table.rows[2].cells)
    }

    /**
     * Taken for an end left out, which runs to the edge, a category the axis hasn't got
     * shaded the whole chart, and a rule at one was said with nowhere to be.
     */
    @Test
    fun aRuleOrARegionAtACategoryTheAxisHasNotGotIsNotThere() {
        val lines = listOf("Fremantle", "Mandurah", "Yanchep")
        val resolved = chart(ChartAxis.category(categories = lines), ChartAxis.number()) {
            bar(lines, x = { it }, y = { it.length })
            region(xStart = "Airport", xEnd = "Airport", label = "Closed")
            region(xStart = "Mandurah", xEnd = "Airport", label = "Half closed")
            rule(x = "Airport", label = "Works")
            rule(y = Double.NaN, label = "Average")
            region(xStart = "Mandurah", label = "Late")
            rule(x = "Yanchep", label = "New")
        }
        assertEquals(listOf<String?>("Late"), resolved.regions.map { it.label })
        assertEquals(1.0, resolved.regions.single().xStart)
        assertEquals(null, resolved.regions.single().xEnd)
        assertEquals(listOf<String?>("New"), resolved.rules.map { it.label })
        val said = summary(resolved)
        for (gone in listOf("Closed", "Half closed", "Works", "Average")) assertTrue(gone !in said, "$gone is said: $said")
    }

    @Test
    fun aRegionWidensTheAxisAndIsSaidWithItsSpan() {
        val resolved = chart(ChartAxis.number(), ChartAxis.number()) {
            line(ahead, x = { it.week }, y = { it.low })
            region(xStart = 13, xEnd = 40, label = "Forecast")
            rule(y = 700, label = "Target")
            rule(x = 12, label = "Launch")
            region(xStart = 12, xEnd = 13)
        }
        assertTrue(resolved.x.high >= 40.0, "the axis runs on to the region's end: ${resolved.x.high}")
        val said = summary(resolved)
        assertTrue("Forecast, 13 to 40" in said, said)
        assertTrue("Target, 700" in said, said)
        assertTrue("Launch, 12" in said, said)
    }

    /**
     * Two events close together: the second's pin would touch the first's, so
     * it goes up a row; the third is clear of both and back on the plot.
     */
    /** It lost both for the length of a move, and its pin turned to its label in the axis's colour and back. */
    @Test
    fun aRuleKeepsItsIconAndItsToneWhileTheChartMoves() {
        val icon = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).build()
        fun withRiders(riders: Int) = chart(ChartAxis.number(), ChartAxis.number()) {
            line(listOf(1, 2, 3), x = { it }, y = { it * riders })
            rule(x = 2, label = "Outage", icon = icon, tone = Tone.Warning)
        }
        val moving = interpolate(withRiders(10), withRiders(200), 0.5f).rules.single()
        assertEquals(icon, moving.icon)
        assertEquals(Tone.Warning, moving.tone)
    }

    @Test
    fun pinsThatWouldTouchStandOneOnAnother() {
        val rows = stackPins(listOf(0f to 40f, null, 30f to 70f, 100f to 140f, 35f to 60f), pad = 4f)
        assertContentEquals(intArrayOf(0, -1, 1, 0, 2), rows)
    }

    @Test
    fun aPinIsKeptInsideTheChart() {
        assertEquals(0f, pinStart(centre = 5f, pinWidth = 40f, plotLeft = 0f, width = 300f))
        assertEquals(260f, pinStart(centre = 295f, pinWidth = 40f, plotLeft = 0f, width = 300f))
        assertEquals(30f, pinStart(centre = 50f, pinWidth = 40f, plotLeft = 0f, width = 300f))
    }

    /** How many pixels of a region are darker than its wash, which is every one that is hatching or edge. */
    @OptIn(ExperimentalTestApi::class)
    private fun inked(style: SeriesStyle): Int {
        var count = 0
        runComposeUiTest {
            setContent {
                KontourTheme(darkTheme = false, reduceMotion = true) {
                    Chart(
                        xAxis = ChartAxis.number(),
                        yAxis = ChartAxis.number(),
                        modifier = Modifier.background(Color.White).size(300.dp, 200.dp),
                        colours = ChartDefaults.colours(series = listOf(Color.Transparent), grid = Color.Transparent, axis = Color.Transparent),
                        showLegend = false,
                        showPatterns = false,
                        animateData = false,
                    ) {
                        line(listOf(0, 10), x = { it }, y = { it })
                        region(xStart = 3, xEnd = 7, style = style)
                    }
                }
            }
            val pixels = onRoot().captureToImage().toPixelMap()
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                val it = pixels[x, y]
                if (it.blue - it.red > 0.25f) count++
            }
        }
        return count
    }

    @Test
    fun aRegionIsHatchedAndEdgedInItsOwnColour() {
        val blue = SeriesStyle(colour = Color(0xFF0000FF))
        assertEquals(0, inked(blue), "a wash and nothing more")
        assertEquals(0, inked(blue.copy(symbol = PointSymbol.Square)), "a region has no points")
        val hatched = inked(blue.copy(pattern = FillPattern.Diagonal))
        assertTrue(hatched > 200, "hatched: $hatched")
        val solid = inked(blue.copy(line = LinePattern.Solid))
        val dashed = inked(blue.copy(line = LinePattern.Dashed))
        assertTrue(dashed in 50 until solid, "edged: $dashed of $solid dashed")
    }
}
