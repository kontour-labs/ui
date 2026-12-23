# `LinearProgress` / `CircularProgress` / `StepProgress` / `CircularStepProgress`

<!--sample:ProgressBasics-->
```kotlin
// Determinate where the total is known.
LinearProgress(progress = 0.4f, contentDescription = "Downloading timetables")

// `null` is indeterminate — for work whose length nobody can predict, which
// is honest rather than a bar that sits at 90% for a minute.
LinearProgress(progress = null, contentDescription = "Finding routes")

CircularProgress(progress = 0.4f, contentDescription = "Downloading timetables")

// For a wizard, where the count is the story.
StepProgress(current = 2, total = 4, contentDescription = "Step 2 of 4")

// The same steps round a ring, for a space too small for a row.
CircularStepProgress(current = 2, total = 4, contentDescription = "Step 2 of 4")

// No gap: one continuous bar, filled to the end of the step.
StepProgress(current = 2, total = 4, gap = 0.dp, contentDescription = "Step 2 of 4")

// A step that knows how far through itself it is: the third of four
// photos, 40% uploaded.
StepProgress(current = 3, total = 4, stepProgress = 0.4f, contentDescription = "Uploading photo 3 of 4")

// A short step before a long one: checking the file, then copying it.
StepProgress(current = 2, total = 2, weights = listOf(1f, 4f), working = true, contentDescription = "Copying")
```

<!--sample:ProgressBasics-->
```svelte
<script lang="ts">
	import { CircularProgress, CircularStepProgress, LinearProgress, StepProgress } from '@kontour-labs/ui';
</script>

<!-- Determinate where the total is known. -->
<LinearProgress progress={0.4} aria-label="Downloading timetables" />

<!-- `null` is indeterminate, for work whose length nobody can predict, which
	is honest rather than a bar that sits at 90% for a minute. -->
<LinearProgress progress={null} aria-label="Finding routes" />

<CircularProgress progress={0.4} aria-label="Downloading timetables" />

<!-- For a wizard, where the count is the story. -->
<StepProgress current={2} total={4} aria-label="Step 2 of 4" />

<!-- The same steps round a ring, for a space too small for a row. -->
<CircularStepProgress current={2} total={4} aria-label="Step 2 of 4" />

<!-- No gap: one continuous bar, filled to the end of the step. -->
<StepProgress current={2} total={4} gap={0} aria-label="Step 2 of 4" />

<!-- A step that knows how far through itself it is: the third of four
	photos, 40% uploaded. -->
<StepProgress current={3} total={4} stepProgress={0.4} aria-label="Uploading photo 3 of 4" />

<!-- A short step before a long one: checking the file, then copying it. -->
<StepProgress current={2} total={2} weights={[1, 4]} working aria-label="Copying" />
```
| | |
|---|---|
| `LinearProgress` | A bar. Determinate, or indeterminate at `null` |
| `CircularProgress` | A ring, in a space too small for a bar. With a `progress` of `null` it is a `Spinner`, since a ring has no indeterminate sweep of its own |
| `StepProgress` | Segmented, for a known number of steps. A `current` of `null` is the sequence with no step reached yet |
| `CircularStepProgress` | `StepProgress` round a ring, one arc a step from twelve o'clock, for a space too small for a row |
| [`Spinner`](spinner.md) | Indeterminate activity, and the library's one loader |

Prefer a determinate one wherever the fraction is known. People wait longer when
they can see the end.

---

**In the theme's shapes.** A bar's and a segment's ends are the theme's `capsule`.
The rings run round its `pill`, with their line ends from `lineCap`. By default that
gives round ends and circles. In a square theme a bar is square-ended and a ring is
a square. The gaps between a square ring's steps are kept clear of its corners, so
no corner is cut and no stub of line is left round one.

## Accessibility

<!--compose-->
All four report `ProgressBarRangeInfo` and take a `contentDescription`, which they
need: an indicator with no description announces "progress bar" with no subject.
<!--/compose-->

<!--svelte-->
In Svelte all four are a `progressbar` and take an `aria-label`, which they need: an
indicator without one announces "progress bar" with no subject.
<!--/svelte-->

Describe the work, not the widget: "Downloading timetables", not "Loading".

A `progress` of `null` is indeterminate on both `LinearProgress` and
`CircularProgress`. Use it when the fraction isn't known: a bar that sits at 90% for
a minute is worse than one that admits it does not know. It announces no value, so
put a message beside anything long enough to worry about. The same goes for
`StepProgress` and `CircularStepProgress` with no `current`. Given no description,
both say the step themselves, "Step 2 of 4".

**Indeterminate is two bars chasing each other**, a long one sweeping out and a
short one after it, with Material's timing, over 1.8 seconds. Each end speeds up and
slows down on its own curve, so the bars stretch and shrink as they go. Every bar
keeps round ends, down to a sliver, which is drawn as a dot.

`StepProgress` is for a known number of steps, so describe it with the count, "Step
2 of 4", and not a percentage. With `current` at `null` the row melts into one bar
and the same two bars chase along it, hidden where they cross the gaps between
segments. No one segment lights up, since there is no step to report.

**`working` runs the chase inside the current step**, for when its position is known
and its progress is not. When `current` moves on, the step just finished fills
first. Only once it is full do the bars start in the next step, from its start.

**`stepProgress` fills the current step as far as it has got**, from 0 to 1 as
`LinearProgress`'s `progress` is. It is for a step that can say how much of itself
is done: the third of four photos uploading, a stage of an install. The steps before
it are full, and the step itself fills on the same spring as the rest of the row, in
the bar and round the ring alike. It takes the place of `working`'s bars, which are
for a step that cannot say. A screen reader hears the step in progress and how far
through the steps it is, 2.4 of 4. Left `null`, a step reached is drawn full.

**`weights` makes the steps different lengths**, one weight a step, as the shares of
a row: 1 and 4 are a short step before one four times as long, in the bar and round
the ring alike. Left `null` the steps are even. They are also even when the list
does not have one weight above nothing for every step, since the component can't
tell which step a missing one was for.

**`CircularStepProgress` is the same steps round a ring**, one arc a step, from
twelve o'clock. It runs clockwise, and counter-clockwise in a right-to-left
language, as `CircularProgress` does. It uses the row's animations: the fill, the
melt, the chase and the still stub under reduced motion. Its gaps are measured along
the ring and leave room for the round ends, so the gap you see is the `gap` you
pass.

**A `gap` of 0 draws the steps as one bar**, or one ring, with no seams. Its fill
stops round at the end of the step it has reached. Use it where the count is said
elsewhere and the row only has to show how far along it is.

At [high contrast](../accessibility.md#what-high-actually-changes) the track
under the fill becomes `inactive` on all four, 3:1 from the default fill and
4.5:1 on the page. The bar and the ring keep their thickness, and nothing else
changes.

Under reduced motion nothing loops but the spinner:

- An indeterminate `LinearProgress` holds a still stretch of fill at its start.
- `StepProgress` and `CircularStepProgress` hold a still stub where their bars would
  run.
- `CircularProgress` with no `progress` is a [`Spinner`](spinner.md), so it keeps
  turning with its breathing stilled.

A new value still eases to its fill, over 150ms and without overshoot.
