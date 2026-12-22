<script lang="ts">
	import { ColourPicker } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
</script>

<ColourPicker colour="#1E88E5" onColourChange={() => onactivate?.()} showAlphaSlider {disabled} style="max-width: 256px; {style}" {...rest} />
