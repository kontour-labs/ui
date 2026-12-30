package io.kontour.ui.interaction

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputEventHandler
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * When [horizontalDragOwning] takes the gesture away from everything else.
 *
 * The two answers are not a preference. They follow from what the control does
 * with a press that never moves, and getting it wrong costs a real gesture in
 * either direction.
 */
internal enum class DragClaim {

    /**
     * On the down, before anything has moved.
     *
     * For a control where pressing is already a value change — a slider jumps
     * its thumb to the finger, so there is nothing to wait and see about. There
     * is also nothing to lose: the press has no other meaning to preserve.
     */
    Press,

    /**
     * On the first pixel of movement, before any touch slop.
     *
     * For a control that is also tappable. A press that never moves is left
     * entirely alone, so the tap underneath still arbitrates normally and still
     * shows its press indication; the moment the finger travels at all, the
     * gesture is a drag and this takes it.
     *
     * "Before any touch slop" is the whole point rather than an optimisation —
     * see the note on the race below.
     */
    Movement,

    /**
     * Once the finger has moved a little, and only if it moved mostly along the
     * control's axis — otherwise not at all.
     *
     * For a control that lives inside a scroller running the other way and has to
     * share the finger with it: a swipe row in a list. [Movement] would take every
     * gesture that starts on the row, so the list could never be scrolled from one;
     * `draggable` waits for a full touch slop on its own axis while the list waits
     * for one on the other, and a thumb's arc loses that race to the list more
     * often than not — which was the swipe being "way too hard" on iOS.
     *
     * This decides early and by direction. Movement is gathered, unconsumed, until
     * it is [DirectionDecisionShare] of the touch slop — well before the list can
     * claim — and then the gesture is the control's if it is within 45° of the
     * control's axis. If it is not, nothing is decided yet: it keeps watching,
     * unclaimed, and the gesture is the list's once the list takes it, or once
     * the finger has gone [DirectionWatchSlop] touch slops without turning. A
     * thumb lands steeply and flattens into a swipe, and a sheet waits longer
     * than a list before it claims, so in a sheet that difference was every
     * such swipe. The travel gathered while deciding is handed on with the
     * claim, so none of it is lost.
     */
    Direction,
}

