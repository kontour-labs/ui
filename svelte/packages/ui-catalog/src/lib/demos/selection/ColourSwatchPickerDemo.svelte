<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Enabled', true)];
</script>

<script lang="ts">
	import { ColourSwatchPicker } from '@kontour-labs/ui';
	import { IconSparkles } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const accents = [
		{ name: 'Match system', seed: null },
		{ name: 'Anyways', seed: '#6D28D9' },
		{ name: 'Ocean', seed: '#0E7490' },
		{ name: 'Forest', seed: '#15803D' },
		{ name: 'Sunset', seed: '#C2410C' },
		{ name: 'Rose', seed: '#BE123C' },
	];
	let accent = $state.raw(accents[1]);
</script>

<ColourSwatchPicker
	aria-label="Accent"
	options={accents}
	bind:value={accent}
	swatchColour={(it) => it.seed}
	swatchLabel={(it) => it.name}
	automaticIcon={IconSparkles}
	disabled={!values['Enabled']}
/>
