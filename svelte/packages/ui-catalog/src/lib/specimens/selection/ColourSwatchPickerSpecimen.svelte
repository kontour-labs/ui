<script lang="ts">
	import { ColourSwatchPicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();
	const swatches = [
		{ name: 'Blue', colour: '#0B6E99' },
		{ name: 'Red', colour: '#E11F26' },
		{ name: 'Green', colour: '#1B5E20' },
		{ name: 'Yellow', colour: '#F2C200' },
	];
</script>

<ColourSwatchPicker
	aria-label="Route colour"
	options={swatches}
	value={swatches[1]}
	onValueChange={() => onactivate?.()}
	swatchColour={(it) => it.colour}
	swatchLabel={(it) => it.name}
	{disabled}
	{...rest}
/>
