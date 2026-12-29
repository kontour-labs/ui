<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { SheetDetent } from './sheet-detent.ts';
	import type { SheetPartPin } from './sheet-parts.svelte.ts';

	export interface SheetPartProps extends HTMLAttributes<HTMLDivElement> {
		/** What is pinned. */
		children: Snippet;
		/** The smallest size it is for. Below it, it is off the bottom of the sheet, and out of reach of the keyboard and a screen reader. Always there, where this is left out. */
		from?: SheetDetent;
		/** Where it stays while the sheet moves. */
		pin?: SheetPartPin;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import { enclosingSlots } from './sheet-parts.svelte.ts';
	import { enclosingSheet, innerSheet } from './sheet-state.svelte.ts';

	let { children, from, pin = 'none', ...rest }: SheetPartProps = $props();

	const sheet = enclosingSheet();
	const slots = enclosingSlots();
	const reachable = $derived(!from || !sheet || innerSheet(sheet).willReach(from));

	// Now, and not in an effect, so that it is in the first HTML.
	let release = untrack(() => (pin === 'none' ? undefined : slots?.claim(pin, pinned)));
	let was = untrack(() => pin);
	$effect.pre(() => {
		if (pin === was) return;
		release?.();
		was = pin;
		release = pin === 'none' ? undefined : slots?.claim(pin, pinned);
	});
	onDestroy(() => release?.());
</script>

{#snippet pinned()}
	<div {...rest}>{@render children()}</div>
{/snippet}

<!--
@component
A part of what is in a `BottomSheet`, for the sizes that can show it, or pinned
while the rest scrolls:

```svelte
<BottomSheet state={sheet}>
	<SheetPart pin="bottom"><SearchField bind:value={query} /></SheetPart>
	<SheetPart from={SheetDetent.half}><Departures /></SheetPart>
</BottomSheet>
```

Write them in the order they are read, since a sheet hides its end first.
-->
{#if pin === 'none' || !slots}
	<div {...rest} inert={!reachable || rest.inert}>{@render children()}</div>
{:else if pin === 'collapsed'}
	<div class="place" style:height="{Math.max(1, slots.collapsedHeight)}px" bind:this={slots.place}></div>
{/if}

<style>
	.place {
		flex: none;
	}
</style>
