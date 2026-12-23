# `Modifier.coachmark`

*Also on this page: `CoachmarkTour`, `Modifier.coachmarkStep`, `CoachmarkStep`, `rememberCoachmarkTour`, `CoachmarkTransition`, `CoachmarkSkip`, `CoachmarkDefaults`.*

A tip that introduces a control the user has not found, or a tour of several.

<!--sample:CoachmarkBasics-->
```kotlin
// One tip, shown when the app decides — through a queue, so six features do
// not all introduce themselves on one launch, and never over a dialog.
CompositionLocalProvider(LocalOverlayQueue provides rememberOverlayQueue(sessionCount = launches)) {
    IconButton(
        icon = Tabler.Outline.Bookmark,
        contentDescription = "Save this trip",
        onClick = { save() },
        modifier = Modifier.coachmark(
            id = "save-trip",
            title = "Save this trip",
            message = "Trips you save show up on the home screen.",
            minSessions = 3,
        ),
    )
}

// A tour the user asked for: the order here, and each step's words at the
// control they explain.
val tour = rememberCoachmarkTour("plan", "saved")
Row {
    IconButton(
        icon = Tabler.Outline.Route,
        contentDescription = "Plan a trip",
        onClick = { plan() },
        modifier = Modifier.coachmarkStep(tour, id = "plan", title = "Plan a trip", message = "From here to anywhere on the network."),
    )
    IconButton(
        icon = Tabler.Outline.Bookmark,
        contentDescription = "Saved trips",
        onClick = { save() },
        modifier = Modifier.coachmarkStep(tour, id = "saved", title = "Saved trips", message = "The ones you keep show up here."),
    )
}
Button(onClick = tour::start, variant = ButtonVariant.Secondary) { +"Show me around" }
```

<!--sample:CoachmarkBasics-->
```svelte
<script lang="ts">
	import { Button, coachmark, coachmarkStep, CoachmarkTour, IconButton, useOverlayQueue } from '@kontour-labs/ui';
	import { IconBookmark, IconRoute } from '@tabler/icons-svelte-runes';

	// One tip, shown when the app decides: through a queue, so six features do
	// not all introduce themselves on one launch, and never over a dialog.
	const queue = useOverlayQueue({ sessionCount: launches });

	// A tour the user asked for: the order here, and each step's words at the
	// control they explain.
	const tour = new CoachmarkTour(['plan', 'saved']);
</script>

<IconButton
	icon={IconBookmark}
	aria-label="Save this trip"
	onclick={save}
	{@attach coachmark(queue, {
		id: 'save-trip',
		title: 'Save this trip',
		message: 'Trips you save show up on the home screen.',
		minSessions: 3,
	})}
/>

<IconButton
	icon={IconRoute}
	aria-label="Plan a trip"
	onclick={plan}
	{@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.' })}
/>
<IconButton
	icon={IconBookmark}
	aria-label="Saved trips"
	onclick={save}
	{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.' })}
/>
<Button variant="secondary" onclick={() => tour.start()}>Show me around</Button>
```

There are two components with similar names, for different jobs.

| | `Modifier.coachmark` | `CoachmarkTour` |
|---|---|---|
| Who starts it | the app, through a queue | the user |
| How many | one | several, in order |
| The rest of the screen | untouched | dimmed, with a hole around the control |
| Can be ignored | yes | it is modal |

## `Modifier.coachmark`

