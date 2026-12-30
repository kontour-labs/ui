package io.kontour.ui.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.getVelocityFromNanos
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
import io.kontour.ui.components.list.ThumbScrolls
import io.kontour.ui.components.list.thumbScrolling
import io.kontour.ui.foundation.HeadingPresses
import io.kontour.ui.interaction.RubberBand
import io.kontour.ui.theme.Motion
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext

/**
 * Where a sheet is, and where it is going.
 *
 * Built on foundation's `AnchoredDraggableState`, which already handles the
 * drag, the fling and the settle. What this adds is the part that is actually
 * specific to sheets: turning [SheetDetent]s into anchor positions as the
 * container and content resize, and handing scroll off between the sheet and
 * whatever scrolls inside it.
 *
 * ```kotlin
 * val sheet = rememberSheetState(
 *     detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Expanded),
 *     initialDetent = SheetDetent.Hidden,
 * )
 *
 * BottomSheet(sheet) {
 *     SheetHeader(Modifier.sheetPeekAnchor()) { +"Perth Underground" }
 *     LazyColumn { … }
 * }
 * ```
 */
@Stable
class SheetState internal constructor(
    detents: List<SheetDetent>,
    initialDetent: SheetDetent,
    internal val confirmDetentChange: (SheetDetent) -> Boolean,
) {
    init {
        require(detents.isNotEmpty()) { EmptyDetents }
        require(initialDetent in detents) {
            "initialDetent $initialDetent is not in $detents"
        }
    }

    /**
     * The positions this sheet may rest at.
     *
     * Reassignable, because which detents apply depends on what is in the sheet:
     * the map's location sheet has only Hidden and a peek, while its trip sheet
     * has four. Filtering the list beats defining a second sheet.
     */
    var detents: List<SheetDetent>
        get() = detentList
        // Checked on assignment rather than where it is read. This is a public
        // `var` whose KDoc recommends filtering the list, and a filter can match
        // nothing — so `state.detents = allDetents.filter { … }` used to succeed
        // and take the frame down some frames later inside `DragHandle`, where
        // `SheetHeader` reads `detents.last()`. A stack trace from there names
        // neither the assignment nor the filter.
        set(value) {
            require(value.isNotEmpty()) { EmptyDetents }
            detentList = value
        }

    private var detentList: List<SheetDetent> by mutableStateOf(detents)

    internal val anchoredState = AnchoredDraggableState(initialValue = initialDetent)

    /**
     * The detents that currently have an anchor.
     *
     * [confirmDetentChange] used to be `AnchoredDraggableState`'s
     * `confirmValueChange`, a veto consulted on every attempted move. That is
     * deprecated, and the replacement upstream asks for is this: do not refuse a
     * position, do not give it one. A refused detent then has nowhere for the
     * sheet to go, so a drag towards it meets the end of its travel instead of
     * following the finger down and springing back — which is what iOS does, and
     * the difference is felt rather than seen.
     *
     * **The settled detent is always in here**, whatever the predicate says, and
     * that is not a loophole. An anchor set that omits where the sheet actually
     * *is* has no offset for it, and the sheet resolves to `NaN`. It also makes
     * the one case this parameter exists for come out right on its own: a sheet
     * that starts [SheetDetent.Hidden] and refuses it opens from hidden — the
     * position it is already at — and once it has settled somewhere else, hidden
     * stops being a place it can be dragged back to.
     *
     * Derived rather than filtered on each read: this is read from layout, and
     * `updateAnchors` guards a per-frame rebuild behind a comparison that an
     * allocation in front of it would undo.
     */
    internal val allowedDetents: List<SheetDetent> by derivedStateOf {
        val settled = anchoredState.settledValue
        // **[detentList], not `detents`.** In an initialiser `detents` is the
        // constructor's parameter, which shadows the property, so this read the
        // list the state was made with for the whole of its life: a detent
        // assigned later never had an anchor, and the sheet would not go there
        // by code or by hand. Reported from an app that had made every sheet
        // with every detent it might need, since 0.4.3, to get round it.
        detentList.filter { it == settled || confirmDetentChange(it) }
    }

    /** Container height in pixels. Set by the sheet's layout. */
    internal var containerHeight by mutableFloatStateOf(0f)

    /**
     * Whether the user may put this sheet away themselves.
     *
     * Set by `ModalBottomSheet` from its `dismissible` parameter, and about the
     * *user* rather than the app: [hide] still works, because closing a sheet
     * the user must answer is exactly what the app does once they have answered
     * it. So [SheetDetent.Hidden] stays in the anchors and only [dragFloor]
     * knows the difference.
     *
     * It has to live here rather than in the sheet composable because the two
     * things that need it — the drag and the list inside it — both reach the
     * sheet through this object.
     */
    internal var userDismissible by mutableStateOf(true)

    /**
     * How far the sheet has been pulled **above** its tallest detent, in pixels.
     *
     * `anchoredDraggable` clamps to its anchor range, so without this a sheet at
     * its top detent does not move at all under a finger still travelling
     * upward. Measured rather than assumed: dragged 292px past the top, the
     * offset stayed at 352.0 for every frame of the drag. That is the "too
     * rigid" — the sheet stops dead at a boundary the finger cannot feel.
     *
     * Subtracted from the offset at layout, so it is a purely visual stretch:
     * the anchors, the settled detent and everything derived from them are
     * untouched, and letting go springs it back to zero rather than settling
     * anywhere new.
     *
     * A [RubberBand], which is the library's primitive for exactly this and whose
     * arithmetic was written here in the first place — *"lifted here so the sheet
     * and the wheel picker share one, rather than the second one to want it
     * growing a copy"*. The sheet went on carrying the copy, and that is not a
     * tidiness point: the copy was the **single Euler step** the primitive was
     * rewritten to get rid of, which gives a different curve at 120Hz than at 60.
     * The library runs at 120 on an iPhone, so the sheet's own stretch was one of
     * the *"slightly different rubber-banding animations between each platform"*
     * that was reported. See [RubberBand.pull].
     */
    private val band = RubberBand()

    /** See [band]. Positive is upward, and the layout subtracts it. */
    internal val overshoot: Float get() = band.offset

    /**
     * How far the sheet is *drawn* above its detent, in pixels.
     *
     * [overshoot] is what the finger has pulled past the stop; this is how much
     * of that the sheet is allowed to show. They differ for a sheet that already
     * fills its container, which absorbs the pull and does not move — see
     * [canOvershoot].
     */
    internal val drawnOvershoot: Float get() = if (canOvershoot) overshoot else 0f

    /**
     * Whether a stretch above the top detent can be *seen*.
     *
     * A sheet already as tall as its container has nowhere to go: moving it up
     * lifts its bottom edge off the bottom of the screen and leaves a band of
     * background under it, which is the one thing a bottom sheet must never
     * show.
     *
     * It still absorbs the pull. This used to gate the absorbing as well as the
     * drawing, and the difference is the reported defect: a full-height sheet
     * dragged upward did nothing with the drag at all, so the gesture stayed
     * live, and the few pixels a finger travels back down as it leaves the glass
     * were a downward flick of several hundred pixels a second — enough to clear
     * `anchoredDraggable`'s velocity threshold and settle the sheet a detent
     * lower. Measured: a `Full` sheet dragged 660px up and released with 24px of
     * roll-off went to `half`, where the same 24px on its own left it exactly
     * where it was, and an `Expanded` sheet — which can stretch, and therefore
     * had a stretch to pay back — was unmoved by twice that.
     */
    internal val canOvershoot: Boolean
        get() {
            val tallest = highestAnchored(allowedDetents)
            return !tallest.isNaN() && tallest > 0.5f
        }

    /**
     * The offsets of the detents that are actually **in** the anchors.
     *
     * `positionOf` answers `NaN` for a detent that is not anchored, and two
     * detents that resolve to the same height leave only one of them anchored —
     * `resolveAnchors` drops the duplicate deliberately, because two anchors at
     * one offset make `settledValue` ambiguous. So `NaN` is an ordinary answer
     * here rather than an error, and a `minOfOrNull` over a list containing one
     * is `NaN`: every comparison against it is false, so the whole reading
     * collapses.
     *
     * That is not hypothetical and it is not small. A sheet whose peek anchor was
     * its only always-present content resolved `Expanded` to the same offset as
     * its peek, lost `Expanded` to the dedupe, and then reported `NaN` from
     * [lowestRestingOffset] — which took the floating sheet's landing arithmetic
     * with it, and [dragFloor] with that, so an undismissable sheet lost the very
     * floor it exists to have. One dropped anchor, three silent reversions.
     *
     * [SheetDetent.Hidden] is skipped: both of these are asked about where the
     * sheet can *be*, and hidden is where it goes to stop being anywhere. It
     * makes no difference to [canOvershoot] — hidden is the largest offset, so
     * it was never the smallest — except for a sheet whose only detent is hidden,
     * which now reports that it cannot be stretched, which is true.
     */
    private fun highestAnchored(detents: List<SheetDetent>): Float =
        extremeAnchored(detents, highest = true)

    /** See [highestAnchored]. The largest offset, which is the lowest on screen. */
    private fun lowestAnchored(detents: List<SheetDetent>): Float =
        extremeAnchored(detents, highest = false)

    /**
     * The resting detent the sheet is at, or as good as at, or null between two.
     *
     * At means within [ArrivedShare] of the way from the nearest other anchor:
     * a few pixels short of it, where a drag is taken to have got there.
     * [SheetDetent.Hidden] is never one: going there is a dismissal, which has a
     * threshold of its own rather than a place to arrive at.
     */
    internal fun detentArrivedAt(): SheetDetent? {
        val at = anchoredState.offset
        if (at.isNaN()) return null
        val anchors = anchoredState.anchors
        var nearest: SheetDetent? = null
        var nearestGap = Float.POSITIVE_INFINITY
        for (detent in detentList) {
            val position = anchors.positionOf(detent)
            if (position.isNaN()) continue
            val gap = abs(position - at)
            if (gap < nearestGap) {
                nearest = detent
                nearestGap = gap
            }
        }
        val here = nearest ?: return null
        if (here == SheetDetent.Hidden) return null
        val herePosition = anchors.positionOf(here)
        // The distance to the next anchor on the side the sheet is, or on
        // either side where it sits exactly on this one.
        var span = Float.POSITIVE_INFINITY
        for (detent in detentList) {
            if (detent == here) continue
            val position = anchors.positionOf(detent)
            if (position.isNaN() || position == herePosition) continue
            val sameSide = at == herePosition || (position - herePosition) * (at - herePosition) > 0f
            if (sameSide) span = minOf(span, abs(position - herePosition))
        }
        if (span == Float.POSITIVE_INFINITY) return here
        return here.takeIf { nearestGap <= span * ArrivedShare }
    }

    private fun extremeAnchored(detents: List<SheetDetent>, highest: Boolean): Float {
        val anchors = anchoredState.anchors
        var found = Float.NaN
        for (detent in detents) {
            if (detent == SheetDetent.Hidden) continue
            val at = anchors.positionOf(detent)
            if (at.isNaN()) continue
            if (found.isNaN() || (if (highest) at < found else at > found)) found = at
        }
        return found
    }

    /**
     * Where [detent] puts the sheet's top edge, anchored or not.
     *
     * The anchors are the first answer and the arithmetic is the fallback, which
     * is the whole point: `resolveAnchors` drops a detent that lands on an offset
     * already taken, so a perfectly meaningful detent can be missing from the
     * anchors — and `positionOf` then says `NaN`, which is indistinguishable from
     * "nonsense" to every caller that asks. Recomputed, it says what it has
     * always meant: the offset the sheet would sit at, which is *also* the offset
     * of whichever anchor swallowed it.
     *
     * `NaN` only before the first layout, where nothing has been measured and
     * there is genuinely no answer.
     */
    internal fun offsetOf(detent: SheetDetent): Float {
        val anchored = anchoredState.anchors.positionOf(detent)
        if (!anchored.isNaN()) return anchored
        val density = anchorDensity ?: return Float.NaN
        if (containerHeight <= 0f) return Float.NaN
        return detentOffset(
            detent = detent,
            containerHeight = containerHeight,
            sheetHeight = resolvingHeight(),
            peekHeight = peekHeight,
            density = density,
            slotsHeight = slotsHeight,
        )
    }

    /**
     * How collapsed the sheet is, 0 to 1: 0 at its second-lowest resting size
     * and above, 1 at its lowest, and between in proportion to where it is —
     * a finger, a spring or a stretch alike. What carries a
     * [SheetPartPin.Collapsed] part to the top and fades the rest of the
     * content. 0 for a sheet with fewer than two sizes to be between, or before
     * there are anchors.
     */
    internal fun collapseFraction(): Float {
        // The two largest distinct offsets, in one pass: this is asked from the
        // draw pass and the placement of every frame the sheet moves, and the
        // filter, map, distinct and sort it was allocated five lists a call.
        var lowest = Float.NaN
        var next = Float.NaN
        for (detent in detents) {
            if (detent.id == SheetDetent.Hidden.id) continue
            val at = offsetOf(detent)
            if (at.isNaN()) continue
            when {
                lowest.isNaN() || at > lowest -> {
                    if (!lowest.isNaN()) next = lowest
                    lowest = at
                }
                at < lowest && (next.isNaN() || at > next) -> next = at
            }
        }
        if (lowest.isNaN() || next.isNaN() || lowest <= next) return 0f
        return ((offset - next) / (lowest - next)).coerceIn(0f, 1f)
    }

    /**
     * [collapseFraction], where the sheet's smallest size is its parts' —
     * [SheetDetent.parts] — and 0 where it is anything else. What veils the
     * content round the pinned parts: collapsed to its parts, the sheet is
     * those and nothing of what scrolls behind them; collapsed to a half, or a
     * peek, it is still the content it shows.
     */
    internal fun partsCollapseFraction(): Float {
        // In one pass, for the reason [collapseFraction] gives. The first of
        // equal offsets wins, as `maxByOrNull` had it.
        var lowest: SheetDetent? = null
        var lowestAt = Float.NaN
        for (detent in detents) {
            if (detent.id == SheetDetent.Hidden.id) continue
            val at = offsetOf(detent)
            if (at.isNaN()) continue
            if (lowestAt.isNaN() || at > lowestAt) {
                lowest = detent
                lowestAt = at
            }
        }
        return if (lowest?.id == SlotsDetentId) collapseFraction() else 0f
    }

    /**
     * Whether the sheet is at [detent]'s height or above it, or on its way there.
     *
     * Compared by *position* rather than by index in the detent list, because a
     * list is written in whatever order a caller found convenient and two detents
     * can resolve to the same height.
     *
     * **Target, not settled**, so it answers as soon as a drag has committed
     * rather than once the sheet has stopped. What reads it is
     * [SheetContentScope.part], and only to decide whether the part is in the
     * assistive tree: a part's *pixels* are not gated on anything, because the
     * sheet's own bottom edge is what hides them.
     */
    internal fun willReach(detent: SheetDetent): Boolean {
        val here = offsetOf(anchoredState.targetValue)
        val there = offsetOf(detent)
        if (here.isNaN() || there.isNaN()) return false
        // Offsets grow downward, so a taller sheet is a smaller number.
        return here <= there
    }

    /**
     * The density the anchors were last built against.
     *
     * Kept so [offsetOf] can resolve a detent the anchors do not have. A detent
     * is a `Density.(container, sheet) -> Float`, and every other caller of one
     * is inside a layout block that has a density to hand; this object is not,
     * so it keeps the one its anchors were built with. Null before the first
     * layout, which is the one time there is nothing to resolve against.
     */
    private var anchorDensity: Density? = null

    /**
     * The offset of the lowest detent that is somewhere to *be*, in pixels.
     *
     * `NaN` before there are anchors, and for a sheet whose only detent is
     * [SheetDetent.Hidden].
     *
     * The line between "short" and "leaving". Everything above it is the sheet at
     * one of its sizes; everything below it is the sheet on its way out, because
     * the only anchor down there is hidden. [dragFloor] is the same measurement
     * for a different question — what a *drag* may reach — so it consults
     * [allowedDetents] and gives up for a dismissable sheet. This one is about
     * where the sheet is rather than about what the user may do, so it reads the
     * whole list and answers the same whoever is moving it.
     */
    internal val lowestRestingOffset: Float get() = lowestAnchored(detents)

    /**
     * The offset of the highest detent the sheet can rest at: where its top is
     * when it is as far up as it goes, short of being stretched. `NaN` before
     * there are anchors. See [lowestRestingOffset].
     */
    internal val highestRestingOffset: Float get() = highestAnchored(detents)

    /**
     * How far through [morph] a floating sheet is with its top edge at [raw]: 0 at
     * or below `morph.from`, 1 at or above `morph.until`, and linear between.
     *
     * In offsets rather than detents so it reads the same for a finger, a spring and
     * a stretch above the top — whatever is moving the sheet, the morph is where the
     * sheet is. 0 for a null morph, before there are anchors, and for a sheet with
     * no step to morph across: `until` its lowest resting detent and `from` not
     * given, which leaves nothing below it to start from.
     *
     * **A default `from` is never nearer the top than [SheetEdgeMorph.nearTop].**
     * The step below the top is whatever the content makes it, and content a few dp
     * taller than `Half` made it a few dp: the whole morph happened in a frame of
     * any travel, reported as the expand-to-edge animation that "just snaps". It
     * appeared when the catalog's frame grew and its sheet's content landed just
     * above `Half`. So a step shorter than that starts the morph lower down, and a
     * sheet resting on such a detent — nearly at the top already — is nearly an
     * edge sheet. A `from` the caller gave is where they said.
     */
    internal fun edgeMorphFraction(morph: SheetEdgeMorph?, raw: Float): Float {
        if (morph == null) return 0f
        val until = morph.until?.let(::offsetOf) ?: highestAnchored(detents)
        if (until.isNaN()) return 0f
        val below = morph.from?.let(::offsetOf) ?: restingBelow(until)
        if (below.isNaN()) return nearTheTop(morph, until)
        val shortest = anchorDensity?.let { with(it) { morph.nearTop.toPx() } } ?: 0f
        val from = if (morph.from != null) below else maxOf(below, until + shortest)
        if (from <= until) return 0f
        return ((from - raw) / (from - until)).coerceIn(0f, 1f)
    }

    /**
     * The morph for a sheet with no step to morph across, decided by **where it
     * rests** — [resting], its one detent's offset — and not by where it is.
     *
     * Full if it rests at the top of the window, none if it rests further than
     * [SheetEdgeMorph.nearTop] below it, and between only for content that lands in
     * that last stretch. It used to follow the live offset over that stretch, which
     * was reported as the sheet "snapping" fully open near the top: a tall sheet
     * opened floating and changed shape in its last few frames. Decided by the rest,
     * it is one shape the whole way up and the whole way down.
     *
     * The top is [fullHeightTop], where a sheet whose content fills the window really
     * rests: the top of the container, for a sheet that can become an edge sheet.
     */
    private fun nearTheTop(morph: SheetEdgeMorph, resting: Float): Float {
        val density = anchorDensity ?: return 0f
        val top = fullHeightTop.takeUnless { it.isNaN() } ?: 0f
        val reach = with(density) { morph.nearTop.toPx() }
        // Half a pixel, so a sheet resting exactly at the top is fully there.
        if (reach <= 0f) return if (resting <= top + 0.5f) 1f else 0f
        return ((top + reach - resting) / reach).coerceIn(0f, 1f)
    }

    /**
     * Where a sheet whose content fills the window rests: the container less the
     * room the content is given. Written by the sheet's content measurement, which
     * is the one place that knows the insets. `NaN` until then.
     */
    internal var fullHeightTop by mutableFloatStateOf(Float.NaN)

    /**
     * The most room the content is given, in pixels: the window less the top
     * inset, for a sheet that can reach the top. Written beside [fullHeightTop].
     * `NaN` until then.
     */
    internal var contentCeiling by mutableFloatStateOf(Float.NaN)

    /**
     * The height the detents are resolved against: the content's, or, once the
     * content fills all the room it was given, the height of a sheet that full.
     *
     * The two differ by the status bar. Content that fills its room is measured
     * short of the container by the top inset, so its chrome can be padded below
     * the status bar, and resolved at that height `Expanded` stopped a status bar
     * short of the top. A sheet that full is meant to reach the top, so its
     * `Expanded` is [fullHeightTop]'s offset: the container's own top, with the
     * chrome padded down by `sheetTopInset`. No cycle: the content's room is a
     * constant, and nothing here feeds back into it.
     */
    private fun resolvingHeight(height: Float = (sheetHeight + roomCorrection).coerceAtLeast(sheetHeight)): Float {
        val ceiling = contentCeiling
        val top = fullHeightTop
        if (ceiling.isNaN() || top.isNaN() || ceiling <= 0f) return height
        return if (height >= ceiling - 0.5f) (containerHeight - top).coerceAtLeast(height) else height
    }

    /**
     * What the detents add to [sheetHeight]: the room floating controls are
     * kept for, less the room they take now, so the detents are resolved
     * against the content with all of that room whatever it is now, and never
     * less than the height measured. See [measured].
     */
    private var roomCorrection by mutableFloatStateOf(0f)

    /**
     * Where each detent the sheet can rest at would put it without the floating
     * controls' room, in the offset's terms. What decides whether they go in
     * at all, so the room they make can't decide it. See
     * `FloatingControlsRoom.progress`.
     *
     * Taken only from a measure with no room in it. Worked out by taking the
     * room off again, a sheet capped at the window lost the room from a height
     * that hadn't grown by it, seemed short enough for the controls to stay
     * above it, and sent them away, which gave it its height back: a layout
     * that went round within one frame for ever.
     */
    internal var restingWithoutRoom by mutableStateOf<Map<SheetDetent, Float>>(emptyMap())
        private set

    /**
     * The sheet's content has been measured at [height], [topRoom] of it the
     * room floating controls make at its top now.
     *
     * The detents are resolved against the content without that room and with
     * [reserve] in its place: all of the room, for a sheet the controls go
     * into. The room grows with the sheet over the last of its way up, and a
     * sheet sized to its content would otherwise see its tallest detent move
     * every frame of that. Moved detents are a rebuild, and a rebuild under a
     * running animation starts it again from a standstill: a sheet let go short
     * of its top stood still until the room had grown, then went the rest of
     * the way at once. Reserved, the detents stay put, and at the tallest the
     * room is all there, so the sheet's foot is at the window's.
     */
    internal fun measured(height: Float, density: Density, topRoom: Int = 0, reserve: () -> Int = { 0 }) {
        measuredTopRoom = topRoom
        sheetHeight = height
        if (topRoom == 0) {
            val resting = if (containerHeight <= 0f) emptyMap() else allowedDetents.filter { it != SheetDetent.Hidden }.associateWith { detent ->
                detentOffset(
                    detent = detent,
                    containerHeight = containerHeight,
                    sheetHeight = resolvingHeight(height),
                    peekHeight = peekHeight,
                    density = density,
                    slotsHeight = slotsHeight,
                )
            }
            if (resting != restingWithoutRoom) restingWithoutRoom = resting
        }
        // Never under the measured height: a capped sheet's is the window's
        // whatever the room, and it resolves as the window's.
        roomCorrection = (reserve() - topRoom).toFloat()
        updateAnchors(density)
    }

    /**
     * The room floating controls made at the top of the content when it was
     * last measured: see [measured]. Taken off the peek too, as [contentShift]
     * is: the room is only ever made at full height, never at the peek, and
     * counted, it moved the peek's anchor every frame it grew. Not state, for
     * [contentShift]'s reason.
     */
    private var measuredTopRoom = 0

    /**
     * The offset of the tallest resting detent, when **every** resting detent is
     * independent of the content — `Half`, a fraction, a height, a peek — and `NaN`
     * as soon as one is not.
     *
     * What the content is measured against. A sheet whose tallest detent is `Half`
     * shows half a window of content at most, and a list measured taller than that
     * has rows past the bottom of the window that no scrolling reaches. Only
     * detents that do not depend on the content can say so without a cycle — the
     * content's height is what `Expanded` resolves from — which is why one
     * content-dependent detent in the list turns this off.
     *
     * Tested rather than named: a detent is resolved against an empty sheet and a
     * window-tall one, and one that answers the same both times does not depend on
     * its content, whoever wrote it.
     */
    internal fun tallestFixedTop(): Float {
        val density = anchorDensity ?: return Float.NaN
        val container = containerHeight
        if (container <= 0f) return Float.NaN
        var top = Float.NaN
        for (detent in detents) {
            if (detent == SheetDetent.Hidden) continue
            val empty = detent.resolve(density, container, 0f)
            val full = detent.resolve(density, container, container)
            if (kotlin.math.abs(empty - full) > 0.5f) return Float.NaN
            val at = offsetOf(detent)
            if (at.isNaN()) return Float.NaN
            if (top.isNaN() || at < top) top = at
        }
        return top
    }

    /**
     * The nearest resting detent's offset below [offset] — the next larger one —
     * or `NaN` when there is none. [SheetDetent.Hidden] is not somewhere to rest.
     */
    private fun restingBelow(offset: Float): Float {
        val anchors = anchoredState.anchors
        var found = Float.NaN
        for (detent in detents) {
            if (detent == SheetDetent.Hidden) continue
            val at = anchors.positionOf(detent)
            // Half a pixel, so a detent that resolved onto the same offset as
            // `until` is not taken for the one below it.
            if (at.isNaN() || at <= offset + 0.5f) continue
            if (found.isNaN() || at < found) found = at
        }
        return found
    }

    /**
     * The furthest down a *drag* may take the sheet, in pixels of offset.
     *
     * `NaN` when there is nothing to stop at — which is the ordinary case, where
     * [SheetDetent.Hidden] is the bottom of the anchor range and a sheet dragged
     * to it is a sheet being put away.
     *
     * An undismissable sheet is the case this exists for. Hidden stays in the
     * anchors so [hide] still works, so `anchoredDraggable` will happily drag
     * the sheet to it — and what happened then is the whole of the report: the
     * sheet went all the way down, settled hidden, declined to tell the caller
     * because it is not dismissable, and was put back about a second later. Its
     * scrim faded out on the way, because the scrim follows [visibleFraction]
     * and the sheet really had gone. Measured: `vf` fell 1.0 → 0.36 across the
     * drag, reached 0.00005, reported `hidden`, and was back at 1.0 twenty
     * frames later without `onDismissRequest` ever being called.
     *
     * So the floor is the lowest detent a drag is *allowed* to settle at, and
     * past it the sheet stretches like it does above its top — same arithmetic,
     * other end.
     */
    internal val dragFloor: Float
        get() {
            if (userDismissible) return Float.NaN
            // Already away: nothing to hold it up, and a sheet mid-open would
            // otherwise be floored at wherever it happens to be.
            if (anchoredState.settledValue == SheetDetent.Hidden) return Float.NaN
            return lowestAnchored(allowedDetents)
        }

    /**
     * How much of a downward [delta] the sheet itself may take before [dragFloor].
     *
     * The rest is the caller's to stretch. Both the drag and the nested-scroll
     * connection ask, because a sheet with a form in it is dragged by its
     * content as often as by its handle and a floor only one of them respects is
     * not a floor.
     */
    internal fun roomBeforeFloor(delta: Float): Float {
        if (delta <= 0f) return delta
        val floor = dragFloor
        if (floor.isNaN()) return delta
        val current = anchoredState.offset
        if (current.isNaN()) return delta
        return minOf(delta, (floor - current).coerceAtLeast(0f))
    }

    /**
     * How far above the top detent the sheet may be pulled.
     *
     * A twelfth of the container: far enough to feel like the sheet answered the
     * finger, short enough that nobody mistakes it for a detent they have not
     * found yet.
     *
     * Approached rather than arrived at — a boundary that gives indefinitely is
     * not a boundary and one that arrives at a hard stop is the rigid boundary
     * again a few pixels further on. So it is the scale of the pull as much as its
     * ceiling: a finger travels about this far past the stop to get 63% of the way
     * out, twice that for 86%. See [RubberBand.pull].
     */
    internal val maxOvershoot: Float get() = containerHeight * OvershootShare

    /**
     * Takes [by] pixels of upward pull and returns how much of it was absorbed.
     *
     * Diminishing returns rather than a shorter track: each pixel of finger
     * moves the sheet less the further it has already been pulled, so the edge
     * feels like it is resisting. A linear stretch with a hard stop is the same
     * rigid boundary moved somewhere else.
     *
     * [maxOvershoot] is the stretch the sheet approaches and never reaches, which
     * is also the scale of the pull: a finger travels about that far past the stop
     * for 63% of it. It used to be a clamp the sheet arrived at, and an
     * exponential approach cannot overshoot — see [RubberBand.pull].
     */
    internal fun stretch(by: Float): Float {
        if (by <= 0f) return 0f
        return band.pull(by, maxOvershoot)
    }

    /**
     * The same, downward: [by] pixels of push below [dragFloor].
     *
     * [overshoot] is signed, and the layout subtracts it — so a negative one
     * moves the sheet down by exactly as much as a positive one moves it up, and
     * both ends spring back through the same [releaseOvershoot]. [by] is how hard
     * the finger is pushing, so it is positive here and the pull is not.
     */
    internal fun stretchDown(by: Float): Float {
        if (by <= 0f) return 0f
        return -band.pull(-by, maxOvershoot)
    }

    /**
     * Closes an open stretch at full rate, and returns how much of [by] it used.
     *
     * A finger coming back closes the gap it opened before the sheet itself
     * starts moving again; the other order slides the sheet away with the gap
     * still open, and one gesture produces two motions. Signed the way the
     * finger is: positive is downward.
     *
     * **The two frames are opposite**, which is the one thing to know about this
     * line. [overshoot] counts upward, because that is the direction a sheet is
     * stretched in and the layout subtracts it; a scroll delta counts downward,
     * because that is the direction a finger drags in. [RubberBand.payBack] works
     * in one frame throughout, so the delta is negated going in and the answer
     * negated coming out, and the sign convention this function documents is
     * unchanged for its callers.
     */
    internal fun payBackOvershoot(by: Float): Float = -band.payBack(-by)

    /** Springs the stretch back to nothing. */
    internal suspend fun releaseOvershoot(spec: AnimationSpec<Float>) = band.release(spec)

    /**
     * The content's own full height in pixels, for [SheetDetent.Expanded].
     *
     * **Every [SheetContentScope.part] is in it, at every detent.** A part used to
     * be left out while it was collapsed, and that closed a loop: `Expanded` is
     * this height, so a sheet whose parts were all gated resolved its tallest
     * detent to its *collapsed* height and could not be dragged any further. The
     * fix after that kept two numbers — what the column placed and what it would
     * place — so that revealing a part could not move an anchor. Both are gone
     * with the reveal: a part is laid out at its full height whatever the sheet is
     * doing, so this number does not depend on where the sheet is and there was
     * never anything for the second one to hold.
     */
    internal var sheetHeight by mutableFloatStateOf(0f)

    /**
     * How far down the sheet the peek anchor's *bottom edge* sits, in pixels.
     *
     * The distance from the top of the sheet, not the anchor's own height —
     * anything above the anchor counts too. The drag handle is the case that
     * makes the difference: a peek set to the header's height alone shows the
     * bottom of the sheet up to that height, which is the header minus the
     * handle, and the last line of the header is cut off.
     */
    internal val peekHeight: Float
        get() = if (peekContentHeight.isNaN()) 0f else peekContentHeight.coerceAtLeast(0f)

    /**
     * The peek anchor's bottom edge, in the **sheet's** coordinates.
     *
     * This used to be the difference between two positions in the root — the
     * anchor's bottom and the sheet's top — and that is a measurement of where
     * the sheet *is* as much as of how tall its header is. The two are reported
     * by separate `onGloballyPositioned` callbacks, and during a drag they are a
     * whole frame apart rather than a sub-pixel: the anchor fires first, with
     * the sheet's top from where the sheet was last frame, so the difference
     * came out short by however far the finger had travelled.
     *
     * A peek that changes is an [AnchorInputs] that changes, and every changed
     * input rebuilds the anchors — which pins the drag's target back to where
     * the gesture started. That was reported twice as a sheet hauled up past
     * every detent and dropping back to the lowest one on release.
     *
     * The sheet's offset is applied *above* the node these are measured
     * against, so in the sheet's own space the anchor does not move when the
     * sheet does. This is a measurement of the content and nothing else.
     */
    internal var peekContentHeight by mutableFloatStateOf(Float.NaN)

    /**
     * How tall the sheet is when it shows its header and its footer and nothing
     * else: the drag handle, the header, the footer, and the safe area under them
     * all — under the header too when there is no footer. What
     * [SheetDetent.parts] resolves to; `0` while the sheet has neither,
     * which leaves the detent its fallback.
     *
     * Measured by the sheet's own layout rather than from positions in the root,
     * for the reason [peekContentHeight] gives: it is a fact about the content,
     * and must not move while the sheet does.
     */
    internal var slotsHeight by mutableFloatStateOf(0f)

    /**
     * The two live layout nodes the peek is measured between.
     *
     * Held rather than sampled, because `onGloballyPositioned` fires
     * children-first and only when a position actually changes: the anchor
     * reports before the sheet it is inside, and on the first layout that is the
     * only report either of them makes. Sampling at the anchor's callback would
     * find the sheet unset and never get a second chance — which is how the peek
     * silently stayed at its fallback once before. `LayoutCoordinates` are live,
     * so whichever callback fires calls [measurePeek] and gets an answer taken
     * from the tree as it is now, not as it was when the other one fired.
     */
    internal var sheetCoordinates: LayoutCoordinates? = null
    internal var peekAnchorCoordinates: LayoutCoordinates? = null

    /**
     * Re-derives [peekContentHeight] from whichever of the two nodes is current.
     *
     * A no-op until both exist and both are still attached — a detached node
     * cannot be positioned against anything, and asking would throw.
     */
    internal fun measurePeek() {
        val sheet = sheetCoordinates ?: return
        val anchor = peekAnchorCoordinates ?: return
        if (!sheet.isAttached || !anchor.isAttached) return
        peekContentHeight =
            sheet.localPositionOf(anchor, Offset(0f, anchor.size.height.toFloat())).y - contentShift -
                (topRoomScroll?.roomAbove(anchor) ?: measuredTopRoom)
    }

    /**
     * How far `sheetTopInset` has the content pushed down inside the surface
     * this frame: the part of the status bar the sheet's top is under, `0`
     * below it. Written by that layout as it places the content.
     *
     * Taken off the peek, which is a fact about the content and has to stay one.
     * Measured against the surface with the shift in it, the peek grew a pixel
     * for every pixel the sheet climbed into the status bar — the content held
     * below the bar while the sheet's edge went on — and a changed peek is
     * changed anchors, rebuilt every frame of that climb. A rebuild with nothing
     * holding the drag, which is every drag a scroll in the content hands on,
     * snaps the sheet to the nearest anchor: the top, a status bar ahead of the
     * finger. *"it sorta jumps around a bit as you expand it to the top,
     * especially if it has scrolling content"*.
     *
     * Not snapshot state: it is read in the same frame it is written, by
     * [measurePeek] from a placement callback, and a write here must not ask
     * for another layout.
     */
    internal var contentShift: Int = 0

    /** Where the sheet has settled. Equals [targetDetent] once it stops moving. */
    val currentDetent: SheetDetent get() = anchoredState.settledValue

    /** Where it is heading. Changes the instant a drag passes the threshold. */
    val targetDetent: SheetDetent get() = anchoredState.targetValue

    /**
     * True while it is animating to a detent: sent there in code, settling after
     * a release, or carried by a throw of its handle or its surface.
     *
     * The throw is the part `AnchoredDraggableState.isAnimationRunning` leaves
     * out, and this used to be only that: a throw lands by a snapping fling inside
     * an untargeted drag, which Foundation does not count as an animation. So a
     * sheet flicked by its surface reported itself still for the whole of its
     * landing — and a finger laid on it on the way was not taken for a catch.
     */
    val isMoving: Boolean get() = anchoredState.isAnimationRunning || throwsInFlight > 0

    /**
     * How many throws of the sheet's own drag are carrying it: see [isMoving].
     * A count, because a throw caught by a new finger ends a frame after the
     * finger's own drag has begun, and that drag's throw may begin before it.
     */
    internal var throwsInFlight by mutableIntStateOf(0)

    /**
     * Whether the finger now on the sheet, or the last one, caught it moving and
     * then swiped across instead, to something inside it: see `sheetDrag`,
     * which sends the sheet on to where it was going once the finger lifts.
     * What that something flings at the end of the swipe reaches
     * [nestedScrollConnection] too, which settled a sheet caught between
     * detents at the nearest one and undid it. Cleared by the next finger.
     */
    internal var caughtAcross: Boolean = false

    /**
     * True while a **finger** is moving the sheet, as opposed to code.
     *
     * The signal `FeedbackIntent.DragThreshold`'s own documentation said was
     * missing, in as many words: [targetDetent] "changes the instant a drag
     * passes the threshold", which is exactly the moment worth reporting, and
     * nothing distinguished it from the same field changing because someone
     * called [animateTo]. A sheet that buzzes when it is opened programmatically
     * is worse than one that is silent, so the tick waited for this.
     *
     * Fed from the drag's `MutableInteractionSource` rather than from a flag the
     * gesture sets, because that is the one place the distinction already
     * exists: the sheet's drag emits `DragInteraction.Start` for a finger and
     * nothing at all for an animation.
     *
     * Covers the sheet's own drag — the handle, the surface — and not a list
     * inside it scrolled past its top, which reaches the sheet through the
     * nested-scroll connection: that is [movedByContent].
     */
    var draggedByHand: Boolean by mutableStateOf(false)
        internal set

    /**
     * Whether a finger on the sheet's content is moving the sheet: a list pulled
     * past its top, or pushed up before the sheet is open as far as it goes,
     * which hands its drag on to the sheet through nested scrolling. From the
     * first movement the sheet takes until the finger lifts.
     *
     * It was left out of [draggedByHand] on purpose, as a scroll being handed on
     * rather than a sheet being dragged, and so a sheet moved by its content was
     * silent: no tick as it reached a detent, and none as it landed. Reported in
     * November 2026 as *"sometimes in sheets, the haptics don't fire at all when
     * you drag to a new detent"*; the sometimes was where the finger began, and a
     * sheet full of a list is dragged by its list more often than by its handle.
     * A list scrolled inside the sheet, with the sheet still, is not this, and
     * stays quiet.
     */
    internal var movedByContent: Boolean by mutableStateOf(false)

    /**
     * Where the last release of the sheet — its handle, its surface or its
     * content let go — was sent, the moment the release chose it: what the
     * sheet's tick plays for, on the snap rather than on the landing. Null
     * from the next finger, and once the sheet has come to rest.
     *
     * The tick waited for the sheet to stop: *"it waits for the sheet to fully
     * settle before playing the haptic. it should play on the snap"*, raised
     * 2026-11-10 for 0.5.5. A settle on a gentle spring spends its last third
     * of a second creeping the final few pixels, and the tick came at the end
     * of it, well after the sheet had visibly gone where it was going. Moves
     * made in code never set this, so they stay silent.
     */
    internal var releasedTo: SheetDetent? by mutableStateOf(null)

    /** True when any part of the sheet is on screen. */
    val isVisible: Boolean get() = currentDetent != SheetDetent.Hidden ||
        targetDetent != SheetDetent.Hidden

    /**
     * Distance from the top of the container to the top of the sheet, in pixels.
     *
     * `NaN` until the sheet has been laid out. For driving something else off
     * the sheet's position — fading a map's controls as it rises, say — prefer
     * [visibleHeight], which is the same information without the inversion.
     */
    val offset: Float get() = anchoredState.offset

    /** How much of the sheet is showing, in pixels. 0 when hidden. */
    val visibleHeight: Float
        get() {
            val o = anchoredState.offset
            return if (o.isNaN()) 0f else (containerHeight - o).coerceAtLeast(0f)
        }

    /** Progress from [currentDetent] to [targetDetent], 0 to 1. */
    val progress: Float get() = anchoredState.progress(currentDetent, targetDetent)

    /**
     * How much of the sheet is on screen, 0..1 — what a scrim behind it matches.
     *
     * Not [progress], which measures travel between two detents and so reads 1
     * whenever the sheet has settled anywhere, including hidden. This is
     * absolute: 0 with the sheet off the bottom of the window, 1 with it fully
     * out. A modal sheet's scrim is exactly this dark, so the two move as one.
     *
     * A sheet with an intermediate detent therefore dims proportionally on the
     * way to it, which is the honest reading of "as dark as the sheet is
     * present" — and modal sheets here are Hidden-to-Expanded by default, so it
     * is 0 or 1 unless a caller asks for more.
     */
    val visibleFraction: Float
        get() {
            val height = sheetHeight
            return if (height <= 0f) 0f else (visibleHeight / height).coerceIn(0f, 1f)
        }

    /**
     * How far the sheet has arrived, 0..1: 0 off the bottom of the window, and 1
     * once it shows as much as its lowest open detent, wherever it rests above
     * that. What a modal sheet's scrim and receding page follow.
     *
     * Not [visibleFraction], which they followed until a sheet resting at `Half`
     * or a peek pushed the page back only part of the way, with a corner part of
     * the way between the screen's and the card's — beside a side sheet, which
     * pushes it back the whole way: *"why is the backdrop scale between bottom
     * sheets and side sheets different? look at the shape and the amount"*. The
     * sheet being open is what the page answers, not how tall it is.
     */
    internal val arrivedFraction: Float
        get() {
            val anchors = anchoredState.anchors
            var lowest = Float.NaN
            for (detent in allowedDetents) {
                if (detent == SheetDetent.Hidden) continue
                val at = anchors.positionOf(detent)
                if (!at.isNaN() && (lowest.isNaN() || at > lowest)) lowest = at
            }
            if (lowest.isNaN()) return visibleFraction
            val shown = containerHeight - lowest
            return if (shown <= 0f) visibleFraction else (visibleHeight / shown).coerceIn(0f, 1f)
        }

    /**
     * Where the sheet should go once it has anchors.
     *
     * A screen that starts with its sheet open calls [animateTo] from a
     * `LaunchedEffect`, which runs before the first layout — so there are no
     * anchors yet and the request would be dropped. Holding it until anchors
     * arrive makes "open on arrival" work without every caller having to wait
     * for a measurement it should not have to know about.
     */
    private var pendingDetent: SheetDetent? by mutableStateOf(null)

    /**
     * Whether [pendingDetent] was asked for by [snapTo] rather than [animateTo].
     *
     * A snap before the first layout used to be delivered as an animation: the
     * request waited for anchors like any other, and [deliverPending] animates.
     * So a screen restoring its sheet with `snapTo(Half)` from a `LaunchedEffect`
     * — the use [snapTo] is documented for — watched it slide up from the bottom
     * instead of finding it where it was left. Not state: it is written beside
     * [pendingDetent] and read only when that is delivered.
     */
    private var pendingSnap: Boolean = false

    /**
     * Animates to [detent]. Suspends until it arrives.
     *
     * **Throws a `CancellationException` when another move takes the sheet
     * from it** — a finger landing on the sheet catches it on its way, and
     * another `animateTo` or [snapTo] replaces it — as every Compose animation
     * sharing a mutex does. The sheet stays where that move leaves it: caught,
     * at the detent nearest where the finger let go. Code that has to see the
     * sheet arrive — a watcher sending it away whenever it comes to rest up —
     * catches that and goes on: thrown inside a `collect`, it ends the collect
     * without a word. Anyways' detail sheet stayed up over pages already
     * closed that way (`SheetCaughtHideTest`).
     *
     * Under reduced motion it does not travel: opening from hidden, the sheet
     * appears at its detent and fades up; closing, it fades where it rests and
     * then goes. A drag is untouched — the sheet follows the reader's own finger
     * either way, and the setting is about movement nobody's hand is making.
     *
     * @param detent Where to go. One that the sheet doesn't have, or isn't
     *   allowed, is ignored.
     */
    suspend fun animateTo(detent: SheetDetent) {
        backFrom = Float.NaN
        if (detent !in allowedDetents) return
        if (!hasAnchors) {
            pendingSnap = false
            pendingDetent = detent
            return
        }
        move(anchoredEquivalent(detent))
    }

    /**
     * The theme's motion, handed in by the sheet that draws this state — a
     * state holder cannot read the theme, and one state can be shown by more
     * than one sheet over its life.
     */
    internal var motion: Motion? = null

    /**
     * How present the sheet is, 0 to 1, drawn as its opacity and multiplied into
     * a modal's scrim. Always 1 except while reduced motion fades a sheet in or
     * out in place of a slide.
     */
    internal val presence = Animatable(1f)

    private suspend fun move(target: SheetDetent) {
        val motion = motion
        if (motion == null || !motion.reduceMotion) {
            // **Opaque for anything but a close.** A close faded part of the way
            // under reduced motion and then interrupted — the setting turned off
            // mid-fade, or the caller reopening — leaves [presence] wherever the
            // fade had got to, and a slide never touches it.
            if (target != SheetDetent.Hidden && presence.value != 1f) presence.snapTo(1f)
            // Foundation's own `animateTo`, but one that keeps going when the
            // anchors move under it: see [slide].
            slide(target, anchoredState.lastVelocity, AnchoredDraggableDefaults.SnapAnimationSpec)
            return
        }
        val shown = anchoredState.settledValue != SheetDetent.Hidden
        when {
            target == SheetDetent.Hidden -> {
                presence.animateTo(0f, motion.tweenExit())
                anchoredState.snapTo(target)
                presence.snapTo(1f)
            }
            !shown -> {
                presence.snapTo(0f)
                anchoredState.snapTo(target)
                presence.animateTo(1f, motion.tweenFast())
            }
            // Between two open detents: the new height, at once — and back to
            // opaque. A sheet reopened during its fade out is still settled where
            // it was open, because the fade comes before the snap to hidden; it
            // arrives here with [presence] stopped part of the way down, and
            // nothing else would ever bring it back. Reported as a sheet and its
            // scrim left translucent for good.
            else -> {
                anchoredState.snapTo(target)
                if (presence.value != 1f) presence.animateTo(1f, motion.tweenFast())
            }
        }
    }

    /**
     * Goes on to [detent], an anchor the sheet was on its way to when a finger
     * caught it and then swiped across instead: see `sheetDrag`. The nearest
     * one if the anchors have moved on since.
     */
    internal suspend fun carryOn(detent: SheetDetent) {
        if (anchoredState.anchors.positionOf(detent).isNaN()) restAtNearest() else move(detent)
    }

    /**
     * Jumps to [detent] with no animation. For restoring state, not for
     * interaction.
     *
     * @param detent Where to go. One that the sheet doesn't have, or isn't
     *   allowed, is ignored.
     */
    suspend fun snapTo(detent: SheetDetent) {
        backFrom = Float.NaN
        if (detent !in allowedDetents) return
        if (!hasAnchors) {
            // Delivered as a snap: see [pendingSnap].
            pendingSnap = true
            pendingDetent = detent
            return
        }
        anchoredState.snapTo(anchoredEquivalent(detent))
    }

    /**
     * The anchored detent that sits where [detent] would, which may not be
     * [detent] itself.
     *
     * A detent resolving to an offset another one already has is dropped from the
     * anchors — deliberately, since two anchors at one offset make `settledValue`
     * ambiguous — and `anchoredDraggable` asked to animate to a detent it has no
     * anchor for goes to `NaN`: the sheet reports itself settled at a position
     * that is not a number, and every derived reading collapses with it. That is
     * reachable from ordinary code, not from a mistake: `expand()` asks for the
     * last detent in the list, and on a sheet whose peek anchor is its only
     * always-present content, `Expanded` and `peek` are the same offset.
     *
     * Same offset, so the sheet goes exactly where it was asked to go; it simply
     * arrives under the name the anchors kept.
     */
    private fun anchoredEquivalent(detent: SheetDetent): SheetDetent {
        val anchors = anchoredState.anchors
        if (!anchors.positionOf(detent).isNaN()) return detent
        val wanted = offsetOf(detent)
        if (wanted.isNaN()) return detent
        return anchors.closestAnchor(wanted) ?: detent
    }

    internal val hasAnchors: Boolean get() = anchoredState.anchors.size > 0

    /**
     * Whether [hide] has anywhere to take the sheet: there are anchors, and
     * [SheetDetent.Hidden] is among the detents it may rest at.
     *
     * Not so for a sheet with no hidden detent at all, nor for one that refuses
     * it through [confirmDetentChange] once it has settled somewhere else — the
     * documented way to make a sheet the user must answer. [hide] returns at
     * once for both, without moving anything, so a caller waiting for it to
     * arrive has to ask this first or wait for ever.
     */
    internal val canHide: Boolean get() = hasAnchors && SheetDetent.Hidden in allowedDetents

    /**
     * Drops the anchors of a sheet lying hidden, so the next request waits for
     * fresh ones rather than starting from these.
     *
     * For a modal sheet about to be shown again. Closed, it is not composed, so
     * nothing has told it the window changed size since it last was: its anchors
     * still put hidden where the bottom of the old window was. Reopened after a
     * window grew, it slid up from the middle of the screen. With no anchors the
     * open is held until the sheet has been laid out — as the first open always
     * is — and goes from the bottom of the window it is actually in.
     *
     * Only at rest and hidden: anywhere else the anchors are what is holding the
     * sheet where it is.
     */
    internal fun forgetAnchors() {
        if (!hasAnchors || isMoving) return
        if (anchoredState.settledValue != SheetDetent.Hidden || anchoredState.targetValue != SheetDetent.Hidden) return
        // So the next layout builds them again even if nothing it measures has
        // changed: an unchanged window is the commonest case of all.
        anchoredFor = null
        anchoredState.updateAnchors(DraggableAnchors<SheetDetent> { }, SheetDetent.Hidden)
    }

    /** Animates to the tallest available detent. */
    suspend fun expand() {
        allowedDetents.lastOrNull { it != SheetDetent.Hidden }?.let { animateTo(it) }
    }

    /** Animates to the shortest detent that still shows something. */
    suspend fun partialExpand() {
        allowedDetents.firstOrNull { it != SheetDetent.Hidden }?.let { animateTo(it) }
    }

    /** Closes the sheet. No-op if [SheetDetent.Hidden] is not one of its detents. */
    suspend fun hide() = animateTo(SheetDetent.Hidden)

    /**
     * Moves the sheet [progress] of [travel] of the way towards [towards], by
     * its own offset, as a drag would: for a back gesture an app handles itself.
     *
     * Call it from the app's back handler with each frame of the gesture's
     * progress, 0 to 1. Where the sheet was at the first call is where the
     * gesture is measured from. Everything that follows the sheet follows the
     * gesture too: its top corners, its morph, its scrim and whatever rides its
     * edge. Abandoned, [cancelBack] puts the sheet back where it was. Let go,
     * the app finishes the move, with `animateTo(towards)` or [hide], from
     * wherever this left it.
     *
     * Short of [towards], always: a sheet that reached its anchor would settle
     * there, and settling, at a detent or hidden, is something the gesture has
     * not done yet. [travel] is how far short: by default nearly there, so the
     * gesture is the move; a third previews it, for a sheet whose going away
     * should not look done before the gesture commits.
     *
     * ```kotlin
     * // Back lowers an expanded sheet to half, and the sheet follows the gesture.
     * val back = rememberNavigationEventState(NavigationEventInfo.None)
     * NavigationBackHandler(
     *     state = back,
     *     isBackEnabled = sheet.currentDetent == SheetDetent.Expanded,
     *     onBackCancelled = { scope.launch { sheet.cancelBack() } },
     *     onBackCompleted = { scope.launch { sheet.animateTo(SheetDetent.Half) } },
     * )
     * LaunchedEffect(back) {
     *     snapshotFlow { (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
     *         .filterNotNull()
     *         .collect { sheet.followBack(SheetDetent.Half, it) }
     * }
     * ```
     *
     * A [ModalBottomSheet] does this by itself, towards hidden. Added for
     * 0.5.13: Anyways moved its sheets under back with a `graphicsLayer`
     * translation of its own, so the sheet never moved and its corners stayed
     * square while it slid away from the top of the screen.
     *
     * @param towards Where the gesture is taking the sheet.
     * @param progress How far through the gesture is, from 0 to 1.
     * @param travel How much of the way a whole gesture takes it, from 0 to 1.
     */
    suspend fun followBack(
        towards: SheetDetent,
        progress: Float,
        travel: Float = BottomSheetDefaults.BackTravel,
    ) {
        if (towards !in allowedDetents) return
        val target = offsetOf(towards)
        if (backFrom.isNaN()) backFrom = anchoredState.offset
        val from = backFrom
        if (from.isNaN() || target.isNaN()) return
        val to = from + (target - from) * (progress.coerceIn(0f, 1f) * travel.coerceIn(0f, 1f))
        anchoredState.anchoredDrag { dragTo(to) }
    }

    /**
     * Puts the sheet back where it was when [followBack] began: for a back
     * gesture that was abandoned. Animated, as a released drag settles.
     */
    suspend fun cancelBack() {
        backFrom = Float.NaN
        animateTo(currentDetent)
    }

    /**
     * Where the back gesture being followed began, or `NaN` between gestures.
     * Cleared by [cancelBack] and by every move that comes after a gesture:
     * [animateTo], [snapTo], and the modal's own end of following.
     */
    private var backFrom = Float.NaN

    /** The gesture [followBack] was following is over, whatever came of it. */
    internal fun endBack() {
        backFrom = Float.NaN
    }

    /**
     * Opens it far enough to be worth looking at — the second detent if there is
     * one, otherwise the first visible one.
     */
    suspend fun show() {
        val visible = allowedDetents.filter { it != SheetDetent.Hidden }
        val target = visible.getOrNull(1) ?: visible.firstOrNull() ?: return
        animateTo(target)
    }

    /**
     * How many times [updateAnchors] has done the work.
     *
     * An increment and a field, so the test suite can ask how often a sheet
     * rebuilds its anchors per frame without the question needing a build flag
     * or a listener. It exists because "twice a frame while sliding" was
     * invisible until something counted it.
     */
    internal var anchorRebuilds: Int = 0
        private set

    /** How many times the sheet's surface has composed: read by `SheetFramePressureTest`. */
    internal var surfaceCompositions: Int = 0

    /**
     * How many times a floating sheet's shadow has been recorded: an increment
     * where its tile is drawn, so the suite can ask whether a drag re-rasterises
     * it. See `FloatingShadow`.
     */
    internal var shadowRecords: Int = 0

    /**
     * The measurements the current anchors were built from, in whole pixels.
     *
     * Anchors depend on the container, the content, the peek anchor and the
     * detent list. They do **not** depend on where the sheet currently is — so a
     * sheet that is merely moving needs no new anchors, and rebuilding them
     * anyway cost a map, a pairwise scan of it and a fresh `DraggableAnchors`
     * twice on every frame of every slide.
     *
     * Rounded to whole pixels before comparison. [peekHeight] is the distance
     * between two positions in the root, and both of them travel with the sheet
     * — the distance is constant, but it arrives with sub-pixel jitter that an
     * exact comparison would mistake for a change.
     */
    private var anchoredFor: AnchorInputs? = null

    private data class AnchorInputs(
        val container: Int,
        val sheet: Int,
        val peek: Int,
        val slots: Int,
        val detents: List<SheetDetent>,
        val density: Float,
        val fontScale: Float,
    )

    /**
     * How tall the sheet's surface has to be, which is **not** the container.
     *
     * The surface is a constant size and merely translated, because a node whose
     * size changes cannot keep the drawing it recorded last frame — see
     * `SheetFramePressureTest`. That much is settled. What was not settled is
     * *which* constant, and `containerHeight` is the wrong one: the requirement
     * is that the surface's bottom reaches the window's at every detent, and
     * the tallest detent is the one that asks for the most. A sheet whose
     * tallest detent shows 220dp of a 900dp window needs 220dp of surface and
     * was given 900.
     *
     * **A shadow's blur is linear in the area it covers.** Measured on
     * `Elevation.overlay`'s two layers over a 420dp-wide surface: 1.2ms at
     * 200dp tall, 3.0 at 450, 5.9 at 900, 9.7 at 1800 — so four fifths of that
     * sheet's shadow was being blurred into the region hanging below the
     * window, where nothing can see it. On the frame a modal sheet mounts, all
     * of it is: the sheet is parked at `Hidden`, entirely off-screen, and the
     * blur is the single largest cost on the frame. `SheetMountCostDiagnostic`
     * has the ladder.
     *
     * Plus [maxOvershoot], because a sheet pulled above its top detent moves
     * **up** — so the bottom edge would lift off the window's by exactly the
     * stretch, and a band of background would open under it. That was the
     * original bug the container-tall surface was written to fix, and it is the
     * one this must not reintroduce.
     *
     * **Nothing at all before there are anchors to ask.** That is the frame a
     * modal sheet mounts on, and the reason this is a layout-phase read rather
     * than a flag in composition: the surface measures before its content, so on
     * that frame nobody knows how tall the sheet will be, and a fallback to the
     * container would blur a window's worth of shadow for a sheet that is parked
     * off-screen. Zero draws nothing, which is what is wanted there, and costs
     * no recomposition to arrive at — a `derivedStateOf` flag was tried and
     * reaches composition a frame late, which puts the blur on the frame the
     * sheet starts moving instead of the cheap one before it.
     *
     * Measured end to end on `SheetOpenCostDiagnostic`, worst frame of an open:
     * **12.5ms to 9.2 empty, 13.2 to 9.1 with a line of text, 20.3 to 16.0 with
     * twelve list rows.**
     */
    internal val surfaceHeight: Float
        get() {
            val container = containerHeight
            if (container <= 0f) return 0f
            val lowest = anchoredState.anchors.let { anchors ->
                var min = Float.NaN
                for (index in 0 until anchors.size) {
                    val at = anchors.positionAt(index)
                    if (!at.isNaN() && (min.isNaN() || at < min)) min = at
                }
                min
            }
            if (lowest.isNaN()) return 0f
            return (container - lowest + maxOvershoot).coerceIn(0f, container)
        }

    /**
     * Recomputes anchor positions.
     *
     * Called from layout whenever the container, the content or the detent list
     * changes. Detents that resolve to the same position as one already placed
     * are dropped: two anchors at the same offset make `settledValue`
     * ambiguous, and the sheet ends up flickering between two names for one
     * position.
     */
    internal fun updateAnchors(density: Density) {
        anchorDensity = density
        val resolving = resolvingHeight()
        val inputs = AnchorInputs(
            container = containerHeight.roundToInt(),
            sheet = resolving.roundToInt(),
            peek = peekHeight.roundToInt(),
            slots = slotsHeight.roundToInt(),
            detents = allowedDetents,
            density = density.density,
            fontScale = density.fontScale,
        )
        if (inputs == anchoredFor) return
        anchoredFor = inputs

        anchorRebuilds++
        val positions = resolveAnchors(
            detents = allowedDetents,
            containerHeight = containerHeight,
            sheetHeight = resolving,
            peekHeight = peekHeight,
            density = density,
            slotsHeight = slotsHeight,
        )
        if (positions.isEmpty()) return
        // Nothing moved, so nothing to hand on. Foundation starts a running
        // animation again on every new set of anchors, equal or not, from
        // where the sheet is and with nothing of its speed: a sheet let go
        // as floating controls made their room, which moves the peek's
        // inputs every frame and none of its anchors, stood still until the
        // room was made and then went the rest of the way, a snap.
        val held = anchoredState.anchors
        if (held.size == positions.size && positions.all { (detent, at) -> held.positionOf(detent) == at }) return

        val anchors = DraggableAnchors {
            positions.forEach { (detent, offset) -> detent at offset }
        }

        // The target here only ever keeps the sheet where it already is.
        //
        // A pending detent used to be resolved *as* this target, and that is
        // why a sheet snapped open the first time and animated every time
        // after: `updateAnchors` moves to its target immediately. The first
        // open is the one with no anchors yet, so it was the one that snapped.
        // Delivering it is [deliverPending]'s job now, and that animates.
        val newTarget = when {
            // Keep the sheet where it is, if that detent survives.
            anchoredState.targetValue in positions -> anchoredState.targetValue
            // And if it did not, fall to the nearest surviving position rather
            // than the first in the list, which would slam a half-open sheet
            // shut when its detent list changed underneath it.
            else -> {
                val current = anchoredState.offset
                if (current.isNaN()) {
                    positions.keys.first()
                } else {
                    positions.minBy { abs(it.value - current) }.key
                }
            }
        }
        anchoredState.updateAnchors(anchors, newTarget)
    }

    /** True once anchors exist and a detent is waiting to be animated to. */
    internal val hasPendingDelivery: Boolean
        get() = pendingDetent != null && hasAnchors

    /**
     * Animates to a detent that was requested before there were anchors.
     *
     * The counterpart to [updateAnchors] not consuming it. A sheet told to open
     * from a `LaunchedEffect` asks before the first layout, so the request waits
     * here; delivering it through `animateTo` is what makes the first open look
     * like every one after it.
     */
    internal suspend fun deliverPending() {
        val target = pendingDetent ?: return
        if (!hasAnchors) return
        pendingDetent = null
        if (target !in allowedDetents) return
        // Under the name the anchors kept, as [animateTo] and [snapTo] do. The
        // request was made before there were anchors, so nothing could resolve it
        // then — and a detent that has since been dropped as a duplicate is
        // ordinary: `expand()` on a sheet whose only content is its peek anchor
        // asks for `Expanded`, which the peek got to first. Asked for by its own
        // name it has no anchor, and the sheet reported itself open with its
        // offset still at hidden: a modal's scrim over nothing.
        val anchored = anchoredEquivalent(target)
        if (pendingSnap) anchoredState.snapTo(anchored) else move(anchored)
    }

    /**
     * Whether the scrollable inside the sheet moved during the current gesture.
     *
     * Held on the state rather than on the connection, because `BottomSheet`
     * builds a new connection whenever its settle spec or the flick velocity
     * changes — a theme change, a density change — and a field on it would be
     * forgotten if that happened mid-drag.
     *
     * Set in `onPostScroll`, read and cleared in `onPostFling`. What it is for is
     * in `onPostFling`'s KDoc.
     */
    private var listScrolled: Boolean = false

    /**
     * How much of the last dispatch's delta the child was offered.
     *
     * Scratch for the pair above: `onPreScroll` writes it, `onPostScroll` reads it
     * one call later in the same dispatch. Not snapshot state — nothing composes
     * from it and it changes every frame of every drag.
     */
    private var offeredToChild: Float = 0f

    /**
     * Whether `onPreFling` settled the release itself, because the sheet was the
     * thing moving when the finger lifted. Read and cleared in `onPostFling`.
     */
    private var releasedBySheet: Boolean = false

    /**
     * Whether a drag of the content expands the sheet before the content
     * scrolls, as UIKit's sheets do by default. Set by the sheet drawing this
     * state, from `BottomSheet`'s `scrollExpands`.
     */
    internal var scrollExpands: Boolean = true

    /**
     * Whether the sheet has moved under the gesture now under way: from then on
     * it has the rest of the drag, both ways, as it always did. A pull down past
     * a list's top, carried on back up, is the sheet's coming back, not the list
     * scrolling. Cleared with the gesture's other notes.
     *
     * **Nor does the content scroll up under it**, once the sheet is as far up as
     * it goes: neither by what is left of the drag nor by the throw. Until 0.6.4
     * both went on into the list, so a hard flick that opened a sheet had its list
     * half way down as well. Raised from a phone, 2026-12-30: *"it shouldn't start
     * the scroll unless i do a second gesture after the first one. i.e. lifting
     * finger and putting back down"*.
     */
    private var sheetTookThisGesture: Boolean = false

    /**
     * Whether a drag of the content up scrolls it where it is, the sheet staying
     * put: off [scrollExpands], above the sheet's lowest open detent — collapsed,
     * the sheet is all that shows, and dragging it up is how it comes up — and
     * only until the sheet has taken some of the gesture.
     */
    private fun scrollsWhereItIs(): Boolean {
        if (scrollExpands || sheetTookThisGesture) return false
        val lowest = lowestAnchored(allowedDetents)
        val at = anchoredState.offset
        return !lowest.isNaN() && !at.isNaN() && at < lowest - 0.5f
    }

    /**
     * Whether a finger that lands on the content while the sheet is on its way
     * leaves it to get there: off [scrollExpands], on the way to an open detent
     * above the lowest one, where a list in it scrolls where it is.
     *
     * Asked for 2026-12-06 for 0.5.8 from Anyways' stop board, a list in a
     * `scrollExpands = false` sheet over a map: swiped open from its list, the
     * sheet could not be scrolled until it had landed, spring's slow tail and
     * all, because every finger on a moving sheet was a catch (see `sheetDrag`).
     * Now such a finger is judged as on a settled sheet, and a list under it
     * takes a drag as it would at rest. On the way to the lowest detent or away,
     * the sheet is all that shows and a finger on it still catches it.
     *
     * With it on, a finger catches the sheet wherever it is going, and only one
     * that goes up on the way to its top is let go: see [landsAtItsTop].
     */
    internal fun landsUnderContent(): Boolean {
        if (scrollExpands || !isMoving) return false
        val target = anchoredState.targetValue
        if (target == SheetDetent.Hidden) return false
        val to = anchoredState.anchors.positionOf(target)
        val lowest = lowestAnchored(allowedDetents)
        return !to.isNaN() && !lowest.isNaN() && to < lowest - 0.5f
    }

    /** Whether it is as far up as it goes. */
    internal fun isAtItsTop(): Boolean {
        val highest = highestAnchored(allowedDetents)
        return !highest.isNaN() && anchoredState.offset <= highest + 0.5f
    }

    /** Whether the sheet is on its way to the highest detent it may rest at, of any it has. */
    internal fun landsAtItsTop(): Boolean {
        val target = anchoredState.targetValue
        if (!isMoving || target == SheetDetent.Hidden) return false
        val to = anchoredState.anchors.positionOf(target)
        val highest = highestAnchored(allowedDetents)
        return !to.isNaN() && !highest.isNaN() && to <= highest + 0.5f
    }

    /**
     * Set by `sheetDrag` when the finger now on the sheet landed on its content
     * and left the sheet to land ([landsUnderContent]); cleared when the sheet's
     * own drag takes the finger after all, and by the next finger.
     */
    internal var leftToLand: Boolean = false

    /**
     * Whether the sheet is landing on its own under a finger on its content:
     * see [leftToLand]. The content's scroll and fling leave it alone until it
     * has landed: a pull at a list's top would fight the animation for the
     * offset, and a list let go would throw the sheet at the list's speed.
     */
    private fun landingOnItsOwn(): Boolean = leftToLand && (isMoving || carryingOn)

    /** Set by `sheetDrag` from when it lets a caught sheet go on to its top until it is there: it isn't moving for the first of that. */
    internal var carryingOn: Boolean = false

    /**
     * How far down from the sheet's top a finger is on its handle or a part
     * pinned to its top, in pixels: there a finger always catches a moving
     * sheet, as nothing in that band scrolls. Written by the sheet's layout.
     */
    internal var grabBand: Float = 0f

    /** What the bars and headers in it say of a press on them. */
    internal val presses = HeadingPresses()

    /**
     * How much room the content's padding gives at its foot for the part of
     * the sheet under the screen, in pixels, as the sheet last rested: see
     * `BottomSheet`'s `scrollExpands`. 0 when [scrollExpands] is on.
     */
    internal var paddedBelow: Float by mutableFloatStateOf(0f)

    /**
     * [paddedBelow] as the content was last composed with it, which is what its
     * padding was laid out with: written once that composition is applied.
     * `atVisibleFoot` reads this one. Reading [paddedBelow] instead, a button
     * jumped by a detent's difference for the one frame between the sheet
     * landing and its content being laid out for where it landed.
     */
    internal var composedBelow: Float by mutableFloatStateOf(0f)

    /**
     * How much of the sheet is under the screen now, in pixels: what
     * [paddedBelow] is at rest, on every frame. Reads the sheet's position, so
     * a layer that asks is drawn again as the sheet moves.
     */
    internal fun liveBelow(): Float = (sheetHeight - visibleHeight).coerceAtLeast(0f)

    /**
     * The finger on the sheet, for a release the platform reports as no throw at
     * all (see [SheetFinger]), and for whether one is on it at all.
     *
     * **Each new finger starts the gesture's bookkeeping over.** What the last
     * gesture noted — that its list scrolled, that the sheet answered its release
     * — belongs to that gesture. A settle caught by a touch is cancelled inside
     * the content's pre-fling, so the post-fling that clears those notes never
     * ran, and the next release was taken as already answered: hauled to the
     * bottom and let go, the sheet lay there, open as far as the caller knew,
     * and could not be opened again.
     */
    internal val finger = SheetFinger(onDown = {
        listScrolled = false
        contentScrollsUp = null
        releasedBySheet = false
        sheetTookThisGesture = false
    })

    /**
     * Settles at the detent a flick was **aimed at**, not the one it was nearest
     * when the finger left.
     *
     * Reported: a sheet with two detents — full height and closed — cannot be
     * closed by flicking, however hard, and has to be dragged more than half way
     * down instead. That is exactly what the arithmetic said. `settle` animates
     * to the state's current `targetValue`, which is chosen by **position**
     * alone against a 0.5 positional threshold; and the velocity never reached
     * it anyway, because [nestedScrollConnection] handed a downward fling
     * straight through `onPreFling` and then settled positionally in
     * `onPostFling`. Every flick on a settings sheet starts on its content, so
     * every flick on a settings sheet was settled with no velocity at all.
     *
     * So the velocity is projected into a landing position and the nearest
     * anchor to *that* wins. Below a real flick the projection collapses to
     * where the finger already is and the behaviour is what it always was —
     * which is what keeps a slow haul stopping at the detent it reached.
     *
     * ### Why the decay and not a threshold
     *
     * A velocity threshold gives "one detent per flick, however hard or soft",
     * which cannot skip a middle detent on a three-detent sheet and moves a whole
     * detent on a twitch. A projection is continuous in the throw: a hard one
     * lands a detent away, past one only at [SheetSkipVelocity], and a soft one
     * where it started.
     *
     * ### The handle
     *
     * The **handle's** throw is aimed the same way, by [detentFlungTo], but not
     * through here: it lands by a snap fling that moves the sheet inside the
     * drag it already holds. An `animateTo` inside that drag would wait on the
     * drag's own mutex.
     */
    internal suspend fun settleWhereAimed(
        velocity: Float,
        spec: AnimationSpec<Float>,
        minVelocity: Float,
    ) {
        val from = anchoredState.offset
        val aimed = detentAimedAt(velocity, minVelocity) ?: (if (from.isNaN()) null else nearestAllowed(from))
        // Said as it is chosen, so the tick is on the snap: see [releasedTo].
        if (aimed != null) releasedTo = aimed
        if (aimed == null) anchoredState.settle(spec) else carryTo(aimed, velocity, spec)
    }

    /**
     * Animates to [target] **starting at the finger's speed**.
     *
     * Foundation's `animateTo` starts from the velocity the anchored state last
     * recorded, and a sheet moved by its content never records one: the content
     * moves it by raw deltas. So a flick from a sheet's list stopped the sheet
     * dead where the finger left it — three frames in a row, measured — and then
     * eased it away from rest on a gentle spring, where a UIKit sheet carries on
     * at the speed it was thrown and is gone. Reported from an iPhone as closing
     * a sheet feeling "like such an effort", against Android, where the same
     * sheet is usually dragged by its handle, whose fling carried the speed all
     * along.
     */
    private suspend fun carryTo(target: SheetDetent, velocity: Float, spec: AnimationSpec<Float>) =
        slide(target, velocity, spec)

    /**
     * Animates to [target] from [velocity], and **goes on through a change of
     * anchors** rather than starting again.
     *
     * `anchoredDrag` restarts its block whenever the anchors move, and the
     * sheet's own slide is a tween that eases in: started afresh, it spent its
     * first frame where it was and the next few barely moving. A keyboard
     * sliding up under a sheet that has a field in it is the sheet's own
     * bottom padding growing, so the anchors move on every frame of it, and
     * every frame was a fresh start: the sheet stood still for the whole of the
     * keyboard's slide and came up after it. The page behind, which recedes as
     * far as the sheet has come against how far it has to go, swung back as
     * the destination climbed away. Reported from Android as *"the sheet
     * doesn't open over the ime for like half a second after the ime opens"*,
     * with the backdrop shrinking, growing and shrinking again; and the same
     * on the way down, as the keyboard leaves.
     *
     * So one curve for the whole move, over the distance the sheet set off to
     * cover, on one clock that a restart picks up where it was; and the sheet
     * as far along the way from where it set off to **wherever the detent is
     * now** as the curve is along its own. A detent that moves stretches the
     * rest of the way rather than starting it again, and how far the sheet has
     * arrived is the curve's own progress, which only goes one way. In pixels
     * rather than from nothing to one, so a spring stops as close to its
     * detent as it always has: its threshold is in the units it runs in.
     */
    private suspend fun slide(target: SheetDetent, velocity: Float, spec: AnimationSpec<Float>) {
        var from = Float.NaN
        var span = 0f
        var curve: TargetBasedAnimation<Float, AnimationVector1D>? = null
        var startedAt = AnimationConstants.UnspecifiedTime
        anchoredState.anchoredDrag(targetValue = target) { anchors, latest ->
            val to = anchors.positionOf(latest)
            if (to.isNaN()) return@anchoredDrag
            val along = curve ?: run {
                from = anchoredState.offset.takeUnless { it.isNaN() } ?: to
                // Already there: nothing to animate, as Foundation's own
                // `animateTo` decides, and no frame to wait for.
                if (from == to) return@anchoredDrag
                span = to - from
                TargetBasedAnimation(spec, Float.VectorConverter, 0f, span, AnimationVector1D(velocity))
                    .also { curve = it }
            }
            // As `animate` reads it: the platform's animator duration setting,
            // where none at all means the end at once.
            val scale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
            do {
                val done = withFrameNanos { now ->
                    if (startedAt == AnimationConstants.UnspecifiedTime) startedAt = now
                    val played = if (scale == 0f) along.durationNanos else ((now - startedAt) / scale).toLong()
                    // How much further, or less far, the detent now is.
                    val stretch = (to - from) / span
                    dragTo(
                        from + along.getValueFromNanos(played) * stretch,
                        along.getVelocityFromNanos(played) * stretch,
                    )
                    along.isFinishedFromNanos(played)
                }
            } while (!done)
        }
    }

    /**
     * Whether the sheet is resting at one of its detents, rather than somewhere a
     * finger has put it on the way between.
     */
    private fun restingAtADetent(): Boolean {
        val at = anchoredState.offset
        if (at.isNaN()) return true
        val anchors = anchoredState.anchors
        for (index in 0 until anchors.size) {
            val position = anchors.positionAt(index)
            if (!position.isNaN() && abs(position - at) < 0.5f) return true
        }
        return false
    }

    /**
     * Where a release of the sheet itself — its handle, its surface — settles:
     * the detent [detentAimedAt] projects it to, and below [minVelocity] the
     * nearest allowed one.
     *
     * **Not "at least the next detent".** It was, on the grounds that the finger
     * was on the sheet and a flick of it is always meant: any release over the
     * floor moved a whole detent, however little it was thrown, so a sheet at its
     * lowest detent closed on a twitch — *"it has to feel intentional, not just
     * like you accidentally moved your finger and boom, flicked"*. A throw now
     * goes where it would carry the sheet, as a throw of the content does.
     */
    internal fun detentFlungTo(velocity: Float, minVelocity: Float): SheetDetent? {
        val from = anchoredState.offset
        if (from.isNaN()) return null
        val anchors = anchoredState.anchors
        val aimed = detentAimedAt(velocity, minVelocity) ?: return nearestAllowed(from)
        return aimed.takeIf { anchors.positionOf(it).let { at -> !at.isNaN() } }
    }

    /**
     * Settles at the nearest allowed detent where the sheet already is — the end
     * of a throw of the sheet itself, which lands on an anchor through an
     * untargeted drag. Foundation then records the settled detent only if the
     * landing was exact, and a target that a change of anchors left behind
     * mid-throw is never cleared; this is a targeted move of no distance that
     * does both, so what the sheet reports is where it is.
     */
    internal suspend fun restAtNearest() {
        val at = anchoredState.offset
        if (at.isNaN()) return
        val nearest = nearestAllowed(at) ?: return
        anchoredState.anchoredDrag(targetValue = nearest) { anchors, latest ->
            val to = anchors.positionOf(latest)
            if (!to.isNaN()) dragTo(to)
        }
    }

    /**
     * Whether the sheet is lying at the bottom with nothing moving it: at the
     * [SheetDetent.Hidden] anchor, no animation running, and no finger on it.
     *
     * What a modal sheet watches to learn it has been put away, rather than the
     * settled detent, which only moves when a settle completes: a settle caught
     * by a touch leaves it where it was, and a sheet whose settled detent never
     * left Hidden was flicked shut without anything changing. Where the sheet
     * is cannot be missed.
     *
     * Null before the sheet has been measured, which is neither: a sheet that
     * gains its anchors at the bottom has not arrived there.
     */
    internal val restsHidden: Boolean?
        get() {
            val hidden = anchoredState.anchors.positionOf(SheetDetent.Hidden)
            val at = anchoredState.offset
            if (hidden.isNaN() || at.isNaN()) return null
            if (finger.pressed || anchoredState.isAnimationRunning) return false
            return abs(at - hidden) < 0.5f
        }

    /**
     * Whether a flick may land on [detent]: an allowed one, and not
     * [SheetDetent.Hidden] on a sheet the user may not put away — a throw hard
     * enough to project past the [dragFloor] is still a throw the sheet has to
     * refuse.
     */
    private fun flingMayLandOn(detent: SheetDetent): Boolean =
        detent in allowedDetents &&
            (detent != SheetDetent.Hidden || userDismissible || anchoredState.settledValue == SheetDetent.Hidden)

    /**
     * The nearest allowed detent above where the sheet is, or null at its top:
     * where a wheel turned down opens it to. See [sheetWheel].
     */
    internal fun detentAbove(): SheetDetent? {
        val at = anchoredState.offset
        if (at.isNaN()) return null
        val anchors = anchoredState.anchors
        var above: SheetDetent? = null
        var nearest = Float.NEGATIVE_INFINITY
        for (index in 0 until anchors.size) {
            val position = anchors.positionAt(index)
            val detent = anchors.anchorAt(index) ?: continue
            if (position.isNaN() || detent !in allowedDetents) continue
            if (position < at - 0.5f && position > nearest) {
                nearest = position
                above = detent
            }
        }
        return above
    }

    /**
     * The nearest allowed detent below where the sheet is that still shows, or
     * null at its lowest: where a wheel turned up at the content's top lowers it
     * to. See [sheetWheel].
     */
    internal fun detentBelow(): SheetDetent? {
        val at = anchoredState.offset
        if (at.isNaN()) return null
        val anchors = anchoredState.anchors
        var below: SheetDetent? = null
        var nearest = Float.POSITIVE_INFINITY
        for (index in 0 until anchors.size) {
            val position = anchors.positionAt(index)
            val detent = anchors.anchorAt(index) ?: continue
            if (position.isNaN() || detent == SheetDetent.Hidden || detent !in allowedDetents) continue
            if (position > at + 0.5f && position < nearest) {
                nearest = position
                below = detent
            }
        }
        return below
    }

    /** Whether there is more than one detent for it to rest at in sight, so that a wheel has something to do with it. */
    internal val restsAtSeveral: Boolean
        get() {
            val anchors = anchoredState.anchors
            var count = 0
            for (index in 0 until anchors.size) {
                val detent = anchors.anchorAt(index) ?: continue
                if (detent != SheetDetent.Hidden && detent in allowedDetents) count++
            }
            return count > 1
        }

    /** What a wheel or a trackpad over the sheet is doing to it: see [sheetWheel]. */
    internal val wheel = SheetWheel(this)

    /**
     * Whether the content runs on below what the sheet shows, so that opening
     * it further would show more of it. Not so for a sheet as tall as its
     * content, whatever detents it has above.
     */
    internal fun cutOff(): Boolean = sheetHeight > visibleHeight + 0.5f

    /**
     * Whether the content took all the room [contentCeiling] gives it: a list or a box
     * filling the sheet, whose height is the sheet's and says nothing about
     * where what is in it ends. Content shorter than that is as tall as what
     * it holds, and [cutOff] is the truth about it. See `sheetWheel`.
     */
    internal val fillsTheSheet: Boolean
        get() = !contentCeiling.isNaN() && sheetHeight >= contentCeiling - 0.5f

    /**
     * How far down from its top the content has been scrolled, in pixels, as
     * the scrollers in it have reported through [nestedScrollConnection]: by a
     * finger, a wheel or a fling, not by code. Back to 0 when a wheel turned up
     * finds the content already at its top. Not exact, and needn't be: what a
     * wheel past the content's end asks is only whether the content was ever
     * scrolled at all, which a list too short to scroll never is. See
     * `sheetWheel`.
     */
    internal var contentScrolled: Float = 0f

    /**
     * The room the floating controls take at the top, which collapses under
     * the content's scroll before the content moves and comes back once it is
     * at its top again: see [FloatingControlPlacement.Top]. Null without
     * floating controls.
     */
    internal var topRoomScroll: FloatingControlsRoom? = null

    /**
     * Whether the content scrolled on when it was last offered a scroll up in
     * this gesture, or null before it has been. The room at the top collapses
     * only once it has: see [nestedScrollConnection].
     *
     * Until 0.5.18 the room collapsed under any scroll up at full height,
     * whether the content could scroll or not. On a trip whose stops fit with
     * space to spare, the last of a fling that lifted the sheet to its top took
     * the room, the page and its status jumped up into it, and dropped back as
     * the next scroll down gave it back; a touch that drifted up and down
     * nudged everything a few pixels and back. Reported from Anyways.
     */
    internal var contentScrollsUp: Boolean? = null

    /**
     * Where the sheet's content is in the window, for [hiddenBelow]: the box the
     * sheet is laid out in. Live, as [sheetCoordinates] is.
     */
    internal var containerCoordinates: LayoutCoordinates? = null

    /**
     * How far the top of the box the sheet is laid out in is below the top of
     * the window, in pixels: whether a sheet at the top of that box is at the
     * top of the screen, which is where its top corners square off (see
     * `TopMeeting`). Written where the box is placed, and only when it moves,
     * which a sheet moving inside it does not do. `NaN` until then.
     */
    internal var containerTopInWindow by mutableFloatStateOf(Float.NaN)

    /**
     * How much of a scroller inside the sheet, laid out at [coordinates], hangs
     * below what the sheet shows, in pixels. 0 for one that is all on screen.
     *
     * A sheet's content is measured as tall as the window at every detent and
     * the sheet slides it down — it never resizes while it moves, which is what
     * keeps a drag from measuring the content again on every frame (see
     * `SheetFramePressureTest`). So at `Half` a list in a sheet is still a
     * window tall and its lower half is under the screen's edge, or under a
     * floating sheet's foot. A scrollbar on it reads this to stop its track
     * where the sheet does: *"the scrollbar just stays at full height for some
     * reason"*, reported 2026-10-21, was a thumb sized for twice the list that
     * could be seen, running off the bottom of the screen half way down.
     *
     * Reads the sheet's position, so a draw that asks is drawn again as the
     * sheet moves.
     */
    internal fun hiddenBelow(coordinates: LayoutCoordinates?): Float {
        // Read for what they subscribe to: the coordinates below are live but
        // are not state, and these are what moves them.
        anchoredState.offset
        drawnOvershoot
        val container = containerCoordinates ?: return 0f
        val sheet = sheetCoordinates ?: return 0f
        if (coordinates == null || !coordinates.isAttached || !container.isAttached || !sheet.isAttached) return 0f
        val height = coordinates.size.height.toFloat()
        val foot = container.localPositionOf(coordinates, Offset(0f, height)).y
        // The window's foot, or a floating sheet's own, whichever is higher.
        val surfaceFoot = container.localPositionOf(sheet, Offset(0f, sheet.size.height.toFloat())).y
        val shown = minOf(container.size.height.toFloat(), surfaceFoot)
        return (foot - shown).coerceIn(0f, height)
    }

    /**
     * Whether the scroll the content is handing on is one the sheet does not
     * follow: a wheel's, a trackpad's or a scrollbar thumb's. A wheel moves the
     * sheet a detent at a time instead, and keeps the scrolls it did that with
     * from the content: see [sheetWheel]. A thumb scrolls the content and only
     * the content, at every detent.
     *
     * A thumb's drag goes through the chain as a swipe does, so a collapsing
     * top bar follows it, and so it reached [nestedScrollConnection] as a drag
     * of the content up: a thumb dragged down a half-height sheet's list
     * opened the sheet to full height before the list moved at all. The thumb
     * says so round its dispatch, with [thumbScrolling].
     */
    private val scrollsInPlace: Boolean get() = finger.wheeling || ThumbScrolls.inProgress || !finger.pressed

    // **`!finger.pressed`: a scroll no finger is making is the content's
    // alone**, added for 0.5.13. Compose hands a `bringIntoView`'s scroll to
    // the parents as `UserInput`, the same as a drag's, so what a list could
    // not scroll of it went on to the sheet and moved it as a drag would, to
    // hidden if it was enough. Reported from Anyways: clicking a plan in its
    // paywall on the web focused it, focus brought it into view, and the
    // paywall closed. A keyboard's scroll comes the same way. A fling's comes
    // as `SideEffect`, which was never the sheet's; only a finger drags it.

    /**
     * Whether the fling the content is handing on is one the sheet leaves
     * alone, for the same reason: a wheel's or a trackpad's as it stops, or a
     * scrollbar thumb's let go, which says so with [flingingInPlace].
     *
     * A wheel flings at all because Compose flings a scrollable when a wheel
     * stops if its fling is not Compose's own default, which is so under a
     * `LocalScrollFeel`, on iOS by default, and for a list that snaps. Found
     * in the 0.5.0 review, 2026-10-21: that fling came down the chain as a
     * finger's does, and a flick of a trackpad in a half-height sheet's list
     * opened the sheet to full height; one back up past the list's top could
     * throw a sheet opened by a button closed.
     */
    private suspend fun flingsInPlace(): Boolean =
        finger.wheeling || currentCoroutineContext()[FlingInPlaceKey] != null

    private fun nearestAllowed(at: Float): SheetDetent? {
        val anchors = anchoredState.anchors
        var nearest: SheetDetent? = null
        var best = Float.MAX_VALUE
        for (index in 0 until anchors.size) {
            val position = anchors.positionAt(index)
            val detent = anchors.anchorAt(index) ?: continue
            if (position.isNaN() || !flingMayLandOn(detent)) continue
            if (abs(position - at) < best) {
                best = abs(position - at)
                nearest = detent
            }
        }
        return nearest
    }

    /**
     * Which detent [velocity] is aimed at, or null when there is nothing to aim.
     *
     * Split from [settleWhereAimed] because it is the whole of the behaviour and
     * none of the machinery: the decision is arithmetic over the anchors and can
     * be asserted directly, where animating to it needs a frame clock and a
     * composition. `SheetSettleTest` reads this; the animation is Foundation's
     * and is covered by the sheet's own gesture tests.
     *
     * Null means "no opinion" — no anchors, nothing that counts as a flick, or a
     * projection that lands nowhere allowed — and the caller falls back to
     * settling by position, which is what the sheet has always done.
     *
     * ### [minVelocity] is the whole of "a flick has to be one"
     *
     * The first version of this had no floor at all, and said so in as many
     * words: the only guard was `velocity == 0f`, exact equality. That is a
     * threshold of one pixel per second, and it is why the sheet became too easy
     * to close.
     *
     * The reason it was left out was sound and incomplete. A *velocity* threshold
     * of the usual kind gives "one detent per flick however hard", which is the
     * behaviour the projection exists to replace. But a floor on whether the
     * projection is consulted at all is a different thing: above it the response
     * is still continuous in the throw and still skips detents, and below it a
     * finger coming to rest settles by position exactly as it always did.
     *
     * What made the absence bite is that a flick's velocity is not the only thing
     * carrying the sheet. `onPostScroll` has already dragged it part of the way,
     * so the projection only has to cover the remainder — measured in
     * `SheetFlickTest`, 450px/s was enough once the finger had carried the sheet
     * 40% of the way, against the ~1260px/s the same sheet needs from rest.
     */
    internal fun detentAimedAt(velocity: Float, minVelocity: Float): SheetDetent? {
        val from = anchoredState.offset
        val anchors = anchoredState.anchors
        if (from.isNaN() || anchors.size == 0) return null
        if (abs(velocity) < minVelocity) return null

        // Where the throw would carry the sheet: kept up for a fifth of a second
        // more (see [SheetProjectionSeconds]). Continuous in the throw — a hard
        // one goes a detent, a soft one nowhere.
        val projected = from + velocity * SheetProjectionSeconds
        var aimed: SheetDetent? = null
        var aimedAt = Float.NaN
        var best = Float.MAX_VALUE
        // The next detent the throw is heading for, which an ordinary throw stops at.
        var next: SheetDetent? = null
        var nextAt = Float.NaN
        for (index in 0 until anchors.size) {
            val at = anchors.positionAt(index)
            if (at.isNaN()) continue
            val detent = anchors.anchorAt(index) ?: continue
            if (!flingMayLandOn(detent)) continue
            val distance = abs(at - projected)
            if (distance < best) {
                best = distance
                aimed = detent
                aimedAt = at
            }
            val ahead = (at - from) * sign(velocity)
            if (ahead > 1f && (next == null || ahead < (nextAt - from) * sign(velocity))) {
                next = detent
                nextAt = at
            }
        }
        // Past the next detent only on a throw meant to go past it: see
        // [SheetSkipVelocity]. Under it, a flick from the top stops at the middle.
        val skip = with(anchorDensity ?: Density(1f)) { SheetSkipVelocity.toPx() }
        if (next != null && aimed != null && abs(velocity) < skip && (aimedAt - nextAt) * sign(velocity) > 0f) return next
        return aimed
    }

    /**
     * Hands scroll between the sheet and whatever scrolls inside it.
     *
     * The rule: dragging *down* moves the inner list until it reaches its top,
     * then moves the sheet. Dragging *up* moves the sheet until it is fully
     * expanded, then moves the list. Without it, a sheet with a `LazyColumn`
     * inside is either undraggable or unscrollable, depending on which
     * modifier won.
     *
     * @param settleSpec How the sheet finishes its travel once a fling hands
     *   over. **The same spec the sheet's own `flingBehavior` uses**, and it is
     *   a parameter for that reason: two settling policies on one sheet is a
     *   sheet that arrives differently depending on whether the gesture started
     *   on the handle or in the list.
     *
     *   It also has to be passed rather than assumed, because the alternative is
     *   the overload that takes a velocity — and that one *throws* on a state
     *   built without positional and velocity thresholds, which this one is.
     *   Scrolling anything inside a sheet crashed on it.
     */
    internal fun nestedScrollConnection(
        settleSpec: AnimationSpec<Float>,
        flickVelocity: Float,
        minThrow: Float = 0f,
    ): NestedScrollConnection =
        object : NestedScrollConnection {

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val sheet = sheetPreScroll(available, source).y
                // **What the sheet left of a scroll up, the room at the top
                // takes before the content moves**, the floating controls in
                // it going up with the content: see [FloatingControlPlacement.Top].
                // From every source, a fling's and a wheel's too, since it is
                // the content's own scroll and not a move of the sheet's.
                //
                // **Only once the content has shown it scrolls on**: the first
                // scroll up of a gesture goes to the content, and the room
                // takes the ones after it only if the content took that one.
                // Content that fits has nothing to bring up from below, and
                // moving it up into the room only for it to drop back is a
                // bounce. See [contentScrollsUp].
                val rest = available.y - sheet
                val room = if (contentScrollsUp == true) topRoomScroll?.takeUp(rest) ?: 0f else 0f
                if (room != 0f && source == NestedScrollSource.UserInput) offeredToChild -= room
                return Offset(0f, sheet + room)
            }

            private fun sheetPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // A wheel's or a trackpad's: all of it where it is moving the
                // sheet, which it does by detents and not by this. Or a
                // scrollbar's thumb, or nobody's: the content's alone.
                if (scrollsInPlace) return if (finger.wheeling) wheel.offered(delta).toOffset() else Offset.Zero
                // Landing on its own under the finger: the content's. See [leftToLand].
                if (landingOnItsOwn()) {
                    offeredToChild = delta
                    return Offset.Zero
                }
                // A stretch the finger opened closes before anything else moves.
                val paid = payBackOvershoot(delta)
                if (paid != 0f) sheetTookThisGesture = true
                val offered = delta - paid
                // Dragging up, sheet not yet expanded: the sheet takes it first —
                // unless the content scrolls where it is (see [scrollExpands]).
                val taken = if (offered < 0f && !scrollsWhereItIs()) anchoredState.dispatchRawDelta(offered) else 0f
                if (taken != 0f) {
                    sheetTookThisGesture = true
                    movedByContent = true
                }
                // As far up as it goes, and this gesture brought it there: the
                // rest is nobody's. See [sheetTookThisGesture].
                if (sheetTookThisGesture && offered < 0f) {
                    offeredToChild = 0f
                    return available.copy(x = 0f)
                }
                // What the child is about to be offered, remembered so the
                // callback below can tell how much of it the child wanted. The
                // two are one dispatch, so nothing can arrive in between.
                offeredToChild = offered - taken
                return (paid + taken).toOffset()
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Down the content is towards its end, which a scroll reports
                // as negative: see [contentScrolled].
                contentScrolled = (contentScrolled - consumed.y).coerceAtLeast(0f)
                // What the content was offered is what it took and what it
                // left; offered a scroll up, whether it took any says whether
                // the room may collapse for the rest of the gesture.
                if (consumed.y + available.y < 0f) contentScrollsUp = consumed.y < 0f
                // **The room at the top comes back first**, from what the
                // content had no use for at its top, before anything of it
                // moves the sheet: see [FloatingControlPlacement.Top].
                val back = topRoomScroll?.giveBack(available.y) ?: 0f
                return Offset(0f, back + sheetPostScroll(available, back, source).y)
            }

            private fun sheetPostScroll(available: Offset, back: Float, source: NestedScrollSource): Offset {
                // Dragging down and the list had nothing left to give: the sheet
                // takes the remainder and starts to close.
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Nor, at the content's top, does a wheel's remainder close the
                // sheet or drop it: it would be left between two detents with
                // no release to settle it.
                if (scrollsInPlace) return Offset.Zero
                // **Did the list move?** The difference between what the child
                // was offered and what it declined, which is how the sheet knows
                // whose gesture this is when the fling arrives. See `onPostFling`.
                if (offeredToChild != available.y) listScrolled = true
                // Less the room that came back.
                val offered = available.y - back
                // Landing on its own: nothing of the drag moves it. See [leftToLand].
                if (landingOnItsOwn()) return Offset.Zero
                // Up past the end of a list scrolling where it is: the end, not
                // the sheet's. It stays put, as UIKit's does with the same
                // setting. See [scrollExpands].
                if (offered < 0f && scrollsWhereItIs()) return Offset.Zero
                // **A drag that scrolled the list stops at its top.** What is
                // left of it once the list has nowhere further to go is not
                // handed to the sheet: the finger was scrolling, and a long
                // swipe back to the top of a list went on to drag the sheet
                // down, or shut it, in the same movement. Reported from Anyways
                // for 0.5.7: *"the user tries to scroll up a list, and it just
                // drags the sheet down"*. A drag that starts with the list
                // already at its top moves the sheet, as it always did, and a
                // fling never does; so reaching the top and lifting the finger
                // is all it takes to drag the sheet next.
                if (offered > 0f && listScrolled && !sheetTookThisGesture) return Offset.Zero
                // ...as far as it is allowed to go, and no further. A sheet with
                // a form in it is dragged by its content as often as by its
                // handle, so the floor has to hold here too.
                val toSheet = roomBeforeFloor(offered)
                val taken = anchoredState.dispatchRawDelta(toSheet)
                if (taken != 0f) {
                    sheetTookThisGesture = true
                    movedByContent = true
                }
                val leftOver = offered - taken
                val stretched = if (leftOver > 0f) stretchDown(leftOver) else 0f
                return (taken + stretched).toOffset()
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                // The finger has lifted: whatever settles the sheet now is not a
                // hand on it, and its landing is reported as a throw's is.
                movedByContent = false
                // A wheel's or a thumb's: the content's alone, as its scroll was,
                // or nobody's, where the scroll moved the sheet.
                if (flingsInPlace()) return if (finger.wheeling && wheel.holds) available else Velocity.Zero
                // A swipe across a sheet that was moving: the sheet's own drag
                // sends it on. See [caughtAcross].
                if (caughtAcross) return Velocity.Zero
                // Landing on its own: the release is the list's. See [leftToLand].
                if (landingOnItsOwn()) return Velocity.Zero
                // **The sheet was moving under the finger when it let go**, so
                // the release is the sheet's, whatever the list did earlier in
                // the gesture. UIKit's rule: once a scroll view at its top has
                // handed the pan to its sheet, the sheet's pan decides where it
                // goes, at the speed it was going.
                //
                // Before, a downward release went to the list first, and the
                // sheet read what its fling handed back a frame or two later —
                // or, if the list had moved at all in the gesture, nothing: a
                // reader who scrolled up to the top and pulled on down, the most
                // natural way to put a sheet away on an iPhone, had the flick
                // ignored and the sheet spring back.
                //
                // Where the throw carries it, as for a throw of the handle.
                //
                // **And up, where this gesture has brought it to its top**, or
                // the list would have the throw. See [sheetTookThisGesture].
                if (!restingAtADetent() || (sheetTookThisGesture && available.y < 0f)) {
                    listScrolled = false
                    releasedBySheet = true
                    try {
                        settleWhereAimed(finger.throwOf(available.y, minThrow), settleSpec, flickVelocity)
                    } catch (caught: CancellationException) {
                        // Caught by a finger: the post-fling that would clear
                        // this never runs. See [finger].
                        releasedBySheet = false
                        throw caught
                    }
                    releaseOvershoot(settleSpec)
                    return available
                }
                // A fling that started in the list belongs to the sheet only
                // while the sheet is the thing that has been moving.
                val offset = anchoredState.offset
                // The tallest detent that has an anchor. `detents.last { … }`
                // named one the filtered anchor set may not carry, which reads
                // back as `NaN` — and threw outright on a sheet whose only
                // allowed position is hidden. The guard below already treats
                // `NaN` as "cannot tell", so an absent anchor lands there.
                val expanded = allowedDetents.lastOrNull { it != SheetDetent.Hidden }
                val expandedOffset = expanded
                    ?.let { anchoredState.anchors.positionOf(it) }
                    ?: Float.NaN
                return if (
                    available.y < 0 &&
                    // A list scrolling where it is flings where it is.
                    !scrollsWhereItIs() &&
                    !offset.isNaN() &&
                    !expandedOffset.isNaN() &&
                    offset > expandedOffset
                ) {
                    settleWhereAimed(available.y, settleSpec, flickVelocity)
                    available
                } else {
                    Velocity.Zero
                }
            }

            /**
             * What the inner scrollable's fling did not want.
             *
             * **A fling the list spent itself on is not a sheet flick**, and this
             * is where that had to be said. The callback above carries the rule
             * and four guards; this one, which is where *every downward flick
             * actually lands*, had none — it projected whatever velocity arrived,
             * from whoever.
             *
             * The velocity that arrives is large, too. Compose's fling behaviour
             * cancels its decay on the first frame a delta is not fully consumed
             * and hands up the *instantaneous* velocity, and this connection
             * declines everything that is not `UserInput` — so that frame
             * consumes nothing and a list passes on very nearly the whole throw.
             * `WheelPicker`'s containment records the same handoff from the other
             * side and names the sheet as what it leaked into.
             *
             * So [listScrolled] decides, and **not [consumed]**, which was the
             * first attempt and does not work: the decay loses a frame's worth of
             * velocity before it cancels, about 6% of the throw, so `consumed` is
             * non-zero even when the list absorbed nothing at all. It failed the
             * deliberate 3600px/s flick, which is the gesture this whole path
             * exists for.
             *
             * What separates the two cases is whether the **list moved**. A reader
             * who scrolled a list and let go was moving the list, and its
             * leftovers are not an instruction to the sheet. A reader whose list
             * was already at its top never moved it, and their flick is the
             * sheet's to answer — which is exactly the case the projection was
             * added for.
             */
            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {
                val wasTheList = listScrolled
                // The gesture is over either way, and `onDragStopped` always
                // reaches here — with a zero velocity if the finger simply
                // stopped — so this is the reliable place to forget it.
                listScrolled = false
                sheetTookThisGesture = false
                contentScrollsUp = null
                if (caughtAcross) return Velocity.Zero
                // Landing on its own, and left to: settling it now would start
                // its landing over. See [leftToLand].
                if (landingOnItsOwn()) return Velocity.Zero
                // A wheel's or a thumb's moved the content and not the sheet:
                // nothing to settle, and only a stretch, were there one, to let go.
                if (flingsInPlace()) {
                    releaseOvershoot(settleSpec)
                    return Velocity.Zero
                }
                // Already answered, in `onPreFling`, with nothing left over.
                if (releasedBySheet) {
                    releasedBySheet = false
                    return Velocity.Zero
                }
                if (wasTheList) {
                    anchoredState.settle(settleSpec)
                } else {
                    // Past the same distance gate as every other release: a
                    // twitch on a list already at its top, which never moved
                    // the sheet, was projected straight through and could put
                    // the sheet away.
                    settleWhereAimed(finger.throwOf(available.y, minThrow), settleSpec, flickVelocity)
                }
                // **And the stretch this path opened has to come back.** A drag
                // on the *content* reaches `stretchDown` through `onPostScroll`
                // above, and until this line the only `releaseOvershoot` in the
                // library was `SheetOverscroll`'s — which is the handle's path.
                // So an undismissable sheet pushed below its floor by its own
                // list stayed there after the finger lifted: no detent had
                // changed, so nothing settled it, and the stretch is what the
                // layout subtracts. The docs promise the opposite in as many
                // words — *"a drag to the bottom, which springs back instead of
                // closing"*.
                //
                // After the settle rather than before it, for the reason
                // `SheetOverscroll.applyToFling` gives: a flick that carries the
                // sheet somewhere else should not be fighting a stretch
                // unwinding underneath it.
                releaseOvershoot(settleSpec)
                return available
            }

            private fun Float.toOffset() = Offset(0f, this)
        }
}