/**
 * A horizontal drag that keeps the pointer once it has it.
 *
 * ### Why not `Modifier.draggable`
 *
 * `draggable(Orientation.Horizontal)` waits for horizontal touch slop before it
 * claims anything. A vertical scroller above it — which is nearly everywhere a
 * control actually lives — is waiting for vertical slop at the same time, and
 * whichever axis crosses first takes the gesture and cancels the other.
 *
 * That is a race, and its outcome is an angle. Measured in a browser at phone
 * size on the built docs site, dragging a control 40px along its axis and a
 * varying distance across it: at 20px across the control tracked, at 40px across
 * it did not, and above that it never did. The threshold is a slope of one.
 * **A drag more than 45° off a control's axis belongs to the scroller.**
 *
 * The symptom is precise and was reported precisely, four rounds running:
 * dragging a control and letting your finger wander stops the drag *without you
 * lifting it*, and on a desktop the same thing happens if you press, drag, and
 * scroll a little. The finger is still down and the control has stopped
 * listening. What makes it hard to see is that the ordinary gesture is fine —
 * once a control has claimed, current Compose consumes the whole change rather
 * than one axis of it, so the scroller can never come back for it. Only the
 * first few pixels decide, and only when they go the wrong way.
 *
 * So this never enters the race. It claims at [DragClaim.Press] or at
 * [DragClaim.Movement], both of which are before any slop, and from then on
 * consumes **every** change in **every** event — both axes, and every pointer on
 * the control. The parent never sees movement, never accumulates slop, and never
 * has anything to claim.
 *
 * ### What it costs, and who should pay it
 *
 * A control that owns its drag cannot be scrolled through. Put a finger on it,
 * drag down, and the page stays where it is.
 *
 * That is the right trade for a control whose drag *is* the control — a slider,
 * a segmented control's thumb — and the wrong one for almost everything else. A
 * `Switch`, a `TabBar` swipe, a `Carousel`: those are things you tap or flick
 * past, and every platform lets a diagonal drag from one scroll the page
 * instead. They keep `draggable` on purpose. `DragOwnershipTest`'s KDoc has the
 * inventory and the reasoning per component.
 *
 * ### The handlers are read, not captured
 *
 * `pointerInput` is keyed on [enabled] and [interactionSource], and neither of
 * those changes over a control's life — which is the point, because restarting
 * the node mid-gesture cancels the gesture. It also means the block runs *once*
 * and keeps whatever lambdas it closed over on the first composition, forever.
 *
 * That is a stale capture with a real symptom, reported as "move one end of a
 * range slider, then the other, and the first one goes back where it started".
 * `RangeSlider`'s emit rebuilds the pair from its `value` parameter on the first
 * emission of each gesture, and the `value` inside a first-composition lambda is
 * the range the slider was born with. Every gesture after the first undid the
 * one before it.
 *
 * So the three handlers go through [rememberUpdatedState] and are read at call
 * time. The node still never restarts, and it still calls the current lambdas.
 * A control whose handlers only touch snapshot state — the plain
 * [io.kontour.ui.components.selection.Slider] is one — was never affected,
 * which is exactly why this went unnoticed for as long as it did.
 *
 * ### It happened again, and the second time says what the first could not
 *
 * `ColourPicker` lost a hue the same way: set one on the track, press in the
 * spectrum, and the hue reverted to the colour the picker was born with — then
 * the rest of that gesture faithfully continued from the reverted value. One
 * bad emission, always on the press, always the birth value.
 *
 * **The `rememberUpdatedState` here could not prevent it**, and that is the part
 * worth understanding. It stores the latest *instance* it is handed. The picker
 * handed it `onStart = ::report` — a reference to a *local* function — which the
 * compiler memoizes with no captures at the reference site, so it is the same
 * first-composition instance on every recomposition. This local was faithfully
 * storing a stale closure.
 *
 * A lambda literal would not have been: the compiler records the transitive
 * captures of a lambda's body, including the parameters of any local function it
 * calls, so `{ report(it) }` is rebuilt when they change. The two spellings read
 * as the same thing. `check-components.py`'s rule 25 now bans the one that is
 * not, because a reviewer cannot see a missing `rememberUpdatedState` and can see
 * a `::`.
 *
 * The honest summary of both rounds: **a drag handler outlives the composition
 * that built it, so anything it reads from a parameter has to be read live.**
 * This local does that for the handlers; each handler has to do it for its own.
 *
 * @param claimsOn Whether the down itself is the gesture or only the movement
 *   after it. See [DragClaim]; it decides whether a tap survives.
 * @param onStart Called with the position the drag is taken at, in this node's
 *   coordinates — the down for [DragClaim.Press], the first move for
 *   [DragClaim.Movement].
 * @param onDelta Called with the horizontal movement since the last change.
 * @param onEnd Called when the pointer lifts or the gesture is cancelled. Not
 *   called at all for a press that never became a drag.
 * @param accepts Whether a gesture starting here belongs to this node at all.
 *   See [ownedDrag]; a horizontal owner rarely needs it, because the thing it is
 *   racing usually scrolls the other way.
 * @param holdable Whether what is under the press could be held to pick it up
 *   — a reorderable row — in which case a [DragClaim.Direction] waits for the
 *   finger to go past the hold's own wander, [PickUpHoldSlop], before it claims.
 *   A fingertip rolling as it presses travels further than a touch slop in half
 *   a second, and a row's swipe took that roll for a swipe and the row never
 *   lifted. Read once, at the press.
 * @param patientAt Whether a [DragClaim.Direction] starting here waits for the
 *   whole touch slop rather than [DirectionDecisionShare] of it. For a press on
 *   something a finger can hold to pick up: a held finger wanders a few pixels
 *   on a phone, and taking that wander for a swipe took the gesture from the
 *   hold under it — an event calendar's events could not be carried on Android.
 * @param steepest How far off its axis a [DragClaim.Direction] is still taken,
 *   as across over along: 1, the default, is 45 degrees. More for a control
 *   whose drag is the control and is often begun on a slant, a segmented
 *   control's thumb, which still leaves a page scroll, near straight up or
 *   down, to the page.
 */
