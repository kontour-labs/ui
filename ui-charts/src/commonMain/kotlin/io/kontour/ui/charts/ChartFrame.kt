package io.kontour.ui.charts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max
import kotlin.math.min

/** A tick label, measured, and the value it labels. */
internal class AxisLabel(val value: Double, val layout: TextLayoutResult)

/**
 * A rule up the plot's label, in a pin above the plot: [row] 0 sits on the
 * plot, and a pin that would touch one already in a row goes up a row.
 *
 * It holds the label's [layout], or for a rule with an icon `null` and the
 * icon's side as its [width], which is what the pin is laid out round.
 */
internal class RulePin(val layout: TextLayoutResult?, val row: Int, val width: Float = layout?.size?.width?.toFloat() ?: 0f)

/**
 * Where the plot goes once its labels are measured, and which labels there is
 * room for.
 *
 * Measured from the chart it will settle on, not from each frame of getting
 * there, so the plot does not breathe in and out as an animation passes
 * through labels of different widths. Labels that would touch are left out,
 * every other one, then every third: at 200% text a chart keeps fewer labels
 * rather than overlapping ones, and never turns them on their side.
 *
 * The plot's edges then ease from where they were drawn to where this puts
 * them, over the same move as the data: see [PlotInsets]. Raised 2026-10-17:
 * new data whose labels gained a digit moved the plot across in one frame,
 * under data that was still easing to its new height.
 */
internal class ChartFrame(
    val width: Float,
    val height: Float,
    val plot: Rect,
    val rtl: Boolean,
    val xLabels: List<AxisLabel>,
    val yLabels: List<AxisLabel>,
    val xTitle: TextLayoutResult?,
    val yTitle: TextLayoutResult?,
    /** Each rule's label, in the order of the chart's rules; `null` for a rule with none. */
    val ruleLabels: List<TextLayoutResult?>,
    /** Each rule's pin, for a rule up the plot with a label; `null` for any other. */
    val rulePins: List<RulePin?>,
    /** Each region's label, fitted to its width; `null` for one with none, or no room. */
    val regionLabels: List<TextLayoutResult?>,
    /** How tall a pin is, and the band of pins above the plot. */
    val pinHeight: Float,
    val pinBand: Float,
    val gap: Float,
    val xAxisAtBottom: Boolean,
    val yAxisAtStart: Boolean,
    /** A heat map's values, measured to be written in their cells, by cell; empty unless they are written. */
    val cellLabels: List<TextLayoutResult?> = emptyList(),
    /** The end axis's labels, down the edge across from the start axis's; empty with no end axis. */
    val yEndLabels: List<AxisLabel> = emptyList(),
    /** The end axis's title, in the top corner across from the start axis's. */
    val yEndTitle: TextLayoutResult? = null,
)

/**
 * How far in from each edge of the chart its plot sits, in pixels on the
 * screen: what a move eases between, so the plot narrows as a wider label
 * arrives rather than jumping. Every label is placed from the plot, so it
 * comes along.
 */
internal class PlotInsets(val left: Float, val top: Float, val right: Float, val bottom: Float)

internal val ChartFrame.insets: PlotInsets
    get() = PlotInsets(plot.left, plot.top, width - plot.right, height - plot.bottom)

/** This frame with its plot at [insets]: the labels are its own, placed from wherever the plot is. */
internal fun ChartFrame.withInsets(insets: PlotInsets): ChartFrame {
    val left = insets.left
    val top = insets.top
    val moved = Rect(left, top, max(left + 1f, width - insets.right), max(top + 1f, height - insets.bottom))
    if (moved == plot) return this
    return ChartFrame(
        width, height, moved, rtl, xLabels, yLabels, xTitle, yTitle,
        ruleLabels, rulePins, regionLabels, pinHeight, pinBand, gap, xAxisAtBottom, yAxisAtStart, cellLabels,
        yEndLabels, yEndTitle,
    )
}

