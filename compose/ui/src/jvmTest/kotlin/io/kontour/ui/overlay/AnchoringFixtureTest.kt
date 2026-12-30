package io.kontour.ui.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.SquircleShape
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `design/fixtures/anchoring.json`, which the Svelte library's
 * `anchoring.test.ts` reads too: a menu, a popover or a tooltip opens on the
 * same side, at the same size and in the same place in both.
 *
 * `layouts` is asked of [AnchoredOverlayLayout] itself, laid out in a scene at
 * one pixel to the dp, because the order it decides in is written there and
 * nowhere a test could call it.
 */
class AnchoringFixtureTest {

    private val fixture = design("fixtures/anchoring.json")
    private val defaults = fixture["defaults"].entries()

    @Test
    fun sides() = each("sides") { case ->
        mapOf("resolved" to resolvedSide(case.side("side"), case.flag("rtl")).fixtureName)
    }

    @Test
    fun hostEdges() = each("hostEdges") { case ->
        val host = case.rect("host")
        val (width, height) = case.numbers("root").map { it.toInt() }
        val state = OverlayHostState()
        scene(width, height, {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset(host.left.dp, host.top.dp)
                        .requiredSize(host.width.dp, host.height.dp)
                        .trackHostOrigin(state),
                )
            }
        }) { it.render(0) }
        mapOf("edges" to state.edgesFromRoot.asList())
    }

    @Test
    fun rooms() = each("rooms") { case ->
        ResolvedSide.entries.associate {
            it.fixtureName to
                roomBeside(case.rect("anchor"), case.size("container"), it, case.int("gap"), case.int("margin"), case.insets("insets"))
                    .toDouble()
        }.let { mapOf("room" to it) }
    }

    @Test
    fun positions() = each("positions") { case ->
        val placed = positionAnchored(
            anchor = case.rect("anchor"),
            contentSize = case.size("content"),
            containerSize = case.size("container"),
            side = case.side("side"),
            alignment = case.alignment(),
            gap = case.int("gap"),
            margin = case.int("margin"),
            isRtl = case.flag("rtl"),
            insets = case.insets("insets"),
            keepSide = case["keepSide"]?.let { name -> ResolvedSide.entries.single { it.fixtureName == name } },
        )
        mapOf("placed" to mapOf("side" to placed.side.fixtureName, "x" to placed.x.toDouble(), "y" to placed.y.toDouble()))
    }

    @Test
    fun bounds() = each("bounds") { case ->
        mapOf(
            "bounds" to
                overlayConstraints(case.size("container"), case.int("margin"), case.int("minWidth"), case.insets("insets")).asList(),
        )
    }

    @Test
    fun budgets() = each("budgets") { case ->
        val (minWidth, maxWidth, maxHeight) = case["from"].items<Double?>().map { it?.toInt() ?: Constraints.Infinity }
        val from = Constraints(minWidth = minWidth, maxWidth = maxWidth, maxHeight = maxHeight)
        mapOf("bounds" to from.withinSideRoom(case.int("room"), case.flag("vertical")).asList())
    }

    @Test
    fun layouts() = each("layouts") { case -> laidOut(case) }

    @Test
    fun arrowInsets() = each("arrowInsets") { case ->
        val shape = (case["radius"] as Double?)?.let {
            val smoothing = (case["smoothing"] as Double?)?.toFloat()
            if (smoothing == null) RoundedCornerShape(it.dp) else SquircleShape(it.dp, smoothing)
        }
        mapOf("inset" to arrowInset(shape, case.size("content"), case.float("width"), Density(1f)).toDouble())
    }

    @Test
    fun arrows() = each("arrows") { case ->
        val at = case["placed"].entries()
        val placement = AnchoredPlacement(
            x = at.int("x"),
            y = at.int("y"),
            side = ResolvedSide.entries.single { it.fixtureName == at["side"] },
        )
        val content = case.size("content")
        val anchor = case.rect("anchor")
        val width = case.float("width")
        val height = case.float("height")
        val overlap = case.float("overlap")
        val inset = case.float("inset")
        // A panel of no size cuts nothing away: what is left is all there is to draw behind one.
        val nothing = Outline.Rectangle(Rect.Zero)
        var answer = emptyMap<String, Any?>()
        // A path is Skia's, which is there to be asked once there is a scene.
        scene(1, 1, {}) {
            answer = mapOf(
                "triangle" to arrowPath(placement, content, anchor, width, height, overlap, inset).corners(),
                "behind" to arrowMeetingPanel(placement, content, anchor, width, height, overlap, inset, nothing).corners(),
            )
        }
        answer
    }

    /** Lays a case out, and answers where its panel is and what it grows out of. */
    private fun laidOut(case: Map<String, Any?>): Map<String, Any?> {
        val container = case.size("container")
        fun words(of: Map<String, Any?>) = of["panel"].entries().let { Words(it.int("widest"), it.int("narrowest"), it.int("line")) }
        var panel by mutableStateOf(words(case))
        val host = OverlayHostState().apply { edgesFromRoot = case.insets("edges") }
        var anchor by mutableStateOf(case.rect("anchor"))
        var safeArea by mutableStateOf(case.insets("safeArea"))
        var progress by mutableStateOf(1f)
        var leaving by mutableStateOf(false)
        var whole: LayoutCoordinates? = null
        var placed: LayoutCoordinates? = null

        var answer = emptyMap<String, Any?>()
        scene(container.width.orRoom(), container.height.orRoom(), {
            CompositionLocalProvider(
                LocalOverlayHost provides host,
                LocalOverlayProgress provides { progress },
                LocalOverlayLeaving provides { leaving },
                LocalOverlaySafeArea provides WindowInsets(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom),
                LocalLayoutDirection provides if (case.flag("rtl")) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                Layout({
                    AnchoredOverlayLayout(
                        anchorInRoot = { anchor },
                        side = case.side("side"),
                        alignment = case.alignment(),
                        gap = case.int("gap").dp,
                        margin = case.int("margin").dp,
                        modifier = Modifier.onGloballyPositioned { whole = it },
                        arrow = (case["arrowHeight"] as Double?)?.let { ArrowSpec(Color.Black, height = it.dp) },
                        minWidth = ((case["minWidth"] as Double?) ?: 0.0).dp,
                        fromScale = StartScale,
                        minimumPanel = (case["minimumPanel"] as Double?)?.dp ?: AnchoredOverlayDefaults.MinimumPanel,
                        fitWhole = case.flag("fitWhole"),
                    ) {
                        Layout({}, Modifier.onGloballyPositioned { placed = it }, panel)
                    }
                }) { measurables, _ ->
                    val overlay = measurables.single().measure(Constraints(maxWidth = container.width, maxHeight = container.height))
                    layout(overlay.width, overlay.height) { overlay.place(0, 0) }
                }
            }
        }) { scene ->
            scene.render(0)
            case["changed"]?.entries()?.let { then ->
                if ("panel" in then) panel = words(then)
                if ("anchor" in then) anchor = then.rect("anchor")
                if ("safeArea" in then) safeArea = then.insets("safeArea")
                scene.render(8_000_000)
            }
            case["leaving"]?.entries()?.let { then ->
                leaving = true
                if ("anchor" in then) anchor = then.rect("anchor")
                if ("safeArea" in then) safeArea = then.insets("safeArea")
                scene.render(16_000_000)
            }
            val panelAt = checkNotNull(placed)
            val there = panelAt.localToRoot(Offset.Zero)
            // Drawn at half its size about its origin, a point is half-way to it.
            progress = 0f
            scene.render(32_000_000)
            val origin = (panelAt.localToRoot(Offset.Zero) - there * StartScale) / (1f - StartScale)
            val layer = checkNotNull(whole).size
            answer = mapOf(
                "placed" to listOf(there.x, there.y, there.x + panelAt.size.width, there.y + panelAt.size.height).map { it.toDouble() },
                "origin" to listOf(origin.x.toDouble() / layer.width, origin.y.toDouble() / layer.height),
            )
        }
        return answer
    }

    private fun scene(width: Int, height: Int, content: @Composable () -> Unit, use: (ImageComposeScene) -> Unit) {
        val scene = ImageComposeScene(width, height, Density(1f)) { KontourTheme(darkTheme = false, content = content) }
        try {
            use(scene)
        } finally {
            scene.close()
        }
    }

    /** Runs every case of a section, and holds what comes back to the entries of the case with the same names. */
    private fun each(section: String, answer: (Map<String, Any?>) -> Map<String, Any?>) {
        val cases = fixture[section].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 3, "only ${cases.size} cases of $section were read")
        for (case in cases) {
            for ((name, value) in answer(defaults + case)) {
                assertTrue(alike(case[name], value), "$section, ${case["why"]}: $name is $value, and the fixture says ${case[name]}")
            }
        }
    }

    private fun alike(wanted: Any?, measured: Any?): Boolean = when (wanted) {
        is Double -> measured is Double && abs(wanted - measured) < 0.002
        is List<*> -> measured is List<*> && wanted.size == measured.size && wanted.zip(measured).all { (a, b) -> alike(a, b) }
        is Map<*, *> -> measured is Map<*, *> && wanted.keys == measured.keys && wanted.all { (key, value) -> alike(value, measured[key]) }
        else -> wanted == measured
    }

    private companion object {
        const val StartScale = 0.5f
    }
}

