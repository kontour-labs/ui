<script lang="ts">
	import { CircularStepProgress, type CircularStepProgressProps } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps & Partial<CircularStepProgressProps> = $props();
</script>

<CircularStepProgress current={2} total={5} {...rest} />