/**
 * Creates a [SheetState].
 *
 * @param detents Where the sheet may rest. Order matters: [SheetState.expand]
 *   goes to the last, [SheetState.partialExpand] to the first visible one.
 * @param initialDetent Where the sheet starts.
 * @param confirmDetentChange Which of [detents] the sheet may rest at. Return
 *   false and that detent gets no anchor, so there is nothing there for a drag
 *   to reach — the sheet meets the end of its travel rather than following the
 *   finger and springing back. The detent the sheet is currently settled at is
 *   always kept regardless, because a sheet with no anchor for its own position
 *   has no position at all.
 *
 *   The usual case is refusing [SheetDetent.Hidden] on a sheet the user must
 *   deal with, and it composes with `initialDetent = SheetDetent.Hidden`: the
 *   sheet opens from hidden because that is where it already is, and once it has
 *   settled anywhere else, hidden stops being somewhere it can be dragged back
 *   to. But see [ModalBottomSheet] before reaching for any of this — a sheet
 *   that cannot be dismissed is a trap and is nearly always the wrong answer.
 */
@Composable
fun rememberSheetState(
    detents: List<SheetDetent> = BottomSheetDefaults.Detents,
    initialDetent: SheetDetent = detents.firstDetent(),
    confirmDetentChange: (SheetDetent) -> Boolean = { true },
): SheetState {
    val state = remember {
        SheetState(detents, initialDetent, confirmDetentChange)
    }
    // The list is re-read every composition, so a screen can swap detents as its
    // content changes without rebuilding the state and losing the position.
    state.detents = detents
    return state
}

