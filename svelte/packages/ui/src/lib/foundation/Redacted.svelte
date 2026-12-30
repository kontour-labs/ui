<script lang="ts" module>
	import type { Snippet } from 'svelte';

	export interface RedactedProps {
		/** What is hidden. */
		children?: Snippet;
		/** Whether it is. `false` inside a redacted one shows its content after all. */
		enabled?: boolean;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { SvelteSet } from 'svelte/reactivity';
	import { enclosingRedaction, provideRedaction } from './redaction.ts';

	let { children, enabled = true }: RedactedProps = $props();

	const outer = enclosingRedaction();
	/** The parts of it that are live. Not a count: one that goes would write what it was before another came. */
	const live = new SvelteSet<object>();
	provideRedaction({
		get enabled() {
			return enabled;
		},
		live() {
			const part = {};
			live.add(part);
			const further = outer?.live();
			return () => {
				live.delete(part);
				further?.();
			};
		},
	});

	$effect(() => {
		// Counting itself in is not a reason to count again.
		if (!enabled) return untrack(() => outer?.live());
	});
</script>

<!--
@component
Everything inside as a placeholder in the shape of the real thing: each line of
words is a bar, and each icon a square.

```svelte
<Redacted enabled={!departures}>
	<ListItem label={next?.name ?? 'Perth Underground'} supporting={next?.detail ?? '08:14 · Platform 2'} />
</Redacted>
```

The real layout draws, so there is no second one to keep in step with it. A
`Redacted enabled={false}` inside takes it back for a part that has to be read
meanwhile.

Nothing in it is read out or can be pressed. Say that it is loading on whatever
holds it: `aria-busy`, or a `LoadingState`.
-->
<!--
	`inert` takes in everything inside, and nothing inside can take it back. So
	where a part of it is live, only the words and icons are kept from being read.
-->
<div class="redacted" data-k-redacted={enabled ? '' : undefined} data-k-unredacted={enabled ? undefined : ''} inert={enabled && !live.size}>
	{@render children?.()}
</div>

<style>
	/* No box of its own. */
	.redacted {
		display: contents;
	}
</style>
