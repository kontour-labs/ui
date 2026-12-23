# `LoadMore`

The paging row at the end of a list. It has four states: idle, loading, failed
with a retry, and exhausted. A spinner alone cannot tell "there is no more" from
"loading more".

<!--sample:LoadMoreBasics-->
```kotlin
var status by remember { mutableStateOf(LoadMoreStatus.Idle) }

// One component for all four states — idle, loading, failed and the end of
// the list. The failure is the one that gets skipped when a screen rolls its
// own, and it is the one a user on a train actually meets.
LoadMore(
    status = status,
    onLoadMore = { status = LoadMoreStatus.Loading },
    errorMessage = "Couldn't load more departures",
    endLabel = "That's everything",
)
```

<!--sample:LoadMoreBasics-->
```svelte
<script lang="ts">
	import { LoadMore, type LoadMoreStatus } from '@kontour-labs/ui';

	let status = $state<LoadMoreStatus>('idle');
</script>

<!-- One component for all four states: idle, loading, failed and the end of the
	list. The failure is the one that gets skipped when a screen rolls its own,
	and it is the one a user on a train actually meets. -->
<LoadMore
	{status}
	onLoadMore={() => (status = 'loading')}
	errorMessage="Couldn't load more departures"
	endLabel="That's everything"
/>
```

**It asks when it is on screen.** When idle, it loads once any of it is in the
window, so it works at the foot of a page as well as at the end of a list that
scrolls by itself. If it is still on screen after a short page, it asks again,
until the window is full.

**Set it to loading as soon as it asks.** It asks each time it is on screen and
idle, so the status is what keeps it from asking twice for one page.

---

## Accessibility

The block is a **polite live region**, so a state change at the foot of the list
is announced: the spinner's label while it loads, the error and its retry button
when it fails, and `endLabel` when there is nothing left.

The failure state matters most. Without the announcement, the retry button a
reader needs would appear silently below them.

`onRetry` defaults to `onLoadMore`, so there is a retry button without any wiring.

Set `endLabel`. "That's everything" tells a reader who cannot see the list that
they have reached the bottom.

At high contrast the retry button, a ghost, gains an outline in its label's
colour, as every ghost button does at that tier. The message, the end label and
the spinner take the enhanced scheme's colours.

Under reduced motion the spinner keeps turning but stops breathing. Nothing else
changes: the states swap without a transition at every setting, and the retry
button's press is a tonal wash, never a shrink.