/**
 * Turns a list of detents into anchor offsets, in pixels from the top.
 *
 * Pure, and tested directly, because this is where a sheet's positions actually
 * come from and the failures are arithmetic rather than visual — a detent
 * resolving off-screen, or two detents landing on the same offset.
 *
 * Two things happen here beyond the arithmetic:
 *
 * - **The measured peek wins over the detent's fallback.** [SheetDetent.peek]
 *   carries a fixed height so a sheet has somewhere to sit before its header has
 *   been measured; once it has, the real height replaces it. [SheetDetent.parts]
 *   is the same, with the pinned parts' height.
 * - **Duplicates are dropped.** Two anchors at the same offset make
 *   `settledValue` ambiguous, and the sheet flickers between two names for one
 *   position. It happens easily: on a short screen `Half` and `Expanded` can
 *   both resolve to the full container height.
 */
internal fun resolveAnchors(
    detents: List<SheetDetent>,
    containerHeight: Float,
    sheetHeight: Float,
    peekHeight: Float,
    density: Density,
    slotsHeight: Float = 0f,
): LinkedHashMap<SheetDetent, Float> {
    val positions = LinkedHashMap<SheetDetent, Float>()
    if (containerHeight <= 0f) return positions

    for (detent in detents) {
        val offset = detentOffset(
            detent = detent,
            containerHeight = containerHeight,
            sheetHeight = sheetHeight,
            peekHeight = peekHeight,
            density = density,
            slotsHeight = slotsHeight,
        )
        if (positions.values.none { abs(it - offset) < 0.5f }) {
            positions[detent] = offset
        }
    }
    return positions
}