@Composable
internal fun Modifier.horizontalDragOwning(
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    scope: CoroutineScope,
    claimsOn: DragClaim = DragClaim.Press,
    accepts: (Offset) -> Boolean = { true },
    patientAt: (Offset) -> Boolean = { false },
    holdable: () -> Boolean = { false },
    steepest: Float = 1f,
    onStart: (Offset) -> Unit,
    onDelta: (Float) -> Unit,
    onEnd: () -> Unit,
    /**
     * Called with the horizontal velocity, in pixels a second, when the finger
     * lifts at the end of a drag — before [onEnd], and not for a cancelled one.
     */
    onRelease: (Float) -> Unit = {},
): Modifier {
    val currentDelta by rememberUpdatedState(onDelta)
    val currentRelease by rememberUpdatedState(onRelease)
    return ownedDrag(
        enabled, interactionSource, scope, claimsOn, accepts, onStart, onEnd,
        onRelease = { velocity -> currentRelease(velocity.x) },
        along = Axis.Horizontal,
        patientAt = patientAt,
        holdable = holdable,
        steepest = steepest,
    ) { delta ->
        if (delta.x != 0f) currentDelta(delta.x)
    }
}

/**
 * [horizontalDragOwning], one drag per finger.
 *
 * For a control with more than one thing to hold — a range slider's two thumbs,
 * which two fingers can take at once. Every finger that lands on the node is
 * offered to [onStart]; the ones it takes are each a drag of their own, told
 * apart by their [PointerId], and end one at a time as each lifts. A finger it
 * declines is still consumed, as every change on the node is: the node owns the
 * gesture, and a finger it is not using is not one to hand to the scroller
 * under it either.
 *
 * Claimed on the press, as [DragClaim.Press] is, and with everything else
 * [horizontalDragOwning] says about ownership, including being taken over from
 * above: a finger an ancestor consumes first ends there, as cancelled.
 *
 * @param onStart Offered each finger as it lands, at its position in this
 *   node's coordinates. True takes it.
 * @param onDeltas The taken fingers' horizontal movement since their last
 *   change, **all of one event's at once**, in the order they were taken. Not
 *   one call per finger: two fingers moving in the same event moved at the same
 *   time, and a control that settles them one after the other settles the first
 *   against where the second *was* — a range slider's thumb pinned against a
 *   thumb that is already on its way somewhere else.
 * @param onEnd A taken finger lifting, or its drag cancelled.
 */
@Composable
internal fun Modifier.horizontalDragsOwning(
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    scope: CoroutineScope,
    onStart: (finger: PointerId, at: Offset) -> Boolean,
    onDeltas: (Map<PointerId, Float>) -> Unit,
    onEnd: (finger: PointerId) -> Unit,
): Modifier {
    // Read live, for the reason `horizontalDragOwning` gives at length.
    val currentStart by rememberUpdatedState(onStart)
    val currentDeltas by rememberUpdatedState(onDeltas)
    val currentEnd by rememberUpdatedState(onEnd)

    return if (!enabled) this else this.steadyPointerInput(enabled, interactionSource) {
        awaitEachGesture {
            val first = awaitFirstDown(requireUnconsumed = false)
            // In the order they were taken, each with the interaction it began.
            val held = LinkedHashMap<PointerId, DragInteraction.Start>()

            fun take(change: PointerInputChange) {
                change.consume()
                if (!currentStart(change.id, change.position)) return
                val started = DragInteraction.Start()
                held[change.id] = started
                interactionSource?.let { source -> scope.launch { source.emit(started) } }
            }

            fun letGo(finger: PointerId, cancelled: Boolean) {
                val started = held.remove(finger) ?: return
                interactionSource?.let { source ->
                    scope.launch {
                        source.emit(if (cancelled) DragInteraction.Cancel(started) else DragInteraction.Stop(started))
                    }
                }
                currentEnd(finger)
            }

            take(first)
            try {
                while (held.isNotEmpty()) {
                    val event = awaitPointerEvent()
                    val moved = LinkedHashMap<PointerId, Float>()
                    val ended = ArrayList<Pair<PointerId, Boolean>>()
                    for (finger in held.keys) {
                        val change = event.changes.firstOrNull { it.id == finger }
                        when {
                            // Gone from the event, or taken by an ancestor looking
                            // first: either way this finger's drag is not ours.
                            change == null || change.isConsumed -> ended += finger to true
                            !change.pressed -> {
                                change.consume()
                                ended += finger to false
                            }
                            else -> {
                                val dx = change.positionChange().x
                                if (dx != 0f) moved[finger] = dx
                            }
                        }
                    }
                    if (moved.isNotEmpty()) currentDeltas(moved)
                    for ((finger, cancelled) in ended) letGo(finger, cancelled)
                    // A finger arriving while another is held.
                    for (change in event.changes) {
                        if (change.pressed && !change.previousPressed && change.id !in held && !change.isConsumed) {
                            take(change)
                        }
                    }
                    event.changes.forEach { it.consume() }
                }
            } finally {
                // Cancelled, or the coroutine gone with fingers still down —
                // see `ownedDrag` for when Compose does that. Each drag ends.
                for (finger in held.keys.toList()) letGo(finger, cancelled = true)
            }
        }
    }
}

