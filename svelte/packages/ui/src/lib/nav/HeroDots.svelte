<!--
The dots of the pictures behind a hero bar, on the picture as they are. A press
goes to the nearest. Hidden from a screen reader with the pictures, and passed
over by the keyboard, since they are decoration.
-->
<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import PageIndicator from '../components/display/PageIndicator.svelte';
	import type { HeroPages } from './hero-images.svelte.ts';

	let { pages }: { pages: HeroPages } = $props();

	const pressed: Attachment<HTMLElement> = (element) => {
		const press = (event: MouseEvent) => {
			const { left, width } = element.getBoundingClientRect();
			const along = (event.clientX - left) / width;
			const at = getComputedStyle(element).direction === 'rtl' ? 1 - along : along;
			pages.goTo(Math.min(pages.pageCount - 1, Math.max(0, Math.floor(at * pages.pageCount))));
		};
		element.addEventListener('click', press);
		return () => element.removeEventListener('click', press);
	};
</script>

<div class="dots" aria-hidden="true" {@attach pressed}><PageIndicator state={pages} /></div>

<style>
	.dots {
		position: relative;
		flex: none;
		display: flex;
		align-items: center;
		height: var(--k-page-indicator-dot-size);
		cursor: pointer;
		pointer-events: auto;
	}
	/* Room for a finger, round dots that are 8px. */
	.dots::before {
		content: '';
		position: absolute;
		inset: calc((100% - 44px) / 2) -8px;
	}
</style>