/**
 * Where one detent puts the sheet's top edge, in pixels from the container's top.
 *
 * Pulled out of [resolveAnchors] so that [SheetState.offsetOf] can ask the same
 * question about a detent the anchors do not have — which is the ordinary state
 * of a detent whose offset another one got to first, since a duplicate is dropped
 * above. Pure, and takes everything it needs, so the two answers cannot drift.
 */
internal fun detentOffset(
    detent: SheetDetent,
    containerHeight: Float,
    sheetHeight: Float,
    peekHeight: Float,
    density: Density,
    slotsHeight: Float = 0f,
): Float {
    val visible = when {
        detent.id == PeekDetentId && peekHeight > 0f -> peekHeight
        detent.id == SlotsDetentId && slotsHeight > 0f -> slotsHeight
        else -> with(density) { detent.resolve(this, containerHeight, sheetHeight) }
    }
    // **Any detent may reach the very top of the container**, `Full` and a
    // caller's own `fraction(1f)` included. Asked for: "when a sheet expands to
    // the top of the screen, can we make the top of it go all the way to the top
    // of the screen". It used to stop 12dp short, so its rounded corners had a
    // strip of page above them to read against; at the top they are the
    // display's own corners now, and the drag handle and the header are kept
    // below the status bar by `sheetTopInset`, which pads the chrome rather than
    // moving the sheet.
    return containerHeight - visible.coerceIn(0f, containerHeight)
}

