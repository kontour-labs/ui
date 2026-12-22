<script lang="ts" module>
	import type { Snippet } from 'svelte';

	/** The library's own: what is on a chip, which cross-fades to something else when its `contentKey` changes. */
	export interface ChipContentProps {
		contentKey?: unknown;
		children: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import type { TransitionConfig } from 'svelte/transition';
	import { ease } from '../../theme/motion.ts';
	import { useMotion } from '../../theme/theme-motion.ts';

	let { contentKey, children }: ChipContentProps = $props();

	const motion = useMotion();

	function fade(node: Element, _options?: undefined, { direction }: { direction?: 'in' | 'out' | 'both' } = {}): TransitionConfig {
		const { duration, easing } = motion.tween('fast');
		// What is going gives up its place at once, so that the chip is measured by what is coming.
		if (direction === 'out') (node as HTMLElement).dataset.leaving = '';
		return { duration, easing: (at) => ease(easing, at), css: (at) => `opacity:${at}` };
	}

	/** Takes the chip from the width it was to the width it is. */
	const resizes: Attachment<HTMLElement> = (box) => {
		let last = box.offsetWidth;
		const watching = new MutationObserver(() => {
			const from = box.offsetWidth;
			box.style.width = '';
			const to = box.offsetWidth;
			const was = last;
			last = to;
			if (motion.reduceMotion || (from === to && was === to)) return;
			box.style.width = `${from === to ? was : from}px`;
			void box.offsetWidth;
			box.style.width = `${to}px`;
		});
		watching.observe(box, { childList: true });
		const arrived = (event: TransitionEvent) => {
			if (event.target === box && event.propertyName === 'width') box.style.width = '';
		};
		box.addEventListener('transitionend', arrived);
		return () => {
			watching.disconnect();
			box.removeEventListener('transitionend', arrived);
		};
	};
</script>

{#if contentKey === undefined || contentKey === null}
	{@render children()}
{:else}
	<span class="keyed" {@attach resizes}>
		{#key contentKey}
			<span class="content" in:fade out:fade>{@render children()}</span>
		{/key}
	</span>
{/if}

<style>
	.keyed {
		position: relative;
		display: grid;
		transition: width var(--k-motion-spring-default);
	}
	.content {
		display: inline-flex;
		align-items: center;
		gap: 6px;
		grid-area: 1 / 1;
		width: max-content;
		max-width: 100%;
	}
	.content:global([data-leaving]) {
		position: absolute;
		inset-block: 0;
		inset-inline-start: 0;
		max-width: none;
	}
</style>