/**
 * [from] eased to [to] by [fraction] of a move: [to] itself with nowhere to
 * come from. Held to the move's ends, as the data is, so a spring that
 * overshoots does not push the plot past where it settles.
 */
internal fun blendInsets(from: PlotInsets?, to: PlotInsets, fraction: Float): PlotInsets {
    if (from == null || fraction >= 1f) return to
    val f = fraction.coerceAtLeast(0f)
    fun mix(a: Float, b: Float) = a + (b - a) * f
    return PlotInsets(mix(from.left, to.left), mix(from.top, to.top), mix(from.right, to.right), mix(from.bottom, to.bottom))
}

/** Maps the chart's units onto [frame]'s plot, for one frame's axes. */
internal class Mapper(val frame: ChartFrame, val x: ResolvedAxis, val y: ResolvedAxis, private val yEnd: ResolvedAxis? = null) {
    private val plot = frame.plot

    /** This mapping, up the end axis where [onEnd] and there is one: for what [ChartScope.onEndAxis] put on it. */
    fun up(onEnd: Boolean): Mapper = if (onEnd && yEnd != null) endMapper else this

    private val endMapper: Mapper by lazy { Mapper(frame, x, yEnd ?: y) }

    fun px(value: Double): Float {
        val fraction = ((value - x.low) / x.span).toFloat()
        return if (frame.rtl) plot.right - fraction * plot.width else plot.left + fraction * plot.width
    }

    /** A category axis up runs top to bottom, in the order it reads; any other, bottom to top. */
    fun py(value: Double): Float {
        val fraction = ((value - y.low) / y.span).toFloat()
        return if (y.kind == AxisKind.Category) plot.top + fraction * plot.height else plot.bottom - fraction * plot.height
    }

    /** Pixels per unit across. */
    val unitX: Float get() = plot.width / x.span.toFloat()

    /** Pixels per unit up. */
    val unitY: Float get() = plot.height / y.span.toFloat()

    /** The value across at [offset]'s position. */
    fun xAt(offset: Offset): Double {
        val fraction = if (frame.rtl) (plot.right - offset.x) / plot.width else (offset.x - plot.left) / plot.width
        return x.low + fraction * x.span
    }

    /** The value up at [offset]'s position. */
    fun yAt(offset: Offset): Double {
        val fraction = if (y.kind == AxisKind.Category) (offset.y - plot.top) / plot.height else (plot.bottom - offset.y) / plot.height
        return y.low + fraction * y.span
    }
}

/**
 * Measures [chart]'s labels and places its plot in [width] by [height].
 *
 * @param gap The space between a label and the plot, and between two labels.
 */
