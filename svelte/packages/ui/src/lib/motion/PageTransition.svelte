<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface PageTransitionProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Which page to show: a route, an id, whether the detail is open. Any value of your own. */
		target: T;
		/** What makes one `target` a different page from another. The value itself, unless it has something in it that changes while the page doesn't. */
		contentKey?: (target: T) => unknown;
		/** Draws a page. It is given that page's `target`, which for the one leaving is the one it had: draw from that. */
		children: Snippet<[T]>;
	}
</script>

<script lang="ts" generics="T">
	import { untrack } from 'svelte';
	import { useMotion } from '../theme/theme-motion.ts';
	import { fadeIn, fadeOut, moving } from './content-transform.ts';
	import { providePageTransition } from './page-transition.svelte.ts';
	import { sharedTiming } from './shared-elements.ts';
	import { Flights, provideFlights } from './shared-flights.ts';

	let { target, contentKey = (it) => it, children, class: className, ...rest }: PageTransitionProps<T> = $props();

	const motion = useMotion();
	const flights = new Flights();
	provideFlights(flights);

	const page = $derived({ key: contentKey(target), target });
	const key = $derived(page.key);

	let root: HTMLElement;
	let running = $state(0);
	providePageTransition({
		get active() {
			return running > 0;
		},
	});

	// The old page goes before the new one comes. Two pages of one app are mostly
	// the same things a few pixels apart, and across each other every word is drawn twice.
	const enter = (_: Element) => moving([fadeIn(motion.tween('default'))], false, motion.tween('exit').duration);
	const exit = (_: Element) => moving([fadeOut(motion.tween('exit'))], true);

	const current = () => [...(root?.children ?? [])].find((each): each is HTMLElement => each.matches('[data-k-page]:not([inert])'));

	/** The page that is there before the key changes. */
	let before: HTMLElement | undefined;
	$effect.pre(() => {
		void key;
		untrack(() => {
			before = current();
			if (!before) return;
			// It keeps its size while it goes, and the box takes the new one's.
			before.style.setProperty('--_page-width', `${before.offsetWidth}px`);
			before.style.setProperty('--_page-height', `${before.offsetHeight}px`);
			flights.leave(before);
		});
	});
	$effect(() => {
		void key;
		untrack(() => {
			const now = current();
			if (!before || !now || now === before) return;
			if (motion.reduceMotion) flights.land();
			else {
				const over = motion.tween('exit').duration;
				flights.arrive(now, sharedTiming(motion), { over, gone: Math.max(0, motion.tween('default').duration - over) });
			}
		});
	});
	$effect(() => () => flights.land());
</script>

<!--
@component
Goes from one page to another, and carries what is on both of them across.

```svelte
<PageTransition target={open}>
	{#snippet children(stop)}
		{#if stop}<StopDetail {stop} />{:else}<StopList onopen={(it) => (open = it)} />{/if}
	{/snippet}
</PageTransition>
```

On the card in the list, and on the header it becomes, at any depth:

```svelte
<Card {@attach sharedBounds(`stop-${stop.id}`)}>…</Card>
```

It is for pages of your own, inside one of the app's. SvelteKit's go through
`ui-kit`, and the same `sharedBounds` works there. It doesn't move the focus: a page
that takes another's place gives it to its own heading.
-->
<div {...rest} bind:this={root} class={['pages', className]}>
	{#each [page] as each (each.key)}
		<div
			class="page"
			data-k-page
			in:enter
			out:exit
			onintrostart={() => running++}
			onintroend={() => {
				running--;
				flights.entered();
			}}
			onoutrostart={() => running++}
			onoutroend={() => running--}
		>
			{@render children(each.target)}
		</div>
	{/each}
	<div class="flights" bind:this={flights.layer} aria-hidden="true" inert></div>
</div>

<style>
	.pages {
		position: relative;
		isolation: isolate;
		display: grid;
		grid-template: minmax(0, 1fr) / minmax(0, 1fr);
	}
	.page {
		grid-area: 1 / 1;
		min-width: 0;
	}
	/* On its way out, which Svelte says with `inert`. */
	.page:global([inert]) {
		position: absolute;
		inset-block-start: 0;
		inset-inline-start: 0;
		width: var(--_page-width);
		height: var(--_page-height);
	}
	.flights {
		position: absolute;
		z-index: 1;
		inset: 0;
		pointer-events: none;
	}
	.flights :global(.k-flight) {
		position: absolute;
		inset: 0;
	}
	.flights :global(.k-flight-box) {
		position: absolute;
		visibility: hidden;
	}
	:global([data-k-in-flight]) {
		visibility: hidden !important;
	}
</style>
