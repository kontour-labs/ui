<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Through', ['PageTransition', 'PageMotion', 'View transition']), choice('Back', ['predictive', 'swipe'])];
</script>

<script lang="ts">
	import '@kontour-labs/ui/view-transitions.css';
	import { flushSync, untrack } from 'svelte';
	import { PageTransition, provideBackStyle, Text, usePageMotion, type BackStyle } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import HeroPage from './HeroPage.svelte';

	let { values }: { values: KnobValues } = $props();
	const style = $derived(values['Back'] as BackStyle);
	provideBackStyle(() => style);
	const motion = usePageMotion();

	let open = $state(false);
	const move = $derived(open ? motion.push() : motion.pop());

	// What `ui-kit` does round a navigation of SvelteKit's.
	const go = (to: boolean) => {
		if (values['Through'] !== 'View transition' || !document.startViewTransition) {
			open = to;
			return;
		}
		const root = document.documentElement;
		root.dataset.kPageMotion = to ? 'push' : 'pop';
		root.dataset.kBackStyle = untrack(() => style);
		const change = document.startViewTransition(() => flushSync(() => (open = to)));
		void change.finished.finally(() => {
			delete root.dataset.kPageMotion;
			delete root.dataset.kBackStyle;
		});
	};
</script>

<div class="demo">
	<Text textStyle="labelSmall" colour="var(--k-colour-content-muted)">Outside the page, which stands still</Text>
	{#if values['Through'] === 'PageTransition'}
		<PageTransition target={open} class="page-window">
			{#snippet children(detail)}<HeroPage {detail} onGo={go} />{/snippet}
		</PageTransition>
	{:else if values['Through'] === 'PageMotion'}
		<div class="page-window pages">
			{#key open}
				<div class="page" in:move.enter out:move.exit><HeroPage detail={open} onGo={go} /></div>
			{/key}
		</div>
	{:else}
		<div class="page-window"><div class="whole" style="view-transition-name: k-page"><HeroPage detail={open} onGo={go} /></div></div>
	{/if}
</div>

<style>
	.demo {
		display: grid;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.demo :global(.page-window) {
		height: 260px;
		overflow: clip;
		border-radius: var(--k-shape-large);
		background-color: var(--k-colour-surface-sunken);
	}
	.whole {
		height: 100%;
	}
	.pages {
		display: grid;
	}
	.page {
		grid-area: 1 / 1;
		background-color: var(--k-colour-surface-sunken);
	}
</style>