internal fun layOutFrame(
    chart: ResolvedChart,
    width: Float,
    height: Float,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
    titleStyle: TextStyle,
    gap: Float,
    density: Density,
    layoutDirection: LayoutDirection,
    /** Whether a heat map's values are written in its cells: with patterns on, so it is read by more than its shades. */
    writeCells: Boolean = false,
): ChartFrame {
    val rtl = layoutDirection == LayoutDirection.Rtl
    val x = chart.x
    val y = chart.y
    val xAtBottom = x.position != ChartAxisPosition.Start
    val yAtStart = y.position != ChartAxisPosition.End

    fun measure(text: String, style: TextStyle, maxWidth: Int = Constraints.Infinity): TextLayoutResult =
        measurer.measure(
            text = text,
            style = style,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
            constraints = Constraints(maxWidth = maxWidth.coerceAtLeast(1)),
            layoutDirection = layoutDirection,
            density = density,
        )

    // Up the start edge: as wide as its widest label, but never more than two
    // fifths of the chart, for the long names of lying bars; with an end axis
    // across from it, three tenths each.
    val yEnd = chart.yEnd
    val yCap = (width * if (yEnd != null) 0.3f else 0.4f).toInt()
    fun labelsOf(axis: ResolvedAxis) = if (axis.showLabels) {
        axis.ticks.indices.map { i -> AxisLabel(axis.ticks[i], measure(axis.tickLabels[i], labelStyle, yCap)) }
    } else {
        emptyList()
    }
    val yMeasured = labelsOf(y)
    val yEndMeasured = yEnd?.let(::labelsOf).orEmpty()
    fun gutterOf(labels: List<AxisLabel>) = labels.maxOfOrNull { it.layout.size.width }?.let { it + gap } ?: 0f
    val yGutter = gutterOf(yMeasured)
    // Two titles over the plot share its width, each in its own corner.
    val titleRoom = if (yEnd?.title != null) (width / 2 - gap).toInt() else width.toInt()
    val yTitle = y.title?.let { measure(it, titleStyle, titleRoom) }
    val yEndTitle = yEnd?.title?.let { measure(it, titleStyle, titleRoom) }
    val xTitle = x.title?.let { measure(it, titleStyle, width.toInt()) }

    val labelHeight = (yMeasured + yEndMeasured).maxOfOrNull { it.layout.size.height }?.toFloat() ?: 0f
    // Across from the start axis: the end axis's labels, or a gap.
    val endPad = if (yEnd != null && yEndMeasured.isNotEmpty()) gutterOf(yEndMeasured) else gap
    val plotLeftLtr = if (yAtStart) yGutter else endPad
    val plotRightLtr = width - if (yAtStart) endPad else yGutter
    val plotWidth = max(1f, plotRightLtr - plotLeftLtr)

    // Across: a category's label gets its own band and no more.
    val band = if (x.kind == AxisKind.Category) (plotWidth / x.span.toFloat()).toInt() else Constraints.Infinity
    val xMeasured = if (x.showLabels) {
        x.ticks.indices.map { i -> AxisLabel(x.ticks[i], measure(x.tickLabels[i], labelStyle, band)) }
    } else {
        emptyList()
    }
    val xLabelHeight = xMeasured.maxOfOrNull { it.layout.size.height }?.toFloat() ?: 0f
    val xGutter = if (xMeasured.isEmpty()) 0f else xLabelHeight + gap
    val xTitleBand = xTitle?.let { it.size.height + gap / 2 } ?: 0f
    // The title over the value axis, a full gap clear of the top tick's label,
    // which is centred on the plot's top edge and so stands half above it. It
    // was half a gap from the plot instead, and the label reached up to it.
    val titleTop = listOfNotNull(yTitle, yEndTitle).maxOfOrNull { it.size.height + gap } ?: 0f
    val labelHalf = labelHeight / 2

    val left = if (rtl) width - plotRightLtr else plotLeftLtr
    val right = if (rtl) width - plotLeftLtr else plotRightLtr

    // Pins for the rules up the plot, laid out across before the plot's top is
    // known, which only the mapping up needs.
    val pinPad = gap / 2
    val across = Mapper(blankFrame(width, height, Rect(left, 0f, right, 1f), rtl, gap, xAtBottom, yAtStart), x, y)
    var pinHeight = 0f
    // An icon is a square as tall as a line of the labels, so an icon's pin
    // and a word's are one height and stack in the same rows.
    val iconSide by lazy { measure("0", labelStyle).size.height.toFloat() }
    val pinsByRule = chart.rules.map { rule ->
        val value = rule.x
        val label = rule.label
        if (value == null || rule.y != null) return@map null
        when {
            rule.icon != null -> RulePin(null, -1, iconSide) to value
            label.isNullOrBlank() -> null
            else -> RulePin(measure(label, labelStyle, (plotWidth / 3).toInt()), -1) to value
        }
    }
    val spans = pinsByRule.map { pin ->
        pin?.let { (content, value) ->
            val contentHeight = content.layout?.size?.height?.toFloat() ?: content.width
            pinHeight = max(pinHeight, contentHeight + pinPad)
            val pinWidth = content.width + pinPad * 2
            val start = pinStart(across.px(value), pinWidth, left, width)
            start to start + pinWidth
        }
    }
    val rows = stackPins(spans, pinPad)
    val rowCount = rows.maxOrNull()?.plus(1) ?: 0
    val pinBand = if (rowCount == 0) 0f else rowCount * (pinHeight + pinPad) + pinPad

    val top = if (xAtBottom) {
        titleTop + max(labelHalf, pinBand)
    } else {
        titleTop + labelHalf + xGutter + xTitleBand + pinBand
    }
    val bottom = height - if (xAtBottom) xGutter + xTitleBand else labelHalf
    val plot = Rect(left, top, right, max(top + 1f, bottom))

    val ruleLabels = chart.rules.map { rule ->
        if (rule.y == null) null else rule.label?.takeIf { it.isNotBlank() }?.let { measure(it, labelStyle, (plot.width / 2).toInt()) }
    }
    val rulePins = pinsByRule.mapIndexed { index, pin -> pin?.let { RulePin(it.first.layout, rows[index], it.first.width) } }
    val frame = blankFrame(width, height, plot, rtl, gap, xAtBottom, yAtStart)
    val mapper = Mapper(frame, x, y, yEnd)
    // A label that says what changed since the one before, a date or a year,
    // written again against the one kept before it: see [thinned].
    fun relabelling(axis: ResolvedAxis, maxWidth: Int): ((AxisLabel, AxisLabel?) -> AxisLabel)? =
        axis.labelAfter?.let { write ->
            { label, before ->
                val text = write(label.value, before?.value)
                if (text == label.layout.layoutInput.text.text) label else AxisLabel(label.value, measure(text, labelStyle, maxWidth))
            }
        }
    val regionLabels = chart.regions.map { region ->
        val label = region.label?.takeIf { it.isNotBlank() } ?: return@map null
        val span = regionRect(region, mapper.up(region.onEnd), chart)
        val room = (span.width - pinPad * 2).toInt()
        if (room < labelHeight) null else measure(label, labelStyle, room)
    }
    return ChartFrame(
        width = width,
        height = height,
        plot = plot,
        rtl = rtl,
        xLabels = thinned(xMeasured, gap, relabelling(x, band)) { label ->
            val centre = mapper.px(label.value)
            centre - label.layout.size.width / 2f to centre + label.layout.size.width / 2f
        },
        yLabels = thinned(yMeasured, gap / 2, relabelling(y, yCap)) { label ->
            val centre = mapper.py(label.value)
            centre - label.layout.size.height / 2f to centre + label.layout.size.height / 2f
        },
        xTitle = xTitle,
        yTitle = yTitle,
        ruleLabels = ruleLabels,
        rulePins = rulePins,
        regionLabels = regionLabels,
        pinHeight = pinHeight,
        pinBand = pinBand,
        gap = gap,
        xAxisAtBottom = xAtBottom,
        yAxisAtStart = yAtStart,
        cellLabels = if (writeCells) cellLabelsOf(chart) { measure(it, labelStyle) } else emptyList(),
        yEndLabels = thinned(yEndMeasured, gap / 2, yEnd?.let { relabelling(it, yCap) }) { label ->
            val centre = mapper.up(onEnd = true).py(label.value)
            centre - label.layout.size.height / 2f to centre + label.layout.size.height / 2f
        },
        yEndTitle = yEndTitle,
    )
}

