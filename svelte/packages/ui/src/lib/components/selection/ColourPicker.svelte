<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ColourFormat } from '../../theme/generated/strings.ts';
	import type { ColourPickerMode } from './colour-picker.ts';

	/** Everything that isn't named here (`aria-label`, `id`) goes on the whole picker. */
	export interface ColourPickerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The colour, as `#hex` or `rgb()`. What it changes to is `#RRGGBB`, or `#RRGGBBAA` where it can be seen through. */
		colour?: string;
		/** Called with each colour on the way, many times in a drag. */
		onColourChange?: (colour: string) => void;
		/** The colour can't be changed. */
		disabled?: boolean;
		/** A square to drag in, or a grid of colours to choose from. */
		mode?: ColourPickerMode;
		/** Giving this is what shows the switch between the two modes. */
		onModeChange?: (mode: ColourPickerMode) => void;
		/** Whether how see-through the colour is can be chosen too. */
		showAlphaSlider?: boolean;
		/** Whether the colour can be typed, as a hex code or in numbers. */
		showValueField?: boolean;
		/** How the field writes it. */
		format?: ColourFormat;
		/** Giving this is what shows the switch between the notations. */
		onFormatChange?: (format: ColourFormat) => void;
		/** A few to choose from, as `#hex` or `rgb()`. None with an empty list. */
		swatches?: readonly string[];
		/** Called when the reader lets go, or has chosen with one press or a key: the time to save it. */
		onColourChangeFinished?: () => void;
		/** Its name in a form. */
		name?: string;
	}
</script>

<script lang="ts">
	import './colour-picker.css';
	import { onMount, untrack } from 'svelte';
	import { hsvToColour, readChannels, toHex, toHsv, type Hsv } from '../../foundation/colour-spaces.ts';
	import { bidiIsolated } from '../../locale/text.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourPickerModes, defaultSwatches, pickedHsv, sameColour } from './colour-picker.ts';
	import ColourArea from './ColourArea.svelte';
	import ColourFields from './ColourFields.svelte';
	import ColourSwatchPicker from './ColourSwatchPicker.svelte';
	import ColourTrack from './ColourTrack.svelte';
	import SegmentedControl from './SegmentedControl.svelte';

	const theme = useTheme();

	let {
		colour = $bindable('#1E88E5'),
		onColourChange,
		disabled = false,
		mode = $bindable('spectrum'),
		onModeChange,
		showAlphaSlider = false,
		showValueField = true,
		format = $bindable('hex'),
		onFormatChange,
		swatches = defaultSwatches,
		onColourChangeFinished,
		name,
		class: className,
		...rest
	}: ColourPickerProps = $props();

	const alphaOf = (it: string) => readChannels(it)?.[3] ?? 1;

	// Its own, and not read back out of the colour: black and grey have no hue in
	// them, and the hue track would jump to red on the way through.
	let hsv = $state.raw(untrack(() => toHsv(colour)));
	let alpha = $state(untrack(() => alphaOf(colour)));
	$effect.pre(() => {
		const given = colour;
		untrack(() => {
			if (sameColour(hsvToColour(hsv, alpha), given)) return;
			hsv = toHsv(given);
			alpha = alphaOf(given);
		});
	});

	function set(next: Hsv, nextAlpha = alpha) {
		hsv = next;
		alpha = nextAlpha;
		colour = hsvToColour(next, nextAlpha);
		onColourChange?.(colour);
	}

	let running = $state(false);
	onMount(() => void (running = true));

	const finish = () => onColourChangeFinished?.();

	function pick(picked: string) {
		set(pickedHsv(picked, hsv.hue), alphaOf(picked));
		finish();
	}

	const opaque = $derived(hsvToColour(hsv));
	const hues = ['#f00', '#ff0', '#0f0', '#0ff', '#00f', '#f0f', '#f00'];
	const chequer = 'repeating-conic-gradient(#ccc 0 25%, #fff 0 50%) 5px 0 / 10px 10px';
</script>

<!--
@component
Any colour at all: an area for how strong and how bright it is, a track for its
hue, and the same colour written down.

```svelte
<ColourPicker bind:colour={accent} onColourChangeFinished={save} showAlphaSlider />
```

For one of a few, use `ColourSwatchPicker`.
-->
<div {...rest} class={['picker', className]}>
	{#if onModeChange}
		<SegmentedControl
			options={colourPickerModes}
			value={mode}
			onValueChange={(next) => {
				mode = next;
				onModeChange(next);
			}}
			optionLabel={(it) => (it === 'spectrum' ? theme.strings.colourSpectrum : theme.strings.colourPalette)}
			{disabled}
		/>
	{/if}
	<ColourArea {hsv} {mode} {disabled} onchange={(next) => set(next)} onfinish={finish} />
	<ColourTrack fraction={Math.min(360, Math.max(0, hsv.hue)) / 360} label={theme.strings.colourHue} colours={hues} {disabled} onchange={(at) => set({ ...hsv, hue: at * 360 })} onfinish={finish} />
	{#if showAlphaSlider}
		<ColourTrack
			fraction={alpha}
			label={theme.strings.colourOpacity}
			colours={[`${opaque}00`, opaque]}
			behind={chequer}
			{disabled}
			onchange={(at) => set(hsv, at)}
			onfinish={finish}
		/>
	{/if}
	{#if swatches.length}
		<ColourSwatchPicker
			options={swatches}
			value={swatches.find((it) => sameColour(it, colour))}
			onValueChange={pick}
			swatchColour={(it) => it}
			swatchLabel={(it) => bidiIsolated(toHex(it))}
			swatchSize={28}
			{disabled}
		/>
	{/if}
	{#if showValueField}
		<ColourFields
			colour={hsvToColour(hsv, alpha)}
			{format}
			withAlpha={showAlphaSlider}
			{disabled}
			onchange={pick}
			onformat={onFormatChange &&
				((next) => {
					format = next;
					onFormatChange(next);
				})}
		/>
	{/if}
	<!--
		What a form sends, and the browser's own picker where no script will run this
		one. The browser's has no opacity, so it gives way to one that can say it.
	-->
	{#if running && showAlphaSlider}
		<input type="hidden" {name} {disabled} value={toHex(colour, true)} />
	{:else}
		<input class="native" type="color" aria-label={theme.strings.colourArea} {name} {disabled} value={toHex(colour)} />
	{/if}
</div>

<style>
	.picker {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		width: 100%;
		min-width: 0;
	}
	.native {
		display: none;
	}
	@media (scripting: none) {
		.picker > :global(:not(.native)) {
			display: none;
		}
		.native {
			display: block;
		}
	}
</style>
