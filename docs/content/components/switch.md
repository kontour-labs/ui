# `Switch`

<!--sample:SwitchBasics-->
```kotlin
var liveAlerts by remember { mutableStateOf(true) }

Switch(checked = liveAlerts, onCheckedChange = { liveAlerts = it })
```

<!--sample:SwitchBasics-->
```svelte
<script lang="ts">
	import { Switch } from '@kontour-labs/ui';

	let liveAlerts = $state(true);
</script>

<Switch aria-label="Live alerts" bind:checked={liveAlerts} />
```

**Use a switch for a setting that takes effect immediately, and a `Checkbox` for
one that is part of a form and takes effect on submit.** A user who flips a
switch expects the thing to have happened. A user who ticks a box expects to
press Save.

The thumb is round at rest and stretches as it travels. It keeps its 2dp of
clearance on both sides the whole way and grows into whichever side has the
room. At either end that is behind it, so the stretch trails.

Pushed past the end, the thumb squashes on one side only. The end against the
wall keeps the thumb's resting circle, so it stays concentric with the track's
end arc, 2dp away the whole way round. The free side eases in to a shallower
curve.

<!--compose-->
The free side is not simply a shallower ellipse joined to the cap. Two arcs like
that share a tangent but not a curvature, and the step shows as a kink at the
widest row.

**So the ease begins before the join.** The cap is exact for three fifths of its
quarter turn. From there the outline eases on a curve whose first and second
derivatives vanish at both ends, so the curvature leaves the cap's value with
zero slope and settles onto the free ellipse the same way. An ease that started
at the join would go from the cap's own curvature to four times it within a few
percent of the outline.

This costs thirteen thousandths of a dp of the cap's circularity over the eased
part, a fiftieth of a pixel. It is inward, so it takes nothing off the
clearance.
<!--/compose-->

<!--svelte-->
In Svelte the two sides are CSS corner radii, one round and one flatter, which meet
at the thumb's widest row.
<!--/svelte-->

A squashed thumb is inside its resting circle at every point, so it never comes
closer to the track than a resting thumb does.

**It gives a fifth of its own width**: 4.8dp off a 24dp thumb. A
[`Slider`](slider.md)'s thumb gives the same fifth of its width. Both are
measured off the width the thumb is drawn at while it is pushed. The shapes
differ: a switch's thumb rests as a circle, so it is an egg from the first pixel
of squash. A slider's is half as wide again while you hold it, so it narrows and
stays a capsule.

**The stretch comes from how fast the thumb is going.** It grows as the thumb
sets off, is widest where the thumb is quickest, and is gone by the time it
arrives, so the flip is one movement. It is not a second animation.

**The track is filled in both states and the thumb never changes colour.** Only
the track behind it does. Recolouring the thumb as well would make the flip read
as two events. The off track is `inactive`, which is `outlineStrong` until high
contrast is asked for. That token exists to bound an interactive control at the
3:1 WCAG asks for, and it is checked against every ground a switch can land on.

**The track's colour follows the thumb's position.** Drag the thumb half way
across and the track is half way between its two colours. On a tap it crossfades
with the position spring's own timing. The blend is through Oklab, so the middle
of grey to a saturated primary is a colour and not a muddy step.

<!--compose-->
Enabled to disabled is a tween, because the thumb's position cannot express that
change.
<!--/compose-->

<!--compose-->
**The track is a squircle, like every other pill in the library.** The thumb is
a true circle at rest. That is not an exception to the shape scale: a square at
capsule radius saturates on both edges, so `SquircleShape` returns a circle for
it, as it does for an `IconButton`, an `Avatar` or a radio ring.

**The track uses `Theme.shapes.pill`, not the `Theme.shapes.control` a `Button`
takes, because the thumb cannot be capped.** The thumb is drawn at half its own
height: 12dp on a 24dp thumb. That is a number and not a token, because a draw
call has no shape to consult. (It is a rounded rect while it is at least as wide
as it is tall, and an egg once a squash takes it narrower. The cap's radius is
the same either way.) To be concentric, the track has to be the thumb plus the
2dp of padding around it, which is 14. With `control`, a theme setting
`capsuleCap = 10.dp` would bring the 28dp track down to 10 and leave the thumb
at 12. `pill` is the same rule uncapped, so the two stay concentric at whatever
cap a theme picks. The default theme looks the same with either: its cap is
18dp, and half of 28 is 14.
<!--/compose-->

<!--svelte-->
In Svelte the track and the thumb are both the theme's `pill` shape, so they
stay concentric, 2px apart the whole way round, whatever a theme makes of it.
The track is a squircle, as the library's other pills are, and the thumb is a
circle at rest.
<!--/svelte-->

---

**Drag the thumb, and it goes over at the midpoint.** The state changes as the
thumb crosses, under your finger, not when you lift it. Drag back across and it
changes back. A drag that stops short springs home and reports nothing. The
spring starts from wherever the finger lets go. Dragging works inside a
`SelectionRow` too, where the row still owns the tap.

<!--compose-->
The row publishes its own toggle for the switch to drag against.
<!--/compose-->

**The thumb follows your finger one to one.** It doesn't lean against you as a
ticked slider's thumb does. A slider's thumb crosses most of a screen, so
travelling 45% of the way reads as strain. This track is 20dp long: the same
ratio would move the thumb 9dp while your finger moves 20, and then jump it at
the midpoint, which reads as a glitch.

Crossing the midpoint fires the drag threshold's haptic, because what letting go
will do has just changed. Crossing back fires a softer one. Tapping a switch
reports which way it went, on or off, and the two feel different. [The haptics
policy](../theming.md#what-the-library-buzzes-for) has the split.

---

**In the theme's shapes.** In a theme whose `pill` is squarer than round, the track and the thumb are that shape.

<!--compose-->
There, the thumb pushed into the end narrows as a box and not as an egg.
<!--/compose-->

## Accessibility

<!--compose-->
It has `Role.Switch` with a `toggleableState`, so a screen reader says "on" and
"off", not "checked" and "unchecked". The difference matters: a switch takes
effect immediately, and a checkbox is a value that is submitted later.

In a browser under Compose 1.12 this is announced as a button, with no state.
See [In the browser](../accessibility.md#in-the-browser).

Put it in a [`SelectionRow`](selection-row.md) with `onCheckedChange = null` so
the row is the target. A bare switch has no name. One that has to stand alone
takes `contentDescription`. Leave it `null` in a row, which names it already.
<!--/compose-->

<!--svelte-->
In Svelte it is an `<input type="checkbox" role="switch">`, so a screen reader
says "on" and "off", not "checked" and "unchecked". The difference matters: a
switch takes effect immediately, and a checkbox is a value that is submitted
later.

Put it in a [`SelectionRow`](selection-row.md) with `role="switch"`, where it needs
no props of its own and the whole row is the target. One that has to stand alone
takes an `aria-label`.
<!--/svelte-->

The thumb stretches while it moves, except under reduced motion. Nothing about
the announcement changes.

At high contrast the thumb shows its state as a mark as well as a position: a
check when on and a dash when off, each in the colour of its end of the track.
The off track is `inactive`, 3:1 from the on track, and the focus ring is drawn
thicker.