/**
 * The sheet the content is inside, or null outside one.
 *
 * Lets content react to its own sheet — collapsing a header as it expands,
 * disabling a control while it is closing — without the screen threading the
 * state down by hand.
 */
val LocalSheetState = staticCompositionLocalOf<SheetState?> { null }

/**
 * Whether the content is under a sheet's handle band, which is its top padding.
 *
 * Read by [SheetHeader], which then leaves its own top padding to the band rather
 * than adding a second one under it.
 */
internal val LocalSheetBand = staticCompositionLocalOf { false }

/**
 * Inside a sheet whose handle floats over its content, `dragHandleFloats`: how
 * far down the content's top the handle and the status bar reach, live. A bar
 * at the top of the content keeps clear of it as it would of the status bar
 * ([io.kontour.ui.nav.TopBarDefaults.windowInsets]); null elsewhere.
 */
internal val LocalSheetTopRoom = staticCompositionLocalOf<androidx.compose.foundation.layout.WindowInsets?> { null }

/**
 * The widest the sheet below gets, where it is not [BottomSheetDefaults.MaxWidth]:
 * what a [ModalBottomSheet] hands the sheet it draws, [BottomSheetDefaults.ModalMaxWidth].
 * A local rather than a parameter, because `BottomSheet` is public and the cap is
 * the modal's own. Read once, at the top of `BottomSheet`.
 */
