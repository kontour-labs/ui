# `EmptyState` / `ErrorState` / `LoadingState`

*Also on this page: `StateSwitcher`.*

**`EmptyState` is not `ErrorState`.** Empty means the request succeeded and there is
nothing, often by the user's own doing. An error face for an empty list makes people
think they broke something.

<!--sample:EmptyStateBasics-->
```kotlin
// The action is the part that matters: an empty screen that only says it is
// empty leaves the reader where they already were.
EmptyState(Modifier.fillMaxWidth()) {
    +"No favourites yet"
    message { +"Star a stop or route and it will appear here." }
    leading { +Tabler.Outline.Star }
    action {
        Button(onClick = { nearby() }, variant = ButtonVariant.Secondary) { +"Browse routes" }
    }
}
```

<!--sample:EmptyStateBasics-->
```svelte
<script lang="ts">
	import { Button, EmptyState, Icon } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- The action is the part that matters: an empty screen that only says it is
	empty leaves the reader where they already were. -->
<EmptyState title="No favourites yet" message="Star a stop or route and it will appear here.">
	{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	{#snippet action()}<Button onclick={nearby} variant="secondary">Browse routes</Button>{/snippet}
</EmptyState>
```

The message should say how to leave the empty state, not restate the title.

### Loading, and the move between them

**`LoadingState` is the third**, drawn as the other two are, with a spinner where
their icon is and a title such as "Loading your favourites". The title is what is
read, so it should say what is loading. Without one it is announced as "Loading"
(`loadingLabel`).

**`StateSwitcher` puts them in one place** and moves between them when its `target`
changes: loading, failed, empty and the content itself.

<!--sample:StateSwitcherBasics-->
```kotlin
var status by remember { mutableStateOf(Loaded.Loading) }

// One place for all four. The one leaving fades through the one arriving,
// and the space between them changes size smoothly rather than in a frame.
StateSwitcher(target = status, modifier = Modifier.fillMaxWidth()) { now ->
    when (now) {
        Loaded.Loading -> LoadingState { +"Loading your favourites" }
        Loaded.Failed -> ErrorState(onRetry = { status = Loaded.Loading }) {
            +"Couldn't load your favourites"
            message { +"Check your connection and try again." }
        }
        Loaded.Empty -> EmptyState { +"No favourites yet" }
        Loaded.Ready -> Column { stops.forEach { Text(it.name) } }
    }
}
```

<!--sample:StateSwitcherBasics-->
```svelte
<script lang="ts">
	import { EmptyState, ErrorState, LoadingState, StateSwitcher, Text } from '@kontour-labs/ui';

	let status = $state<'loading' | 'failed' | 'empty' | 'ready'>('loading');
</script>

<!-- One place for all four. The one leaving fades through the one arriving,
	and the space between them changes size smoothly rather than in a frame. -->
<StateSwitcher target={status} style="width: 100%">
	{#snippet children(now)}
		{#if now === 'loading'}
			<LoadingState title="Loading your favourites" />
		{:else if now === 'failed'}
			<ErrorState
				title="Couldn't load your favourites"
				message="Check your connection and try again."
				onRetry={() => (status = 'loading')}
			/>
		{:else if now === 'empty'}
			<EmptyState title="No favourites yet" />
		{:else}
			{#each stops as stop (stop.name)}<Text as="p">{stop.name}</Text>{/each}
		{/if}
	{/snippet}
</StateSwitcher>
```

An `if` or a `when` on its own swaps one state for the next in a frame, so a loading
state that a fast network replaces after 80ms flashes. Here the state leaving fades
through the one arriving, and the space they take changes size smoothly.

<!--compose-->
`target` is anything with `equals`: an enum, a sealed class.
<!--/compose-->

<!--svelte-->
In Svelte `target` is best a string or a number. A new object is a new state, even
where everything in it is the same.
<!--/svelte-->

<!--compose-->
**Each state is a column.** A state that is a whole page (a heading, a list, a form)
has its sections one under another, as it would anywhere else. For parts side by
side or layered, use a `Row` or a `Box` of your own.
<!--/compose-->

**Laying it out**: a state pads itself, so place it and don't pad it. Make it an
item of the list it stands in for, or centre it in the room there is.
[Patterns](../patterns.md#empty-loading-and-failed) has both.

---

## Accessibility

All three states are **live regions**: `EmptyState` and `LoadingState` polite,
`ErrorState` assertive. They merge their content, so the whole block is announced as
one thing when it appears, and not as an icon, a heading and a button in sequence.

Fill the `action` slot where you can. An empty screen that only says it is empty
gives a screen-reader user nothing to move to.

The `leading` icon is decorative and cleared, so whatever it depicts should be in
the words. `LoadingState`'s spinner is the exception when it has no title: it is the
only thing there, and it is announced as `loadingLabel`, "Loading". With a title,
the title says it and the spinner is quiet.

At high contrast all three states take the enhanced scheme's colours and draw no
line of their own. `ErrorState`'s retry is a secondary button, whose border
thickens with the tier, and `LoadingState`'s spinner is drawn as every spinner is
at that tier.

In a `StateSwitcher` the state leaving is not read out or pressed while it fades, so
a screen reader hears only the one arriving.

None of the states animates its own arrival. Under reduced motion a
`StateSwitcher`'s change is a cross-fade without the slight scale, and its size is
the new one at once. `LoadingState`'s spinner keeps turning and stops breathing, as
every spinner does. A button in the `action` slot drops its press-shrink, as every
button does.