/** Which way a drag with a [DragClaim.Direction] is looking for. */
internal enum class Axis { Horizontal, Vertical, Both }

/**
 * The same drag, down the other axis.
 *
 * **[accepts] is not optional in practice here, and that is the difference.** A
 * horizontal owner races a *vertical* scroller, so the two want different
 * directions and taking the gesture at 45 degrees is a judgement about slope.
 * A vertical owner inside a vertical scroller has no such tell: every drag it
 * could take is a drag the page wanted, and a control that claimed them all
 * would make the page unscrollable wherever it sits.
 *
 * So the question becomes *where the finger went down* rather than *which way it
 * went*, and a vertical owner answers it by owning a handle rather than a
 * surface. `SegmentedControl` stacked is the case this was written for: a drag
 * that starts on the thumb carries it, and a drag that starts anywhere else is
 * the page's, which is what the control's own comment used to give as the reason
 * it had no vertical drag at all.
 */
@Composable
internal fun Modifier.verticalDragOwning(
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    scope: CoroutineScope,
    claimsOn: DragClaim = DragClaim.Press,
    accepts: (Offset) -> Boolean = { true },
    onStart: (Offset) -> Unit,
    onDelta: (Float) -> Unit,
    onEnd: () -> Unit,
    /** The vertical velocity the finger lifted with, before [onEnd]. See [horizontalDragOwning]. */
    onRelease: (Float) -> Unit = {},
): Modifier {
    val currentDelta by rememberUpdatedState(onDelta)
    val currentRelease by rememberUpdatedState(onRelease)
    return ownedDrag(
        enabled, interactionSource, scope, claimsOn, accepts, onStart, onEnd,
        onRelease = { velocity -> currentRelease(velocity.y) },
        along = Axis.Vertical,
    ) { delta ->
        if (delta.y != 0f) currentDelta(delta.y)
    }
}

/**
 * The same drag, both axes.
 *
 * For a control that can be sent away in more than one direction — a toast,
 * which dismisses toward the edge it is anchored to *or* sideways. Everything in
 * [horizontalDragOwning]'s note applies unchanged, including the cost: a control
 * that owns its drag cannot be scrolled through.
 *
 * The horizontal one is the common case and keeps the shorter name; this exists
 * because the loop underneath was already consuming both axes and forwarding
 * one of them.
 */
@Composable
internal fun Modifier.freeDragOwning(
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    scope: CoroutineScope,
    claimsOn: DragClaim = DragClaim.Press,
    /** See [horizontalDragOwning]: whether a gesture starting here is this node's. */
    accepts: (Offset) -> Boolean = { true },
    onStart: (Offset) -> Unit,
    onDelta: (Offset) -> Unit,
    onEnd: () -> Unit,
    /** The velocity the finger lifted with, before [onEnd]. See [horizontalDragOwning]. */
    onRelease: (Offset) -> Unit = {},
): Modifier {
    val currentDelta by rememberUpdatedState(onDelta)
    val currentRelease by rememberUpdatedState(onRelease)
    return ownedDrag(
        enabled, interactionSource, scope, claimsOn, accepts, onStart, onEnd,
        onRelease = { currentRelease(it) },
        along = Axis.Both,
    ) { delta ->
        if (delta != Offset.Zero) currentDelta(delta)
    }
}

