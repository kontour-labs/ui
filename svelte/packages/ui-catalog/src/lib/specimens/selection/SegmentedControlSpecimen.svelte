<script lang="ts">
	import { SegmentedControl } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { options, width, style = '', disabled, onactivate, ...rest }: SpecimenProps & { options: string[]; width?: number } = $props();
</script>

<SegmentedControl {options} value={options[0]} onValueChange={onactivate} {disabled} {...rest} style="{style}{width ? `;width:${width}px` : ''}" />
