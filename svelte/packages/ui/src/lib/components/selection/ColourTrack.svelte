<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { clamp } from '../../interaction/clamp.ts';
	import { DragTexture, EndStopLatch } from '../../interaction/detents.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { RangeInput } from './range-input.ts';
	import { plainKey } from './slider.ts';
	import { isRtl, trackDrag } from './track-drag.ts';

	interface Props {
		fraction: number;
		label: string;
		disabled: boolean;
		/** The colours along it, at even steps from the start to the end. */
		colours: readonly string[];
		/** What shows through them, as a CSS background. */
		behind?: string;
		onchange: (fraction: number) => void;
		onfinish: () => void;
	}
	let { fraction, label, disabled, colours, behind, onchange, onfinish }: Props = $props();

	const theme = useTheme();
	const uid = $props.id();
	const texture = new DragTexture();
	const endStop = new EndStopLatch();
	const input = new RangeInput((next) => {
		onchange(next);
		onfinish();
	});
	/** Half its height: the middle of its rounded end, where the marker stops, and so where the colours do. */
	const inset = 10;
	const paint = $derived(
		[
			`linear-gradient(to right, ${colours.map((colour, index) => `${colour} calc(${inset}px + (100% - ${inset * 2}px) * ${index / (colours.length - 1)})`).join(', ')})`,
			...(behind ? [behind] : []),
		].join(', '),
	);
	let finger = $state<number>();
	/** Where the finger is, past the ends as well. */
	let at = 0;

	function follow() {
		endStop.at(at);
		texture.at(clamp(at));
		onchange(clamp(at));
	}

	const drag = trackDrag({
		inset,
		disabled: () => disabled,
		focus: () => input.element,
		start(id, from) {
			if (finger !== undefined) return false;
			finger = id;
			at = from;
			endStop.arm();
			follow();
		},
		move(_id, by) {
			at += by;
			follow();
		},
		end() {
			finger = undefined;
			endStop.clear();
			texture.reset();
			onfinish();
		},
	});

	function key(event: KeyboardEvent & { currentTarget: HTMLInputElement }) {
		if (disabled || !plainKey(event)) return;
		const forward = isRtl(event.currentTarget) ? -0.01 : 0.01;
		const targets: Record<string, number> = {
			ArrowRight: fraction + forward,
			ArrowLeft: fraction - forward,
			ArrowUp: fraction + 0.01,
			ArrowDown: fraction - 0.01,
			PageUp: fraction + 0.1,
			PageDown: fraction - 0.1,
			Home: 0,
			End: 1,
		};
		if (!(event.key in targets)) return;
		event.preventDefault();
		onchange(clamp(targets[event.key]!));
		onfinish();
	}

	$effect(() => {
		input.hold(fraction);
	});
</script>

<div class="track" data-disabled={disabled ? '' : undefined} data-held={finger === undefined ? undefined : ''} {@attach drag}{@attach hapticSurface}>
	<span class="paint" style:background={paint}></span>
	<span class="k-colour-marker" style:inset-inline-start="calc({inset}px + (100% - {inset * 2}px) * {fraction})" style:top="50%"></span>
	<input type="range" id={uid} min="0" max="1" step="any" defaultValue={fraction} aria-label={label} aria-valuetext={theme.formats.percent(fraction)} {disabled} onkeydown={key} {@attach input.attach} />
</div>

<style>
	.track {
		position: relative;
		overflow: clip;
		height: 20px;
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		cursor: grab;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.track[data-held] {
		cursor: grabbing;
	}
	.track[data-disabled] {
		cursor: default;
		touch-action: auto;
	}
	.track:has(input:focus-visible:not([data-k-press-focus])) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.paint {
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		forced-color-adjust: none;
		scale: var(--k-direction, 1) 1;
	}
	input {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
	}
</style>