/**
 * The loop both of the above are.
 *
 * Takes the whole [Offset] and lets the caller decide what to do with it, which
 * is the only difference between them.
 */
@Composable
private fun Modifier.ownedDrag(
    enabled: Boolean,
    interactionSource: MutableInteractionSource?,
    scope: CoroutineScope,
    claimsOn: DragClaim,
    accepts: (Offset) -> Boolean,
    onStart: (Offset) -> Unit,
    onEnd: () -> Unit,
    onRelease: (Offset) -> Unit = {},
    along: Axis = Axis.Both,
    patientAt: (Offset) -> Boolean = { false },
    holdable: () -> Boolean = { false },
    steepest: Float = 1f,
    onDelta: (Offset) -> Unit,
): Modifier {
    val currentPatient by rememberUpdatedState(patientAt)
    val currentHoldable by rememberUpdatedState(holdable)
    val currentStart by rememberUpdatedState(onStart)
    val currentDelta by rememberUpdatedState(onDelta)
    val currentEnd by rememberUpdatedState(onEnd)
    val currentRelease by rememberUpdatedState(onRelease)
    val currentAccepts by rememberUpdatedState(accepts)
    // The velocity's positions are the finger's in the root, not in this node.
    // **Not `change.position`**, which is local: a node that moves with its own
    // drag — a swipe row, a toast — sees the finger stay put under it, and a
    // release read from those positions was a flick of nothing, or the wrong
    // way. Reported as a fast swipe that showed its action at full size and then
    // snapped shut. Nor the sum of `positionChange()`: measured with a node
    // moving under a steady 1000px/s swipe, that read 358px/s, because what
    // the node's own moves hand back is not the finger's travel either.
    val placement = remember { NodePlacement() }

    return if (!enabled) this else this.onPlaced { placement.coordinates = it }.steadyPointerInput(enabled, interactionSource, claimsOn) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)

            // **Declined before anything is consumed, which is the whole point of
            // asking here.** Everything below this line takes both axes off
            // whoever else wanted them, so a node that is not going to use a
            // gesture has to say so before the first move rather than by ignoring
            // the deltas — an ignored delta is still a consumed one, and the
            // scroller underneath sees a finger that moved nothing.
            //
            // Returning leaves the down unconsumed and the gesture untouched.
            // `awaitEachGesture` waits for every pointer to lift before it starts
            // another, so the rest of this one is not picked up again here.
            if (!currentAccepts(down.position)) return@awaitEachGesture

            var press: DragInteraction.Start? = null
            fun claim(at: Offset) {
                val started = DragInteraction.Start()
                press = started
                interactionSource?.let { source -> scope.launch { source.emit(started) } }
                currentStart(at)
            }

            if (claimsOn == DragClaim.Press) {
                down.consume()
                claim(down.position)
            }

            // A gesture that ends without an up is a cancelled one — the pointer
            // was taken out from under us, the node was detached mid-drag, or the
            // platform withdrew the finger. Emitting `Stop` for that would tell
            // every ripple and every press state that the user finished, which is
            // the opposite of what happened.
            var cancelled = false
            // From the claim onward, for the release velocity.
            val velocity = VelocityTracker()
            // What a `Direction` claim has seen while it was still deciding.
            var gathered = Offset.Zero
            val decideAt = when {
                currentHoldable() -> maxOf(viewConfiguration.touchSlop, PickUpHoldSlop.toPx())
                currentPatient(down.position) -> viewConfiguration.touchSlop
                else -> viewConfiguration.touchSlop * DirectionDecisionShare
            }
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change: PointerInputChange? = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        cancelled = true
                        break
                    }
                    // **Taken over from above.** An ancestor looking first — the screen
                    // edge's back swipe, which claims in the initial pass — consumed
                    // the change before it reached here: the gesture is theirs now,
                    // and a row carrying on under a page being swiped away is two
                    // things answering one finger.
                    if (press != null && change.isConsumed) {
                        cancelled = true
                        break
                    }
                    if (!change.pressed) {
                        // The up as well, but only once this is genuinely a drag.
                        // Leaving it unconsumed let a clickable parent count the
                        // whole gesture as a tap on release; consuming it for a
                        // press that never moved would eat the tap this deliberately
                        // stayed out of the way of.
                        if (press != null) {
                            change.consume()
                            velocity.addPosition(change.uptimeMillis, placement.inRoot(change.position))
                            currentRelease(velocity.calculateVelocity().let { Offset(it.x, it.y) })
                        }
                        break
                    }
                    var delta = change.positionChange()
                    if (press == null) {
                        // Nothing has happened yet, so nothing is claimed and the
                        // event is left for whoever else wants it.
                        if (delta == Offset.Zero) continue
                        if (claimsOn == DragClaim.Direction) {
                            // Somebody nearer the pointer, or a scroller that has
                            // already made up its mind, has the gesture.
                            if (change.isConsumed) return@awaitEachGesture
                            gathered += delta
                            if (gathered.getDistance() < decideAt) continue
                            val mostlyAlong = when (along) {
                                Axis.Horizontal -> abs(gathered.x) * steepest >= abs(gathered.y)
                                Axis.Vertical -> abs(gathered.y) * steepest >= abs(gathered.x)
                                Axis.Both -> true
                            }
                            if (!mostlyAlong) {
                                // **Not yet, rather than never.** It used to give the
                                // gesture away here, on its first few pixels, and a
                                // thumb lands steeply before it flattens into a swipe:
                                // in a sheet, which waits longer than a list before
                                // it takes a finger, the row let go of every such
                                // swipe and the sheet moved instead. Reported for
                                // 0.5.3 as swipe actions in a bottom sheet being
                                // hard to drag sideways, *"because the sheet often
                                // just takes over"*.
                                //
                                // So it keeps watching, claiming nothing, while the
                                // thing running the other way still has its own slop
                                // to travel, and claims if the finger turns along its
                                // axis first. What does run the other way takes the
                                // gesture by consuming it on the main pass, after
                                // this has seen it, so this looks again once every
                                // node has had the event, as Compose's own slop does.
                                // Past [DirectionWatchSlop] with nobody claiming, the
                                // finger's way is plain and it is not this one.
                                if (gathered.getDistance() >= viewConfiguration.touchSlop * DirectionWatchSlop) {
                                    return@awaitEachGesture
                                }
                                val after = awaitPointerEvent(PointerEventPass.Final)
                                if (after.changes.firstOrNull { it.id == down.id }?.isConsumed != false) {
                                    return@awaitEachGesture
                                }
                                continue
                            }
                            // Ours, including the travel spent deciding.
                            delta = gathered
                        }
                        claim(change.position)
                        velocity.addPosition(change.uptimeMillis, placement.inRoot(change.position))
                    } else {
                        velocity.addPosition(change.uptimeMillis, placement.inRoot(change.position))
                    }
                    // Every change, both axes. See above: the cross-axis half is what
                    // the scroller would otherwise use to win the race, and a second
                    // finger on the same control is a second way to lose it.
                    event.changes.forEach { it.consume() }
                    currentDelta(delta)
                }
            } catch (stopped: CancellationException) {
                // **The coroutine itself going away, which the loop cannot see.**
                //
                // The `break` above covers a gesture that ends badly. It does not
                // cover this function not being here any more, and Compose has a
                // reason to do that which has nothing to do with pointers. It is
                // one [steadyPointerInput] has kept from here since 0.6.3, and
                // this is still what settles a control whose node goes away:
                // `SuspendingPointerInputModifierNode` resets its handler when
                // the node's `Density` changes, and a `Density` carries the font
                // scale. So a **Text size screen** — the one screen in an app
                // where using a control changes the type scale the control is
                // laid out with — cancels this mid-drag, every time, while the
                // finger is still down.
                //
                // Reported as controls going weird when the text size changes,
                // "but only sometimes", with a picture of a segmented control's
                // thumb a fifth too wide and sitting between two segments. That
                // is a control whose `dragging` is still true: the end of the
                // gesture was the line after the loop, and the loop never
                // returned. `StrandedThumbTest` is the reproduction.
                //
                // It could not carry the gesture on: a restarted handler waits
                // for a fresh `awaitFirstDown`, and a finger that is already
                // down never sends another one. So a drag over the sizes of
                // type stopped at the first it came to, one short of the
                // finger or more.
                cancelled = true
                throw stopped
            } finally {
                press?.let { started ->
                    interactionSource?.let { source ->
                        scope.launch {
                            source.emit(
                                if (cancelled) {
                                    DragInteraction.Cancel(started)
                                } else {
                                    DragInteraction.Stop(started)
                                }
                            )
                        }
                    }
                    currentEnd()
                }
            }
        }
    }
}