internal val LocalSheetMaxWidth = staticCompositionLocalOf<Dp?> { null }

/**
 * Marks the part of a sheet that [SheetDetent.peek] shows.
 *
 * Put it on the header. The sheet then peeks exactly far enough to show that,
 * whatever it turns out to be — which is what a fixed peek height cannot do,
 * since a header's height changes with the user's font scale and with what is
 * actually in it. A stop header and a trip header are different heights, and
 * both change again at 200% type.
 *
 * Inert outside a sheet, and inert if the sheet has no `peek` detent.
 */
@Composable
fun Modifier.sheetPeekAnchor(): Modifier {
    val state = LocalSheetState.current ?: return this
    val density = LocalDensity.current
    return onGloballyPositioned { coordinates ->
        state.peekAnchorCoordinates = coordinates
        state.measurePeek()
        state.updateAnchors(density)
    }
}

/** The orientation every sheet in this library drags along. */
internal val SheetOrientation = Orientation.Vertical

/**
 * How far above its top detent a sheet may be pulled, as a share of the window.
 *
 * A twelfth. Chosen against the two failures either side of it: much less and
 * the stretch is indistinguishable from the rigid stop it replaces, much more
 * and the gap reads as a detent the sheet forgot to settle at.
 */
private const val OvershootShare = 1f / 12f

