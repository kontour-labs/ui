<!--
The hairline that says a strip of tabs scrolls, and how far along it is: Compose's
`Scrollbar(alwaysVisible = true)`, for a row alone, until the library has one of
its own. It is there for a finger as well, at rest, because a bar over tabs that
can't be seen is all that says they are there.

Put it beside the scroller, in a box that is `position: relative`.
-->
<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { drags } from '../components/selection/drag.ts';

	interface Props {
		scroller: HTMLElement | undefined;
		edge: 'top' | 'bottom';
		disabled?: boolean;
	}
	let { scroller, edge, disabled = false }: Props = $props();

	/** As short as the thumb gets, however much there is to scroll. */
	const shortest = 32;

	let bar: HTMLElement;
	let thumb: HTMLElement;
	/** How far along the track the thumb goes, and the content under it. */
	let [travel, most] = [0, 0];

	$effect(() => {
		const box = scroller;
		if (!box) return;
		const read = () => {
			most = box.scrollWidth - box.clientWidth;
			// Half a pixel over is a rounding, and not something to scroll to.
			bar.hidden = most <= 1;
			if (bar.hidden) return;
			const track = bar.clientWidth - 8;
			const length = Math.max(shortest, (track * box.clientWidth) / box.scrollWidth);
			travel = Math.max(0, track - length);
			thumb.style.width = `${length}px`;
			// Right to left, a scroller counts down from 0.
			thumb.style.insetInlineStart = `${4 + (travel * Math.abs(box.scrollLeft)) / most}px`;
		};
		const sizes = new ResizeObserver(read);
		sizes.observe(box);
		for (const child of box.children) sizes.observe(child);
		box.addEventListener('scroll', read, { passive: true });
		return () => {
			sizes.disconnect();
			box.removeEventListener('scroll', read);
		};
	});

	const slides: Attachment<HTMLElement> = (element) =>
		drags(element, {
			accepts: (event) => event.pointerType === 'mouse',
			claims: (dx) => (Math.abs(dx) < 1 ? undefined : true),
			start: () => {},
			move: (dx) => {
				if (scroller && travel > 0) scroller.scrollLeft += (dx * most) / travel;
			},
			end: () => {},
		});
</script>

<div bind:this={bar} class="bar" data-edge={edge} data-disabled={disabled ? '' : undefined} aria-hidden="true" hidden>
	<div bind:this={thumb} class="thumb" {@attach slides}></div>
</div>

<style>
	.bar {
		position: absolute;
		inset-inline: 0;
		z-index: 3;
		height: 10px;
		pointer-events: none;
	}
	.bar[data-edge='top'] {
		top: 0;
	}
	.bar[data-edge='bottom'] {
		bottom: 0;
	}
	.bar[hidden] {
		display: none;
	}

	.thumb {
		position: absolute;
		inset-block: 0;
	}
	.thumb::before {
		content: '';
		position: absolute;
		inset: 4px 0;
		border-radius: var(--k-shape-pill);
		background-color: var(--k-colour-outline-strong);
		opacity: calc(0.5 + 0.5 * var(--k-high-contrast));
		transition: opacity var(--k-motion-tween-fast);
	}
	.bar[data-disabled] .thumb::before {
		background-color: var(--k-colour-content-disabled);
	}
	/* A finger scrolls the row itself, and a press here is the tab's under it. */
	@media (hover: hover) and (pointer: fine) {
		.thumb {
			cursor: grab;
			pointer-events: auto;
		}
		.thumb:is(:hover, :global([data-k-dragging]))::before {
			opacity: 1;
		}
	}
</style>