/**
 * The frame a chart last laid out, kept with what it was laid out from, so
 * that a measure which changes none of that takes the same frame again rather
 * than measuring every label anew.
 *
 * Raised 2026-10-29 for 0.5.1: the plot is measured again whenever the place
 * selected changes, since its tooltip's probe is placed there, and each time
 * it laid the frame out from the start. A finger dragged along a line of
 * thirty days, or a mouse moved over it, measured every tick label, title and
 * rule label at each place it crossed, well past what the text measurer keeps,
 * so each one was laid out as a paragraph again: 26 frames laid out in a
 * 40-frame drag, now one.
 *
 * Fonts still arriving are the one thing outside these inputs that changes
 * what a label measures, so a frame measured in a font that has since loaded
 * is laid out again, as the text measurer's own cache does.
 */
internal class FrameCache {
    private var frame: ChartFrame? = null
    private var chart: ResolvedChart? = null
    private var width = 0f
    private var height = 0f
    private var measurer: TextMeasurer? = null
    private var labelStyle: TextStyle? = null
    private var titleStyle: TextStyle? = null
    private var gap = 0f
    private var density = 0f
    private var fontScale = 0f
    private var layoutDirection: LayoutDirection? = null
    private var writeCells = false

    /** [layOutFrame] for these, or the frame it gave last time for the same. */
    fun layOut(
        chart: ResolvedChart,
        width: Float,
        height: Float,
        measurer: TextMeasurer,
        labelStyle: TextStyle,
        titleStyle: TextStyle,
        gap: Float,
        density: Density,
        layoutDirection: LayoutDirection,
        writeCells: Boolean,
    ): ChartFrame {
        val last = frame
        if (
            last != null && chart === this.chart && width == this.width && height == this.height &&
            measurer === this.measurer && labelStyle == this.labelStyle && titleStyle == this.titleStyle &&
            gap == this.gap && density.density == this.density && density.fontScale == this.fontScale &&
            layoutDirection == this.layoutDirection && writeCells == this.writeCells && !last.fontsStale()
        ) {
            return last
        }
        val laidOut = layOutFrame(chart, width, height, measurer, labelStyle, titleStyle, gap, density, layoutDirection, writeCells)
        frame = laidOut
        this.chart = chart
        this.width = width
        this.height = height
        this.measurer = measurer
        this.labelStyle = labelStyle
        this.titleStyle = titleStyle
        this.gap = gap
        this.density = density.density
        this.fontScale = density.fontScale
        this.layoutDirection = layoutDirection
        this.writeCells = writeCells
        return laidOut
    }
}

