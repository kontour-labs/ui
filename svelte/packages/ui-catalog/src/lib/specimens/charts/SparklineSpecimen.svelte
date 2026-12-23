<script lang="ts">
	import { Sparkline } from '@kontour-labs/ui-charts';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _, onactivate: __, style, ...rest }: SpecimenProps = $props();
</script>

<Sparkline {...rest} values={[640, 720, 690, 810, 905]} animateData={false} aria-label="Route 950 this week" style="width: 96px; height: 28px; {style}" />