/**
 * `pointerInput`, but one that goes on with a drag while the density changes.
 *
 * Compose starts a `pointerInput` again whenever its density does, and the font
 * scale is part of that, so a control that sets the size of type ended its own
 * drag at the first size it came to. Nothing a drag here has read goes out of
 * date: the scope's density is read as it is used. So while a finger is down the
 * restart waits, until the next one lands.
 */
private fun Modifier.steadyPointerInput(vararg keys: Any?, handler: PointerInputEventHandler): Modifier =
    this then SteadyPointerInputElement(keys.toList(), handler)

private class SteadyPointerInputElement(
    private val keys: List<Any?>,
    private val handler: PointerInputEventHandler,
) : ModifierNodeElement<SteadyPointerInputNode>() {
    override fun create() = SteadyPointerInputNode(keys, handler)

    override fun update(node: SteadyPointerInputNode) = node.update(keys, handler)

    override fun InspectorInfo.inspectableProperties() {
        name = "pointerInput"
        properties["keys"] = keys
    }

    override fun equals(other: Any?): Boolean =
        other is SteadyPointerInputElement && other.keys == keys && other.handler === handler

    override fun hashCode(): Int = keys.hashCode() * 31 + handler.hashCode()
}

/** Hands everything on to Compose's own, but for a change of density under a finger. */
private class SteadyPointerInputNode(
    private var keys: List<Any?>,
    handler: PointerInputEventHandler,
) : DelegatingNode(), PointerInputModifierNode {
    private val gestures = delegate(SuspendingPointerInputModifierNode(handler))
    private var held = false
    private var outOfDate = false

    fun update(keys: List<Any?>, handler: PointerInputEventHandler) {
        gestures.pointerInputEventHandler = handler
        if (keys == this.keys) return
        this.keys = keys
        gestures.resetPointerInputHandler()
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (outOfDate && !held && pass == PointerEventPass.Initial) {
            outOfDate = false
            gestures.resetPointerInputHandler()
        }
        gestures.onPointerEvent(pointerEvent, pass, bounds)
        if (pass == PointerEventPass.Final) held = pointerEvent.changes.any { it.pressed }
    }

    override fun onCancelPointerInput() {
        held = false
        gestures.onCancelPointerInput()
    }

    override fun onDensityChange() {
        if (held) outOfDate = true else gestures.onDensityChange()
    }

    override fun onViewConfigurationChange() = gestures.onViewConfigurationChange()

    override fun onDetach() {
        held = false
    }
}

/**
 * How much of the touch slop a [DragClaim.Direction] gathers before it decides.
 *
 * Less than all of it, so it decides before a scroller running the other way can
 * claim; enough that the direction is the finger's and not the jitter of a thumb
 * settling onto the glass.
 */
internal const val DirectionDecisionShare = 0.4f

/**
 * How far, in touch slops, a [DragClaim.Direction] that has not yet seen the
 * finger go its way keeps watching before it lets the gesture go. Past a list's
 * slop, one, and a sheet's, 1.75, so whichever of them is under it has had its
 * chance to take a drag that really is theirs.
 */
internal const val DirectionWatchSlop = 2f

/**
 * Where a dragging node is, for turning its local pointer positions into the
 * root's. Read live — `localToRoot` walks the tree as it is laid out now, which
 * is the layout the positions were localised against — so it is set once, when
 * the node is first placed, and never needs to be state.
 */
private class NodePlacement {
    var coordinates: LayoutCoordinates? = null

    fun inRoot(local: Offset): Offset =
        coordinates?.takeIf { it.isAttached }?.localToRoot(local) ?: local
}
