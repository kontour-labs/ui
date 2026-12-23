# `Spinner`

An indeterminate activity indicator. The arc sweeps *and* breathes — its length
grows and shrinks as it rotates, so the tail chases the head. Under reduced
motion the breathing stops and the arc holds a constant length.

<!--sample:SpinnerBasics-->
```kotlin
Spinner(contentDescription = "Loading departures")
```

<!--sample:SpinnerBasics-->
```svelte
<script lang="ts">
	import { Spinner } from '@kontour-labs/ui';
</script>

<Spinner aria-label="Loading departures" />
```

<!--compose-->
`contentDescription` defaults to `null`, which is right when the spinner sits
inside something that already announces itself as busy — a loading `Button`
does, so its spinner is silent. Pass one when the spinner is the only thing
saying work is happening.
<!--/compose-->

<!--svelte-->
In Svelte, without an `aria-label` it is hidden from a screen reader, which is right
when the spinner sits inside something that already announces itself as busy. A
loading `Button` does, so its spinner is silent. Give one when the spinner is the
only thing saying work is happening.
<!--/svelte-->

**Reach for `LinearProgress` or `CircularProgress` instead** when the fraction is
known. A spinner says "wait"; a progress bar says how long, and people wait
longer when they can see the end. Both are in
[Progress](progress.md).

---

**In the theme's shapes.** The arc runs round the theme's `pill` and ends as its `lineCap` says: a circle with round ends by default, and a square with square ends in a square theme, so a spinner standing in for a square control is square too.

## Accessibility

<!--compose-->
`Spinner` carries `ProgressBarRangeInfo` and takes a `contentDescription` — an
indeterminate indicator with no description is an announced "progress bar" with
no subject.
<!--/compose-->

<!--svelte-->
In Svelte a `Spinner` with an `aria-label` is a `progressbar` of that name.
<!--/svelte-->

Give it what is happening, not that something is: "Finding routes", not
"Loading". Where the spinner is inside a [`Button`](button.md) that is
`loading`, leave it to the button — that keeps the spinner quiet
and puts the state on the button instead, so nothing is announced twice.

Under reduced motion the arc stops breathing and holds a constant length. It
still turns — an indicator that stopped moving is an indicator that looks stuck,
which is a worse answer than a calmer one.

At high contrast the arc takes the enhanced scheme's content colour, or the
`colour` passed. Its stroke comes from its size rather than from `Sizing`, so it
is not drawn thicker, and nothing else changes.