/** Whether any of this frame's words were measured in a font that has loaded since. */
private fun ChartFrame.fontsStale(): Boolean {
    fun TextLayoutResult?.stale() = this != null && multiParagraph.intrinsics.hasStaleResolvedFonts
    return xLabels.any { it.layout.stale() } || yLabels.any { it.layout.stale() } || yEndLabels.any { it.layout.stale() } ||
        xTitle.stale() || yTitle.stale() || yEndTitle.stale() || ruleLabels.any { it.stale() } ||
        rulePins.any { it?.layout.stale() } || regionLabels.any { it.stale() } || cellLabels.any { it.stale() }
}

/**
 * Each of a heat map's cells' values, measured as its scale writes them; empty
 * for a chart with no cells. Measured from the chart it will settle on, as its
 * labels are, so the words do not change as the shades move.
 */
private fun cellLabelsOf(chart: ResolvedChart, measure: (String) -> TextLayoutResult): List<TextLayoutResult?> {
    val scale = chart.cells ?: return emptyList()
    val layer = chart.layers.firstOrNull { it.mark.kind == MarkKind.Cell } ?: return emptyList()
    return layer.values.map { value -> if (value.isNaN()) null else measure(scale.write(value)) }
}

/** A frame with only its plot, for mapping before the labels are in. */
private fun blankFrame(width: Float, height: Float, plot: Rect, rtl: Boolean, gap: Float, xAtBottom: Boolean, yAtStart: Boolean) =
    ChartFrame(
        width, height, plot, rtl, emptyList(), emptyList(), null, null, emptyList(), emptyList(), emptyList(),
        0f, 0f, gap, xAtBottom, yAtStart,
    )

/**
 * The row each pin goes in, from where it starts to where it ends across, `null`
 * for a rule with no pin, which is given row -1. Taken from the start of the
 * plot, each pin goes in the lowest row it would not touch the last pin of,
 * with [pad] between, and in a new row above them where it would touch them all.
 */