/**
 * How close to a detent, as a share of the way from the anchor before it, a
 * sheet dragged by hand counts as there: where its tick plays. See
 * [SheetState.detentArrivedAt].
 */
internal const val ArrivedShare = 0.03f

/**
 * What both an empty [SheetState] and an emptied one say.
 *
 * One message, because they are the same mistake arriving by two routes and a
 * caller should not have to recognise two.
 */
private const val EmptyDetents: String =
    "SheetState was given no detents. A sheet needs at least one position it can rest " +
        "at, and `detents` is often a filtered list — `rememberSheetState(detents = " +
        "all.filter { … })` — so an empty one usually means the filter matched nothing. " +
        "Keep SheetDetent.Hidden if nothing else applies."

/**
 * [List.first] with that message instead of `NoSuchElementException`.
 *
 * `initialDetent` defaults to `detents.first()`, and a default argument is
 * evaluated at the **call site** — before the function body, and so before the
 * `require` inside [SheetState] that exists to catch exactly this. An empty list
 * therefore failed with "List is empty." and a stack trace pointing at
 * `rememberSheetState`, which is true and useless.
 */
private fun List<SheetDetent>.firstDetent(): SheetDetent =
    firstOrNull() ?: throw IllegalArgumentException(EmptyDetents)

/**
 * How far a throw carries a sheet past where the finger let go of it: the throw
 * kept up for this long. The detent nearest where that lands is where it goes.
 *
 * **A fifth of a second, so a flick has to be meant.** It was half a second,
 * UIKit's deceleration, after closing a sheet by flicking was reported as taking
 * *"too much effort"* — but that report came from a velocity tracker that read
 * many flicks as no speed at all, which `SheetFinger` has since answered. At half
 * a second every 100dp/s carried the sheet 50dp, and together with a rule that
 * any flick moved at least a detent, a sheet went away on a twitch: *"it has to
 * feel intentional, not just like you accidentally moved your finger and boom,
 * flicked"*. Now, on a phone, a sheet at its middle detent closes from a 48dp
 * drag thrown at about 750dp/s — a deliberate flick — or from being hauled past
 * half way. Material's own sheet projects a release a tenth of a second to
 * decide whether it hides.
 */
