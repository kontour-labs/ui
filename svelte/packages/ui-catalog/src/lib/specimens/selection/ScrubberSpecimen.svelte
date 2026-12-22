<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	interface Props extends SpecimenProps {
		value?: number;
		ticks?: number[];
		visibleSpan?: number | null;
	}
	let { disabled, onactivate, value = 0.4, ...rest }: Props = $props();
	const segments = [
		{ start: 0.05, end: 0.3, label: 'Run 1' },
		{ start: 0.32, end: 0.5, colour: '#8a8f98', label: 'Lift' },
		{ start: 0.52, end: 0.8, label: 'Run 2' },
	];
</script>

<Scrubber {value} {segments} aria-label="Replay" onValueChange={() => onactivate?.()} {disabled} {...rest} />
