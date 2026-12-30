<!-- One overlay's place in the window: its scrim, and over it what it draws. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import Scrim from '../foundation/Scrim.svelte';
	import { hearInput } from '../input/input-kind.ts';
	import { innerHost, provideShown, type OverlayHostState, type Shown } from './overlay-host-state.svelte.ts';
	import { scrimShares } from './overlay-maths.ts';

	interface Props {
		host: OverlayHostState;
		shown: Shown;
		children: Snippet;
	}
	let { host, shown, children }: Props = $props();

	const inner = $derived(innerHost(host));
	provideShown(() => shown);

	const index = $derived(inner.rendered.indexOf(shown));
	const above = $derived(inner.rendered.slice(index + 1));
	// One that is moving itself out can still be caught by a finger, and its scrim can't.
	const outOfReach = $derived(shown.phase === 'leaving' || above.some((each) => each.shuts && !each.going));

	let scrim = $state.raw<HTMLElement>();
	/** The scrim colour's own strength, which only matters under another. */
	let alpha = $state(0.5);
	$effect(() => {
		if (!shown.dims || !scrim || above.every((each) => !each.dims)) return;
		const [, given] = /(?:,|\/)\s*([\d.]+%?)\s*\)$/.exec(getComputedStyle(scrim, '::before').backgroundColor) ?? [];
		alpha = given === undefined ? 1 : parseFloat(given) / (given.endsWith('%') ? 100 : 1);
	});
	const share = $derived.by(() => {
		const dimmers = [shown, ...above.filter((each) => each.dims)];
		return dimmers.length === 1 ? shown.fraction : scrimShares(dimmers.map((each) => each.fraction), alpha)[0]!;
	});

	/** A way through the scrim, to what the entry leaves the page to go on using. */
	let hole = $state<string>();
	$effect(() => {
		const through = shown.entry.passThrough;
		if (!through) return;
		let frame = 0;
		const follow = () => {
			const [at, over] = [through(), shown.element?.getBoundingClientRect()];
			hole = at && over && `path(evenodd, "M0 0H${over.width}V${over.height}H0ZM${at.left - over.left} ${at.top - over.top}H${at.right - over.left}V${at.bottom - over.top}H${at.left - over.left}Z")`;
			frame = requestAnimationFrame(follow);
		};
		follow();
		return () => cancelAnimationFrame(frame);
	});
	$effect(hearInput);
</script>

<div bind:this={shown.element} class="layer" data-k-overlay={shown.entry.layer} style:z-index={index + 1} data-going={shown.going || undefined} inert={outOfReach}>
	<!-- The first thing in it, and so the first to be heard from. -->
	<i hidden {@attach (first) => shown.place?.(first.parentElement!)}></i>
	{#if shown.scrim !== 'none'}
		<Scrim
			fraction={share}
			colour={shown.dims ? 'scrim' : 'transparent'}
			dismissLabel={shown.entry.dismissLabel}
			onDismissRequest={shown.outsideDismisses ? () => inner.dismiss(shown, 'outside') : null}
			onScrollRequest={shown.scrollDismisses ? () => inner.dismiss(shown, 'scroll') : undefined}
			onmousedown={(event: MouseEvent) => {
				// The focus stays in what can't be left, even where the press does nothing.
				if (shown.traps) event.preventDefault();
			}}
			style={hole && `clip-path: ${hole}`}
			{@attach (element) => {
				scrim = element;
			}}
		/>
	{/if}
	<div class="content">{@render children()}</div>
</div>

<style>
	.layer {
		position: fixed;
		inset: 0;
		pointer-events: none;
	}
	.layer:not([inert], [data-going]) > :global(.scrim) {
		pointer-events: auto;
	}
	.content {
		position: absolute;
		inset: 0;
	}
</style>
