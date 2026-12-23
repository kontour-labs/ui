# `Modifier.marquee`

<!--sample:MarqueeBasics-->
```kotlin
Text(
    text = stop.name,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.marquee(),
)
```

<!--sample:MarqueeBasics-->
```svelte
<script lang="ts">
	import { marquee, Text } from '@kontour-labs/ui';
</script>

<Text maxLines={1} overflow="ellipsis" {@attach marquee()}>{stop.name}</Text>
```

For a label that is usually short and occasionally is not: a stop name, a route
headsign, a now-playing line. You can apply it unconditionally. It measures first
and animates only when the content is wider than the space, so the common case costs
a comparison.

Pair it with a `maxLines` of 1. Without that the text wraps instead of overflowing,
and the marquee never has anything to scroll. Add an `overflow` of
`TextOverflow.Ellipsis` for the times it does not run, below.

**It is off under reduced motion**, and the text truncates instead.
[Accessibility](#accessibility) has why.

`iterations` defaults to three passes. Without an end to them it is a ticker that
never stops. That is right for a live status line and wrong for a list, where nobody
can read a dozen rows all scrolling at once.

<!--compose-->
That is `iterations = Int.MAX_VALUE`.
<!--/compose-->

<!--svelte-->
In Svelte that is `iterations: Infinity`.
<!--/svelte-->

## Back and forth

<!--sample:MarqueeBackAndForth-->
```kotlin
Text(
    text = stop.name,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.marquee(travel = MarqueeTravel.BackAndForth),
)
```

<!--sample:MarqueeBackAndForth-->
```svelte
<script lang="ts">
	import { marquee, Text } from '@kontour-labs/ui';
</script>

<Text maxLines={1} overflow="ellipsis" {@attach marquee({ travel: 'backAndForth' })}>{stop.name}</Text>
```

With `MarqueeTravel.BackAndForth` the text does not loop. It waits at its start,
glides until its end reaches the box's end edge, waits, and glides back. It goes
only as far as the text overflows, with no gap and no second copy.

Use it where seeing the start and the end matters and a wrap-around would split the
text: a now-playing line, or a long stop name. A loop brings the start back in a gap
behind the end, so for a moment the box shows the end of one copy beside the start
of the next. "Stand E Elizabeth Quay" reads as a stop that does not exist. A loop
suits a ticker, where the text is a stream.

A pass is there and back, so `iterations` counts round trips, and it always settles
at its start.

## Dragging it

<!--sample:MarqueeDraggable-->
```kotlin
Text(
    text = stop.name,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier.marquee(draggable = true),
)
```

<!--sample:MarqueeDraggable-->
```svelte
<script lang="ts">
	import { marquee, Text } from '@kontour-labs/ui';
</script>

<Text maxLines={1} overflow="ellipsis" {@attach marquee({ draggable: true })}>{stop.name}</Text>
```

With `draggable`, a finger or a mouse can pull the text sideways and read it at its
own pace. Holding it stops it. Let go and it coasts, then, after the pause, carries
on from where it was left and finishes the pass it was in. With no passes left it
goes back the shorter way to its start, so it never settles part-way through the
text.

Back and forth, it pulls only as far as either end of the text, and does not wrap
round. Let go, it finishes the way it was going. On its way out, it goes to the end
and home again. On its way home, it goes home.

It is off by default because, when the text is too wide, it takes the sideways drag
within the label from anything around it that also swipes sideways, such as a pager
or a row's swipe actions. Text that fits takes nothing.

<!--compose-->
It wraps foundation's `basicMarquee`, which already measures, stops when the content
fits and handles right-to-left. This one adds the library's pace and follows
`reduceMotion`. A draggable marquee, and one that goes back and forth, scroll on
their own instead. Pulling the text needs the offset, which `basicMarquee` keeps to
itself, and `basicMarquee` only ever loops.
<!--/compose-->

---

## Accessibility

**Off entirely under reduced motion**, looping or back and forth. Everything else in
the library softens: a spring becomes a tween, a slide becomes a fade. This one
stops, because it is the only animation here that never ends, and perpetual motion
at the edge of vision is what the preference exists to stop. The text truncates
instead, as it would have done without the marquee. With `TextOverflow.Ellipsis` it
ends in an ellipsis, so a name cut at a word does not read as the whole of it.

A draggable marquee still drags under reduced motion, because the user is making the
motion, and it never sets off by itself. Until it is first pulled, the text is
truncated just the same.

Scrolling changes nothing about what is announced. The full text is there either
way, once, so a screen reader gets all of it without waiting.

A marquee that never stops is only for a single live status line, even where no
preference is set.

Nothing about it changes at high contrast. The marquee draws nothing of its own (no
colour, no line, no fade at the edges), so the text keeps whatever colour its
component gave it.
