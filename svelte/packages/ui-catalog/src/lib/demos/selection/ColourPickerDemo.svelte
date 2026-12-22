<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Mode', ['spectrum', 'palette'], 'spectrum'),
		choice('Notation', ['hex', 'rgb', 'hsv', 'hsl'], 'hex'),
		flag('Opacity'),
		flag('Value field', true),
		flag('Swatches', true),
		flag('Enabled', true),
	];
</script>

<script lang="ts">
	import { ColourPicker, type ColourFormat, type ColourPickerMode } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	let colour = $state('#1E88E5');
	// Set by the knob, and then by the switch inside the picker, whichever was last.
	let mode = $derived(values['Mode'] as ColourPickerMode);
	let format = $derived(values['Notation'] as ColourFormat);
</script>

<ColourPicker
	bind:colour
	{mode}
	onModeChange={(it) => (mode = it)}
	{format}
	onFormatChange={(it) => (format = it)}
	showAlphaSlider={values['Opacity'] === true}
	showValueField={values['Value field'] === true}
	swatches={values['Swatches'] ? undefined : []}
	disabled={!values['Enabled']}
	style="max-width: 320px"
/>
