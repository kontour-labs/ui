# `Scrubber`

<!--sample:ScrubberBasics-->
```kotlin
// Seconds into a ride, and the ride's legs: what the map above replays.
var at by remember { mutableStateOf(0f) }

Scrubber(
    value = at,
    onValueChange = { at = it },
    valueRange = 0f..ride.seconds,
    segments = ride.legs.map { leg ->
        // A colour for the eye, and a label for everyone else.
        ScrubberSegment(leg.start, leg.end, leg.colour, label = leg.name)
    },
    // A line across the band at each kilometre.
    ticks = ride.kilometreMarks,
    contentDescription = "Replay",
    stateDescription = { clock(it) },
)
```

<!--sample:ScrubberBasics-->
```svelte
<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';

	// Seconds into a ride, and the ride's legs: what the map above replays.
	let at = $state(0);
</script>

<!--
	Each segment has a colour for the eye, and a label for everyone else.
	The ticks are a line across the band at each kilometre.
-->
<Scrubber
	aria-label="Replay"
	bind:value={at}
	valueRange={[0, ride.seconds]}
	segments={ride.legs.map(({ start, end, colour, name }) => ({ start, end, colour, label: name }))}
	ticks={ride.kilometreMarks}
	stateDescription={clock}
/>
```

A timeline the reader drags through: a recording, a ride, a day, with its parts
drawn along a band and a playhead across it at the moment the screen above is
showing. Reach for it over a [`Slider`](slider.md) when the range *has* parts.
A slider is a setting, one number in the room its track gives it. Here the
track is the content: which stretch was a climb and which a descent, where the
hours or the kilometres fall. So the band is drawn, the parts are named, and
dragging from one into the next is felt.

**It scrolls, by default.** A quarter of the range is across the width, the
playhead stays in the middle, and the reader drags the timeline under it, as a
video editor's is. It is a scroller and moves as the library's others do:
thrown, it carries on with the platform's own fling and slows as a list does; a
finger put down on it stops it; a tap travels to what was tapped. Where the
timeline goes on past an edge it fades into it, as a list's rows do, and where
the range ends the band ends, rounded, so its ends show where the timeline
starts and stops. `visibleSpan` says how much of the range the width shows.

**Or it fits.** With a `visibleSpan` of `null` the whole range fits the width and the
playhead moves along it as a slider's thumb does: a press brings it to the
finger, and it goes where it is dragged. For a short range, or a wide screen.

**Steps.** `steps`, as a slider's, is the number of stops between the ends: six
hours in five-minute steps is 71 `steps`. The playhead is carried freely
under the finger and the value reported is the step under it; let go, it
settles onto that step on the slider's spring. A throw lands on a step too, the
one nearest where it would have stopped, as a [wheel picker](wheel-picker.md)
lands on a row. Without steps it is continuous, and stops where it is let go.

**Pull up to slow.** A drag pulled up off the band slows, for a precise place
in a long range, as a media player's scrubber does: half the speed once the
finger is 48dp above the band, a quarter at 96 and a tenth at 144. The timeline
zooms in round the playhead by as much, so its parts spread apart and go with
the finger as they did, only finer: a scrolling timeline shows less of the
range across the width, and a fitted one is magnified round the playhead. The
bars stand taller as it slows, up to twice their height, and finer ticks come
in between the `ticks` from the band's edges, as a ruler's: halves at half
speed, then quarters, then tenths, each fading in as the zoom reaches it. A
label over the playhead says which speed it is, *0.5×*, *0.25×* or *0.1×*
(the theme's strings `halfSpeedScrubbing`,
`quarterSpeedScrubbing` and `fineScrubbing`), and each change of speed is a
click, firmer than a segment's tick, or a softer one on
the way down. Back down to the band it zooms out to full speed; let go while
slowed, it stops where it is rather than being thrown, and zooms out. It is on
by default, and works with a mouse too.

**Speeds of your own.** `speeds` says how fast a drag goes and where: each
`ScrubberSpeed` is a rate, how far off the band it begins and its label.

<!--compose-->
`ScrubberDefaults.slower()` is the three above; give your own list for others,
or `ScrubberSpeeds.None` for one speed wherever the finger goes.
<!--/compose-->

<!--svelte-->
In Svelte give `slower` a list of your own, or `false` for one speed wherever the
finger goes. Left out, it is the three above.
<!--/svelte-->

