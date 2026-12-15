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

A timeline the reader drags through: a recording, a ride, a day, with its parts
drawn along a band and a playhead across it at the moment the screen above is
showing. Reach for it over a [`Slider`](slider.md) when the range *has* parts.
A slider is a setting, one number in the room its track gives it. Here the
track is the content: which stretch was a climb and which a descent, where the
hours or the kilometres fall. So the band is drawn, the parts are named, and
dragging from one into the next is felt.

**Two ways to drag it.** By default the whole range fits the width and the
playhead moves along it as a slider's thumb does: a press anywhere puts it
there, and it follows the finger. Give it a `visibleSpan` shorter than the
range and the band is wider than the scrubber: the playhead stays in the
middle and the reader drags the timeline under it, and throws it, as a video
editor's is. That is for a range too long to point into with a finger, an
hour's recording on a phone. A tap on it goes to what was tapped. The band
stops where the range does, so its ends show where the timeline starts and
stops.

**Segments** are a start, an end, a colour and a label. A segment given no
colour is the theme's accent; two that meet are drawn a hair apart so they read
as two. **Ticks** are lines across the band, an hour or a kilometre apart, and
are only drawn: they are not stops.

**Felt at each boundary.** Dragging across from one part into the next is a
`Tick`, as a stepped slider's steps are, and running into either end is a
`Limit`. A press that lands the playhead somewhere crosses nothing, and a
throw lands silently.

**In the theme's shapes.** The band is the theme's `small` shape, and the
segments are capsules. The playhead is in the content's colour, ringed in the
page's, so it stands off a segment of any colour an app gives.

## What it refuses

`valueRange.start` must be at or below `valueRange.endInclusive`, for the reason
[`Slider`](slider.md#what-it-refuses) gives. A segment whose end is before its
start is drawn as nothing and announced as nothing.

## Accessibility

It is adjustable, as a slider is: swiping up and down moves it a hundredth of
the range, and `setProgress` sets it. `stateDescription` turns the value into
words, and the label of the segment the playhead is in follows it, joined as
`Theme.strings.sentences` joins sentences: "12 minutes. Climb". Without
`stateDescription` a screen reader says a bare percentage, so pass it.

**Colour is not the only thing that tells the parts apart.** Give each segment
that means something a `label`. Where segments are labelled, two custom
actions, *Next segment* and *Previous segment* (`Theme.strings.nextSegment` and
`previousSegment`), go to the start of the next part and back to the start of
this one or the one before: how a reader who can't see the band gets from one
climb to the next.

From a keyboard the arrows move it a hundredth, Home and End go to either end,
and Page Down and Page Up go a segment on and back where there are labelled
segments, and a tenth otherwise.

Disabled, it says so and offers no actions, and its segments are all drawn in
the disabled grey, whatever their colours. At high contrast the hour lines and
the ring round the playhead thicken with the tier. Under reduced motion a
throw of a scrolling band stops where the finger let go.

## In a right-to-left layout

The timeline runs from the right, as a slider's track does: the start is at the
right-hand end, a press near the left is late in the range, and on a scrolling
band a drag to the right goes later.
