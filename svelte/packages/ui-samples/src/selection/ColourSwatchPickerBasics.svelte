<script lang="ts">
	import { ColourSwatchPicker } from '@kontour-labs/ui';

	const routeColours = [
		{ name: 'Red', colour: '#DC2626' },
		{ name: 'Blue', colour: '#2563EB' },
		{ name: 'Green', colour: '#16A34A' },
	];
	let accent = $state.raw(routeColours[0]);
</script>

<ColourSwatchPicker
	aria-label="Route colour"
	options={routeColours}
	bind:value={accent}
	swatchColour={(it) => it.colour}
	swatchLabel={(it) => it.name}
/>