```kotlin
Scrubber(
    value = position,
    onValueChange = { position = it },
    valueRange = 0f..run.seconds,
    speeds = ScrubberDefaults.speeds(
        slower = listOf(
            ScrubberSpeed(0.5f, 32.dp, "0.5×"),
            ScrubberSpeed(0.2f, 72.dp, "0.2×"),
        ),
    ),
)
```

<!--sample:ScrubberSpeeds-->
```svelte
<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';

	let position = $state(0);
</script>

<Scrubber
	aria-label="Replay"
	bind:value={position}
	valueRange={[0, run.seconds]}
	speeds={{
		slower: [
			{ rate: 0.5, from: 32, label: '0.5×' },
			{ rate: 0.2, from: 72, label: '0.2×' },
		],
	}}
/>
```

**Pull down to speed up.** Given faster speeds, a drag pulled down off the band
goes faster, and the timeline zooms out by as much: the library's own faster speeds
are twice the speed 48dp below the band and four times at 96 (*2×*, *4×*). It is off by default, because a finger drawn down from a
timeline in a page is more often scrolling the page. Turned on, a drag that
starts downwards from the band is the scrubber's, as one that starts upwards is
with slower speeds, so a page under it scrolls from anywhere but the band.

```kotlin
Scrubber(
    value = position,
    onValueChange = { position = it },
    speeds = ScrubberDefaults.speeds(faster = ScrubberDefaults.faster()),
)
```

<!--sample:ScrubberFaster-->
```svelte
<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';

	let position = $state(0);
</script>

<Scrubber aria-label="Replay" bind:value={position} speeds={{ faster: true }} />
```

**Segments** are a start, an end, a colour and a label. A segment given no
colour is the theme's accent; two that meet are drawn a hair apart so they read
as two. **Ticks** are lines across the band, an hour or a kilometre apart, and
are only drawn: they are not stops.

**Felt at each boundary.** Dragging across from one part into the next is a
tick, as a stepped slider's steps are, and running into either end is
felt once, as a slider's is. A throw ticks at the boundaries it carries across, as a finger
would. A press that lands the playhead somewhere crosses nothing.

**In the theme's shapes.** The band is the theme's `small` shape, and the
segments are capsules. The playhead is in the content's colour, ringed in the
page's, so it stands off a segment of any colour an app gives.

## What it refuses

The start of `valueRange` must be at or below its end, for the reason
[`Slider`](slider.md#what-it-refuses) gives. A segment whose end is before its
start is drawn as nothing and announced as nothing.

## Accessibility

It is adjustable, as a slider is. `stateDescription` turns the value into
words, and the label of the segment the playhead is in follows it, joined as
the theme's strings join sentences: "12 minutes. Climb". Without
`stateDescription` a screen reader says a bare percentage, so pass it.

<!--compose-->
Swiping up and down moves it a step, or a
hundredth of the range without steps, and `setProgress` sets it. The sentences are
joined by `Theme.strings.sentences`.
<!--/compose-->

<!--svelte-->
In Svelte it is an `<input type="range">` underneath, and `aria-label` names it.
<!--/svelte-->

**Colour is not the only thing that tells the parts apart.** Give each segment
that means something a `label`. Where segments are labelled, two
actions for a screen reader, *Next segment* and *Previous segment* (the theme's
strings `nextSegment` and `previousSegment`), go to the start of the next part and back to the start of
this one or the one before: how a reader who can't see the band gets from one
climb to the next.

<!--svelte-->
In Svelte the two are buttons that aren't drawn and that Tab passes over, since the
keyboard has Page Down and Page Up for the same.
<!--/svelte-->

From a keyboard the arrows move it a step, or a hundredth, Home and End go to either end,
and Page Down and Page Up go a segment on and back where there are labelled
segments, and a tenth otherwise.

The speed a drag pulled off the band goes at is said as it changes, politely,
in the words the label shows: *0.5×* is read as "0.5 times", which is why the
labels use the multiplication sign and not the letter x. Each change is also a
click, for a reader who isn't listening for it.

Disabled, it says so and offers no actions, and its segments are all drawn in
the disabled grey, whatever their colours. At high contrast the hour lines and
the ring round the playhead thicken with the tier, and nothing fades into an
edge. Under reduced motion a tap, a key and the settle onto a step take the
theme's fast tween rather than a spring, as a slider's thumb does; a throw is the
reader's own and still carries on, as a list's does.

## In a right-to-left layout

The timeline runs from the right, as a slider's track does: the start is at the
right-hand end, a press near the left is late in the range, and on a scrolling
band a drag or a throw to the right goes later.

Up and down don't mirror: pulled up is slower and pulled down faster in either
direction, and the speed's label stands over the playhead wherever it is.
