# `RelativeTimeText`

**It re-renders when what it shows changes**, the moment "in 2 min" becomes "in
1 min", and no more often. The time left is read off the clock each time, so a
phone that slept or an app that was in the background comes back to the right
number.

<!--sample:RelativeTimeTextBasics-->
```kotlin
// A duration from now, not an instant: it reads the clock from there on,
// so it stays right however long the app was away.
RelativeTimeText(until = 4.minutes)
```

<!--sample:RelativeTimeTextBasics-->
```svelte
<script lang="ts">
	import { RelativeTimeText } from '@kontour-labs/ui';
</script>

<!--
	A duration from now, not an instant: it reads the clock from there on, so it
	stays right however long the page was hidden.
-->
<RelativeTimeText until={4 * 60_000} />
```

<!--svelte-->
In Svelte `until` is in milliseconds, so from a moment it is `departure - Date.now()`. Less
than nothing is a moment that has passed. A hidden tab stops counting, and is right again
when it is shown.
<!--/svelte-->

**It rounds down**, because telling someone their bus is 2 minutes away when it
is 90 seconds away makes them miss it. The time left is counted in whole seconds
first, rounded up, as a countdown is shown: four minutes reads "in 4 min" as it
appears, not "in 3 min" for the milliseconds it took to get on screen.

---

## Accessibility

It is a polite live region, so "4 min" becoming "3 min" is announced when there
is a gap and doesn't interrupt whatever is being read. That makes a departure
board usable without sight, but fifteen of them on screen at once would be too
many.

Turning `announce` off stops that. Use it for every row but the one the user is
following.

<!--compose-->
`until` is a `Duration`, so the caller says when the moment is without handing
over a clock. The moment is fixed as `until` from when it was composed, and what
is announced is what is left of it on the system's clock.
<!--/compose-->

<!--svelte-->
In Svelte it is a `<time>`. Its `datetime` is the moment itself once the page is running.
Until then it is how long there is to go, which is all the server knows. Pass your own
`datetime` if you have the moment.

What the server draws was right when it was drawn. For a page that may be cached, work
`until` out again in the browser.
<!--/svelte-->

At high contrast it is text in the colour you pass, or the one it inherits, from
the enhanced scheme; nothing else changes.

By default nothing moves, so reduced motion has nothing to change. With
`animateValue` the number rolls over through
[`AnimatedCounter`](animated-counter.md), and under reduced motion it is replaced
where it stands instead.
