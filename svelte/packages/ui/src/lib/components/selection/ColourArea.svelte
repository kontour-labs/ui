<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import type { Attachment } from 'svelte/attachments';
	import { hsvToColour, type Hsv } from '../../foundation/colour-spaces.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { DetentTicker, DragTexture, EndStopLatch } from '../../interaction/detents.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { cellColour, cellOf, paletteColumns, paletteRows, type ColourPickerMode } from './colour-picker.ts';
	import { plainKey } from './slider.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	interface Props {
		hsv: Hsv;
		mode: ColourPickerMode;
		disabled: boolean;
		onchange: (hsv: Hsv) => void;
		onfinish: () => void;
	}
	let { hsv, mode, disabled, onchange, onfinish }: Props = $props();

	const theme = useTheme();
	const feedback = useFeedback();
	const texture = new DragTexture();
	const sides = new EndStopLatch();
	const ends = new EndStopLatch();
	const cells = new DetentTicker();

	const palette = $derived(mode === 'palette');
	const cell = $derived(cellOf(hsv));
	const marker = $derived(palette ? [(cell[0] + 0.5) / paletteColumns, (cell[1] + 0.5) / paletteRows] : [clamp(hsv.saturation), 1 - clamp(hsv.value)]);
	const rows = Array.from({ length: paletteRows }, (_, row) => row);
	const columns = Array.from({ length: paletteColumns }, (_, column) => column);
	const words = $derived(
		(['saturation', 'value'] as const).map((channel) => `${theme.strings.colourChannelName(channel)} ${theme.formats.percent(hsv[channel])}`),
	);

	let plane: HTMLElement;

	const drags: Attachment<HTMLElement> = (area) => {
		let finger: number | undefined;
		let travelled = 0;
		let last: [number, number] | undefined;

		/** Told from inside the corners, where the marker can go. */
		const follow = (event: PointerEvent, press = false) => {
			const box = plane.getBoundingClientRect();
			const across = (event.clientX - box.left) / Math.max(1, box.width);
			const down = (event.clientY - box.top) / Math.max(1, box.height);
			if (palette) {
				const column = clamp(Math.floor(across * paletteColumns), 0, paletteColumns - 1);
				const row = clamp(Math.floor(down * paletteRows), 0, paletteRows - 1);
				cells.at(row * paletteColumns + column);
				const next = cellColour(hsv.hue, column, row);
				if (press && (next.saturation !== hsv.saturation || next.value !== hsv.value)) feedback.tap();
				onchange(next);
				return;
			}
			const whole = area.getBoundingClientRect();
			const at: [number, number] = [clamp(event.clientX, whole.left, whole.right), clamp(event.clientY, whole.top, whole.bottom)];
			if (last) travelled += Math.hypot(at[0] - last[0], at[1] - last[1]) / whole.width;
			last = at;
			texture.at(travelled);
			sides.at(across);
			ends.at(down);
			onchange({ ...hsv, saturation: clamp(across), value: 1 - clamp(down) });
		};
		const refuse = (event: Event) => {
			if (!disabled && event.cancelable) event.preventDefault();
		};
		const down = (event: PointerEvent) => {
			if (event.button !== 0 || disabled || finger !== undefined) return;
			finger = event.pointerId;
			area.setPointerCapture(event.pointerId);
			focusFromPress(area);
			travelled = 0;
			last = undefined;
			sides.arm();
			ends.arm();
			follow(event, true);
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId === finger) follow(event);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== finger) return;
			finger = undefined;
			texture.reset();
			sides.clear();
			ends.clear();
			cells.reset();
			onfinish();
		};
		area.addEventListener('mousedown', refuse);
		area.addEventListener('pointerdown', down);
		area.addEventListener('pointermove', move);
		area.addEventListener('pointerup', up);
		area.addEventListener('pointercancel', up);
		area.addEventListener('lostpointercapture', up);
		return () => {
			area.removeEventListener('mousedown', refuse);
			area.removeEventListener('pointerdown', down);
			area.removeEventListener('pointermove', move);
			area.removeEventListener('pointerup', up);
			area.removeEventListener('pointercancel', up);
			area.removeEventListener('lostpointercapture', up);
		};
	};

	function key(event: KeyboardEvent) {
		if (disabled || !plainKey(event)) return;
		// A page is ten steps, and in the palette there is nothing further than the next cell.
		const page = palette ? 1 : 10;
		const moves: Record<string, [across: number, down: number]> = {
			ArrowRight: [1, 0],
			ArrowLeft: [-1, 0],
			ArrowUp: [0, -1],
			ArrowDown: [0, 1],
			PageUp: [0, -page],
			PageDown: [0, page],
		};
		const by = moves[event.key];
		if (!by) return;
		event.preventDefault();
		if (palette) {
			onchange(cellColour(hsv.hue, clamp(cell[0] + by[0], 0, paletteColumns - 1), clamp(cell[1] + by[1], 0, paletteRows - 1)));
		} else {
			onchange({ ...hsv, saturation: clamp(hsv.saturation + by[0] / 100), value: clamp(hsv.value - by[1] / 100) });
		}
		onfinish();
	}
</script>

<!--
	One stop for the keyboard, with an arrow for each way, as Compose has it. ARIA has
	no role for a thing with two values, so it is a slider that says both.
-->
<div
	class="area"
	role="slider"
	tabindex={disabled ? undefined : 0}
	aria-label={theme.strings.colourArea}
	aria-valuemin="0"
	aria-valuemax="100"
	aria-valuenow={Math.round(hsv.saturation * 100)}
	aria-valuetext={theme.formats.list(words)}
	{@attach spokenName}
	aria-disabled={disabled ? 'true' : undefined}
	data-disabled={disabled ? '' : undefined}
	data-mode={mode}
	style:--_pure={hsvToColour({ hue: hsv.hue, saturation: 1, value: 1 })}
	onkeydown={key}
	{@attach drags}
	{@attach hapticSurface}
>
	{#if palette}
		{#each rows as row (row)}
			{#each columns as column (column)}
				<span style:background-color={hsvToColour(cellColour(hsv.hue, column, row))}></span>
			{/each}
		{/each}
	{/if}
	<div class="plane" bind:this={plane}>
		<span class="k-colour-marker" style:left="{marker[0]! * 100}%" style:top="{marker[1]! * 100}%"></span>
	</div>
</div>

<style>
	/* The square is the same way round in every language, as a map is. */
	.area {
		--_inset: max(var(--k-shape-small), 7px + var(--k-sizing-border-width-strong));
		position: relative;
		overflow: hidden;
		direction: ltr;
		aspect-ratio: 1.6;
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		/*
		 * The colours end where the marker does, and hold from there to the edge. Run
		 * on to it, they go on changing past a marker that can't follow, which is then
		 * on a colour that isn't the one it has chosen.
		 */
		--_end: calc(100% - var(--_inset));
		background:
			linear-gradient(to bottom, transparent var(--_inset), #000 var(--_end)),
			linear-gradient(to right, #fff var(--_inset), var(--_pure) var(--_end));
		cursor: crosshair;
		forced-color-adjust: none;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.area[data-mode='palette'] {
		--_inset: 0px;
		display: grid;
		grid-template-rows: repeat(5, 1fr);
		grid-template-columns: repeat(8, 1fr);
		background: none;
		cursor: pointer;
	}
	.area[data-disabled] {
		cursor: default;
		touch-action: auto;
	}
	.area:focus {
		outline: none;
	}
	.area:focus-visible:not([data-k-press-focus]) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.plane {
		position: absolute;
		inset: var(--_inset);
		pointer-events: none;
	}
</style>
