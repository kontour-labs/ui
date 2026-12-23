<!-- The open wheel of a `WheelSelect`, growing out of its field. It goes in an `Overlay`. -->
<script lang="ts">
	import { onMount, type Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import { insetsWithin, type Rect } from '../../overlay/anchoring.ts';
	import { enclosingShown } from '../../overlay/overlay-host-state.svelte.ts';
	import OverlaySurface from '../../overlay/OverlaySurface.svelte';
	import { onWindowRoom, windowEdges, windowInsets } from '../../overlay/window-room.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { layoutWheelPanel, peek, type WheelOpening } from './wheel-panel.ts';

	interface Props extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Where the field is in the window, or nothing once it has gone. */
		field: () => Rect | undefined;
		/** Rows each side of the middle one, about the field. The wheel in it has twice as many. */
		reach: number;
		children: Snippet;
	}
	let { field, reach, children, ...rest }: Props = $props();

	const theme = useTheme();
	const enclosing = enclosingShown();
	const progress = $derived(Math.min(1, Math.max(0, enclosing?.()?.progress ?? 1)));

	const margin = 8;
	/** How much of its opening it takes to be solid. */
	const reveal = 0.35;

	let frame: HTMLElement;
	let wheel: HTMLElement;
	let measured = $state.raw<{ left: number; width: number; field: { top: number; bottom: number }; room: { top: number; bottom: number }; row: number; padding: number }>();
	let opening = $state<WheelOpening>();
	const layout = $derived(measured && layoutWheelPanel({ ...measured, reach, opening, progress: theme.reduceMotion ? 1 : progress }));

	function measure(at: Rect) {
		// A host inside something else, in a showcase, has coordinates of its own.
		const over = frame.parentElement!.getBoundingClientRect();
		const insets = insetsWithin(windowInsets(), windowEdges(over));
		const padding = parseFloat(getComputedStyle(wheel).paddingTop);
		const row = (parseFloat(getComputedStyle(wheel).height) - padding * 2) / (reach * 4 + 1);
		measured = {
			left: at.left - over.left,
			width: at.right - at.left,
			field: { top: at.top - over.top, bottom: at.bottom - over.top },
			room: { top: margin + insets.top, bottom: frame.offsetHeight - margin - insets.bottom },
			row,
			padding,
		};
		opening ??= layout?.opening;
	}

	// Each frame it is there, since nothing else says that a page has scrolled.
	onMount(() => {
		let before = '';
		let changed = true;
		const watching = new ResizeObserver(() => (changed = true));
		watching.observe(wheel);
		const deaf = onWindowRoom(() => (changed = true));
		const follow = () => {
			const at = field();
			if (!at) return;
			const now = `${at.left} ${at.top} ${at.right} ${at.bottom}`;
			if (now === before && !changed) return;
			[before, changed] = [now, false];
			measure(at);
		};
		follow();
		let next = requestAnimationFrame(function again() {
			follow();
			next = requestAnimationFrame(again);
		});
		return () => {
			cancelAnimationFrame(next);
			watching.disconnect();
			deaf();
		};
	});
</script>

<div bind:this={frame} class="frame">
	<div
		class="place"
		style:left="{measured?.left ?? 0}px"
		style:top="{layout?.top ?? 0}px"
		style:width="{measured?.width ?? 0}px"
		style:height="{layout?.height ?? 0}px"
		style:opacity={theme.reduceMotion ? progress : Math.min(1, progress / reveal)}
	>
		<OverlaySurface {...rest as object} style="height: 100%">
			<!-- What is cut on the side it didn't open to fades, to say that there is more of the wheel there. -->
			<div class="window" data-fades={theme.contrast === 'high' || opening === 'about' ? undefined : opening} style:--_fade="{(measured?.row ?? 0) * peek}px">
				<div bind:this={wheel} class="wheel" style:top="{layout?.wheel ?? 0}px">{@render children()}</div>
			</div>
		</OverlaySurface>
	</div>
</div>

<style>
	.frame {
		position: absolute;
		inset: 0;
	}
	.place {
		position: absolute;
		pointer-events: auto;
	}
	.window {
		position: relative;
		height: 100%;
		overflow: clip;
		border-radius: inherit;
	}
	.window[data-fades='below'] {
		mask-image: linear-gradient(to bottom, transparent, black var(--_fade));
	}
	.window[data-fades='above'] {
		mask-image: linear-gradient(to top, transparent, black var(--_fade));
	}
	.wheel {
		position: absolute;
		inset-inline: 0;
		box-sizing: border-box;
		padding: var(--k-spacing-xxs);
	}
</style>