internal fun stackPins(spans: List<Pair<Float, Float>?>, pad: Float): IntArray {
    val rows = IntArray(spans.size) { -1 }
    val rowEnds = mutableListOf<Float>()
    spans.indices.filter { spans[it] != null }.sortedBy { spans[it]!!.first }.forEach { index ->
        val (start, end) = spans[index]!!
        var row = rowEnds.indexOfFirst { start >= it + pad }
        if (row < 0) {
            rowEnds += end
            row = rowEnds.lastIndex
        }
        rowEnds[row] = end
        rows[index] = row
    }
    return rows
}

/** Where a pin [pinWidth] wide, centred on [centre], starts: inside the plot's start and the chart's far edge. */
internal fun pinStart(centre: Float, pinWidth: Float, plotLeft: Float, width: Float): Float =
    (centre - pinWidth / 2).coerceIn(min(plotLeft, width - pinWidth), max(0f, width - pinWidth))

/**
 * Where [region] is on the plot: its ends where it has them and the plot's
 * edges where it does not, a category's whole band on a category axis.
 */
internal fun regionRect(region: Region, m: Mapper, chart: ResolvedChart): Rect {
    val plot = m.frame.plot
    val xHalf = if (chart.x.kind == AxisKind.Category) 0.5 else 0.0
    val yHalf = if (chart.y.kind == AxisKind.Category) 0.5 else 0.0
    val (left, right) = if (region.xStart == null && region.xEnd == null) {
        plot.left to plot.right
    } else {
        val a = region.xStart?.let { m.px(it - xHalf) } ?: if (m.frame.rtl) plot.right else plot.left
        val b = region.xEnd?.let { m.px(it + xHalf) } ?: if (m.frame.rtl) plot.left else plot.right
        min(a, b) to max(a, b)
    }
    val (top, bottom) = if (region.yStart == null && region.yEnd == null) {
        plot.top to plot.bottom
    } else {
        // A category axis up runs top to bottom, so its start is at the top.
        val startEdge = if (chart.y.kind == AxisKind.Category) plot.top else plot.bottom
        val endEdge = if (chart.y.kind == AxisKind.Category) plot.bottom else plot.top
        val a = region.yStart?.let { m.py(if (chart.y.kind == AxisKind.Category) it - yHalf else it) } ?: startEdge
        val b = region.yEnd?.let { m.py(if (chart.y.kind == AxisKind.Category) it + yHalf else it) } ?: endEdge
        min(a, b) to max(a, b)
    }
    return Rect(
        left.coerceIn(plot.left, plot.right),
        top.coerceIn(plot.top, plot.bottom),
        right.coerceIn(plot.left, plot.right),
        bottom.coerceIn(plot.top, plot.bottom),
    )
}

/**
 * The labels that fit: every one if none touch, else every second, every third
 * and so on, so that what is left is evenly spaced rather than whichever
 * happened to fit first.
 *
 * Those kept are [relabelled] against the one kept before them, where an axis
 * says what has changed since, before they are tried: whether a label carries
 * its date or its year was decided against the tick before, and the one that
 * carried it could be left out.
 */
private fun thinned(
    labels: List<AxisLabel>,
    gap: Float,
    relabelled: ((AxisLabel, AxisLabel?) -> AxisLabel)?,
    extent: (AxisLabel) -> Pair<Float, Float>,
): List<AxisLabel> {
    if (labels.size < 2) return labels
    for (every in 1..labels.size) {
        val chosen = labels.filterIndexed { index, _ -> index % every == 0 }
        val kept = if (every == 1 || relabelled == null) chosen else chosen.mapIndexed { i, label -> relabelled(label, chosen.getOrNull(i - 1)) }
        val spans = kept.map(extent).sortedBy { it.first }
        val fits = spans.zipWithNext().all { (a, b) -> b.first - a.second >= gap }
        if (fits) return kept
    }
    return labels.take(1)
}