/** A panel that wraps as words do: [widest] on one line, no narrower than [narrowest], each line [line] high. */
private class Words(val widest: Int, val narrowest: Int, val line: Int) : MeasurePolicy {
    fun heightAt(width: Int): Int = ceil(widest / maxOf(width, narrowest).toDouble()).toInt() * line

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width = widest.coerceIn(constraints.minWidth, constraints.maxWidth)
        return layout(width, heightAt(width).coerceAtMost(constraints.maxHeight)) {}
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = narrowest
    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int) = widest
    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = heightAt(width)
    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int) = heightAt(width)
}

private val ResolvedSide.fixtureName: String get() = name.lowercase()

private fun Map<String, Any?>.flag(name: String): Boolean = this[name] == true
private fun Map<String, Any?>.float(name: String): Float = (this[name] as Double).toFloat()
private fun Map<String, Any?>.int(name: String): Int = (this[name] as Double).toInt()
private fun Map<String, Any?>.numbers(name: String): List<Float> = this[name].items<Double>().map { it.toFloat() }
private fun Map<String, Any?>.side(name: String): OverlaySide = OverlaySide.entries.single { it.name.lowercase() == this[name] }
private fun Map<String, Any?>.alignment(): OverlayAlignment =
    OverlayAlignment.entries.single { it.name.lowercase() == this["alignment"] }