One tip, beside the control it is about, with a title, a line of text and a "Got it".
**Nothing the user does triggers it.** The app decides when to show it, and the tip asks
an [`OverlayQueue`](../overlays.md#the-queue) for its turn. The queue shows one tip at a
time, highest `priority` first, so six features do not all introduce themselves on the
same day. It also holds every tip back while a dialog, a sheet or a menu is open, so a
tip never points at a button behind a modal.

<!--compose-->
Provide the queue once, near the root, with
`LocalOverlayQueue provides rememberOverlayQueue(sessionCount)`. Without one the
modifier does nothing, since a coach mark is optional.
<!--/compose-->

<!--svelte-->
In Svelte it is an attachment, `{@attach coachmark(queue, { … })}`, given the queue
itself: make one with `useOverlayQueue({ sessionCount })` near the root, and pass it to
what has a tip to give.
<!--/svelte-->

- `id` is what "already seen" is keyed on, so keep it stable across releases. Once
  dismissed, a tip does not come back until `queue.reset(id)`.
- `minSessions` waits for the app to have been opened that many times. A tip on the
  first launch gets between a new user and what they came for.
- `prerequisites` names tips that must have been dismissed first, for teaching a
  sequence in order.
- `enabled = false` withdraws the tip without forgetting it. So does the control
  scrolling out of view, since a tip needs somewhere to point.

The screen stays undimmed and usable. The tip is about something in the screen, so what
is around it has to stay legible.

A tip, and each step of a tour, opens where the whole of it fits, as a tooltip does: on
its `side`, then the other side, then beside the control. It scrolls only when no side
has room for all of it.

## `CoachmarkTour`

A walk through several controls, which the user asked for: a "Show me around" button, or
once on a first run. The tour holds only the order. Each step's words are at the control
they describe, so whoever changes the control sees them.

<!--compose-->
`rememberCoachmarkTour("plan", "saved", "alerts")` makes one, and
`Modifier.coachmarkStep(tour, id, title, message)` makes a control a step of it.
<!--/compose-->

<!--svelte-->
In Svelte `new CoachmarkTour(['plan', 'saved', 'alerts'])` makes one, while a component is
being set up, and `{@attach coachmarkStep(tour, { id, title, message })}` makes a control
a step of it. Its options are read as they are needed, so for one that changes give it a
getter: `{ get dismissible() { return allowed; } }`.
<!--/svelte-->

`tour.start()` begins it. Each bubble has a row with its position, "2 / 3", at the
start, Back straight after it, and Next at the end, or Done on the last step. The start
is the left, or the right in a right-to-left language. Every button in the row has the
same room round it: Back stands the row's gap from the position, and Skip, where there
is one, stands the row's gap from the way on. The way on, Next or Done, is filled in the
bubble's ink so it reads as a button. A tour of one step has only "Got it", since there
is nothing to go back to.

`tour.index`, `isRunning` and `isFinished` say where the tour is, and `finish()` ends it
early.

**A tour is not dismissed by accident.** A tap on the dim, Back and Escape do nothing by
default, so a stray tap beside the bubble does not lose the rest of the tour. The way
out is its own buttons. A `dismissible` tour is one that a tap outside, Back or Escape
ends. `showSkip` adds **Skip** beside the way on, which goes to the last step unless the
tour says otherwise: see [Where Skip goes](#where-skip-goes).

While a step shows, everything but the control is dimmed. A hole is cut around the
control, 8 past its edge with the theme's container corner, unless the step's `padding`
and `shape` say otherwise. **Every tap outside the bubble is blocked, on the lit control included.** The
user is likely to tap the control being explained, and that would run an action they
were only being shown.

The hole and the bubble follow the control, through a scroll, a window being resized or
a sheet still on its way up.

<!--svelte-->
In Svelte a step whose control is scrolled out of view is scrolled to first, through
everything it scrolls in, and lit once it has come to rest.
<!--/svelte-->

**One dim for the whole tour.** From the first step to the last the page is dimmed once,
and only the hole and the mark change. The tour has one overlay, which stays up across a
change of screen and comes down when the tour finishes.

### Where Skip goes

By default Skip goes straight to the last step (`tour.skip()`), so a skipped tour still
ends on its Done, and every bubble but the last offers it. `skipTo` chooses somewhere
else:

| `skipTo` | Skip goes | Offered on |
|---|---|---|
| To the last, the default | on to the last step | every step but the last |
| To the end | out of the tour there and then, the last step included | every step but the last, whose Done already ends it |
| To a step, by its id | on to that step | the steps before it |
| A rule of your own | the step it names, or out of the tour for `null` | every step but the last from which it goes forwards or out |

<!--compose-->
In Compose they are `CoachmarkSkip.ToLast`, `CoachmarkSkip.End`,
`CoachmarkSkip.to("plan")` and `CoachmarkSkip { from, steps -> … }`.
<!--/compose-->

<!--svelte-->
In Svelte they are `CoachmarkSkip.toLast`, `CoachmarkSkip.end`,
`CoachmarkSkip.to('plan')` and a function, `(from, steps) => …`.
<!--/svelte-->

```kotlin
// Past the introductions, from any step before the first control.
val tour = rememberCoachmarkTour("welcome", "how", "plan", "saved", showSkip = true, skipTo = CoachmarkSkip.to("plan"))
```

```svelte
<script lang="ts">
	// Past the introductions, from any step before the first control.
	const tour = new CoachmarkTour(['welcome', 'how', 'plan', 'saved'], { showSkip: true, skipTo: CoachmarkSkip.to('plan') });
</script>
```

Skip only goes forwards. If a rule names the step showing, one before it, or one the
tour does not have, that step has no Skip. A step skipped to is reached as Next reaches
one: `navigate` is told it, and if its control does not turn up the tour passes on
towards the end. An app that drives the tour itself can jump with `tour.skipTo("plan")`,
forwards only.

### From one step to the next

The tour's `transition` chooses how the mark goes between steps:

| Transition | The mark | The hole |
|---|---|---|
| Morph, the default | shrinks into a ball at the side it points from, keeping its own corner until it is round. The ball moves quickly to the next step, taking its colour on the way, and grows into the next mark. It carries a small clearing in the dim with it, so it is visible in any tone | closes behind the one, opens round the other |
| Fade | crossfades: fades out where it is while the next fades in where it will be | its control goes dark as the next one's lights |

Pressing Next twice turns the mark round from wherever it has got to, without a cut.
Under reduced motion every tour fades.

### A step that points at nothing

`CoachmarkStep` is a step with no control: a card in the
middle of the dimmed screen, for a welcome, a word between two screens or a last "that's
it". It draws nothing where it is written, so put it in the screen it belongs to, or
above the screens if it belongs to none. A tour of this one step is a modal of its own,
closed with "Got it".

### Across the app

A step shows once its control is on screen, so a tour can go wherever the app does.
Make it **above the screens it visits**, and give it a `navigate`. It is told each step's id as the tour reaches it, at the start, forwards and
back, and takes the reader to the screen that step is on. The dim stays up while the
screen changes, and the mark goes to the step once its control has arrived.

<!--sample:CoachmarkTourAcrossTheApp-->
```kotlin
var tab by remember { mutableStateOf("plan") }

// Above the screens, so it outlives each of them, and told each step as
// it gets there, to take the reader to the screen that step is on.
val tour = rememberCoachmarkTour("welcome", "plan", "saved", transition = CoachmarkTransition.Fade) { step ->
    if (step != "welcome") tab = step
}

// A step that points at nothing: a card in the middle of the dimmed screen.
CoachmarkStep(tour, id = "welcome", title = "Welcome aboard", message = "A minute's tour of the app.")

when (tab) {
    "plan" -> IconButton(
        icon = Tabler.Outline.Route,
        contentDescription = "Plan a trip",
        onClick = { plan() },
        modifier = Modifier.coachmarkStep(tour, id = "plan", title = "Plan a trip", message = "From here to anywhere on the network."),
    )
    else -> IconButton(
        icon = Tabler.Outline.Bookmark,
        contentDescription = "Saved trips",
        onClick = { save() },
        modifier = Modifier.coachmarkStep(
            tour,
            id = "saved",
            title = "Saved trips",
            message = "The ones you keep show up here.",
            tone = Tone.Success,
        ),
    )
}
Button(onClick = tour::start, variant = ButtonVariant.Secondary) { +"Show me around" }
```

<!--sample:CoachmarkTourAcrossTheApp-->
```svelte
<script lang="ts">
	import { Button, CoachmarkStep, coachmarkStep, CoachmarkTour, IconButton } from '@kontour-labs/ui';
	import { IconBookmark, IconRoute } from '@tabler/icons-svelte-runes';

	let tab = $state('plan');

	// Above the pages, so it outlives each of them, and told each step as it gets
	// there, to take the reader to the page that step is on. With routes of their
	// own, it is `navigate: (step) => goto(pages[step])`, in the layout.
	const tour = new CoachmarkTour(['welcome', 'plan', 'saved'], {
		transition: 'fade',
		navigate: (step) => {
			if (step !== 'welcome') tab = step;
		},
	});
</script>

<!-- A step that points at nothing: a card in the middle of the dimmed page. -->
<CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A minute's tour of the app." />

{#if tab === 'plan'}
	<IconButton
		icon={IconRoute}
		aria-label="Plan a trip"
		onclick={plan}
		{@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.' })}
	/>
{:else}
	<IconButton
		icon={IconBookmark}
		aria-label="Saved trips"
		onclick={save}
		{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.', tone: 'success' })}
	/>
{/if}
<Button variant="secondary" onclick={() => tour.start()}>Show me around</Button>
```

A step is passed over, in the direction the reader was going, if its control does not
turn up within a second and a half. That happens when it is a row a list has not drawn,
or on a screen `navigate` did not go to.

<!--svelte-->
In Svelte `navigate` may answer with a promise, as SvelteKit's `goto` does. The second and
a half is counted from when it settles, so a slow connection does not lose the reader a
step. A tour across routes is made in the layout they share.
<!--/svelte-->

### Colour

Every step, and a single tip, takes a `tone`. The default is the accent, and any other
[tone](../tokens.md) can be used: success for something done, warning for something to
watch, neutral for the inverse surface a toast uses. The bubble, its
arrow and its buttons take the tone's solid colour and its ink. A morph's ball changes
from one step's colour to the next as it goes.

---

## Accessibility

A coach mark is not a control's accessible name. The control keeps its own name, and the
tip says what it is for.

<!--compose-->
The bubble's title and text are one node, read as one sentence.
<!--/compose-->

<!--svelte-->
In Svelte each bubble is a `dialog` named by its title, its text and its place in the
tour. The focus goes to the way on as each step arrives, which reads all three, and back
to where it was when the tour ends. A single tip takes no focus: it is read out where the
reader is, and its button is there to be found.
<!--/svelte-->

Its buttons carry real
labels: "Got it", and in a tour "Back", "Next" and "Done". A tour's position is read as
words, from the theme's strings, so it follows the reader's language and plural rules.

A tour's dim blocks every tap outside the bubble, so its own buttons are the only way
on: Back, Skip where there is one, then Next, or Done to finish. A keyboard and a screen
reader reach them in that order, as on screen, so a tour that is not dismissible is
never a trap. Escape, and a screen reader's own way to dismiss it, are there only when
the tour is `dismissible`.

At high contrast a bubble is still its tone's solid colour with its own ink, which the
enhanced scheme sets further apart. A tour's position is drawn at full strength and not
faded. Its Back and Skip gain an edge, as every ghost button does at this tier, and every button in
the row keeps a gap between its edge and the next one's.

Under reduced motion a coach mark and a tour's bubble fade in where they will sit
instead of scaling into place. From one step to the next the marks crossfade, whichever
transition the tour asked for, because a ball travelling across the screen is the kind
of movement the preference asks to avoid.

The mark on its way out is taken out of the accessibility tree and takes no taps, so a
screen reader finds only the step arriving.
