<script lang="ts">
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
		/** What it is painted with, as a CSS background. */
		background: string;
		onchange: (fraction: number) => void;
		onfinish: () => void;
	}
	let { fraction, label, disabled, background, onchange, onfinish }: Props = $props();

	const theme = useTheme();
	const uid = $props.id();
	const texture = new DragTexture();
	const endStop = new EndStopLatch();
	const input = new RangeInput((next) => {
		onchange(next);
		onfinish();
	});
	let finger: number | undefined;
	/** Where the finger is, past the ends as well. */
	let at = 0;

	function follow() {
		endStop.at(at);
		texture.at(clamp(at));
		onchange(clamp(at));
	}

	const drag = trackDrag({
		inset: 0,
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
		if (input.element) input.element.value = String(fraction);
	});
</script>

<div class="track" data-disabled={disabled ? '' : undefined} {@attach drag}>
	<span class="paint" style:background></span>
	<span class="k-colour-marker" style:inset-inline-start="clamp(10px, {fraction * 100}%, 100% - 10px)" style:top="50%"></span>
	<input type="range" id={uid} min="0" max="1" step="any" defaultValue={fraction} aria-label={label} aria-valuetext={theme.formats.percent(fraction)} {disabled} onkeydown={key} {@attach input.attach} />
</div>

<style>
	.track {
		position: relative;
		overflow: clip;
		height: 20px;
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		cursor: pointer;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.track[data-disabled] {
		cursor: default;
		touch-action: auto;
	}
	.track:has(input:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.paint {
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		forced-color-adjust: none;
	}
	.paint:dir(rtl) {
		scale: -1 1;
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
