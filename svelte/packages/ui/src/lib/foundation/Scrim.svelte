<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';

	export interface ScrimProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** How far in what is in front of it is, from 0 to 1. The dimming is one movement with it, and has none of its own. */
		fraction: number;
		/** A press on it. `null` for what has to be answered, whose scrim still keeps presses from the page. */
		onDismissRequest: (() => void) | null;
		/** What a screen reader calls the press. Without it there is only "button". */
		dismissLabel?: string;
		/** What it dims with. The theme's scrim where it is left out. */
		colour?: Colour;
		/** A wheel turned over it, for what should get out of a scroll's way. */
		onScrollRequest?: () => void;
	}
</script>

<script lang="ts">
	import { colourValue } from '../theme/css.ts';

	let { fraction, onDismissRequest, dismissLabel, colour = 'scrim', onScrollRequest, ...rest }: ScrimProps = $props();

	const shown = $derived(Math.min(1, Math.max(0, fraction)));
</script>

<!--
@component
Dims what is behind something, and keeps presses from it. It fills what it is in.

`Dialog`, `ModalBottomSheet` and the rest have their own, through `OverlayHost`:
this is for something that is drawn some other way.
-->
<svelte:element
	this={onDismissRequest ? 'button' : 'div'}
	{...rest}
	type={onDismissRequest ? 'button' : undefined}
	tabindex={onDismissRequest ? -1 : undefined}
	role={onDismissRequest ? undefined : 'presentation'}
	aria-label={onDismissRequest ? dismissLabel : undefined}
	class={['scrim', rest.class]}
	style:--_colour={colourValue(colour)}
	style:--_shown={shown}
	onclick={onDismissRequest ?? undefined}
	onwheel={onScrollRequest}
></svelte:element>

<style>
	.scrim {
		position: absolute;
		inset: 0;
		display: block;
		width: 100%;
		height: 100%;
		margin: 0;
		padding: 0;
		border: 0;
		appearance: none;
		background: none;
		cursor: default;
		/* A finger dragged over it scrolls nothing behind it. */
		touch-action: none;
		-webkit-tap-highlight-color: transparent;
	}
	.scrim::before {
		content: '';
		position: absolute;
		inset: 0;
		background: var(--_colour);
		opacity: var(--_shown);
	}
</style>