/** Left, top, right, bottom. */
private fun Map<String, Any?>.rect(name: String): Rect = numbers(name).let { (left, top, right, bottom) -> Rect(left, top, right, bottom) }

private fun Map<String, Any?>.insets(name: String): AnchorInsets =
    if (name in this) rect(name).let { AnchorInsets(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) } else AnchorInsets.None

/** Width and height, `null` for one with no end. */
private fun Map<String, Any?>.size(name: String): IntSize =
    this[name].items<Double?>().map { it?.toInt() ?: Constraints.Infinity }.let { (width, height) -> IntSize(width, height) }

private fun AnchorInsets.asList() = listOf(left, top, right, bottom).map { it.toDouble() }

private fun Constraints.asList(): List<Double?> =
    listOf(minWidth, maxWidth, maxHeight).map { if (it == Constraints.Infinity) null else it.toDouble() }

private fun Int.orRoom(): Int = if (this == Constraints.Infinity) 1000 else this

/** Every corner, by x and then y: where a path starts, and which way round it goes, is Skia's to choose. */
private fun Path.corners(): List<List<Double>> = buildList {
    for (segment in this@corners) {
        when (segment.type) {
            PathSegment.Type.Move -> add(segment.points.toList())
            PathSegment.Type.Line -> add(segment.points.takeLast(2))
            else -> {}
        }
    }
}.map { corner -> corner.map { assertFinite(it) } }.distinct().sortedWith(compareBy({ it[0] }, { it[1] }))

private fun assertFinite(value: Float): Double = value.toDouble().also { assertEquals(it, it, "a corner that is nowhere") }