internal const val SheetProjectionSeconds: Float = 0.2f

/**
 * Runs [fling], a scrollbar thumb's let-go handed down the scroll chain, as a
 * fling no sheet it passes through answers.
 *
 * The thumb flings nothing, so that whatever collapses as the content scrolls
 * settles where a swipe let go would leave it, and a sheet took that for a
 * release of its own. Found in the 0.5.0 review, 2026-10-21: the thumb's drag
 * never moved the sheet, so nothing in the gesture said the list had, and the
 * sheet's finger, which follows a mouse's press as it does a finger's, read the
 * mouse as still moving when it let go. A thumb dragged quickly down a
 * half-height sheet and let go closed the sheet, and up opened it to full
 * height.
 *
 * Said in the fling's own coroutine rather than in a flag on the sheet: the
 * fling suspends while anything in the chain settles, and a finger that lands
 * in the meantime has a release of its own that the sheet must still answer.
 */
internal suspend fun flingingInPlace(fling: suspend () -> Unit): Unit = withContext(FlingInPlace) { fling() }

/** Marks a fling's coroutine as [flingingInPlace]'s. */
private object FlingInPlace : AbstractCoroutineContextElement(FlingInPlaceKey)

private object FlingInPlaceKey : CoroutineContext.Key<FlingInPlace>

/**
 * How fast a gesture on a sheet's **content** has to be leaving the glass to
 * count as a flick of the sheet.
 *
 * Per second, so it is a velocity written as the distance one second of it would
 * cover. Below this a release settles by position; above it the velocity is
 * projected and the sheet goes where the throw was aimed, skipping detents on the
 * way if it was hard enough. See [SheetState.detentAimedAt].
 *
 * **300dp/s, between two reports.** The projection shipped with no floor at all,
 * and flicking was reported as too sensitive, *"especially if I've just scrolled
 * to the top of a list within the sheet"* — the drag has already carried the sheet
 * most of the way and the velocity only has to cover what is left. The floor went
 * to 500dp/s, and then closing a sheet by flicking was reported as taking too much
 * effort. `SheetFlickTest`'s slow control, 225dp/s after carrying the sheet 40% of
 * the way, is still under it; a real flick is well over. A number to tune on a
 * device, which the catalog's diagnostics page is for.
 *
 * A throw of the sheet itself — its handle, its surface — has
 * [SheetHandleFlickVelocity], the same speed.
 *
 * Here rather than on `BottomSheetDefaults`, like the other numbers here: it is a
 * fact about how a hand moves, not a number a brand restyles, and the literals
 * ratchet in `check-components.py` counts the ones that sit in a `Defaults`
 * object as knobs somebody is expected to reach for.
 */
internal val SheetFlickVelocity: Dp = 300.dp

/**
 * How far a finger has to run one way for its release to count as a throw of
 * the sheet: about seven and a half millimetres on a phone. See
 * `SheetFinger.throwOf`.
 *
 * It was 14dp, a little past touch slop, set between a roll-off off the glass
 * that must not move a sheet and the gentlest flick the suite then threw. But
 * the sheet's own drag takes a finger at 14dp too, so on a phone any drag that
 * started at all threw the sheet a detent if it was moving when it lifted: a
 * couple of millimetres' flick put a sheet away, reported as *"way too easy to
 * flick the sheet closed"*. 32dp was *"still a bit too easy"*. A flick meant
 * to move a sheet runs well past this; a shorter one lets the sheet settle
 * where it is nearest.
 */
internal val SheetMinThrow: Dp = 48.dp

/**
 * How fast a release of the sheet itself has to be to count as a flick. Above
 * it the sheet goes to the detent nearest where the throw projects (see
 * [SheetProjectionSeconds]); below it, the nearest detent.
 *
 * The same as [SheetFlickVelocity] for a gesture on the content. It was
 * Compose's own bar for a fling, 125dp/s, a quarter of that, on the grounds
 * that nothing but a throw could be meant by moving the sheet itself; but at
 * that speed any release faster than a crawl moved a whole detent, and a sheet
 * flicked closed too easily.
 */
internal val SheetHandleFlickVelocity: Dp = 300.dp

/**
 * How fast a throw has to be to go past the next detent rather than stop there.
 *
 * Under it the projection still decides whether a flick moves the sheet at all,
 * but it moves one detent at most. Without it, the half second of projection took
 * an ordinary flick down from the top straight past the middle detent and
 * closed the sheet: from full height the middle is a short way off, and an easy
 * 2000px/s carries a thousand pixels on. Reported as "really easy to flick a
 * sheet past its middle detent".
 *
 * **5000dp/s, from 2500.** At 2500 it was still "quite sensitive to flicks for
 * travelling multiple detents", tried on a phone: an ordinary flick there is
 * two to four thousand dp a second, so half of them were over it. A hard,
 * deliberate throw is six thousand and more, and still closes the sheet in one.
 */
internal val SheetSkipVelocity: Dp = 5000.dp
